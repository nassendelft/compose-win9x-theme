package nl.ncaj.theme.win9x

import androidx.compose.foundation.Indication
import androidx.compose.foundation.focusable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.TimeMark
import kotlin.time.TimeSource

internal fun isPositionInBounds(
    position: Offset,
    size: IntSize,
): Boolean = position.x >= 0f &&
    position.y >= 0f &&
    position.x <= size.width.toFloat() &&
    position.y <= size.height.toFloat()

/**
 * Windows 9x press/release interaction modifier:
 * - Pressing Mouse Button 1 requests focus and enters the pressed state.
 * - Dragging outside the control's bounds reverts the pressed appearance without cancelling the gesture.
 * - Dragging back inside restores the pressed appearance.
 * - Releasing inside invokes [onClick] (and [onDoubleClick] when a second release occurs within
 *   the platform double-tap timeout); releasing outside cancels without activating.
 * - Supports keyboard activation via `Space` (and optionally `Enter`) on `KeyDown`.
 */
fun Modifier.win9xClickable(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    indication: Indication? = null,
    role: Role? = null,
    focusRequester: FocusRequester? = null,
    focusable: Boolean = true,
    activateOnEnter: Boolean = true,
    onPressStart: (() -> Unit)? = null,
    onDoubleClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnPressStart by rememberUpdatedState(onPressStart)
    val currentOnDoubleClick by rememberUpdatedState(onDoubleClick)
    val doubleTapTimeoutMillis = LocalViewConfiguration.current.doubleTapTimeoutMillis

    val focusModifier = if (focusable && focusRequester != null) {
        Modifier.focusRequester(focusRequester)
    } else {
        Modifier
    }

    this
        .then(focusModifier)
        .semantics(mergeDescendants = true) {
            if (role != null) this.role = role
            if (!enabled) disabled()
            onClick {
                if (enabled) {
                    currentOnClick()
                    true
                } else {
                    false
                }
            }
        }
        .indication(interactionSource, indication)
        .then(
            if (focusable) {
                Modifier.focusable(enabled = enabled, interactionSource = interactionSource)
            } else {
                Modifier
            }
        )
        .onKeyEvent { event ->
            if (!enabled || event.type != KeyEventType.KeyDown) return@onKeyEvent false
            val shouldActivate = event.key == Key.Spacebar ||
                (activateOnEnter && (event.key == Key.Enter || event.key == Key.NumPadEnter))
            if (shouldActivate) {
                currentOnClick()
                true
            } else {
                false
            }
        }
        .pointerInput(enabled, interactionSource, focusRequester, doubleTapTimeoutMillis) {
            if (!enabled) return@pointerInput
            var lastClickMark: TimeMark? = null
            awaitPointerEventScope {
                while (true) {
                    val downEvent = awaitPointerEvent(PointerEventPass.Main)
                    if (downEvent.type != PointerEventType.Press) continue
                    val downChange = downEvent.changes.firstOrNull { it.pressed && !it.isConsumed } ?: continue
                    val isTouch = downEvent.changes.any { it.type == PointerType.Touch }
                    if (!isTouch && !downEvent.buttons.isPrimaryPressed) continue

                    val pointerId = downChange.id
                    downChange.consume()
                    currentOnPressStart?.invoke()
                    focusRequester?.requestFocus()

                    var activePress: PressInteraction.Press? = PressInteraction.Press(downChange.position).also {
                        interactionSource.tryEmit(it)
                    }

                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            val inside = isPositionInBounds(change.position, size)

                            if (!change.pressed) {
                                if (inside && !change.isConsumed) {
                                    change.consume()
                                    activePress?.let { interactionSource.tryEmit(PressInteraction.Release(it)) }
                                    activePress = null
                                    val now = TimeSource.Monotonic.markNow()
                                    val previousMark = lastClickMark
                                    val isDoubleClick = currentOnDoubleClick != null &&
                                        previousMark != null &&
                                        previousMark.elapsedNow().inWholeMilliseconds <= doubleTapTimeoutMillis
                                    currentOnClick()
                                    if (isDoubleClick) {
                                        lastClickMark = null
                                        currentOnDoubleClick?.invoke()
                                    } else {
                                        lastClickMark = now
                                    }
                                } else {
                                    lastClickMark = null
                                    activePress?.let { interactionSource.tryEmit(PressInteraction.Cancel(it)) }
                                    activePress = null
                                }
                                break
                            }

                            if (inside && activePress == null) {
                                activePress = PressInteraction.Press(change.position).also {
                                    interactionSource.tryEmit(it)
                                }
                            } else if (!inside && activePress != null) {
                                interactionSource.tryEmit(PressInteraction.Cancel(activePress))
                                activePress = null
                            }
                        }
                    } finally {
                        activePress?.let { interactionSource.tryEmit(PressInteraction.Cancel(it)) }
                    }
                }
            }
        }
}

/**
 * Windows 9x press-and-hold auto-repeat interaction modifier (used by spin buttons and scroll bar arrows):
 * - Pressing Mouse Button 1 invokes [onPressStart] and immediately fires [onStep].
 * - Holding inside bounds repeats [onStep] after [initialDelayMillis] every [repeatIntervalMillis].
 * - Dragging outside pauses auto-repeat and reverts pressed appearance; dragging back inside resumes both.
 */
fun Modifier.win9xAutoRepeatPress(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    initialDelayMillis: Long = 400L,
    repeatIntervalMillis: Long = 60L,
    onPressStart: (() -> Unit)? = null,
    onStep: () -> Unit,
): Modifier = composed {
    val currentOnStep by rememberUpdatedState(onStep)
    val currentOnPressStart by rememberUpdatedState(onPressStart)

    this.pointerInput(enabled, interactionSource, initialDelayMillis, repeatIntervalMillis) {
        if (!enabled) return@pointerInput
        coroutineScope {
            val scope = this
            awaitPointerEventScope {
                while (true) {
                    val downEvent = awaitPointerEvent(PointerEventPass.Main)
                    if (downEvent.type != PointerEventType.Press) continue
                    val downChange = downEvent.changes.firstOrNull { it.pressed && !it.isConsumed } ?: continue
                    val isTouch = downEvent.changes.any { it.type == PointerType.Touch }
                    if (!isTouch && !downEvent.buttons.isPrimaryPressed) continue

                    val pointerId = downChange.id
                    downChange.consume()
                    currentOnPressStart?.invoke()
                    currentOnStep()

                    var inside = true
                    var activePress: PressInteraction.Press? = PressInteraction.Press(downChange.position).also {
                        interactionSource.tryEmit(it)
                    }

                    val repeatJob = scope.launch {
                        delay(initialDelayMillis)
                        while (isActive) {
                            if (inside) {
                                currentOnStep()
                            }
                            delay(repeatIntervalMillis)
                        }
                    }

                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            inside = isPositionInBounds(change.position, size)

                            if (!change.pressed) {
                                if (inside && !change.isConsumed) {
                                    change.consume()
                                    activePress?.let { interactionSource.tryEmit(PressInteraction.Release(it)) }
                                } else {
                                    activePress?.let { interactionSource.tryEmit(PressInteraction.Cancel(it)) }
                                }
                                activePress = null
                                break
                            }

                            if (inside && activePress == null) {
                                activePress = PressInteraction.Press(change.position).also {
                                    interactionSource.tryEmit(it)
                                }
                            } else if (!inside && activePress != null) {
                                interactionSource.tryEmit(PressInteraction.Cancel(activePress))
                                activePress = null
                            }
                        }
                    } finally {
                        repeatJob.cancel()
                        activePress?.let { interactionSource.tryEmit(PressInteraction.Cancel(it)) }
                    }
                }
            }
        }
    }
}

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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize

internal fun isPositionInBounds(
    position: Offset,
    size: IntSize,
): Boolean = position.x >= 0f &&
    position.y >= 0f &&
    position.x <= size.width.toFloat() &&
    position.y <= size.height.toFloat()

/**
 * Windows 95 press/release interaction modifier (HIG Ch. 4, Ch. 7):
 * - Pressing Mouse Button 1 requests focus and enters the pressed state.
 * - Dragging outside the control's bounds reverts the pressed appearance without cancelling the gesture.
 * - Dragging back inside restores the pressed appearance.
 * - Releasing inside invokes [onClick]; releasing outside cancels without activating.
 * - Supports keyboard activation via `Space` (and optionally `Enter`) on `KeyDown`.
 */
fun Modifier.win9xClickable(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    indication: Indication? = null,
    role: Role? = null,
    focusRequester: FocusRequester? = null,
    activateOnEnter: Boolean = true,
    onPressStart: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnPressStart by rememberUpdatedState(onPressStart)

    val focusModifier = focusRequester?.let { Modifier.focusRequester(it) } ?: Modifier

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
        .focusable(enabled = enabled, interactionSource = interactionSource)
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
        .pointerInput(enabled, interactionSource, focusRequester) {
            if (!enabled) return@pointerInput
            awaitPointerEventScope {
                while (true) {
                    val downEvent = awaitPointerEvent(PointerEventPass.Main)
                    if (downEvent.type != PointerEventType.Press) continue
                    val downChange = downEvent.changes.firstOrNull { it.pressed && !it.isConsumed } ?: continue
                    val isTouch = downEvent.changes.any { it.type == PointerType.Touch }
                    if (!isTouch && !downEvent.buttons.isPrimaryPressed) continue

                    val pointerId = downChange.id
                    downChange.consume()
                    focusRequester?.requestFocus()
                    currentOnPressStart?.invoke()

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
                                    currentOnClick()
                                } else {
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

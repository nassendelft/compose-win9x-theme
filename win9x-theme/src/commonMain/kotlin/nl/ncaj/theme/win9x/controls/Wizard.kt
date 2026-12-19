package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nl.ncaj.theme.win9x.MnemonicScope
import nl.ncaj.theme.win9x.Win9xMetrics
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.sunkenBorder

/**
 * Definition of a single step inside a Windows 9x [Wizard].
 */
data class WizardStep(
    val title: String = "",
    val canGoBack: Boolean = true,
    val canGoNext: Boolean = true,
    val graphic: (@Composable BoxScope.() -> Unit)? = null,
    val content: @Composable ColumnScope.() -> Unit,
)

internal data class WizardNavigationState(
    val backEnabled: Boolean,
    val isLastStep: Boolean,
    val primaryLabel: String,
    val primaryMnemonic: Char?,
    val primaryEnabled: Boolean,
)

internal fun resolveWizardNavigationState(
    stepIndex: Int,
    stepCount: Int,
    canGoBack: Boolean,
    canGoNext: Boolean,
    canFinish: Boolean,
    nextLabel: String = "Next >",
    finishLabel: String = "Finish",
): WizardNavigationState {
    if (stepCount <= 0) {
        return WizardNavigationState(
            backEnabled = false,
            isLastStep = true,
            primaryLabel = finishLabel,
            primaryMnemonic = 'F',
            primaryEnabled = false,
        )
    }
    val clampedIndex = stepIndex.coerceIn(0, stepCount - 1)
    val isLastStep = clampedIndex == stepCount - 1
    return WizardNavigationState(
        backEnabled = clampedIndex > 0 && canGoBack,
        isLastStep = isLastStep,
        primaryLabel = if (isLastStep) finishLabel else nextLabel,
        primaryMnemonic = if (isLastStep) 'F' else 'N',
        primaryEnabled = if (isLastStep) canFinish else canGoNext,
    )
}

internal fun stepWizardIndex(
    currentIndex: Int,
    delta: Int,
    stepCount: Int,
): Int {
    if (stepCount <= 0) return 0
    return (currentIndex + delta).coerceIn(0, stepCount - 1)
}

/**
 * Displays a modal Windows 9x wizard secondary window with a left graphic pane, step content
 * region, etched divider, and `< Back`, `Next >`/`Finish`, and `Cancel` button bar.
 */
@Composable
fun Wizard(
    title: String,
    steps: List<WizardStep>,
    onFinish: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    initialStepIndex: Int = 0,
    canFinish: Boolean = true,
    isActive: Boolean = true,
    onHelpRequested: (() -> Unit)? = null,
    graphicWidth: Dp = 120.dp,
    minWidth: Dp = 440.dp,
    maxWidth: Dp = 520.dp,
    contentMinHeight: Dp = 200.dp,
    defaultGraphic: @Composable BoxScope.(stepIndex: Int) -> Unit = { DefaultWizardGraphic(it) },
) {
    var currentStepIndex by remember {
        mutableIntStateOf(initialStepIndex.coerceIn(0, (steps.size - 1).coerceAtLeast(0)))
    }
    Wizard(
        title = title,
        steps = steps,
        currentStepIndex = currentStepIndex,
        onStepChange = { currentStepIndex = it },
        onFinish = onFinish,
        onCancel = onCancel,
        modifier = modifier,
        canFinish = canFinish,
        isActive = isActive,
        onHelpRequested = onHelpRequested,
        graphicWidth = graphicWidth,
        minWidth = minWidth,
        maxWidth = maxWidth,
        contentMinHeight = contentMinHeight,
        defaultGraphic = defaultGraphic,
    )
}

/**
 * Stateless overload of [Wizard] with hoisted [currentStepIndex] and [onStepChange].
 */
@Composable
fun Wizard(
    title: String,
    steps: List<WizardStep>,
    currentStepIndex: Int,
    onStepChange: (Int) -> Unit,
    onFinish: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    canFinish: Boolean = true,
    isActive: Boolean = true,
    onHelpRequested: (() -> Unit)? = null,
    graphicWidth: Dp = 120.dp,
    minWidth: Dp = 440.dp,
    maxWidth: Dp = 520.dp,
    contentMinHeight: Dp = 200.dp,
    defaultGraphic: @Composable BoxScope.(stepIndex: Int) -> Unit = { DefaultWizardGraphic(it) },
) {
    val safeIndex = if (steps.isEmpty()) 0 else currentStepIndex.coerceIn(0, steps.lastIndex)
    val currentStep = steps.getOrNull(safeIndex)
    val navState = resolveWizardNavigationState(
        stepIndex = safeIndex,
        stepCount = steps.size,
        canGoBack = currentStep?.canGoBack ?: false,
        canGoNext = currentStep?.canGoNext ?: false,
        canFinish = canFinish,
    )

    fun handlePrimaryAction() {
        if (!navState.primaryEnabled) return
        if (navState.isLastStep) {
            onFinish()
        } else {
            onStepChange(stepWizardIndex(safeIndex, +1, steps.size))
        }
    }

    SecondaryWindowHost(
        title = title,
        onDismissRequest = onCancel,
        modifier = modifier,
        style = WindowStyle.Secondary,
        modal = true,
        isActive = isActive,
        closeEnabled = true,
        resizable = false,
        onHelpRequested = onHelpRequested,
        onKeyEvent = { event ->
            handleDialogKeyEvent(
                event = event,
                onDefaultAction = if (navState.primaryEnabled) ::handlePrimaryAction else null,
                onCancel = onCancel,
            )
        },
        minWidth = minWidth,
        maxWidth = maxWidth,
        minHeight = contentMinHeight + 64.dp,
    ) {
        WizardBody(
            step = currentStep,
            stepIndex = safeIndex,
            navState = navState,
            graphicWidth = graphicWidth,
            contentMinHeight = contentMinHeight,
            defaultGraphic = defaultGraphic,
            onBack = {
                if (navState.backEnabled) {
                    onStepChange(stepWizardIndex(safeIndex, -1, steps.size))
                }
            },
            onPrimary = ::handlePrimaryAction,
            onCancel = onCancel,
        )
    }
}

/**
 * Inline Windows 9x wizard frame without a modal window host wrapper.
 */
@Composable
fun WizardFrame(
    title: String,
    steps: List<WizardStep>,
    currentStepIndex: Int,
    onStepChange: (Int) -> Unit,
    onFinish: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    canFinish: Boolean = true,
    isActive: Boolean = true,
    onHelpRequested: (() -> Unit)? = null,
    graphicWidth: Dp = 120.dp,
    maxWidth: Dp = 520.dp,
    contentMinHeight: Dp = 200.dp,
    autoFocus: Boolean = false,
    defaultGraphic: @Composable BoxScope.(stepIndex: Int) -> Unit = { DefaultWizardGraphic(it) },
) {
    val safeIndex = if (steps.isEmpty()) 0 else currentStepIndex.coerceIn(0, steps.lastIndex)
    val currentStep = steps.getOrNull(safeIndex)
    val navState = resolveWizardNavigationState(
        stepIndex = safeIndex,
        stepCount = steps.size,
        canGoBack = currentStep?.canGoBack ?: false,
        canGoNext = currentStep?.canGoNext ?: false,
        canFinish = canFinish,
    )

    fun handlePrimaryAction() {
        if (!navState.primaryEnabled) return
        if (navState.isLastStep) {
            onFinish()
        } else {
            onStepChange(stepWizardIndex(safeIndex, +1, steps.size))
        }
    }

    val focusRequester = remember { FocusRequester() }
    var allowFallbackFocus by remember { mutableStateOf(false) }
    if (autoFocus) {
        LaunchedEffect(Unit) {
            withFrameNanos { }
            if (!focusRequester.requestFocus(FocusDirection.Enter)) {
                allowFallbackFocus = true
            }
        }
        LaunchedEffect(allowFallbackFocus) {
            if (allowFallbackFocus) {
                focusRequester.requestFocus()
            }
        }
    }

    MnemonicScope(
        modifier = modifier
            .widthIn(min = 380.dp, max = maxWidth)
            .width(IntrinsicSize.Max)
            .onFocusChanged { state ->
                if (state.hasFocus && !state.isFocused) {
                    allowFallbackFocus = false
                }
            }
            .focusRequester(focusRequester)
            .then(if (allowFallbackFocus) Modifier.focusable() else Modifier)
            .onKeyEvent { event ->
                handleDialogKeyEvent(
                    event = event,
                    onDefaultAction = if (navState.primaryEnabled) ::handlePrimaryAction else null,
                    onCancel = onCancel,
                )
            },
    ) {
        Window(
            title = title,
            modifier = Modifier.fillMaxWidth(),
            isActive = isActive,
            style = WindowStyle.Secondary,
            fillContentHeight = false,
            minHeight = contentMinHeight + 64.dp,
            buttons = {
                WindowTitleBarButtons(
                    onCloseClick = onCancel,
                    style = WindowStyle.Secondary,
                    closeEnabled = true,
                    onHelpClick = onHelpRequested,
                )
            },
        ) {
            WizardBody(
                step = currentStep,
                stepIndex = safeIndex,
                navState = navState,
                graphicWidth = graphicWidth,
                contentMinHeight = contentMinHeight,
                defaultGraphic = defaultGraphic,
                onBack = {
                    if (navState.backEnabled) {
                        onStepChange(stepWizardIndex(safeIndex, -1, steps.size))
                    }
                },
                onPrimary = ::handlePrimaryAction,
                onCancel = onCancel,
            )
        }
    }
}

@Composable
private fun WizardBody(
    step: WizardStep?,
    stepIndex: Int,
    navState: WizardNavigationState,
    graphicWidth: Dp,
    contentMinHeight: Dp,
    defaultGraphic: @Composable BoxScope.(stepIndex: Int) -> Unit,
    onBack: () -> Unit,
    onPrimary: () -> Unit,
    onCancel: () -> Unit,
) {
    val defaultButtonController = remember { DialogDefaultButtonController() }
    CompositionLocalProvider(
        LocalDialogDefaultButtonController provides defaultButtonController,
        LocalSelectAllTextOnFocus provides true,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Win9xMetrics.dialogMargin),
        ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .defaultMinSize(minHeight = contentMinHeight),
            horizontalArrangement = Arrangement.spacedBy(Win9xMetrics.dialogMargin),
        ) {
            Box(
                modifier = Modifier
                    .width(graphicWidth)
                    .fillMaxHeight()
                    .sunkenBorder()
                    .padding(Win9xTheme.borderWidthDp),
            ) {
                val customGraphic = step?.graphic
                if (customGraphic != null) {
                    customGraphic()
                } else {
                    defaultGraphic(stepIndex)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (step != null) {
                    if (step.title.isNotEmpty()) {
                        Text(
                            text = step.title,
                            style = Win9xTheme.typography.default.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            ),
                        )
                    }
                    step.content(this)
                }
            }
        }

        Spacer(Modifier.height(Win9xMetrics.dialogMargin))
        HorizontalDivider(Modifier.fillMaxWidth())
        Spacer(Modifier.height(Win9xMetrics.dialogMargin))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = onBack,
                enabled = navState.backEnabled,
                mnemonic = 'B',
            ) {
                Text("< Back", mnemonic = 'B')
            }
            Spacer(Modifier.width(2.dp))
            Button(
                onClick = onPrimary,
                enabled = navState.primaryEnabled,
                isDefault = true,
                mnemonic = navState.primaryMnemonic,
            ) {
                Text(navState.primaryLabel, mnemonic = navState.primaryMnemonic)
            }
            Spacer(Modifier.width(12.dp))
            Button(onClick = onCancel) {
                Text("Cancel")
            }
        }
    }
    }
}

/**
 * Classic Windows 9x left-pane wizard graphic using system caption and teal accents.
 */
@Composable
fun DefaultWizardGraphic(
    stepIndex: Int,
    modifier: Modifier = Modifier,
) {
    val activeCaption = Win9xTheme.colorScheme.activeCaption
    val highlight = Win9xTheme.colorScheme.buttonHighlight
    val accent = Win9xTheme.colorScheme.desktop
    val bandColor = if (stepIndex == 0) activeCaption else accent

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(bandColor),
    ) {
        val block = 16.dp.toPx()
        // Subtle geometric diagonal highlight strips inspired by classic Win95 setup wizards.
        val stripeCount = ((size.height / block).toInt() + 2).coerceAtMost(24)
        for (i in 0 until stripeCount) {
            val y = i * block
            val alpha = if (i % 2 == 0) 0.14f else 0.06f
            drawRect(
                color = highlight.copy(alpha = alpha),
                topLeft = Offset(0f, y),
                size = Size(size.width, block * 0.5f),
            )
        }
        // Decorative stacked step squares near bottom-left.
        val square = 14.dp.toPx()
        val gap = 4.dp.toPx()
        val baseX = 12.dp.toPx()
        val baseY = (size.height - square - 12.dp.toPx()).coerceAtLeast(8f)
        for (i in 0..2) {
            val x = baseX + i * (square + gap)
            val isCurrent = i == (stepIndex % 3)
            drawRect(
                color = if (isCurrent) Color(0xFFFFFF00) else highlight.copy(alpha = 0.7f),
                topLeft = Offset(x, baseY),
                size = Size(square, square),
            )
        }
    }
}

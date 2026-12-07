package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.Win9xMetrics

/**
 * Formats the standard Windows 9x property sheet window caption (`"<objectName> Properties"`).
 */
fun formatPropertySheetTitle(objectName: String): String =
    if (objectName.isBlank()) "Properties" else "$objectName Properties"

/**
 * Definition of a single tabbed page inside a [PropertySheet].
 */
data class PropertySheetPage(
    val title: String,
    val mnemonic: Char? = null,
    val enabled: Boolean = true,
    val tooltip: String? = null,
    val content: @Composable BoxScope.() -> Unit,
)

/**
 * Displays a modal Windows 9x property sheet secondary window (`"<objectName> Properties"`) with
 * tabbed [pages] in a [TabHost], outer `OK`, `Cancel`, and optional `Apply` buttons, and an
 * unsaved-changes confirmation [MessageBox] when closing with pending modifications.
 */
@Composable
fun PropertySheet(
    objectName: String,
    pages: List<PropertySheetPage>,
    onOk: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = formatPropertySheetTitle(objectName),
    initialPageIndex: Int = 0,
    hasChanges: Boolean = false,
    onApply: (() -> Unit)? = null,
    confirmUnsavedChanges: Boolean = true,
    unsavedChangesMessage: String = "Do you want to apply the changes to $objectName before closing?",
    isActive: Boolean = true,
    onHelpRequested: (() -> Unit)? = null,
    contextHelpController: ContextHelpController? = null,
    minWidth: Dp = 340.dp,
    maxWidth: Dp = Win9xMetrics.secondaryWindowMaxWidth,
    pageMinHeight: Dp = 160.dp,
) {
    var selectedPageIndex by remember {
        mutableIntStateOf(initialPageIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0)))
    }
    PropertySheet(
        objectName = objectName,
        pages = pages,
        selectedPageIndex = selectedPageIndex,
        onPageSelected = { selectedPageIndex = it },
        onOk = onOk,
        onCancel = onCancel,
        modifier = modifier,
        title = title,
        hasChanges = hasChanges,
        onApply = onApply,
        confirmUnsavedChanges = confirmUnsavedChanges,
        unsavedChangesMessage = unsavedChangesMessage,
        isActive = isActive,
        onHelpRequested = onHelpRequested,
        contextHelpController = contextHelpController,
        minWidth = minWidth,
        maxWidth = maxWidth,
        pageMinHeight = pageMinHeight,
    )
}

/**
 * Stateless overload of [PropertySheet] with hoisted [selectedPageIndex] and [onPageSelected].
 */
@Composable
fun PropertySheet(
    objectName: String,
    pages: List<PropertySheetPage>,
    selectedPageIndex: Int,
    onPageSelected: (Int) -> Unit,
    onOk: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = formatPropertySheetTitle(objectName),
    hasChanges: Boolean = false,
    onApply: (() -> Unit)? = null,
    confirmUnsavedChanges: Boolean = true,
    unsavedChangesMessage: String = "Do you want to apply the changes to $objectName before closing?",
    isActive: Boolean = true,
    onHelpRequested: (() -> Unit)? = null,
    contextHelpController: ContextHelpController? = null,
    minWidth: Dp = 340.dp,
    maxWidth: Dp = Win9xMetrics.secondaryWindowMaxWidth,
    pageMinHeight: Dp = 160.dp,
) {
    var showUnsavedConfirm by remember { mutableStateOf(false) }

    fun requestCancel() {
        if (contextHelpController?.activeEntry != null) {
            contextHelpController.dismissHelp()
            return
        }
        if (contextHelpController?.isHelpModeActive == true) {
            contextHelpController.exitHelpMode()
            return
        }
        if (confirmUnsavedChanges && hasChanges) {
            showUnsavedConfirm = true
        } else {
            onCancel()
        }
    }

    val effectiveHelpHandler: (() -> Unit)? = onHelpRequested
        ?: contextHelpController?.let { controller -> { controller.toggleHelpMode() } }

    DialogBox(
        title = title,
        onDismissRequest = ::requestCancel,
        modifier = modifier,
        isActive = isActive && !showUnsavedConfirm,
        closeEnabled = true,
        buttonPlacement = DialogButtonPlacement.Bottom,
        buttonsArrangement = Arrangement.spacedBy(
            space = Win9xMetrics.controlSpacing,
            alignment = Alignment.End,
        ),
        minWidth = minWidth,
        maxWidth = maxWidth,
        onDefaultAction = onOk,
        onCancel = ::requestCancel,
        onHelpRequested = effectiveHelpHandler,
        buttons = {
            PropertySheetButtons(
                hasChanges = hasChanges,
                onOk = onOk,
                onCancel = ::requestCancel,
                onApply = onApply,
            )
        },
    ) {
        val body: @Composable () -> Unit = {
            PropertySheetTabContent(
                pages = pages,
                selectedPageIndex = selectedPageIndex,
                onPageSelected = onPageSelected,
                pageMinHeight = pageMinHeight,
            )
        }
        if (contextHelpController != null) {
            ContextHelpScope(
                controller = contextHelpController,
                modifier = Modifier.fillMaxWidth(),
            ) {
                body()
            }
        } else {
            body()
        }
    }

    if (showUnsavedConfirm) {
        MessageBox(
            title = title,
            message = unsavedChangesMessage,
            icon = MessageBoxIcon.Warning,
            buttons = MessageBoxButtons.YesNoCancel,
            onResult = { result ->
                showUnsavedConfirm = false
                when (result) {
                    MessageBoxResult.Yes -> onOk()
                    MessageBoxResult.No -> onCancel()
                    else -> Unit
                }
            },
        )
    }
}

/**
 * Inline Windows 9x property sheet frame without a modal window host wrapper.
 */
@Composable
fun PropertySheetFrame(
    objectName: String,
    pages: List<PropertySheetPage>,
    selectedPageIndex: Int,
    onPageSelected: (Int) -> Unit,
    onOk: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = formatPropertySheetTitle(objectName),
    hasChanges: Boolean = false,
    onApply: (() -> Unit)? = null,
    isActive: Boolean = true,
    onHelpRequested: (() -> Unit)? = null,
    contextHelpController: ContextHelpController? = null,
    maxWidth: Dp = Win9xMetrics.secondaryWindowMaxWidth,
    pageMinHeight: Dp = 160.dp,
    autoFocus: Boolean = false,
) {
    val effectiveHelpHandler: (() -> Unit)? = onHelpRequested
        ?: contextHelpController?.let { controller -> { controller.toggleHelpMode() } }

    DialogBoxFrame(
        title = title,
        onDismissRequest = onCancel,
        modifier = modifier,
        isActive = isActive,
        closeEnabled = true,
        buttonPlacement = DialogButtonPlacement.Bottom,
        buttonsArrangement = Arrangement.spacedBy(
            space = Win9xMetrics.controlSpacing,
            alignment = Alignment.End,
        ),
        maxWidth = maxWidth,
        onDefaultAction = onOk,
        onCancel = onCancel,
        onHelpRequested = effectiveHelpHandler,
        autoFocus = autoFocus,
        buttons = {
            PropertySheetButtons(
                hasChanges = hasChanges,
                onOk = onOk,
                onCancel = onCancel,
                onApply = onApply,
            )
        },
    ) {
        val body: @Composable () -> Unit = {
            PropertySheetTabContent(
                pages = pages,
                selectedPageIndex = selectedPageIndex,
                onPageSelected = onPageSelected,
                pageMinHeight = pageMinHeight,
            )
        }
        if (contextHelpController != null) {
            ContextHelpScope(
                controller = contextHelpController,
                modifier = Modifier.fillMaxWidth(),
            ) {
                body()
            }
        } else {
            body()
        }
    }
}

@Composable
private fun PropertySheetTabContent(
    pages: List<PropertySheetPage>,
    selectedPageIndex: Int,
    onPageSelected: (Int) -> Unit,
    pageMinHeight: Dp,
) {
    val safeIndex = if (pages.isEmpty()) 0 else selectedPageIndex.coerceIn(0, pages.lastIndex)
    TabHost(
        selectedTabIndex = safeIndex,
        onTabSelected = onPageSelected,
        tabCount = pages.size,
        tabEnabled = { index -> pages.getOrNull(index)?.enabled ?: false },
        tabMnemonic = { index -> pages.getOrNull(index)?.mnemonic },
        tabTooltip = { index -> pages.getOrNull(index)?.tooltip },
        tabs = { index ->
            val page = pages[index]
            Text(
                text = page.title,
                mnemonic = page.mnemonic,
            )
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = pageMinHeight)
                .padding(Win9xMetrics.dialogMargin),
        ) {
            pages.getOrNull(safeIndex)?.content?.invoke(this)
        }
    }
}

@Composable
private fun PropertySheetButtons(
    hasChanges: Boolean,
    onOk: () -> Unit,
    onCancel: () -> Unit,
    onApply: (() -> Unit)?,
) {
    Button(
        onClick = onOk,
        isDefault = true,
    ) {
        Text("OK")
    }
    Button(
        onClick = onCancel,
    ) {
        Text("Cancel")
    }
    if (onApply != null) {
        Button(
            onClick = onApply,
            enabled = hasChanges,
            mnemonic = 'A',
        ) {
            Text("Apply", mnemonic = 'A')
        }
    }
}

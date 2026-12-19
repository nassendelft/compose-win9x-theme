package nl.ncaj.theme.win9x

import androidx.compose.ui.awt.ComposeDialog
import nl.ncaj.theme.win9x.controls.isWindowOrOwnedPopupFocused
import nl.ncaj.theme.win9x.controls.resolveNonPopupOwnerWindow
import java.awt.Dialog
import java.awt.GraphicsEnvironment
import java.awt.Window as AwtWindow
import javax.swing.JFrame
import javax.swing.SwingUtilities
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class WindowFocusJvmTest {

    private class FakeWindow(
        val isPopup: Boolean = false,
        val isDisplayable: Boolean = true,
        var owner: FakeWindow? = null,
    )

    private fun FakeWindow.isActiveWith(focused: FakeWindow?): Boolean =
        isWindowOrOwnedPopupFocused(
            window = this,
            focusedWindow = focused,
            isPopup = { it.isPopup },
            ownerOf = { it.owner },
        )

    private fun resolveOwner(
        providedWindow: FakeWindow? = null,
        activeWindow: FakeWindow? = null,
        focusedWindow: FakeWindow? = null,
        showingWindows: List<FakeWindow> = emptyList(),
    ): FakeWindow? = resolveNonPopupOwnerWindow(
        providedWindow = providedWindow,
        activeWindow = activeWindow,
        focusedWindow = focusedWindow,
        showingWindows = showingWindows,
        isPopup = { it.isPopup },
        isDisplayable = { it.isDisplayable },
        ownerOf = { it.owner },
    )

    @Test
    fun windowItselfFocusedIsActive() {
        val mainWindow = FakeWindow()
        assertTrue(mainWindow.isActiveWith(mainWindow))
    }

    @Test
    fun directOwnedPopupKeepsOwnerActive() {
        val mainWindow = FakeWindow()
        val dropDownPopup = FakeWindow(isPopup = true, owner = mainWindow)

        assertTrue(mainWindow.isActiveWith(dropDownPopup))
    }

    @Test
    fun nestedCascadingPopupKeepsOwnerActive() {
        val mainWindow = FakeWindow()
        val topMenu = FakeWindow(isPopup = true, owner = mainWindow)
        val subMenu = FakeWindow(isPopup = true, owner = topMenu)

        assertTrue(mainWindow.isActiveWith(subMenu))
    }

    @Test
    fun ownedSecondaryDialogDeactivatesMainWindowAndActivatesDialog() {
        val mainWindow = FakeWindow()
        val secondaryDialog = FakeWindow(isPopup = false, owner = mainWindow)

        assertFalse(mainWindow.isActiveWith(secondaryDialog))
        assertTrue(secondaryDialog.isActiveWith(secondaryDialog))
    }

    @Test
    fun popupInsideSecondaryDialogKeepsDialogActiveWithoutActivatingMainWindow() {
        val mainWindow = FakeWindow()
        val secondaryDialog = FakeWindow(isPopup = false, owner = mainWindow)
        val dialogDropDown = FakeWindow(isPopup = true, owner = secondaryDialog)

        assertTrue(secondaryDialog.isActiveWith(dialogDropDown))
        assertFalse(mainWindow.isActiveWith(dialogDropDown))
    }

    @Test
    fun externalAppFocusDeactivatesAllWindows() {
        val mainWindow = FakeWindow()
        val secondaryDialog = FakeWindow(isPopup = false, owner = mainWindow)

        assertFalse(mainWindow.isActiveWith(null))
        assertFalse(secondaryDialog.isActiveWith(null))
    }

    @Test
    fun unrelatedWindowOrPopupDoesNotActivateWindow() {
        val mainWindow = FakeWindow()
        val otherWindow = FakeWindow()
        val otherPopup = FakeWindow(isPopup = true, owner = otherWindow)

        assertFalse(mainWindow.isActiveWith(otherWindow))
        assertFalse(mainWindow.isActiveWith(otherPopup))
    }

    @Test
    fun cyclicPopupOwnerChainTerminatesSafely() {
        val mainWindow = FakeWindow()
        val popupA = FakeWindow(isPopup = true)
        val popupB = FakeWindow(isPopup = true, owner = popupA)
        popupA.owner = popupB

        assertFalse(mainWindow.isActiveWith(popupB))
    }

    @Test
    fun providedNonPopupWindowIsReturnedBeforeDisplayable() {
        val mainWindow = FakeWindow(isDisplayable = false)
        assertSame(mainWindow, resolveOwner(providedWindow = mainWindow))
    }

    @Test
    fun providedPopupWindowUnwrapsToNonPopupOwner() {
        val mainWindow = FakeWindow()
        val popup = FakeWindow(isPopup = true, owner = mainWindow)
        assertSame(mainWindow, resolveOwner(providedWindow = popup))
    }

    @Test
    fun activePopupMenuUnwrapsToOwnerWindow() {
        val mainWindow = FakeWindow()
        val popupMenu = FakeWindow(isPopup = true, owner = mainWindow)

        val resolved = resolveOwner(
            providedWindow = null,
            activeWindow = popupMenu,
            focusedWindow = popupMenu,
            showingWindows = listOf(mainWindow, popupMenu),
        )
        assertSame(mainWindow, resolved)
    }

    @Test
    fun nestedCascadingActivePopupUnwrapsToOwningWindow() {
        val mainWindow = FakeWindow()
        val secondaryWindow = FakeWindow(owner = mainWindow)
        val topMenu = FakeWindow(isPopup = true, owner = secondaryWindow)
        val subMenu = FakeWindow(isPopup = true, owner = topMenu)

        val resolved = resolveOwner(
            providedWindow = null,
            activeWindow = subMenu,
            showingWindows = listOf(mainWindow, secondaryWindow, topMenu, subMenu),
        )
        assertSame(secondaryWindow, resolved)
    }

    @Test
    fun orphanActivePopupFallsBackToShowingNonPopupWindow() {
        val mainWindow = FakeWindow()
        val orphanPopup = FakeWindow(isPopup = true, owner = null)

        val resolved = resolveOwner(
            providedWindow = null,
            activeWindow = orphanPopup,
            focusedWindow = orphanPopup,
            showingWindows = listOf(orphanPopup, mainWindow),
        )
        assertSame(mainWindow, resolved)
    }

    @Test
    fun disposedActiveOwnerFallsBackToShowingNonPopupWindow() {
        val disposedWindow = FakeWindow(isDisplayable = false)
        val liveWindow = FakeWindow(isDisplayable = true)
        val popup = FakeWindow(isPopup = true, owner = disposedWindow)

        val resolved = resolveOwner(
            providedWindow = null,
            activeWindow = popup,
            showingWindows = listOf(popup, liveWindow),
        )
        assertSame(liveWindow, resolved)
    }

    @Test
    fun cyclicPopupOwnerChainInOwnerResolutionFallsBackSafely() {
        val mainWindow = FakeWindow()
        val popupA = FakeWindow(isPopup = true)
        val popupB = FakeWindow(isPopup = true, owner = popupA)
        popupA.owner = popupB

        val resolved = resolveOwner(
            providedWindow = null,
            activeWindow = popupB,
            showingWindows = listOf(popupA, popupB, mainWindow),
        )
        assertSame(mainWindow, resolved)
    }

    @Test
    fun disposingPopupMenuDoesNotDisposeSecondaryComposeDialogOwnedByResolvedOwner() {
        if (GraphicsEnvironment.isHeadless()) return

        var error: Throwable? = null
        SwingUtilities.invokeAndWait {
            val mainFrame = JFrame("Main")
            var popupDialog: ComposeDialog? = null
            var secondaryDialog: ComposeDialog? = null
            try {
                mainFrame.setSize(320, 240)
                mainFrame.pack()

                popupDialog = ComposeDialog(
                    owner = mainFrame,
                    modalityType = Dialog.ModalityType.MODELESS,
                ).apply {
                    type = AwtWindow.Type.POPUP
                    pack()
                }

                val resolvedOwner = resolveNonPopupOwnerWindow<AwtWindow>(
                    providedWindow = null,
                    activeWindow = popupDialog,
                    focusedWindow = popupDialog,
                    showingWindows = listOf(mainFrame, popupDialog),
                    isPopup = { it.type == AwtWindow.Type.POPUP },
                    isDisplayable = { it.isDisplayable },
                    ownerOf = { it.owner },
                )
                assertSame(mainFrame, resolvedOwner)

                secondaryDialog = ComposeDialog(
                    owner = resolvedOwner,
                    modalityType = Dialog.ModalityType.DOCUMENT_MODAL,
                )

                // Simulate PopupMenu dismissal immediately after creating the secondary dialog.
                popupDialog.dispose()

                // Must not throw "IllegalArgumentException: ComposeContainer is disposed".
                secondaryDialog.pack()
                secondaryDialog.setBounds(0, 0, 240, 160)
                secondaryDialog.validate()
            } catch (t: Throwable) {
                error = t
            } finally {
                secondaryDialog?.dispose()
                popupDialog?.dispose()
                mainFrame.dispose()
            }
        }
        error?.let { throw it }
    }
}

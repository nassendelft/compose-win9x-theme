package nl.ncaj.theme.win9x

import nl.ncaj.theme.win9x.controls.isWindowOrOwnedPopupFocused
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WindowFocusJvmTest {

    private class FakeWindow(
        val isPopup: Boolean = false,
        var owner: FakeWindow? = null,
    )

    private fun FakeWindow.isActiveWith(focused: FakeWindow?): Boolean =
        isWindowOrOwnedPopupFocused(
            window = this,
            focusedWindow = focused,
            isPopup = { it.isPopup },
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
}

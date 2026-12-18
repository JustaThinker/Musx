package com.musx.player.ui.navigation

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The one back stack the whole app navigates by.
 *
 * Before this, `AppUi` held navigation as four independent flags with a
 * `BackHandler` per flag. The failure modes were real and unavoidable:
 *
 *  - two pages could be on screen at once, because independent booleans cannot
 *    express "only one of these";
 *  - `BackHandler` dispatches to the *innermost enabled* handler, so back could
 *    dismiss the page underneath the visible one;
 *  - the tab a page belonged to was not recorded, so returning from a detail
 *    page had to guess which tab to restore.
 *
 * A stack fixes all three by construction: there is exactly one top, back pops
 * it, and the tab it sits on never changes while overlays are open.
 *
 * The pattern follows the one used by BitChord (`ui/navigation/AppNavigator.kt`),
 * whose own source carries the same reasoning.
 *
 * Usage from a composable:
 * ```
 * val navigator = remember { AppNavigator() }
 * BackHandler(enabled = navigator.canGoBack) { navigator.pop() }
 * ```
 */
@Stable
class AppNavigator(initialTab: MusxTab = MusxTab.EXPLORE) {

    /** The tab at the bottom of the stack. */
    var currentTab: MusxTab by mutableStateOf(initialTab)
        private set

    private val stack = mutableStateListOf<Overlay>()

    /** The overlays above the current tab, bottom-most first. */
    val overlays: List<Overlay> get() = stack

    /** The page currently on screen, or null when the tab itself is showing. */
    val currentOverlay: Overlay? get() = stack.lastOrNull()

    /** True when there is a page to pop. */
    val canGoBack: Boolean get() = stack.isNotEmpty()

    /** Depth of the stack. Zero means the tab is showing. */
    val depth: Int get() = stack.size

    /**
     * Switches tabs.
     *
     * Selecting the tab that is already current pops back to its root — the
     * standard Android and iOS behaviour. Selecting a different tab clears
     * overlays, because an overlay belongs to the tab it was opened from and
     * carrying it across would show a page the new tab never opened.
     */
    fun selectTab(tab: MusxTab) {
        if (tab == currentTab) {
            popToRoot()
            return
        }
        currentTab = tab
        stack.clear()
    }

    /** Pushes a page onto the stack. */
    fun push(overlay: Overlay) {
        // Pushing the page that is already on top is a no-op, so a double tap
        // or a recomposition cannot stack duplicates of the same page.
        if (stack.lastOrNull() == overlay) return
        stack.add(overlay)
    }

    /**
     * Pops the top page.
     *
     * @return true if a page was closed, false if the tab was already showing —
     *   which is the signal for the caller to let the system handle back.
     */
    fun pop(): Boolean {
        if (stack.isEmpty()) return false
        stack.removeAt(stack.lastIndex)
        return true
    }

    /** Closes every page, returning to the current tab. */
    fun popToRoot() {
        stack.clear()
    }

    /**
     * Closes pages until [overlay] is the top one.
     *
     * Used when a detail page opens another detail page and the user returns to
     * a specific ancestor rather than the root.
     */
    fun popTo(overlay: Overlay): Boolean {
        val index = stack.indexOf(overlay)
        if (index < 0) return false
        while (stack.size > index + 1) {
            stack.removeAt(stack.lastIndex)
        }
        return true
    }
}

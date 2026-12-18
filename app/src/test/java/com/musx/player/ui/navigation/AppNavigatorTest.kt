package com.musx.player.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The navigator is the piece that replaced four independent flags and ten back
 * handlers, so its behaviour is worth pinning down: every assertion here is a
 * bug the old flag-based navigation could actually produce.
 */
class AppNavigatorTest {

    @Test
    fun `starts on its tab with an empty stack`() {
        val navigator = AppNavigator()

        assertEquals(MusxTab.EXPLORE, navigator.currentTab)
        assertNull(navigator.currentOverlay)
        assertFalse(navigator.canGoBack)
        assertEquals(0, navigator.depth)
    }

    @Test
    fun `push puts a page on top`() {
        val navigator = AppNavigator()

        navigator.push(Overlay.History)

        assertEquals(Overlay.History, navigator.currentOverlay)
        assertTrue(navigator.canGoBack)
        assertEquals(1, navigator.depth)
    }

    @Test
    fun `only the top page is current when two are pushed`() {
        val navigator = AppNavigator()

        navigator.push(Overlay.History)
        navigator.push(Overlay.SearchResults)

        // The old flags allowed both to be "open" at once.
        assertEquals(Overlay.SearchResults, navigator.currentOverlay)
        assertEquals(2, navigator.depth)
    }

    @Test
    fun `pop closes one page and reports that it did`() {
        val navigator = AppNavigator()
        navigator.push(Overlay.History)
        navigator.push(Overlay.SearchResults)

        assertTrue(navigator.pop())
        assertEquals(Overlay.History, navigator.currentOverlay)

        assertTrue(navigator.pop())
        assertNull(navigator.currentOverlay)
        assertEquals(MusxTab.EXPLORE, navigator.currentTab)
    }

    @Test
    fun `pop on an empty stack returns false so the caller can fall through`() {
        val navigator = AppNavigator()

        assertFalse(navigator.pop())
        assertEquals(0, navigator.depth)
    }

    @Test
    fun `pushing the same page twice does not duplicate it`() {
        val navigator = AppNavigator()

        navigator.push(Overlay.History)
        navigator.push(Overlay.History)

        assertEquals(1, navigator.depth)
    }

    @Test
    fun `switching tab clears overlays it did not open`() {
        val navigator = AppNavigator()
        navigator.push(Overlay.History)

        navigator.selectTab(MusxTab.LIBRARY)

        assertEquals(MusxTab.LIBRARY, navigator.currentTab)
        assertEquals(0, navigator.depth)
        assertFalse(navigator.canGoBack)
    }

    @Test
    fun `reselecting the current tab pops to its root`() {
        val navigator = AppNavigator()
        navigator.push(Overlay.History)
        navigator.push(Overlay.SearchResults)

        navigator.selectTab(MusxTab.EXPLORE)

        assertEquals(MusxTab.EXPLORE, navigator.currentTab)
        assertEquals(0, navigator.depth)
    }

    @Test
    fun `popTo closes pages above the target`() {
        val navigator = AppNavigator()
        val album = Overlay.Detail("MPREb_1", "Album", DetailKind.ALBUM)
        val artist = Overlay.Detail("UC_1", "Artist", DetailKind.ARTIST)

        navigator.push(album)
        navigator.push(artist)

        assertTrue(navigator.popTo(album))
        assertEquals(album, navigator.currentOverlay)
        assertEquals(1, navigator.depth)
    }

    @Test
    fun `popTo an absent page leaves the stack alone`() {
        val navigator = AppNavigator()
        navigator.push(Overlay.History)

        assertFalse(navigator.popTo(Overlay.SearchResults))
        assertEquals(1, navigator.depth)
    }

    @Test
    fun `popToRoot clears everything`() {
        val navigator = AppNavigator()
        navigator.push(Overlay.History)
        navigator.push(Overlay.SettingsSection("playback"))

        navigator.popToRoot()

        assertEquals(0, navigator.depth)
        assertFalse(navigator.canGoBack)
    }
}

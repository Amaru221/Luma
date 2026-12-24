package com.floatingisland.app.overlay

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemUiRulesTest {

    private fun win(
        type: Int = 3, // AccessibilityWindowInfo.TYPE_SYSTEM
        title: String = "",
        pkg: String = "com.android.systemui",
        left: Int = 0,
        top: Int = 0,
        right: Int = 1080,
        bottom: Int = 72,
    ) = SystemUiWindow(type, title, pkg, left, top, right, bottom)

    private fun appWindow(right: Int = 1080, bottom: Int = 1920) =
        SystemUiWindow(1 /* TYPE_APPLICATION */, "Settings", "com.android.settings", 0, 0, right, bottom)

    @Test
    fun `status bar window at the top keeps the island visible`() {
        val state = SystemUiRules.classify(listOf(win(bottom = 72), appWindow()), 1080, 1920)
        assertFalse(state.shadeOpen)
        assertTrue(state.statusBarVisible)
        assertFalse(state.hideIsland)
    }

    @Test
    fun `phone geometry with camera cutout status bar keeps the island visible`() {
        // Nothing A065: 1080x2412, status bar ~110 px tall at the very top.
        val state = SystemUiRules.classify(listOf(win(bottom = 110), appWindow(bottom = 2412)), 1080, 2412)
        assertFalse(state.shadeOpen)
        assertTrue(state.statusBarVisible)
        assertFalse(state.hideIsland)
    }

    @Test
    fun `expanded notification shade covers the screen and hides the island`() {
        // AOSP emulator: while the shade is open the systemui window spans the whole display.
        val shade = win(bottom = 1920)
        val state = SystemUiRules.classify(listOf(shade, appWindow()), 1080, 1920)
        assertTrue(state.shadeOpen)
        assertTrue(state.hideIsland)
        // Quick settings / shade on a tall phone (1080x2412): same full-height window.
        val tall = SystemUiRules.classify(listOf(win(bottom = 2412), appWindow(bottom = 2412)), 1080, 2412)
        assertTrue(tall.shadeOpen)
        assertTrue(tall.hideIsland)
    }

    @Test
    fun `shade titled panel hides the island even when partially expanded`() {
        val half = win(title = "Notification shade", top = 900, bottom = 1920)
        val state = SystemUiRules.classify(listOf(half, appWindow()), 1080, 1920)
        assertTrue(state.shadeOpen)
        assertTrue(state.hideIsland)
    }

    @Test
    fun `immersive or fullscreen apps without a status bar window hide the island`() {
        // Camera / games / fullscreen video: the windows list has the app window but no systemui window.
        val onlyApp = SystemUiRules.classify(listOf(appWindow(right = 1080, bottom = 960)), 1920, 1080)
        assertFalse(onlyApp.shadeOpen)
        assertFalse(onlyApp.statusBarVisible)
        assertTrue(onlyApp.hideIsland)

        // Even an empty list means "no status bar window on screen" (the service guards the very first
        // readings so the island is never hidden before the windows API has proven to work).
        val empty = SystemUiRules.classify(emptyList(), 1080, 1920)
        assertFalse(empty.statusBarVisible)
        assertTrue(empty.hideIsland)
    }

    @Test
    fun `accessibility overlays and other apps are ignored`() {
        val ownOverlay = win(type = 2032 /* TYPE_ACCESSIBILITY_OVERLAY */, title = "FloatingIsland", pkg = "com.floatingisland.app", bottom = 192)
        // Our own fullscreen overlay never counts as system UI: without a status bar window it is immersive.
        val immersive = SystemUiRules.classify(listOf(ownOverlay, appWindow()), 1080, 1920)
        assertFalse(immersive.shadeOpen)
        assertFalse(immersive.statusBarVisible)

        val withBar = SystemUiRules.classify(listOf(ownOverlay, win(bottom = 72), appWindow()), 1080, 1920)
        assertFalse(withBar.shadeOpen)
        assertTrue(withBar.statusBarVisible)
        assertFalse(withBar.hideIsland)

        // A big non-system app window (e.g. a document viewer) is not the shade.
        val bigApp = SystemUiWindow(1, "Gallery", "com.google.android.apps.photos", 0, 0, 1080, 1920)
        val gallery = SystemUiRules.classify(listOf(win(bottom = 72), bigApp), 1080, 1920)
        assertFalse(gallery.shadeOpen)
        assertTrue(gallery.statusBarVisible)
        assertFalse(gallery.hideIsland)
    }

    @Test
    fun `default state keeps the island visible until the service reports otherwise`() {
        val initial = SystemUiState()
        assertFalse(initial.shadeOpen)
        assertTrue(initial.statusBarVisible)
        assertFalse(initial.hideIsland)
    }
}

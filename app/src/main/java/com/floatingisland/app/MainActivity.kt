package com.floatingisland.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.floatingisland.app.overlay.OverlayState
import com.floatingisland.app.ui.demo.DemoScreen
import com.floatingisland.app.ui.home.HomeScreen
import com.floatingisland.app.ui.settings.WhatsNewDialog
import com.floatingisland.app.ui.theme.FloatingIslandTheme
import com.floatingisland.app.update.UpdateManager

class MainActivity : ComponentActivity() {

    /** True only while the test/demo screen is on stage (immersive). The home page is a normal page. */
    private var immersive = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        applySystemBars(immersive = false)
        setContent {
            FloatingIslandTheme {
                AppRoot(onImmersiveChange = { applySystemBars(it) })
            }
        }
    }

    override fun onResume() {
        super.onResume()
        OverlayState.setAppVisible(true)
    }

    override fun onPause() {
        OverlayState.setAppVisible(false)
        super.onPause()
        // Leaving the app: restore the normal system bars for whatever comes next.
        applySystemBars(immersive = false)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applySystemBars(immersive)
    }

    /**
     * Home page: normal edge-to-edge page with the status and navigation bars visible. Demo/tests screen:
     * immersive fullscreen, as before.
     */
    private fun applySystemBars(immersive: Boolean) {
        this.immersive = immersive
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
        if (immersive) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}

@Composable
private fun AppRoot(onImmersiveChange: (Boolean) -> Unit) {
    val context = LocalContext.current
    val whatsNew by UpdateManager.whatsNew.collectAsState()
    var showDemo by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(showDemo) { onImmersiveChange(showDemo) }
    LaunchedEffect(Unit) { UpdateManager.checkWhatsNew(context) }
    if (showDemo) {
        BackHandler { showDemo = false }
        DemoScreen(onBack = { showDemo = false })
    } else {
        HomeScreen(onOpenDemo = { showDemo = true })
    }
    whatsNew?.let { release ->
        WhatsNewDialog(release = release, onDismiss = { UpdateManager.dismissWhatsNew() })
    }
}

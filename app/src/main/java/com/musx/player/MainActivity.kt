package com.musx.player

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.musx.player.data.model.PendingShare
import com.musx.player.data.model.ShareLinks
import com.musx.player.di.MusxGraph
import com.musx.player.ui.AppUi
import com.musx.player.ui.LocalViewModelFactory

class MainActivity : ComponentActivity() {

    /**
     * Owned by [App], not by this Activity, so it survives configuration
     * changes and is shared with every ViewModel.
     */
    private lateinit var graph: MusxGraph

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        graph = (application as App).graph

        handleSharedTrack(intent)
        checkAndRequestPermissions()

        setContent {
            CompositionLocalProvider(
                LocalViewModelFactory provides graph.viewModelFactory
            ) {
                AppUi(
                    youTubeRepository = graph.youTube,
                    preferencesRepository = graph.preferences,
                    playerManager = graph.player,
                )
            }
        }
    }

    /**
     * `launchMode="singleTop"` means an already-running Musx receives the link
     * here instead of in [onCreate].
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleSharedTrack(intent)
    }

    /**
     * Picks up `musx://track/<videoId>`. Only this app registers that scheme, so
     * a shared link always lands here rather than in a browser.
     */
    private fun handleSharedTrack(intent: Intent?) {
        val uri = intent?.data ?: return
        ShareLinks.videoIdFrom(uri)?.let(PendingShare::offer)
    }

    private fun checkAndRequestPermissions() {
        val permissionsToRequest = mutableListOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        if (permissionsToRequest.isNotEmpty()) {
            permissionLauncher.launch(permissionsToRequest.toTypedArray())
        }
    }
}

package com.rootlocalghost.metashread

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.IntentCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rootlocalghost.metashread.ui.AnimatedSplashScreen
import com.rootlocalghost.metashread.ui.ShredderScreen
import com.rootlocalghost.metashread.ui.ShredderUiState
import com.rootlocalghost.metashread.ui.ShredderViewModel
import com.rootlocalghost.metashread.ui.theme.MetaShredTheme
import com.rootlocalghost.metashread.util.RefreshRateUnlocker

class MainActivity : ComponentActivity() {

    private val viewModel: ShredderViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        RefreshRateUnlocker.unlockHighRefreshRate(window)
        super.onCreate(savedInstanceState)

        val isShareIntent = intent?.action == Intent.ACTION_SEND || intent?.action == Intent.ACTION_SEND_MULTIPLE

        if (savedInstanceState == null) {
            handleIncomingIntent(intent)
        }

        setContent {
            MetaShredTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                var showSplash by remember { mutableStateOf(!isShareIntent && uiState is ShredderUiState.Idle) }

                if (showSplash && uiState is ShredderUiState.Idle) {
                    AnimatedSplashScreen(
                        onSplashFinished = { showSplash = false }
                    )
                } else {
                    ShredderScreen(
                        uiState = uiState,
                        onPickUris = { uris -> viewModel.ingestUris(uris) },
                        onToggleRandomize = { viewModel.toggleRandomizeFilenames() },
                        onShareCleanMedia = {
                            viewModel.buildShareIntent(this)?.let { chooser ->
                                startActivity(chooser)
                            }
                        },
                        onSaveCopy = { viewModel.saveCopiesToMediaStore() },
                        onConsumeSaveMessage = { viewModel.consumeSaveMessage() },
                        onReset = { viewModel.clearAndReset() }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        RefreshRateUnlocker.unlockHighRefreshRate(window)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            RefreshRateUnlocker.unlockHighRefreshRate(window)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onDestroy() {
        if (isFinishing) {
            viewModel.purgeCacheOnExit()
        }
        super.onDestroy()
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return

        val uris: List<Uri> = when (intent.action) {
            Intent.ACTION_SEND -> {
                val singleUri = IntentCompat.getParcelableExtra(
                    intent,
                    Intent.EXTRA_STREAM,
                    Uri::class.java
                )
                listOfNotNull(singleUri)
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                IntentCompat.getParcelableArrayListExtra(
                    intent,
                    Intent.EXTRA_STREAM,
                    Uri::class.java
                ).orEmpty()
            }
            else -> emptyList()
        }

        if (uris.isNotEmpty()) {
            viewModel.ingestUris(uris)
        }
    }
}

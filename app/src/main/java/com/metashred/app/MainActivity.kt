package com.metashred.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.metashred.app.ui.ShredderScreen
import com.metashred.app.ui.ShredderViewModel
import com.metashred.app.ui.theme.MetaShredTheme

class MainActivity : ComponentActivity() {

    private val viewModel: ShredderViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) {
            handleIncomingIntent(intent)
        }

        setContent {
            MetaShredTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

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

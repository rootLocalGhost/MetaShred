package com.rootlocalghost.metashred.ui

import android.app.Application
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rootlocalghost.metashred.data.AppPreferencesRepository
import com.rootlocalghost.metashred.data.AppPreferencesState
import com.rootlocalghost.metashred.data.FontChoice
import com.rootlocalghost.metashred.data.ThemeMode
import com.rootlocalghost.metashred.domain.ChangelogParser
import com.rootlocalghost.metashred.domain.ChangelogRelease
import com.rootlocalghost.metashred.domain.MediaKind
import com.rootlocalghost.metashred.domain.MetadataShredder
import com.rootlocalghost.metashred.domain.ShreddedItemResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.FileInputStream

sealed interface ShredderUiState {
    data object Idle : ShredderUiState

    data class Processing(
        val totalCount: Int,
        val completedCount: Int
    ) : ShredderUiState

    data class Review(
        val items: List<ShreddedItemResult>,
        val randomizeFilenames: Boolean = true,
        val isSaving: Boolean = false,
        val saveMessage: String? = null
    ) : ShredderUiState {
        val supportedItems: List<ShreddedItemResult>
            get() = items.filter { it.isSupported && it.shreddedFile != null }

        val totalWipedTags: Int
            get() = items.sumOf { it.wipedTags.size }
    }
}

class ShredderViewModel(application: Application) : AndroidViewModel(application) {

    private val shredder = MetadataShredder(application.applicationContext)
    private val preferencesRepository = AppPreferencesRepository(application.applicationContext)

    private val _uiState = MutableStateFlow<ShredderUiState>(ShredderUiState.Idle)
    val uiState: StateFlow<ShredderUiState> = _uiState.asStateFlow()

    val preferences: StateFlow<AppPreferencesState> = preferencesRepository.state

    private val _changelog = MutableStateFlow<List<ChangelogRelease>>(emptyList())
    val changelog: StateFlow<List<ChangelogRelease>> = _changelog.asStateFlow()

    init {
        // Remove leftover cache files from previous process kills.
        viewModelScope.launch(Dispatchers.IO) {
            shredder.purgeShreddedCache()
            loadChangelog()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        preferencesRepository.setThemeMode(mode)
    }

    fun setDynamicColor(enabled: Boolean) {
        preferencesRepository.setDynamicColor(enabled)
    }

    fun setFontChoice(choice: FontChoice) {
        preferencesRepository.setFontChoice(choice)
    }

    private fun loadChangelog() {
        val releases = runCatching {
            getApplication<Application>().assets.open("CHANGELOG.md").bufferedReader().use { reader ->
                ChangelogParser.parse(reader.readText())
            }
        }.getOrDefault(emptyList())
        _changelog.value = releases
    }

    fun ingestUris(uris: List<Uri>) {
        if (uris.isEmpty()) return

        viewModelScope.launch {
            _uiState.value = ShredderUiState.Processing(
                totalCount = uris.size,
                completedCount = 0
            )

            val results = shredder.shredBatch(
                uris = uris,
                randomizeFilenames = true,
                onProgress = { completed ->
                    _uiState.update { current ->
                        if (current is ShredderUiState.Processing) {
                            current.copy(completedCount = completed)
                        } else {
                            current
                        }
                    }
                }
            )

            _uiState.value = ShredderUiState.Review(
                items = results,
                randomizeFilenames = true
            )
        }
    }

    fun toggleRandomizeFilenames() {
        val current = _uiState.value as? ShredderUiState.Review ?: return
        val nextRandomize = !current.randomizeFilenames

        viewModelScope.launch(Dispatchers.IO) {
            val updatedItems = shredder.applyFilenamePreference(
                items = current.items,
                randomizeFilenames = nextRandomize
            )
            _uiState.update { state ->
                if (state is ShredderUiState.Review) {
                    state.copy(
                        items = updatedItems,
                        randomizeFilenames = nextRandomize
                    )
                } else {
                    state
                }
            }
        }
    }

    fun buildShareIntent(context: Context): Intent? {
        val current = _uiState.value as? ShredderUiState.Review ?: return null
        val shareable = current.supportedItems
        if (shareable.isEmpty()) return null

        val authority = "${context.packageName}.fileprovider"
        val uris = ArrayList<Uri>(shareable.size)
        for (item in shareable) {
            val file = item.shreddedFile ?: continue
            if (file.exists()) {
                uris.add(FileProvider.getUriForFile(context, authority, file))
            }
        }
        if (uris.isEmpty()) return null

        val mimeType = resolveCommonMimeType(shareable)
        val baseIntent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = shareable.first().mimeType
                putExtra(Intent.EXTRA_STREAM, uris.first())
                clipData = ClipData.newUri(context.contentResolver, "Clean Media", uris.first())
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = mimeType
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                val clip = ClipData.newUri(context.contentResolver, "Clean Media", uris.first())
                for (i in 1 until uris.size) {
                    clip.addItem(ClipData.Item(uris[i]))
                }
                clipData = clip
            }
        }

        baseIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return Intent.createChooser(baseIntent, "Share Clean Media").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun saveCopiesToMediaStore() {
        val current = _uiState.value as? ShredderUiState.Review ?: return
        if (current.isSaving) return
        val targets = current.supportedItems
        if (targets.isEmpty()) return

        viewModelScope.launch {
            _uiState.update { state ->
                if (state is ShredderUiState.Review) {
                    state.copy(isSaving = true, saveMessage = null)
                } else {
                    state
                }
            }

            val savedCount = withContext(Dispatchers.IO) {
                var count = 0
                val resolver = getApplication<Application>().contentResolver
                for (item in targets) {
                    val file = item.shreddedFile ?: continue
                    if (!file.exists()) continue

                    val (collectionUri, relativePath) = when (item.mediaKind) {
                        MediaKind.IMAGE -> {
                            val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                            } else {
                                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                            }
                            uri to "${Environment.DIRECTORY_PICTURES}/MetaShred"
                        }
                        MediaKind.VIDEO -> {
                            val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                            } else {
                                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                            }
                            uri to "${Environment.DIRECTORY_MOVIES}/MetaShred"
                        }
                        MediaKind.AUDIO -> {
                            val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                            } else {
                                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                            }
                            uri to "${Environment.DIRECTORY_MUSIC}/MetaShred"
                        }
                        MediaKind.UNSUPPORTED -> {
                            val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                            } else {
                                MediaStore.Files.getContentUri("external")
                            }
                            uri to "${Environment.DIRECTORY_DOWNLOADS}/MetaShred"
                        }
                    }

                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
                        put(MediaStore.MediaColumns.MIME_TYPE, item.mimeType)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                            put(MediaStore.MediaColumns.IS_PENDING, 1)
                        }
                    }

                    val insertedUri = runCatching { resolver.insert(collectionUri, values) }.getOrNull()
                    if (insertedUri != null) {
                        val copied = runCatching {
                            resolver.openOutputStream(insertedUri)?.use { rawOut ->
                                BufferedOutputStream(rawOut, 64 * 1024).use { out ->
                                    BufferedInputStream(FileInputStream(file), 64 * 1024).use { input ->
                                        input.copyTo(out)
                                    }
                                }
                            } ?: return@runCatching false
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                val doneValues = ContentValues().apply {
                                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                                }
                                resolver.update(insertedUri, doneValues, null, null)
                            }
                            true
                        }.getOrDefault(false)

                        if (copied) {
                            count++
                        } else {
                            runCatching { resolver.delete(insertedUri, null, null) }.getOrNull()
                        }
                    }
                }
                count
            }

            val message = if (savedCount > 0) {
                if (savedCount == 1) "Saved clean copy to device" else "Saved $savedCount clean copies to device"
            } else {
                "Could not save to MediaStore"
            }

            _uiState.update { state ->
                if (state is ShredderUiState.Review) {
                    state.copy(isSaving = false, saveMessage = message)
                } else {
                    state
                }
            }
        }
    }

    fun consumeSaveMessage() {
        _uiState.update { state ->
            if (state is ShredderUiState.Review) {
                state.copy(saveMessage = null)
            } else {
                state
            }
        }
    }

    fun clearAndReset() {
        shredder.purgeShreddedCache()
        _uiState.value = ShredderUiState.Idle
    }

    fun purgeCacheOnExit() {
        shredder.purgeShreddedCache()
    }

    override fun onCleared() {
        super.onCleared()
        shredder.purgeShreddedCache()
    }

    private fun resolveCommonMimeType(items: List<ShreddedItemResult>): String {
        val distinctPrefixes = items.map { it.mimeType.substringBefore('/') }.distinct()
        return if (distinctPrefixes.size == 1) {
            "${distinctPrefixes.first()}/*"
        } else {
            "*/*"
        }
    }
}

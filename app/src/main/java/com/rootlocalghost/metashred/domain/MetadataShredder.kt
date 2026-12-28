package com.rootlocalghost.metashred.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.security.SecureRandom
import java.util.Collections
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

enum class MediaKind {
    IMAGE,
    VIDEO,
    AUDIO,
    UNSUPPORTED
}

data class MetadataTag(
    val category: String,
    val label: String,
    val value: String
)

data class ShreddedItemResult(
    val id: String = UUID.randomUUID().toString(),
    val sourceUri: Uri,
    val originalFileName: String,
    val randomizedFileName: String,
    val extension: String,
    val mimeType: String,
    val mediaKind: MediaKind,
    val shreddedFile: File?,
    val originalSizeBytes: Long,
    val shreddedSizeBytes: Long,
    val wipedTags: List<MetadataTag>,
    val isSupported: Boolean,
    val errorMessage: String? = null
) {
    fun currentFileName(randomize: Boolean): String =
        shreddedFile?.name ?: if (randomize) randomizedFileName else originalFileName
}

class MetadataShredder(private val context: Context) {

    private val secureRandom = SecureRandom()
    private val shreddedDir: File
        get() = File(context.cacheDir, SHREDDED_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    suspend fun shredBatch(
        uris: List<Uri>,
        randomizeFilenames: Boolean,
        onProgress: (completed: Int) -> Unit
    ): List<ShreddedItemResult> = withContext(Dispatchers.IO) {
        purgeShreddedCache()
        val usedNames = Collections.synchronizedSet(mutableSetOf<String>())
        val completedCount = AtomicInteger(0)
        val parallelism = Runtime.getRuntime().availableProcessors().coerceIn(2, MAX_PARALLEL_JOBS)
        val semaphore = Semaphore(parallelism)

        coroutineScope {
            uris.map { uri ->
                async {
                    semaphore.withPermit {
                        currentCoroutineContext().ensureActive()
                        val result = shredSingle(uri, randomizeFilenames, usedNames)
                        onProgress(completedCount.incrementAndGet())
                        result
                    }
                }
            }.awaitAll()
        }
    }

    fun applyFilenamePreference(
        items: List<ShreddedItemResult>,
        randomizeFilenames: Boolean
    ): List<ShreddedItemResult> {
        val dir = shreddedDir
        val usedNames = mutableSetOf<String>()

        return items.map { item ->
            val currentFile = item.shreddedFile
            if (!item.isSupported || currentFile == null || !currentFile.exists()) {
                return@map item
            }

            val desiredName = if (randomizeFilenames) {
                item.randomizedFileName
            } else {
                ensureUniqueFileName(
                    sanitizeFileName(item.originalFileName, item.extension),
                    item.extension,
                    usedNames
                )
            }
            usedNames.add(desiredName.lowercase(Locale.US))

            if (currentFile.name == desiredName) {
                return@map item
            }

            val targetFile = resolveSafeOutputFile(dir, desiredName) ?: return@map item
            val renamed = if (targetFile.exists()) {
                currentFile
            } else if (currentFile.renameTo(targetFile)) {
                targetFile
            } else {
                currentFile
            }
            item.copy(shreddedFile = renamed)
        }
    }

    fun purgeShreddedCache() {
        val dir = File(context.cacheDir, SHREDDED_DIR_NAME)
        if (dir.exists()) {
            dir.listFiles()?.forEach { it.deleteRecursively() }
        }
    }

    private fun shredSingle(
        uri: Uri,
        randomizeFilenames: Boolean,
        usedNames: MutableSet<String>
    ): ShreddedItemResult {
        val (rawName, sizeBytes) = queryFileDetails(uri)
        val detectedMime = resolveMimeType(uri, rawName)
        val extension = resolveExtension(rawName, detectedMime)
        val originalName = sanitizeFileName(rawName, extension)
        val randomName = generateRandomFileName(extension)
        val mediaKind = classifyMediaKind(detectedMime, extension)

        if (mediaKind == MediaKind.UNSUPPORTED) {
            return ShreddedItemResult(
                sourceUri = uri,
                originalFileName = originalName,
                randomizedFileName = randomName,
                extension = extension,
                mimeType = detectedMime,
                mediaKind = MediaKind.UNSUPPORTED,
                shreddedFile = null,
                originalSizeBytes = sizeBytes,
                shreddedSizeBytes = 0L,
                wipedTags = emptyList(),
                isSupported = false,
                errorMessage = buildUnsupportedMessage(extension, detectedMime)
            )
        }

        val initialTargetName = synchronized(usedNames) {
            val chosen = if (randomizeFilenames) {
                randomName
            } else {
                ensureUniqueFileName(originalName, extension, usedNames)
            }
            usedNames.add(chosen.lowercase(Locale.US))
            chosen
        }

        return when (mediaKind) {
            MediaKind.IMAGE -> shredImage(
                uri = uri,
                originalName = originalName,
                randomName = randomName,
                targetName = initialTargetName,
                extension = extension,
                mimeType = detectedMime,
                originalSizeBytes = sizeBytes
            )
            MediaKind.AUDIO -> {
                when (extension.lowercase(Locale.US)) {
                    "mp3" -> shredMp3(
                        uri, originalName, randomName, initialTargetName, extension, detectedMime, sizeBytes
                    )
                    "flac" -> shredFlac(
                        uri, originalName, randomName, initialTargetName, extension, detectedMime, sizeBytes
                    )
                    "wav" -> shredWav(
                        uri, originalName, randomName, initialTargetName, extension, detectedMime, sizeBytes
                    )
                    else -> shredMediaContainer(
                        uri = uri,
                        originalName = originalName,
                        randomName = randomName,
                        targetName = initialTargetName,
                        extension = extension,
                        mimeType = detectedMime,
                        mediaKind = mediaKind,
                        originalSizeBytes = sizeBytes
                    )
                }
            }
            MediaKind.VIDEO -> shredMediaContainer(
                uri = uri,
                originalName = originalName,
                randomName = randomName,
                targetName = initialTargetName,
                extension = extension,
                mimeType = detectedMime,
                mediaKind = mediaKind,
                originalSizeBytes = sizeBytes
            )
            MediaKind.UNSUPPORTED -> error("Handled above")
        }
    }

    private fun shredImage(
        uri: Uri,
        originalName: String,
        randomName: String,
        targetName: String,
        extension: String,
        mimeType: String,
        originalSizeBytes: Long
    ): ShreddedItemResult {
        val wipedTags = mutableListOf<MetadataTag>()
        var orientation = ExifInterface.ORIENTATION_NORMAL

        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val exif = ExifInterface(input)
                orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
                wipedTags.addAll(extractImageMetadata(exif))
            }
        } catch (_: Exception) {
            // If EXIF parsing fails on a malformed header, proceed with pixel-level decode/re-encode
        }

        val isJpeg = mimeType.equals("image/jpeg", ignoreCase = true) ||
            extension.equals("jpg", ignoreCase = true) ||
            extension.equals("jpeg", ignoreCase = true)
        val canUseLosslessJpegStrip = isJpeg &&
            (orientation == ExifInterface.ORIENTATION_NORMAL ||
                orientation == ExifInterface.ORIENTATION_UNDEFINED)

        if (canUseLosslessJpegStrip) {
            val outFile = resolveSafeOutputFile(shreddedDir, targetName)
            if (outFile != null) {
                val stripResult = runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(outFile).use { fos ->
                            BinaryMetadataStrippers.stripJpegSegments(input, fos)
                        }
                    }
                }.getOrNull()

                if (stripResult != null && outFile.exists() && outFile.length() > 0L) {
                    val tags = if (wipedTags.isNotEmpty()) {
                        wipedTags
                    } else {
                        stripResult.removedLabels.map { MetadataTag("JPEG Segment", it, "Removed") }
                    }
                    return ShreddedItemResult(
                        sourceUri = uri,
                        originalFileName = originalName,
                        randomizedFileName = randomName,
                        extension = "jpg",
                        mimeType = "image/jpeg",
                        mediaKind = MediaKind.IMAGE,
                        shreddedFile = outFile,
                        originalSizeBytes = originalSizeBytes,
                        shreddedSizeBytes = outFile.length(),
                        wipedTags = tags,
                        isSupported = true
                    )
                }
                outFile.delete()
            }
        }

        val decodedBitmap = try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, bounds)
            }
            val sampleSize = calculateInSampleSize(
                width = bounds.outWidth,
                height = bounds.outHeight,
                maxDimension = MAX_IMAGE_DIMENSION,
                maxPixels = MAX_IMAGE_PIXELS
            )
            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOptions)
            }
        } catch (e: Exception) {
            return ShreddedItemResult(
                sourceUri = uri,
                originalFileName = originalName,
                randomizedFileName = randomName,
                extension = extension,
                mimeType = mimeType,
                mediaKind = MediaKind.IMAGE,
                shreddedFile = null,
                originalSizeBytes = originalSizeBytes,
                shreddedSizeBytes = 0L,
                wipedTags = wipedTags,
                isSupported = false,
                errorMessage = "Cannot decode image: ${e.localizedMessage ?: "corrupted stream"}"
            )
        }

        if (decodedBitmap == null) {
            return ShreddedItemResult(
                sourceUri = uri,
                originalFileName = originalName,
                randomizedFileName = randomName,
                extension = extension,
                mimeType = mimeType,
                mediaKind = MediaKind.IMAGE,
                shreddedFile = null,
                originalSizeBytes = originalSizeBytes,
                shreddedSizeBytes = 0L,
                wipedTags = wipedTags,
                isSupported = false,
                errorMessage = "Unsupported or corrupted image format."
            )
        }

        val orientedBitmap = applyExifOrientation(decodedBitmap, orientation)
        if (orientedBitmap !== decodedBitmap) {
            decodedBitmap.recycle()
        }

        val (compressFormat, finalExt, finalMime) = resolveImageEncodeSpec(mimeType, extension)
        val finalRandomName = if (finalExt == extension) {
            randomName
        } else {
            "${randomName.substringBeforeLast('.')}.$finalExt"
        }
        val finalTargetName = if (targetName.endsWith(".$finalExt", ignoreCase = true)) {
            targetName
        } else {
            "${targetName.substringBeforeLast('.')}.$finalExt"
        }

        val outFile = resolveSafeOutputFile(shreddedDir, finalTargetName)
            ?: return ShreddedItemResult(
                sourceUri = uri,
                originalFileName = originalName,
                randomizedFileName = finalRandomName,
                extension = finalExt,
                mimeType = finalMime,
                mediaKind = MediaKind.IMAGE,
                shreddedFile = null,
                originalSizeBytes = originalSizeBytes,
                shreddedSizeBytes = 0L,
                wipedTags = wipedTags,
                isSupported = false,
                errorMessage = "Output path validation failed."
            )
        try {
            BufferedOutputStream(FileOutputStream(outFile), IO_BUFFER_BYTES).use { fos ->
                val quality = if (compressFormat == Bitmap.CompressFormat.PNG) 100 else 96
                val success = orientedBitmap.compress(compressFormat, quality, fos)
                if (!success) {
                    throw IllegalStateException("Bitmap compression failed")
                }
            }
        } catch (e: Exception) {
            outFile.delete()
            return ShreddedItemResult(
                sourceUri = uri,
                originalFileName = originalName,
                randomizedFileName = finalRandomName,
                extension = finalExt,
                mimeType = finalMime,
                mediaKind = MediaKind.IMAGE,
                shreddedFile = null,
                originalSizeBytes = originalSizeBytes,
                shreddedSizeBytes = 0L,
                wipedTags = wipedTags,
                isSupported = false,
                errorMessage = "Failed to write clean image: ${e.localizedMessage ?: "I/O error"}"
            )
        } finally {
            orientedBitmap.recycle()
        }

        return ShreddedItemResult(
            sourceUri = uri,
            originalFileName = originalName,
            randomizedFileName = finalRandomName,
            extension = finalExt,
            mimeType = finalMime,
            mediaKind = MediaKind.IMAGE,
            shreddedFile = outFile,
            originalSizeBytes = originalSizeBytes,
            shreddedSizeBytes = outFile.length(),
            wipedTags = wipedTags,
            isSupported = true
        )
    }

    private fun shredMediaContainer(
        uri: Uri,
        originalName: String,
        randomName: String,
        targetName: String,
        extension: String,
        mimeType: String,
        mediaKind: MediaKind,
        originalSizeBytes: Long
    ): ShreddedItemResult {
        val wipedTags = mutableListOf<MetadataTag>()
        var rotationDegrees = 0

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            wipedTags.addAll(extractContainerMetadata(retriever))
            rotationDegrees = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                ?.toIntOrNull() ?: 0
        } catch (_: Exception) {
            // Continue to MediaExtractor remux even if retriever misses optional atoms
        } finally {
            runCatching { retriever.release() }.getOrNull()
        }

        val muxerFormat = resolveMuxerOutputFormat(mimeType, extension)
        if (muxerFormat == null) {
            return ShreddedItemResult(
                sourceUri = uri,
                originalFileName = originalName,
                randomizedFileName = randomName,
                extension = extension,
                mimeType = mimeType,
                mediaKind = mediaKind,
                shreddedFile = null,
                originalSizeBytes = originalSizeBytes,
                shreddedSizeBytes = 0L,
                wipedTags = wipedTags,
                isSupported = false,
                errorMessage = buildUnsupportedMessage(extension, mimeType)
            )
        }

        // Capture Android / QuickTime custom metadata keys (for example, com.android.*) from the source stream.
        val sourceCustomKeys = runCatching {
            val tmpCopy = File.createTempFile("scan_", ".$extension", shreddedDir)
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tmpCopy).use { out -> input.copyTo(out) }
                }
                BinaryMetadataStrippers.scanMp4MetadataKeys(tmpCopy)
            } finally {
                tmpCopy.delete()
            }
        }.getOrDefault(emptyList())
        sourceCustomKeys.forEach { key ->
            wipedTags.add(MetadataTag("Container Atoms", key, "Removed"))
        }

        val outFile = resolveSafeOutputFile(shreddedDir, targetName)
            ?: return ShreddedItemResult(
                sourceUri = uri,
                originalFileName = originalName,
                randomizedFileName = randomName,
                extension = extension,
                mimeType = mimeType,
                mediaKind = mediaKind,
                shreddedFile = null,
                originalSizeBytes = originalSizeBytes,
                shreddedSizeBytes = 0L,
                wipedTags = wipedTags,
                isSupported = false,
                errorMessage = "Output path validation failed."
            )
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null

        try {
            extractor.setDataSource(context, uri, null)
            muxer = MediaMuxer(outFile.absolutePath, muxerFormat)

            if (mediaKind == MediaKind.VIDEO && rotationDegrees != 0) {
                muxer.setOrientationHint(rotationDegrees)
            }

            val trackIndexMap = mutableMapOf<Int, Int>()
            var maxBufferSize = DEFAULT_BUFFER_SIZE

            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val trackMime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (trackMime.startsWith("video/") || trackMime.startsWith("audio/")) {
                    val muxerTrackIndex = muxer.addTrack(format)
                    trackIndexMap[i] = muxerTrackIndex
                    extractor.selectTrack(i)
                    if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                        val trackMax = format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
                        if (trackMax in 1..MAX_MUXER_BUFFER_BYTES && trackMax > maxBufferSize) {
                            maxBufferSize = trackMax
                        }
                    }
                }
            }

            if (trackIndexMap.isEmpty()) {
                throw IllegalStateException("No supported audio or video tracks found in container.")
            }

            muxer.start()

            val buffer = ByteBuffer.allocateDirect(maxBufferSize)
            val bufferInfo = MediaCodec.BufferInfo()

            while (true) {
                buffer.clear()
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break

                val sourceTrackIndex = extractor.sampleTrackIndex
                val targetTrackIndex = trackIndexMap[sourceTrackIndex]
                if (targetTrackIndex != null) {
                    bufferInfo.offset = 0
                    bufferInfo.size = sampleSize
                    bufferInfo.presentationTimeUs = extractor.sampleTime
                    @Suppress("WrongConstant")
                    bufferInfo.flags = extractor.sampleFlags
                    muxer.writeSampleData(targetTrackIndex, buffer, bufferInfo)
                }
                extractor.advance()
            }

            muxer.stop()
        } catch (e: Exception) {
            outFile.delete()
            return ShreddedItemResult(
                sourceUri = uri,
                originalFileName = originalName,
                randomizedFileName = randomName,
                extension = extension,
                mimeType = mimeType,
                mediaKind = mediaKind,
                shreddedFile = null,
                originalSizeBytes = originalSizeBytes,
                shreddedSizeBytes = 0L,
                wipedTags = wipedTags,
                isSupported = false,
                errorMessage = "Container remux failed (${extension.uppercase(Locale.US)}): " +
                    (e.localizedMessage ?: "unsupported codec or track layout")
            )
        } finally {
            runCatching { muxer?.release() }.getOrNull()
            runCatching { extractor.release() }.getOrNull()
        }

        // Second-pass in-place wipe for MP4/MOV/M4A/3GP `meta`, `udta`, and `uuid` boxes.
        if (muxerFormat == MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4 ||
            muxerFormat == MediaMuxer.OutputFormat.MUXER_OUTPUT_3GPP
        ) {
            val secondPass = runCatching {
                BinaryMetadataStrippers.stripMp4MetadataAtomsInPlace(outFile)
            }.getOrNull()
            val existingLabels = wipedTags.map { it.label }.toSet()
            secondPass?.removedLabels
                ?.filter { it !in existingLabels }
                ?.forEach { label ->
                    wipedTags.add(MetadataTag("Container Atoms", label, "Removed"))
                }
        }

        return ShreddedItemResult(
            sourceUri = uri,
            originalFileName = originalName,
            randomizedFileName = randomName,
            extension = extension,
            mimeType = mimeType,
            mediaKind = mediaKind,
            shreddedFile = outFile,
            originalSizeBytes = originalSizeBytes,
            shreddedSizeBytes = outFile.length(),
            wipedTags = wipedTags,
            isSupported = true
        )
    }

    private fun extractImageMetadata(exif: ExifInterface): List<MetadataTag> {
        val tags = mutableListOf<MetadataTag>()

        val latLong = exif.latLong
        if (latLong != null) {
            tags.add(
                MetadataTag(
                    category = "GPS",
                    label = "GPS Coordinates",
                    value = String.format(Locale.US, "%.5f, %.5f", latLong[0], latLong[1])
                )
            )
        } else {
            exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE)?.let {
                tags.add(MetadataTag("GPS", "GPS Latitude", it))
            }
            exif.getAttribute(ExifInterface.TAG_GPS_LONGITUDE)?.let {
                tags.add(MetadataTag("GPS", "GPS Longitude", it))
            }
        }

        exif.getAttribute(ExifInterface.TAG_GPS_ALTITUDE)?.let {
            tags.add(MetadataTag("GPS", "GPS Altitude", it))
        }
        exif.getAttribute(ExifInterface.TAG_GPS_DATESTAMP)?.let {
            tags.add(MetadataTag("GPS", "GPS Datestamp", it))
        }
        exif.getAttribute(ExifInterface.TAG_GPS_TIMESTAMP)?.let {
            tags.add(MetadataTag("GPS", "GPS Timestamp", it))
        }

        val cameraSpecs = listOf(
            ExifInterface.TAG_MAKE to "Camera Make",
            ExifInterface.TAG_MODEL to "Camera Model",
            ExifInterface.TAG_LENS_MAKE to "Lens Make",
            ExifInterface.TAG_LENS_MODEL to "Lens Model",
            ExifInterface.TAG_BODY_SERIAL_NUMBER to "Body Serial",
            ExifInterface.TAG_LENS_SERIAL_NUMBER to "Lens Serial",
            ExifInterface.TAG_CAMERA_OWNER_NAME to "Owner Name"
        )
        cameraSpecs.forEach { (tag, label) ->
            exif.getAttribute(tag)?.takeIf { it.isNotBlank() }?.let {
                tags.add(MetadataTag("Camera", label, it.trim()))
            }
        }

        val timestamps = listOf(
            ExifInterface.TAG_DATETIME_ORIGINAL to "Original Timestamp",
            ExifInterface.TAG_DATETIME_DIGITIZED to "Digitized Timestamp",
            ExifInterface.TAG_DATETIME to "File Timestamp",
            ExifInterface.TAG_OFFSET_TIME_ORIGINAL to "Timezone Offset"
        )
        timestamps.forEach { (tag, label) ->
            exif.getAttribute(tag)?.takeIf { it.isNotBlank() }?.let {
                tags.add(MetadataTag("Timestamp", label, it.trim()))
            }
        }

        val softwareAndAuthor = listOf(
            ExifInterface.TAG_SOFTWARE to "Software",
            ExifInterface.TAG_ARTIST to "Artist",
            ExifInterface.TAG_COPYRIGHT to "Copyright",
            ExifInterface.TAG_IMAGE_DESCRIPTION to "Description",
            ExifInterface.TAG_USER_COMMENT to "User Comment"
        )
        softwareAndAuthor.forEach { (tag, label) ->
            exif.getAttribute(tag)?.takeIf { it.isNotBlank() }?.let {
                tags.add(MetadataTag("Software / XMP", label, it.trim()))
            }
        }

        exif.getAttributeBytes(ExifInterface.TAG_XMP)?.let { xmpBytes ->
            if (xmpBytes.isNotEmpty()) {
                tags.add(
                    MetadataTag(
                        category = "Software / XMP",
                        label = "XMP Packet",
                        value = "${xmpBytes.size} bytes embedded XML"
                    )
                )
            }
        }

        exif.getAttributeBytes(ExifInterface.TAG_MAKER_NOTE)?.let { noteBytes ->
            if (noteBytes.isNotEmpty()) {
                tags.add(
                    MetadataTag(
                        category = "Camera",
                        label = "MakerNote",
                        value = "${noteBytes.size} bytes proprietary data"
                    )
                )
            }
        }

        if (exif.hasThumbnail()) {
            tags.add(
                MetadataTag(
                    category = "Thumbnail",
                    label = "Embedded EXIF Thumbnail",
                    value = "Removed"
                )
            )
        }

        return tags
    }

    private fun extractContainerMetadata(retriever: MediaMetadataRetriever): List<MetadataTag> {
        val tags = mutableListOf<MetadataTag>()
        val keys = listOf(
            Triple(MediaMetadataRetriever.METADATA_KEY_LOCATION, "GPS", "Location Atom (©xyz)"),
            Triple(MediaMetadataRetriever.METADATA_KEY_DATE, "Timestamp", "Creation Date"),
            Triple(MediaMetadataRetriever.METADATA_KEY_WRITER, "Container Atoms", "Encoder / Writer"),
            Triple(MediaMetadataRetriever.METADATA_KEY_AUTHOR, "Container Atoms", "Author"),
            Triple(MediaMetadataRetriever.METADATA_KEY_ARTIST, "Container Atoms", "Artist"),
            Triple(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST, "Container Atoms", "Album Artist"),
            Triple(MediaMetadataRetriever.METADATA_KEY_ALBUM, "Container Atoms", "Album"),
            Triple(MediaMetadataRetriever.METADATA_KEY_TITLE, "Container Atoms", "Title"),
            Triple(MediaMetadataRetriever.METADATA_KEY_GENRE, "Container Atoms", "Genre")
        )

        keys.forEach { (key, category, label) ->
            retriever.extractMetadata(key)?.takeIf { it.isNotBlank() }?.let { value ->
                tags.add(MetadataTag(category, label, value.trim()))
            }
        }
        return tags
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                matrix.setRotate(180f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
            else -> return bitmap
        }

        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun shredMp3(
        uri: Uri,
        originalName: String,
        randomName: String,
        targetName: String,
        extension: String,
        mimeType: String,
        originalSizeBytes: Long
    ): ShreddedItemResult {
        val outFile = resolveSafeOutputFile(shreddedDir, targetName)
            ?: return unsupportedResult(uri, originalName, randomName, extension, mimeType, MediaKind.AUDIO, originalSizeBytes, "Output path validation failed.")
        return runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw IllegalStateException("Cannot read MP3 stream")
            val result = BinaryMetadataStrippers.stripMp3Metadata(bytes, outFile)
            ShreddedItemResult(
                sourceUri = uri,
                originalFileName = originalName,
                randomizedFileName = randomName,
                extension = "mp3",
                mimeType = "audio/mpeg",
                mediaKind = MediaKind.AUDIO,
                shreddedFile = outFile,
                originalSizeBytes = originalSizeBytes,
                shreddedSizeBytes = outFile.length(),
                wipedTags = result.removedLabels.map { MetadataTag("Audio Tag", it, "Removed") },
                isSupported = true
            )
        }.getOrElse { e ->
            outFile.delete()
            unsupportedResult(uri, originalName, randomName, extension, mimeType, MediaKind.AUDIO, originalSizeBytes, "MP3 strip failed: ${e.localizedMessage ?: "I/O error"}")
        }
    }

    private fun shredFlac(
        uri: Uri,
        originalName: String,
        randomName: String,
        targetName: String,
        extension: String,
        mimeType: String,
        originalSizeBytes: Long
    ): ShreddedItemResult {
        val outFile = resolveSafeOutputFile(shreddedDir, targetName)
            ?: return unsupportedResult(uri, originalName, randomName, extension, mimeType, MediaKind.AUDIO, originalSizeBytes, "Output path validation failed.")
        return runCatching {
            val result = context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { fos ->
                    BinaryMetadataStrippers.stripFlacMetadata(input, fos)
                }
            } ?: throw IllegalStateException("Invalid FLAC container")
            ShreddedItemResult(
                sourceUri = uri,
                originalFileName = originalName,
                randomizedFileName = randomName,
                extension = "flac",
                mimeType = "audio/flac",
                mediaKind = MediaKind.AUDIO,
                shreddedFile = outFile,
                originalSizeBytes = originalSizeBytes,
                shreddedSizeBytes = outFile.length(),
                wipedTags = result.removedLabels.map { MetadataTag("FLAC Block", it, "Removed") },
                isSupported = true
            )
        }.getOrElse { e ->
            outFile.delete()
            unsupportedResult(uri, originalName, randomName, extension, mimeType, MediaKind.AUDIO, originalSizeBytes, "FLAC strip failed: ${e.localizedMessage ?: "invalid container"}")
        }
    }

    private fun shredWav(
        uri: Uri,
        originalName: String,
        randomName: String,
        targetName: String,
        extension: String,
        mimeType: String,
        originalSizeBytes: Long
    ): ShreddedItemResult {
        val outFile = resolveSafeOutputFile(shreddedDir, targetName)
            ?: return unsupportedResult(uri, originalName, randomName, extension, mimeType, MediaKind.AUDIO, originalSizeBytes, "Output path validation failed.")
        return runCatching {
            val result = context.contentResolver.openInputStream(uri)?.use { input ->
                BinaryMetadataStrippers.stripWavMetadata(input, outFile)
            } ?: throw IllegalStateException("Invalid RIFF/WAV container")
            ShreddedItemResult(
                sourceUri = uri,
                originalFileName = originalName,
                randomizedFileName = randomName,
                extension = "wav",
                mimeType = "audio/wav",
                mediaKind = MediaKind.AUDIO,
                shreddedFile = outFile,
                originalSizeBytes = originalSizeBytes,
                shreddedSizeBytes = outFile.length(),
                wipedTags = result.removedLabels.map { MetadataTag("WAV Chunk", it, "Removed") },
                isSupported = true
            )
        }.getOrElse { e ->
            outFile.delete()
            unsupportedResult(uri, originalName, randomName, extension, mimeType, MediaKind.AUDIO, originalSizeBytes, "WAV strip failed: ${e.localizedMessage ?: "invalid container"}")
        }
    }

    private fun unsupportedResult(
        uri: Uri,
        originalName: String,
        randomName: String,
        extension: String,
        mimeType: String,
        mediaKind: MediaKind,
        originalSizeBytes: Long,
        message: String
    ) = ShreddedItemResult(
        sourceUri = uri,
        originalFileName = originalName,
        randomizedFileName = randomName,
        extension = extension,
        mimeType = mimeType,
        mediaKind = mediaKind,
        shreddedFile = null,
        originalSizeBytes = originalSizeBytes,
        shreddedSizeBytes = 0L,
        wipedTags = emptyList(),
        isSupported = false,
        errorMessage = message
    )

    private fun resolveImageEncodeSpec(
        mimeType: String,
        extension: String
    ): Triple<Bitmap.CompressFormat, String, String> {
        val lowerMime = mimeType.lowercase(Locale.US)
        val lowerExt = extension.lowercase(Locale.US)

        return when {
            lowerMime in setOf("image/png", "image/bmp", "image/x-ms-bmp", "image/gif") ||
                lowerExt in setOf("png", "bmp", "gif") ->
                Triple(Bitmap.CompressFormat.PNG, "png", "image/png")
            lowerMime == "image/webp" || lowerExt == "webp" -> {
                val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSLESS
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
                Triple(format, "webp", "image/webp")
            }
            else -> Triple(Bitmap.CompressFormat.JPEG, "jpg", "image/jpeg")
        }
    }

    private fun resolveMuxerOutputFormat(mimeType: String, extension: String): Int? {
        val lowerMime = mimeType.lowercase(Locale.US)
        val lowerExt = extension.lowercase(Locale.US)

        return when {
            lowerExt in UNSUPPORTED_CONTAINERS || lowerMime in UNSUPPORTED_MIMES -> null
            lowerExt == "webm" || lowerMime == "video/webm" || lowerMime == "audio/webm" ->
                MediaMuxer.OutputFormat.MUXER_OUTPUT_WEBM
            (lowerExt in setOf("ogg", "opus") || lowerMime in setOf("audio/ogg", "audio/opus")) &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ->
                MediaMuxer.OutputFormat.MUXER_OUTPUT_OGG
            lowerExt == "3gp" || lowerExt == "3gpp" || lowerMime == "video/3gpp" ->
                MediaMuxer.OutputFormat.MUXER_OUTPUT_3GPP
            lowerExt in setOf("mp4", "m4a", "m4v", "aac", "mov", "mkv") ||
                lowerMime in setOf("video/mp4", "audio/mp4", "audio/m4a", "audio/aac", "video/quicktime", "video/x-matroska") ->
                MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
            else -> null
        }
    }

    private fun classifyMediaKind(mimeType: String, extension: String): MediaKind =
        classifyMediaKindStatic(mimeType, extension)

    private fun buildUnsupportedMessage(extension: String, mimeType: String): String {
        val label = if (extension.isNotBlank()) ".${extension.lowercase(Locale.US)}" else mimeType
        return "Format $label is not supported. Supported: JPEG, PNG, WebP, HEIC, AVIF, BMP, GIF, MP4, MOV, MKV, M4A, 3GP, WebM, OGG, Opus, MP3, FLAC, WAV."
    }

    private fun queryFileDetails(uri: Uri): Pair<String, Long> {
        var name = "media_${System.currentTimeMillis()}"
        var size = 0L

        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx != -1) {
                    cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { name = it }
                }
                if (sizeIdx != -1) {
                    size = cursor.getLong(sizeIdx).coerceAtLeast(0L)
                }
            }
        }
        return name to size
    }

    private fun resolveMimeType(uri: Uri, fileName: String): String {
        val resolverMime = context.contentResolver.getType(uri)
        if (!resolverMime.isNullOrBlank() && resolverMime != "application/octet-stream") {
            return resolverMime
        }
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: "application/octet-stream"
    }

    private fun resolveExtension(fileName: String, mimeType: String): String {
        val fromName = fileName.substringAfterLast('.', "").lowercase(Locale.US)
        if (fromName.isNotBlank() && fromName != fileName.lowercase(Locale.US)) {
            return fromName
        }
        return MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)?.lowercase(Locale.US)
            ?: "bin"
    }

    private fun generateRandomFileName(extension: String): String {
        val chars = ALPHANUMERIC_CHARS
        val token = buildString(RANDOM_NAME_LENGTH) {
            repeat(RANDOM_NAME_LENGTH) {
                append(chars[secureRandom.nextInt(chars.length)])
            }
        }
        return "$token.$extension"
    }

    private fun sanitizeFileName(rawName: String, extension: String): String =
        sanitizeFileNameStatic(rawName, extension)

    private fun ensureUniqueFileName(
        candidate: String,
        extension: String,
        usedNames: Set<String>
    ): String = ensureUniqueFileNameStatic(candidate, extension, usedNames)

    companion object {
        private const val SHREDDED_DIR_NAME = "shredded"
        private const val RANDOM_NAME_LENGTH = 8
        private const val ALPHANUMERIC_CHARS = "abcdefghijklmnopqrstuvwxyz0123456789"
        private const val DEFAULT_BUFFER_SIZE = 1024 * 1024
        private const val MAX_MUXER_BUFFER_BYTES = 16 * 1024 * 1024
        private const val MAX_PARALLEL_JOBS = 4
        private const val IO_BUFFER_BYTES = 64 * 1024
        private const val MAX_IMAGE_DIMENSION = 8192
        private const val MAX_IMAGE_PIXELS = 36_000_000L

        internal fun calculateInSampleSize(
            width: Int,
            height: Int,
            maxDimension: Int = MAX_IMAGE_DIMENSION,
            maxPixels: Long = MAX_IMAGE_PIXELS
        ): Int {
            if (width <= 0 || height <= 0) return 1
            var sampleSize = 1
            while ((width / sampleSize) > maxDimension ||
                (height / sampleSize) > maxDimension ||
                (width.toLong() / sampleSize) * (height.toLong() / sampleSize) > maxPixels
            ) {
                sampleSize *= 2
            }
            return sampleSize
        }

        internal fun resolveSafeOutputFile(baseDir: File, fileName: String): File? {
            val cleanName = fileName.substringAfterLast('/').substringAfterLast('\\')
            if (cleanName.isBlank() || cleanName == "." || cleanName == "..") return null
            val candidate = File(baseDir, cleanName)
            val baseCanonical = baseDir.canonicalPath + File.separator
            return if (candidate.canonicalPath.startsWith(baseCanonical)) candidate else null
        }

        internal fun sanitizeFileNameStatic(rawName: String, extension: String): String {
            val cleanedExt = extension
                .lowercase(Locale.US)
                .replace(Regex("[^a-z0-9]"), "")
                .ifBlank { "bin" }
            val stripped = rawName
                .substringAfterLast('/')
                .substringAfterLast('\\')
            val withoutExt = if (stripped.contains('.')) {
                stripped.substringBeforeLast('.')
            } else {
                stripped
            }
            val base = withoutExt
                .replace("..", "_")
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
                .trim('_', '.')
                .ifBlank { "clean_media" }
            return "$base.$cleanedExt"
        }

        internal fun classifyMediaKindStatic(mimeType: String, extension: String): MediaKind {
            val lowerMime = mimeType.lowercase(Locale.US)
            val lowerExt = extension.lowercase(Locale.US)
            if (lowerExt in UNSUPPORTED_CONTAINERS || lowerMime in UNSUPPORTED_MIMES) {
                return MediaKind.UNSUPPORTED
            }
            return when {
                lowerMime.startsWith("image/") ||
                    lowerExt in setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "avif", "bmp", "gif") ->
                    MediaKind.IMAGE
                lowerMime.startsWith("video/") ||
                    lowerExt in setOf("mp4", "m4v", "3gp", "3gpp", "webm", "mov", "mkv") ->
                    MediaKind.VIDEO
                lowerMime.startsWith("audio/") ||
                    lowerExt in setOf("m4a", "aac", "mp3", "flac", "wav", "ogg", "opus") ->
                    MediaKind.AUDIO
                else -> MediaKind.UNSUPPORTED
            }
        }

        internal fun ensureUniqueFileNameStatic(
            candidate: String,
            extension: String,
            usedNames: Set<String>
        ): String {
            if (!usedNames.contains(candidate.lowercase(Locale.US))) {
                return candidate
            }
            val base = candidate.substringBeforeLast('.')
            var counter = 2
            while (true) {
                val numbered = "${base}_$counter.$extension"
                if (!usedNames.contains(numbered.lowercase(Locale.US))) {
                    return numbered
                }
                counter++
            }
        }

        private val UNSUPPORTED_CONTAINERS = setOf("avi", "flv", "wmv")
        private val UNSUPPORTED_MIMES = setOf(
            "video/x-msvideo",
            "video/x-flv",
            "video/x-ms-wmv"
        )
    }
}

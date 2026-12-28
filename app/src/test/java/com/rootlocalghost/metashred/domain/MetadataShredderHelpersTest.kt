package com.rootlocalghost.metashred.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class MetadataShredderHelpersTest {

    @Test
    fun sanitizeFileName_stripsTraversalAndInvalidChars() {
        val cleaned = MetadataShredder.sanitizeFileNameStatic("../../DCIM/My Photo (1)?.JPG", "jpg")
        assertEquals("My_Photo__1.jpg", cleaned)
    }

    @Test
    fun sanitizeFileName_fallsBackWhenBlank() {
        val cleaned = MetadataShredder.sanitizeFileNameStatic("///...", "png")
        assertEquals("clean_media.png", cleaned)
    }

    @Test
    fun ensureUniqueFileName_appendsCounterOnCollision() {
        val used = setOf("photo.jpg", "photo_2.jpg")
        val unique = MetadataShredder.ensureUniqueFileNameStatic("photo.jpg", "jpg", used)
        assertEquals("photo_3.jpg", unique)
    }

    @Test
    fun classifyMediaKind_handlesSupportedAndUnsupportedFormats() {
        assertEquals(MediaKind.IMAGE, MetadataShredder.classifyMediaKindStatic("image/jpeg", "jpg"))
        assertEquals(MediaKind.VIDEO, MetadataShredder.classifyMediaKindStatic("video/mp4", "mp4"))
        assertEquals(MediaKind.AUDIO, MetadataShredder.classifyMediaKindStatic("audio/mp4", "m4a"))
        assertEquals(MediaKind.UNSUPPORTED, MetadataShredder.classifyMediaKindStatic("video/x-matroska", "mkv"))
        assertEquals(MediaKind.UNSUPPORTED, MetadataShredder.classifyMediaKindStatic("audio/mpeg", "mp3"))
    }

    @Test
    fun calculateInSampleSize_downsamplesOversizedImages() {
        assertEquals(1, MetadataShredder.calculateInSampleSize(1920, 1080))
        assertEquals(2, MetadataShredder.calculateInSampleSize(10000, 5000))
        assertEquals(4, MetadataShredder.calculateInSampleSize(24000, 24000))
    }

    @Test
    fun resolveSafeOutputFile_blocksParentDirectoryNames() {
        val baseDir = File(System.getProperty("java.io.tmpdir"), "metashred_test_dir")
        assertNull(MetadataShredder.resolveSafeOutputFile(baseDir, ".."))
        assertNull(MetadataShredder.resolveSafeOutputFile(baseDir, "."))
        assertNotNull(MetadataShredder.resolveSafeOutputFile(baseDir, "clean.jpg"))
    }
}

package com.rootlocalghost.metashred.domain

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

class BinaryMetadataStrippersTest {

    @Test
    fun stripJpegSegments_removesApp1AndComWhilePreservingScan() {
        val input = ByteArrayOutputStream().apply {
            // SOI
            write(byteArrayOf(0xFF.toByte(), 0xD8.toByte()))
            // APP1 (EXIF) length = 6 (2 len + 4 payload)
            write(byteArrayOf(0xFF.toByte(), 0xE1.toByte(), 0x00, 0x06))
            write("EXIF".toByteArray())
            // COM comment length = 5 (2 len + 3 payload)
            write(byteArrayOf(0xFF.toByte(), 0xFE.toByte(), 0x00, 0x05))
            write("HI!".toByteArray())
            // SOS + scan data + EOI
            write(byteArrayOf(0xFF.toByte(), 0xDA.toByte(), 0x01, 0x02, 0xFF.toByte(), 0xD9.toByte()))
        }.toByteArray()

        val output = ByteArrayOutputStream()
        val result = BinaryMetadataStrippers.stripJpegSegments(ByteArrayInputStream(input), output)

        assertNotNull(result)
        assertEquals(2, result!!.removedCount)
        assertArrayEquals(
            byteArrayOf(
                0xFF.toByte(), 0xD8.toByte(),
                0xFF.toByte(), 0xDA.toByte(),
                0x01, 0x02,
                0xFF.toByte(), 0xD9.toByte()
            ),
            output.toByteArray()
        )
    }

    @Test
    fun stripMp3Metadata_removesId3v2AndId3v1Tags() {
        val id3v2 = byteArrayOf(
            'I'.code.toByte(), 'D'.code.toByte(), '3'.code.toByte(),
            0x03, 0x00, 0x00,
            0x00, 0x00, 0x00, 0x04, // synchsafe size = 4
            0x01, 0x02, 0x03, 0x04
        )
        val audio = byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0x00)
        val id3v1 = ByteArray(128).apply {
            this[0] = 'T'.code.toByte()
            this[1] = 'A'.code.toByte()
            this[2] = 'G'.code.toByte()
        }
        val combined = id3v2 + audio + id3v1
        val outFile = File.createTempFile("metashred_mp3_", ".mp3")
        try {
            val result = BinaryMetadataStrippers.stripMp3Metadata(combined, outFile)
            assertEquals(2, result.removedCount)
            assertArrayEquals(audio, outFile.readBytes())
        } finally {
            outFile.delete()
        }
    }

    @Test
    fun stripFlacMetadata_keepsStreamInfoAndDropsVorbisComment() {
        val input = ByteArrayOutputStream().apply {
            write("fLaC".toByteArray())
            // Block 0: STREAMINFO (not last), length = 4
            write(byteArrayOf(0x00, 0x00, 0x00, 0x04))
            write(byteArrayOf(10, 20, 30, 40))
            // Block 4: VORBIS_COMMENT (last), length = 3
            write(byteArrayOf(0x84.toByte(), 0x00, 0x00, 0x03))
            write("TAG".toByteArray())
            // Fake audio frame
            write(byteArrayOf(0xFF.toByte(), 0xF8.toByte()))
        }.toByteArray()

        val output = ByteArrayOutputStream()
        val result = BinaryMetadataStrippers.stripFlacMetadata(ByteArrayInputStream(input), output)

        assertNotNull(result)
        assertEquals(1, result!!.removedCount)
        assertArrayEquals(
            "fLaC".toByteArray() +
                byteArrayOf(0x80.toByte(), 0x00, 0x00, 0x04, 10, 20, 30, 40, 0xFF.toByte(), 0xF8.toByte()),
            output.toByteArray()
        )
    }

    @Test
    fun stripWavMetadata_keepsFmtAndDataAndDropsListChunk() {
        fun chunk(id: String, payload: ByteArray): ByteArray {
            val sizeBytes = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(payload.size).array()
            return id.toByteArray(Charsets.US_ASCII) + sizeBytes + payload
        }

        val fmt = chunk("fmt ", byteArrayOf(1, 0, 1, 0))
        val list = chunk("LIST", "INFO".toByteArray())
        val data = chunk("data", byteArrayOf(9, 8, 7, 6))
        val body = "WAVE".toByteArray() + fmt + list + data
        val riffSize = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(body.size).array()
        val input = "RIFF".toByteArray() + riffSize + body

        val outFile = File.createTempFile("metashred_wav_", ".wav")
        try {
            val result = BinaryMetadataStrippers.stripWavMetadata(ByteArrayInputStream(input), outFile)
            assertNotNull(result)
            assertEquals(1, result!!.removedCount)
            val bytes = outFile.readBytes()
            val expectedBodySize = 4 + fmt.size + data.size
            val patchedRiffSize = ByteBuffer.wrap(bytes, 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
            assertEquals(expectedBodySize, patchedRiffSize)
            assertTrue(String(bytes, Charsets.US_ASCII).contains("data"))
            assertTrue(!String(bytes, Charsets.US_ASCII).contains("LIST"))
        } finally {
            outFile.delete()
        }
    }
}

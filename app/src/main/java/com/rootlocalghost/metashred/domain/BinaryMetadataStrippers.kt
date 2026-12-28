package com.rootlocalghost.metashred.domain

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.EOFException
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Summary returned by a lossless binary metadata stripper. */
data class StripResult(
    val removedCount: Int,
    val removedLabels: List<String>
)

/**
 * Fast, zero-dependency, lossless metadata strippers for common image and audio formats.
 * These avoid full decode/re-encode cycles and keep original media quality intact.
 */
object BinaryMetadataStrippers {

    private const val IO_BUFFER_BYTES = 64 * 1024

    /**
     * Strips JPEG APP1-APP15 metadata segments (EXIF, GPS, XMP, MakerNote, thumbnails)
     * and COM comment segments without decoding pixel data.
     *
     * Returns null if the stream is not a valid JPEG.
     */
    fun stripJpegSegments(input: InputStream, output: OutputStream): StripResult? {
        val bufferedIn = BufferedInputStream(input, IO_BUFFER_BYTES)
        val bufferedOut = BufferedOutputStream(output, IO_BUFFER_BYTES)
        val labels = mutableListOf<String>()

        val soi1 = bufferedIn.read()
        val soi2 = bufferedIn.read()
        if (soi1 != 0xFF || soi2 != 0xD8) return null

        bufferedOut.write(0xFF)
        bufferedOut.write(0xD8)

        while (true) {
            var byte = bufferedIn.read()
            if (byte == -1) break
            if (byte != 0xFF) return null

            // Skip repeated 0xFF fill bytes before marker.
            while (byte == 0xFF) {
                byte = bufferedIn.read()
                if (byte == -1) return null
            }

            // End of image.
            if (byte == 0xD9) {
                bufferedOut.write(0xFF)
                bufferedOut.write(0xD9)
                break
            }

            // Start of scan: copy remaining entropy-coded data verbatim.
            if (byte == 0xDA) {
                bufferedOut.write(0xFF)
                bufferedOut.write(0xDA)
                copyStream(bufferedIn, bufferedOut)
                break
            }

            // Standalone markers without length field (RST0-RST7, TEM).
            if (byte in 0xD0..0xD7 || byte == 0x01) {
                bufferedOut.write(0xFF)
                bufferedOut.write(byte)
                continue
            }

            val lenHigh = bufferedIn.read()
            val lenLow = bufferedIn.read()
            if (lenHigh == -1 || lenLow == -1) return null
            val segmentLength = (lenHigh shl 8) or lenLow
            if (segmentLength < 2) return null
            val payloadLength = segmentLength - 2

            val shouldStrip = byte in 0xE1..0xEF || byte == 0xFE
            if (shouldStrip) {
                if (!skipFully(bufferedIn, payloadLength.toLong())) return null
                val label = when (byte) {
                    0xE1 -> "APP1 (EXIF / XMP)"
                    0xE2 -> "APP2 (ICC / FlashPix)"
                    0xED -> "APP13 (IPTC / Photoshop)"
                    0xEE -> "APP14 (Adobe)"
                    0xFE -> "JPEG Comment"
                    else -> "APP${byte - 0xE0} Segment"
                }
                labels.add(label)
            } else {
                bufferedOut.write(0xFF)
                bufferedOut.write(byte)
                bufferedOut.write(lenHigh)
                bufferedOut.write(lenLow)
                if (!copyExact(bufferedIn, bufferedOut, payloadLength.toLong())) return null
            }
        }

        bufferedOut.flush()
        return StripResult(removedCount = labels.size, removedLabels = labels.distinct())
    }

    /**
     * Strips leading ID3v2 tags and trailing ID3v1 / APEv2 tags from an MP3 file.
     * Streams MPEG audio frames straight to disk without re-encoding.
     */
    fun stripMp3Metadata(sourceBytes: ByteArray, outFile: File): StripResult {
        val labels = mutableListOf<String>()
        var startOffset = 0
        var endOffset = sourceBytes.size

        // Leading ID3v2 tag.
        if (sourceBytes.size >= 10 &&
            sourceBytes[0] == 'I'.code.toByte() &&
            sourceBytes[1] == 'D'.code.toByte() &&
            sourceBytes[2] == '3'.code.toByte()
        ) {
            val flags = sourceBytes[5].toInt() and 0xFF
            val hasFooter = (flags and 0x10) != 0
            val tagSize = readSynchsafeInt(sourceBytes, 6)
            val totalTagSize = 10 + tagSize + if (hasFooter) 10 else 0
            if (totalTagSize in 10..sourceBytes.size) {
                startOffset = totalTagSize
                labels.add("ID3v2 Tag")
            }
        }

        // Trailing ID3v1 tag (last 128 bytes starting with "TAG").
        if (endOffset - startOffset >= 128 &&
            sourceBytes[endOffset - 128] == 'T'.code.toByte() &&
            sourceBytes[endOffset - 127] == 'A'.code.toByte() &&
            sourceBytes[endOffset - 126] == 'G'.code.toByte()
        ) {
            endOffset -= 128
            labels.add("ID3v1 Tag")
        }

        // Trailing APEv2 tag footer (32 bytes ending at current endOffset).
        if (endOffset - startOffset >= 32 && matchesAscii(sourceBytes, endOffset - 32, "APETAGEX")) {
            val apeSize = ByteBuffer.wrap(sourceBytes, endOffset - 20, 4)
                .order(ByteOrder.LITTLE_ENDIAN)
                .int
            val apeFlags = ByteBuffer.wrap(sourceBytes, endOffset - 12, 4)
                .order(ByteOrder.LITTLE_ENDIAN)
                .int
            val hasHeader = (apeFlags and (1 shl 31)) != 0
            val totalApe = apeSize + if (hasHeader) 32 else 0
            if (totalApe > 0 && endOffset - totalApe >= startOffset) {
                endOffset -= totalApe
                labels.add("APEv2 Tag")
            }
        }

        outFile.outputStream().buffered(IO_BUFFER_BYTES).use { out ->
            if (endOffset > startOffset) {
                out.write(sourceBytes, startOffset, endOffset - startOffset)
            }
        }
        return StripResult(removedCount = labels.size, removedLabels = labels)
    }

    /**
     * Strips FLAC metadata blocks (Vorbis comments, pictures, cuesheets, padding)
     * while keeping STREAMINFO intact. Streams raw audio frames losslessly.
     */
    fun stripFlacMetadata(input: InputStream, output: OutputStream): StripResult? {
        val dataIn = DataInputStream(BufferedInputStream(input, IO_BUFFER_BYTES))
        val bufferedOut = BufferedOutputStream(output, IO_BUFFER_BYTES)
        val magic = ByteArray(4)
        try {
            dataIn.readFully(magic)
        } catch (_: EOFException) {
            return null
        }
        if (!matchesAscii(magic, 0, "fLaC")) return null

        bufferedOut.write(magic)
        val labels = mutableListOf<String>()
        var keptStreamInfo = false

        while (true) {
            val header = try {
                dataIn.readUnsignedByte()
            } catch (_: EOFException) {
                return null
            }
            val isLast = (header and 0x80) != 0
            val blockType = header and 0x7F
            val b1 = dataIn.readUnsignedByte()
            val b2 = dataIn.readUnsignedByte()
            val b3 = dataIn.readUnsignedByte()
            val blockLength = (b1 shl 16) or (b2 shl 8) or b3

            if (blockType == 0) {
                // Keep STREAMINFO and mark it as the last metadata block.
                bufferedOut.write(0x80)
                bufferedOut.write(b1)
                bufferedOut.write(b2)
                bufferedOut.write(b3)
                if (!copyExact(dataIn, bufferedOut, blockLength.toLong())) return null
                keptStreamInfo = true
            } else {
                if (!skipFully(dataIn, blockLength.toLong())) return null
                val label = when (blockType) {
                    1 -> "FLAC Padding"
                    2 -> "FLAC Application Block"
                    3 -> "FLAC Seektable"
                    4 -> "Vorbis Comments"
                    5 -> "FLAC Cuesheet"
                    6 -> "Embedded Cover Art"
                    else -> "FLAC Block #$blockType"
                }
                labels.add(label)
            }

            if (isLast) break
        }

        if (!keptStreamInfo) return null
        copyStream(dataIn, bufferedOut)
        bufferedOut.flush()
        return StripResult(removedCount = labels.size, removedLabels = labels.distinct())
    }

    /**
     * Strips WAV/RIFF metadata chunks (LIST/INFO, id3, bext, XMP, JUNK) while keeping
     * only the `fmt ` and `data` chunks intact.
     */
    fun stripWavMetadata(input: InputStream, outFile: File): StripResult? {
        val dataIn = DataInputStream(BufferedInputStream(input, IO_BUFFER_BYTES))
        val header = ByteArray(12)
        try {
            dataIn.readFully(header)
        } catch (_: EOFException) {
            return null
        }
        if (!matchesAscii(header, 0, "RIFF") || !matchesAscii(header, 8, "WAVE")) {
            return null
        }

        val labels = mutableListOf<String>()
        var keptFmt = false
        var keptData = false
        var totalPayloadBytes = 4L // "WAVE"

        outFile.outputStream().buffered(IO_BUFFER_BYTES).use { out ->
            out.write(header) // Placeholder RIFF size; patched after loop.
            val chunkHeader = ByteArray(8)

            while (true) {
                val readHeader = readUpTo(dataIn, chunkHeader)
                if (readHeader == 0) break
                if (readHeader < 8) return null

                val chunkId = String(chunkHeader, 0, 4, Charsets.US_ASCII)
                val chunkSize = ByteBuffer.wrap(chunkHeader, 4, 4)
                    .order(ByteOrder.LITTLE_ENDIAN)
                    .int.toLong() and 0xFFFFFFFFL
                val paddedSize = chunkSize + (chunkSize and 1L)

                if (chunkId == "fmt " || chunkId == "data") {
                    out.write(chunkHeader)
                    if (!copyExact(dataIn, out, paddedSize)) return null
                    totalPayloadBytes += 8L + paddedSize
                    if (chunkId == "fmt ") keptFmt = true
                    if (chunkId == "data") keptData = true
                } else {
                    if (!skipFully(dataIn, paddedSize)) return null
                    labels.add("WAV Chunk ($chunkId)")
                }
            }
        }

        if (!keptFmt || !keptData) {
            outFile.delete()
            return null
        }

        // Patch RIFF size field at byte offset 4.
        RandomAccessFile(outFile, "rw").use { raf ->
            raf.seek(4)
            val sizeBytes = ByteBuffer.allocate(4)
                .order(ByteOrder.LITTLE_ENDIAN)
                .putInt(totalPayloadBytes.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
                .array()
            raf.write(sizeBytes)
        }

        return StripResult(removedCount = labels.size, removedLabels = labels.distinct())
    }

    private fun readSynchsafeInt(bytes: ByteArray, offset: Int): Int {
        return ((bytes[offset].toInt() and 0x7F) shl 21) or
            ((bytes[offset + 1].toInt() and 0x7F) shl 14) or
            ((bytes[offset + 2].toInt() and 0x7F) shl 7) or
            (bytes[offset + 3].toInt() and 0x7F)
    }

    private fun matchesAscii(bytes: ByteArray, offset: Int, text: String): Boolean {
        if (offset < 0 || offset + text.length > bytes.size) return false
        for (i in text.indices) {
            if (bytes[offset + i] != text[i].code.toByte()) return false
        }
        return true
    }

    private fun copyStream(input: InputStream, output: OutputStream) {
        val buffer = ByteArray(IO_BUFFER_BYTES)
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            output.write(buffer, 0, read)
        }
    }

    private fun copyExact(input: InputStream, output: OutputStream, count: Long): Boolean {
        val buffer = ByteArray(IO_BUFFER_BYTES)
        var remaining = count
        while (remaining > 0L) {
            val toRead = minOf(remaining, buffer.size.toLong()).toInt()
            val read = input.read(buffer, 0, toRead)
            if (read == -1) return false
            output.write(buffer, 0, read)
            remaining -= read
        }
        return true
    }

    private fun skipFully(input: InputStream, count: Long): Boolean {
        var remaining = count
        val scratch = ByteArray(minOf(count.coerceAtLeast(1L), 8192L).toInt())
        while (remaining > 0L) {
            val skipped = input.skip(remaining)
            if (skipped > 0L) {
                remaining -= skipped
            } else {
                val read = input.read(scratch, 0, minOf(remaining, scratch.size.toLong()).toInt())
                if (read == -1) return false
                remaining -= read
            }
        }
        return true
    }

    private fun readUpTo(input: InputStream, target: ByteArray): Int {
        var total = 0
        while (total < target.size) {
            val read = input.read(target, total, target.size - total)
            if (read == -1) break
            total += read
        }
        return total
    }
}

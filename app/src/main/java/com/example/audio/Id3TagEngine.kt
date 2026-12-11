package com.example.audio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.charset.Charset

data class Id3TagPayload(
    val title: String,
    val artist: String,
    val album: String,
    val genre: String = "",
    val year: String = "",
    val trackNumber: String = "",
    val comment: String = ""
)

object Id3TagEngine {

    private val UTF16_LE = Charset.forName("UTF-16LE")
    private val UTF16_BE = Charset.forName("UTF-16BE")

    suspend fun prepareCoverImage(
        context: Context,
        imageUri: Uri,
        targetIdSeed: String
    ): Pair<String, ByteArray>? = withContext(Dispatchers.IO) {
        try {
            val rawBytes = context.contentResolver.openInputStream(imageUri)?.use { it.readBytes() }
                ?: return@withContext null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            val sampleSize = if (maxDim > 900) (maxDim / 900).coerceAtLeast(1) else 1

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                ?: return@withContext null

            val scaled = if (bitmap.width > 900 || bitmap.height > 900) {
                val ratio = 900f / maxOf(bitmap.width, bitmap.height)
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * ratio).toInt().coerceAtLeast(1),
                    (bitmap.height * ratio).toInt().coerceAtLeast(1),
                    true
                ).also { if (it !== bitmap) bitmap.recycle() }
            } else {
                bitmap
            }

            val outStream = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 90, outStream)
            scaled.recycle()
            val jpegBytes = outStream.toByteArray()

            val artworkDir = File(context.filesDir, "artwork").apply { mkdirs() }
            val artFile = File(artworkDir, "custom_${targetIdSeed.hashCode()}_${System.currentTimeMillis()}.jpg")
            artFile.writeBytes(jpegBytes)

            artFile.absolutePath to jpegBytes
        } catch (_: Exception) {
            null
        }
    }

    suspend fun readId3Extras(context: Context, uri: Uri): Pair<String, ByteArray?> =
        withContext(Dispatchers.IO) {
            var comment = ""
            var apicBytes: ByteArray? = null
            try {
                openInputStream(context, uri)?.use { stream ->
                    val header = ByteArray(10)
                    if (stream.read(header) < 10) return@use
                    if (header[0] != 'I'.code.toByte() || header[1] != 'D'.code.toByte() || header[2] != '3'.code.toByte()) {
                        return@use
                    }
                    val majorVersion = header[3].toInt() and 0xFF
                    if (majorVersion !in 3..4) return@use
                    val tagSize = decodeSyncsafe(header, 6).coerceAtMost(4 * 1024 * 1024)
                    val tagBody = ByteArray(tagSize)
                    var readTotal = 0
                    while (readTotal < tagSize) {
                        val n = stream.read(tagBody, readTotal, tagSize - readTotal)
                        if (n <= 0) break
                        readTotal += n
                    }

                    var pos = 0
                    // Skip extended header if flag bit 6 is set
                    if ((header[5].toInt() and 0x40) != 0 && readTotal >= 4) {
                        val extSize = if (majorVersion == 4) decodeSyncsafe(tagBody, 0) else decodeBigEndianInt(tagBody, 0)
                        pos += extSize.coerceAtLeast(0)
                    }

                    while (pos + 10 <= readTotal) {
                        if (tagBody[pos] == 0.toByte()) break
                        val frameId = String(tagBody, pos, 4, Charsets.ISO_8859_1)
                        val frameSize = if (majorVersion == 4) {
                            decodeSyncsafe(tagBody, pos + 4)
                        } else {
                            decodeBigEndianInt(tagBody, pos + 4)
                        }
                        if (frameSize <= 0 || pos + 10 + frameSize > readTotal) break

                        val contentStart = pos + 10
                        if (frameId == "COMM" && comment.isBlank()) {
                            comment = parseCommFrame(tagBody, contentStart, frameSize)
                        } else if (frameId == "APIC" && apicBytes == null) {
                            apicBytes = parseApicFrame(tagBody, contentStart, frameSize)
                        }
                        pos += 10 + frameSize
                    }
                }
            } catch (_: Exception) {
            }
            comment to apicBytes
        }

    suspend fun writeId3v23ToMp3(
        context: Context,
        uri: Uri,
        payload: Id3TagPayload,
        newCoverJpeg: ByteArray?,
        preserveExistingCover: Boolean
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val existingCover = if (newCoverJpeg == null && preserveExistingCover) {
                readId3Extras(context, uri).second
            } else {
                null
            }
            val finalCover = newCoverJpeg ?: existingCover

            val tempAudio = File.createTempFile("sonora_id3_", ".mp3", context.cacheDir)
            try {
                openInputStream(context, uri)?.use { input ->
                    val probe = ByteArray(10)
                    val probeLen = input.read(probe)
                    var skipBytes = 0L
                    val hasId3 = probeLen == 10 &&
                        probe[0] == 'I'.code.toByte() &&
                        probe[1] == 'D'.code.toByte() &&
                        probe[2] == '3'.code.toByte()

                    FileOutputStream(tempAudio).use { out ->
                        if (hasId3) {
                            val tagSize = decodeSyncsafe(probe, 6).toLong()
                            val hasFooter = (probe[5].toInt() and 0x10) != 0
                            skipBytes = tagSize + if (hasFooter) 10L else 0L
                            var remaining = skipBytes
                            val skipBuf = ByteArray(8192)
                            while (remaining > 0) {
                                val r = input.read(skipBuf, 0, minOf(skipBuf.size.toLong(), remaining).toInt())
                                if (r <= 0) break
                                remaining -= r
                            }
                        } else if (probeLen > 0) {
                            out.write(probe, 0, probeLen)
                        }
                        input.copyTo(out, 16384)
                    }
                } ?: return@withContext false

                val framesStream = ByteArrayOutputStream()
                writeTextFrame(framesStream, "TIT2", payload.title)
                writeTextFrame(framesStream, "TPE1", payload.artist)
                writeTextFrame(framesStream, "TALB", payload.album)
                if (payload.genre.isNotBlank()) writeTextFrame(framesStream, "TCON", payload.genre)
                if (payload.year.isNotBlank()) writeTextFrame(framesStream, "TYER", payload.year)
                if (payload.trackNumber.isNotBlank()) writeTextFrame(framesStream, "TRCK", payload.trackNumber)
                if (payload.comment.isNotBlank()) writeCommentFrame(framesStream, payload.comment)
                if (finalCover != null && finalCover.isNotEmpty()) {
                    writeApicFrame(framesStream, finalCover)
                }
                // 256-byte padding
                framesStream.write(ByteArray(256))
                val framesBytes = framesStream.toByteArray()

                val header = ByteArray(10).apply {
                    this[0] = 'I'.code.toByte()
                    this[1] = 'D'.code.toByte()
                    this[2] = '3'.code.toByte()
                    this[3] = 3
                    this[4] = 0
                    this[5] = 0
                    encodeSyncsafe(framesBytes.size, this, 6)
                }

                val outStream = openOutputStream(context, uri) ?: return@withContext false
                outStream.use { out ->
                    out.write(header)
                    out.write(framesBytes)
                    FileInputStream(tempAudio).use { audioIn ->
                        audioIn.copyTo(out, 16384)
                    }
                    out.flush()
                }
                true
            } finally {
                tempAudio.delete()
            }
        } catch (_: Throwable) {
            false
        }
    }

    private fun openInputStream(context: Context, uri: Uri): InputStream? {
        return if (uri.scheme == "file" && uri.path != null) {
            FileInputStream(File(uri.path!!))
        } else {
            context.contentResolver.openInputStream(uri)
        }
    }

    private fun openOutputStream(context: Context, uri: Uri) =
        if (uri.scheme == "file" && uri.path != null) {
            FileOutputStream(File(uri.path!!), false)
        } else {
            context.contentResolver.openOutputStream(uri, "wt")
        }

    private fun writeTextFrame(out: ByteArrayOutputStream, frameId: String, text: String) {
        val textBytes = text.toByteArray(UTF16_LE)
        val payloadSize = 1 + 2 + textBytes.size // encoding(1) + BOM(2) + text
        writeFrameHeader(out, frameId, payloadSize)
        out.write(0x01) // UTF-16 with BOM
        out.write(0xFF)
        out.write(0xFE)
        out.write(textBytes)
    }

    private fun writeCommentFrame(out: ByteArrayOutputStream, comment: String) {
        val commentBytes = comment.toByteArray(UTF16_LE)
        // encoding(1) + lang(3: "eng") + shortDesc(2 BOM + 2 null) + BOM(2) + text
        val payloadSize = 1 + 3 + 4 + 2 + commentBytes.size
        writeFrameHeader(out, "COMM", payloadSize)
        out.write(0x01)
        out.write("eng".toByteArray(Charsets.ISO_8859_1))
        out.write(0xFF)
        out.write(0xFE)
        out.write(0x00)
        out.write(0x00)
        out.write(0xFF)
        out.write(0xFE)
        out.write(commentBytes)
    }

    private fun writeApicFrame(out: ByteArrayOutputStream, jpegBytes: ByteArray) {
        val mimeBytes = "image/jpeg".toByteArray(Charsets.ISO_8859_1)
        // encoding(1) + mime + null(1) + picType(1=Front Cover) + descNull(1) + imageBytes
        val payloadSize = 1 + mimeBytes.size + 1 + 1 + 1 + jpegBytes.size
        writeFrameHeader(out, "APIC", payloadSize)
        out.write(0x00) // ISO-8859-1
        out.write(mimeBytes)
        out.write(0x00)
        out.write(0x03) // Cover (front)
        out.write(0x00)
        out.write(jpegBytes)
    }

    private fun writeFrameHeader(out: ByteArrayOutputStream, frameId: String, size: Int) {
        out.write(frameId.toByteArray(Charsets.ISO_8859_1), 0, 4)
        out.write((size ushr 24) and 0xFF)
        out.write((size ushr 16) and 0xFF)
        out.write((size ushr 8) and 0xFF)
        out.write(size and 0xFF)
        out.write(0x00)
        out.write(0x00)
    }

    private fun decodeSyncsafe(data: ByteArray, offset: Int): Int {
        return ((data[offset].toInt() and 0x7F) shl 21) or
            ((data[offset + 1].toInt() and 0x7F) shl 14) or
            ((data[offset + 2].toInt() and 0x7F) shl 7) or
            (data[offset + 3].toInt() and 0x7F)
    }

    private fun encodeSyncsafe(value: Int, out: ByteArray, offset: Int) {
        out[offset] = ((value ushr 21) and 0x7F).toByte()
        out[offset + 1] = ((value ushr 14) and 0x7F).toByte()
        out[offset + 2] = ((value ushr 7) and 0x7F).toByte()
        out[offset + 3] = (value and 0x7F).toByte()
    }

    private fun decodeBigEndianInt(data: ByteArray, offset: Int): Int {
        return ((data[offset].toInt() and 0xFF) shl 24) or
            ((data[offset + 1].toInt() and 0xFF) shl 16) or
            ((data[offset + 2].toInt() and 0xFF) shl 8) or
            (data[offset + 3].toInt() and 0xFF)
    }

    private fun parseCommFrame(data: ByteArray, start: Int, size: Int): String {
        if (size <= 5) return ""
        val encoding = data[start].toInt() and 0xFF
        var cursor = start + 4 // skip encoding + 3-byte language
        val end = start + size
        if (encoding == 1 || encoding == 2) {
            while (cursor + 1 < end) {
                if (data[cursor] == 0.toByte() && data[cursor + 1] == 0.toByte()) {
                    cursor += 2
                    break
                }
                cursor += 2
            }
            if (cursor >= end) return ""
            return decodeEncodedString(data, cursor, end - cursor, encoding)
        } else {
            while (cursor < end) {
                if (data[cursor] == 0.toByte()) {
                    cursor++
                    break
                }
                cursor++
            }
            if (cursor >= end) return ""
            return decodeEncodedString(data, cursor, end - cursor, encoding)
        }
    }

    private fun parseApicFrame(data: ByteArray, start: Int, size: Int): ByteArray? {
        if (size <= 4) return null
        val encoding = data[start].toInt() and 0xFF
        var cursor = start + 1
        val end = start + size
        while (cursor < end && data[cursor] != 0.toByte()) cursor++
        cursor++ // skip mime null
        if (cursor >= end) return null
        cursor++ // skip picture type byte
        if (encoding == 1 || encoding == 2) {
            while (cursor + 1 < end) {
                if (data[cursor] == 0.toByte() && data[cursor + 1] == 0.toByte()) {
                    cursor += 2
                    break
                }
                cursor += 2
            }
        } else {
            while (cursor < end && data[cursor] != 0.toByte()) cursor++
            cursor++
        }
        if (cursor >= end) return null
        return data.copyOfRange(cursor, end)
    }

    private fun decodeEncodedString(data: ByteArray, offset: Int, len: Int, encoding: Int): String {
        if (len <= 0) return ""
        return when (encoding) {
            1 -> {
                if (len >= 2 && data[offset] == 0xFF.toByte() && data[offset + 1] == 0xFE.toByte()) {
                    String(data, offset + 2, len - 2, UTF16_LE)
                } else if (len >= 2 && data[offset] == 0xFE.toByte() && data[offset + 1] == 0xFF.toByte()) {
                    String(data, offset + 2, len - 2, UTF16_BE)
                } else {
                    String(data, offset, len, UTF16_LE)
                }
            }
            2 -> String(data, offset, len, UTF16_BE)
            3 -> String(data, offset, len, Charsets.UTF_8)
            else -> String(data, offset, len, Charsets.ISO_8859_1)
        }.trimEnd('\u0000').trim()
    }
}

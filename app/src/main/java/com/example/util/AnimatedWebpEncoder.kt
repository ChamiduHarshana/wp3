package com.example.util

import android.graphics.Bitmap
import android.os.Build
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

/**
 * Pure Kotlin Animated WebP muxer producing spec-compliant RIFF/VP8X/ANIM/ANMF
 * 512x512 transparent animated WebP stickers from Android Bitmap frames.
 */
object AnimatedWebpEncoder {

    fun encodeAnimatedWebp(
        frames: List<Bitmap>,
        frameDurationMs: Int,
        outputFile: File,
        quality: Int = 78
    ): Boolean {
        if (frames.isEmpty()) return false
        val width = frames.first().width
        val height = frames.first().height
        if (width <= 0 || height <= 0) return false

        val anmfChunks = mutableListOf<ByteArray>()
        for (frame in frames) {
            val singleWebp = compressBitmapToWebp(frame, quality)
            val payloadChunks = extractBitstreamChunks(singleWebp)
            if (payloadChunks.isNotEmpty()) {
                anmfChunks.add(
                    buildAnmfChunk(
                        width = width,
                        height = height,
                        durationMs = frameDurationMs.coerceIn(20, 5000),
                        payloadChunks = payloadChunks
                    )
                )
            }
        }
        if (anmfChunks.isEmpty()) return false

        val assembled = assembleAnimatedWebpRiff(
            canvasWidth = width,
            canvasHeight = height,
            anmfChunks = anmfChunks
        )
        FileOutputStream(outputFile).use { it.write(assembled) }
        return outputFile.exists() && outputFile.length() > 0L
    }

    @Suppress("DEPRECATION")
    private fun compressBitmapToWebp(bitmap: Bitmap, quality: Int): ByteArray {
        val baos = ByteArrayOutputStream()
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            Bitmap.CompressFormat.WEBP
        }
        bitmap.compress(format, quality.coerceIn(1, 100), baos)
        return baos.toByteArray()
    }

    /**
     * Extracts ALPH, VP8 , and VP8L chunks from a single-frame RIFF WEBP byte array.
     */
    internal fun extractBitstreamChunks(webpBytes: ByteArray): List<ByteArray> {
        val result = mutableListOf<ByteArray>()
        if (webpBytes.size < 12) return result
        val header = String(webpBytes, 0, 4, Charsets.US_ASCII)
        val form = String(webpBytes, 8, 4, Charsets.US_ASCII)
        if (header != "RIFF" || form != "WEBP") return result

        var offset = 12
        while (offset + 8 <= webpBytes.size) {
            val tag = String(webpBytes, offset, 4, Charsets.US_ASCII)
            val size = readUint32Le(webpBytes, offset + 4).toInt()
            if (size < 0 || offset + 8 + size > webpBytes.size) break
            val paddedSize = size + (size and 1)

            if (tag == "ALPH" || tag == "VP8 " || tag == "VP8L") {
                val end = (offset + 8 + paddedSize).coerceAtMost(webpBytes.size)
                result.add(webpBytes.copyOfRange(offset, end))
            }
            offset += 8 + paddedSize
        }
        return result
    }

    internal fun buildAnmfChunk(
        width: Int,
        height: Int,
        durationMs: Int,
        payloadChunks: List<ByteArray>
    ): ByteArray {
        val payloadLen = 16 + payloadChunks.sumOf { it.size }
        val baos = ByteArrayOutputStream(8 + payloadLen + (payloadLen and 1))
        baos.write("ANMF".toByteArray(Charsets.US_ASCII))
        writeUint32Le(baos, payloadLen.toLong())
        // Frame X/2 (3 bytes), Frame Y/2 (3 bytes)
        writeUint24Le(baos, 0)
        writeUint24Le(baos, 0)
        // Frame Width - 1 (3 bytes), Frame Height - 1 (3 bytes)
        writeUint24Le(baos, width - 1)
        writeUint24Le(baos, height - 1)
        // Frame duration in ms (3 bytes)
        writeUint24Le(baos, durationMs)
        // Flags: Disposal=1 (dispose to background), Blending=0 -> bit 0 = 1 -> 0x01
        baos.write(0x01)
        for (chunk in payloadChunks) {
            baos.write(chunk)
        }
        if ((payloadLen and 1) == 1) {
            baos.write(0)
        }
        return baos.toByteArray()
    }

    internal fun assembleAnimatedWebpRiff(
        canvasWidth: Int,
        canvasHeight: Int,
        anmfChunks: List<ByteArray>
    ): ByteArray {
        val vp8x = ByteArrayOutputStream(18).apply {
            write("VP8X".toByteArray(Charsets.US_ASCII))
            writeUint32Le(this, 10)
            // Flags: Alpha (0x10) + Animation (0x02) = 0x12
            writeUint32Le(this, 0x12L)
            writeUint24Le(this, canvasWidth - 1)
            writeUint24Le(this, canvasHeight - 1)
        }.toByteArray()

        val anim = ByteArrayOutputStream(14).apply {
            write("ANIM".toByteArray(Charsets.US_ASCII))
            writeUint32Le(this, 6)
            // Background color BGRA = transparent (0)
            writeUint32Le(this, 0L)
            // Loop count = 0 (infinite)
            write(0)
            write(0)
        }.toByteArray()

        val bodySize = 4 + vp8x.size + anim.size + anmfChunks.sumOf { it.size }
        val total = ByteArrayOutputStream(8 + bodySize)
        total.write("RIFF".toByteArray(Charsets.US_ASCII))
        writeUint32Le(total, bodySize.toLong())
        total.write("WEBP".toByteArray(Charsets.US_ASCII))
        total.write(vp8x)
        total.write(anim)
        for (anmf in anmfChunks) {
            total.write(anmf)
        }
        return total.toByteArray()
    }

    private fun readUint32Le(data: ByteArray, offset: Int): Long {
        return (data[offset].toLong() and 0xFF) or
            ((data[offset + 1].toLong() and 0xFF) shl 8) or
            ((data[offset + 2].toLong() and 0xFF) shl 16) or
            ((data[offset + 3].toLong() and 0xFF) shl 24)
    }

    private fun writeUint32Le(out: ByteArrayOutputStream, value: Long) {
        out.write((value and 0xFF).toInt())
        out.write(((value shr 8) and 0xFF).toInt())
        out.write(((value shr 16) and 0xFF).toInt())
        out.write(((value shr 24) and 0xFF).toInt())
    }

    private fun writeUint24Le(out: ByteArrayOutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value shr 8) and 0xFF)
        out.write((value shr 16) and 0xFF)
    }
}

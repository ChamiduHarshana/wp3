package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.media.ExifInterface
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class StatusFramingMode {
    FIT_BLUR,
    CLEAN_CROP
}

data class HdSourceSummary(
    val uri: Uri,
    val isVideo: Boolean,
    val width: Int,
    val height: Int,
    val durationMs: Long,
    val bitrateBps: Long
)

data class HdPreparedAsset(
    val title: String,
    val uri: Uri,
    val isVideo: Boolean,
    val width: Int,
    val height: Int,
    val sizeBytes: Long,
    val folderDisplay: String
)

object HdStatusPreparerEngine {

    private const val CHUNK_DURATION_US = 30_000_000L
    private const val BUFFER_SIZE = 1024 * 1024

    suspend fun inspectMedia(context: Context, uri: Uri): HdSourceSummary = withContext(Dispatchers.IO) {
        val mime = context.contentResolver.getType(uri).orEmpty()
        val isVideo = mime.startsWith("video/")
        if (isVideo) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 1080
                val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 1920
                val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                val dur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                val br = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toLongOrNull() ?: 0L
                val (effW, effH) = if (rot == 90 || rot == 270) h to w else w to h
                HdSourceSummary(uri, true, effW, effH, dur, br)
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            val orientation = readExifOrientation(context, uri)
            val rawW = bounds.outWidth.coerceAtLeast(1080)
            val rawH = bounds.outHeight.coerceAtLeast(1920)
            val (effW, effH) = if (orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
                orientation == ExifInterface.ORIENTATION_ROTATE_270
            ) {
                rawH to rawW
            } else {
                rawW to rawH
            }
            HdSourceSummary(uri, false, effW, effH, 0L, 0L)
        }
    }

    suspend fun prepareHdStatusMedia(
        context: Context,
        source: HdSourceSummary,
        framingMode: StatusFramingMode,
        splitLongVideo: Boolean,
        onProgress: (Float) -> Unit
    ): Result<List<HdPreparedAsset>> = withContext(Dispatchers.IO) {
        if (!source.isVideo) {
            prepareHdImage(context, source.uri, framingMode, onProgress)
        } else {
            prepareHdVideo(context, source, splitLongVideo, onProgress)
        }
    }

    private fun prepareHdImage(
        context: Context,
        sourceUri: Uri,
        framingMode: StatusFramingMode,
        onProgress: (Float) -> Unit
    ): Result<List<HdPreparedAsset>> {
        return try {
            onProgress(0.15f)
            val decoded = decodeOrientedBitmap(context, sourceUri)
                ?: return Result.failure(IllegalStateException("Could not decode image"))

            onProgress(0.45f)
            // Use 1440x2560 when source is high-resolution to preserve HD clarity, else 1080x1920
            val useQhd = max(decoded.width, decoded.height) >= 1440
            val targetW = if (useQhd) 1440 else 1080
            val targetH = if (useQhd) 2560 else 1920

            val framed = renderFramed916Bitmap(decoded, targetW, targetH, framingMode)
            if (framed !== decoded) {
                decoded.recycle()
            }

            onProgress(0.75f)
            val hdDir = File(context.cacheDir, "hd_status").apply {
                if (exists()) deleteRecursively()
                mkdirs()
            }
            val fileName = "WA_HD_${System.currentTimeMillis()}.jpg"
            val cacheFile = File(hdDir, fileName)
            FileOutputStream(cacheFile).use { out ->
                framed.compress(Bitmap.CompressFormat.JPEG, 98, out)
            }
            val outWidth = framed.width
            val outHeight = framed.height
            framed.recycle()

            val mediaStoreUri = exportImageToHdFolder(context, cacheFile, fileName)
            val shareUri = mediaStoreUri ?: FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                cacheFile
            )
            onProgress(1f)

            Result.success(
                listOf(
                    HdPreparedAsset(
                        title = "HD Status Image (${outWidth}x${outHeight})",
                        uri = shareUri,
                        isVideo = false,
                        width = outWidth,
                        height = outHeight,
                        sizeBytes = cacheFile.length(),
                        folderDisplay = "Pictures/WA Toolkit HD"
                    )
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun prepareHdVideo(
        context: Context,
        source: HdSourceSummary,
        splitLongVideo: Boolean,
        onProgress: (Float) -> Unit
    ): Result<List<HdPreparedAsset>> {
        val retriever = MediaMetadataRetriever()
        val assets = mutableListOf<HdPreparedAsset>()
        try {
            retriever.setDataSource(context, source.uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                ?: source.durationMs
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            val totalUs = durationMs * 1000L
            if (totalUs <= 0L) {
                return Result.failure(IllegalArgumentException("Unable to read video duration"))
            }

            val hdDir = File(context.cacheDir, "hd_status").apply {
                if (exists()) deleteRecursively()
                mkdirs()
            }

            val chunkDurationUs = if (splitLongVideo) CHUNK_DURATION_US else totalUs
            val segments = ((totalUs + chunkDurationUs - 1) / chunkDurationUs).toInt().coerceAtLeast(1)

            for (i in 0 until segments) {
                val startUs = i * chunkDurationUs
                val endUs = minOf(startUs + chunkDurationUs, totalUs)
                val fileName = "WA_HD_Clip_${i + 1}_${System.currentTimeMillis()}.mp4"
                val partFile = File(hdDir, fileName)

                val writtenUs = remuxVideoSegment(
                    context = context,
                    sourceUri = source.uri,
                    outputFile = partFile,
                    startUs = startUs,
                    endUs = endUs,
                    rotationDegrees = rotation
                )

                if (partFile.exists() && partFile.length() > 0L) {
                    val galleryUri = exportVideoToHdFolder(context, partFile, fileName)
                    val shareUri = galleryUri ?: FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        partFile
                    )
                    val secs = (writtenUs / 1_000_000L).coerceAtLeast(1)
                    assets.add(
                        HdPreparedAsset(
                            title = if (segments > 1) "HD Part ${i + 1} (${secs}s)" else "HD Status Video (${secs}s)",
                            uri = shareUri,
                            isVideo = true,
                            width = source.width,
                            height = source.height,
                            sizeBytes = partFile.length(),
                            folderDisplay = "Movies/WA Toolkit HD"
                        )
                    )
                }
                onProgress((i + 1).toFloat() / segments.toFloat())
            }

            return if (assets.isEmpty()) {
                Result.failure(IllegalStateException("No video tracks exported"))
            } else {
                Result.success(assets)
            }
        } catch (e: Exception) {
            return Result.failure(e)
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    fun renderFramed916Bitmap(
        source: Bitmap,
        targetW: Int,
        targetH: Int,
        mode: StatusFramingMode
    ): Bitmap {
        val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        when (mode) {
            StatusFramingMode.CLEAN_CROP -> {
                val scale = max(targetW.toFloat() / source.width, targetH.toFloat() / source.height)
                val scaledW = source.width * scale
                val scaledH = source.height * scale
                val left = (targetW - scaledW) / 2f
                val top = (targetH - scaledH) / 2f
                canvas.drawBitmap(source, null, RectF(left, top, left + scaledW, top + scaledH), paint)
            }

            StatusFramingMode.FIT_BLUR -> {
                // Fast multi-step downscale + box blur for lush rainy-glass bokeh background
                val blurredBg = createBlurredBackground(source, targetW, targetH)
                canvas.drawBitmap(blurredBg, 0f, 0f, paint)
                blurredBg.recycle()

                // Subtle dark forest tint over background so foreground pops cleanly
                canvas.drawColor(0x55060E0A)

                val fitScale = min(targetW.toFloat() / source.width, targetH.toFloat() / source.height)
                val fitW = source.width * fitScale
                val fitH = source.height * fitScale
                val left = (targetW - fitW) / 2f
                val top = (targetH - fitH) / 2f
                canvas.drawBitmap(source, null, RectF(left, top, left + fitW, top + fitH), paint)
            }
        }
        return out
    }

    private fun createBlurredBackground(source: Bitmap, targetW: Int, targetH: Int): Bitmap {
        val tinyW = 72
        val tinyH = 128
        val tiny = Bitmap.createBitmap(tinyW, tinyH, Bitmap.Config.ARGB_8888)
        val tinyCanvas = Canvas(tiny)
        val scale = max(tinyW.toFloat() / source.width, tinyH.toFloat() / source.height)
        val sw = source.width * scale
        val sh = source.height * scale
        val left = (tinyW - sw) / 2f
        val top = (tinyH - sh) / 2f
        tinyCanvas.drawBitmap(
            source,
            null,
            RectF(left, top, left + sw, top + sh),
            Paint(Paint.FILTER_BITMAP_FLAG)
        )

        val blurredTiny = fastBoxBlur(tiny, radius = 6)
        tiny.recycle()

        val fullBg = Bitmap.createScaledBitmap(blurredTiny, targetW, targetH, true)
        if (fullBg !== blurredTiny) blurredTiny.recycle()
        return fullBg
    }

    private fun fastBoxBlur(src: Bitmap, radius: Int): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        val out = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        for (y in 0 until h) {
            for (x in 0 until w) {
                var rSum = 0
                var gSum = 0
                var bSum = 0
                var count = 0
                for (dx in -radius..radius) {
                    val nx = (x + dx).coerceIn(0, w - 1)
                    val p = pixels[y * w + nx]
                    rSum += (p shr 16) and 0xFF
                    gSum += (p shr 8) and 0xFF
                    bSum += p and 0xFF
                    count++
                }
                out[y * w + x] = (0xFF shl 24) or ((rSum / count) shl 16) or ((gSum / count) shl 8) or (bSum / count)
            }
        }
        for (x in 0 until w) {
            for (y in 0 until h) {
                var rSum = 0
                var gSum = 0
                var bSum = 0
                var count = 0
                for (dy in -radius..radius) {
                    val ny = (y + dy).coerceIn(0, h - 1)
                    val p = out[ny * w + x]
                    rSum += (p shr 16) and 0xFF
                    gSum += (p shr 8) and 0xFF
                    bSum += p and 0xFF
                    count++
                }
                pixels[y * w + x] = (0xFF shl 24) or ((rSum / count) shl 16) or ((gSum / count) shl 8) or (bSum / count)
            }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun decodeOrientedBitmap(context: Context, uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        val maxDim = max(bounds.outWidth, bounds.outHeight)
        var sampleSize = 1
        while (maxDim / sampleSize > 2880) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return null

        val orientation = readExifOrientation(context, uri)
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            else -> return raw
        }
        val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (rotated !== raw) raw.recycle()
        return rotated
    }

    private fun readExifOrientation(context: Context, uri: Uri): Int {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
    }

    private fun remuxVideoSegment(
        context: Context,
        sourceUri: Uri,
        outputFile: File,
        startUs: Long,
        endUs: Long,
        rotationDegrees: Int
    ): Long {
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        var maxWrittenUs = 0L
        try {
            extractor.setDataSource(context, sourceUri, null)
            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            if (rotationDegrees != 0) {
                muxer.setOrientationHint(rotationDegrees)
            }
            val trackMap = mutableMapOf<Int, Int>()
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                    extractor.selectTrack(i)
                    trackMap[i] = muxer.addTrack(format)
                }
            }
            if (trackMap.isEmpty()) return 0L

            muxer.start()
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            val buffer = ByteBuffer.allocate(BUFFER_SIZE)
            val info = MediaCodec.BufferInfo()
            var basePtsUs: Long? = null

            while (true) {
                val track = extractor.sampleTrackIndex
                if (track < 0) break
                val pts = extractor.sampleTime
                if (pts > endUs) break
                val size = extractor.readSampleData(buffer, 0)
                if (size < 0) break

                val mapped = trackMap[track]
                if (mapped != null && pts >= startUs) {
                    val anchor = basePtsUs ?: pts.also { basePtsUs = it }
                    val adjustedPts = (pts - anchor).coerceAtLeast(0L)
                    info.offset = 0
                    info.size = size
                    info.presentationTimeUs = adjustedPts
                    info.flags = extractor.sampleFlags
                    muxer.writeSampleData(mapped, buffer, info)
                    if (adjustedPts > maxWrittenUs) maxWrittenUs = adjustedPts
                }
                extractor.advance()
            }
            muxer.stop()
        } finally {
            try {
                muxer?.release()
            } catch (_: Exception) {
            }
            try {
                extractor.release()
            } catch (_: Exception) {
            }
        }
        return maxWrittenUs
    }

    private fun exportImageToHdFolder(context: Context, sourceFile: File, displayName: String): Uri? {
        return try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/WA Toolkit HD")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val destUri = resolver.insert(
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                values
            ) ?: return null
            sourceFile.inputStream().use { input ->
                resolver.openOutputStream(destUri)?.use { output -> input.copyTo(output) }
            }
            resolver.update(destUri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
            destUri
        } catch (_: Exception) {
            null
        }
    }

    private fun exportVideoToHdFolder(context: Context, sourceFile: File, displayName: String): Uri? {
        return try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/WA Toolkit HD")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val destUri = resolver.insert(
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                values
            ) ?: return null
            sourceFile.inputStream().use { input ->
                resolver.openOutputStream(destUri)?.use { output -> input.copyTo(output) }
            }
            resolver.update(destUri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
            destUri
        } catch (_: Exception) {
            null
        }
    }

    fun formatBitrateMbps(bps: Long): String {
        if (bps <= 0L) return "HD"
        val mbps = (bps / 1_000_000.0)
        return "${((mbps * 10.0).roundToInt() / 10.0)} Mbps"
    }
}

package com.example.util

import android.content.ContentValues
import android.content.Context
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
import java.nio.ByteBuffer

data class SplitVideoChunk(
    val title: String,
    val uri: Uri,
    val durationMs: Long,
    val sizeBytes: Long
)

object VideoSplitterEngine {

    private const val CHUNK_DURATION_US = 30_000_000L // 30 seconds
    private const val BUFFER_SIZE = 1024 * 1024 // 1 MB buffer

    suspend fun splitVideoInto30SecChunks(
        context: Context,
        sourceUri: Uri,
        onProgress: (Float) -> Unit
    ): Result<List<SplitVideoChunk>> = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        val results = mutableListOf<SplitVideoChunk>()
        try {
            retriever.setDataSource(context, sourceUri)
            val totalDurationMs = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val rotation = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                ?.toIntOrNull() ?: 0

            val totalDurationUs = totalDurationMs * 1000L
            if (totalDurationUs <= 0L) {
                return@withContext Result.failure(IllegalArgumentException("Unable to read video duration"))
            }

            val outputDir = File(context.cacheDir, "split_videos").apply {
                if (exists()) deleteRecursively()
                mkdirs()
            }

            val totalSegments = ((totalDurationUs + CHUNK_DURATION_US - 1) / CHUNK_DURATION_US).toInt().coerceAtLeast(1)

            for (segmentIndex in 0 until totalSegments) {
                val startUs = segmentIndex * CHUNK_DURATION_US
                val endUs = minOf(startUs + CHUNK_DURATION_US, totalDurationUs)
                val partFile = File(outputDir, "WA_Status_Part_${segmentIndex + 1}.mp4")

                val actualDurationUs = writeSegment(
                    context = context,
                    sourceUri = sourceUri,
                    outputFile = partFile,
                    startUs = startUs,
                    endUs = endUs,
                    rotationDegrees = rotation
                )

                if (partFile.exists() && partFile.length() > 0L) {
                    val savedGalleryUri = exportChunkToMovies(context, partFile, partFile.name)
                    val shareableUri = savedGalleryUri ?: FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        partFile
                    )
                    results.add(
                        SplitVideoChunk(
                            title = "Part ${segmentIndex + 1} (${(actualDurationUs / 1_000_000L).coerceAtLeast(1)}s)",
                            uri = shareableUri,
                            durationMs = (actualDurationUs / 1000L).coerceAtLeast(1000L),
                            sizeBytes = partFile.length()
                        )
                    )
                }
                onProgress((segmentIndex + 1).toFloat() / totalSegments.toFloat())
            }

            Result.success(results)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun writeSegment(
        context: Context,
        sourceUri: Uri,
        outputFile: File,
        startUs: Long,
        endUs: Long,
        rotationDegrees: Int
    ): Long {
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        var maxWrittenPtsUs = 0L

        try {
            extractor.setDataSource(context, sourceUri, null)
            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            if (rotationDegrees != 0) {
                muxer.setOrientationHint(rotationDegrees)
            }

            val trackIndexMap = mutableMapOf<Int, Int>()
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                    extractor.selectTrack(i)
                    trackIndexMap[i] = muxer.addTrack(format)
                }
            }

            if (trackIndexMap.isEmpty()) return 0L

            muxer.start()
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)

            val buffer = ByteBuffer.allocate(BUFFER_SIZE)
            val bufferInfo = MediaCodec.BufferInfo()
            var basePtsUs: Long? = null

            while (true) {
                val sampleTrack = extractor.sampleTrackIndex
                if (sampleTrack < 0) break

                val sampleTimeUs = extractor.sampleTime
                if (sampleTimeUs < 0L || sampleTimeUs > endUs) {
                    if (sampleTimeUs > endUs) break
                }

                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break

                val mappedTrack = trackIndexMap[sampleTrack]
                if (mappedTrack != null && sampleTimeUs >= startUs) {
                    val anchor = basePtsUs ?: sampleTimeUs.also { basePtsUs = it }
                    val adjustedPts = (sampleTimeUs - anchor).coerceAtLeast(0L)
                    bufferInfo.offset = 0
                    bufferInfo.size = sampleSize
                    bufferInfo.presentationTimeUs = adjustedPts
                    bufferInfo.flags = extractor.sampleFlags
                    muxer.writeSampleData(mappedTrack, buffer, bufferInfo)
                    if (adjustedPts > maxWrittenPtsUs) {
                        maxWrittenPtsUs = adjustedPts
                    }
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
        return maxWrittenPtsUs
    }

    private fun exportChunkToMovies(context: Context, sourceFile: File, displayName: String): Uri? {
        return try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "${System.currentTimeMillis()}_$displayName")
                put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/WA Toolkit")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val destUri = resolver.insert(
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                values
            ) ?: return null

            sourceFile.inputStream().use { input ->
                resolver.openOutputStream(destUri)?.use { output ->
                    input.copyTo(output)
                }
            }
            resolver.update(
                destUri,
                ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) },
                null,
                null
            )
            destUri
        } catch (_: Exception) {
            null
        }
    }
}

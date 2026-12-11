package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.RectF
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.opengl.GLUtils
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.Surface
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.max

data class StickerVideoSourceInfo(
    val uri: Uri,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val hasAudio: Boolean
)

data class SoundStickerExportResult(
    val mp4Uri: Uri,
    val mp4SizeBytes: Long,
    val durationMs: Long,
    val hasAudio: Boolean,
    val webpUri: Uri? = null,
    val webpSizeBytes: Long = 0L
)

object SoundStickerEngine {

    private const val STICKER_SIZE = 512
    private const val VIDEO_FPS = 15
    private const val VIDEO_BITRATE = 1_600_000
    private const val WEBP_MAX_FRAMES = 48

    suspend fun inspectVideo(context: Context, uri: Uri): StickerVideoSourceInfo = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        val extractor = MediaExtractor()
        try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 512
            val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 512
            val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            val (effW, effH) = if (rot == 90 || rot == 270) h to w else w to h

            var hasAudio = false
            try {
                extractor.setDataSource(context, uri, null)
                for (i in 0 until extractor.trackCount) {
                    val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME).orEmpty()
                    if (mime.startsWith("audio/")) {
                        hasAudio = true
                        break
                    }
                }
            } catch (_: Exception) {
            }

            StickerVideoSourceInfo(
                uri = uri,
                durationMs = durationMs,
                width = effW,
                height = effH,
                hasAudio = hasAudio
            )
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
            try {
                extractor.release()
            } catch (_: Exception) {
            }
        }
    }

    suspend fun createSoundStickerClip(
        context: Context,
        source: StickerVideoSourceInfo,
        trimStartMs: Long,
        trimEndMs: Long,
        whiteBorder: Boolean,
        cornerRadiusDp: Float,
        caption: String,
        exportAnimatedWebp: Boolean,
        onProgress: (Float) -> Unit
    ): Result<SoundStickerExportResult> = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        val webpBitmaps = mutableListOf<Bitmap>()
        try {
            val safeStartMs = trimStartMs.coerceIn(0L, (source.durationMs - 500L).coerceAtLeast(0L))
            val safeEndMs = trimEndMs.coerceIn(safeStartMs + 500L, source.durationMs.coerceAtLeast(safeStartMs + 500L))
            val clipDurationMs = (safeEndMs - safeStartMs).coerceAtLeast(500L)

            val outDir = File(context.cacheDir, "sound_stickers").apply {
                if (exists()) deleteRecursively()
                mkdirs()
            }
            val videoOnlyFile = File(outDir, "video_only.mp4")
            val finalMp4Name = "WA_SoundSticker_${System.currentTimeMillis()}.mp4"
            val finalMp4File = File(outDir, finalMp4Name)

            retriever.setDataSource(context, source.uri)

            val totalFrames = ((clipDurationMs * VIDEO_FPS) / 1000L).toInt().coerceIn(5, VIDEO_FPS * 15)
            val frameStepUs = (clipDurationMs * 1000L) / totalFrames
            val webpStride = max(1, (totalFrames + WEBP_MAX_FRAMES - 1) / WEBP_MAX_FRAMES)

            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, STICKER_SIZE, STICKER_SIZE).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, VIDEO_BITRATE)
                setInteger(MediaFormat.KEY_FRAME_RATE, VIDEO_FPS)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = encoder.createInputSurface()
            encoder.start()

            val glWriter = GlBitmapSurfaceWriter(inputSurface, STICKER_SIZE, STICKER_SIZE)
            val videoMuxer = MediaMuxer(videoOnlyFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var muxerVideoTrack = -1
            var muxerStarted = false
            val bufferInfo = MediaCodec.BufferInfo()
            var encodedFrameIdx = 0L

            try {
                for (i in 0 until totalFrames) {
                    val sampleTimeUs = safeStartMs * 1000L + i * frameStepUs
                    val rawFrame = extractScaledFrame(retriever, sampleTimeUs)

                    val mp4Frame = renderStickerBitmap(
                        sourceFrame = rawFrame,
                        sizePx = STICKER_SIZE,
                        cornerRadiusPx = cornerRadiusDp * 2.2f,
                        whiteBorder = whiteBorder,
                        caption = caption,
                        transparentBackground = false
                    )
                    val ptsNs = (i * 1_000_000_000L) / VIDEO_FPS
                    glWriter.drawBitmap(mp4Frame, ptsNs)
                    mp4Frame.recycle()

                    if (exportAnimatedWebp && i % webpStride == 0 && webpBitmaps.size < WEBP_MAX_FRAMES) {
                        val webpFrame = renderStickerBitmap(
                            sourceFrame = rawFrame,
                            sizePx = STICKER_SIZE,
                            cornerRadiusPx = cornerRadiusDp * 2.2f,
                            whiteBorder = whiteBorder,
                            caption = caption,
                            transparentBackground = true
                        )
                        webpBitmaps.add(webpFrame)
                    }
                    rawFrame?.recycle()

                    encodedFrameIdx = drainEncoder(
                        encoder = encoder,
                        muxer = videoMuxer,
                        bufferInfo = bufferInfo,
                        endOfStream = false,
                        currentTrackIndex = muxerVideoTrack,
                        currentMuxerStarted = muxerStarted,
                        startFrameIdx = encodedFrameIdx,
                        onTrackAdded = { track -> muxerVideoTrack = track },
                        onMuxerStarted = { muxerStarted = true }
                    )

                    onProgress(0.05f + 0.72f * ((i + 1).toFloat() / totalFrames.toFloat()))
                }

                encoder.signalEndOfInputStream()
                drainEncoder(
                    encoder = encoder,
                    muxer = videoMuxer,
                    bufferInfo = bufferInfo,
                    endOfStream = true,
                    currentTrackIndex = muxerVideoTrack,
                    currentMuxerStarted = muxerStarted,
                    startFrameIdx = encodedFrameIdx,
                    onTrackAdded = { track -> muxerVideoTrack = track },
                    onMuxerStarted = { muxerStarted = true }
                )
            } finally {
                glWriter.release()
                try {
                    encoder.stop()
                } catch (_: Exception) {
                }
                encoder.release()
                try {
                    if (muxerStarted) videoMuxer.stop()
                } catch (_: Exception) {
                }
                videoMuxer.release()
            }

            onProgress(0.84f)

            // Mux rendered video with trimmed original audio track
            val audioIncluded = muxVideoWithTrimmedAudio(
                context = context,
                videoOnlyFile = videoOnlyFile,
                originalSourceUri = source.uri,
                outputFile = finalMp4File,
                trimStartUs = safeStartMs * 1000L,
                trimEndUs = safeEndMs * 1000L
            )

            val savedMp4Uri = exportMp4ToMediaStore(context, finalMp4File, finalMp4Name)
            val shareMp4Uri = savedMp4Uri ?: FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                finalMp4File
            )

            var shareWebpUri: Uri? = null
            var webpSize = 0L
            if (exportAnimatedWebp && webpBitmaps.isNotEmpty()) {
                onProgress(0.92f)
                val webpName = "WA_Sticker_${System.currentTimeMillis()}.webp"
                val webpFile = File(outDir, webpName)
                val frameDurationMs = ((clipDurationMs / webpBitmaps.size).toInt()).coerceIn(40, 250)
                val webpOk = AnimatedWebpEncoder.encodeAnimatedWebp(
                    frames = webpBitmaps,
                    frameDurationMs = frameDurationMs,
                    outputFile = webpFile
                )
                if (webpOk) {
                    webpSize = webpFile.length()
                    val savedWebp = exportWebpToMediaStore(context, webpFile, webpName)
                    shareWebpUri = savedWebp ?: FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        webpFile
                    )
                }
            }

            onProgress(1f)

            Result.success(
                SoundStickerExportResult(
                    mp4Uri = shareMp4Uri,
                    mp4SizeBytes = finalMp4File.length(),
                    durationMs = clipDurationMs,
                    hasAudio = audioIncluded,
                    webpUri = shareWebpUri,
                    webpSizeBytes = webpSize
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            webpBitmaps.forEach { if (!it.isRecycled) it.recycle() }
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun extractScaledFrame(retriever: MediaMetadataRetriever, timeUs: Long): Bitmap? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                retriever.getScaledFrameAtTime(
                    timeUs,
                    MediaMetadataRetriever.OPTION_CLOSEST,
                    STICKER_SIZE,
                    STICKER_SIZE
                )
            } else {
                retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST)
            }
        } catch (_: Exception) {
            retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        }
    }

    private fun renderStickerBitmap(
        sourceFrame: Bitmap?,
        sizePx: Int,
        cornerRadiusPx: Float,
        whiteBorder: Boolean,
        caption: String,
        transparentBackground: Boolean
    ): Bitmap {
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        if (transparentBackground) {
            canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        } else {
            canvas.drawColor(0xFF0A1611.toInt())
        }

        val pad = if (whiteBorder) 20f else 12f
        val rect = RectF(pad, pad, sizePx - pad, sizePx - pad)
        val radius = cornerRadiusPx.coerceIn(12f, sizePx * 0.45f)

        // Subtle die-cut drop shadow
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x66000000
            setShadowLayer(10f, 0f, 5f, 0x99000000.toInt())
        }
        canvas.drawRoundRect(rect, radius, radius, shadowPaint)

        // Clip rounded square and draw center-cropped video frame
        val clipPath = Path().apply {
            addRoundRect(rect, radius, radius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        if (sourceFrame != null) {
            val scale = max(rect.width() / sourceFrame.width, rect.height() / sourceFrame.height)
            val sw = sourceFrame.width * scale
            val sh = sourceFrame.height * scale
            val left = rect.centerX() - sw / 2f
            val top = rect.centerY() - sh / 2f
            canvas.drawBitmap(
                sourceFrame,
                null,
                RectF(left, top, left + sw, top + sh),
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
        } else {
            canvas.drawColor(0xFF132A21.toInt())
        }

        // Optional custom sticker caption overlay
        val cleanCaption = caption.trim()
        if (cleanCaption.isNotEmpty()) {
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 36f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val textWidth = textPaint.measureText(cleanCaption).coerceAtMost(rect.width() - 48f)
            val pillRect = RectF(
                rect.centerX() - textWidth / 2f - 24f,
                rect.bottom - 76f,
                rect.centerX() + textWidth / 2f + 24f,
                rect.bottom - 20f
            )
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xCC07110D.toInt()
            }
            canvas.drawRoundRect(pillRect, 26f, 26f, pillPaint)
            val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
                color = 0xAA4ADE80.toInt()
            }
            canvas.drawRoundRect(pillRect, 26f, 26f, pillBorder)

            val fm = textPaint.fontMetrics
            val textY = pillRect.centerY() - (fm.ascent + fm.descent) / 2f
            canvas.drawText(cleanCaption, rect.centerX(), textY, textPaint)
        }

        canvas.restore()

        // Crisp die-cut white sticker border
        if (whiteBorder) {
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 14f
                color = Color.WHITE
            }
            canvas.drawRoundRect(rect, radius, radius, borderPaint)
        }

        return out
    }

    private fun drainEncoder(
        encoder: MediaCodec,
        muxer: MediaMuxer,
        bufferInfo: MediaCodec.BufferInfo,
        endOfStream: Boolean,
        currentTrackIndex: Int,
        currentMuxerStarted: Boolean,
        startFrameIdx: Long,
        onTrackAdded: (Int) -> Unit,
        onMuxerStarted: () -> Unit
    ): Long {
        var trackIndex = currentTrackIndex
        var muxerStarted = currentMuxerStarted
        var frameIdx = startFrameIdx
        val timeoutUs = if (endOfStream) 10_000L else 2_000L

        while (true) {
            val outputIndex = encoder.dequeueOutputBuffer(bufferInfo, timeoutUs)
            when {
                outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!endOfStream) break
                }
                outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    if (!muxerStarted) {
                        trackIndex = muxer.addTrack(encoder.outputFormat)
                        onTrackAdded(trackIndex)
                        muxer.start()
                        muxerStarted = true
                        onMuxerStarted()
                    }
                }
                outputIndex >= 0 -> {
                    val encodedData = encoder.getOutputBuffer(outputIndex)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                        bufferInfo.size = 0
                    }
                    if (encodedData != null && bufferInfo.size > 0 && muxerStarted) {
                        encodedData.position(bufferInfo.offset)
                        encodedData.limit(bufferInfo.offset + bufferInfo.size)
                        bufferInfo.presentationTimeUs = (frameIdx * 1_000_000L) / VIDEO_FPS
                        frameIdx++
                        muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                    }
                    encoder.releaseOutputBuffer(outputIndex, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        break
                    }
                }
            }
        }
        return frameIdx
    }

    private fun muxVideoWithTrimmedAudio(
        context: Context,
        videoOnlyFile: File,
        originalSourceUri: Uri,
        outputFile: File,
        trimStartUs: Long,
        trimEndUs: Long
    ): Boolean {
        val videoExtractor = MediaExtractor()
        val audioExtractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        var audioAdded = false

        try {
            videoExtractor.setDataSource(videoOnlyFile.absolutePath)
            audioExtractor.setDataSource(context, originalSourceUri, null)

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            var sourceVideoTrack = -1
            var muxedVideoTrack = -1
            for (i in 0 until videoExtractor.trackCount) {
                val fmt = videoExtractor.getTrackFormat(i)
                if (fmt.getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true) {
                    sourceVideoTrack = i
                    videoExtractor.selectTrack(i)
                    muxedVideoTrack = muxer.addTrack(fmt)
                    break
                }
            }

            var sourceAudioTrack = -1
            var muxedAudioTrack = -1
            for (i in 0 until audioExtractor.trackCount) {
                val fmt = audioExtractor.getTrackFormat(i)
                if (fmt.getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true) {
                    sourceAudioTrack = i
                    audioExtractor.selectTrack(i)
                    try {
                        muxedAudioTrack = muxer.addTrack(fmt)
                        audioAdded = true
                    } catch (_: Exception) {
                        audioAdded = false
                        sourceAudioTrack = -1
                    }
                    break
                }
            }

            if (sourceVideoTrack < 0 || muxedVideoTrack < 0) return false

            muxer.start()
            val buffer = ByteBuffer.allocate(512 * 1024)
            val info = MediaCodec.BufferInfo()

            // Copy all rendered video samples
            while (true) {
                val size = videoExtractor.readSampleData(buffer, 0)
                if (size < 0) break
                info.offset = 0
                info.size = size
                info.presentationTimeUs = videoExtractor.sampleTime
                info.flags = videoExtractor.sampleFlags
                muxer.writeSampleData(muxedVideoTrack, buffer, info)
                videoExtractor.advance()
            }

            // Copy trimmed audio samples aligned to t=0
            if (audioAdded && sourceAudioTrack >= 0 && muxedAudioTrack >= 0) {
                audioExtractor.seekTo(trimStartUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                var baseAudioPtsUs: Long? = null
                while (true) {
                    val pts = audioExtractor.sampleTime
                    if (pts < 0L || pts > trimEndUs) break
                    val size = audioExtractor.readSampleData(buffer, 0)
                    if (size < 0) break
                    if (pts >= trimStartUs) {
                        val anchor = baseAudioPtsUs ?: pts.also { baseAudioPtsUs = it }
                        info.offset = 0
                        info.size = size
                        info.presentationTimeUs = (pts - anchor).coerceAtLeast(0L)
                        info.flags = audioExtractor.sampleFlags
                        muxer.writeSampleData(muxedAudioTrack, buffer, info)
                    }
                    audioExtractor.advance()
                }
            }

            muxer.stop()
            return audioAdded
        } finally {
            try {
                muxer?.release()
            } catch (_: Exception) {
            }
            try {
                videoExtractor.release()
            } catch (_: Exception) {
            }
            try {
                audioExtractor.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun exportMp4ToMediaStore(context: Context, file: File, displayName: String): Uri? {
        return try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/WA Toolkit Stickers")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val destUri = resolver.insert(
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                values
            ) ?: return null
            file.inputStream().use { input ->
                resolver.openOutputStream(destUri)?.use { output -> input.copyTo(output) }
            }
            resolver.update(destUri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
            destUri
        } catch (_: Exception) {
            null
        }
    }

    private fun exportWebpToMediaStore(context: Context, file: File, displayName: String): Uri? {
        return try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, "image/webp")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/WA Toolkit Stickers")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val destUri = resolver.insert(
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                values
            ) ?: return null
            file.inputStream().use { input ->
                resolver.openOutputStream(destUri)?.use { output -> input.copyTo(output) }
            }
            resolver.update(destUri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
            destUri
        } catch (_: Exception) {
            null
        }
    }
}

/**
 * Minimal EGL14/GLES2 helper that uploads rendered 512x512 sticker Bitmaps
 * directly into MediaCodec's input Surface with exact presentation timestamps.
 */
private class GlBitmapSurfaceWriter(
    surface: Surface,
    private val width: Int,
    private val height: Int
) {
    private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
    private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
    private var program = 0
    private var textureId = 0

    private val vertexData: FloatBuffer = ByteBuffer
        .allocateDirect(16 * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            // x, y, u, v
            put(
                floatArrayOf(
                    -1f, -1f, 0f, 1f,
                    1f, -1f, 1f, 1f,
                    -1f, 1f, 0f, 0f,
                    1f, 1f, 1f, 0f
                )
            )
            position(0)
        }

    init {
        eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        val version = IntArray(2)
        EGL14.eglInitialize(eglDisplay, version, 0, version, 1)

        val attribList = intArrayOf(
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            0x3142, 1, // EGL_RECORDABLE_ANDROID
            EGL14.EGL_NONE
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val numConfigs = IntArray(1)
        EGL14.eglChooseConfig(eglDisplay, attribList, 0, configs, 0, 1, numConfigs, 0)

        val ctxAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
        eglContext = EGL14.eglCreateContext(eglDisplay, configs[0], EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)

        val surfAttribs = intArrayOf(EGL14.EGL_NONE)
        eglSurface = EGL14.eglCreateWindowSurface(eglDisplay, configs[0], surface, surfAttribs, 0)
        EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)

        setupGl()
    }

    private fun setupGl() {
        val vs = compileShader(
            GLES20.GL_VERTEX_SHADER,
            """
            attribute vec2 aPos;
            attribute vec2 aTex;
            varying vec2 vTex;
            void main() {
                gl_Position = vec4(aPos, 0.0, 1.0);
                vTex = aTex;
            }
            """.trimIndent()
        )
        val fs = compileShader(
            GLES20.GL_FRAGMENT_SHADER,
            """
            precision mediump float;
            varying vec2 vTex;
            uniform sampler2D uTex;
            void main() {
                gl_FragColor = texture2D(uTex, vTex);
            }
            """.trimIndent()
        )
        program = GLES20.glCreateProgram().also {
            GLES20.glAttachShader(it, vs)
            GLES20.glAttachShader(it, fs)
            GLES20.glLinkProgram(it)
        }
        val texIds = IntArray(1)
        GLES20.glGenTextures(1, texIds, 0)
        textureId = texIds[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
    }

    private fun compileShader(type: Int, src: String): Int {
        return GLES20.glCreateShader(type).also {
            GLES20.glShaderSource(it, src)
            GLES20.glCompileShader(it)
        }
    }

    fun drawBitmap(bitmap: Bitmap, ptsNs: Long) {
        GLES20.glViewport(0, 0, width, height)
        GLES20.glUseProgram(program)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)

        val aPos = GLES20.glGetAttribLocation(program, "aPos")
        val aTex = GLES20.glGetAttribLocation(program, "aTex")

        vertexData.position(0)
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 2, GLES20.GL_FLOAT, false, 16, vertexData)

        vertexData.position(2)
        GLES20.glEnableVertexAttribArray(aTex)
        GLES20.glVertexAttribPointer(aTex, 2, GLES20.GL_FLOAT, false, 16, vertexData)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

        EGLExt.eglPresentationTimeANDROID(eglDisplay, eglSurface, ptsNs)
        EGL14.eglSwapBuffers(eglDisplay, eglSurface)
    }

    fun release() {
        if (eglDisplay !== EGL14.EGL_NO_DISPLAY) {
            EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            EGL14.eglDestroySurface(eglDisplay, eglSurface)
            EGL14.eglDestroyContext(eglDisplay, eglContext)
            EGL14.eglReleaseThread()
            EGL14.eglTerminate(eglDisplay)
        }
        eglDisplay = EGL14.EGL_NO_DISPLAY
        eglContext = EGL14.EGL_NO_CONTEXT
        eglSurface = EGL14.EGL_NO_SURFACE
    }
}

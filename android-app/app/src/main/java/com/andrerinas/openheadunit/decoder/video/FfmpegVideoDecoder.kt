package com.andrerinas.openheadunit.decoder.video

import android.view.Surface
import androidx.annotation.Keep

/**
 * Headunit Lite uses pure hardware MediaCodec decoding for lower latency, lower CPU usage,
 * and a significantly smaller APK footprint (no bundled FFmpeg shared libraries).
 */
@Keep
class FfmpegVideoDecoder(
    private val codecType: VideoDecoder.CodecType,
    private val surface: Surface?,
    private val yuvFrameSink: SoftwareYuvFrameSink?,
    private val width: Int,
    private val height: Int,
    private val isCurrent: () -> Boolean = { true },
    private val beforeRender: PresentationGate? = null,
) {
    fun interface PresentationGate { fun beforeRender(presentationTimeUs: Long): Boolean }

    val isStarted: Boolean get() = false
    var keyframeRendered: Boolean = false
        private set
    var outputWidth: Int = 0
        private set
    var outputHeight: Int = 0
        private set

    fun start(): Boolean = false

    fun decode(
        buffer: ByteArray,
        offset: Int,
        size: Int,
        presentationTimeUs: Long = System.nanoTime() / 1000L,
        repairEligible: Boolean = true,
    ): Int = 0

    fun stop() {
        keyframeRendered = false
        outputWidth = 0
        outputHeight = 0
    }

    companion object {
        const val CODEC_ID_H264 = 1
        const val CODEC_ID_HEVC = 2
        const val RENDERED_KEYFRAME = 1 shl 30

        @JvmStatic
        fun isAvailable(@Suppress("UNUSED_PARAMETER") codecType: VideoDecoder.CodecType): Boolean = false
    }
}

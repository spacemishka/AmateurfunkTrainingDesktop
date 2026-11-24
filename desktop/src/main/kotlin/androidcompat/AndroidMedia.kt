package android.media

import javax.sound.sampled.AudioFormat as JvmAudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.DataLine
import javax.sound.sampled.SourceDataLine

class AudioFormat private constructor(
    val encoding: Int,
    val sampleRate: Int,
    val channelMask: Int,
) {
    class Builder {
        private var encoding: Int = ENCODING_PCM_16BIT
        private var sampleRate: Int = 44100
        private var channelMask: Int = CHANNEL_OUT_MONO

        fun setEncoding(encoding: Int): Builder = apply { this.encoding = encoding }
        fun setSampleRate(sampleRate: Int): Builder = apply { this.sampleRate = sampleRate }
        fun setChannelMask(channelMask: Int): Builder = apply { this.channelMask = channelMask }
        fun build(): AudioFormat = AudioFormat(encoding, sampleRate, channelMask)
    }

    companion object {
        const val ENCODING_PCM_16BIT = 2
        const val ENCODING_PCM_8BIT = 1
        const val ENCODING_PCM_FLOAT = 4
        const val CHANNEL_OUT_MONO = 4
        const val CHANNEL_OUT_STEREO = 12
        const val CHANNEL_IN_MONO = 16
        const val CHANNEL_IN_STEREO = 3

        fun jvmFormat(rate: Int, encoding: Int, channelMask: Int): JvmAudioFormat =
            JvmAudioFormat(
                rate.toFloat(),
                16,
                if (channelMask == CHANNEL_OUT_STEREO) 2 else 1,
                true,
                false,
            )
    }
}

class AudioAttributes private constructor(val usage: Int, val contentType: Int) {
    class Builder {
        private var usage: Int = USAGE_MEDIA
        private var contentType: Int = CONTENT_TYPE_MUSIC
        private var flags: Int = 0

        fun setUsage(usage: Int): Builder = apply { this.usage = usage }
        fun setContentType(contentType: Int): Builder = apply { this.contentType = contentType }
        fun setFlags(flags: Int): Builder = apply { this.flags = flags }
        fun build(): AudioAttributes = AudioAttributes(usage, contentType)
    }

    companion object {
        const val USAGE_MEDIA = 1
        const val USAGE_VOICE_COMMUNICATION = 2
        const val USAGE_ALARM = 4
        const val CONTENT_TYPE_MUSIC = 2
        const val CONTENT_TYPE_SPEECH = 1
        const val CONTENT_TYPE_SONIFICATION = 3
    }
}

/** JVM stand-in for the Android streaming AudioTrack, backed by a SourceDataLine. */
class AudioTrack private constructor(
    val sampleRate: Int,
    val channelMask: Int,
    val encoding: Int,
    transferMode: Int,
    bufferSizeInBytes: Int,
) {
    private val format = AudioFormat.jvmFormat(sampleRate, encoding, channelMask)
    private var line: SourceDataLine? = null
    private var initialised = false
    private var playing = false

    val state: Int
        get() = if (initialised) STATE_INITIALIZED else STATE_UNINITIALIZED

    val playState: Int
        get() = if (playing) PLAYSTATE_PLAYING else PLAYSTATE_STOPPED

    init {
        try {
            val info = DataLine.Info(SourceDataLine::class.java, format, bufferSizeInBytes)
            if (AudioSystem.isLineSupported(info)) {
                line = (AudioSystem.getLine(info) as SourceDataLine).also { it.open(format, bufferSizeInBytes) }
                initialised = true
            }
        } catch (_: Exception) {
            initialised = false
        }
    }

    fun getMinBufferSize(): Int = AudioTrack.getMinBufferSize(sampleRate, channelMask, encoding)

    fun play() {
        if (!initialised) return
        line?.start()
        playing = true
    }

    fun stop() {
        if (!initialised) return
        try {
            line?.drain()
        } catch (_: Exception) {
            Unit
        }
        line?.stop()
        playing = false
    }

    fun flush() {
        if (!initialised) return
        line?.flush()
    }

    fun release() {
        if (!initialised) return
        try {
            line?.close()
        } catch (_: Exception) {
            Unit
        }
        line = null
        playing = false
        initialised = false
    }

    fun write(buffer: ShortArray, offsetInElements: Int, countInElements: Int): Int {
        val bytes = ByteArray(countInElements * 2)
        for (i in 0 until countInElements) {
            val v = buffer[offsetInElements + i].toInt()
            bytes[i * 2] = (v and 0xFF).toByte()
            bytes[i * 2 + 1] = ((v shr 8) and 0xFF).toByte()
        }
        return write(bytes, 0, bytes.size)
    }

    fun write(buffer: ByteArray, offsetInBytes: Int, sizeInBytes: Int): Int {
        val target = line ?: return sizeInBytes
        val safeSize = sizeInBytes.coerceAtMost(buffer.size - offsetInBytes).coerceAtLeast(0)
        return try {
            target.write(buffer, offsetInBytes, safeSize)
        } catch (_: Exception) {
            sizeInBytes
        }
    }

    fun write(buffer: ByteArray): Int = write(buffer, 0, buffer.size)

    class Builder {
        private var attributes: AudioAttributes = AudioAttributes.Builder().build()
        private var format: AudioFormat = AudioFormat.Builder().build()
        private var transferMode: Int = MODE_STREAM
        private var bufferSize: Int = 0
        private var sessionType: Int = 0

        fun setAudioAttributes(attributes: AudioAttributes): Builder =
            apply { this.attributes = attributes }

        fun setAudioFormat(format: AudioFormat): Builder = apply { this.format = format }
        fun setTransferMode(transferMode: Int): Builder = apply { this.transferMode = transferMode }
        fun setBufferSizeInBytes(bufferSize: Int): Builder = apply { this.bufferSize = bufferSize }
        fun setSessionType(sessionType: Int): Builder = apply { this.sessionType = sessionType }
        fun setPerformanceMode(performanceMode: Int): Builder = this
        fun setChannelMask(channelMask: Int): Builder = this

        fun build(): AudioTrack {
            val minBuffer = AudioTrack.getMinBufferSize(
                format.sampleRate,
                format.channelMask,
                format.encoding,
            )
            return AudioTrack(
                sampleRate = format.sampleRate,
                channelMask = format.channelMask,
                encoding = format.encoding,
                transferMode = transferMode,
                bufferSizeInBytes = if (bufferSize > 0) maxOf(bufferSize, minBuffer) else minBuffer,
            )
        }
    }

    companion object {
        const val MODE_STREAM = 1
        const val MODE_STATIC = 2
        const val STATE_UNINITIALIZED = 0
        const val STATE_INITIALIZED = 1
        const val STATE_NO_DEVICE = -1
        const val PLAYSTATE_STOPPED = 1
        const val PLAYSTATE_PLAYING = 2
        const val PERFORMANCE_MODE_LATENCY = 1
        const val PERFORMANCE_MODE_LOW_LATENCY = 1
        const val INVALID = 0

        fun getMinBufferSize(
            sampleRate: Int,
            channelConfig: Int,
            audioFormat: Int,
        ): Int {
            val base = 4096
            return try {
                val channels = if (channelConfig == AudioFormat.CHANNEL_OUT_STEREO) 2 else 1
                maxOf(base, (sampleRate / 4) * 2 * channels)
            } catch (_: Exception) {
                base
            }
        }
    }
}

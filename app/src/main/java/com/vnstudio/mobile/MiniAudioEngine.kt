package com.vnstudio.mobile

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Small software synthesizer used by the first VN Studio prototype.
 * It generates sound locally; no samples or network access are required.
 */
class MiniAudioEngine(
    private val bpmProvider: () -> Int,
    private val channelPatternProvider: () -> Array<BooleanArray>,
    private val pianoPatternProvider: () -> Array<BooleanArray>,
    private val channelVolumeProvider: () -> FloatArray,
    private val masterVolumeProvider: () -> Float
) {
    private val running = AtomicBoolean(false)

    @Volatile
    private var audioTrack: AudioTrack? = null

    private var renderThread: Thread? = null

    fun start() {
        if (!running.compareAndSet(false, true)) return

        val minimumBuffer = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        val bufferBytes = maxOf(minimumBuffer, BLOCK_SIZE * 2, 4096)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(SAMPLE_RATE)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (error: Exception) {
            running.set(false)
            throw error
        }

        if (track.state != AudioTrack.STATE_INITIALIZED) {
            running.set(false)
            track.release()
            throw IllegalStateException("Android could not initialize the audio output.")
        }

        audioTrack = track
        try {
            track.play()
        } catch (error: Exception) {
            running.set(false)
            audioTrack = null
            track.release()
            throw error
        }

        renderThread = Thread(
            { renderLoop(track) },
            "VN-Studio-Audio"
        ).apply {
            isDaemon = true
            start()
        }
    }

    fun stop() {
        running.set(false)
        renderThread?.interrupt()
        try {
            renderThread?.join(700)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
        renderThread = null

        val oldTrack = audioTrack
        audioTrack = null
        if (oldTrack != null) {
            try {
                if (oldTrack.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    oldTrack.pause()
                }
                oldTrack.flush()
            } catch (_: Exception) {
                // The output may already have stopped.
            }
            try {
                oldTrack.release()
            } catch (_: Exception) {
                // Ignore a release race during Activity shutdown.
            }
        }
    }

    private fun renderLoop(track: AudioTrack) {
        val output = ShortArray(BLOCK_SIZE)
        val twoPi = 2.0 * PI

        var frame = 0L
        var previousStep = -1
        var stepFrames = SAMPLE_RATE * 60.0 / 110.0 / 4.0

        var kickAge = -1
        var snareAge = -1
        var hatAge = -1
        var bassAge = -1
        var kickPhase = 0.0
        var snarePhase = 0.0
        var bassPhase = 0.0

        val pianoAge = IntArray(12) { -1 }
        val pianoPhase = DoubleArray(12)
        var noiseSeed = 0x13579BDF

        try {
            while (running.get()) {
                val currentBpm = bpmProvider().coerceIn(40, 240)
                stepFrames = SAMPLE_RATE * 60.0 / currentBpm.toDouble() / 4.0

                val channelPattern = channelPatternProvider()
                val pianoPattern = pianoPatternProvider()
                val channelGains = channelVolumeProvider()
                val masterGain = masterVolumeProvider().coerceIn(0f, 1f).toDouble()

                for (index in output.indices) {
                    if (!running.get()) break

                    val step = ((frame / stepFrames).toInt() % 16)
                    if (step != previousStep) {
                        previousStep = step

                        if (channelPattern.getOrNull(0)?.getOrNull(step) == true) kickAge = 0
                        if (channelPattern.getOrNull(1)?.getOrNull(step) == true) snareAge = 0
                        if (channelPattern.getOrNull(2)?.getOrNull(step) == true) hatAge = 0
                        if (channelPattern.getOrNull(3)?.getOrNull(step) == true) bassAge = 0

                        for (note in 0 until 12) {
                            if (pianoPattern.getOrNull(note)?.getOrNull(step) == true) {
                                pianoAge[note] = 0
                                pianoPhase[note] = 0.0
                            }
                        }
                    }

                    var mixed = 0.0

                    if (kickAge >= 0) {
                        val envelope = exp(-kickAge.toDouble() / 7600.0)
                        val frequency = 72.0 + 52.0 * exp(-kickAge.toDouble() / 1900.0)
                        kickPhase += twoPi * frequency / SAMPLE_RATE
                        mixed += sin(kickPhase) * envelope * 0.72 * gain(channelGains, 0)
                        kickAge++
                        if (envelope < 0.001) kickAge = -1
                    }

                    if (snareAge >= 0) {
                        noiseSeed = noiseSeed * 1103515245 + 12345
                        val noise = ((noiseSeed ushr 16) and 0x7fff) / 16384.0 - 1.0
                        val envelope = exp(-snareAge.toDouble() / 2600.0)
                        snarePhase += twoPi * 185.0 / SAMPLE_RATE
                        mixed += (noise * 0.72 + sin(snarePhase) * 0.28) *
                            envelope * 0.34 * gain(channelGains, 1)
                        snareAge++
                        if (envelope < 0.001) snareAge = -1
                    }

                    if (hatAge >= 0) {
                        noiseSeed = noiseSeed * 1103515245 + 12345
                        val noise = ((noiseSeed ushr 16) and 0x7fff) / 16384.0 - 1.0
                        val envelope = exp(-hatAge.toDouble() / 1050.0)
                        mixed += noise * envelope * 0.16 * gain(channelGains, 2)
                        hatAge++
                        if (envelope < 0.001) hatAge = -1
                    }

                    if (bassAge >= 0) {
                        val envelope = exp(-bassAge.toDouble() / 9000.0)
                        bassPhase += twoPi * 55.0 / SAMPLE_RATE
                        mixed += sin(bassPhase) * envelope * 0.30 * gain(channelGains, 3)
                        bassAge++
                        if (envelope < 0.001) bassAge = -1
                    }

                    for (note in 0 until 12) {
                        val age = pianoAge[note]
                        if (age >= 0) {
                            val frequency = 261.63 * Math.pow(2.0, note / 12.0)
                            pianoPhase[note] += twoPi * frequency / SAMPLE_RATE
                            val envelope = exp(-age.toDouble() / 11500.0)
                            mixed += sin(pianoPhase[note]) * envelope *
                                0.13 * gain(channelGains, 3)
                            pianoAge[note] = age + 1
                            if (envelope < 0.001) pianoAge[note] = -1
                        }
                    }

                    val limited = (mixed * masterGain).coerceIn(-0.95, 0.95)
                    output[index] = (limited * 32767.0).toInt().toShort()
                    frame++
                }

                if (!running.get()) break
                val written = track.write(output, 0, output.size, AudioTrack.WRITE_BLOCKING)
                if (written < 0) {
                    Log.e(TAG, "AudioTrack write failed: " + written)
                    running.set(false)
                }
            }
        } catch (error: Exception) {
            if (running.get()) {
                Log.e(TAG, "Audio rendering stopped unexpectedly", error)
            }
            running.set(false)
        }
    }

    private fun gain(values: FloatArray, index: Int): Double =
        (values.getOrNull(index) ?: 0.75f).coerceIn(0f, 1f).toDouble()

    companion object {
        private const val TAG = "VNStudioAudio"
        private const val SAMPLE_RATE = 44100
        private const val BLOCK_SIZE = 512
    }
}

package com.vnstudio.mobile

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.io.InputStream
import java.util.concurrent.atomic.AtomicBoolean

/** Streams a bundled stereo PCM WAV loop from assets without loading the whole file into RAM. */
class SamplePreviewPlayer(private val context: Context) {
    private val active = AtomicBoolean(false)
    @Volatile private var track: AudioTrack? = null
    @Volatile private var worker: Thread? = null

    @Synchronized
    fun play(fileName: String) {
        stop()

        val stream = context.assets.open("samples/$fileName")
        val header = ByteArray(44)
        var headerRead = 0
        while (headerRead < header.size) {
            val count = stream.read(header, headerRead, header.size - headerRead)
            if (count < 0) break
            headerRead += count
        }
        if (headerRead < header.size) {
            stream.close()
            throw IllegalArgumentException("Invalid WAV sample: $fileName")
        }

        val minBuffer = AudioTrack.getMinBufferSize(
            44100,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        val output = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(44100)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build()
            )
            .setBufferSizeInBytes(maxOf(minBuffer, 16384))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        if (output.state != AudioTrack.STATE_INITIALIZED) {
            stream.close()
            output.release()
            throw IllegalStateException("Android could not initialize sample preview.")
        }

        track = output
        active.set(true)
        output.play()

        worker = Thread({
            val buffer = ByteArray(16384)
            try {
                while (active.get()) {
                    val count = stream.read(buffer)
                    if (count <= 0) break
                    var offset = 0
                    while (active.get() && offset < count) {
                        val written = output.write(
                            buffer, offset, count - offset, AudioTrack.WRITE_BLOCKING
                        )
                        if (written < 0) break
                        offset += written
                    }
                }
            } catch (_: Exception) {
                // Preview can be stopped while the stream is being read.
            } finally {
                try { stream.close() } catch (_: Exception) {}
                active.set(false)
            }
        }, "VN-Sample-Preview").apply {
            isDaemon = true
            start()
        }
    }

    @Synchronized
    fun stop() {
        active.set(false)
        val oldWorker = worker
        worker = null
        oldWorker?.interrupt()
        try { oldWorker?.join(250) } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }

        val oldTrack = track
        track = null
        if (oldTrack != null) {
            try {
                if (oldTrack.playState == AudioTrack.PLAYSTATE_PLAYING) oldTrack.pause()
                oldTrack.flush()
            } catch (_: Exception) {}
            try { oldTrack.release() } catch (_: Exception) {}
        }
    }
}

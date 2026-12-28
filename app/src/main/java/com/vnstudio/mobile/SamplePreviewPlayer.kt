package com.vnstudio.mobile

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer

/**
 * Streams a bundled WAV asset using Android's decoder.
 *
 * MediaPlayer handles mono/stereo WAV files with different sample rates and
 * supported PCM formats, unlike the first prototype's fixed 44.1 kHz reader.
 */
class SamplePreviewPlayer(private val context: Context) {
    private var player: MediaPlayer? = null

    @Synchronized
    fun play(
        assetPath: String,
        onCompletion: () -> Unit,
        onError: (String) -> Unit
    ) {
        stop()

        val descriptor = context.assets.openFd(assetPath)
        val mediaPlayer = MediaPlayer()

        try {
            mediaPlayer.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            mediaPlayer.setDataSource(
                descriptor.fileDescriptor,
                descriptor.startOffset,
                descriptor.length
            )
        } catch (error: Exception) {
            try { descriptor.close() } catch (_: Exception) {}
            try { mediaPlayer.release() } catch (_: Exception) {}
            throw error
        }

        try {
            descriptor.close()
        } catch (_: Exception) {
            // The file descriptor is no longer needed after setDataSource.
        }

        player = mediaPlayer

        mediaPlayer.setOnCompletionListener { finished ->
            synchronized(this) {
                if (player === finished) player = null
            }
            try { finished.release() } catch (_: Exception) {}
            onCompletion()
        }

        mediaPlayer.setOnErrorListener { failed, what, extra ->
            synchronized(this) {
                if (player === failed) player = null
            }
            try { failed.release() } catch (_: Exception) {}
            onError("MediaPlayer error $what/$extra")
            true
        }

        try {
            mediaPlayer.prepare()
            mediaPlayer.start()
        } catch (error: Exception) {
            synchronized(this) {
                if (player === mediaPlayer) player = null
            }
            try { mediaPlayer.release() } catch (_: Exception) {}
            throw error
        }
    }

    @Synchronized
    fun stop() {
        val oldPlayer = player
        player = null
        if (oldPlayer != null) {
            try {
                if (oldPlayer.isPlaying) oldPlayer.stop()
            } catch (_: Exception) {
                // It may have completed or failed already.
            }
            try { oldPlayer.release() } catch (_: Exception) {}
        }
    }
}

package com.example.feature.incall

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import java.io.File

data class SavedRecording(
    val file: File,
    val name: String,
    val sizeBytes: Long,
    val createdAtMs: Long
)

/**
 * Manages playback and cleanup of previously saved local audio clips inside app storage.
 *
 * IMPORTANT: This controller intentionally NEVER mutates AudioManager speakerphone,
 * communication devices, or microphone mute state, and NEVER records telephone calls.
 * Live call Speaker & Mute routing is owned exclusively by Android Telecom (GlassInCallService).
 */
class CallMediaController(private val context: Context) {

    private var player: MediaPlayer? = null
    private var playingPath: String? = null
    private var isPreparing = false

    private val recordingsDir: File
        get() = File(context.filesDir, "recordings").apply { if (!exists()) mkdirs() }

    fun listRecordings(): List<SavedRecording> {
        return runCatching {
            recordingsDir.listFiles()
                ?.filter { it.isFile && it.extension.equals("m4a", ignoreCase = true) }
                ?.sortedByDescending { it.lastModified() }
                ?.map {
                    SavedRecording(
                        file = it,
                        name = it.nameWithoutExtension,
                        sizeBytes = it.length(),
                        createdAtMs = it.lastModified()
                    )
                }.orEmpty()
        }.getOrDefault(emptyList())
    }

    fun togglePlayback(file: File, onFinished: () -> Unit): Boolean {
        if (playingPath == file.absolutePath && (player?.isPlaying == true || isPreparing)) {
            stopPlayback()
            return false
        }
        stopPlayback()
        if (!file.exists() || !file.canRead()) {
            return false
        }
        val mp = MediaPlayer()
        return try {
            player = mp
            playingPath = file.absolutePath
            isPreparing = true
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            mp.setDataSource(file.absolutePath)
            mp.setOnPreparedListener { readyPlayer ->
                if (player === readyPlayer) {
                    isPreparing = false
                    runCatching { readyPlayer.start() }.onFailure {
                        stopPlayback()
                        onFinished()
                    }
                } else {
                    runCatching { readyPlayer.release() }
                }
            }
            mp.setOnCompletionListener {
                stopPlayback()
                onFinished()
            }
            mp.setOnErrorListener { _, _, _ ->
                stopPlayback()
                onFinished()
                true
            }
            mp.prepareAsync()
            true
        } catch (_: Exception) {
            stopPlayback()
            false
        }
    }

    fun stopPlayback() {
        val current = player
        player = null
        playingPath = null
        isPreparing = false
        if (current != null) {
            runCatching {
                if (current.isPlaying) current.stop()
            }
            runCatching { current.reset() }
            runCatching { current.release() }
        }
    }

    fun deleteRecording(file: File) {
        if (playingPath == file.absolutePath) stopPlayback()
        runCatching { file.delete() }
    }

    fun release() {
        stopPlayback()
    }
}


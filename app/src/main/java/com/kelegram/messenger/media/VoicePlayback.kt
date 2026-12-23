package com.kelegram.messenger.media

import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Plays one voice message at a time and exposes the playback position so the
 * waveform can be drawn as it progresses.
 */
class VoicePlayback(private val scope: CoroutineScope) {

    private var player: MediaPlayer? = null
    private var ticker: Job? = null

    private val _playingPath = MutableStateFlow<String?>(null)
    val playingPath: StateFlow<String?> = _playingPath.asStateFlow()

    private val _progress = MutableStateFlow(0f)
    val progress: StateFlow<Float> = _progress.asStateFlow()

    fun toggle(path: String) {
        if (_playingPath.value == path) {
            stop()
        } else {
            play(path)
        }
    }

    private fun play(path: String) {
        stop()
        val created = MediaPlayer()
        runCatching {
            created.setDataSource(path)
            created.prepare()
            created.setOnCompletionListener { stop() }
            created.start()
        }.onFailure {
            created.release()
            return
        }
        player = created
        _playingPath.value = path
        _progress.value = 0f
        ticker = scope.launch {
            while (_playingPath.value == path) {
                val duration = runCatching { player?.duration ?: 0 }.getOrDefault(0)
                val position = runCatching { player?.currentPosition ?: 0 }.getOrDefault(0)
                _progress.value = if (duration > 0) position.toFloat() / duration else 0f
                delay(60)
            }
        }
    }

    fun stop() {
        ticker?.cancel()
        ticker = null
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        _playingPath.value = null
        _progress.value = 0f
    }
}

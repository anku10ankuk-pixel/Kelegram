package com.kelegram.messenger.media

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File
import kotlin.math.min
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class RecordedVoice(
    val file: File,
    val durationMs: Long,
    val waveform: String,
)

/** Records AAC audio and samples the input level for the waveform preview. */
class VoiceRecorder(
    private val context: Context,
    private val scope: CoroutineScope,
) {

    private var recorder: MediaRecorder? = null
    private var target: File? = null
    private var startedAt = 0L
    private var sampler: Job? = null

    private val _amplitudes = MutableStateFlow<List<Int>>(emptyList())
    val amplitudes: StateFlow<List<Int>> = _amplitudes.asStateFlow()

    private val _recording = MutableStateFlow(false)
    val recording: StateFlow<Boolean> = _recording.asStateFlow()

    val elapsedMs: Long
        get() = if (_recording.value) System.currentTimeMillis() - startedAt else 0L

    fun start(output: File): Boolean = runCatching {
        val created = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        created.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioSamplingRate(44_100)
            setAudioEncodingBitRate(96_000)
            setOutputFile(output.absolutePath)
            prepare()
            start()
        }
        recorder = created
        target = output
        startedAt = System.currentTimeMillis()
        _amplitudes.value = emptyList()
        _recording.value = true
        sampler = scope.launch(Dispatchers.Default) {
            while (_recording.value) {
                val level = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                val normalized = min(100, level * 100 / 32_767)
                _amplitudes.value = (_amplitudes.value + normalized).takeLast(96)
                delay(80)
            }
        }
        true
    }.getOrElse { false }

    fun stop(): RecordedVoice? {
        if (!_recording.value) return null
        sampler?.cancel()
        val file = target
        val duration = elapsedMs
        val wave = _amplitudes.value
        val stopped = runCatching { recorder?.stop() }.isSuccess
        runCatching { recorder?.release() }
        recorder = null
        _recording.value = false
        target = null
        if (!stopped || file == null || !file.exists()) {
            file?.delete()
            return null
        }
        return RecordedVoice(
            file = file,
            durationMs = duration,
            waveform = wave.joinToString(","),
        )
    }

    fun cancel() {
        sampler?.cancel()
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        target?.delete()
        target = null
        _recording.value = false
        _amplitudes.value = emptyList()
    }
}

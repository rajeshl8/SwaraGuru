package com.swaraguru.audio
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.*
import kotlin.math.max
class AudioEngine(private val sampleRate: Int = 16000) {
    private var record: AudioRecord? = null
    private var job: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    suspend fun start(onFrame: (FloatArray) -> Unit) {
        withContext(Dispatchers.Default) {
            val minBuf = AudioRecord.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val bufSize = max(minBuf, 4096)
            record = AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, bufSize)
            val shortBuf = ShortArray(2048)
            record?.startRecording()
            job = scope.launch {
                while (isActive) {
                    val n = record?.read(shortBuf, 0, shortBuf.size) ?: 0
                    if (n > 0) {
                        val frame = FloatArray(n) { i -> shortBuf[i] / 32768f }
                        onFrame(frame)
                    } else delay(5)
                }
            }
        }
    }
    fun stop() {
        job?.cancel(); job = null
        record?.stop(); record?.release(); record = null
    }
}

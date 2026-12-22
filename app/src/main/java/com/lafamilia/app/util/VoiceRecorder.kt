package com.lafamilia.app.util

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import com.lafamilia.app.domain.VoiceRules
import java.io.File

/**
 * Records one voice note as small AAC audio (mono, 32 kbit/s, about 4 KB a second) and samples
 * how loud it is ten times a second for the waveform.
 */
class VoiceRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var file: File? = null
    private var startedAt = 0L
    private val samples = mutableListOf<Int>()

    val elapsedMs: Long get() = if (recorder == null) 0 else SystemClock.elapsedRealtime() - startedAt

    fun start(): Boolean {
        stopQuietly()
        val target = File(context.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
        val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
        return runCatching {
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioChannels(1)
            r.setAudioSamplingRate(22_050)
            r.setAudioEncodingBitRate(32_000)
            r.setMaxDuration(VoiceRules.MAX_MS.toInt())
            r.setOutputFile(target.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            file = target
            samples.clear()
            startedAt = SystemClock.elapsedRealtime()
            true
        }.getOrElse {
            r.release()
            target.delete()
            false
        }
    }

    /** Called every 100 ms while recording. */
    fun sample() {
        recorder?.let { samples += runCatching { it.maxAmplitude }.getOrDefault(0) }
    }

    /** Finished: the file, its length and waveform; null if it was too short or failed. */
    fun stop(): Recording? {
        val r = recorder ?: return null
        val length = elapsedMs.coerceAtMost(VoiceRules.MAX_MS)
        val ok = runCatching { r.stop() }.isSuccess
        r.release()
        recorder = null
        val out = file ?: return null
        if (!ok || length < VoiceRules.MIN_MS) {
            out.delete()
            return null
        }
        return Recording(out, length, VoiceRules.waveform(samples.toList()))
    }

    fun cancel() {
        stopQuietly()
        file?.delete()
        file = null
    }

    private fun stopQuietly() {
        recorder?.let {
            runCatching { it.stop() }
            it.release()
        }
        recorder = null
    }

    data class Recording(val file: File, val durationMs: Long, val waveform: List<Int>)
}

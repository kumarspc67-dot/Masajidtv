package com.example.ui.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import com.example.data.model.AlertToneType
import com.example.data.model.PrayerName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.coroutines.coroutineContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

enum class PrayerAlertEventType {
    PRE_AZAN_TICK,
    AZAN_ARRIVED,
    IQAMAH_STARTED,
    IQAMAH_COUNTDOWN_TICK,
    IQAMAH_REACHED,
    TEST_TONE
}

data class PrayerAlertEvent(
    val type: PrayerAlertEventType,
    val toneType: AlertToneType,
    val prayer: PrayerName,
    val id: Long
)

/**
 * Offline acoustic chime & beep synthesizer for mosque clock alerts.
 * Requires no extra permissions or external audio files, and degrades safely
 * to [ToneGenerator] or a silent no-op if the device audio sink is unavailable.
 */
class PrayerAlertPlayer {

    private data class ToneSegment(
        val frequenciesHz: DoubleArray,
        val durationMs: Int,
        val gapAfterMs: Int = 0,
        val gain: Double = 0.45,
        val bellDecay: Boolean = false
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val lock = Any()
    private var currentJob: Job? = null
    private var activeTrack: AudioTrack? = null
    private var released = false

    fun play(event: PrayerAlertEvent) {
        synchronized(lock) {
            if (released) return
            currentJob?.cancel()
            stopActiveTrackLocked()
            val segments = buildPattern(event.type, event.toneType)
            if (segments.isEmpty()) return
            currentJob = scope.launch {
                val pcm = synthesizePcm(segments)
                val played = playWithAudioTrack(pcm)
                if (!played && coroutineContext.isActive) {
                    playFallbackTone(event.type)
                }
            }
        }
    }

    fun stopCurrent() {
        synchronized(lock) {
            currentJob?.cancel()
            currentJob = null
            stopActiveTrackLocked()
        }
    }

    fun release() {
        synchronized(lock) {
            if (released) return
            released = true
            currentJob?.cancel()
            currentJob = null
            stopActiveTrackLocked()
        }
        scope.cancel()
    }

    private fun stopActiveTrackLocked() {
        val track = activeTrack ?: return
        activeTrack = null
        runCatching {
            if (track.state == AudioTrack.STATE_INITIALIZED) {
                track.pause()
                track.flush()
                track.stop()
            }
        }
        runCatching { track.release() }
    }

    private suspend fun playWithAudioTrack(pcm: ShortArray): Boolean {
        if (pcm.isEmpty()) return true
        return runCatching {
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) return false

            val bufferBytes = maxOf(minBuf * 2, CHUNK_SHORTS * 2)
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            if (track.state != AudioTrack.STATE_INITIALIZED) {
                runCatching { track.release() }
                return false
            }

            val stillActive = coroutineContext.isActive
            synchronized(lock) {
                if (released || !stillActive) {
                    runCatching { track.release() }
                    return false
                }
                activeTrack = track
            }

            try {
                track.play()
                var offset = 0
                while (offset < pcm.size && coroutineContext.isActive) {
                    val count = min(CHUNK_SHORTS, pcm.size - offset)
                    val written = track.write(pcm, offset, count)
                    if (written <= 0) break
                    offset += written
                }
                if (coroutineContext.isActive) {
                    delay(120L)
                }
            } finally {
                synchronized(lock) {
                    if (activeTrack === track) {
                        stopActiveTrackLocked()
                    }
                }
            }
            true
        }.getOrDefault(false)
    }

    private suspend fun playFallbackTone(type: PrayerAlertEventType) {
        val (tone, durationMs) = when (type) {
            PrayerAlertEventType.PRE_AZAN_TICK -> ToneGenerator.TONE_PROP_BEEP to 110
            PrayerAlertEventType.IQAMAH_COUNTDOWN_TICK -> ToneGenerator.TONE_PROP_BEEP to 130
            PrayerAlertEventType.IQAMAH_STARTED -> ToneGenerator.TONE_PROP_BEEP2 to 320
            PrayerAlertEventType.AZAN_ARRIVED,
            PrayerAlertEventType.TEST_TONE -> ToneGenerator.TONE_PROP_BEEP2 to 500
            PrayerAlertEventType.IQAMAH_REACHED -> ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD to 850
        }
        val generator = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 85) }.getOrNull() ?: return
        try {
            runCatching { generator.startTone(tone, durationMs) }
            delay(durationMs + 80L)
        } finally {
            runCatching { generator.stopTone() }
            runCatching { generator.release() }
        }
    }

    private fun buildPattern(
        type: PrayerAlertEventType,
        toneType: AlertToneType
    ): List<ToneSegment> = when (toneType) {
        AlertToneType.CHIME -> when (type) {
            PrayerAlertEventType.PRE_AZAN_TICK -> listOf(
                ToneSegment(doubleArrayOf(587.33), 120, gain = 0.28, bellDecay = true)
            )
            PrayerAlertEventType.AZAN_ARRIVED,
            PrayerAlertEventType.TEST_TONE -> listOf(
                ToneSegment(doubleArrayOf(587.33), 300, gapAfterMs = 60, gain = 0.50, bellDecay = true),
                ToneSegment(doubleArrayOf(739.99), 300, gapAfterMs = 60, gain = 0.50, bellDecay = true),
                ToneSegment(doubleArrayOf(880.00), 660, gain = 0.54, bellDecay = true)
            )
            PrayerAlertEventType.IQAMAH_STARTED -> listOf(
                ToneSegment(doubleArrayOf(880.00), 250, gapAfterMs = 55, gain = 0.46, bellDecay = true),
                ToneSegment(doubleArrayOf(1174.66), 520, gain = 0.50, bellDecay = true)
            )
            PrayerAlertEventType.IQAMAH_COUNTDOWN_TICK -> listOf(
                ToneSegment(doubleArrayOf(880.00), 130, gain = 0.36, bellDecay = true)
            )
            PrayerAlertEventType.IQAMAH_REACHED -> listOf(
                ToneSegment(doubleArrayOf(587.33), 190, gapAfterMs = 40, gain = 0.52, bellDecay = true),
                ToneSegment(doubleArrayOf(880.00), 190, gapAfterMs = 40, gain = 0.54, bellDecay = true),
                ToneSegment(doubleArrayOf(587.33, 880.00, 1174.66), 1050, gain = 0.58, bellDecay = true)
            )
        }

        AlertToneType.BEEP -> when (type) {
            PrayerAlertEventType.PRE_AZAN_TICK -> listOf(
                ToneSegment(doubleArrayOf(880.00), 90, gain = 0.28)
            )
            PrayerAlertEventType.AZAN_ARRIVED,
            PrayerAlertEventType.TEST_TONE -> listOf(
                ToneSegment(doubleArrayOf(1046.50), 190, gapAfterMs = 130, gain = 0.48),
                ToneSegment(doubleArrayOf(1046.50), 190, gapAfterMs = 130, gain = 0.48),
                ToneSegment(doubleArrayOf(1046.50), 280, gain = 0.50)
            )
            PrayerAlertEventType.IQAMAH_STARTED -> listOf(
                ToneSegment(doubleArrayOf(1046.50), 170, gapAfterMs = 100, gain = 0.46),
                ToneSegment(doubleArrayOf(1174.66), 240, gain = 0.48)
            )
            PrayerAlertEventType.IQAMAH_COUNTDOWN_TICK -> listOf(
                ToneSegment(doubleArrayOf(987.77), 110, gain = 0.36)
            )
            PrayerAlertEventType.IQAMAH_REACHED -> listOf(
                ToneSegment(doubleArrayOf(1318.51), 950, gain = 0.54)
            )
        }

        AlertToneType.DOUBLE_BEEP -> when (type) {
            PrayerAlertEventType.PRE_AZAN_TICK -> listOf(
                ToneSegment(doubleArrayOf(1000.00), 80, gain = 0.28)
            )
            PrayerAlertEventType.AZAN_ARRIVED,
            PrayerAlertEventType.TEST_TONE -> listOf(
                ToneSegment(doubleArrayOf(1100.00), 120, gapAfterMs = 75, gain = 0.48),
                ToneSegment(doubleArrayOf(1100.00), 120, gapAfterMs = 240, gain = 0.48),
                ToneSegment(doubleArrayOf(1100.00), 120, gapAfterMs = 75, gain = 0.48),
                ToneSegment(doubleArrayOf(1100.00), 170, gain = 0.50)
            )
            PrayerAlertEventType.IQAMAH_STARTED -> listOf(
                ToneSegment(doubleArrayOf(1100.00), 120, gapAfterMs = 75, gain = 0.46),
                ToneSegment(doubleArrayOf(1318.51), 160, gain = 0.48)
            )
            PrayerAlertEventType.IQAMAH_COUNTDOWN_TICK -> listOf(
                ToneSegment(doubleArrayOf(1100.00), 100, gain = 0.36)
            )
            PrayerAlertEventType.IQAMAH_REACHED -> listOf(
                ToneSegment(doubleArrayOf(1100.00), 120, gapAfterMs = 75, gain = 0.50),
                ToneSegment(doubleArrayOf(1100.00), 120, gapAfterMs = 120, gain = 0.50),
                ToneSegment(doubleArrayOf(1479.98), 840, gain = 0.54)
            )
        }
    }

    private fun synthesizePcm(segments: List<ToneSegment>): ShortArray {
        val trailingSilenceSamples = (SAMPLE_RATE * TRAILING_SILENCE_MS) / 1000
        val totalSamples = segments.sumOf {
            (SAMPLE_RATE * (it.durationMs + it.gapAfterMs)) / 1000
        } + trailingSilenceSamples
        val buffer = ShortArray(totalSamples)
        var cursor = 0

        for (seg in segments) {
            val toneSamples = (SAMPLE_RATE * seg.durationMs) / 1000
            val gapSamples = (SAMPLE_RATE * seg.gapAfterMs) / 1000
            val attackSamples = min((SAMPLE_RATE * 10) / 1000, toneSamples / 4).coerceAtLeast(1)
            val releaseSamples = min((SAMPLE_RATE * 24) / 1000, toneSamples / 3).coerceAtLeast(1)
            val freqNorm = 1.0 / seg.frequenciesHz.size.coerceAtLeast(1)

            for (i in 0 until toneSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                val progress = i.toDouble() / toneSamples.coerceAtLeast(1)
                val attackEnv = if (i < attackSamples) i.toDouble() / attackSamples else 1.0
                val releaseEnv = if (i >= toneSamples - releaseSamples) {
                    (toneSamples - i).toDouble() / releaseSamples
                } else {
                    1.0
                }
                val decayEnv = if (seg.bellDecay) exp(-3.4 * progress) else 1.0
                val envelope = attackEnv * releaseEnv * decayEnv

                var sample = 0.0
                for (freq in seg.frequenciesHz) {
                    val fundamental = sin(2.0 * PI * freq * t)
                    sample += if (seg.bellDecay) {
                        val harmonic = 0.24 * sin(2.0 * PI * (freq * 2.0) * t)
                        (fundamental + harmonic) / 1.24
                    } else {
                        fundamental
                    }
                }

                val scaled = (sample * freqNorm * envelope * seg.gain * Short.MAX_VALUE)
                    .toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                buffer[cursor++] = scaled.toShort()
            }
            cursor += gapSamples
        }
        return buffer
    }

    companion object {
        private const val SAMPLE_RATE = 44100
        private const val CHUNK_SHORTS = 4096
        private const val TRAILING_SILENCE_MS = 140
    }
}

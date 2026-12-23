package com.example.audio

import android.content.Context
import android.content.SharedPreferences
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class FlagChimeType {
    YELLOW,
    RED,
    GREEN,
}

/**
 * Zero-dependency synthesized telemetry & race-control audio engine using Android AudioTrack.
 * Uses zero permissions and degrades gracefully on headless environments.
 */
object TelemetryAudio {

    private const val SAMPLE_RATE = 22050
    private const val PREFS_NAME = "apex_pitwall_audio_prefs"
    private const val KEY_MUTED = "audio_muted"

    private val executor = Executors.newSingleThreadExecutor()
    private var prefs: SharedPreferences? = null
    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    fun init(context: Context) {
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        _isMuted.value = sp.getBoolean(KEY_MUTED, false)
    }

    fun toggleMute() {
        val next = !_isMuted.value
        _isMuted.value = next
        prefs?.edit()?.putBoolean(KEY_MUTED, next)?.apply()
        if (!next) playPitBoxBeep()
    }

    fun playFlagChime(type: FlagChimeType) {
        if (_isMuted.value) return
        executor.execute {
            val pcm = when (type) {
                FlagChimeType.YELLOW -> concat(
                    tone(880.0, 90, 0.35, Wave.TRIANGLE),
                    silence(40),
                    tone(660.0, 95, 0.32, Wave.TRIANGLE),
                    silence(35),
                    tone(880.0, 120, 0.35, Wave.SINE),
                )
                FlagChimeType.RED -> concat(
                    tone(440.0, 110, 0.45, Wave.SQUARE),
                    silence(30),
                    tone(920.0, 130, 0.45, Wave.SQUARE),
                    silence(35),
                    tone(440.0, 110, 0.45, Wave.SQUARE),
                    silence(30),
                    tone(920.0, 160, 0.45, Wave.SQUARE),
                )
                FlagChimeType.GREEN -> concat(
                    tone(523.25, 75, 0.34, Wave.SINE),
                    silence(20),
                    tone(659.25, 80, 0.34, Wave.SINE),
                    silence(20),
                    tone(783.99, 130, 0.38, Wave.TRIANGLE),
                )
            }
            playPcm(pcm)
        }
    }

    fun playStewardGavel() {
        if (_isMuted.value) return
        executor.execute {
            val thudCount = (SAMPLE_RATE * 0.16).toInt()
            val thud = ShortArray(thudCount) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                val freq = 145.0 * exp(-t * 9.0) + 48.0
                val env = exp(-t * 14.0)
                (sin(2.0 * PI * freq * t) * env * 0.65 * Short.MAX_VALUE).toInt().toShort()
            }
            val squelchCount = (SAMPLE_RATE * 0.06).toInt()
            val rng = Random(42)
            val squelch = ShortArray(squelchCount) { i ->
                val env = (1.0 - i.toDouble() / squelchCount) * 0.18
                ((rng.nextDouble(-1.0, 1.0)) * env * Short.MAX_VALUE).toInt().toShort()
            }
            playPcm(concat(thud, squelch))
        }
    }

    fun playPitBoxBeep() {
        if (_isMuted.value) return
        executor.execute {
            val pcm = concat(
                tone(1480.0, 38, 0.22, Wave.SINE),
                silence(18),
                tone(1760.0, 48, 0.24, Wave.SINE),
            )
            playPcm(pcm)
        }
    }

    fun playPodiumFanfare() {
        if (_isMuted.value) return
        executor.execute {
            val notes = listOf(261.63, 329.63, 392.00, 523.25, 659.25, 783.99)
            val parts = notes.mapIndexed { idx, freq ->
                val dur = if (idx == notes.lastIndex) 420 else 115
                tone(freq, dur, if (idx == notes.lastIndex) 0.42 else 0.30, Wave.TRIANGLE)
            }.toTypedArray()
            playPcm(concat(*parts))
        }
    }

    private enum class Wave { SINE, TRIANGLE, SQUARE }

    private fun tone(freqHz: Double, durationMs: Int, gain: Double, wave: Wave): ShortArray {
        val count = (SAMPLE_RATE * durationMs / 1000.0).toInt().coerceAtLeast(1)
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val phase = (freqHz * t) % 1.0
            val raw = when (wave) {
                Wave.SINE -> sin(2.0 * PI * phase)
                Wave.TRIANGLE -> if (phase < 0.5) 4.0 * phase - 1.0 else 3.0 - 4.0 * phase
                Wave.SQUARE -> if (phase < 0.5) 0.6 else -0.6
            }
            val attack = (i / (SAMPLE_RATE * 0.008)).coerceAtMost(1.0)
            val release = ((count - i) / (SAMPLE_RATE * 0.025)).coerceIn(0.0, 1.0)
            val sample = raw * gain * attack * release * Short.MAX_VALUE
            sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun silence(durationMs: Int): ShortArray =
        ShortArray((SAMPLE_RATE * durationMs / 1000.0).toInt().coerceAtLeast(1))

    private fun concat(vararg chunks: ShortArray): ShortArray {
        val total = chunks.sumOf { it.size }
        val out = ShortArray(total)
        var offset = 0
        for (c in chunks) {
            c.copyInto(out, offset)
            offset += c.size
        }
        return out
    }

    private fun playPcm(pcm: ShortArray) {
        try {
            val byteSize = pcm.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(byteSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            val sleepMs = (pcm.size * 1000L / SAMPLE_RATE) + 40L
            Thread.sleep(sleepMs)
            track.stop()
            track.release()
        } catch (_: Throwable) {
            // Gracefully ignore when audio output is unavailable
        }
    }
}

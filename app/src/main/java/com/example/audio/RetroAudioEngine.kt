package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

enum class SfxType {
    SHOT_NORMAL,
    SHOT_ORANGE,
    SHOT_BABY,
    SHOT_BLACK,
    SHOT_BLUE,
    SUPER_BEAM,
    DASH,
    HIT_ENEMY,
    EXPLOSION,
    PICKUP,
    HEALTH,
    BOSS_ALERT,
    PLAYER_HURT,
    VICTORY,
    GAME_OVER,
    BUTTON
}

/**
 * Procedural 1930s retro-cartoon sound effect & ragtime swing background synthesizer
 * built directly on Android AudioTrack (no external audio assets required).
 */
class RetroAudioEngine(initialEnabled: Boolean = true) {

    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sfxCache = mutableMapOf<SfxType, ShortArray>()
    private var musicJob: Job? = null
    private var musicTrack: AudioTrack? = null
    private var isGameActive = false

    @Volatile
    var isEnabled: Boolean = initialEnabled
        set(value) {
            field = value
            if (value) {
                if (isGameActive) startMusic()
            } else {
                stopMusic()
            }
        }

    init {
        // Pre-synthesize punchy SFX buffers off the UI thread
        scope.launch {
            prebuildSfxCache()
        }
    }

    private fun prebuildSfxCache() {
        sfxCache[SfxType.SHOT_NORMAL] = synthSweep(0.08f, 920f, 340f, 0.24f, wave = Wave.SQUARE, decay = 9f)
        sfxCache[SfxType.SHOT_ORANGE] = synthNoiseSweep(0.11f, 520f, 180f, 0.26f)
        sfxCache[SfxType.SHOT_BABY] = synthSweep(0.11f, 420f, 980f, 0.24f, wave = Wave.SINE, decay = 6f)
        sfxCache[SfxType.SHOT_BLACK] = synthBoom(0.19f, 170f, 48f, 0.36f)
        sfxCache[SfxType.SHOT_BLUE] = synthSweep(0.09f, 1480f, 640f, 0.22f, wave = Wave.TRIANGLE, decay = 7f)
        sfxCache[SfxType.SUPER_BEAM] = synthSuperRoar(0.75f)
        sfxCache[SfxType.DASH] = synthSweep(0.15f, 320f, 890f, 0.24f, wave = Wave.SINE, decay = 4f)
        sfxCache[SfxType.HIT_ENEMY] = synthSweep(0.055f, 660f, 220f, 0.18f, wave = Wave.TRIANGLE, decay = 14f)
        sfxCache[SfxType.EXPLOSION] = synthBoom(0.28f, 190f, 38f, 0.42f)
        sfxCache[SfxType.PICKUP] = synthArpeggio(listOf(523.25f, 659.25f, 783.99f, 1046.5f), 0.065f, 0.28f)
        sfxCache[SfxType.HEALTH] = synthArpeggio(listOf(587.33f, 739.99f, 880f, 1174.66f), 0.08f, 0.3f)
        sfxCache[SfxType.BOSS_ALERT] = synthBoxingBell(0.72f)
        sfxCache[SfxType.PLAYER_HURT] = synthWahDown(0.32f)
        sfxCache[SfxType.VICTORY] = synthArpeggio(
            listOf(523.25f, 659.25f, 783.99f, 659.25f, 1046.5f, 1046.5f),
            0.105f,
            0.34f
        )
        sfxCache[SfxType.GAME_OVER] = synthArpeggio(
            listOf(392f, 369.99f, 349.23f, 329.63f, 261.63f),
            0.16f,
            0.32f
        )
        sfxCache[SfxType.BUTTON] = synthSweep(0.055f, 740f, 1080f, 0.18f, wave = Wave.TRIANGLE, decay = 12f)
    }

    fun play(type: SfxType, pitchScale: Float = 1f) {
        if (!isEnabled) return
        val buffer = sfxCache[type] ?: return
        scope.launch {
            playPcmOneShot(buffer, (sampleRate * pitchScale.coerceIn(0.8f, 1.3f)).toInt())
        }
    }

    fun setGameplayActive(active: Boolean) {
        isGameActive = active
        if (active && isEnabled) {
            startMusic()
        } else {
            stopMusic()
        }
    }

    private fun startMusic() {
        if (musicJob?.isActive == true) return
        musicJob = scope.launch {
            val melodyHz = floatArrayOf(
                261.63f, 329.63f, 392.00f, 440.00f, 392.00f, 329.63f, 293.66f, 392.00f,
                349.23f, 440.00f, 523.25f, 440.00f, 392.00f, 329.63f, 261.63f, 196.00f,
                261.63f, 329.63f, 392.00f, 493.88f, 523.25f, 493.88f, 440.00f, 392.00f,
                349.23f, 293.66f, 329.63f, 261.63f, 293.66f, 392.00f, 329.63f, 261.63f
            )
            val bassHz = floatArrayOf(
                130.81f, 196.00f, 130.81f, 196.00f, 146.83f, 220.00f, 196.00f, 146.83f,
                174.61f, 220.00f, 174.61f, 220.00f, 130.81f, 196.00f, 130.81f, 98.00f
            )
            val stepDurSec = 0.19f
            val track = runCatching {
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(sampleRate / 4)
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setBufferSizeInBytes(minBuf)
                    .build()
            }.getOrNull() ?: return@launch

            musicTrack = track
            runCatching { track.play() }
            var step = 0
            while (isActive && isEnabled && isGameActive) {
                // Swing feel: alternate slightly longer/shorter eighth steps
                val swing = if (step % 2 == 0) 1.12f else 0.88f
                val samples = (sampleRate * stepDurSec * swing).toInt()
                val buf = ShortArray(samples)
                val mFreq = melodyHz[step % melodyHz.size]
                val bFreq = bassHz[(step / 2) % bassHz.size]
                val isKick = step % 4 == 0
                val isSnare = step % 4 == 2
                for (i in 0 until samples) {
                    val t = i.toFloat() / sampleRate
                    val envM = exp(-t * 9.5f)
                    val envB = exp(-t * 5.8f)
                    // Bright ragtime horn lead + bouncy tuba bass
                    val lead = (sin(2 * PI * mFreq * t) + 0.35 * sin(4 * PI * mFreq * t)).toFloat() * envM * 0.055f
                    val bass = (sin(2 * PI * bFreq * t) + 0.25 * sin(4 * PI * bFreq * t)).toFloat() * envB * 0.075f
                    val kick = if (isKick && t < 0.07f) {
                        sin(2 * PI * (120f - t * 900f).coerceAtLeast(42f) * t).toFloat() * exp(-t * 36f) * 0.08f
                    } else 0f
                    val brush = if (isSnare && t < 0.045f) {
                        (Random.nextFloat() * 2f - 1f) * exp(-t * 50f) * 0.032f
                    } else 0f
                    val mixed = (lead + bass + kick + brush).coerceIn(-0.9f, 0.9f)
                    buf[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
                }
                val written = runCatching { track.write(buf, 0, buf.size) }.getOrDefault(-1)
                if (written < 0) {
                    delay(120)
                }
                step++
            }
            runCatching {
                track.pause()
                track.flush()
                track.release()
            }
            if (musicTrack === track) musicTrack = null
        }
    }

    private fun stopMusic() {
        musicJob?.cancel()
        musicJob = null
        val t = musicTrack
        musicTrack = null
        if (t != null) {
            runCatching {
                t.pause()
                t.flush()
                t.release()
            }
        }
    }

    private fun playPcmOneShot(data: ShortArray, rate: Int) {
        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(rate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(data.size * 2)
                .build()
        }.getOrNull() ?: return

        runCatching {
            track.write(data, 0, data.size)
            track.play()
        }
        val durationMs = (data.size * 1000L / rate) + 60L
        scope.launch {
            delay(durationMs)
            runCatching {
                track.stop()
                track.release()
            }
        }
    }

    private enum class Wave { SINE, SQUARE, TRIANGLE }

    private fun synthSweep(
        durationSec: Float,
        startHz: Float,
        endHz: Float,
        amp: Float,
        wave: Wave,
        decay: Float
    ): ShortArray {
        val n = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val u = i.toFloat() / n
            val freq = startHz + (endHz - startHz) * u
            phase += 2.0 * PI * freq / sampleRate
            val raw = when (wave) {
                Wave.SINE -> sin(phase)
                Wave.SQUARE -> if (sin(phase) >= 0.0) 0.7 else -0.7
                Wave.TRIANGLE -> (2.0 / PI) * kotlin.math.asin(sin(phase))
            }.toFloat()
            val env = exp(-u * decay)
            out[i] = ((raw * env * amp).coerceIn(-0.98f, 0.98f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthNoiseSweep(durationSec: Float, startHz: Float, endHz: Float, amp: Float): ShortArray {
        val n = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val u = i.toFloat() / n
            val freq = startHz + (endHz - startHz) * u
            phase += 2.0 * PI * freq / sampleRate
            val tone = sin(phase).toFloat() * 0.5f
            val noise = (Random.nextFloat() * 2f - 1f) * 0.55f
            val env = exp(-u * 6.5f)
            out[i] = (((tone + noise) * env * amp).coerceIn(-0.98f, 0.98f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthBoom(durationSec: Float, startHz: Float, endHz: Float, amp: Float): ShortArray {
        val n = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(n)
        var phase = 0.0
        var lp = 0f
        for (i in 0 until n) {
            val u = i.toFloat() / n
            val freq = startHz * (endHz / startHz).toDouble().pow(u.toDouble()).toFloat()
            phase += 2.0 * PI * freq / sampleRate
            val punch = sin(phase).toFloat() * 0.75f
            val rawNoise = Random.nextFloat() * 2f - 1f
            lp = lp * 0.85f + rawNoise * 0.15f
            val env = exp(-u * 5.2f)
            out[i] = (((punch + lp * 1.4f) * env * amp).coerceIn(-0.98f, 0.98f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthSuperRoar(durationSec: Float): ShortArray {
        val n = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(n)
        var p1 = 0.0
        var p2 = 0.0
        for (i in 0 until n) {
            val u = i.toFloat() / n
            val base = 220f + 660f * (u.coerceAtMost(0.4f) / 0.4f) + sin(u * 45.0).toFloat() * 28f
            p1 += 2.0 * PI * base / sampleRate
            p2 += 2.0 * PI * (base * 1.5f) / sampleRate
            val env = if (u < 0.08f) u / 0.08f else exp(-(u - 0.08f) * 2.8f)
            val s = (sin(p1) * 0.5 + sin(p2) * 0.35 + (Random.nextFloat() * 2f - 1f) * 0.18).toFloat()
            out[i] = ((s * env * 0.38f).coerceIn(-0.98f, 0.98f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthBoxingBell(durationSec: Float): ShortArray {
        val n = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            // Two bright ring strikes: "DING! DING!"
            val strike = if (t < 0.32f) t else t - 0.32f
            val env = exp(-strike * 7.5f)
            val bell = (
                sin(2 * PI * 1046.5 * strike) * 0.5 +
                sin(2 * PI * 1568.0 * strike) * 0.32 +
                sin(2 * PI * 2790.0 * strike) * 0.18
            ).toFloat()
            out[i] = ((bell * env * 0.34f).coerceIn(-0.98f, 0.98f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthWahDown(durationSec: Float): ShortArray {
        val n = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val u = i.toFloat() / n
            val freq = 420f - 260f * u + sin(u * 26.0).toFloat() * 24f
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-u * 2.8f)
            val s = (sin(phase) * 0.65 + sin(phase * 2) * 0.35).toFloat()
            out[i] = ((s * env * 0.34f).coerceIn(-0.98f, 0.98f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthArpeggio(notes: List<Float>, noteDurSec: Float, amp: Float): ShortArray {
        val perNote = (sampleRate * noteDurSec).toInt().coerceAtLeast(1)
        val out = ShortArray(perNote * notes.size)
        var phase = 0.0
        notes.forEachIndexed { idx, hz ->
            for (i in 0 until perNote) {
                val u = i.toFloat() / perNote
                phase += 2.0 * PI * hz / sampleRate
                val env = (1f - u * 0.7f) * (if (u < 0.08f) u / 0.08f else 1f)
                val s = (sin(phase) * 0.72 + sin(phase * 2.0) * 0.28).toFloat()
                out[idx * perNote + i] = ((s * env * amp).coerceIn(-0.98f, 0.98f) * Short.MAX_VALUE).toInt().toShort()
            }
        }
        return out
    }

    fun release() {
        stopMusic()
        scope.cancel()
    }
}

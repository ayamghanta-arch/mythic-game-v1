package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure procedural PCM synthesizer — zero broken external audio assets.
 * Generates heavy ironwood staff whooshes, metallic parry clangs, deep taiko drum impacts,
 * boss roar bass drops, Immobilize rune chimes, Cloud Step mist, and gourd healing sips.
 */
class AudioEngine {
    private val sampleRate = 22050
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    @Volatile var isMuted: Boolean = false

    private val whooshLight: ShortArray by lazy { synthWhoosh(0.22f, 420f, 160f, 0.42f) }
    private val whooshHeavy: ShortArray by lazy { synthWhoosh(0.42f, 280f, 95f, 0.65f) }
    private val hitLight: ShortArray by lazy { synthImpact(0.20f, 170f, 52f, 0.65f, metallic = 0.25f) }
    private val hitHeavy: ShortArray by lazy { synthImpact(0.45f, 120f, 34f, 0.92f, metallic = 0.55f) }
    private val parryClang: ShortArray by lazy { synthClang(0.38f) }
    private val perfectDodge: ShortArray by lazy { synthChime(0.42f, 640f, 960f, shimmer = true) }
    private val immobilizeSpell: ShortArray by lazy { synthChime(0.55f, 520f, 780f, shimmer = true) }
    private val cloudStep: ShortArray by lazy { synthWhoosh(0.36f, 900f, 240f, 0.48f) }
    private val gourdSip: ShortArray by lazy { synthGourdSip() }
    private val bossRoar: ShortArray by lazy { synthBossRoar() }
    private val taikoVictory: ShortArray by lazy { synthTaikoBanner(0.9f, 78f) }
    private val stanceClick: ShortArray by lazy { synthChime(0.11f, 880f, 1180f, shimmer = false) }
    private val playerHurt: ShortArray by lazy { synthImpact(0.28f, 95f, 38f, 0.72f, metallic = 0.12f) }

    fun playStaffWhoosh(heavy: Boolean = false) = playBuffer(if (heavy) whooshHeavy else whooshLight, if (heavy) 0.75f else 0.5f)
    fun playHit(heavy: Boolean = false) = playBuffer(if (heavy) hitHeavy else hitLight, if (heavy) 0.95f else 0.72f)
    fun playParry() = playBuffer(parryClang, 0.78f)
    fun playPerfectDodge() = playBuffer(perfectDodge, 0.85f)
    fun playImmobilize() = playBuffer(immobilizeSpell, 0.82f)
    fun playCloudStep() = playBuffer(cloudStep, 0.65f)
    fun playGourdSip() = playBuffer(gourdSip, 0.68f)
    fun playBossRoar() = playBuffer(bossRoar, 0.95f)
    fun playVictoryDrum() = playBuffer(taikoVictory, 0.95f)
    fun playStanceSwitch() = playBuffer(stanceClick, 0.38f)
    fun playPlayerHurt() = playBuffer(playerHurt, 0.82f)

    private fun playBuffer(pcm: ShortArray, gain: Float) {
        if (isMuted) return
        scope.launch {
            try {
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
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.setVolume(gain.coerceIn(0f, 1f))
                track.play()
                Thread.sleep((pcm.size * 1000L / sampleRate) + 40L)
                track.release()
            } catch (_: Throwable) {
                // Gracefully ignore audio hardware limits in headless containers
            }
        }
    }

    fun release() {
        scope.cancel()
    }

    private fun synthWhoosh(dur: Float, fStart: Float, fEnd: Float, amp: Float): ShortArray {
        val n = (dur * sampleRate).toInt()
        val out = ShortArray(n)
        var lp = 0f
        var phase = 0f
        val rng = Random(11)
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val env = sin(t * PI.toFloat()).let { it * it }
            val freq = Math3D.lerp(fStart, fEnd, t)
            phase += 2f * PI.toFloat() * freq / sampleRate
            val noise = rng.nextFloat() * 2f - 1f
            lp += (noise - lp) * (0.04f + 0.16f * (1f - t))
            val tone = sin(phase) * 0.25f
            val s = (lp * 0.9f + tone) * env * amp
            out[i] = (s * 32767f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthImpact(dur: Float, fStart: Float, fEnd: Float, amp: Float, metallic: Float): ShortArray {
        val n = (dur * sampleRate).toInt()
        val out = ShortArray(n)
        var phase = 0f
        var mPhase = 0f
        val rng = Random(29)
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val freq = fEnd + (fStart - fEnd) * exp(-t * 14f)
            phase += 2f * PI.toFloat() * freq / sampleRate
            mPhase += 2f * PI.toFloat() * 980f / sampleRate
            val thump = sin(phase) * exp(-t * 8.5f)
            val crunch = (rng.nextFloat() * 2f - 1f) * exp(-t * 28f) * 0.55f
            val ring = sin(mPhase) * exp(-t * 18f) * metallic * 0.35f
            val s = (thump + crunch + ring) * amp
            out[i] = (s * 32767f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthClang(dur: Float): ShortArray {
        val n = (dur * sampleRate).toInt()
        val out = ShortArray(n)
        val freqs = floatArrayOf(820f, 1290f, 1980f, 2630f)
        for (i in 0 until n) {
            val t = i.toFloat() / n
            var sum = 0f
            for (k in freqs.indices) {
                val env = exp(-t * (6f + k * 3.5f))
                sum += sin(2f * PI.toFloat() * freqs[k] * i / sampleRate) * env * 0.28f
            }
            out[i] = (sum * 32767f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthChime(dur: Float, f1: Float, f2: Float, shimmer: Boolean): ShortArray {
        val n = (dur * sampleRate).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val env = exp(-t * (if (shimmer) 4.2f else 18f)) * Math3D.clamp(t * 25f, 0f, 1f)
            var s = sin(2f * PI.toFloat() * f1 * i / sampleRate) * 0.45f
            s += sin(2f * PI.toFloat() * f2 * i / sampleRate) * 0.35f
            if (shimmer) {
                s += sin(2f * PI.toFloat() * (f2 * 1.5f) * i / sampleRate) * 0.18f * (0.6f + 0.4f * sin(t * 36f))
            }
            out[i] = (s * env * 32767f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthGourdSip(): ShortArray {
        val n = (0.45f * sampleRate).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val env = sin(t * PI.toFloat())
            val f = 260f + sin(t * 14f) * 90f + t * 420f
            val s = sin(2f * PI.toFloat() * f * i / sampleRate) * env * 0.32f +
                sin(2f * PI.toFloat() * 784f * i / sampleRate) * exp(-t * 4f) * 0.22f
            out[i] = (s * 32767f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthBossRoar(): ShortArray {
        val n = (1.15f * sampleRate).toInt()
        val out = ShortArray(n)
        val rng = Random(77)
        var phase = 0f
        var lp = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val env = Math3D.clamp(t * 10f, 0f, 1f) * exp(-t * 2.1f)
            val f = 92f - t * 48f + sin(t * 32f) * 8f
            phase += 2f * PI.toFloat() * f / sampleRate
            val growl = sin(phase) * 0.65f + sin(phase * 2.02f) * 0.3f
            val noise = rng.nextFloat() * 2f - 1f
            lp += (noise - lp) * 0.08f
            val s = (growl + lp * 0.8f) * env * 0.88f
            out[i] = (s * 32767f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthTaikoBanner(dur: Float, baseFreq: Float): ShortArray {
        val n = (dur * sampleRate).toInt()
        val out = ShortArray(n)
        var phase = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val f = baseFreq * 0.62f + baseFreq * 0.6f * exp(-t * 10f)
            phase += 2f * PI.toFloat() * f / sampleRate
            val drum = sin(phase) * exp(-t * 3.8f)
            val gong = sin(2f * PI.toFloat() * 220f * i / sampleRate) * exp(-t * 2.2f) * 0.25f +
                sin(2f * PI.toFloat() * 330f * i / sampleRate) * exp(-t * 2.8f) * 0.16f
            out[i] = ((drum * 0.78f + gong) * 32767f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }
}

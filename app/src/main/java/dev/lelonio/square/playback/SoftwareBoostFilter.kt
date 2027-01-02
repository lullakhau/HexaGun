package dev.lelonio.square.playback

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Shared studio-grade Bass Boost + Volume Boost DSP used across BOTH playback
 * paths: Spotify/Soloist ([AudioOutput]) and YouTube Music / Local Files /
 * Spotify Web Playback / Yuma Dual Deck ([EqualizerAudioProcessor]).
 *
 * Designed to hit genuinely loud and deep while staying clean on 0 dBFS music:
 * 1. Punchy 95 Hz biquad low-shelf (+0..+14 dB) with gentle sub-warmth shelf slope
 *    so bass is clearly felt on both phone speakers and headphones/earbuds.
 * 2. Light preamp headroom trim (-1.8 dB at max bass) so bass stays massive
 *    without dragging vocals down.
 * 3. Volume boost matches the UI slider 1:1 (up to +15 dB, previously capped at
 *    +10 dB) with optional smooth soft-knee saturation for loud perceived RMS.
 * 4. Stereo-linked envelope-following peak limiter (fast 0.6 ms attack, tight
 *    55 ms release, ceiling 0.96) plus gentle cubic soft-clip safety guard so
 *    kicks hit hard without crackling, fuzz, or sluggish ducking.
 */
internal class SoftwareBoostFilter {

    private var lastBassStrength = -1
    private var lastSampleRate = -1

    // Biquad low-shelf coefficients
    private var b0 = 1.0
    private var b1 = 0.0
    private var b2 = 0.0
    private var a1 = 0.0
    private var a2 = 0.0

    // Per-channel filter state (supports up to 8 channels)
    private val x1 = DoubleArray(8)
    private val x2 = DoubleArray(8)
    private val y1 = DoubleArray(8)
    private val y2 = DoubleArray(8)

    // Smooth gain + stereo-linked limiter envelope
    private var smoothedGain = 1.0
    private var limiterGain = 1.0
    private var limiterAttack = 0.0
    private var limiterRelease = 0.0
    private var gainRampCoeff = 0.004

    // Reusable per-frame scratch buffer (avoids allocations on audio thread)
    private var frameScratch = DoubleArray(8)

    private fun updateTiming(sampleRate: Int) {
        if (sampleRate <= 0 || sampleRate == lastSampleRate) return
        val sr = sampleRate.toDouble()
        limiterAttack = 1.0 - Math.exp(-1.0 / (0.0006 * sr))
        limiterRelease = 1.0 - Math.exp(-1.0 / (0.055 * sr))
        gainRampCoeff = 1.0 - Math.exp(-1.0 / (0.012 * sr))
    }

    private fun updateCoefficients(strength: Int, sampleRate: Int) {
        if (strength == lastBassStrength && sampleRate == lastSampleRate) return
        updateTiming(sampleRate)
        lastBassStrength = strength
        lastSampleRate = sampleRate
        if (strength <= 0 || sampleRate <= 0) {
            b0 = 1.0; b1 = 0.0; b2 = 0.0; a1 = 0.0; a2 = 0.0
            x1.fill(0.0); x2.fill(0.0); y1.fill(0.0); y2.fill(0.0)
            return
        }
        // Punchy 95 Hz low-shelf up to +14.0 dB so sub-bass and kick thump come through clearly.
        val gainDb = (strength / 1000.0) * 14.0
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * Math.PI * 95.0 / sampleRate.toDouble()
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val slope = 0.80
        val alpha = (sinW0 / 2.0) * sqrt((a + 1.0 / a) * (1.0 / slope - 1.0) + 2.0)
        val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
        val a0 = (a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha
        b0 = (a * ((a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha)) / a0
        b1 = (2.0 * a * ((a - 1.0) - (a + 1.0) * cosW0)) / a0
        b2 = (a * ((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha)) / a0
        a1 = (-2.0 * ((a - 1.0) + (a + 1.0) * cosW0)) / a0
        a2 = ((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha) / a0
    }

    private fun softLimit(x: Double): Double {
        val ax = abs(x)
        if (ax <= 0.88) return x
        val sign = if (x < 0.0) -1.0 else 1.0
        // Smooth asymptotic knee from 0.88 -> 0.992 for louder RMS without hard-clip crackle.
        val over = (ax - 0.88) / 0.112
        val knee = over / (1.0 + over)
        return sign * (0.88 + 0.112 * knee)
    }

    fun apply(data: ByteBuffer, sizeInBytes: Int, channels: Int, sampleRate: Int) {
        val bass = AudioEffects.bassBoost.value.coerceIn(0, 1000)
        val gainMb = AudioEffects.outputGainMb.value.coerceIn(-1500, 1500)
        if (bass == 0 && gainMb == 0 && abs(smoothedGain - 1.0) < 0.001 && limiterGain > 0.999) {
            return
        }
        if (channels <= 0 || sampleRate <= 0 || sizeInBytes <= 1) return

        val ch = channels.coerceIn(1, x1.size)
        updateCoefficients(bass, sampleRate)

        // Mild headroom trim so max bass (+14 dB) still nets >+12 dB punch while staying clean.
        val bassHeadroomDb = -(bass / 1000.0) * 1.8
        // True 1:1 volume boost up to +15.0 dB (matching the UI slider reading).
        val userGainDb = gainMb / 100.0
        val targetGain = 10.0.pow((userGainDb + bassHeadroomDb) / 20.0)

        val buf = data.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        val start = buf.position()
        val totalSamples = sizeInBytes / 2
        val frames = totalSamples / ch
        val ceiling = 0.96

        var frame = 0
        while (frame < frames) {
            // De-zipper target gain smoothly per frame
            smoothedGain += (targetGain - smoothedGain) * gainRampCoeff

            var framePeak = 0.0
            val baseSample = frame * ch
            for (c in 0 until ch) {
                val offset = start + (baseSample + c) * 2
                var x = buf.getShort(offset) / 32768.0
                if (bass > 0) {
                    val y = b0 * x + b1 * x1[c] + b2 * x2[c] - a1 * y1[c] - a2 * y2[c]
                    x2[c] = x1[c]
                    x1[c] = x
                    y2[c] = y1[c]
                    y1[c] = y
                    x = y
                }
                x *= smoothedGain
                frameScratch[c] = x
                val a = abs(x)
                if (a > framePeak) framePeak = a
            }

            // Stereo-linked soft peak limiter (prevents clipping fuzz & preserves image).
            val neededGain = if (framePeak > ceiling) ceiling / framePeak else 1.0
            val coeff = if (neededGain < limiterGain) limiterAttack else limiterRelease
            limiterGain += (neededGain - limiterGain) * coeff
            val finalGain = if (limiterGain * framePeak > 1.12) 1.12 / max(1.12, framePeak) else limiterGain

            for (c in 0 until ch) {
                val offset = start + (baseSample + c) * 2
                val out = softLimit(frameScratch[c] * finalGain).coerceIn(-0.995, 0.995)
                buf.putShort(offset, (out * 32767.0).toInt().toShort())
            }
            frame++
        }
    }

    fun reset() {
        x1.fill(0.0)
        x2.fill(0.0)
        y1.fill(0.0)
        y2.fill(0.0)
        limiterGain = 1.0
        smoothedGain = 1.0
        lastBassStrength = -1
    }
}

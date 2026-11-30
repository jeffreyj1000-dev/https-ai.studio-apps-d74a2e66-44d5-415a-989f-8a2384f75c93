package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Studio-grade 48 kHz Stereo PCM sound effects engine.
 * Features native mixer sample rate (eliminating Android resampling artifacts),
 * low-latency concurrent voice playback, multi-variant organic SFX banks,
 * resonant dual-pole filters, FM synthesis, stereo widening, and ping-pong tails.
 */
class ArcadeSoundEngine {

    @Volatile
    var isMuted: Boolean = false

    private val released = AtomicBoolean(false)
    private val activeVoices = AtomicInteger(0)
    private val maxConcurrentVoices = 14
    private val executor = Executors.newCachedThreadPool { runnable ->
        Thread(runnable, "SkyFightersSfxVoice").apply { isDaemon = true }
    }
    private val sampleRate = 48000

    private val shotBuffers: Array<ShortArray> by lazy {
        Array(3) { variant -> synthVulcanShot(variant) }
    }
    private val laserBuffers: Array<ShortArray> by lazy {
        Array(3) { variant -> synthRailLaser(variant) }
    }
    private val hitBuffers: Array<ShortArray> by lazy {
        Array(3) { variant -> synthArmorHit(variant) }
    }
    private val smallExplosionBuffers: Array<ShortArray> by lazy {
        Array(3) { variant -> synthExplosion(large = false, variant = variant) }
    }
    private val bossExplosionBuffer: ShortArray by lazy { synthExplosion(large = true, variant = 0) }
    private val bombBuffer: ShortArray by lazy { synthBombBlast() }
    private val specialMoveBuffer: ShortArray by lazy { synthSpecialOverdrive() }
    private val powerUpBuffer: ShortArray by lazy {
        synthChimeSequence(
            notes = listOf(523.25, 659.25, 783.99, 1046.50, 1318.51),
            noteMs = 62,
            tailMs = 230,
            volume = 0.30,
        )
    }
    private val medalBuffer: ShortArray by lazy {
        synthChimeSequence(
            notes = listOf(1046.50, 1318.51, 1567.98),
            noteMs = 42,
            tailMs = 175,
            volume = 0.24,
        )
    }
    private val warningBuffer: ShortArray by lazy { synthWarningSiren() }
    private val shieldHitBuffer: ShortArray by lazy { synthShieldHit() }
    private val shieldRestoreBuffer: ShortArray by lazy {
        synthChimeSequence(
            notes = listOf(440.0, 659.25, 880.0, 1108.73),
            noteMs = 46,
            tailMs = 190,
            volume = 0.24,
        )
    }
    private val stageClearBuffer: ShortArray by lazy {
        synthChimeSequence(
            notes = listOf(523.25, 659.25, 783.99, 659.25, 1046.50, 1318.51, 1567.98),
            noteMs = 88,
            tailMs = 380,
            volume = 0.32,
        )
    }

    private var lastShotMs = 0L
    private var lastHitMs = 0L
    private var shotVariantIdx = 0
    private var laserVariantIdx = 0
    private var hitVariantIdx = 0
    private var explosionVariantIdx = 0

    fun playShot(isLaser: Boolean = false) {
        val now = System.currentTimeMillis()
        if (now - lastShotMs < 58L) return
        lastShotMs = now
        val buffer = if (isLaser) {
            laserVariantIdx = (laserVariantIdx + 1) % laserBuffers.size
            laserBuffers[laserVariantIdx]
        } else {
            shotVariantIdx = (shotVariantIdx + 1) % shotBuffers.size
            shotBuffers[shotVariantIdx]
        }
        playStereoPcm(buffer)
    }

    fun playHit() {
        val now = System.currentTimeMillis()
        if (now - lastHitMs < 48L) return
        lastHitMs = now
        hitVariantIdx = (hitVariantIdx + 1) % hitBuffers.size
        playStereoPcm(hitBuffers[hitVariantIdx])
    }

    fun playExplosion(large: Boolean = false) {
        if (large) {
            playStereoPcm(bossExplosionBuffer)
        } else {
            explosionVariantIdx = (explosionVariantIdx + 1) % smallExplosionBuffers.size
            playStereoPcm(smallExplosionBuffers[explosionVariantIdx])
        }
    }

    fun playBomb() {
        playStereoPcm(bombBuffer)
    }

    fun playSpecialMove() {
        playStereoPcm(specialMoveBuffer)
    }

    fun playPowerUp() {
        playStereoPcm(powerUpBuffer)
    }

    fun playMedal() {
        playStereoPcm(medalBuffer)
    }

    fun playWarning() {
        playStereoPcm(warningBuffer)
    }

    fun playShieldHit() {
        playStereoPcm(shieldHitBuffer)
    }

    fun playShieldRestore() {
        playStereoPcm(shieldRestoreBuffer)
    }

    fun playStageClear() {
        playStereoPcm(stageClearBuffer)
    }

    fun release() {
        released.set(true)
        executor.shutdownNow()
    }

    private fun playStereoPcm(stereoSamples: ShortArray) {
        if (isMuted || released.get()) return
        if (activeVoices.get() >= maxConcurrentVoices) return
        try {
            executor.execute {
                if (released.get() || activeVoices.incrementAndGet() > maxConcurrentVoices) {
                    activeVoices.decrementAndGet()
                    return@execute
                }
                var track: AudioTrack? = null
                try {
                    val byteCount = stereoSamples.size * 2
                    val builder = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_GAME)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(sampleRate)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                                .build()
                        )
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .setBufferSizeInBytes(byteCount)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        builder.setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                    }
                    track = builder.build()

                    track.write(stereoSamples, 0, stereoSamples.size)
                    track.play()
                    val frames = stereoSamples.size / 2
                    val sleepMs = (frames * 1000L) / sampleRate + 24L
                    Thread.sleep(sleepMs)
                } catch (_: Throwable) {
                } finally {
                    activeVoices.decrementAndGet()
                    try {
                        track?.stop()
                        track?.release()
                    } catch (_: Throwable) {
                    }
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun toShortSample(v: Double): Short {
        val soft = tanh(v * 1.12)
        return (soft * Short.MAX_VALUE)
            .toInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            .toShort()
    }

    private fun envelopeRamp(index: Int, total: Int, attackSamples: Int = 90, releaseSamples: Int = 240): Double {
        val atk = if (index < attackSamples) index.toDouble() / attackSamples else 1.0
        val rem = total - 1 - index
        val rel = if (rem < releaseSamples) rem.toDouble() / releaseSamples else 1.0
        return atk.coerceIn(0.0, 1.0) * rel.coerceIn(0.0, 1.0)
    }

    private fun synthVulcanShot(variant: Int): ShortArray {
        val frames = (sampleRate * 66) / 1000
        val dryL = DoubleArray(frames)
        val dryR = DoubleArray(frames)
        val pitchScale = when (variant) {
            1 -> 1.035
            2 -> 0.968
            else -> 1.0
        }
        val panBias = when (variant) {
            1 -> 0.08
            2 -> -0.08
            else -> 0.0
        }
        val rng = Random(17 + variant * 29)
        var phaseL = 0.0
        var phaseR = 0.07
        var subPhase = 0.0
        var lp = 0.0
        for (i in 0 until frames) {
            val t = i.toDouble() / frames
            val freq = (1080.0 * exp(-3.8 * t) + 165.0) * pitchScale
            val subFreq = (240.0 * exp(-4.8 * t) + 92.0) * pitchScale
            phaseL += 2.0 * PI * freq / sampleRate
            phaseR += 2.0 * PI * (freq * 1.012) / sampleRate
            subPhase += 2.0 * PI * subFreq / sampleRate

            val bodyL = sin(phaseL) * 0.56 + sin(phaseL * 2.0) * 0.24 + sin(subPhase) * 0.34
            val bodyR = sin(phaseR) * 0.56 + sin(phaseR * 2.0) * 0.24 + sin(subPhase) * 0.34
            lp += 0.38 * (rng.nextDouble(-1.0, 1.0) - lp)
            val snap = lp * exp(-15.5 * t) * 0.62
            val env = exp(-5.1 * t) * envelopeRamp(i, frames, attackSamples = 28, releaseSamples = 220)
            dryL[i] = (bodyL + snap) * env * (1.0 - panBias)
            dryR[i] = (bodyR + snap) * env * (1.0 + panBias)
        }

        // Subtle 11ms cockpit stereo reflection
        val refl = (sampleRate * 11) / 1000
        val out = ShortArray(frames * 2)
        for (i in 0 until frames) {
            val wL = if (i >= refl) dryR[i - refl] * 0.22 else 0.0
            val wR = if (i >= refl) dryL[i - refl] * 0.22 else 0.0
            out[i * 2] = toShortSample((dryL[i] + wL) * 0.165)
            out[i * 2 + 1] = toShortSample((dryR[i] + wR) * 0.165)
        }
        return out
    }

    private fun synthRailLaser(variant: Int): ShortArray {
        val frames = (sampleRate * 94) / 1000
        val dryL = DoubleArray(frames)
        val dryR = DoubleArray(frames)
        val pitchScale = when (variant) {
            1 -> 1.03
            2 -> 0.975
            else -> 1.0
        }
        var phase = 0.0
        var modPhase = 0.0
        var subPhase = 0.0
        for (i in 0 until frames) {
            val t = i.toDouble() / frames
            val carrierFreq = (2050.0 * exp(-2.5 * t) + 330.0) * pitchScale
            val modFreq = carrierFreq * 1.5
            modPhase += 2.0 * PI * modFreq / sampleRate
            subPhase += 2.0 * PI * (carrierFreq * 0.5) / sampleRate
            val fm = sin(modPhase) * (1.95 * exp(-3.4 * t))
            phase += 2.0 * PI * carrierFreq / sampleRate
            val toneL = sin(phase + fm) * 0.72 + 0.28 * sin(phase * 2.01) + 0.22 * sin(subPhase)
            val toneR = sin(phase + fm + 0.42) * 0.72 + 0.28 * sin(phase * 1.99) + 0.22 * sin(subPhase + 0.2)
            val env = exp(-3.7 * t) * envelopeRamp(i, frames, attackSamples = 32, releaseSamples = 280)
            dryL[i] = toneL * env
            dryR[i] = toneR * env
        }
        val refl = (sampleRate * 15) / 1000
        val out = ShortArray(frames * 2)
        for (i in 0 until frames) {
            val wL = if (i >= refl) dryR[i - refl] * 0.24 else 0.0
            val wR = if (i >= refl) dryL[i - refl] * 0.24 else 0.0
            out[i * 2] = toShortSample((dryL[i] + wL) * 0.155)
            out[i * 2 + 1] = toShortSample((dryR[i] + wR) * 0.155)
        }
        return out
    }

    private fun synthArmorHit(variant: Int): ShortArray {
        val frames = (sampleRate * 48) / 1000
        val out = ShortArray(frames * 2)
        val pitchScale = when (variant) {
            1 -> 1.07
            2 -> 0.94
            else -> 1.0
        }
        val rng = Random(31 + variant * 19)
        var phase = 0.0
        var metalPhase = 0.0
        var lp = 0.0
        for (i in 0 until frames) {
            val t = i.toDouble() / frames
            val freq = (580.0 * exp(-4.2 * t) + 125.0) * pitchScale
            phase += 2.0 * PI * freq / sampleRate
            metalPhase += 2.0 * PI * (freq * 2.41) / sampleRate
            lp += 0.48 * (rng.nextDouble(-1.0, 1.0) - lp)
            val metallic = sin(phase) * 0.52 + sin(metalPhase) * 0.26 * exp(-6.0 * t)
            val spark = lp * 0.48
            val env = exp(-6.2 * t) * envelopeRamp(i, frames, attackSamples = 22, releaseSamples = 160)
            out[i * 2] = toShortSample((metallic + spark) * env * 0.16)
            out[i * 2 + 1] = toShortSample((metallic * 0.94 - spark * 0.42 + lp * 0.35) * env * 0.16)
        }
        return out
    }

    private fun synthExplosion(large: Boolean, variant: Int): ShortArray {
        val durationMs = if (large) 760 else 240
        val frames = (sampleRate * durationMs) / 1000
        val dryL = DoubleArray(frames)
        val dryR = DoubleArray(frames)
        val pitchScale = when (variant) {
            1 -> 1.06
            2 -> 0.93
            else -> 1.0
        }
        val rngL = Random(42 + variant * 53)
        val rngR = Random(108 + variant * 71)
        var subPhase = 0.0
        var lp1L = 0.0
        var lp2L = 0.0
        var lp1R = 0.0
        var lp2R = 0.0
        val vol = if (large) 0.46 else 0.31
        val decayRate = if (large) 2.7 else 4.6

        for (i in 0 until frames) {
            val t = i.toDouble() / frames
            val subFreq = ((if (large) 138.0 else 168.0) * exp(-4.3 * t) + (if (large) 27.0 else 44.0)) * pitchScale
            subPhase += 2.0 * PI * subFreq / sampleRate
            val sub = (sin(subPhase) * 0.72 + sin(subPhase * 2.0) * 0.22) * exp(-2.3 * t)

            val cutoff = (0.48 * exp(-3.4 * t) + 0.042).coerceIn(0.025, 0.62)
            val wL = rngL.nextDouble(-1.0, 1.0)
            val wR = rngR.nextDouble(-1.0, 1.0)
            lp1L += cutoff * (wL - lp1L)
            lp2L += cutoff * (lp1L - lp2L)
            lp1R += cutoff * (wR - lp1R)
            lp2R += cutoff * (lp1R - lp2R)

            val crackle = if (rngL.nextDouble() < 0.018 * (1.0 - t)) rngL.nextDouble(-0.42, 0.42) else 0.0
            val flash = (wL + wR) * 0.22 * exp(-28.0 * t)
            val env = exp(-decayRate * t) * envelopeRamp(i, frames, attackSamples = 45, releaseSamples = 950)

            dryL[i] = (sub + lp2L * 1.18 + crackle + flash) * env
            dryR[i] = (sub + lp2R * 1.18 - crackle * 0.72 + flash) * env
        }

        val tapL = (sampleRate * (if (large) 38 else 19)) / 1000
        val tapR = (sampleRate * (if (large) 57 else 29)) / 1000
        val out = ShortArray(frames * 2)
        for (i in 0 until frames) {
            val tailL = if (i >= tapL) dryR[i - tapL] * (if (large) 0.26 else 0.18) else 0.0
            val tailR = if (i >= tapR) dryL[i - tapR] * (if (large) 0.24 else 0.18) else 0.0
            out[i * 2] = toShortSample((dryL[i] + tailL) * vol)
            out[i * 2 + 1] = toShortSample((dryR[i] + tailR) * vol)
        }
        return out
    }

    private fun synthBombBlast(): ShortArray {
        val frames = (sampleRate * 920) / 1000
        val dryL = DoubleArray(frames)
        val dryR = DoubleArray(frames)
        val rngL = Random(77)
        val rngR = Random(133)
        var subPhase = 0.0
        var sweepPhase = 0.0
        var lp1L = 0.0
        var lp2L = 0.0
        var lp1R = 0.0
        var lp2R = 0.0

        for (i in 0 until frames) {
            val t = i.toDouble() / frames
            val subFreq = 280.0 * exp(-3.3 * t) + 32.0
            subPhase += 2.0 * PI * subFreq / sampleRate
            sweepPhase += 2.0 * PI * (740.0 * exp(-4.6 * t) + 80.0) / sampleRate

            val sub = sin(subPhase) * 0.68 + sin(subPhase * 2.0) * 0.18 + sin(sweepPhase) * 0.26 * exp(-3.3 * t)
            val alpha = (0.42 * exp(-2.3 * t) + 0.045).coerceIn(0.03, 0.55)
            lp1L += alpha * (rngL.nextDouble(-1.0, 1.0) - lp1L)
            lp2L += alpha * (lp1L - lp2L)
            lp1R += alpha * (rngR.nextDouble(-1.0, 1.0) - lp1R)
            lp2R += alpha * (lp1R - lp2R)

            val env = exp(-2.25 * t) * envelopeRamp(i, frames, attackSamples = 65, releaseSamples = 1400)
            dryL[i] = (sub + lp2L * 1.15) * env
            dryR[i] = (sub + lp2R * 1.15) * env
        }

        val tapL = (sampleRate * 48) / 1000
        val tapR = (sampleRate * 72) / 1000
        val out = ShortArray(frames * 2)
        for (i in 0 until frames) {
            val echoL = if (i >= tapL) dryR[i - tapL] * 0.28 else 0.0
            val echoR = if (i >= tapR) dryL[i - tapR] * 0.26 else 0.0
            out[i * 2] = toShortSample((dryL[i] + echoL) * 0.46)
            out[i * 2 + 1] = toShortSample((dryR[i] + echoR) * 0.46)
        }
        return out
    }

    private fun synthSpecialOverdrive(): ShortArray {
        val frames = (sampleRate * 860) / 1000
        val dryL = DoubleArray(frames)
        val dryR = DoubleArray(frames)
        val rng = Random(2026)
        var risePhase = 0.0
        var chordPhase1 = 0.0
        var chordPhase2 = 0.0
        var chordPhase3 = 0.0
        var chordPhase4 = 0.0
        var lpNoise = 0.0

        for (i in 0 until frames) {
            val t = i.toDouble() / frames
            val riseFreq = if (t < 0.20) 220.0 + 1320.0 * (t / 0.20) else 1540.0 * exp(-2.2 * (t - 0.20))
            risePhase += 2.0 * PI * riseFreq / sampleRate
            val riseEnv = if (t < 0.20) (t / 0.20) else exp(-4.8 * (t - 0.20))

            val chordActive = if (t >= 0.13) exp(-2.5 * (t - 0.13)) else 0.0
            chordPhase1 += 2.0 * PI * 440.0 / sampleRate
            chordPhase2 += 2.0 * PI * 659.25 / sampleRate
            chordPhase3 += 2.0 * PI * 882.5 / sampleRate
            chordPhase4 += 2.0 * PI * 1108.73 / sampleRate
            val chordL = (sin(chordPhase1) + sin(chordPhase2 + 0.35) * 0.8 + sin(chordPhase3) * 0.72 + sin(chordPhase4 + 0.2) * 0.45) * 0.32 * chordActive
            val chordR = (sin(chordPhase1 + 0.45) + sin(chordPhase2) * 0.8 + sin(chordPhase3 + 0.55) * 0.72 + sin(chordPhase4) * 0.45) * 0.32 * chordActive

            lpNoise += 0.28 * (rng.nextDouble(-1.0, 1.0) - lpNoise)
            val boom = lpNoise * (if (t >= 0.11) exp(-4.0 * (t - 0.11)) else 0.0) * 0.48
            val ramp = envelopeRamp(i, frames, attackSamples = 55, releaseSamples = 1250)

            dryL[i] = (sin(risePhase) * 0.44 * riseEnv + chordL + boom) * ramp
            dryR[i] = (sin(risePhase + 0.42) * 0.44 * riseEnv + chordR + boom * 0.9) * ramp
        }

        val tapL = (sampleRate * 55) / 1000
        val tapR = (sampleRate * 82) / 1000
        val out = ShortArray(frames * 2)
        for (i in 0 until frames) {
            val wL = if (i >= tapL) dryR[i - tapL] * 0.26 else 0.0
            val wR = if (i >= tapR) dryL[i - tapR] * 0.26 else 0.0
            out[i * 2] = toShortSample((dryL[i] + wL) * 0.40)
            out[i * 2 + 1] = toShortSample((dryR[i] + wR) * 0.40)
        }
        return out
    }

    private fun synthChimeSequence(
        notes: List<Double>,
        noteMs: Int,
        tailMs: Int,
        volume: Double,
    ): ShortArray {
        val noteFrames = (sampleRate * noteMs) / 1000
        val tailFrames = (sampleRate * tailMs) / 1000
        val totalFrames = noteFrames * notes.size + tailFrames
        val monoL = DoubleArray(totalFrames)
        val monoR = DoubleArray(totalFrames)

        notes.forEachIndexed { nIdx, freq ->
            val start = nIdx * noteFrames
            val len = noteFrames + tailFrames
            val maxEnd = (start + len).coerceAtMost(totalFrames)
            val panL = if (nIdx % 2 == 0) 0.90 else 0.62
            val panR = if (nIdx % 2 == 0) 0.62 else 0.90
            var p1 = 0.0
            var p2 = 0.0
            var p3 = 0.0
            for (k in start until maxEnd) {
                val localT = (k - start).toDouble() / len
                p1 += 2.0 * PI * freq / sampleRate
                p2 += 2.0 * PI * (freq * 2.004) / sampleRate
                p3 += 2.0 * PI * (freq * 3.009) / sampleRate
                val atk = ((k - start) / 56.0).coerceIn(0.0, 1.0)
                val env = atk * exp(-4.0 * localT)
                val bell = sin(p1 + 0.48 * sin(p2) * exp(-5.5 * localT)) +
                    0.34 * sin(p2) +
                    0.12 * sin(p3) * exp(-6.5 * localT)
                monoL[k] += bell * env * panL * 0.52
                monoR[k] += bell * env * panR * 0.52
            }
        }

        val delayL = (sampleRate * 78) / 1000
        val delayR = (sampleRate * 116) / 1000
        val out = ShortArray(totalFrames * 2)
        for (i in 0 until totalFrames) {
            val wetL = if (i >= delayL) monoR[i - delayL] * 0.32 else 0.0
            val wetR = if (i >= delayR) monoL[i - delayR] * 0.30 else 0.0
            val ramp = envelopeRamp(i, totalFrames, attackSamples = 40, releaseSamples = 1000)
            out[i * 2] = toShortSample((monoL[i] + wetL) * ramp * volume)
            out[i * 2 + 1] = toShortSample((monoR[i] + wetR) * ramp * volume)
        }
        return out
    }

    private fun synthWarningSiren(): ShortArray {
        val frames = (sampleRate * 720) / 1000
        val delaySamples = (sampleRate * 68) / 1000
        val dry = DoubleArray(frames)
        var phase1 = 0.0
        var phase2 = 0.0
        for (i in 0 until frames) {
            val t = i.toDouble() / frames
            val baseFreq = 490.0 + 345.0 * sin(2.0 * PI * 3.2 * t)
            phase1 += 2.0 * PI * baseFreq / sampleRate
            phase2 += 2.0 * PI * (baseFreq * 1.007) / sampleRate
            val tone = (sin(phase1) + sin(phase2)) * 0.42 +
                sin(phase1 * 2.0) * 0.16 +
                sin(phase1 * 3.0) * 0.08
            val env = envelopeRamp(i, frames, attackSamples = 1900, releaseSamples = 3800)
            dry[i] = tone * env
        }
        val out = ShortArray(frames * 2)
        for (i in 0 until frames) {
            val echo = if (i >= delaySamples) dry[i - delaySamples] * 0.36 else 0.0
            out[i * 2] = toShortSample((dry[i] + echo * 0.72) * 0.26)
            out[i * 2 + 1] = toShortSample((dry[i] * 0.90 + echo) * 0.26)
        }
        return out
    }

    private fun synthShieldHit(): ShortArray {
        val frames = (sampleRate * 210) / 1000
        val dryL = DoubleArray(frames)
        val dryR = DoubleArray(frames)
        var p1 = 0.0
        var p2 = 0.0
        var p3 = 0.0
        for (i in 0 until frames) {
            val t = i.toDouble() / frames
            val f1 = 1180.0 * exp(-5.0 * t) + 280.0
            val f2 = 1760.0 * exp(-4.1 * t) + 420.0
            val f3 = 2640.0 * exp(-6.0 * t) + 640.0
            p1 += 2.0 * PI * f1 / sampleRate
            p2 += 2.0 * PI * f2 / sampleRate
            p3 += 2.0 * PI * f3 / sampleRate
            val mod = 0.58 * sin(p2)
            val sparkle = sin(p3) * 0.18 * exp(-7.5 * t)
            val env = exp(-5.8 * t) * envelopeRamp(i, frames, attackSamples = 32, releaseSamples = 400)
            dryL[i] = (sin(p1 + mod) * 0.70 + sin(p2) * 0.26 + sparkle) * env
            dryR[i] = (sin(p1 + 0.38 + mod) * 0.70 + sin(p2 + 0.25) * 0.26 - sparkle) * env
        }

        val refl = (sampleRate * 24) / 1000
        val out = ShortArray(frames * 2)
        for (i in 0 until frames) {
            val wL = if (i >= refl) dryR[i - refl] * 0.25 else 0.0
            val wR = if (i >= refl) dryL[i - refl] * 0.25 else 0.0
            out[i * 2] = toShortSample((dryL[i] + wL) * 0.29)
            out[i * 2 + 1] = toShortSample((dryR[i] + wR) * 0.29)
        }
        return out
    }
}

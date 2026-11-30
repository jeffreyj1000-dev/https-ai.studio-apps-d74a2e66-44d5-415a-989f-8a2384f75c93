package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.tanh

enum class MusicStyle(val id: String, val label: String) {
    MIX("MIX", "MIX"),
    TECHNO("TECHNO", "TECHNO"),
    HIP_HOP("HIP_HOP", "HIP-HOP"),
    OFF("OFF", "OFF");

    companion object {
        fun fromId(id: String): MusicStyle = entries.firstOrNull { it.id == id } ?: MIX
        fun next(current: MusicStyle): MusicStyle = entries[(current.ordinal + 1) % entries.size]
    }
}

/**
 * Studio-grade 48 kHz Stereo procedural music synthesizer.
 * Features zero per-sample allocations, PolyBLEP anti-aliased oscillators,
 * 5-voice detuned supersaw leads, resonant 2-pole SVF filtering,
 * chorus-widened FM electric piano chords, 8-bar A/B evolving phrases,
 * stage-aware key shifts, portamento 808 bass, metallic FM percussion,
 * stereo ping-pong delay, kick sidechain pump, DC blocker, and RMS bus limiter.
 */
class ArcadeMusicEngine {

    @Volatile
    var style: MusicStyle = MusicStyle.MIX
        set(value) {
            field = value
            updatePlaybackState()
        }

    @Volatile
    var isMuted: Boolean = false
        set(value) {
            field = value
            updatePlaybackState()
        }

    @Volatile
    var isAppForeground: Boolean = true
        set(value) {
            field = value
            updatePlaybackState()
        }

    @Volatile
    var isBossActive: Boolean = false

    @Volatile
    var currentStage: Int = 1

    @Volatile
    private var running = true

    @Volatile
    private var shouldPlay = true

    private val sampleRate = 48000
    private val chunkSamples = 1024
    private var workerThread: Thread? = null
    private val wakeLock = ReentrantLock()
    private val wakeCondition = wakeLock.newCondition()

    // Sequencer state
    private var globalSample = 0L
    private var currentStep = -1
    private var stepSampleCounter = 0

    // Percussion envelopes & phases
    private var kickEnv = 0f
    private var kickPhase = 0.0
    private var kickStartFreq = 155.0
    private var kickEndFreq = 46.0
    private var kickDecay = 0.00026f

    private var snareEnv = 0f
    private var snarePhase1 = 0.0
    private var snarePhase2 = 0.0
    private var snareBp = 0.0

    private var hatEnv = 0f
    private var hatDecay = 0.0014f
    private var hatHpPrev = 0.0
    private var hatLpState = 0.0
    private val hatOscPhases = DoubleArray(6)
    private val hatRatios = doubleArrayOf(205.3, 304.4, 369.6, 522.7, 540.0, 800.0)

    // Bass with smooth pitch glide & resonant filter
    private var bassPhase = 0.0
    private var bassTargetFreq = 55.0
    private var bassCurrentFreq = 55.0
    private var bassEnv = 0f
    private var bassAttack = 0f
    private var bassSvfLow = 0.0
    private var bassSvfBand = 0.0

    // 5-voice Supersaw / Glide Lead with resonant SVF & attack micro-ramp
    private var leadPhaseL2 = 0.0
    private var leadPhaseL1 = 0.0
    private var leadPhaseC = 0.0
    private var leadPhaseR1 = 0.0
    private var leadPhaseR2 = 0.0
    private var leadTargetFreq = 220.0
    private var leadCurrentFreq = 220.0
    private var leadEnv = 0f
    private var leadAttack = 0f
    private var leadSvfLowL = 0.0
    private var leadSvfBandL = 0.0
    private var leadSvfLowR = 0.0
    private var leadSvfBandR = 0.0

    // Warm 4-voice FM / Pad Chords with stereo chorus & micro-ramp
    private var chordPhase1 = 0.0
    private var chordPhase2 = 0.0
    private var chordPhase3 = 0.0
    private var chordPhase4 = 0.0
    private var chordFreq1 = 220.0
    private var chordFreq2 = 261.63
    private var chordFreq3 = 329.63
    private var chordFreq4 = 392.0
    private var chordEnv = 0f
    private var chordAttack = 0f

    // Boss & climax counter-arp voice
    private var arpPhase = 0.0
    private var arpFreq = 440.0
    private var arpEnv = 0f

    // Stereo ping-pong delay line (~185ms L, ~265ms R at 48000 Hz)
    private val delayLenL = (sampleRate * 185) / 1000
    private val delayLenR = (sampleRate * 265) / 1000
    private val delayBufL = DoubleArray(delayLenL)
    private val delayBufR = DoubleArray(delayLenR)
    private var delayIdxL = 0
    private var delayIdxR = 0
    private var delayDampL = 0.0
    private var delayDampR = 0.0

    // Master DC blocker & gentle RMS bus glue
    private var dcPrevInL = 0.0
    private var dcOutL = 0.0
    private var dcPrevInR = 0.0
    private var dcOutR = 0.0
    private var rmsEnergy = 0.12

    // Noise generator
    private var noiseState = 1234567

    fun start() {
        if (workerThread != null) return
        running = true
        updatePlaybackState()
        workerThread = Thread({
            runAudioLoop()
        }, "SkyFightersMusicThread").apply {
            isDaemon = true
            start()
        }
    }

    fun release() {
        running = false
        wakeLock.withLock {
            wakeCondition.signalAll()
        }
        workerThread?.interrupt()
        workerThread = null
    }

    private fun updatePlaybackState() {
        shouldPlay = running && isAppForeground && !isMuted && style != MusicStyle.OFF
        wakeLock.withLock {
            wakeCondition.signalAll()
        }
    }

    private fun activeGenreForTick(): MusicStyle {
        return when (style) {
            MusicStyle.TECHNO -> MusicStyle.TECHNO
            MusicStyle.HIP_HOP -> MusicStyle.HIP_HOP
            MusicStyle.OFF -> MusicStyle.OFF
            MusicStyle.MIX -> {
                if (isBossActive) {
                    MusicStyle.TECHNO
                } else if (currentStage % 3 == 2) {
                    MusicStyle.HIP_HOP
                } else {
                    val block = (currentStep.coerceAtLeast(0) / 128) % 2
                    if (block == 0) MusicStyle.TECHNO else MusicStyle.HIP_HOP
                }
            }
        }
    }

    private fun stageTransposeFactor(): Double {
        return when ((currentStage - 1).coerceAtLeast(0) % 4) {
            1 -> 1.122462 // +2 semitones
            2 -> 1.189207 // +3 semitones
            3 -> 0.890899 // -2 semitones
            else -> 1.0
        }
    }

    private fun runAudioLoop() {
        var track: AudioTrack? = null
        val stereoBuffer = ShortArray(chunkSamples * 2)

        try {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(chunkSamples * 8)

            val builder = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(minBuf)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                builder.setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
            }
            track = builder.build()

            var isPlayingTrack = false

            while (running) {
                if (!shouldPlay) {
                    if (isPlayingTrack) {
                        try {
                            track.pause()
                            track.flush()
                        } catch (_: Throwable) {
                        }
                        isPlayingTrack = false
                    }
                    wakeLock.withLock {
                        if (running && !shouldPlay) {
                            wakeCondition.await(500L, TimeUnit.MILLISECONDS)
                        }
                    }
                    continue
                }

                if (!isPlayingTrack) {
                    try {
                        track.play()
                        isPlayingTrack = true
                    } catch (_: Throwable) {
                        Thread.sleep(200L)
                        continue
                    }
                }

                renderStereoSamples(stereoBuffer)
                track.write(stereoBuffer, 0, stereoBuffer.size)
            }
        } catch (_: InterruptedException) {
            // Normal shutdown
        } catch (_: Throwable) {
            // AudioTrack unavailable (e.g., headless test environment)
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun renderStereoSamples(out: ShortArray) {
        val frames = out.size / 2
        for (i in 0 until frames) {
            val genre = activeGenreForTick()
            val bpm = when {
                genre == MusicStyle.HIP_HOP -> if (isBossActive) 98.0 else 92.0
                else -> if (isBossActive) 145.0 else 138.0
            }
            val samplesPer16th = ((sampleRate * 60.0) / (bpm * 4.0)).toInt().coerceAtLeast(800)

            if (stepSampleCounter <= 0) {
                currentStep++
                stepSampleCounter = samplesPer16th
                triggerStep(currentStep, genre)
            }
            stepSampleCounter--

            synthesizeStereoSample(genre, out, i * 2)
            globalSample++
        }
    }

    private fun triggerStep(step: Int, genre: MusicStyle) {
        val s16 = step % 16
        val bar = (step / 16) % 8
        val shift = stageTransposeFactor()

        if (genre == MusicStyle.TECHNO) {
            // 909 Punchy 4-on-the-floor kick + turnaround double-kick on bar 7
            if (s16 % 4 == 0 || (bar == 7 && s16 == 14)) {
                kickEnv = 1.0f
                kickPhase = 0.0
                kickStartFreq = 182.0
                kickEndFreq = 47.0
                kickDecay = 0.00028f
            }
            // Layered snare/clap on 2 & 4 + energetic bar-3 and bar-7 fills
            val isSnareFill = (bar == 3 && (s16 == 14 || s16 == 15)) ||
                (bar == 7 && (s16 == 10 || s16 == 13 || s16 == 14 || s16 == 15))
            if (s16 == 4 || s16 == 12 || isSnareFill) {
                snareEnv = if (isSnareFill && s16 != 12) 0.72f else 0.96f
                snarePhase1 = 0.0
                snarePhase2 = 0.0
            }
            // Crisp metallic off-beat open & 16th closed hi-hats
            if (s16 % 4 == 2) {
                hatEnv = 0.72f
                hatDecay = 0.00086f
            } else if (s16 % 2 == 1 || isBossActive || bar >= 4) {
                hatEnv = if (s16 % 2 == 1) 0.36f else 0.22f
                hatDecay = 0.0025f
            }

            // 8-bar progression: Am - F - G - Em | Am - F - Dm - E7
            val root = when (bar) {
                0, 4 -> 55.0   // A1
                1, 5 -> 43.65  // F1
                2 -> 49.0      // G1
                3 -> 41.20     // E1
                6 -> 36.71     // D1
                else -> 41.20  // E1 (dominant turnaround)
            } * shift
            bassTargetFreq = when {
                s16 % 4 == 0 -> root
                s16 % 4 == 3 -> root * 1.5
                else -> root * 2.0
            }
            bassEnv = if (s16 % 2 == 0) 0.94f else 0.70f
            bassAttack = 0f

            val leadScaleIdx = when (bar) {
                0, 4 -> 0
                1, 5 -> 1
                2 -> 2
                3 -> 3
                6 -> 4
                else -> 5
            }
            val arpNote = when (leadScaleIdx) {
                0 -> when ((s16 + bar * 2) % 6) {
                    0 -> 440.0; 1 -> 523.25; 2 -> 659.25; 3 -> 880.0; 4 -> 783.99; else -> 659.25
                }
                1 -> when ((s16 + bar * 2) % 6) {
                    0 -> 349.23; 1 -> 440.0; 2 -> 523.25; 3 -> 698.46; 4 -> 659.25; else -> 523.25
                }
                2 -> when ((s16 + bar * 2) % 6) {
                    0 -> 392.0; 1 -> 493.88; 2 -> 587.33; 3 -> 783.99; 4 -> 698.46; else -> 587.33
                }
                3 -> when ((s16 + bar * 2) % 6) {
                    0 -> 329.63; 1 -> 392.0; 2 -> 493.88; 3 -> 659.25; 4 -> 587.33; else -> 493.88
                }
                4 -> when ((s16 + bar * 2) % 6) {
                    0 -> 293.66; 1 -> 349.23; 2 -> 440.0; 3 -> 587.33; 4 -> 523.25; else -> 440.0
                }
                else -> when ((s16 + bar * 2) % 6) {
                    0 -> 329.63; 1 -> 415.30; 2 -> 493.88; 3 -> 659.25; 4 -> 587.33; else -> 493.88
                }
            } * shift

            if (s16 % 2 == 0 || ((isBossActive || bar >= 4) && s16 % 4 == 1)) {
                leadTargetFreq = arpNote
                leadEnv = if (isBossActive) 0.80f else if (bar >= 4) 0.72f else 0.64f
                leadAttack = 0f
            }

            if (isBossActive || (bar >= 6 && s16 % 2 == 0)) {
                arpFreq = arpNote * 2.0
                arpEnv = if (isBossActive) 0.44f else 0.28f
            }

            if (s16 == 0 || s16 == 10) {
                val baseChord = root * 4.0
                chordFreq1 = baseChord
                chordFreq2 = baseChord * (if (bar == 7) 1.2599 else if (bar == 1 || bar == 2 || bar == 5) 1.2599 else 1.1892)
                chordFreq3 = baseChord * 1.4983
                chordFreq4 = baseChord * 1.7818
                chordEnv = if (s16 == 0) 0.64f else 0.44f
                chordAttack = 0f
            }
        } else {
            // HIP-HOP: 8-bar Heavy 808 Boom-Bap / Modern Trap groove
            val isKickStep = when (bar % 4) {
                0, 2 -> s16 == 0 || s16 == 6 || s16 == 10
                1 -> s16 == 0 || s16 == 3 || s16 == 10 || s16 == 14
                else -> s16 == 0 || s16 == 6 || s16 == 11 || s16 == 14
            }
            if (isKickStep) {
                kickEnv = 1.0f
                kickPhase = 0.0
                kickStartFreq = 136.0
                kickEndFreq = 36.0
                kickDecay = 0.00012f
            }

            if (s16 == 4 || s16 == 12 || ((bar == 3 || bar == 7) && (s16 == 14 || s16 == 15))) {
                snareEnv = if (s16 == 4 || s16 == 12) 1.0f else 0.66f
                snarePhase1 = 0.0
                snarePhase2 = 0.0
            }

            if ((bar == 3 || bar == 7) && s16 >= 12) {
                hatEnv = 0.56f
                hatDecay = 0.0028f
            } else if (s16 % 2 == 0 || s16 == 7 || s16 == 15) {
                hatEnv = if (s16 % 4 == 2) 0.52f else 0.32f
                hatDecay = 0.0018f
            }

            // 8-bar progression: Gm9 - Fm9 - EbMaj7 - Dm7 | Gm9 - BbMaj7 - Cm9 - D7sus4
            val subRoot = when (bar) {
                0, 4 -> 49.0   // G1
                1 -> 43.65     // F1
                2 -> 38.89     // Eb1
                3, 7 -> 36.71  // D1
                5 -> 58.27     // Bb1
                else -> 32.70  // C1
            } * shift
            if (isKickStep) {
                bassTargetFreq = if (s16 == 14) subRoot * 1.498 else subRoot
                bassEnv = 0.96f
                bassAttack = 0f
            }

            // Soulful FM Rhodes chords with harmonic voicing per bar
            if (s16 == 0 || s16 == 10) {
                val root = subRoot * 4.0
                val isMajor7 = bar == 2 || bar == 5
                chordFreq1 = root
                chordFreq2 = root * (if (isMajor7) 1.2599 else if (bar == 7) 1.3348 else 1.1892)
                chordFreq3 = root * 1.4983
                chordFreq4 = root * (if (isMajor7) 1.8877 else 1.7818)
                chordEnv = if (s16 == 0) 0.72f else 0.52f
                chordAttack = 0f
            }

            val hookFreq = when (bar) {
                0, 4 -> when (s16) {
                    0 -> 587.33; 4 -> 698.46; 8 -> 783.99; 12 -> 698.46; else -> null
                }
                1 -> when (s16) {
                    0 -> 523.25; 6 -> 622.25; 10 -> 698.46; else -> null
                }
                2, 5 -> when (s16) {
                    0 -> 466.16; 4 -> 587.33; 8 -> 622.25; 14 -> 523.25; else -> null
                }
                6 -> when (s16) {
                    0 -> 523.25; 4 -> 622.25; 8 -> 783.99; 12 -> 698.46; else -> null
                }
                else -> when (s16) {
                    0 -> 440.0; 4 -> 523.25; 10 -> 587.33; 14 -> 659.25; else -> null
                }
            }
            if (hookFreq != null) {
                leadTargetFreq = hookFreq * shift
                leadEnv = 0.58f
                leadAttack = 0f
            }

            if (isBossActive && s16 % 4 == 2) {
                arpFreq = subRoot * 8.0 * if (s16 == 6) 1.5 else 1.1892
                arpEnv = 0.36f
            }
        }
    }

    private fun polyBlep(t: Double, dt: Double): Double {
        return when {
            t < dt -> {
                val x = t / dt
                x + x - x * x - 1.0
            }
            t > 1.0 - dt -> {
                val x = (t - 1.0) / dt
                x * x + x + x + 1.0
            }
            else -> 0.0
        }
    }

    private fun polyBlepSaw(phase: Double, dt: Double): Double {
        return (2.0 * phase - 1.0) - polyBlep(phase, dt)
    }

    private fun polyBlepPulse(phase: Double, dt: Double, width: Double): Double {
        var out = if (phase < width) 1.0 else -1.0
        out += polyBlep(phase, dt)
        val shifted = (phase + 1.0 - width) % 1.0
        out -= polyBlep(shifted, dt)
        return out
    }

    private fun synthesizeStereoSample(genre: MusicStyle, out: ShortArray, outIdx: Int) {
        // Fast LCG white noise
        noiseState = noiseState * 1664525 + 1013904223
        val noise = ((noiseState ushr 16) / 32768.0) - 1.0

        // Smooth pitch glide (portamento)
        val glideRate = if (genre == MusicStyle.HIP_HOP) 0.0020 else 0.011
        bassCurrentFreq += (bassTargetFreq - bassCurrentFreq) * glideRate
        leadCurrentFreq += (leadTargetFreq - leadCurrentFreq) * 0.0042

        // 1. Kick (pitch-swept sine + sub punch + beater click)
        var kickOut = 0.0
        if (kickEnv > 0.0005f) {
            val envSq = kickEnv * kickEnv
            val freq = kickEndFreq + (kickStartFreq - kickEndFreq) * (envSq * envSq)
            kickPhase += 2.0 * PI * freq / sampleRate
            val body = tanh(sin(kickPhase) * 1.48) * kickEnv
            val click = noise * (if (kickEnv > 0.88f) (kickEnv - 0.88f) * 3.6 else 0.0)
            kickOut = body + click * 0.34
            kickEnv = (kickEnv - kickDecay).coerceAtLeast(0f)
        }

        // 2. Layered Snare / Clap (dual drum body modes + band-shaped snare wires)
        var snareOut = 0.0
        if (snareEnv > 0.0005f) {
            snarePhase1 += 2.0 * PI * 185.0 / sampleRate
            snarePhase2 += 2.0 * PI * 326.0 / sampleRate
            val body = (sin(snarePhase1) * 0.65 + sin(snarePhase2) * 0.35) * (snareEnv * snareEnv) * 0.55
            snareBp += 0.36 * (noise - snareBp)
            val snap = (noise - snareBp * 0.48) * 0.74 * snareEnv
            snareOut = body + snap
            snareEnv *= 0.99852f
        }

        // 3. Metallic FM Hi-Hat (6-oscillator cluster + high-pass sheen, zero allocations)
        var hatOut = 0.0
        if (hatEnv > 0.0005f) {
            var metallic = 0.0
            for (k in 0..5) {
                hatOscPhases[k] = (hatOscPhases[k] + hatRatios[k] / sampleRate) % 1.0
                metallic += if (hatOscPhases[k] < 0.5) 1.0 else -1.0
            }
            val rawHat = metallic * 0.14 + noise * 0.45
            val hp = rawHat - hatHpPrev
            hatHpPrev = rawHat * 0.72 + hatHpPrev * 0.28
            hatLpState += 0.52 * (hp - hatLpState)
            hatOut = hatLpState * hatEnv
            hatEnv = (hatEnv - hatDecay).coerceAtLeast(0f)
        }

        // 4. Bassline through resonant 2-pole SVF with anti-click ramp
        var bassOut = 0.0
        if (bassEnv > 0.0005f) {
            bassAttack = (bassAttack + 0.025f).coerceAtMost(1f)
            val env = bassEnv * bassAttack
            val dt = bassCurrentFreq / sampleRate
            bassPhase = (bassPhase + dt) % 1.0
            if (genre == MusicStyle.TECHNO) {
                val raw = polyBlepSaw(bassPhase, dt) * 0.65 + polyBlepPulse(bassPhase, dt, 0.38) * 0.40
                val lfo = 0.5 + 0.5 * sin(globalSample * 0.000085)
                val cutoff = (0.04 + 0.24 * env * (0.55 + 0.45 * lfo)).coerceIn(0.03, 0.54)
                val q = 0.48
                val hp = raw - bassSvfLow - q * bassSvfBand
                bassSvfBand += cutoff * hp
                bassSvfLow += cutoff * bassSvfBand
                bassOut = bassSvfLow * env * 0.35
            } else {
                val sub = sin(2.0 * PI * bassPhase)
                val harmonic = sin(4.0 * PI * bassPhase) * 0.24 + sin(6.0 * PI * bassPhase) * 0.08
                bassOut = tanh((sub + harmonic) * 1.28) * env * 0.40
            }
            bassEnv *= if (genre == MusicStyle.TECHNO) 0.99940f else 0.99970f
        }

        // 5. 5-Voice Stereo Supersaw / Glide Lead with resonant SVF & attack micro-ramp
        var leadL = 0.0
        var leadR = 0.0
        if (leadEnv > 0.0005f) {
            leadAttack = (leadAttack + 0.018f).coerceAtMost(1f)
            val env = leadEnv * leadAttack
            val vibrato = if (genre == MusicStyle.HIP_HOP) 1.0 + 0.004 * sin(globalSample * 0.00070) else 1.0
            val baseF = leadCurrentFreq * vibrato
            val dtC = baseF / sampleRate
            val dtL1 = (baseF * 0.994) / sampleRate
            val dtL2 = (baseF * 0.986) / sampleRate
            val dtR1 = (baseF * 1.006) / sampleRate
            val dtR2 = (baseF * 1.014) / sampleRate
            leadPhaseC = (leadPhaseC + dtC) % 1.0
            leadPhaseL1 = (leadPhaseL1 + dtL1) % 1.0
            leadPhaseL2 = (leadPhaseL2 + dtL2) % 1.0
            leadPhaseR1 = (leadPhaseR1 + dtR1) % 1.0
            leadPhaseR2 = (leadPhaseR2 + dtR2) % 1.0

            if (genre == MusicStyle.TECHNO) {
                val sawC = polyBlepSaw(leadPhaseC, dtC)
                val rawL = polyBlepSaw(leadPhaseL1, dtL1) * 0.44 +
                    polyBlepSaw(leadPhaseL2, dtL2) * 0.32 +
                    sawC * 0.42
                val rawR = polyBlepSaw(leadPhaseR1, dtR1) * 0.44 +
                    polyBlepSaw(leadPhaseR2, dtR2) * 0.32 +
                    sawC * 0.42
                val sweep = 0.5 + 0.5 * sin(globalSample * 0.00005)
                val fCutoff = (0.07 + 0.32 * env + 0.14 * sweep).coerceIn(0.05, 0.72)
                val q = 0.56

                val hpL = rawL - leadSvfLowL - q * leadSvfBandL
                leadSvfBandL += fCutoff * hpL
                leadSvfLowL += fCutoff * leadSvfBandL

                val hpR = rawR - leadSvfLowR - q * leadSvfBandR
                leadSvfBandR += fCutoff * hpR
                leadSvfLowR += fCutoff * leadSvfBandR

                leadL = leadSvfLowL * env * 0.24
                leadR = leadSvfLowR * env * 0.24
            } else {
                val triL = 1.0 - 4.0 * abs(leadPhaseL1 - 0.5)
                val triR = 1.0 - 4.0 * abs(leadPhaseR1 - 0.5)
                val sineC = sin(2.0 * PI * leadPhaseC)
                leadL = (triL * 0.32 + sineC * 0.68) * env * 0.24
                leadR = (triR * 0.32 + sineC * 0.68) * env * 0.24
            }
            leadEnv *= if (genre == MusicStyle.TECHNO) 0.99946f else 0.99965f
        }

        // 6. Warm 4-voice FM Electric Piano / Pad Chords with stereo chorus & micro-ramp
        var chordL = 0.0
        var chordR = 0.0
        if (chordEnv > 0.0005f) {
            chordAttack = (chordAttack + 0.012f).coerceAtMost(1f)
            val env = chordEnv * chordAttack
            val chorus = 0.0018 * sin(globalSample * 0.00018)
            chordPhase1 = (chordPhase1 + chordFreq1 / sampleRate) % 1.0
            chordPhase2 = (chordPhase2 + chordFreq2 * (1.0 + chorus) / sampleRate) % 1.0
            chordPhase3 = (chordPhase3 + chordFreq3 * (1.0 - chorus) / sampleRate) % 1.0
            chordPhase4 = (chordPhase4 + chordFreq4 / sampleRate) % 1.0

            val fmIdx = 0.48 * env * env
            val c1 = sin(2.0 * PI * chordPhase1 + fmIdx * sin(4.0 * PI * chordPhase1))
            val c2 = sin(2.0 * PI * chordPhase2 + fmIdx * sin(4.0 * PI * chordPhase2))
            val c3 = sin(2.0 * PI * chordPhase3 + fmIdx * sin(4.0 * PI * chordPhase3))
            val c4 = sin(2.0 * PI * chordPhase4)

            chordL = (c1 * 0.32 + c2 * 0.30 + c3 * 0.20 + c4 * 0.26) * env * 0.24
            chordR = (c1 * 0.32 + c2 * 0.20 + c3 * 0.30 + c4 * 0.26) * env * 0.24
            chordEnv *= 0.99972f
        }

        // 7. Boss & Climax Counter-Arp
        var arpL = 0.0
        var arpR = 0.0
        if (arpEnv > 0.0005f) {
            val dtA = arpFreq / sampleRate
            arpPhase = (arpPhase + dtA) % 1.0
            val osc = polyBlepPulse(arpPhase, dtA, 0.25) * arpEnv * 0.12
            val pan = 0.5 + 0.35 * sin(globalSample * 0.00038)
            arpL = osc * pan
            arpR = osc * (1.0 - pan)
            arpEnv *= 0.99926f
        }

        // 8. Stereo Ping-Pong Delay on Leads, Chords & Arp
        val drySpaceL = leadL + chordL + arpL
        val drySpaceR = leadR + chordR + arpR
        val tapL = delayBufL[delayIdxL]
        val tapR = delayBufR[delayIdxR]
        delayDampL += 0.33 * (tapL - delayDampL)
        delayDampR += 0.33 * (tapR - delayDampR)
        delayBufL[delayIdxL] = drySpaceL + delayDampR * 0.38
        delayBufR[delayIdxR] = drySpaceR + delayDampL * 0.38
        delayIdxL = (delayIdxL + 1) % delayLenL
        delayIdxR = (delayIdxR + 1) % delayLenR

        // Gentle sidechain pump on chords & delay when kick hits
        val duck = (1.0 - kickEnv * 0.42).coerceIn(0.55, 1.0)
        val spaceL = (chordL + tapL * 0.40) * duck + leadL + arpL
        val spaceR = (chordR + tapR * 0.40) * duck + leadR + arpR

        val centerDrums = kickOut * 0.44 + snareOut * 0.28 + bassOut
        val rawMixL = centerDrums + hatOut * 0.16 + snareOut * 0.05 + spaceL
        val rawMixR = centerDrums + hatOut * 0.14 - snareOut * 0.04 + spaceR

        // 9. Master 1-pole DC blocker (~10 Hz) + gentle RMS bus leveling + analog tanh limiter
        val hpL = rawMixL - dcPrevInL + 0.9985 * dcOutL
        dcPrevInL = rawMixL
        dcOutL = hpL

        val hpR = rawMixR - dcPrevInR + 0.9985 * dcOutR
        dcPrevInR = rawMixR
        dcOutR = hpR

        val energy = (hpL * hpL + hpR * hpR) * 0.5
        rmsEnergy += 0.0008 * (energy - rmsEnergy)
        val busGain = (0.94 / (1.0 + rmsEnergy * 0.45)).coerceIn(0.76, 0.96)

        val mixL = tanh(hpL * busGain)
        val mixR = tanh(hpR * busGain)

        out[outIdx] = (mixL * Short.MAX_VALUE)
            .toInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            .toShort()
        out[outIdx + 1] = (mixR * Short.MAX_VALUE)
            .toInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            .toShort()
    }
}

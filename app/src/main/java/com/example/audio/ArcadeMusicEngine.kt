package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import com.example.game.model.SoundSettings
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

enum class MusicStyle(val id: String, val label: String) {
    MIX("MIX", "MIX"),
    TECHNO("TECHNO", "TECHNO"),
    HIP_HOP("HIP_HOP", "HIP-HOP"),
    TYRIAN_FM("TYRIAN_FM", "TYRIAN FM"),
    OFF("OFF", "OFF");

    companion object {
        fun fromId(id: String): MusicStyle = entries.firstOrNull { it.id == id } ?: MIX
        fun next(current: MusicStyle): MusicStyle = entries[(current.ordinal + 1) % entries.size]
    }
}

enum class DrumPatternKind {
    FOUR_ON_FLOOR,
    BOOM_BAP,
    BREAKBEAT,
    EURO_DRIVE,
    HALF_TIME_PHONK,
    INDUSTRIAL_STOMP,
    FUNK_SHUFFLE,
    THRASH_ROCK,
    HOUSE_PUMP,
    PSY_GALLOP,
    LIQUID_DNB,
}

enum class BassVoiceKind {
    ACID_SAW,
    SUB_808,
    SYNTHWAVE_ARP,
    REESE_GRIT,
    OCTAVE_PUMP,
    FM_SLAP,
    PSY_ROLLING,
}

enum class LeadVoiceKind {
    SUPERSAW,
    WARM_GLIDE,
    CHIP_PULSE,
    FM_BRASS,
    PLUCK_BELL,
}

enum class MusicTrack(
    val id: String,
    val title: String,
    val baseBpm: Double,
    val bossBpmBoost: Double,
    val drumKind: DrumPatternKind,
    val bassKind: BassVoiceKind,
    val leadKind: LeadVoiceKind,
    val chordRootsHz: DoubleArray,
    val minorMask: Int, // bitmask for bars 0..7 (1 = minor3, 0 = major3)
    val scaleSemitones: IntArray,
    val isHeavyGroove: Boolean,
    val isBossTheme: Boolean = false,
    val isDarkSuspense: Boolean = false,
    val isTyrianStyle: Boolean = false,
) {
    NEON_TECHNO(
        id = "neon_techno",
        title = "NEON TECHNO",
        baseBpm = 138.0,
        bossBpmBoost = 7.0,
        drumKind = DrumPatternKind.FOUR_ON_FLOOR,
        bassKind = BassVoiceKind.ACID_SAW,
        leadKind = LeadVoiceKind.SUPERSAW,
        chordRootsHz = doubleArrayOf(55.0, 43.65, 49.0, 41.20, 55.0, 43.65, 36.71, 41.20),
        minorMask = 0b01011001,
        scaleSemitones = intArrayOf(0, 3, 7, 12, 10, 7),
        isHeavyGroove = false,
    ),
    SKYLINE_HIP_HOP(
        id = "skyline_hip_hop",
        title = "SKYLINE 808",
        baseBpm = 92.0,
        bossBpmBoost = 6.0,
        drumKind = DrumPatternKind.BOOM_BAP,
        bassKind = BassVoiceKind.SUB_808,
        leadKind = LeadVoiceKind.WARM_GLIDE,
        chordRootsHz = doubleArrayOf(49.0, 43.65, 38.89, 36.71, 49.0, 58.27, 32.70, 36.71),
        minorMask = 0b11011011,
        scaleSemitones = intArrayOf(0, 3, 5, 7, 10, 12),
        isHeavyGroove = true,
    ),
    AFTERBURNER_SYNTHWAVE(
        id = "afterburner_synthwave",
        title = "AFTERBURNER 84",
        baseBpm = 124.0,
        bossBpmBoost = 8.0,
        drumKind = DrumPatternKind.FOUR_ON_FLOOR,
        bassKind = BassVoiceKind.SYNTHWAVE_ARP,
        leadKind = LeadVoiceKind.FM_BRASS,
        chordRootsHz = doubleArrayOf(41.20, 32.70, 36.71, 49.0, 41.20, 32.70, 55.0, 61.74),
        minorMask = 0b01010001,
        scaleSemitones = intArrayOf(0, 2, 7, 11, 12, 7),
        isHeavyGroove = false,
    ),
    CYBER_BREAKBEAT(
        id = "cyber_breakbeat",
        title = "CYBER BREAKBEAT",
        baseBpm = 134.0,
        bossBpmBoost = 9.0,
        drumKind = DrumPatternKind.BREAKBEAT,
        bassKind = BassVoiceKind.REESE_GRIT,
        leadKind = LeadVoiceKind.SUPERSAW,
        chordRootsHz = doubleArrayOf(43.65, 34.65, 38.89, 32.70, 43.65, 58.27, 38.89, 65.41),
        minorMask = 0b10011001,
        scaleSemitones = intArrayOf(0, 3, 7, 10, 14, 12),
        isHeavyGroove = true,
    ),
    VALKYRIE_EUROBEAT(
        id = "valkyrie_eurobeat",
        title = "VALKYRIE EUROBEAT",
        baseBpm = 152.0,
        bossBpmBoost = 8.0,
        drumKind = DrumPatternKind.EURO_DRIVE,
        bassKind = BassVoiceKind.OCTAVE_PUMP,
        leadKind = LeadVoiceKind.FM_BRASS,
        chordRootsHz = doubleArrayOf(36.71, 58.27, 65.41, 55.0, 36.71, 49.0, 65.41, 55.0),
        minorMask = 0b00110001,
        scaleSemitones = intArrayOf(0, 5, 7, 12, 15, 12),
        isHeavyGroove = false,
    ),
    PHANTOM_PHONK_TRAP(
        id = "phantom_phonk",
        title = "PHANTOM PHONK",
        baseBpm = 140.0,
        bossBpmBoost = 6.0,
        drumKind = DrumPatternKind.HALF_TIME_PHONK,
        bassKind = BassVoiceKind.SUB_808,
        leadKind = LeadVoiceKind.PLUCK_BELL,
        chordRootsHz = doubleArrayOf(34.65, 55.0, 61.74, 51.91, 34.65, 43.65, 49.0, 51.91),
        minorMask = 0b10011001,
        scaleSemitones = intArrayOf(0, 1, 5, 7, 8, 12),
        isHeavyGroove = true,
    ),
    CRIMSON_INDUSTRIAL(
        id = "crimson_industrial",
        title = "CRIMSON TITANIUM",
        baseBpm = 130.0,
        bossBpmBoost = 10.0,
        drumKind = DrumPatternKind.INDUSTRIAL_STOMP,
        bassKind = BassVoiceKind.REESE_GRIT,
        leadKind = LeadVoiceKind.CHIP_PULSE,
        chordRootsHz = doubleArrayOf(46.25, 36.71, 41.20, 34.65, 46.25, 49.0, 41.20, 34.65),
        minorMask = 0b10010001,
        scaleSemitones = intArrayOf(0, 1, 7, 10, 12, 6),
        isHeavyGroove = false,
    ),
    NEON_CHILL_DRIFT(
        id = "neon_chill_drift",
        title = "STRATOSPHERE FUNK",
        baseBpm = 104.0,
        bossBpmBoost = 8.0,
        drumKind = DrumPatternKind.FUNK_SHUFFLE,
        bassKind = BassVoiceKind.FM_SLAP,
        leadKind = LeadVoiceKind.WARM_GLIDE,
        chordRootsHz = doubleArrayOf(61.74, 49.0, 41.20, 46.25, 61.74, 49.0, 55.0, 46.25),
        minorMask = 0b01011001,
        scaleSemitones = intArrayOf(0, 3, 7, 11, 14, 10),
        isHeavyGroove = true,
    ),
    THUNDER_ARCADE_ROCK(
        id = "thunder_arcade_rock",
        title = "THUNDER OVERDRIVE",
        baseBpm = 144.0,
        bossBpmBoost = 8.0,
        drumKind = DrumPatternKind.THRASH_ROCK,
        bassKind = BassVoiceKind.OCTAVE_PUMP,
        leadKind = LeadVoiceKind.CHIP_PULSE,
        chordRootsHz = doubleArrayOf(41.20, 32.70, 36.71, 61.74, 49.0, 55.0, 36.71, 61.74),
        minorMask = 0b10001001,
        scaleSemitones = intArrayOf(0, 3, 5, 7, 10, 12),
        isHeavyGroove = false,
    ),
    SOLAR_HOUSE_GROOVE(
        id = "solar_house_groove",
        title = "SOLAR DISCO JET",
        baseBpm = 126.0,
        bossBpmBoost = 7.0,
        drumKind = DrumPatternKind.HOUSE_PUMP,
        bassKind = BassVoiceKind.FM_SLAP,
        leadKind = LeadVoiceKind.PLUCK_BELL,
        chordRootsHz = doubleArrayOf(32.70, 51.91, 43.65, 49.0, 32.70, 58.27, 43.65, 49.0),
        minorMask = 0b01010101,
        scaleSemitones = intArrayOf(0, 3, 7, 10, 12, 15),
        isHeavyGroove = true,
    ),
    ORBITAL_PSYTRANCE(
        id = "orbital_psytrance",
        title = "ORBITAL HYPERDRIVE",
        baseBpm = 142.0,
        bossBpmBoost = 6.0,
        drumKind = DrumPatternKind.PSY_GALLOP,
        bassKind = BassVoiceKind.PSY_ROLLING,
        leadKind = LeadVoiceKind.SUPERSAW,
        chordRootsHz = doubleArrayOf(55.0, 49.0, 43.65, 41.20, 55.0, 58.27, 49.0, 41.20),
        minorMask = 0b00011001,
        scaleSemitones = intArrayOf(0, 1, 4, 7, 8, 12),
        isHeavyGroove = false,
    ),
    APEX_LIQUID_DNB(
        id = "apex_liquid_dnb",
        title = "APEX LIQUID DNB",
        baseBpm = 170.0,
        bossBpmBoost = 6.0,
        drumKind = DrumPatternKind.LIQUID_DNB,
        bassKind = BassVoiceKind.SUB_808,
        leadKind = LeadVoiceKind.WARM_GLIDE,
        chordRootsHz = doubleArrayOf(46.25, 36.71, 61.74, 34.65, 46.25, 36.71, 49.0, 55.0),
        minorMask = 0b11011001,
        scaleSemitones = intArrayOf(0, 3, 7, 9, 12, 14),
        isHeavyGroove = true,
    ),

    // --- 10 NEW DISTINCT REGULAR SOUNDTRACKS (22 TOTAL) ---
    SOLAR_TRANCE(
        id = "solar_trance",
        title = "SOLAR TRANCE",
        baseBpm = 136.0,
        bossBpmBoost = 8.0,
        drumKind = DrumPatternKind.PSY_GALLOP,
        bassKind = BassVoiceKind.SYNTHWAVE_ARP,
        leadKind = LeadVoiceKind.SUPERSAW,
        chordRootsHz = doubleArrayOf(49.0, 41.20, 43.65, 55.0, 49.0, 58.27, 43.65, 41.20),
        minorMask = 0b01010110,
        scaleSemitones = intArrayOf(0, 2, 5, 7, 10, 12),
        isHeavyGroove = false,
    ),
    JUNGLE_PROTOCOL(
        id = "jungle_protocol",
        title = "JUNGLE PROTOCOL",
        baseBpm = 166.0,
        bossBpmBoost = 6.0,
        drumKind = DrumPatternKind.LIQUID_DNB,
        bassKind = BassVoiceKind.REESE_GRIT,
        leadKind = LeadVoiceKind.CHIP_PULSE,
        chordRootsHz = doubleArrayOf(38.89, 43.65, 51.91, 34.65, 38.89, 46.25, 43.65, 36.71),
        minorMask = 0b10110110,
        scaleSemitones = intArrayOf(0, 3, 6, 7, 10, 12),
        isHeavyGroove = true,
    ),
    DESERT_PHASER(
        id = "desert_phaser",
        title = "DESERT PHASER",
        baseBpm = 118.0,
        bossBpmBoost = 9.0,
        drumKind = DrumPatternKind.FUNK_SHUFFLE,
        bassKind = BassVoiceKind.ACID_SAW,
        leadKind = LeadVoiceKind.PLUCK_BELL,
        chordRootsHz = doubleArrayOf(41.20, 43.65, 55.0, 49.0, 41.20, 43.65, 36.71, 49.0),
        minorMask = 0b11011001,
        scaleSemitones = intArrayOf(0, 1, 4, 5, 7, 8),
        isHeavyGroove = true,
    ),
    CHROME_VANGUARD(
        id = "chrome_vanguard",
        title = "CHROME VANGUARD",
        baseBpm = 128.0,
        bossBpmBoost = 8.0,
        drumKind = DrumPatternKind.FOUR_ON_FLOOR,
        bassKind = BassVoiceKind.OCTAVE_PUMP,
        leadKind = LeadVoiceKind.FM_BRASS,
        chordRootsHz = doubleArrayOf(55.0, 49.0, 43.65, 36.71, 55.0, 61.74, 49.0, 43.65),
        minorMask = 0b00101001,
        scaleSemitones = intArrayOf(0, 2, 4, 7, 9, 12),
        isHeavyGroove = false,
    ),
    MIDNIGHT_DRIFT_88(
        id = "midnight_drift_88",
        title = "MIDNIGHT DRIFT 88",
        baseBpm = 96.0,
        bossBpmBoost = 7.0,
        drumKind = DrumPatternKind.BOOM_BAP,
        bassKind = BassVoiceKind.SUB_808,
        leadKind = LeadVoiceKind.WARM_GLIDE,
        chordRootsHz = doubleArrayOf(36.71, 43.65, 41.20, 32.70, 36.71, 49.0, 43.65, 38.89),
        minorMask = 0b11101101,
        scaleSemitones = intArrayOf(0, 3, 5, 7, 10, 14),
        isHeavyGroove = true,
    ),
    SUPERSONIC_HARDSTYLE(
        id = "supersonic_hardstyle",
        title = "SUPERSONIC HARD",
        baseBpm = 150.0,
        bossBpmBoost = 9.0,
        drumKind = DrumPatternKind.INDUSTRIAL_STOMP,
        bassKind = BassVoiceKind.PSY_ROLLING,
        leadKind = LeadVoiceKind.SUPERSAW,
        chordRootsHz = doubleArrayOf(46.25, 36.71, 41.20, 55.0, 46.25, 36.71, 49.0, 41.20),
        minorMask = 0b10101011,
        scaleSemitones = intArrayOf(0, 3, 7, 8, 12, 15),
        isHeavyGroove = false,
    ),
    NEON_DISCO_DRIVE(
        id = "neon_disco_drive",
        title = "NEON DISCO DRIVE",
        baseBpm = 122.0,
        bossBpmBoost = 8.0,
        drumKind = DrumPatternKind.HOUSE_PUMP,
        bassKind = BassVoiceKind.FM_SLAP,
        leadKind = LeadVoiceKind.WARM_GLIDE,
        chordRootsHz = doubleArrayOf(43.65, 49.0, 55.0, 36.71, 43.65, 58.27, 49.0, 36.71),
        minorMask = 0b01001100,
        scaleSemitones = intArrayOf(0, 4, 7, 11, 14, 12),
        isHeavyGroove = true,
    ),
    PLASMA_BREAKS(
        id = "plasma_breaks",
        title = "PLASMA BREAKS",
        baseBpm = 132.0,
        bossBpmBoost = 9.0,
        drumKind = DrumPatternKind.BREAKBEAT,
        bassKind = BassVoiceKind.ACID_SAW,
        leadKind = LeadVoiceKind.PLUCK_BELL,
        chordRootsHz = doubleArrayOf(51.91, 41.20, 38.89, 46.25, 51.91, 43.65, 38.89, 49.0),
        minorMask = 0b10010110,
        scaleSemitones = intArrayOf(0, 3, 7, 10, 12, 13),
        isHeavyGroove = true,
    ),
    HYPER_ROCK_STORM(
        id = "hyper_rock_storm",
        title = "HYPER ROCK STORM",
        baseBpm = 148.0,
        bossBpmBoost = 8.0,
        drumKind = DrumPatternKind.THRASH_ROCK,
        bassKind = BassVoiceKind.REESE_GRIT,
        leadKind = LeadVoiceKind.FM_BRASS,
        chordRootsHz = doubleArrayOf(41.20, 36.71, 43.65, 49.0, 41.20, 32.70, 43.65, 55.0),
        minorMask = 0b10111001,
        scaleSemitones = intArrayOf(0, 3, 5, 6, 7, 10),
        isHeavyGroove = false,
    ),
    STARDUST_EUROCORE(
        id = "stardust_eurocore",
        title = "STARDUST EUROCORE",
        baseBpm = 160.0,
        bossBpmBoost = 7.0,
        drumKind = DrumPatternKind.EURO_DRIVE,
        bassKind = BassVoiceKind.OCTAVE_PUMP,
        leadKind = LeadVoiceKind.CHIP_PULSE,
        chordRootsHz = doubleArrayOf(61.74, 55.0, 49.0, 41.20, 61.74, 49.0, 43.65, 55.0),
        minorMask = 0b00010011,
        scaleSemitones = intArrayOf(0, 2, 7, 11, 12, 16),
        isHeavyGroove = false,
    ),

    // --- 6 UNIQUE DARK, SUSPENSEFUL BOSS THEME SONGS ---
    BOSS_DARK_DREADNOUGHT(
        id = "boss_dark_dreadnought",
        title = "IRON DREAD REQUIEM",
        baseBpm = 108.0,
        bossBpmBoost = 4.0,
        drumKind = DrumPatternKind.INDUSTRIAL_STOMP,
        bassKind = BassVoiceKind.SUB_808,
        leadKind = LeadVoiceKind.FM_BRASS,
        chordRootsHz = doubleArrayOf(36.71, 38.89, 34.65, 36.71, 32.70, 38.89, 34.65, 31.78),
        minorMask = 0b11111111,
        scaleSemitones = intArrayOf(0, 1, 3, 6, 7, 8),
        isHeavyGroove = true,
        isBossTheme = true,
        isDarkSuspense = true,
    ),
    BOSS_ABYSSAL_CHOIR(
        id = "boss_abyssal_choir",
        title = "ABYSSAL VEIL",
        baseBpm = 96.0,
        bossBpmBoost = 4.0,
        drumKind = DrumPatternKind.BOOM_BAP,
        bassKind = BassVoiceKind.REESE_GRIT,
        leadKind = LeadVoiceKind.WARM_GLIDE,
        chordRootsHz = doubleArrayOf(32.70, 34.65, 31.78, 30.87, 32.70, 38.89, 34.65, 31.78),
        minorMask = 0b11111111,
        scaleSemitones = intArrayOf(0, 1, 4, 6, 7, 11),
        isHeavyGroove = true,
        isBossTheme = true,
        isDarkSuspense = true,
    ),
    BOSS_ECLIPSE_DOOM(
        id = "boss_eclipse_doom",
        title = "ECLIPSE PROTOCOL",
        baseBpm = 116.0,
        bossBpmBoost = 6.0,
        drumKind = DrumPatternKind.HALF_TIME_PHONK,
        bassKind = BassVoiceKind.REESE_GRIT,
        leadKind = LeadVoiceKind.FM_BRASS,
        chordRootsHz = doubleArrayOf(34.65, 36.71, 32.70, 31.78, 34.65, 41.20, 36.71, 32.70),
        minorMask = 0b11111111,
        scaleSemitones = intArrayOf(0, 1, 3, 6, 7, 10),
        isHeavyGroove = true,
        isBossTheme = true,
        isDarkSuspense = true,
    ),
    BOSS_VOID_REQUIEM(
        id = "boss_void_requiem",
        title = "VOID MONOLITH",
        baseBpm = 126.0,
        bossBpmBoost = 6.0,
        drumKind = DrumPatternKind.BREAKBEAT,
        bassKind = BassVoiceKind.SUB_808,
        leadKind = LeadVoiceKind.PLUCK_BELL,
        chordRootsHz = doubleArrayOf(31.78, 34.65, 30.87, 33.68, 31.78, 36.71, 30.87, 34.65),
        minorMask = 0b11111111,
        scaleSemitones = intArrayOf(0, 1, 3, 5, 6, 10),
        isHeavyGroove = true,
        isBossTheme = true,
        isDarkSuspense = true,
    ),
    BOSS_IRON_CATACLYSM(
        id = "boss_iron_cataclysm",
        title = "CATACLYSM ENGINE",
        baseBpm = 102.0,
        bossBpmBoost = 5.0,
        drumKind = DrumPatternKind.INDUSTRIAL_STOMP,
        bassKind = BassVoiceKind.ACID_SAW,
        leadKind = LeadVoiceKind.CHIP_PULSE,
        chordRootsHz = doubleArrayOf(38.89, 34.65, 32.70, 36.71, 38.89, 31.78, 34.65, 32.70),
        minorMask = 0b11111111,
        scaleSemitones = intArrayOf(0, 2, 3, 6, 7, 9),
        isHeavyGroove = false,
        isBossTheme = true,
        isDarkSuspense = true,
    ),
    BOSS_CHRONO_HORROR(
        id = "boss_chrono_horror",
        title = "CHRONO ECLIPSE",
        baseBpm = 138.0,
        bossBpmBoost = 6.0,
        drumKind = DrumPatternKind.PSY_GALLOP,
        bassKind = BassVoiceKind.PSY_ROLLING,
        leadKind = LeadVoiceKind.FM_BRASS,
        chordRootsHz = doubleArrayOf(41.20, 43.65, 38.89, 36.71, 41.20, 46.25, 38.89, 34.65),
        minorMask = 0b11111111,
        scaleSemitones = intArrayOf(0, 1, 3, 6, 8, 11),
        isHeavyGroove = false,
        isBossTheme = true,
        isDarkSuspense = true,
    ),
    TYRIAN_ASTEROID_RUN(
        id = "tyrian_asteroid_run",
        title = "ASTEROID OPL3",
        baseBpm = 148.0,
        bossBpmBoost = 10.0,
        drumKind = DrumPatternKind.EURO_DRIVE,
        bassKind = BassVoiceKind.FM_SLAP,
        leadKind = LeadVoiceKind.FM_BRASS,
        chordRootsHz = doubleArrayOf(55.0, 49.0, 43.65, 41.20, 55.0, 65.41, 49.0, 41.20),
        minorMask = 0b01011001,
        scaleSemitones = intArrayOf(0, 3, 5, 7, 10, 12, 15, 12),
        isHeavyGroove = false,
        isTyrianStyle = true,
    ),
    TYRIAN_CRYSTAL_SECTOR(
        id = "tyrian_crystal_sector",
        title = "CRYSTAL SECTOR FM",
        baseBpm = 136.0,
        bossBpmBoost = 9.0,
        drumKind = DrumPatternKind.THRASH_ROCK,
        bassKind = BassVoiceKind.SYNTHWAVE_ARP,
        leadKind = LeadVoiceKind.PLUCK_BELL,
        chordRootsHz = doubleArrayOf(41.20, 49.0, 36.71, 43.65, 41.20, 55.0, 49.0, 32.70),
        minorMask = 0b10101101,
        scaleSemitones = intArrayOf(0, 2, 3, 7, 9, 12, 14, 10),
        isHeavyGroove = false,
        isTyrianStyle = true,
    ),
    TYRIAN_GYRO_FACTORY(
        id = "tyrian_gyro_factory",
        title = "GYRO FACTORY 2K",
        baseBpm = 156.0,
        bossBpmBoost = 11.0,
        drumKind = DrumPatternKind.INDUSTRIAL_STOMP,
        bassKind = BassVoiceKind.PSY_ROLLING,
        leadKind = LeadVoiceKind.CHIP_PULSE,
        chordRootsHz = doubleArrayOf(36.71, 43.65, 38.89, 32.70, 36.71, 49.0, 43.65, 55.0),
        minorMask = 0b11011011,
        scaleSemitones = intArrayOf(0, 3, 6, 7, 10, 12, 15, 10),
        isHeavyGroove = true,
        isTyrianStyle = true,
    ),
    TYRIAN_STELLAR_CRUSADE(
        id = "tyrian_stellar_crusade",
        title = "STELLAR CRUSADE FM",
        baseBpm = 142.0,
        bossBpmBoost = 8.0,
        drumKind = DrumPatternKind.BREAKBEAT,
        bassKind = BassVoiceKind.FM_SLAP,
        leadKind = LeadVoiceKind.FM_BRASS,
        chordRootsHz = doubleArrayOf(49.0, 36.71, 43.65, 55.0, 49.0, 58.27, 43.65, 41.20),
        minorMask = 0b01101001,
        scaleSemitones = intArrayOf(0, 2, 5, 7, 10, 12, 14, 17),
        isHeavyGroove = false,
        isTyrianStyle = true,
    );

    companion object {
        val regularTracks: List<MusicTrack> = entries.filter { !it.isBossTheme }
        val darkBossTracks: List<MusicTrack> = entries.filter { it.isBossTheme && it.isDarkSuspense }
        val tyrianTracks: List<MusicTrack> = entries.filter { it.isTyrianStyle && !it.isBossTheme }

        private val darkThemedBossNames = setOf(
            "OMEGA SERAPHIM",
            "ECLIPSE OVERLORD",
            "ECLIPSE JUGGERNAUT",
            "VOID SOVEREIGN",
            "CHRONO SERAPH",
            "PHANTOM STALKER",
            "OBSIDIAN BASTION",
            "ABYSSAL HYDRA APEX",
            "INFERNO AEGIS",
            "CRIMSON VALKYRIE X",
            "SOLAR TYRANT",
            "VERDANT LEVIATHAN",
            "SAHARA MONOLITH",
            "TITAN BEHEMOTH",
            "BASTION OVERLORD",
            "EMERALD TEMPEST",
            "DELTA HYDRA",
            "SPHINX MONOLITH",
        )

        fun trackForStage(stageNumber: Int, campaignNumber: Int = 1): MusicTrack {
            val pool = regularTracks
            val idx = ((stageNumber - 1).coerceAtLeast(0) + (campaignNumber - 1) * 7) % pool.size
            return pool[idx]
        }

        fun darkBossThemeFor(
            bossName: String?,
            isRareOrSecret: Boolean,
            stageNumber: Int,
        ): MusicTrack? {
            val isTenth = stageNumber >= 10 && stageNumber % 10 == 0
            val upper = bossName?.uppercase()?.trim()
            val shouldUseDarkTheme = isRareOrSecret || isTenth || (upper != null && upper in darkThemedBossNames)
            if (!shouldUseDarkTheme) return null
            val hash = ((upper?.hashCode() ?: 0) and 0x7FFFFFFF) + stageNumber
            return darkBossTracks[hash % darkBossTracks.size]
        }
    }
}

/**
 * Studio-grade HQ Procedural Music & Random Remix Synthesizer.
 *
 * Features:
 * - 26 distinct multi-genre regular tracks (incl. 4 Tyrian 2000 DOS OPL3 FM tracks) + 6 dark suspenseful boss themes
 * - Live Random Remix Engine: mutates drum grooves, bass voices, lead timbres, arp density,
 *   octave shifts, filter resonance, and key modulations dynamically across sections
 * - 432 kHz (9x) oversampled nonlinear oscillator & saturation DSP decimated to native 48 kHz PCM
 * - 432 Hz concert pitch reference tuning (A4 = 432.0 Hz)
 * - Schroeder stereo hall reverb + ping-pong delay + kick sidechain + DC blocker + TPDF dither
 */
class ArcadeMusicEngine {

    companion object {
        const val OUTPUT_SAMPLE_RATE_HZ = 48_000
        const val DSP_OVERSAMPLE_FACTOR = 9
        const val DSP_OVERSAMPLE_RATE_HZ = OUTPUT_SAMPLE_RATE_HZ * DSP_OVERSAMPLE_FACTOR // 432,000 Hz
        const val CONCERT_PITCH_HZ = 432.0
        const val CONCERT_PITCH_RATIO = CONCERT_PITCH_HZ / 440.0
    }

    @Volatile
    var style: MusicStyle = MusicStyle.MIX
        set(value) {
            field = value
            if (value != MusicStyle.OFF) {
                rollRemixProfile(forceTrackSwitch = (value == MusicStyle.MIX || value == MusicStyle.TYRIAN_FM))
            }
            updatePlaybackState()
        }

    @Volatile
    var isMuted: Boolean = false
        set(value) {
            field = value
            updatePlaybackState()
        }

    @Volatile
    var soundSettings: SoundSettings = SoundSettings()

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
    var isRandomRemixEnabled: Boolean = true

    @Volatile
    var currentTrack: MusicTrack = MusicTrack.NEON_TECHNO
        private set

    @Volatile
    var remixGeneration: Int = 0
        private set

    @Volatile
    var remixLabel: String = "ORIGINAL MIX"
        private set

    private var lockedTrack: MusicTrack? = null
    private var preBossTrack: MusicTrack? = null
    private var lastSyncedStage: Int = -1
    private var lastSyncedCampaign: Int = -1
    private var lastSyncedBossActive: Boolean = false
    private var lastSyncedBossName: String? = null

    @Volatile
    private var running = true

    @Volatile
    private var shouldPlay = true

    private val sampleRate = OUTPUT_SAMPLE_RATE_HZ
    private val dspRate = DSP_OVERSAMPLE_RATE_HZ.toDouble()
    private val chunkSamples = 1024
    private var workerThread: Thread? = null
    private val wakeLock = ReentrantLock()
    private val wakeCondition = wakeLock.newCondition()

    private val remixRng = Random(System.nanoTime())
    private val ditherRng = Random(432_999)

    // Dynamic random remix state (mutated every 8-bar section or on demand)
    @Volatile private var activeDrumVariant = 0 // 0=Track Native, 1=Hyper Hats, 2=Break/Half, 3=Club Pump
    @Volatile private var activeBassKind = BassVoiceKind.ACID_SAW
    @Volatile private var activeLeadKind = LeadVoiceKind.SUPERSAW
    @Volatile private var activeArpDensity = 1 // 0=sparse, 1=8th, 2=16th shimmer
    @Volatile private var activeOctaveShift = 0 // -1, 0, +1
    @Volatile private var activeBpmScale = 1.0
    @Volatile private var activeRemixSemitones = 0
    @Volatile private var activeFilterQ = 0.56
    @Volatile private var activeDelayMix = 0.38
    @Volatile private var sectionCounter = 0

    // Sequencer state
    private var globalSample = 0L
    private var currentStep = -1
    private var stepSampleCounter = 0

    // Percussion envelopes & phases
    private var kickEnv = 0f
    private var kickPhase = 0.0
    private var kickStartFreq = 165.0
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
    private var arpAttack = 0f

    // Normalized 4-term Blackman-Harris 9-tap FIR kernel for 432 kHz -> 48 kHz anti-aliasing decimation
    private val firWeights: DoubleArray = run {
        val raw = doubleArrayOf(
            0.00006, 0.01095, 0.07368, 0.24149, 0.34764, 0.24149, 0.07368, 0.01095, 0.00006,
        )
        val sum = raw.sum()
        DoubleArray(raw.size) { i -> raw[i] / sum }
    }

    // Stereo ping-pong delay line (~185ms L, ~265ms R at 48000 Hz)
    private val delayLenL = (sampleRate * 185) / 1000
    private val delayLenR = (sampleRate * 265) / 1000
    private val delayBufL = DoubleArray(delayLenL)
    private val delayBufR = DoubleArray(delayLenR)
    private var delayIdxL = 0
    private var delayIdxR = 0
    private var delayDampL = 0.0
    private var delayDampR = 0.0

    // Schroeder Stereo Hall Reverb (4 parallel damped combs + 2 allpass diffusers)
    private val combLens = intArrayOf(1489, 1619, 1787, 1949)
    private val combBufL = Array(4) { DoubleArray(combLens[it]) }
    private val combBufR = Array(4) { DoubleArray(combLens[it] + 23) }
    private val combIdxL = IntArray(4)
    private val combIdxR = IntArray(4)
    private val combDampL = DoubleArray(4)
    private val combDampR = DoubleArray(4)
    private val apBufL = DoubleArray(347)
    private val apBufR = DoubleArray(379)
    private var apIdxL = 0
    private var apIdxR = 0

    // Master DC blocker, high-frequency air exciter & gentle RMS bus glue
    private var dcPrevInL = 0.0
    private var dcOutL = 0.0
    private var dcPrevInR = 0.0
    private var dcOutR = 0.0
    private var airPrevL = 0.0
    private var airPrevR = 0.0
    private var rmsEnergy = 0.12
    private var masterSampleL = 0.0
    private var masterSampleR = 0.0

    // Noise generator
    private var noiseState = 1234567

    init {
        rollRemixProfile(forceTrackSwitch = true)
    }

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

    /**
     * Immediately picks a random track from the 12-track library (respecting active MusicStyle
     * or full 12-track shuffle in MIX mode) and rolls a fresh procedural remix mutation.
     */
    fun triggerRandomRemix(): MusicTrack {
        lockedTrack = null
        rollRemixProfile(forceTrackSwitch = true)
        return currentTrack
    }

    /**
     * Selects a specific track (or null to return to random rotation) and optionally keeps live remix mutations.
     */
    fun selectTrack(track: MusicTrack?, autoRemix: Boolean = false) {
        lockedTrack = track
        if (track != null) {
            currentTrack = track
            if (autoRemix) {
                rollRemixProfile(forceTrackSwitch = false)
            } else {
                activeDrumVariant = 0
                activeBassKind = track.bassKind
                activeLeadKind = track.leadKind
                activeArpDensity = 1
                activeOctaveShift = 0
                activeBpmScale = 1.0
                activeRemixSemitones = 0
                activeFilterQ = 0.56
                activeDelayMix = 0.38
                remixGeneration++
                remixLabel = track.title
            }
        } else {
            rollRemixProfile(forceTrackSwitch = true)
        }
    }

    /**
     * Spreads all 22 regular songs across stages/campaigns and switches to a unique darker,
     * suspenseful theme when fighting designated, rare/secret, or every 10th boss.
     */
    fun syncStageAndBoss(
        stageNumber: Int,
        campaignNumber: Int = 1,
        bossActive: Boolean,
        bossName: String? = null,
        isRareOrSecretBoss: Boolean = false,
    ) {
        currentStage = stageNumber
        isBossActive = bossActive

        if (bossActive && (!lastSyncedBossActive || bossName != lastSyncedBossName)) {
            val darkTheme = MusicTrack.darkBossThemeFor(bossName, isRareOrSecretBoss, stageNumber)
            if (darkTheme != null) {
                if (preBossTrack == null) {
                    preBossTrack = currentTrack
                }
                currentTrack = darkTheme
                activeDrumVariant = 0
                activeBassKind = darkTheme.bassKind
                activeLeadKind = darkTheme.leadKind
                activeArpDensity = 0
                activeOctaveShift = -1
                activeBpmScale = 1.0
                activeRemixSemitones = 0
                activeFilterQ = 0.68
                activeDelayMix = 0.48
                remixLabel = "${darkTheme.title} • DARK BOSS"
                remixGeneration++
            }
        } else if (!bossActive && lastSyncedBossActive) {
            val restore = preBossTrack ?: MusicTrack.trackForStage(stageNumber, campaignNumber)
            preBossTrack = null
            if (lockedTrack == null) {
                currentTrack = restore
                applyStageTrackDefaults(restore)
            }
        } else if (!bossActive && (stageNumber != lastSyncedStage || campaignNumber != lastSyncedCampaign)) {
            if (lockedTrack == null) {
                val stageTrack = MusicTrack.trackForStage(stageNumber, campaignNumber)
                val matchesStyle = when (style) {
                    MusicStyle.TECHNO -> !stageTrack.isHeavyGroove
                    MusicStyle.HIP_HOP -> stageTrack.isHeavyGroove
                    MusicStyle.TYRIAN_FM -> stageTrack.isTyrianStyle
                    MusicStyle.MIX, MusicStyle.OFF -> true
                }
                if (matchesStyle) {
                    currentTrack = stageTrack
                    applyStageTrackDefaults(stageTrack)
                } else {
                    rollRemixProfile(forceTrackSwitch = true)
                }
            }
        }

        lastSyncedStage = stageNumber
        lastSyncedCampaign = campaignNumber
        lastSyncedBossActive = bossActive
        lastSyncedBossName = bossName
    }

    private fun applyStageTrackDefaults(track: MusicTrack) {
        activeDrumVariant = 0
        activeBassKind = track.bassKind
        activeLeadKind = track.leadKind
        activeArpDensity = 1
        activeOctaveShift = 0
        activeBpmScale = 1.0
        activeRemixSemitones = 0
        activeFilterQ = 0.56
        activeDelayMix = 0.38
        remixLabel = track.title
        remixGeneration++
    }

    private fun rollRemixProfile(forceTrackSwitch: Boolean) {
        val basePool = MusicTrack.regularTracks
        val pool: List<MusicTrack> = when (style) {
            MusicStyle.TECHNO -> basePool.filter { !it.isHeavyGroove }
            MusicStyle.HIP_HOP -> basePool.filter { it.isHeavyGroove }
            MusicStyle.TYRIAN_FM -> MusicTrack.tyrianTracks
            MusicStyle.MIX, MusicStyle.OFF -> basePool
        }
        val chosen = if (lockedTrack != null) {
            lockedTrack!!
        } else if (forceTrackSwitch && pool.size > 1) {
            val candidates = pool.filter { it != currentTrack }
            candidates[remixRng.nextInt(candidates.size)]
        } else {
            pool[remixRng.nextInt(pool.size)]
        }
        currentTrack = chosen

        if (isRandomRemixEnabled) {
            activeDrumVariant = remixRng.nextInt(4)
            activeBassKind = if (remixRng.nextFloat() < 0.48f) {
                BassVoiceKind.entries[remixRng.nextInt(BassVoiceKind.entries.size)]
            } else {
                chosen.bassKind
            }
            activeLeadKind = if (remixRng.nextFloat() < 0.52f) {
                LeadVoiceKind.entries[remixRng.nextInt(LeadVoiceKind.entries.size)]
            } else {
                chosen.leadKind
            }
            activeArpDensity = remixRng.nextInt(3)
            activeOctaveShift = when (remixRng.nextInt(5)) {
                0 -> -1
                4 -> 1
                else -> 0
            }
            activeBpmScale = 0.96 + remixRng.nextDouble() * 0.09
            activeRemixSemitones = remixRng.nextInt(-2, 3)
            activeFilterQ = 0.44 + remixRng.nextDouble() * 0.24
            activeDelayMix = 0.30 + remixRng.nextDouble() * 0.16
            val tag = when (activeDrumVariant) {
                1 -> "HYPER REMIX"
                2 -> "BREAK REMIX"
                3 -> "CLUB REMIX"
                else -> "432HZ STUDIO REMIX"
            }
            remixLabel = "${chosen.title} • $tag"
        } else {
            activeDrumVariant = 0
            activeBassKind = chosen.bassKind
            activeLeadKind = chosen.leadKind
            activeArpDensity = 1
            activeOctaveShift = 0
            activeBpmScale = 1.0
            activeRemixSemitones = 0
            activeFilterQ = 0.56
            activeDelayMix = 0.38
            remixLabel = chosen.title
        }
        remixGeneration++
    }

    private fun updatePlaybackState() {
        shouldPlay = running && isAppForeground && !isMuted && style != MusicStyle.OFF
        wakeLock.withLock {
            wakeCondition.signalAll()
        }
    }

    private fun stageTransposeFactor(): Double {
        val stageSemis = when ((currentStage - 1).coerceAtLeast(0) % 4) {
            1 -> 2
            2 -> 3
            3 -> -2
            else -> 0
        }
        val totalSemis = stageSemis + activeRemixSemitones
        return CONCERT_PITCH_RATIO * 2.0.pow(totalSemis / 12.0)
    }

    private fun resolveHardwareSafeSampleRate(): Int {
        return try {
            val native = AudioTrack.getNativeOutputSampleRate(AudioManager.STREAM_MUSIC)
            if (native in 44100..96000) sampleRate else sampleRate
        } catch (_: Throwable) {
            sampleRate
        }
    }

    private fun runAudioLoop() {
        var track: AudioTrack? = null
        val stereoFloatBuffer = FloatArray(chunkSamples * 2)
        val stereoShortBuffer = ShortArray(chunkSamples * 2)
        var useFloatTrack = true

        try {
            val outRate = resolveHardwareSafeSampleRate()
            track = try {
                val minBufFloat = AudioTrack.getMinBufferSize(
                    outRate,
                    AudioFormat.CHANNEL_OUT_STEREO,
                    AudioFormat.ENCODING_PCM_FLOAT,
                ).coerceAtLeast(chunkSamples * 16)

                val builder = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                            .setSampleRate(outRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setBufferSizeInBytes(minBufFloat)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    builder.setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                }
                builder.build()
            } catch (_: Throwable) {
                useFloatTrack = false
                val minBuf = AudioTrack.getMinBufferSize(
                    outRate,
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
                            .setSampleRate(outRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setBufferSizeInBytes(minBuf)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    builder.setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                }
                builder.build()
            }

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

                if (useFloatTrack) {
                    renderStereoSamplesFloat(stereoFloatBuffer)
                    track.write(stereoFloatBuffer, 0, stereoFloatBuffer.size, AudioTrack.WRITE_BLOCKING)
                } else {
                    renderStereoSamples(stereoShortBuffer)
                    track.write(stereoShortBuffer, 0, stereoShortBuffer.size)
                }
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

    private fun advanceSequencerAndSynthesize() {
        val track = currentTrack
        val bpm = ((track.baseBpm + if (isBossActive) track.bossBpmBoost else 0.0) * activeBpmScale)
            .coerceIn(78.0, 185.0)
        val samplesPer16th = ((sampleRate * 60.0) / (bpm * 4.0)).toInt().coerceAtLeast(720)

        if (stepSampleCounter <= 0) {
            currentStep++
            if (currentStep > 0 && currentStep % 128 == 0 && isRandomRemixEnabled && lockedTrack == null && !currentTrack.isBossTheme) {
                sectionCounter++
                rollRemixProfile(forceTrackSwitch = (style == MusicStyle.MIX || sectionCounter % 2 == 1))
            }
            stepSampleCounter = samplesPer16th
            triggerStep(currentStep, currentTrack)
        }
        stepSampleCounter--

        synthesizeStereoFrame(currentTrack)
        globalSample++
    }

    internal fun renderStereoSamplesFloat(out: FloatArray) {
        val frames = out.size / 2
        for (i in 0 until frames) {
            advanceSequencerAndSynthesize()
            out[i * 2] = masterSampleL.toFloat().coerceIn(-1f, 1f)
            out[i * 2 + 1] = masterSampleR.toFloat().coerceIn(-1f, 1f)
        }
    }

    /**
     * Exposed internally for headless verification of all 12 tracks and random remixing.
     */
    internal fun renderStereoSamples(out: ShortArray) {
        val frames = out.size / 2
        for (i in 0 until frames) {
            advanceSequencerAndSynthesize()
            val ditherL = (ditherRng.nextDouble() - ditherRng.nextDouble()) * (1.0 / 32767.0)
            val ditherR = (ditherRng.nextDouble() - ditherRng.nextDouble()) * (1.0 / 32767.0)
            out[i * 2] = ((masterSampleL + ditherL) * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
            out[i * 2 + 1] = ((masterSampleR + ditherR) * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    private fun triggerStep(step: Int, track: MusicTrack) {
        val s16 = step % 16
        val bar = (step / 16) % 8
        val shift = stageTransposeFactor()

        // 1. Dynamic Drum Groove with Random Remix Mutations
        val drumPattern = when (activeDrumVariant) {
            2 -> if (track.isHeavyGroove) DrumPatternKind.BOOM_BAP else DrumPatternKind.BREAKBEAT
            3 -> DrumPatternKind.FOUR_ON_FLOOR
            else -> track.drumKind
        }

        val isKick = when (drumPattern) {
            DrumPatternKind.FOUR_ON_FLOOR, DrumPatternKind.EURO_DRIVE, DrumPatternKind.HOUSE_PUMP ->
                s16 % 4 == 0 || (bar == 7 && s16 == 14)
            DrumPatternKind.PSY_GALLOP ->
                s16 % 4 == 0 || (bar >= 4 && s16 == 15)
            DrumPatternKind.BOOM_BAP ->
                when (bar % 4) {
                    0, 2 -> s16 == 0 || s16 == 6 || s16 == 10
                    1 -> s16 == 0 || s16 == 3 || s16 == 10 || s16 == 14
                    else -> s16 == 0 || s16 == 6 || s16 == 11 || s16 == 14
                }
            DrumPatternKind.BREAKBEAT, DrumPatternKind.LIQUID_DNB ->
                s16 == 0 || s16 == 10 || (bar % 2 == 1 && s16 == 6) || (bar == 7 && s16 == 14)
            DrumPatternKind.HALF_TIME_PHONK ->
                s16 == 0 || s16 == 3 || s16 == 6 || (bar % 2 == 1 && s16 == 13)
            DrumPatternKind.INDUSTRIAL_STOMP ->
                s16 == 0 || s16 == 4 || s16 == 8 || s16 == 11 || s16 == 14
            DrumPatternKind.FUNK_SHUFFLE ->
                s16 == 0 || s16 == 7 || s16 == 10 || (bar % 2 == 1 && s16 == 15)
            DrumPatternKind.THRASH_ROCK ->
                s16 == 0 || s16 == 2 || s16 == 6 || s16 == 8 || s16 == 14
        }

        if (isKick) {
            kickEnv = 1.0f
            kickPhase = 0.0
            if (track.isHeavyGroove) {
                kickStartFreq = 142.0
                kickEndFreq = 37.0
                kickDecay = 0.00013f
            } else {
                kickStartFreq = 186.0
                kickEndFreq = 48.0
                kickDecay = 0.00028f
            }
        }

        val isSnareFill = (bar == 3 && (s16 == 14 || s16 == 15)) ||
            (bar == 7 && (s16 == 10 || s16 == 13 || s16 == 14 || s16 == 15))
        val isSnare = when (drumPattern) {
            DrumPatternKind.HALF_TIME_PHONK -> s16 == 8 || (bar == 7 && s16 >= 13)
            DrumPatternKind.LIQUID_DNB, DrumPatternKind.BREAKBEAT ->
                s16 == 4 || s16 == 12 || (bar % 2 == 1 && s16 == 9) || isSnareFill
            else -> s16 == 4 || s16 == 12 || isSnareFill
        }
        if (isSnare) {
            snareEnv = if (isSnareFill && s16 != 12 && s16 != 4) 0.72f else 0.98f
            snarePhase1 = 0.0
            snarePhase2 = 0.0
        }

        val hyperHats = activeDrumVariant == 1 || isBossActive
        if (s16 % 4 == 2 || (drumPattern == DrumPatternKind.HOUSE_PUMP && s16 % 2 == 1)) {
            hatEnv = 0.72f
            hatDecay = 0.00086f
        } else if (hyperHats || s16 % 2 == 1 || bar >= 4) {
            hatEnv = if (s16 % 2 == 1) 0.38f else 0.24f
            hatDecay = if ((bar == 3 || bar == 7) && s16 >= 12) 0.0028f else 0.0020f
        }

        // 2. Chord Roots & Harmonies
        val root = track.chordRootsHz[bar] * shift
        val isMinor = ((track.minorMask ushr bar) and 1) == 1
        val thirdRatio = if (isMinor) 1.189207 else 1.259921

        val triggerBass = when (activeBassKind) {
            BassVoiceKind.SUB_808 -> isKick
            BassVoiceKind.PSY_ROLLING -> s16 % 4 != 0
            BassVoiceKind.OCTAVE_PUMP, BassVoiceKind.SYNTHWAVE_ARP -> true
            else -> s16 % 2 == 0 || s16 == 3 || s16 == 11 || s16 == 14
        }
        if (triggerBass) {
            bassTargetFreq = when (activeBassKind) {
                BassVoiceKind.OCTAVE_PUMP -> if (s16 % 2 == 0) root else root * 2.0
                BassVoiceKind.SYNTHWAVE_ARP -> when (s16 % 4) {
                    0 -> root
                    1 -> root
                    2 -> root * 1.4983
                    else -> root * 2.0
                }
                BassVoiceKind.FM_SLAP -> when (s16 % 4) {
                    0 -> root
                    2 -> root * thirdRatio
                    3 -> root * 2.0
                    else -> root * 1.4983
                }
                else -> when {
                    s16 % 4 == 0 -> root
                    s16 % 4 == 3 -> root * 1.4983
                    else -> root * 2.0
                }
            }
            bassEnv = if (s16 % 2 == 0) 0.95f else 0.74f
            bassAttack = 0f
        }

        if (s16 == 0 || s16 == 10 || (drumPattern == DrumPatternKind.HOUSE_PUMP && s16 == 6)) {
            val baseChord = if (track.isDarkSuspense) root * 2.0 else root * 4.0
            chordFreq1 = baseChord
            if (track.isDarkSuspense) {
                // Ominous tritone + minor 2nd / minor 6th dark suspense voicing
                chordFreq2 = baseChord * 1.189207 // minor 3rd
                chordFreq3 = baseChord * 1.414214 // tritone
                chordFreq4 = baseChord * (if (bar % 2 == 0) 1.059463 else 1.587401) // minor 2nd / minor 6th
                chordEnv = if (s16 == 0) 0.78f else 0.44f
            } else {
                chordFreq2 = baseChord * thirdRatio
                chordFreq3 = baseChord * 1.498307
                chordFreq4 = baseChord * (if (isMinor) 1.781797 else 1.887749)
                chordEnv = if (s16 == 0) 0.68f else 0.48f
            }
            chordAttack = 0f
        }

        // 3. Procedural Melody & Lead Line (varied per track + octave remix shift)
        val scale = track.scaleSemitones
        val noteIdx = (s16 + bar * 2 + remixGeneration) % scale.size
        val semis = scale[noteIdx] + activeOctaveShift * 12
        val baseNote = (root * 8.0) * 2.0.pow(semis / 12.0)

        val playLead = when (track.drumKind) {
            DrumPatternKind.BOOM_BAP, DrumPatternKind.HALF_TIME_PHONK, DrumPatternKind.FUNK_SHUFFLE ->
                s16 == 0 || s16 == 4 || s16 == 6 || s16 == 10 || s16 == 14
            else ->
                s16 % 2 == 0 || ((isBossActive || bar >= 4) && s16 % 4 == 1)
        }
        if (playLead) {
            leadTargetFreq = baseNote.coerceIn(140.0, 2200.0)
            leadEnv = if (isBossActive) 0.80f else if (bar >= 4) 0.72f else 0.64f
            leadAttack = 0f
        }

        // 4. Shimmer Counter-Arp driven by Remix Density, Tyrian FM style, & Boss state
        val isTyrianVoice = style == MusicStyle.TYRIAN_FM || track.isTyrianStyle
        val triggerArp = when {
            isTyrianVoice -> true // Classic Tyrian 2000 nonstop 16th-note sci-fi FM arpeggio cascades
            activeArpDensity == 2 -> s16 % 2 == 0 || isBossActive
            activeArpDensity == 1 -> s16 % 4 == 2 || (isBossActive && s16 % 2 == 0)
            else -> isBossActive && s16 % 4 == 2
        }
        if (triggerArp) {
            val tyrianArpMult = if (isTyrianVoice) {
                when (s16 % 4) {
                    0 -> 1.0
                    1 -> thirdRatio
                    2 -> 1.498307
                    else -> 2.0
                }
            } else 2.0
            arpFreq = (if (isTyrianVoice) root * 8.0 * tyrianArpMult else baseNote * 2.0).coerceIn(240.0, 3600.0)
            arpEnv = if (isTyrianVoice) 0.44f else if (isBossActive) 0.42f else 0.28f
            arpAttack = 0f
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

    private fun polyBlepSaw(phase: Double, dt: Double): Double =
        (2.0 * phase - 1.0) - polyBlep(phase, dt)

    private fun polyBlepPulse(phase: Double, dt: Double, width: Double): Double {
        var out = if (phase < width) 1.0 else -1.0
        out += polyBlep(phase, dt)
        val shifted = (phase + 1.0 - width) % 1.0
        out -= polyBlep(shifted, dt)
        return out
    }

    private fun synthesizeStereoFrame(track: MusicTrack) {
        // Fast LCG white noise
        noiseState = noiseState * 1664525 + 1013904223
        val noise = ((noiseState ushr 16) / 32768.0) - 1.0

        // Smooth pitch glide (portamento)
        val glideRate = if (activeBassKind == BassVoiceKind.SUB_808) 0.0022 else 0.012
        bassCurrentFreq += (bassTargetFreq - bassCurrentFreq) * glideRate
        leadCurrentFreq += (leadTargetFreq - leadCurrentFreq) * 0.0046

        // 1. Kick (432 kHz 9x oversampled + Blackman-Harris FIR decimation for ultra-clean analog punch)
        var kickOut = 0.0
        if (kickEnv > 0.0005f) {
            val envSq = kickEnv * kickEnv
            val freq = kickEndFreq + (kickStartFreq - kickEndFreq) * (envSq * envSq)
            var acc = 0.0
            val dPhase = 2.0 * PI * freq / dspRate
            for (s in 0 until DSP_OVERSAMPLE_FACTOR) {
                kickPhase += dPhase
                acc += tanh(sin(kickPhase) * 1.48) * firWeights[s]
            }
            val body = acc * kickEnv
            val click = noise * (if (kickEnv > 0.88f) (kickEnv - 0.88f) * 3.6 else 0.0)
            kickOut = body + click * 0.34
            kickEnv = (kickEnv - kickDecay).coerceAtLeast(0f)
        }

        // 2. Layered Snare / Clap (432 kHz oversampled dual-shell body + snappy wire noise)
        var snareOut = 0.0
        if (snareEnv > 0.0005f) {
            val dP1 = 2.0 * PI * (185.0 * CONCERT_PITCH_RATIO) / dspRate
            val dP2 = 2.0 * PI * (326.0 * CONCERT_PITCH_RATIO) / dspRate
            var bodyAcc = 0.0
            for (s in 0 until DSP_OVERSAMPLE_FACTOR) {
                snarePhase1 += dP1
                snarePhase2 += dP2
                bodyAcc += tanh((sin(snarePhase1) * 0.65 + sin(snarePhase2) * 0.35) * 1.15) * firWeights[s]
            }
            val body = bodyAcc * (snareEnv * snareEnv) * 0.56
            snareBp += 0.36 * (noise - snareBp)
            val snap = (noise - snareBp * 0.48) * 0.74 * snareEnv
            snareOut = body + snap
            snareEnv *= 0.99852f
        }

        // 3. Metallic FM Hi-Hat (432 kHz 9x oversampled 6-operator TR-808/909 cluster — zero Nyquist aliasing)
        var hatOut = 0.0
        if (hatEnv > 0.0005f) {
            var metAcc = 0.0
            for (s in 0 until DSP_OVERSAMPLE_FACTOR) {
                var metallic = 0.0
                for (k in 0..5) {
                    hatOscPhases[k] = (hatOscPhases[k] + (hatRatios[k] * CONCERT_PITCH_RATIO) / dspRate) % 1.0
                    metallic += sin(2.0 * PI * hatOscPhases[k]) * 0.65 + (if (hatOscPhases[k] < 0.5) 0.45 else -0.45)
                }
                metAcc += metallic * firWeights[s]
            }
            val rawHat = metAcc * 0.14 + noise * 0.44
            val hp = rawHat - hatHpPrev
            hatHpPrev = rawHat * 0.72 + hatHpPrev * 0.28
            hatLpState += 0.54 * (hp - hatLpState)
            hatOut = hatLpState * hatEnv
            hatEnv = (hatEnv - hatDecay).coerceAtLeast(0f)
        }

        // 4. Bassline (432 kHz oversampled Blackman-Harris decimated saturation & OPL3 FM harmonics)
        val isTyrianVoice = style == MusicStyle.TYRIAN_FM || track.isTyrianStyle
        var bassOut = 0.0
        if (bassEnv > 0.0005f) {
            bassAttack = (bassAttack + 0.025f).coerceAtMost(1f)
            val env = bassEnv * bassAttack
            val dtDsp = bassCurrentFreq / dspRate
            var rawAcc = 0.0
            when {
                isTyrianVoice -> {
                    // Punchy DOS AdLib/OPL3 2-op FM bass pluck with bright harmonic attack
                    for (s in 0 until DSP_OVERSAMPLE_FACTOR) {
                        bassPhase = (bassPhase + dtDsp) % 1.0
                        val mod = sin(4.0 * PI * bassPhase) * (2.35 * env * env + 0.35)
                        val fmBody = sin(2.0 * PI * bassPhase + mod)
                        val subSq = polyBlepPulse(bassPhase, dtDsp, 0.5) * 0.18
                        rawAcc += tanh((fmBody * 0.92 + subSq) * 1.18) * firWeights[s]
                    }
                    bassOut = rawAcc * env * 0.38
                }
                activeBassKind == BassVoiceKind.SUB_808 -> {
                    for (s in 0 until DSP_OVERSAMPLE_FACTOR) {
                        bassPhase = (bassPhase + dtDsp) % 1.0
                        val sub = sin(2.0 * PI * bassPhase)
                        val harmonic = sin(4.0 * PI * bassPhase) * 0.24 + sin(6.0 * PI * bassPhase) * 0.09
                        rawAcc += tanh((sub + harmonic) * 1.30) * firWeights[s]
                    }
                    bassOut = rawAcc * env * 0.40
                }
                activeBassKind == BassVoiceKind.FM_SLAP -> {
                    for (s in 0 until DSP_OVERSAMPLE_FACTOR) {
                        bassPhase = (bassPhase + dtDsp) % 1.0
                        val mod = sin(4.0 * PI * bassPhase) * (1.4 * env)
                        rawAcc += tanh(sin(2.0 * PI * bassPhase + mod) * 1.25) * firWeights[s]
                    }
                    bassOut = rawAcc * env * 0.36
                }
                else -> {
                    for (s in 0 until DSP_OVERSAMPLE_FACTOR) {
                        bassPhase = (bassPhase + dtDsp) % 1.0
                        val grit = if (activeBassKind == BassVoiceKind.REESE_GRIT) 1.55 else 1.12
                        val wave = polyBlepSaw(bassPhase, dtDsp) * 0.64 + polyBlepPulse(bassPhase, dtDsp, 0.36) * 0.42
                        rawAcc += tanh(wave * grit) * firWeights[s]
                    }
                    val lfo = 0.5 + 0.5 * sin(globalSample * 0.000095)
                    val cutoff = (0.04 + 0.28 * env * (0.55 + 0.45 * lfo)).coerceIn(0.03, 0.56)
                    val hp = rawAcc - bassSvfLow - activeFilterQ * bassSvfBand
                    bassSvfBand += cutoff * hp
                    bassSvfLow += cutoff * bassSvfBand
                    bassOut = bassSvfLow * env * 0.35
                }
            }
            bassEnv *= when {
                isTyrianVoice -> 0.99930f
                activeBassKind == BassVoiceKind.SUB_808 -> 0.99970f
                else -> 0.99940f
            }
        }

        // 5. 5-Voice Stereo Lead (432 kHz oversampled PolyBLEP / OPL3 FM / Supersaw across ALL lead voices)
        var leadL = 0.0
        var leadR = 0.0
        if (leadEnv > 0.0005f) {
            leadAttack = (leadAttack + (if (isTyrianVoice) 0.036f else 0.018f)).coerceAtMost(1f)
            val env = leadEnv * leadAttack
            val vibrato = when {
                isTyrianVoice -> 1.0 + 0.0065 * sin(globalSample * 0.00105) // Classic DOS tracker FM vibrato
                activeLeadKind == LeadVoiceKind.WARM_GLIDE -> 1.0 + 0.004 * sin(globalSample * 0.00070)
                else -> 1.0
            }
            val baseF = leadCurrentFreq * vibrato
            val dC = baseF / dspRate
            val dL1 = (baseF * 0.994) / dspRate
            val dL2 = (baseF * 0.986) / dspRate
            val dR1 = (baseF * 1.006) / dspRate
            val dR2 = (baseF * 1.014) / dspRate

            when {
                isTyrianVoice -> {
                    // Authentic Tyrian 2000 DOS OPL3 4-op metallic arcade lead (dual detuned FM carriers + ratio modulator)
                    var accL = 0.0
                    var accR = 0.0
                    for (s in 0 until DSP_OVERSAMPLE_FACTOR) {
                        leadPhaseC = (leadPhaseC + dC) % 1.0
                        leadPhaseL1 = (leadPhaseL1 + dL1) % 1.0
                        leadPhaseR1 = (leadPhaseR1 + dR1) % 1.0
                        val w = firWeights[s]
                        val op4 = sin(6.0 * PI * leadPhaseC) * (0.95 * env)
                        val op3 = sin(4.0 * PI * leadPhaseC + op4) * (1.55 * env + 0.25)
                        val cL = sin(2.0 * PI * leadPhaseL1 + op3)
                        val cR = sin(2.0 * PI * leadPhaseR1 + op3)
                        val cEdge = polyBlepSaw(leadPhaseC, dC) * 0.22
                        accL += (cL * 0.62 + cEdge) * w
                        accR += (cR * 0.62 + cEdge) * w
                    }
                    leadL = accL * env * 0.26
                    leadR = accR * env * 0.26
                }
                activeLeadKind == LeadVoiceKind.SUPERSAW || activeLeadKind == LeadVoiceKind.FM_BRASS -> {
                    var accL = 0.0
                    var accR = 0.0
                    for (s in 0 until DSP_OVERSAMPLE_FACTOR) {
                        leadPhaseC = (leadPhaseC + dC) % 1.0
                        leadPhaseL1 = (leadPhaseL1 + dL1) % 1.0
                        leadPhaseL2 = (leadPhaseL2 + dL2) % 1.0
                        leadPhaseR1 = (leadPhaseR1 + dR1) % 1.0
                        leadPhaseR2 = (leadPhaseR2 + dR2) % 1.0
                        val w = firWeights[s]
                        if (activeLeadKind == LeadVoiceKind.FM_BRASS) {
                            val mod = 0.85 * env * sin(4.0 * PI * leadPhaseC)
                            accL += (sin(2.0 * PI * leadPhaseL1 + mod) * 0.55 + sin(2.0 * PI * leadPhaseC + mod) * 0.45) * w
                            accR += (sin(2.0 * PI * leadPhaseR1 + mod) * 0.55 + sin(2.0 * PI * leadPhaseC + mod) * 0.45) * w
                        } else {
                            val sawC = polyBlepSaw(leadPhaseC, dC)
                            accL += (polyBlepSaw(leadPhaseL1, dL1) * 0.44 + polyBlepSaw(leadPhaseL2, dL2) * 0.32 + sawC * 0.42) * w
                            accR += (polyBlepSaw(leadPhaseR1, dR1) * 0.44 + polyBlepSaw(leadPhaseR2, dR2) * 0.32 + sawC * 0.42) * w
                        }
                    }
                    val sweep = 0.5 + 0.5 * sin(globalSample * 0.00005)
                    val darkDrop = if (track.isDarkSuspense) 0.62 else 1.0
                    val fCutoff = ((0.08 + 0.34 * env + 0.14 * sweep) * darkDrop).coerceIn(0.04, 0.74)

                    val hpL = accL - leadSvfLowL - activeFilterQ * leadSvfBandL
                    leadSvfBandL += fCutoff * hpL
                    leadSvfLowL += fCutoff * leadSvfBandL

                    val hpR = accR - leadSvfLowR - activeFilterQ * leadSvfBandR
                    leadSvfBandR += fCutoff * hpR
                    leadSvfLowR += fCutoff * leadSvfBandR

                    leadL = leadSvfLowL * env * 0.24
                    leadR = leadSvfLowR * env * 0.24
                }
                activeLeadKind == LeadVoiceKind.CHIP_PULSE -> {
                    var accL = 0.0
                    var accR = 0.0
                    for (s in 0 until DSP_OVERSAMPLE_FACTOR) {
                        leadPhaseC = (leadPhaseC + dC) % 1.0
                        leadPhaseL1 = (leadPhaseL1 + dL1) % 1.0
                        leadPhaseR1 = (leadPhaseR1 + dR1) % 1.0
                        val w = firWeights[s]
                        accL += (polyBlepPulse(leadPhaseL1, dL1, 0.25) * 0.55 + polyBlepPulse(leadPhaseC, dC, 0.5) * 0.45) * w
                        accR += (polyBlepPulse(leadPhaseR1, dR1, 0.25) * 0.55 + polyBlepPulse(leadPhaseC, dC, 0.5) * 0.45) * w
                    }
                    leadL = accL * env * 0.20
                    leadR = accR * env * 0.20
                }
                activeLeadKind == LeadVoiceKind.PLUCK_BELL -> {
                    var accL = 0.0
                    var accR = 0.0
                    for (s in 0 until DSP_OVERSAMPLE_FACTOR) {
                        leadPhaseC = (leadPhaseC + dC) % 1.0
                        leadPhaseL1 = (leadPhaseL1 + dL1) % 1.0
                        leadPhaseR1 = (leadPhaseR1 + dR1) % 1.0
                        val bellMod = 0.72 * env * sin(6.0 * PI * leadPhaseC)
                        val w = firWeights[s]
                        accL += sin(2.0 * PI * leadPhaseL1 + bellMod) * w
                        accR += sin(2.0 * PI * leadPhaseR1 + bellMod) * w
                    }
                    leadL = accL * env * 0.24
                    leadR = accR * env * 0.24
                }
                else -> {
                    var accL = 0.0
                    var accR = 0.0
                    for (s in 0 until DSP_OVERSAMPLE_FACTOR) {
                        leadPhaseC = (leadPhaseC + dC) % 1.0
                        leadPhaseL1 = (leadPhaseL1 + dL1) % 1.0
                        leadPhaseR1 = (leadPhaseR1 + dR1) % 1.0
                        val triL = 1.0 - 4.0 * abs(leadPhaseL1 - 0.5)
                        val triR = 1.0 - 4.0 * abs(leadPhaseR1 - 0.5)
                        val sineC = sin(2.0 * PI * leadPhaseC)
                        val w = firWeights[s]
                        accL += (triL * 0.34 + sineC * 0.66) * w
                        accR += (triR * 0.34 + sineC * 0.66) * w
                    }
                    leadL = accL * env * 0.24
                    leadR = accR * env * 0.24
                }
            }
            leadEnv *= if (track.isHeavyGroove) 0.99962f else if (isTyrianVoice) 0.99936f else 0.99944f
        }

        // 6. Warm 4-voice FM Electric Piano / Pad Chords (432 kHz oversampled stereo chorus)
        var chordL = 0.0
        var chordR = 0.0
        if (chordEnv > 0.0005f) {
            chordAttack = (chordAttack + 0.012f).coerceAtMost(1f)
            val env = chordEnv * chordAttack
            val chorus = 0.0018 * sin(globalSample * 0.00018)
            val d1 = chordFreq1 / dspRate
            val d2 = chordFreq2 * (1.0 + chorus) / dspRate
            val d3 = chordFreq3 * (1.0 - chorus) / dspRate
            val d4 = chordFreq4 / dspRate
            val fmIdx = 0.48 * env * env
            var accL = 0.0
            var accR = 0.0
            for (s in 0 until DSP_OVERSAMPLE_FACTOR) {
                chordPhase1 = (chordPhase1 + d1) % 1.0
                chordPhase2 = (chordPhase2 + d2) % 1.0
                chordPhase3 = (chordPhase3 + d3) % 1.0
                chordPhase4 = (chordPhase4 + d4) % 1.0
                val c1 = sin(2.0 * PI * chordPhase1 + fmIdx * sin(4.0 * PI * chordPhase1))
                val c2 = sin(2.0 * PI * chordPhase2 + fmIdx * sin(4.0 * PI * chordPhase2))
                val c3 = sin(2.0 * PI * chordPhase3 + fmIdx * sin(4.0 * PI * chordPhase3))
                val c4 = sin(2.0 * PI * chordPhase4)
                val w = firWeights[s]
                accL += (c1 * 0.32 + c2 * 0.30 + c3 * 0.20 + c4 * 0.26) * w
                accR += (c1 * 0.32 + c2 * 0.20 + c3 * 0.30 + c4 * 0.26) * w
            }
            chordL = accL * env * 0.24
            chordR = accR * env * 0.24
            chordEnv *= 0.99972f
        }

        // 7. Boss & Climax Counter-Arp (432 kHz oversampled PolyBLEP shimmer + zero-click ramp)
        var arpL = 0.0
        var arpR = 0.0
        if (arpEnv > 0.0005f) {
            arpAttack = (arpAttack + 0.045f).coerceAtMost(1f)
            val dtA = arpFreq / dspRate
            var accA = 0.0
            for (s in 0 until DSP_OVERSAMPLE_FACTOR) {
                arpPhase = (arpPhase + dtA) % 1.0
                accA += polyBlepPulse(arpPhase, dtA, 0.25) * firWeights[s]
            }
            val osc = accA * (arpEnv * arpAttack) * 0.125
            val pan = 0.5 + 0.35 * sin(globalSample * 0.00038)
            arpL = osc * pan
            arpR = osc * (1.0 - pan)
            arpEnv *= 0.99926f
        }

        // 8. Stereo Ping-Pong Delay + Schroeder Stereo Hall Reverb
        val drySpaceL = leadL + chordL + arpL
        val drySpaceR = leadR + chordR + arpR
        val tapL = delayBufL[delayIdxL]
        val tapR = delayBufR[delayIdxR]
        delayDampL += 0.33 * (tapL - delayDampL)
        delayDampR += 0.33 * (tapR - delayDampR)
        delayBufL[delayIdxL] = drySpaceL + delayDampR * activeDelayMix
        delayBufR[delayIdxR] = drySpaceR + delayDampL * activeDelayMix
        delayIdxL = (delayIdxL + 1) % delayLenL
        delayIdxR = (delayIdxR + 1) % delayLenR

        // 4-comb parallel reverb with high-frequency damping
        val revInL = drySpaceL + snareOut * 0.18
        val revInR = drySpaceR + snareOut * 0.18
        var revAccL = 0.0
        var revAccR = 0.0
        for (c in 0..3) {
            val iL = combIdxL[c]
            val outCL = combBufL[c][iL]
            combDampL[c] = outCL * 0.72 + combDampL[c] * 0.28
            combBufL[c][iL] = revInL + combDampL[c] * 0.76
            combIdxL[c] = (iL + 1) % combBufL[c].size
            revAccL += outCL

            val iR = combIdxR[c]
            val outCR = combBufR[c][iR]
            combDampR[c] = outCR * 0.72 + combDampR[c] * 0.28
            combBufR[c][iR] = revInR + combDampR[c] * 0.76
            combIdxR[c] = (iR + 1) % combBufR[c].size
            revAccR += outCR
        }
        val apInL = revAccL * 0.25
        val apOutL = -apInL + apBufL[apIdxL]
        apBufL[apIdxL] = apInL + apOutL * 0.45
        apIdxL = (apIdxL + 1) % apBufL.size

        val apInR = revAccR * 0.25
        val apOutR = -apInR + apBufR[apIdxR]
        apBufR[apIdxR] = apInR + apOutR * 0.45
        apIdxR = (apIdxR + 1) % apBufR.size

        // Gentle sidechain pump on chords, delay & hall reverb when kick hits
        val sfx = soundSettings
        val revMix = when {
            !sfx.synthReverb -> 0.0
            track.isDarkSuspense -> 1.38
            isTyrianVoice -> 0.52 // Tighter, drier DOS OPL3 SoundBlaster arcade punch
            else -> 1.0
        }
        val bassScale = (if (sfx.bassBoost) 1.24 else 0.88) * (if (track.isDarkSuspense) 1.18 else 1.0)
        val sideWidth = if (sfx.spatialAudio) (if (track.isDarkSuspense) 0.78 else if (isTyrianVoice) 0.58 else 0.64) else 0.12
        val duck = (1.0 - kickEnv * (if (isTyrianVoice) 0.24 else 0.40)).coerceIn(0.56, 1.0)
        val spaceL = (chordL + (tapL * 0.36 + apOutL * 0.15) * revMix) * duck + leadL + arpL
        val spaceR = (chordR + (tapR * 0.36 + apOutR * 0.15) * revMix) * duck + leadR + arpR

        val centerDrums = (kickOut * 0.44 + bassOut) * bassScale + snareOut * 0.28
        val rawMixL = centerDrums + hatOut * 0.16 + snareOut * 0.05 + spaceL
        val rawMixR = centerDrums + hatOut * 0.14 - snareOut * 0.04 + spaceR

        // Mid-side stereo depth polish controlled by spatialAudio setting
        val mid = (rawMixL + rawMixR) * 0.5
        val side = (rawMixL - rawMixR) * sideWidth
        val wideL = mid + side
        val wideR = mid - side

        // 9. Master 1-pole DC blocker (~10 Hz) + studio presence/air sheen + RMS bus glue + analog tanh limiter
        val hpL = wideL - dcPrevInL + 0.9985 * dcOutL
        dcPrevInL = wideL
        dcOutL = hpL

        val hpR = wideR - dcPrevInR + 0.9985 * dcOutR
        dcPrevInR = wideR
        dcOutR = hpR

        val airL = hpL + (hpL - airPrevL) * 0.09
        val airR = hpR + (hpR - airPrevR) * 0.09
        airPrevL = hpL
        airPrevR = hpR

        val energy = (airL * airL + airR * airR) * 0.5
        rmsEnergy += 0.0008 * (energy - rmsEnergy)
        val busGain = (0.94 / (1.0 + rmsEnergy * 0.45)).coerceIn(0.76, 0.96)

        val lScaled = airL * busGain
        val rScaled = airR * busGain
        masterSampleL = tanh(lScaled + 0.02 * lScaled * lScaled)
        masterSampleR = tanh(rScaled + 0.02 * rScaled * rScaled)
    }
}

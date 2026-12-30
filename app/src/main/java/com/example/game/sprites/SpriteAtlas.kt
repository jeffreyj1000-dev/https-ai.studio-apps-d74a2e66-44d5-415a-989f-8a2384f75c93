package com.example.game.sprites

import com.example.game.model.BossKind
import com.example.game.model.EnemyKind
import com.example.game.model.JetType
import com.example.game.model.PickupKind

/**
 * Sega Genesis / Mega Drive-inspired 16-bit pixel-art sprite atlas compiled once into ImageBitmaps.
 * Features multi-tone metallic shading, panel seams, specular canopies, and animated rotors/cores,
 * drawn with FilterQuality.None for razor-sharp 120 FPS arcade pixel graphics.
 */
object SpriteAtlas {

    internal val commonPalette: Map<Char, Int> = mapOf(
        '.' to 0x00000000,
        'K' to 0xFF070B14.toInt(), // Crisp deep outline
        'N' to 0xFF0F172A.toInt(), // Deep gunmetal panel seam
        'W' to 0xFFFFFFFF.toInt(), // Pure specular white
        'S' to 0xFFE2E8F0.toInt(), // Bright silver steel
        'M' to 0xFF94A3B8.toInt(), // Mid luminous slate
        'A' to 0xFF64748B.toInt(), // Cool armor gunmetal
        'D' to 0xFF475569.toInt(), // Armored shadow slate
        'X' to 0xFF1E293B.toInt(), // Deep shadow slate
        'L' to 0xFF7DD3FC.toInt(), // Sky rim highlight
        'C' to 0xFF18FFFF.toInt(), // Vivid electric cyan canopy
        'c' to 0xFF00B0FF.toInt(), // Rich azure glass
        'T' to 0xFF0D9488.toInt(), // Teal armor trim
        't' to 0xFF115E59.toInt(), // Deep teal shadow
        'B' to 0xFF3B82F6.toInt(), // Vivid squadron blue
        'b' to 0xFF1D4ED8.toInt(), // Cobalt shade
        'u' to 0xFF1E3A8A.toInt(), // Deep navy armor
        'R' to 0xFFFF1744.toInt(), // Vivid arcade crimson
        'r' to 0xFFD50000.toInt(), // Deep ruby crimson
        'd' to 0xFF880E4F.toInt(), // Dark burgundy shadow
        'Y' to 0xFFFFEA00.toInt(), // Radiant solar gold
        'y' to 0xFFF59E0B.toInt(), // Warm amber gold shade
        'H' to 0xFFB45309.toInt(), // Dark brass/bronze rivet shade
        'O' to 0xFFFF6D00.toInt(), // Vivid afterburner orange
        'o' to 0xFFC2410C.toInt(), // Deep burnt orange
        'G' to 0xFF00E676.toInt(), // Vivid emerald highlight
        'g' to 0xFF16A34A.toInt(), // Forest green armor
        'e' to 0xFF065F46.toInt(), // Deep jungle shade
        'P' to 0xFFE040FB.toInt(), // Neon plasma magenta-violet
        'p' to 0xFF8E24AA.toInt(), // Deep royal purple
    )

    // --- ENEMIES ---
    // Scout Striker Fighter (32x30, pointing down, red/green nav lights, panel seams, underwing missiles, 2 thruster frames)
    private val scoutFrame0 = listOf(
        ".......KK..............KK.......",
        "......KRRK............KRRK......",
        "......KYYK............KYYK......",
        ".....KSMMK............KMMSK.....",
        ".....KSSMK.....KK.....KMSSK.....",
        "....KSSMMKK...KSSK...KKMMSSK....",
        "....KSMAMMK..KSMMSK..KMMAMSK....",
        "...KSSMMMKK.KSSMMSKK.KKMMMSSK...",
        "..KSSSMMMMKKSMAWWAMSKKMMMMSSSK..",
        ".KRRRRMMMMMMSAAWWAAASMMMMMRRRRK.",
        "KRRrWWMMMDDDAAccccAADDDMMMWWrRRK",
        "KRddSSMDNNDDCCCCCCccDDNNDMSSddGK",
        "KWWKMMMDXXDDCCWWWWccDDXXDMMMKWWK",
        ".KKK.KMDDDDCccCCCCccCDDDDMK.KKK.",
        ".....KSMDDAAccLLLLccAADDMSK.....",
        ".....KSSMDDAAAAAAAAAADDMSSK.....",
        "......KSSMDDDDNNNNDDDDMSSK......",
        "......KSSSMDDAAXXAADDMSSSK......",
        ".......KSSRRRRRRRRRRRRSSK.......",
        ".......KrrRRRRWWWWrrrrrrK.......",
        "........KddMMKOOOOOKMMddK.......",
        ".........KKKKKOOYYOKKKKK........",
        "............KKOYWWYOKK..........",
        "............KROWWWWORK..........",
        ".............KRWWWWK............",
        ".............KrrOOrrK...........",
        "..............KOOOOOK...........",
        "...............KYYK.............",
        "................KK..............",
        "................................",
    )

    private val scoutFrame1 = scoutFrame0.mapIndexed { idx, row ->
        when (idx) {
            22 -> "............KKOYCCYOKK.........."
            24 -> ".............KROWWORK..........."
            25 -> ".............KrrYYrrK..........."
            26 -> "..............KOOYYOK..........."
            27 -> "...............KWWK............."
            else -> row
        }
    }

    // Stealth Twin-Boom Plasma Interceptor (34x34 symmetric, forward strakes, split intakes, 2 plasma core frames)
    private val interceptorLeftHalf0 = listOf(
        ".........KK......",
        "........KPPK.....",
        ".......KSSPK.....",
        "......KSSMpK.....",
        "......KMMppK...KK",
        ".....KSSMMpK..KSS",
        "....KSSSMMMK.KSSM",
        "....KSMAMMMKKSSMA",
        "...KPPPMMMMKKSMMD",
        "..KPPPppMMMMSMMDA",
        ".KPPPppNMMDDDMDCC",
        "KPPPppXXMDDDCDCCW",
        "KpppKKXXMDDCCcCCW",
        ".KKK..KXMDDCCcLLc",
        "......KXMDDDAcccc",
        ".....KSSMDDDDAAAA",
        "....KSSSMDDDNNNND",
        "...KSSMMMDDAAXXAA",
        "...KSSPPpKSSDDDDD",
        "..KPPPppKKSSYYYYD",
        "..KppKKKK.KPPYYYY",
        "...KK.....KPPYYOO",
        "..........KpPOYWW",
        "...........KPOOWW",
        "...........KPRROO",
        "............KPRRR",
        ".............KPPP",
        "..............KRR",
        "...............KY",
        "................K",
        ".................",
        ".................",
        ".................",
        ".................",
    )

    private val interceptorLeftHalf1 = interceptorLeftHalf0.mapIndexed { idx, row ->
        when (idx) {
            21 -> "..........KPPYYCC"
            22 -> "..........KpPOCCC"
            23 -> "...........KPOOWW"
            24 -> "...........KPCCOO"
            28 -> "...............KC"
            else -> row
        }
    }

    // Assault Gunship Chopper (36x34, 2 high-detail spinning rotor frames, side rocket/minigun pylons, olive camo)
    private val chopperFrame0 = listOf(
        "................KKKK................",
        "................KSSK................",
        "...............KADDK................",
        "...............KGGGK................",
        "..............KGGggGK...............",
        "KKKKKKKKKK....KGGggGK....KKKKKKKKKK.",
        ".KWWWWWWWWKKKKKGGAAAKKKKKWWWWWWWWK..",
        "..KKKKKKKKKKKKKGGAAAKKKKKKKKKKKKK...",
        ".............KKGGGGGGKK.............",
        "............KGGGSSGGGGGK............",
        "..........KKGDDAAAAAAADDGKK.........",
        "........KKYYGDDAAWWAAADDGYYKK.......",
        "......KKRRggGDDCCCCCCDDDGggRRKK.....",
        ".....KSSggGeGDCCWWWWCCCDGeGggSSK....",
        "....KYYgggGeGDDccLLccDDDGeggggYYK...",
        "....KRRRRKGGGDDCCCCCCDDDGKKKRRRRK...",
        ".....KKKKKGGGDDAAAAAAADDGKKKKKKK....",
        "........KGGGGGGNNNNNNAAAGGGGK.......",
        ".......KggGAAAKGGGGGGKAAAGggGK......",
        "......KOOggGGGKeSSSSKeGGGGggOOK.....",
        "......KYYggGGGKeXXXXKeGGGGggYYK.....",
        ".......KKKKKK.KggggggK.KKKKKK.......",
        "..............KggXXggK..............",
        "..............KggAAggK..............",
        "...............KggggK...............",
        "...............KggggK...............",
        "................KggK................",
        "................KYYK................",
        ".................KK.................",
        "....................................",
        "....................................",
        "....................................",
        "....................................",
        "....................................",
    )

    private val chopperFrame1 = chopperFrame0.mapIndexed { idx, row ->
        when (idx) {
            1 -> ".....KK.........KSSK.........KK....."
            2 -> "....KWWK.......KADDK........KWWK...."
            3 -> ".....KWWK......KGGGK.......KWWK....."
            4 -> "......KWWK....KGGggGK.....KWWK......"
            5 -> ".......KWWKKKKKGGggGKKKKKWwwK......."
            6 -> "........KWWKKKKGGAAAKKKKWWWK........"
            7 -> ".........KKKKKKGGAAAKKKKKKK........."
            else -> row
        }
    }.map { it.replace('w', 'W') }

    // Heavy Sky Bomber (48x40 symmetric, 4 turboprop rotors, ordnance bay, armored wings, chin turret, dorsal radome)
    private val bomberLeftHalf0 = listOf(
        "....................KKKK",
        "...................KDDDK",
        "..................KMMMMK",
        ".................KSSMMMK",
        ".......KKKK.....KSSMMMMK",
        "......KWWWWKKKKKKSSMMMMK",
        ".......KKKKDDKKKKSSMMMMK",
        "..........KMMKKKKMMAAAAM",
        "..........KMMMKMMMMAAAAM",
        "......KKKKKSSSMMMMMDDAAK",
        "....KKBBBBSSSSSSSSSDDAAK",
        "...KBBBBBBSSSSSSSSSMMMMK",
        "..KRRBBBBBSSSSSSSSSMMMMK",
        ".KRRRRBBBBSSSSSSMMMMDDCC",
        "KRRYYRBBBBSSSSSSMMMDDCCW",
        "KYYYYRBBBBSSSSSMMMDDCCcW",
        "KbbbbBBBBSSSSSMMMDDCCccC",
        ".KKKKBBBBSSSSSMMMDDCCCCD",
        "....KKKKKKSSSMMMDDNNNNDD",
        "........KKSSMMDDAAAAAAAA",
        ".........KSSMMDDYYYYDDDD",
        ".........KSSMMDDYOOYDDDD",
        "..........KSMMDDDDDDDDXX",
        "..........KMMMDDDKKKKKKK",
        "...........KMMDDRRRRRRRK",
        "...........KMMDDRYYYYYYK",
        "............KMDDRROOOOOK",
        "............KMDDRRWWWWWK",
        ".............KMDRROOOOOK",
        ".............KMDDRRRRRRK",
        "..............KKDRYYYYYK",
        "................KROOOOK.",
        "................KRWWWWK.",
        ".................KRRRRK.",
        "..................KYYK..",
        "...................KK...",
        "........................",
        "........................",
        "........................",
        "........................",
    )

    private val bomberLeftHalf1 = bomberLeftHalf0.mapIndexed { idx, row ->
        when (idx) {
            4 -> "........KK......KSSMMMMK"
            5 -> ".......KWWK.....KSSMMMMK"
            6 -> ".......KDDKKKKK.KSSMMMMK"
            31 -> "................KROYYOK."
            32 -> "................KRWCCWK."
            else -> row
        }
    }

    // Armored Naval / Highway Dreadnought Cruiser (40x52 symmetric, 2 animated reactor/wake frames, dual turrets, VLS cells)
    private val cruiserLeftHalf0 = listOf(
        "..................KK",
        ".................KLL",
        "................KSSS",
        "...............KSSSM",
        "..............KSSMMM",
        ".............KSSMMWW",
        "............KSSMMWWW",
        "...........KSSMMMDDD",
        "..........KSSMMMMDDD",
        ".........KSSMMMMDDDD",
        "........KSSMMMMDDYYY",
        "........KSSMMMMDYOOY",
        "........KSSMMMMDKKKK",
        ".......KSSMMMMDDABBB",
        ".......KSSMMMMDDABBB",
        "......KSSMMMMDDDASSC",
        "......KSMMMMMDDDARRR",
        "......KSMMMMMDDDARYY",
        "......KSMMMMMDDDADDD",
        "......KSMMMMMDDDNNNN",
        "......KSSMMMMDDDASSC",
        "......KSMMMMMDDDDMMM",
        "......KSMMMMMDDDADDD",
        "......KSMMMMMDDDKKKK",
        "......KSMMMMMDDDCCCC",
        "......KSMMMMMDDDcWWc",
        "......KSMMMMMDDDcccc",
        "......KSMMMMMDDDADDD",
        "......KSMMMMMDDDMMMM",
        "......KSSMMMMDDDYYYM",
        "......KSMMMMMDDDDYYM",
        "......KSMMMMMDDDDDDM",
        "......KSMMMMMDDDRRRD",
        "......KSMMMMMDDDROOR",
        ".......KSSMMMMDDRYYR",
        ".......KSMMMMMDDDDDD",
        ".......KSSMMMMDDDDDD",
        "........KSMMMMMDDMMM",
        "........KSSMMMMDDDDD",
        ".........KSMMMMMDDDD",
        ".........KSSMMMMMDDD",
        "..........KSMMMMMMSS",
        "..........KSSMMMMMSS",
        "...........KSSMMMMMM",
        "............KSSDDDDD",
        ".............KSSDDDD",
        "..............KSSDDD",
        "...............KDDDD",
        "................KCCC",
        ".................KLL",
        "..................KK",
        "....................",
    )

    private val cruiserLeftHalf1 = cruiserLeftHalf0.mapIndexed { idx, row ->
        when (idx) {
            33 -> "......KSMMMMMDDDROWR"
            34 -> ".......KSSMMMMDDRWWR"
            48 -> "................KWWW"
            49 -> ".................KCC"
            else -> row
        }
    }

    // Elite Gold Ace Jet (36x34, forward canards, red/green nav lights, gold/obsidian chevron trim, 2 afterburner frames)
    private val aceFrame0 = listOf(
        "......KK....................KK......",
        ".....KYYK..................KYYK.....",
        ".....KXXK..................KXXK.....",
        "....KYYXXK................KXXYYK....",
        "...KYYYXXK.......KK.......KXXYYYK...",
        "..KYYYYXXXKK....KYYK....KKXXXYYYYK..",
        ".KYYYYYXXXXKKK.KYYYYK.KKKXXXXYYYYYK.",
        "KYYYYYYXXXXRRRRRRRRRRRRRRXXXXYYYYYYK",
        "KRrrYYYXXXXrrrAAAWWAAAxxxXXXXYYYggGK",
        "KWWKYYYXXXXDDAAWWCCWWAAADDXXXXYYYKWW",
        ".KKK.KXXDDDDDCCCCCCCCCCDDDDDXXK.KKK.",
        ".....KXXDDDCCCCWWWWWWCCCCDDDXXK.....",
        "......KXDDDCCCccccccccCCCDDDXK......",
        "......KXXDDDAAAALLLLAAAADDDXXK......",
        ".......KXXDDDDNNNNNNNNDDDDXXK.......",
        ".......KYYXXDDDDXXXXDDDDXXYYK.......",
        "........KYYXXXXDDDDDDXXXXYYK........",
        "........KYYXXRRRRRRRRRRXXYYK........",
        ".........KYYrrOOOOOOOOrrYYK.........",
        "..........KXXOOYYYYYYOOXXK..........",
        "...........KXXOYWWWWYOXXK...........",
        "...........KRRROWWWWORRRK...........",
        "............KRRROWWORRRK............",
        ".............KYYOOOOYYK.............",
        "..............KYYOOYYK..............",
        "...............KYYYYK...............",
        "................KYYK................",
        ".................KK.................",
        "....................................",
        "....................................",
        "....................................",
        "....................................",
        "....................................",
        "....................................",
    ).map { it.replace('x', 'r') }

    private val aceFrame1 = aceFrame0.mapIndexed { idx, row ->
        when (idx) {
            21 -> "...........KRRROWCCWORRRK..........."
            22 -> "............KRRROWWORKKK............"
            23 -> ".............KYYOYYOYYK............."
            25 -> "...............KWWWWK..............."
            else -> row
        }
    }

    // --- BOSS 1: POSEIDON DREADNOUGHT (64x44 symmetric) ---
    private val boss1Phase1LeftHalf = listOf(
        "...........................KKKKK",
        ".........................KKMMMMM",
        ".......................KKSSSSSSM",
        "...........KKKK......KKSSMMMMMMM",
        "..........KMMMMK....KSSMMDDDDDDD",
        ".........KSSSSMMK..KSSMMDDYYYYDD",
        "........KSSMMMMMMKKSSMMDDDYYRRDD",
        "....KKKKSSMMMMMMSSSSMMDDKKKKKKKK",
        "...KBBBBSSMMDDDDMSSSMMDDBBBBBBBB",
        "..KBBBBBSSMDDDDDDSSSMMDDBBBBLLBB",
        ".KRRBBBBSSMDDYYDDSSSMMDDSSSSSSSS",
        ".KYYBBBBSSMDDDDDDSSSMMDDSSCCCCCS",
        "KSSSMMMMSSMDDDDDDSSSMMDDSScWWWWc",
        "KSSMMMMMSSMMDDDDMSSSMMDDSMcCCCCc",
        "KSSDDDDMSSSMMMMMMSSSMMDDSSDDDDDS",
        "KSSDDDDMSSSMDDDDMSSSMMDDSSNNNNNS",
        "KSSYYDDMSSMMDDYYDSSSMMDDSSYYYYYS",
        "KSSDDDDMSSMDDDDDDSSSMMDDSSRRRRRS",
        "KSSMMMMMSSMDDDDDDSSSMMDDSSMMMMMS",
        ".KSSMMMMSSMMDDDDMSSSMMDDSMMMMMMS",
        ".KSSSSSSSMMMMMMMMMSSMMDDSSDDDDDS",
        "..KBBBBBBSSSSSSSSSSSMMDDSSDDDDDS",
        "..KBBBBBBBBSSMMMMSSSMMDDSSSSSSSS",
        "...KKKKKKKKSSMMMMSSSMMDDSSCCCCCS",
        "..........KSSDDDDSSSMMDDSScWWWWc",
        "..........KSSDDDDSSSMMDDSMcCCCCc",
        "...........KSSDDSSSMMMDDSSDDDDDS",
        "...........KSSSSSSSMMMDDSSRRRRRS",
        "............KSSSSSSMMMMDSSYYYYYS",
        ".............KMMMMMMDDDDSSDDDDDS",
        "..............KMMMMMDDDDSSMMMMMS",
        "...............KDDDDDDDDDDDDDDDS",
        "................KDDDDDDDDDDDDDDS",
        ".................KSSDDDDDDDDDDDS",
        "..................KSSDDDDDDDDDDS",
        "...................KSSDDDDDDDDDS",
        "....................KSSDDDDDDDDS",
        ".....................KSSDDDDDDDS",
        "......................KSSDDDDDDS",
        ".......................KSSDDDDDS",
        "........................KSSDDDDS",
        ".........................KSSSSSS",
        "..........................KKKKKK",
        "................................",
    )

    private val boss1Phase2LeftHalf = listOf(
        "...........................KKKKK",
        ".........................KKMMMMM",
        ".......................KKRRRRRRM",
        "...........KKKK......KKRRMMMMMMM",
        "..........KMMMMK....KRRMMDDDDDDD",
        ".........KRRRRMMK..KRRMMDDYYYYDD",
        "........KRRMMMMMMKKRRMMDDDYYOODD",
        "....KKKKRRMMMMMMRRRRMMDDKKKKKKKK",
        "...KOOOOSSMMDDDDMRRRMMDDOOOOOOOO",
        "..KOOOOOSSMDDDDDDRRRMMDDOOOOYYOO",
        ".KRRBBBBSSMDDYYDDRRRMMDDSSSSSSSS",
        ".KYYBBBBSSMDDDDDDRRRMMDDSSYYYYYS",
        "KSSSMMMMSSMDDDDDDRRRMMDDSSYWWWWY",
        "KSSMMMMMSSMMDDDDMRRRMMDDSMYOOOOY",
        "KSSDDDDMSSSMMMMMMRRRMMDDSSOOOOOS",
        "KSSDDDDMSSSMDDDDMRRRMMDDSSWWWWWS",
        "KSSYYDDMSSMMDDYYDRRRMMDDSSWWWWWS",
        "KSSDDDDMSSMDDDDDDRRRMMDDSSOOOOOS",
        "KSSMMMMMSSMDDDDDDRRRMMDDSSRRRRRS",
        ".KSSMMMMSSMMDDDDMRRRMMDDSMMMMMMS",
        ".KSSSSSSSMMMMMMMMMRRMMDDSSDDDDDS",
        "..KOOOOOOSSSSSSSSSSSMMDDSSDDDDDS",
        "..KOOOOOOOOSSMMMMSSSMMDDSSSSSSSS",
        "...KKKKKKKKSSMMMMSSSMMDDSSYYYYYS",
        "..........KSSDDDDSSSMMDDSSOOOOOS",
        "..........KSSDDDDSSSMMDDSMRRRRMS",
        "...........KSSDDSSSMMMDDSSDDDDDS",
        "...........KSSSSSSSMMMDDSSRRRRRS",
        "............KSSSSSSMMMMDSSYYYYYS",
        ".............KMMMMMMDDDDSSDDDDDS",
        "..............KMMMMMDDDDSSMMMMMS",
        "...............KDDDDDDDDDDDDDDDS",
        "................KDDDDDDDDDDDDDDS",
        ".................KRRDDDDDDDDDDDS",
        "..................KRRDDDDDDDDDDS",
        "...................KRRDDDDDDDDDS",
        "....................KRRDDDDDDDDS",
        ".....................KRRDDDDDDDS",
        "......................KRRDDDDDDS",
        ".......................KRRDDDDDS",
        "........................KRRDDDDS",
        ".........................KRRRRRS",
        "..........................KKKKKK",
        "................................",
    )

    // --- BOSS 2: VALKYRIE B-99 FLYING WING (68x42 symmetric) ---
    private val boss2Phase1LeftHalf = listOf(
        ".............................KKKKK",
        "...........................KKPPPPP",
        ".........................KKSSPPPPP",
        ".......................KKSSMMMMMMM",
        ".....................KKSSMMDDDDDDD",
        "...................KKSSMMDDPPPPPPD",
        ".................KKSSMMDDPPDDDDPPD",
        "...............KKSSMMDDPPDDYYYYDDP",
        ".............KKSSMMDDPPDDDDDDDDDDP",
        "...........KKSSMMDDPPDDSSSSSSSSSSP",
        ".........KKSSMMDDPPDDSSDDDDDDDDDDS",
        ".......KKSSMMDDPPDDSSDDCCCCCCCCCCS",
        ".....KKSSMMDDPPDDSSDDCCccccccccccS",
        "...KKRRMMDDPPDDSSMMDDCCcWWWWWWWWcS",
        "..KYYRRMMDDPPDDSSMMDDCCcWWWWWWWWcS",
        ".KRRRRRMMDDPPDDSSMMDDCCccccccccccS",
        "KPPPPPPDDDDPPDDSSMMDDSSDDDDDDDDDDS",
        "KppppppDDDDPPDDSSMMDDSSNNNNNNNNNNS",
        "KDDDDDDDDDDPPDDSSMMDDSSSSSSSSSSSSS",
        ".KKKKKDDDDDPPDDSSMMDDSSMMMMMMDDDDD",
        "......KKKKKPPDDSSMMDDSSMMMMMMDDDDD",
        "...........KKKKSSMMDDSSDDDDDDDDDDD",
        "...............KKSSMMDDRRRRRRRRRRD",
        ".................KKSSDDRRYYYYYYRRD",
        "...................KKSSRRRRRRRRRRD",
        ".....................KKSSDDDDDDDDD",
        ".......................KKSSDDDDDDD",
        ".........................KKSSDDDDD",
        "...........................KKSSDDD",
        ".............................KKSSS",
        "...............................KKK",
        "..................................",
    )

    private val boss2Phase2LeftHalf = listOf(
        ".............................KKKKK",
        "...........................KKRRRRR",
        ".........................KKYYRRRRR",
        ".......................KKSSMMMMMMM",
        ".....................KKSSMMDDDDDDD",
        "...................KKSSMMDDRRRRRRD",
        ".................KKSSMMDDRRDDDDPPD",
        "...............KKSSMMDDRRDDYYYYDDP",
        ".............KKSSMMDDRRDDDDDDDDDDP",
        "...........KKSSMMDDRRDDSSSSSSSSSSP",
        ".........KKSSMMDDRRDDSSDDDDDDDDDDS",
        ".......KKSSMMDDRRDDSSDDYYYYYYYYYYS",
        ".....KKSSMMDDRRDDSSDDYYOOOOOOOOOOS",
        "...KKOOMMDDRRDDSSMMDDYOWWWWWWWWWOS",
        "..KYYOOMMDDRRDDSSMMDDYOWWWWWWWWWOS",
        ".KOOOOOMMDDRRDDSSMMDDYYOOOOOOOOOOS",
        "KRRRRRRDDDDRRDDSSMMDDSSDDDDDDDDDDS",
        "KrrrrrrDDDDRRDDSSMMDDSSNNNNNNNNNNS",
        "KDDDDDDDDDDRRDDSSMMDDSSSSSSSSSSSSS",
        ".KKKKKDDDDDRRDDSSMMDDSSMMMMMMDDDDD",
        "......KKKKKRRDDSSMMDDSSMMMMMMDDDDD",
        "...........KKKKSSMMDDSSDDDDDDDDDDD",
        "...............KKSSMMDDRRRRRRRRRRD",
        ".................KKSSDDRRYYYYYYRRD",
        "...................KKSSRRRRRRRRRRD",
        ".....................KKSSDDDDDDDDD",
        ".......................KKSSDDDDDDD",
        ".........................KKSSDDDDD",
        "...........................KKSSDDD",
        ".............................KKSSS",
        "...............................KKK",
        "..................................",
    )

    // --- BOSS 3: OMEGA SERAPHIM DRAGON MECH (68x48 symmetric) ---
    private val boss3Phase1LeftHalf = listOf(
        "............................KKKKKK",
        "..........................KKRRRRRR",
        "........................KKYYRRRRRR",
        "............KKKK......KKYYRRMMMMMM",
        "...........KYYYYK....KYYRRMMDDDDDD",
        "..........KYYRRYYK..KYYRRMDDPPPPPP",
        ".........KYYRRRRRYKKYYRRMDDPPDDDDP",
        "....KKKKKYYRRRRRRRKYYRRMDDPPDDYYYP",
        "...KRRRRRYYRRDDDRRKYYRRMDDPPDDDDDP",
        "..KRRRRRRYYRRDDDRRKYRRRMDDSSSSSSSS",
        ".KYYRRRRRYYRRDDDRRKYRRRMDDSSDDDDDS",
        ".KYYRRRRRYYRRDDDRRKYRRRMDDSSCCCCCS",
        "KRRRRrrrrYYRRDDDRRKYRRRMDDSScWWWWc",
        "KDDDDDDDDYYRRDDDRRKYRRRMDDSSDDDDDS",
        "KDDDDYYYYYYRRDDDRRKYRRRMDDSSRRRRRS",
        ".KKKKDDDDDDSSMMMMMKYRRRMDDSSRYYYYR",
        ".....KKKKKKSSMMMMMKYRRRMDDSSRWWWWY",
        "..........KSSDDDDDKYRRRMDDSSRYYYYR",
        "..........KSSDDDDDKYRRRMDDSSRRRRRS",
        "...........KSSDDDDKYRRRMDDSSDDDDDS",
        "...........KSSMMMMKYRRRMDDSSMMMMMS",
        "............KSSMMMKYRRRMDDSSDDDDDS",
        ".............KSSMMKYRRRMDDSSCCCCCS",
        "..............KSSMKYRRRMDDSScccccS",
        "...............KSSKYRRRMDDSSDDDDDS",
        "................KKKYRRRMDDSSRRRRRS",
        "..................KRRRRRDDDDYYYYYS",
        "...................KRRRRDDDDDDDDDS",
        "....................KRRRDDDDDDDDDS",
        ".....................KRRDDDDDDDDDS",
        "......................KRRDDDDDDDDS",
        ".......................KRRDDDDDDDS",
        "........................KRRDDDDDDS",
        ".........................KRRDDDDDS",
        "..........................KRRDDDDS",
        "...........................KRRRRRS",
        "............................KKKKKK",
        "..................................",
    )

    private val boss3Phase2LeftHalf = listOf(
        "............................KKKKKK",
        "..........................KKYYYYYY",
        "........................KKOOYYYYYY",
        "............KKKK......KKOORRMMMMMM",
        "...........KYYYYK....KOORRMMDDDDDD",
        "..........KYYOOYYK..KOORRMDDYYYYYY",
        ".........KYYOOOOOYKKOORRMDDYYDDDDY",
        "....KKKKKYYOOOOOOOKOORRMDDYYDDWWWY",
        "...KOOOOOYYOODDDDOKOORRMDDYYDDDDDY",
        "..KOOOOOOYYOODDDDOKOORRMDDSSSSSSSS",
        ".KYYOOOOOYYOODDDDOKOORRMDDSSDDDDDS",
        ".KYYOOOOOYYOODDDDOKOORRMDDSSYYYYYS",
        "KOOOOooooYYOODDDDOKOORRMDDSSOOOOOS",
        "KDDDDDDDDYYOODDDDOKOORRMDDSSWWWWWS",
        "KDDDDYYYYYYOODDDDOKOORRMDDSSWWWWWS",
        ".KKKKDDDDDDSSMMMMMKOORRMDDSSOOOOOS",
        ".....KKKKKKSSMMMMMKOORRMDDSSWWWWWS",
        "..........KSSDDDDDKOORRMDDSSOOOOOS",
        "..........KSSDDDDDKOORRMDDSSRRRRRS",
        "...........KSSDDDDKOORRMDDSSDDDDDS",
        "...........KSSMMMMKOORRMDDSSMMMMMS",
        "............KSSMMMKOORRMDDSSDDDDDS",
        ".............KSSMMKOORRMDDSSYYYYYS",
        "..............KSSMKOORRMDDSSOOOOOS",
        "...............KSSKOORRMDDSSDDDDDS",
        "................KKKOORRMDDSSRRRRRS",
        "..................KOOOOODDDDYYYYYS",
        "...................KOOOODDDDDDDDDS",
        "....................KOOODDDDDDDDDS",
        ".....................KOODDDDDDDDDS",
        "......................KOODDDDDDDDS",
        ".......................KOODDDDDDDS",
        "........................KOODDDDDDS",
        ".........................KOODDDDDS",
        "..........................KOODDDDS",
        "...........................KOOOOOS",
        "............................KKKKKK",
        "..................................",
    )

    // --- BOSS 4: TITAN BEHEMOTH SIEGE FORTRESS (68x38 symmetric) ---
    private val boss4Phase1LeftHalf = listOf(
        ".......................KKKKKKKKKKK",
        ".....................KKggggggggggg",
        "....................KggSSSSSSSSSSS",
        ".......KKKKK.......KggSSMMMMMMMMMM",
        "......KDDDDDK.....KggSSMMDDYYYYYYD",
        ".....KDDYYYDDK...KggSSMMDDYOOOOOYD",
        "....KDDYDDDYDDK.KggSSMMDDYODDDDDYD",
        "..KKKDDYDDDYDDKKggSSMMDDSSSSSSSSSS",
        ".KMMMMDDDDDDDDDggSSMMDDSSDDDDDDDDD",
        "KSSMMMMMDDDDDDggSSMMDDSSDDCCCCCCCD",
        "KSSDDDDMMMDDDggSSMMDDSSDDCCcccccCD",
        "KSSDDDDDDMMMDggSSMMDDSSDDCCcWWWWcD",
        "KSSYYDDDDMMMgggSSMMDDSSDDCCcccccCD",
        "KSSYYDDDDMMMgggSSMMDDSSDDCCCCCCCCD",
        "KSSDDDDDDMMMgggSSMMDDSSDDDDDDDDDDD",
        "KSSMMMMMMDDDDggSSMMDDSSDDDDYYYYDDD",
        "KRRRRMMMMDDDDggSSMMDDSSDDDYRRRRRYD",
        "KrrrrMMMMDDDDggSSMMDDSSDDDYRWWWWYD",
        ".KKKKMMMMDDDDggSSMMDDSSDDDYRRRRRYD",
        ".....KKKKDDDDggSSMMDDSSDDDDYYYYDDD",
        "........KDDDDggSSMMDDSSDDDDDDDDDDD",
        "........KMMMMggSSMMDDSSSSSSSSSSSSS",
        ".........KMMMggSSMMDDDDDDDDDDDDDDD",
        "..........KMMggSSMMDDDDYYDDDDDDYYD",
        "...........KMggSSMMDDDDYYDDDDDDYYD",
        "............KggSSMMDDDDDDDDDDDDDDD",
        ".............KgSSMMDDDDDDDDDDDDDDD",
        "..............KSSMMDDDDDDDDDDDDDDD",
        "...............KSSMDDDDDDDDDDDDDDD",
        "................KSMDDDDDDDDDDDDDDD",
        ".................KMDDDDDDDDDDDDDDD",
        "..................KDDDDDDDDDDDDDDD",
        "...................KDDDDDDDDDDDDDD",
        "....................KSSDDDDDDDDDDD",
        ".....................KSSDDDDDDDDDD",
        "......................KSSDDDDDDDDD",
        ".......................KSSSSSSSSSS",
        "........................KKKKKKKKKK",
    )

    private val boss4Phase2LeftHalf = listOf(
        ".......................KKKKKKKKKKK",
        ".....................KKOOOOOOOOOOO",
        "....................KOOSSSSSSSSSSS",
        ".......KKKKK.......KOOSSMMMMMMMMMM",
        "......KDDDDDK.....KOOSSMMDDYYYYYYD",
        ".....KDDYYYDDK...KOOSSMMDDYRRRRRYD",
        "....KDDYRRRYDDK.KOOSSMMDDYRDDDDDRD",
        "..KKKDDYRRRYDDKKOOSSMMDDSSSSSSSSSS",
        ".KMMMMDDDDDDDDDOOSSMMDDSSDDDDDDDDD",
        "KSSMMMMMDDDDDDOOSSMMDDSSDDYYYYYYYD",
        "KSSDDDDMMMDDDOOSSMMDDSSDDYYOOOOOYD",
        "KSSDDDDDDMMMDOOSSMMDDSSDDYOWWWWWOD",
        "KSSYYDDDDMMMOOOSSMMDDSSDDYYOOOOOYD",
        "KSSYYDDDDMMMOOOSSMMDDSSDDYYYYYYYYD",
        "KSSDDDDDDMMMOOOSSMMDDSSDDDDDDDDDDD",
        "KSSMMMMMMDDDDOOSSMMDDSSDDDDWWWWDDD",
        "KRRRRMMMMDDDDOOSSMMDDSSDDDYOOOOOYD",
        "KrrrrMMMMDDDDOOSSMMDDSSDDDYOWWWWOD",
        ".KKKKMMMMDDDDOOSSMMDDSSDDDYOOOOOYD",
        ".....KKKKDDDDOOSSMMDDSSDDDDWWWWDDD",
        "........KDDDDOOSSMMDDSSDDDDDDDDDDD",
        "........KMMMMOOSSMMDDSSSSSSSSSSSSS",
        ".........KMMMOOSSMMDDDDDDDDDDDDDDD",
        "..........KMMOOSSMMDDDDYYDDDDDDYYD",
        "...........KMOOSSMMDDDDYYDDDDDDYYD",
        "............KOOSSMMDDDDDDDDDDDDDDD",
        ".............KOSSMMDDDDDDDDDDDDDDD",
        "..............KSSMMDDDDDDDDDDDDDDD",
        "...............KSSMDDDDDDDDDDDDDDD",
        "................KSMDDDDDDDDDDDDDDD",
        ".................KMDDDDDDDDDDDDDDD",
        "..................KDDDDDDDDDDDDDDD",
        "...................KRRRRRRRRDDDDDD",
        "....................KRRRRRRRDDDDDD",
        ".....................KRRRRRRDDDDDD",
        "......................KRRRRRDDDDDD",
        ".......................KYYYYYYYYYY",
        "........................KKKKKKKKKK",
    )

    // --- BOSS 5: PHANTOM STALKER STEALTH CARRIER (68x36 symmetric) ---
    private val boss5Phase1LeftHalf = listOf(
        "...............................KKK",
        ".............................KKXXX",
        "...........................KKXXPPP",
        ".........................KKXXPPXXX",
        ".......................KKXXPPXXXXX",
        ".....................KKXXPPXXDDDDD",
        "...................KKXXPPXXDDCCCCC",
        ".................KKXXPPXXDDCCccccc",
        "...............KKXXPPXXDDCCccWWWWW",
        ".............KKXXPPXXDDCCccWWWWWWW",
        "...........KKXXPPXXDDDDCCccccccccc",
        ".........KKXXPPXXDDDDDDCCCCCCCCCCC",
        ".......KKXXPPXXDDDDDDDDDDDDDDDDDDD",
        ".....KKXXPPXXDDDDXXPPPPXXDDDDDDDDD",
        "...KKXXCCXXDDDDXXPPPPPPPPXXDDDDDDD",
        "..KXXXXCCXXDDXXPPXXXXXXXXPPXXDDDDD",
        ".KPPPXXXXDDXXPPXXDDDDDDDDXXPPXXDDD",
        "KPPPPXXXXDDXXPPXXDDCCCCCCXXPPXXDDD",
        "KXXXXDDDDDDXXPPXXDDCCCCCCXXPPXXDDD",
        ".KKKKDDDDDDXXPPXXDDDDDDDDXXPPXXDDD",
        ".....KKKKXXXXPPXXXXDDDDXXXXPPXXDDD",
        ".........KKKKPPPPXXXXXXXXPPPPXXDDD",
        ".............KKKKPPPPPPPPXXXXDDDDD",
        ".................KKKKKKKKXXXXDDDDD",
        ".........................KXXXDDDDD",
        "..........................KXXDDDDD",
        "...........................KXDDDDD",
        "............................KDDDDD",
        "...........................KXDDDDD",
        "..........................KXXPPDDD",
        ".........................KXXPPPDDD",
        "........................KXXPPPPDDD",
        ".......................KXXPPPPPDDD",
        "......................KXXXCCCCCCCC",
        ".......................KKKKKKKKKKK",
        "..................................",
    )

    private val boss5Phase2LeftHalf = listOf(
        "...............................KKK",
        ".............................KKXXX",
        "...........................KKXXRRR",
        ".........................KKXXRRXXX",
        ".......................KKXXRRXXXXX",
        ".....................KKXXRRXXDDDDD",
        "...................KKXXRRXXDDYYYYY",
        ".................KKXXRRXXDDYYOOOOO",
        "...............KKXXRRXXDDYYOOWWWWW",
        ".............KKXXRRXXDDYYOOWWWWWWW",
        "...........KKXXRRXXDDDDYYOOOOOOOOO",
        ".........KKXXRRXXDDDDDDYYYYYYYYYYY",
        ".......KKXXRRXXDDDDDDDDDDDDDDDDDDD",
        ".....KKXXRRXXDDDDXXRRRRXXDDDDDDDDD",
        "...KKXXYYXXDDDDXXRRRRRRRRXXDDDDDDD",
        "..KXXXXYYXXDDXXRRXXXXXXXXRRXXDDDDD",
        ".KRRRXXXXDDXXRRXXDDDDDDDDXXRRXXDDD",
        "KRRRRXXXXDDXXRRXXDDRRRRRRXXRRXXDDD",
        "KXXXXDDDDDDXXRRXXDDWWWWWWXXRRXXDDD",
        ".KKKKDDDDDDXXRRXXDDDDDDDDXXRRXXDDD",
        ".....KKKKXXXXRRXXXXDDDDXXXXRRXXDDD",
        ".........KKKKRRRRXXXXXXXXRRRRXXDDD",
        ".............KKKKRRRRRRRRXXXXDDDDD",
        ".................KKKKKKKKXXXXDDDDD",
        ".........................KXXXDDDDD",
        "..........................KXXDDDDD",
        "...........................KXDDDDD",
        "............................KDDDDD",
        "...........................KXDDDDD",
        "..........................KXXRRDDD",
        ".........................KXXRRRDDD",
        "........................KXXRRRRDDD",
        ".......................KXXRRRRRDDD",
        "......................KXXXYYYYYYYY",
        ".......................KKKKKKKKKKK",
        "..................................",
    )

    // --- BOSS 6: SOLAR VANGUARD ORBITAL FLAGSHIP (68x40 symmetric) ---
    private val boss6Phase1LeftHalf = listOf(
        "............................KKKKKK",
        "..........................KKYYYYYY",
        "........................KKWWYYYYYY",
        "............KKKK......KKWWWWMMMMMM",
        "...........KYYYYK....KWWWWMMDDDDDD",
        "..........KYYWWYYK..KWWWWMDDCCCCCC",
        ".........KYYWWWWWYKKWWWWMDDCCDDDDD",
        "....KKKKKYYWWWWWWWKYWWWWMDDCCDDYYY",
        "...KYYYYYYWWDDDDWWKYWWWWMDDCCDDDDD",
        "..KYYYYYYYWWDDDDWWKYWWWWMDDSSSSSSS",
        ".KWWYYYYYYWWDDDDWWKYWWWWMDDSSDDDDD",
        ".KWWYYYYYYWWDDDDWWKYWWWWMDDSSCCCCC",
        "KWWWWyyyyyWWDDDDWWKYWWWWMDDSSccccc",
        "KSSSSSSSSSWWDDDDWWKYWWWWMDDSSDDDDD",
        "KSSSSYYYYYWWDDDDWWKYWWWWMDDSSYYYYY",
        ".KKKKSSSSSSSMMMMMMKYWWWWMDDSSYWWWW",
        ".....KKKKKKSSMMMMMKYWWWWMDDSSYWWWW",
        "..........KSSDDDDDKYWWWWMDDSSYWWWW",
        "..........KSSDDDDDKYWWWWMDDSSYYYYY",
        "...........KSSDDDDKYWWWWMDDSSDDDDD",
        "...........KSSMMMMKYWWWWMDDSSMMMMM",
        "............KSSMMMKYWWWWMDDSSDDDDD",
        ".............KSSMMKYWWWWMDDSSCCCCC",
        "..............KSSMKYWWWWMDDSSccccc",
        "...............KSSKYWWWWMDDSSDDDDD",
        "................KKKYWWWWMDDSSYYYYY",
        "..................KYYYYYYDDDDWWWWW",
        "...................KYYYYYDDDDDDDDD",
        "....................KYYYYDDDDDDDDD",
        ".....................KYYYDDDDDDDDD",
        "......................KYYDDDDDDDDD",
        ".......................KYDDDDDDDDD",
        "........................KSSDDDDDDD",
        ".........................KSSDDDDDD",
        "..........................KSSDDDDD",
        "...........................KSSDDDD",
        "............................KSSDDD",
        ".............................KSSSS",
        "..............................KKKK",
        "..................................",
    )

    private val boss6Phase2LeftHalf = listOf(
        "............................KKKKKK",
        "..........................KKOOOOOO",
        "........................KKYYOOOOOO",
        "............KKKK......KKYYOOMMMMMM",
        "...........KYYYYK....KYYOOMMDDDDDD",
        "..........KYYOOYYK..KYYOOMDDRRRRRR",
        ".........KYYOOOOOYKKYYOOMDDRRDDDDD",
        "....KKKKKYYOOOOOOOKYYOOMDDRRDDWWWW",
        "...KOOOOOYYOODDDDOKYYOOMDDRRDDDDDD",
        "..KOOOOOOYYOODDDDOKYYOOMDDSSSSSSSS",
        ".KYYOOOOOYYOODDDDOKYYOOMDDSSDDDDDD",
        ".KYYOOOOOYYOODDDDOKYYOOMDDSSYYYYYY",
        "KOOOOooooYYOODDDDOKYYOOMDDSSOOOOOO",
        "KSSSSSSSSYYOODDDDOKYYOOMDDSSWWWWWW",
        "KSSSSYYYYYYOODDDDOKYYOOMDDSSWWWWWW",
        ".KKKKSSSSSSSMMMMMMKYYOOMDDSSOOOOOO",
        ".....KKKKKKSSMMMMMKYYOOMDDSSWWWWWW",
        "..........KSSDDDDDKYYOOMDDSSOOOOOO",
        "..........KSSDDDDDKYYOOMDDSSRRRRRR",
        "...........KSSDDDDKYYOOMDDSSDDDDDD",
        "...........KSSMMMMKYYOOMDDSSMMMMMM",
        "............KSSMMMKYYOOMDDSSDDDDDD",
        ".............KSSMMKYYOOMDDSSYYYYYY",
        "..............KSSMKYYOOMDDSSOOOOOO",
        "...............KSSKYYOOMDDSSDDDDDD",
        "................KKKYYOOMDDSSRRRRRR",
        "..................KOOOOODDDDWWWWWW",
        "...................KOOOODDDDDDDDDD",
        "....................KOOODDDDDDDDDD",
        ".....................KOODDDDDDDDDD",
        "......................KODDDDDDDDDD",
        ".......................KODDDDDDDDD",
        "........................KRRDDDDDDD",
        ".........................KRRDDDDDD",
        "..........................KRRDDDDD",
        "...........................KRRDDDD",
        "............................KRRDDD",
        ".............................KYYYY",
        "..............................KKKK",
        "..................................",
    )

    // --- PICKUPS (16x16 Genesis Arcade Badges) ---
    private val powerPickupRows = listOf(
        "..KKKKKKKKKKKK..",
        ".KRRRRRRRRRRRRK.",
        "KRRWWWWWWWWWWrrK",
        "KRWWKKKKKKKKWWrr",
        "KRWKKRRRRRRKKWrr",
        "KRWKRWWWWWWKRWrr",
        "KRWKRWWKKWWKRWrr",
        "KRWKRWWWWWWKRWrr",
        "KRWKRWWKKKKKKWrr",
        "KRWKRWWKKYYYYWrr",
        "KRWKRWWKYYYYYWrr",
        "KRWWKKKKYYYYYYrr",
        "KRYYYYYYYYYYYYrr",
        "KRRrrrrrrrrrrrrK",
        ".KYYYYYYYYYYYYK.",
        "..KKKKKKKKKKKK..",
    )

    private val bombPickupRows = listOf(
        "..KKKKKKKKKKKK..",
        ".KBBBBBBBBBBBBK.",
        "KBBCCCCCCCCCCbbK",
        "KBCCKKKKKKKKCCbb",
        "KBCKKBBBBBBKKCbb",
        "KBCKBWWWWWWBKCbb",
        "KBCKBWWKKWWBKCbb",
        "KBCKBWWWWWWBKCbb",
        "KBCKBWWKKWWBKCbb",
        "KBCKBWWWWWWBKCbb",
        "KBCKBWWKKKKBKCbb",
        "KBCCKKKKKKKKCCbb",
        "KBCLLLLLLLLLLCbb",
        "KBBbbbbbbbbbbbbK",
        ".KCCCCCCCCCCCCK.",
        "..KKKKKKKKKKKK..",
    )

    private val lifePickupRows = listOf(
        "...KKKKKKKKKK...",
        "..KGGGGGGGGGGK..",
        ".KGWWWWWWWWWWgK.",
        "KGWKKGGKKGGKKWgK",
        "KGWKWKKWWKKWKWgK",
        "KGWKWWGGGGWWKWgK",
        "KGWKWWGWWGWWKWgK",
        "KGWKWWGWWGWWKWgK",
        "KGWKWWGGGGWWKWgK",
        "KGWKKYYYYYYKKWgK",
        "KGGKYWWWWWWYKgGK",
        "KGGKYWGGGGWYKgGK",
        ".KGKYYYYYYYYKgK.",
        ".KggKKKKKKKKggK.",
        "..KYYYYYYYYYYK..",
        "...KKKKKKKKKK...",
    )

    private val medalFrame0Rows = listOf(
        "......KKKK......",
        ".....KYYYYK.....",
        "....KYYWWYYK....",
        "...KYYWWWWYYK...",
        "..KKYYWWWWYYKK..",
        ".KYYYYWWWWYYYYK.",
        "KYYYYWWWWWWYYYYK",
        "KYYYYWWWWWWYYYYK",
        "KYYYYOOOOOOYYYYK",
        "KYYYYyOOOOyYYYYK",
        ".KYYYYyOOyYYYYK.",
        "..KKYYYOOYYYKK..",
        "...KYYYYYYYYK...",
        "....KYYyyYYK....",
        ".....KYYYYK.....",
        "......KKKK......",
    )

    private val medalFrame1Rows = listOf(
        "......KKKK......",
        ".....KYYYYK.....",
        ".....KYWWYK.....",
        "....KYYWWYYK....",
        "....KYYWWYYK....",
        "....KYYWWYYK....",
        "....KYYWWYYK....",
        "....KYYWWYYK....",
        "....KYYOOYYK....",
        "....KYYOOYYK....",
        "....KYYOOYYK....",
        "....KYYYYYYK....",
        ".....KYYYYK.....",
        ".....KYyyYK.....",
        ".....KYYYYK.....",
        "......KKKK......",
    )

    // Compiled Sprites (lazy initialized once on first render)
    private val scout0Sprite by lazy { PixelSpriteCompiler.compile(scoutFrame0, commonPalette) }
    private val scout1Sprite by lazy { PixelSpriteCompiler.compile(scoutFrame1, commonPalette) }
    private val interceptor0Sprite by lazy { PixelSpriteCompiler.compileSymmetric(interceptorLeftHalf0, commonPalette) }
    private val interceptor1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(interceptorLeftHalf1, commonPalette) }
    private val chopper0Sprite by lazy { PixelSpriteCompiler.compile(chopperFrame0, commonPalette) }
    private val chopper1Sprite by lazy { PixelSpriteCompiler.compile(chopperFrame1, commonPalette) }
    private val bomber0Sprite by lazy { PixelSpriteCompiler.compileSymmetric(bomberLeftHalf0, commonPalette) }
    private val bomber1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(bomberLeftHalf1, commonPalette) }
    private val cruiser0Sprite by lazy { PixelSpriteCompiler.compileSymmetric(cruiserLeftHalf0, commonPalette) }
    private val cruiser1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(cruiserLeftHalf1, commonPalette) }
    private val ace0Sprite by lazy { PixelSpriteCompiler.compile(aceFrame0, commonPalette) }
    private val ace1Sprite by lazy { PixelSpriteCompiler.compile(aceFrame1, commonPalette) }

    private val boss1P1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(boss1Phase1LeftHalf, commonPalette) }
    private val boss1P2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(boss1Phase2LeftHalf, commonPalette) }
    private val boss2P1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(boss2Phase1LeftHalf, commonPalette) }
    private val boss2P2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(boss2Phase2LeftHalf, commonPalette) }
    private val boss3P1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(boss3Phase1LeftHalf, commonPalette) }
    private val boss3P2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(boss3Phase2LeftHalf, commonPalette) }
    private val boss4P1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(boss4Phase1LeftHalf, commonPalette) }
    private val boss4P2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(boss4Phase2LeftHalf, commonPalette) }
    private val boss5P1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(boss5Phase1LeftHalf, commonPalette) }
    private val boss5P2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(boss5Phase2LeftHalf, commonPalette) }
    private val boss6P1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(boss6Phase1LeftHalf, commonPalette) }
    private val boss6P2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(boss6Phase2LeftHalf, commonPalette) }

    private val powerPickupSprite by lazy { PixelSpriteCompiler.compile(powerPickupRows, commonPalette, generateFlash = false) }
    private val bombPickupSprite by lazy { PixelSpriteCompiler.compile(bombPickupRows, commonPalette, generateFlash = false) }
    private val lifePickupSprite by lazy { PixelSpriteCompiler.compile(lifePickupRows, commonPalette, generateFlash = false) }
    private val medal0Sprite by lazy { PixelSpriteCompiler.compile(medalFrame0Rows, commonPalette, generateFlash = false) }
    private val medal1Sprite by lazy { PixelSpriteCompiler.compile(medalFrame1Rows, commonPalette, generateFlash = false) }

    fun getPlayerSprite(jetType: JetType, bankTilt: Int): CompiledSprite =
        FighterSpriteLibrary.getSprite(jetType, bankTilt)

    fun getEnemySprite(kind: EnemyKind, animFrame: Int): CompiledSprite {
        val f = animFrame % 2 == 0
        return when (EnemyVisualCatalog.specFor(kind).silhouette) {
            EnemySilhouette.SCOUT -> if (f) scout0Sprite else scout1Sprite
            EnemySilhouette.CHOPPER -> if (f) chopper0Sprite else chopper1Sprite
            EnemySilhouette.CRUISER -> if (f) cruiser0Sprite else cruiser1Sprite
            EnemySilhouette.INTERCEPTOR -> if (f) interceptor0Sprite else interceptor1Sprite
            EnemySilhouette.BOMBER -> if (f) bomber0Sprite else bomber1Sprite
            EnemySilhouette.ACE -> if (f) ace0Sprite else ace1Sprite
            EnemySilhouette.GALAGA_BEE -> if (f) GalagaSpriteLibrary.bee0 else GalagaSpriteLibrary.bee1
            EnemySilhouette.GALAGA_BUTTERFLY -> if (f) GalagaSpriteLibrary.butterfly0 else GalagaSpriteLibrary.butterfly1
            EnemySilhouette.GALAGA_BOSS_BUG -> if (f) GalagaSpriteLibrary.bossBug0 else GalagaSpriteLibrary.bossBug1
        }
    }

    fun getBossSprite(kind: BossKind, phase: Int): CompiledSprite {
        ExtendedBossSpriteLibrary.getSprite(kind, phase)?.let { return it }
        MegaBossSpriteLibrary.getSprite(kind, phase)?.let { return it }
        return when (kind) {
            BossKind.POSEIDON_DREADNOUGHT -> if (phase <= 1) boss1P1Sprite else boss1P2Sprite
            BossKind.VALKYRIE_FORTRESS -> if (phase <= 1) boss2P1Sprite else boss2P2Sprite
            BossKind.OMEGA_SERAPHIM -> if (phase <= 1) boss3P1Sprite else boss3P2Sprite
            BossKind.TITAN_BEHEMOTH -> if (phase <= 1) boss4P1Sprite else boss4P2Sprite
            BossKind.PHANTOM_STALKER -> if (phase <= 1) boss5P1Sprite else boss5P2Sprite
            BossKind.SOLAR_VANGUARD -> if (phase <= 1) boss6P1Sprite else boss6P2Sprite
            else -> if (phase <= 1) boss1P1Sprite else boss1P2Sprite
        }
    }

    @Volatile
    var isPreloaded: Boolean = false
        private set

    fun preloadAll() {
        for (enemy in EnemyKind.entries) {
            getEnemySprite(enemy, 0)
            getEnemySprite(enemy, 1)
        }
        for (boss in BossKind.entries) {
            getBossSprite(boss, 1)
            getBossSprite(boss, 2)
        }
        for (pickup in PickupKind.entries) {
            getPickupSprite(pickup, 0)
            getPickupSprite(pickup, 1)
        }
        FighterSpriteLibrary.preloadAll()
        ExtendedBossSpriteLibrary.preloadAll()
        MegaBossSpriteLibrary.preloadAll()
        GalagaSpriteLibrary.preloadAll()
        isPreloaded = true
    }

    fun getPickupSprite(kind: PickupKind, animFrame: Int): CompiledSprite {
        return when (kind) {
            PickupKind.POWER -> powerPickupSprite
            PickupKind.BOMB -> bombPickupSprite
            PickupKind.LIFE -> lifePickupSprite
            PickupKind.MEDAL -> if (animFrame % 2 == 0) medal0Sprite else medal1Sprite
        }
    }
}

package com.example.game.sprites

import com.example.game.model.BossKind

/**
 * 12 additional high-detail symmetric boss pixel-art sprite matrices (4 per campaign),
 * expanding each campaign roster to 10 visually distinct camp-exclusive bosses (30 total).
 * Each matrix defines a 34-pixel left half × 38 rows mirrored to 68×38 via [PixelSpriteCompiler.compileSymmetric].
 */
internal object MegaBossSpriteLibrary {

    private fun phase2Recolor(rows: List<String>, camp: Int): List<String> =
        rows.map { row ->
            when (camp) {
                1 -> row
                    .replace('C', 'Y')
                    .replace('c', 'O')
                    .replace('G', 'O')
                    .replace('g', 'r')
                    .replace('T', 'R')
                    .replace('t', 'd')
                2 -> row
                    .replace('C', 'R')
                    .replace('c', 'r')
                    .replace('Y', 'W')
                    .replace('y', 'O')
                    .replace('H', 'd')
                    .replace('B', 'P')
                else -> row
                    .replace('P', 'Y')
                    .replace('p', 'O')
                    .replace('C', 'Y')
                    .replace('c', 'O')
                    .replace('B', 'R')
                    .replace('b', 'r')
            }
        }

    /** Pads/trims safety guard so symmetric compilation never fails on an unexpected column offset. */
    private fun normalize(rows: List<String>): List<String> =
        rows.map { r ->
            when {
                r.length == 34 -> r
                r.length < 34 -> r.padEnd(34, '.')
                else -> r.substring(0, 34)
            }
        }

    // =========================================================================
    // CAMP 1: VERDANT SHIELD — 4 NEW BOSSES
    // =========================================================================

    // 1. VINE GOLIATH — Articulated bio-mechanical jungle mech with dual pincer arms
    private val vineGoliathP1 = normalize(listOf(
        "..................................",
        "..........KKKKKK........KKKKKK....",
        ".........KGGGGGGK......KSMMMSSK...",
        "........KGGeeeeGGK....KSMDDDDMSKK.",
        ".......KGGeGGGGeeGK..KSMDDSSDDMSSK",
        "......KGGegTTTTgeGGKKSMDDSCCSDDMSS",
        "..KKK.KGGegTYYTgeGGGGSMDDCWWCCDDMS",
        ".KGGGK.KGeGTYYTGeGGGeeSMDCWWCCDDMA",
        "KGGSSGK.KGeGTTGeGGeGGGSMDDCCCCDDMA",
        "KGSWWSGKKGGeeeeGGGeGGgSMDDDDDDDDNA",
        "KGSWWSGGGGGSSSSGGGeGGgSMDDNNNNDDNA",
        "KGSSSDGGGGSSMMSSGGeGGgSMDDYYYYDDMA",
        ".KGGDDGTTSSDDDDSSGGggTSMDDYOOYDDMA",
        "..KKDDGTTSDDDDDDSSGggTSMDDYWWYDDMA",
        "...KDDGTTSDDCCDDSSGggTSMDDYOOYDDMA",
        "..KGGDGTTSSCCCCSSGGggTSMDDYYYYDDMA",
        ".KGGeeGTTTSSSSSSGGGeeTSMDDDDDDDDMA",
        "KGGeeeGGTTTTTTTTGGeeeTSMMMAAAAAMMA",
        "KGeYYeGGGGGGGGGGGGeeeeTTTTDDDDDDMA",
        "KGeYOeGGSSMMMMMMSSGeeeeTTTDDCCCCMA",
        "KGeYYeGGSMDDDDDDMSGeeeeTTTDCWWWWCA",
        ".KGGeeGGSMDDXXDDMSGeeeTTTTDCWWWWCA",
        ".KGGeeGGSMDDXXDDMSGeeTTTTTDDCCCCCA",
        "..KGGGGGGSMDDDDMSGeeTTSSMMDDDDDDMA",
        "..KGeGGGGGSMMMMMSGeeTTSMMDDDDDDDMA",
        ".KGeTTeGGGGSSSSGGeeeTTSMDDDDGGDDMA",
        "KGeTTSTeGGeeeeGGeeeeTTSMDDGGGGDDMA",
        "KGeTSSSeGGeYYeGGeeeTTTSSDDGYYGDDMA",
        "KGeTYYTeGGeOOeGGeeTTTTSSDDGWWGDDMA",
        ".KGeTTTeGGeYYeGGeeTTKKSSDDGYYGDDMA",
        "..KGGGGGGeeeeeGGeeKK..KSDDGGGGDDMA",
        "...KKKK.KGGGGGGGKK....KSDDDDDDDDMA",
        ".........KKKKKKK.......KSSMMMMMSSK",
        "........................KSSDDDDSSK",
        ".........................KGGTTGGGK",
        "..........................KGGGGGGK",
        "...........................KKKKKK.",
        "..................................",
    ))

    // 2. HYDRO STALKER — Sleek twin-catamaran amphibious sub-carrier
    private val hydroStalkerP1 = normalize(listOf(
        "..................................",
        ".....KKK.......................... ",
        "....KCCCK....................KKK..",
        "...KCSWSCK..................KSSSK.",
        "...KCSWSCK.................KSMMMSK",
        "..KTCSSSKTK...............KSMAAAMS",
        "..KTTMMMTKK...............KSMDDAMS",
        ".KTTTAAATTK..............KSMDDCCMS",
        ".KTTDDDDTTK......KKKK....KSMDCWWCS",
        ".KTTDSSDTTK....KKTTTTKK..KSMDCWWCS",
        "KTTTDSSDTTTK..KTTSSSSSTKKKSMDDCCMS",
        "KTTTDCCDTTTK.KTTSMMMMMSSTTSMDDDDMS",
        "KTTTDCWDTTTK.KTTSMDDDDMSSTTSMNNNMS",
        "KTTTDCCDTTTKKKTTSMDXXDMSSTTSMDDDMS",
        "KTTTDDDDTTTGGTTTSMDXXDMSSTTSMYYYMS",
        "KTTDDNNDDTTGGTTTSMDDDDMSSTTSMYOYMS",
        "KTTDYYYYDTTGGTTTSMMMMMSSTTSMMYWYMS",
        "KTTDYOOYDTTGGTTTSSSSSSSTTTSMMYOYMS",
        "KTTDYYYYDTTGGTTTTTTTTTTTTTSMMYYYMS",
        "KTTDDDDDDTTGGGGGGTTTTGGGGTSMDDDDMS",
        "KTTTBBBBTTTGGeeeeGGGGeeeeTSMAAAAMS",
        "KTTTBBBBTTTGGeeeeGGGGeeeeTSMCCCCMS",
        ".KTTbbbbTTTGGGGGGSSSSGGGGTSMCWWWCS",
        ".KTTbbbbTTK.KKKKSSMMSSKKKTSMCWWWCS",
        ".KTTuuuuTTK....KSMDDDMS..KSMCCCCMS",
        "..KTTTTTTK.....KSMDDDMS...KSMDDDMS",
        "..KTTMMTTK.....KSMCCDMK...KSMDDDMK",
        "..KTTDDTTK.....KSMCWDKK...KSSMMSSK",
        "...KTDDTK......KSMCCDK.....KTTTTTK",
        "...KTSSTK......KSMDDDK.....KTTGGTK",
        "...KTSSTK.......KSSSSK......KGGGGK",
        "....KCCK.........KKKK.......KTGWTK",
        "....KCCK.....................KCCCK",
        ".....KK.......................KKK.",
        "..................................",
        "..................................",
        "..................................",
        "..................................",
    ).map { it.trimEnd() })

    // 3. JUNGLE BASTION — Wide hexagonal heavy artillery fortress
    private val jungleBastionP1 = normalize(listOf(
        "..................................",
        "..............KKKKKKKKKKKKKKKKKKKK",
        "...........KKKGGGGGGGGTTTTTTTTGGGG",
        ".........KKGGgSSSSSMMMSSSSSSSSgggg",
        ".......KKGGgSSDDDDDDDDDDDDDDDDSSgg",
        ".....KKGGgSSDDNNNNDDXXXXDDNNNNDDSS",
        "....KGGgSSDDYYYYDDDDSSSSDDDDCCCDDS",
        "...KGGgSSDDYOOOOYDDSSMMSSDDCCWWCDS",
        "..KGGgSSDDYOWWWOYDDSMMMMMSDCCWWCDS",
        ".KGGgSSDDDYOOOOYDDSSDDDDSSDDCCCCDS",
        ".KGeSSDDDDDDYYYYDDDDDDDDDDDDDDDDDS",
        "KGeSSDDAAAMMMMMMMMAAAAAAAAAMMMMMDS",
        "KGeSSDAMDDDDDDDDDDNNNNNNNNDDDDDDMS",
        "KGeSSDAMDCCCCCCDDDDGGGGGGDDYYYYDMS",
        "KGeSSDAMDCWWWWCDDDGGeeeeGGDYOOYDMS",
        "KGeSSDAMDCWWWWCDDDGGeXXeGGDYWWYDMS",
        "KGeSSDAMDCCCCCCDDDGGeXXeGGDYOOYDMS",
        "KGeSSDAMDDDDDDDDDDGGeeeeGGDYYYYDMS",
        "KGeSSDAMMMNNNNMMMMGGGGGGGGDDDDDDMS",
        "KGeSSDDDDDDDDDDDDTTTTTTTTTTSSSSSMS",
        "KGeTTGGGGGGGGGGGGTTSSMMSSSTCCCCCCS",
        "KGeTTGGeeeeeeeGGGTTSSDDSSSTCWWWWCS",
        ".KGeTGGeeYYYYeGGGTTSSDDSSSTCWWWWCS",
        ".KGeTGGeeYOOYeGGGTTSSDDSSSTCCCCCCS",
        "..KGeTGGeYYYYeGGGTTSSMMSSSTDDDDDDS",
        "...KGeTGeeeeeeGGGTTSSSSSSSTNNNNNDS",
        "....KGeGGGGGGGGGGTTTTTTTTTTAAAAADS",
        ".....KKGGGGSSSSSSGGDDDDDDDDMMMMMDS",
        ".......KKGGSSDDSSGGDDCCCCDDSSDDDDS",
        ".........KKGGSSGGKKDDCWWCDDSSYYYDS",
        "...........KKKKKK..KKCCCCDDSSYOYDS",
        ".....................KDDDDDSSYYYDS",
        "......................KSSSSSSDDDDS",
        ".......................KGGTTTTGGGS",
        "........................KGGGGGGGGS",
        ".........................KKKKKKKKK",
        "..................................",
        "..................................",
    ))

    // 4. VERDANT LEVIATHAN — Winged emerald sky-dragon dreadnought
    private val verdantLeviathanP1 = normalize(listOf(
        "..................................",
        ".KKKK.............................",
        "KGGGGKK........................... ",
        "KGGWWGGKK.........................",
        "KGGeSWWGGKK.......................",
        ".KGGeSSWWGGKK............KKKKK....",
        "..KGGeeSSMMGGKK........KKGGGGGKK..",
        "...KGGeeSSMMMGGKK....KKGGTTTTTGGK.",
        "..KKGGGeeSSMMMMGGKKKKGGTTSSSSSTTGK",
        ".KGGGGGGeeSSDDDDGGGGGGGTTSSMMSSSTG",
        "KGGWWGGGGeeSDDDCCDDDDGGTTSSDDCCSTG",
        "KGGSSWGGGGeeSDDCWWCDDGGeTSSDCWWCTG",
        ".KGGSSGGTTTeeSDCCCCDDGGeTSSDCWWCTG",
        "..KGGGGTTSSTeeSDDDDDDGGeTSSDCCCCTG",
        ".KKGGGGTTSSMTeeSMMMMMGGeTSSDDDDDTG",
        "KGGGGGGTTSSDDTeeSDDDDGGeTSSYYYYYTG",
        "KGGYYGGTTSSDDDTeeSDDDGGeTSSYOOOYTG",
        ".KGGOGGTTSSCCDDTeeSSSGGeTSSYOWWYTG",
        "..KGGGGTTSSCWWDDTeeSSGGeTSSYOOOYTG",
        "...KGGGTTSSCCCDDDTeeGGGeTSSYYYYYTG",
        "....KKGGTTSSDDDDDDTeGGGeTSSDDDDDTG",
        ".....KGGTTSSSMMMMMTeGGGeTSSMMMMMTG",
        "......KKGGTTSSSSSSTeGGGeTTSSSSSSTG",
        "........KKGGTTTTTTTeGGGGTTDDDDDDTG",
        "..........KKGGGGGGGeeGGGTTDDCCCCCG",
        "............KKGGeeeeeGGGTTDCWWWWWG",
        "..............KKGeeeeGGGTTDCWWWWWG",
        "................KKGGGGGTTTDDCCCCCG",
        "..................KKGGGTTTDDDDDDDG",
        "....................KGGTTSSMMMMMDG",
        ".....................KGTTSSDDDDDDG",
        "......................KTTSSYYDDDDG",
        ".......................KTTSSWDDDDG",
        "........................KTTSSYYDDG",
        ".........................KTTSSSSDG",
        "..........................KGGGGGGG",
        "...........................KKKKKKK",
        "..................................",
    ).map { it.trimEnd() })

    // =========================================================================
    // CAMP 2: SUNBURST FURY — 4 NEW BOSSES
    // =========================================================================

    // 5. DUNE SCARAB — Heavy golden-carapace walker with twin horned mandibles
    private val duneScarabP1 = normalize(listOf(
        "..................................",
        "...............KKKKKKKKKKKKKKKKKKK",
        "............KKKYYYYYYYYyyyyyYYYYYY",
        "..........KKYYySSSSSSMMHHHHHSSSSSS",
        "........KKYYySSDDDDDDMMHHHHHDDYYYY",
        "..KKK..KYYySSDDHHHHHDDDyyyyyDDYOOY",
        ".KYYYK.KYySSDDHyyyyyHDDyYYYYyDYWWY",
        "KYSSSYKKYySSDDHyYYYYyHDyYOOYyDYOOY",
        "KYSWWSYKYySSDDHyYOOYyHDyYWWYyDYYYY",
        ".KYSSYYKYySSDDHyYYYYyHDyYOOYyDDDDD",
        "..KYYHHKYySSDDHHyyyyyHDyYYYYyDNNNN",
        "...KHHHKYySSDDDDHHHHHDDyyyyyDDMMMM",
        "..KHHyyKyySSDDDDDDDDDDDHHHHHDDCCCC",
        ".KHHyyyKyySSMMMNNNNNMMMSSSSSDDCWWW",
        "KHHyyyyKyySSMDCCCCCCDMSSDDDDDDCWWW",
        "KHyySSyKyySSMDCWWWWCDMSSDDHHDDDCCC",
        ".KHySSyKHHSSMDCCCCCCDMSSDDyyDDDDDD",
        "..KHHyyKHHSSMDDDDDDDDMSSDDYYYYDDDD",
        "...KHHHKHHSSMMMAAAAAMMSSDDYOOOYDDD",
        "..KKHHKKHHHSSSSSSSSSSSSSDDYOWWYDDD",
        ".KyyyyK.KHHHHyyyyyyyyyHHDDYOOOYDDD",
        "KyySSyK..KHHHyyYYYYYyyHHDDYYYYYDDD",
        "KyyWWyK...KHHyyYOOOYyyHHDDDDDDDDDD",
        "KyySSyK....KKHyyYOYyyHHHSSMMMMMMMD",
        ".KyyyyK......KKyyyyyyHHHSSDDDDDDDD",
        "..KHHK........KHHHHHHKKKSSDDCCCCDD",
        ".KHHyK........KHHyyHHK..KSDDCWWCDD",
        "KHHyyK.......KHHyyyyHK...KSDCCCCDD",
        "KHyWWK.......KHyYYYYHK....KSDDDDDD",
        "KHyYYK.......KHyYOOYHK.....KSSMMSS",
        ".KHyHK........KHyYYHHK......Kyyyyy",
        "..KHHK........KHHHHHK........KYYYY",
        "...KK..........KKKKK..........KKKK",
        "..................................",
        "..................................",
        "..................................",
        "..................................",
        "..................................",
    ))

    // 6. MIRAGE STRIKER — Forward-swept razor stealth holographic jet
    private val mirageStrikerP1 = normalize(listOf(
        "..................................",
        "................................KK",
        "..............................KKSS",
        ".............................KSSWW",
        "............................KSMMWW",
        "...........................KSMDDSS",
        "..........................KSMDDCCS",
        ".........................KSMDCWWCS",
        "........................KSMDCWWWCS",
        ".......................KSMDDCCCCCS",
        "......................KSMDDDDDDDDS",
        ".....................KSMDDYYYYYYDS",
        "....................KSMDDYOOOOOYDS",
        "...................KSMDDYOWWWWYYDS",
        ".................KKSMDDDYOOOOOOYDS",
        "...............KKYYSMDDDDYYYYYYYDS",
        ".............KKYYyySMDDDDDDDDDDDDS",
        "...........KKYYyyHHSMMMMMNNNNNMMMS",
        ".........KKYYyyHHSSDDDDDDDDDDDDDDS",
        ".......KKYYyyHHSSDDCCCCCCDDDDAAAAS",
        ".....KKYYyyHHSSDDCWWWWWWCCDDCCCCCS",
        "...KKYYyyHHSSSDDCWWWWWWWWCDCWWWWCS",
        "..KYYyyHHSSSDDDDCccccccccCDCWWWWCS",
        ".KYYyHHSSSDDDDDDDDDDDDDDDDCDCCCCCS",
        "KYYHHSSDDDDMMMMMYYYYYMMMMMDDDDDDDS",
        "KYHHSDDDMMXXXXXMYOOOYMXXXXXMMDDDDS",
        "KYHSDDDMXXXXXXXMYOWWYMXXXXXXXMDDDS",
        "KYHSDDDMXXXXXXXMYOOOYMXXXXXXXMDDDS",
        "KCCSDDDMMXXXXXMMYYYYYMMXXXXXMMMDDS",
        "KCCSSDDDDMMMMMKKDDDDDKKMMMMMDDDDDS",
        ".KCCSSDDDDDDKK..KKKKK..KKDDDDDDDDS",
        "..KCCSSDDDKK.............KKSSSSSSS",
        "...KCCSSKK.................KYYYYYY",
        "....KCCK....................KOOOOK",
        ".....KK......................KWWWK",
        "..............................KKK.",
        "..................................",
        "..................................",
    ))

    // 7. SAHARA MONOLITH — Floating stepped ziggurat with levitating wing obelisks
    private val saharaMonolithP1 = normalize(listOf(
        "..................................",
        "....KKK...............KKKKKKKKKKKK",
        "...KYYYK............KKYYYYYYYYYYYY",
        "..KYSWSYK..........KYYHHHHHHHHHHYY",
        "..KYSWSYK.........KYHHyyyyyyyyyyHH",
        ".KYYSSYYYK........KYHySSSSSSSSSSyH",
        ".KYHyyyHHK.......KYYHySDDDDDDDDDSy",
        ".KYHyYyHHK.......KYHHySDDYYYYYDDDS",
        ".KYHyOyHHK......KYYHHySDDYOOOYDDDS",
        ".KYHyYyHHK......KYHHyySDDYOWWYDDDS",
        ".KYHyyyHHK..KK..KYHyyySDDYOOOYDDDS",
        ".KYHCCCHHK.KCCKKKYHyyySDDYYYYYDDDS",
        ".KYHCWCHHKKCWCCKKYHyyySDDDDDDDDDDS",
        ".KYHCWCHHKKCWCCKKYHHHHSDDNNNNNNDDS",
        ".KYHCCCHHK.KCCKKKYHHHHSDDCCCCCCDDs".replace('s', 'S'),
        ".KYHyyyHHK..KK..KYHyyySDDCWWWWCDDS",
        ".KYHDDDHHK......KYHyyySDDCWWWWCDDS",
        ".KYHDDDHHK......KYHyyySDDCCCCCCDDs".replace('s', 'S'),
        ".KYHyyyHHK.......KYHHySDDDDDDDDDDS",
        ".KYHyOyHHK.......KYYHySMMMMMMMMMSy",
        ".KYHyWyHHK........KYHySDDDDDDDDDSy",
        ".KYHyOyHHK........KYHHyyyyyyyyyyHH",
        ".KYHyyyHHK.........KYYHHHHHHHHHHYY",
        ".KYYSSYYYK..........KKYYYyyyyYYYKK",
        "..KYSWSYK.............KHHyyyyHHK..",
        "..KYSWSYK.............KHHyYYyHHK..",
        "...KYYYK..............KHHyOOyHHK..",
        "...KHHHK..............KHHyWWyHHK..",
        "....KHK...............KHHyOOyHHK..",
        "....KHK...............KHHyYYyHHK..",
        ".....K.................KHHyyHHK...",
        ".......................KHHHHHHK...",
        "........................KYYYYK....",
        ".........................KCCK.....",
        "..........................KK......",
        "..................................",
        "..................................",
        "..................................",
    ))

    // 8. SOLAR TYRANT — Massive radial sun-crown flagship with gold reflector petals
    private val solarTyrantP1 = normalize(listOf(
        "..................................",
        "........KKK............KKK........",
        ".......KYYYK..........KYYYK.......",
        "......KYWWWYK........KYYWWYK...KKK",
        ".....KYWOOOWYK......KYYWOOYYK.KYYY",
        "....KYYWOOOWYYK....KYYWOOOOYYKKYWW",
        "...KYYyyOOOyyYYK..KYYyyOOOOyyYYYWY",
        "..KKYYyyHHHyyYYKKKKYYyyHHHHyyYYYYY",
        ".KYYYYyHHHHHyYYYYYYYYyHHHHHHyYYYYY",
        "KYWWYYyHSSSHyYYooooYYyHSSSSHyYoooo",
        "KYOOYYyHSDSSyYoOOOOoYyHSDDDSyYoOOO",
        "KYOOYYyHSDSSyYoOYYOoYyHSDCCSyYoOYY",
        ".KYYYYyHSSSHyYoOYWOoYyHSDCWSyYoOYW",
        "..KKYYyHHHHHyYoOYYOoYyHSDCCSyYoOYY",
        "....KKyHDDDDyYoOOOOoYyHSDDDSyYoOOO",
        "..KKKKyHDDDDyYYooooYYyHSSSSHyYoooo",
        ".KYYYYHHMMMMMYYYYYYYYHHMMMMMHYYYYY",
        "KYWWyyHHDDDDDDDDNNNNNDDDDDDDDHHWWW",
        "KYOOyyHHDDCCCCDDHHHHHDDWWWWDDHHOOW",
        "KYOOyyHHDDCWWCDDHyyyHDWWWWWWWDHOOW",
        ".KYYyyHHDDCWWCDDHyyyHDWWWWWWWDHWWW",
        "..KKyyHHDDCCCCDDHHHHHDDWWWWDDHHYYY",
        "....KKHHDDDDDDDDNNNNNDDDDDDDDHHyyy",
        "..KKKKHHMMMMMSSSSSSSSSSMMMMMMHHyyy",
        ".KooYYHHDDDDDSSDDDDDDSSDDDDDDHHyHH",
        "KoOOYYyHSSSSSSSDYYYYDSSSSSSSSHyyHH",
        "KoOWYYyHSDDDSSSDYOOYDSSSDDDSSHyyHH",
        "KoOOYYyHSDCCSSSDYWWYDSSSCCDSSHyyHH",
        ".KooYYyHSDCCSSSDYOOYDSSSCCDSSHyHHH",
        "..KKYYyHSSSSSSSDYYYYDSSSSSSSSHYYYY",
        "....KKyHHHHHHSSDDDDDDSSHHHHHHYOOOY",
        "......KYYYYYYSSSSSSSSSSYYYYYYYOOWY",
        ".......KYYyyHHHHHHHHHHHHHyyYYYOOOY",
        "........KKK..KYYYYYYYYYYK..KKKYYYY",
        "..............KYYOOOOYYK......KKKK",
        "...............KYYWWYYK...........",
        "................KKKKKK............",
        "..................................",
    ))

    // =========================================================================
    // CAMP 3: CRIMSON ECLIPSE — 4 NEW BOSSES
    // =========================================================================

    // 9. MAGMA DRAKE — Volcanic dragon gunship with scalloped bat-wing radiators
    private val magmaDrakeP1 = normalize(listOf(
        "..................................",
        ".KK...............................",
        "KRRKK.............................",
        "KROORKK........................... ",
        "KRYOORRKK..............KKK........",
        "KRRYOORRRKK...........KRRRK.......",
        ".KRRddOORRRKK........KRROORK......",
        ".KRRXddOORRRRKK.....KRRddOORK.....",
        "KRRXXddYOORRRRRKK..KRRXXddOORK....",
        "KROOXXddYOORdRRRRKKRRXXXXddRRRK...",
        "KRYOOXXddYORddRRRRRRXXSSXXddRRRK..",
        ".KRYOOXXddORdddRRRRXXSMMSXXddRRRK.",
        "..KRRXXdddXXddddRRRXXSMMSXXddRRRRK",
        "..KRRXXOOXXXXddddRRXXSDDSXXddROOOR",
        ".KRRXXOYYOXXXXdddRRXXSCCSXXddROYWR",
        "KRRXXOYYYYOXXXdddRRXXSCWSXXddROYWR",
        "KROOXOYYYYOXXXXddRRXXSCCSXXddROOOR",
        ".KRRXXOYYOXXXXXddRRXXSDDSXXddRRRRK",
        "..KRRXXOOXXXXXXddRRXXSSSSXXddRddRK",
        "...KRRXXXXddXXXddRRXXXXXXXXddRXXRK",
        "..KRRXXddddddXXddRRRXXXXXXXddRXXRK",
        ".KRRXXdRRRRRddXddRRRRRRRRRRddROOOR",
        "KRRXXdRROOORRdddddRRROOOORRRdROYWR",
        "KROXdRROYYOORRddddRROYYYYOORdROYWR",
        ".KRRdRROYYOORRddddRROYYYYOORdROOOR",
        "..KKdRROOORRddKKKKRROOOOOOORdRRRRK",
        "....KdRRRRRddK...KRRRRRRRRRRdRddRK",
        ".....KdddddKK.....KRRddddRRRRdXXRK",
        "......KKKKK........KRRXXXXRRRdXXRK",
        "....................KRRXXSSSSdYYRK",
        ".....................KRRXSMMSdWWRK",
        "......................KRRSDDSdYYRK",
        ".......................KRRSSSdRRRK",
        "........................KRRRRRRRRK",
        ".........................KROOOORK.",
        "..........................KRWWRK..",
        "...........................KKKK...",
        "..................................",
    ).map { it.trimEnd() })

    // 10. PLASMA SENTINEL — Geometric orbital prism laser platform with detached rings
    private val plasmaSentinelP1 = normalize(listOf(
        "..................................",
        "......KKKKK..............KKKKKK...",
        "....KKPPPPPGGK".replace('G', 'P') + "..........KKPPPPPPKK",
        "...KPPWWWWWPPK.........KPPSSSSSSPP",
        "..KPPWCCCCWWPPK.......KPPSSDDDDDSS",
        ".KPPWCC..CCWWPPK.....KPPSSDDPPPPDD",
        ".KPPWC....CWWPPK....KPPSSDDPWWWWPD",
        "KPPWC......CWPPK...KPPSSDDPWCCCCWP",
        "KPPWC..KK..CWPPK..KPPSSDDPWCWWWWCW",
        "KPPWC.KCCK.CWPPK..KPPSSDDPWCWWWWCW",
        "KPPWC.KWWK.CWPPKKKKPPSSDDPWCCCCCCW",
        "KPPWC.KCCK.CWPPPPPPPSSDDDDPPWWWWPP",
        "KPPWC..KK..CWWPPPPPPSSDDDDDDPPPPDD",
        "KPPWC......CWWpppppPSSDDDNNNNNNNDD",
        "KPPWC......CWWpXXXpPSSDDNXXXXXXNDD",
        "KPPWCC....CCWWpXXXpPSSDDNXCCCCXNDD",
        "KPPWWCCCCCCWWPpXXXpPSSDDNXCWWCXNDD",
        ".KPPWWWWWWWWPPpXXXpPSSDDNXCWWCXNDD",
        ".KPPppPPPPppPPpXXXpPSSDDNXCCCCXNDD",
        "..KKppppppppKKpXXXpPSSDDNXXXXXXNDD",
        "....KKKKKKKK..KpppPPSSDDDNNNNNNNDD",
        "..............KPPPPPSSDDDDPPPPPPDD",
        "......KKKKK...KPPSSSSSDDDPPWWWWPPD",
        "....KKCCCCCKK..KPPSSDDDDDPWCCCCWPD",
        "...KCCWWWWCCK...KPPSSDDDDPWCWWCWPD",
        "..KCCWW..WWCCK...KPPSSDDDPWCCCCWPD",
        "..KCCW....WCCK....KPPSSDDPPWWWWPPD",
        "..KCCW....WCCK.....KPPSSDDPPPPPPDD",
        "..KCCWW..WWCCK......KPPSSDDDDDDDSS",
        "...KCCWWWWCCK........KPPSSSSSSSSPP",
        "....KKCCCCCKK.........KKPPPPPPPPKK",
        "......KKKKK.............KKppCCppKK",
        "..........................KWWWWK..",
        "..........................KCCCCK..",
        "...........................KPPK...",
        "............................KK....",
        "..................................",
        "..................................",
    ))

    // 11. BASTION OVERLORD — Brutalist tiered citadel dreadnought with heavy iron rams
    private val bastionOverlordP1 = normalize(listOf(
        "..................................",
        "..KKKKK....KKKKK.....KKKKKKKKKKKKK",
        ".KSSSSSK..KSSSSSK...KDDDDDDDDDDDDD",
        ".KSMMMSK..KSMMMSK..KDDSSSSSSSSSSSD",
        ".KSMAMSK..KSMAMSK..KDSMMMMMMMMMMMS",
        ".KSDDDSK..KSDDDSK.KDSMDDDDDDDDDDDM",
        ".KSNNNSKKKKSDDDSKKKDSMDDXXXXXXXDDM",
        ".KSRRRSSMMSSDDDSSMMSDMDDXRRRRRXDDM",
        "KSSRRRSSMMSSDDDSSMMSDMDDXRROORXDDM",
        "KSMRRRSSDDSSNNNSSDDMDMDDXROWWORXDM",
        "KSMdddSSDDSSRRRSSDDMDMDDXRROORXDDM",
        "KSMXXXSSDDSSRORSSDDMDMDDXRRRRRXDDM",
        "KSMXXXSSDDSSRRRSSDDMDMDDXXXXXXXDDM",
        "KSMdddSSMMSSNNNSSMMMDMDDDDDDDDDDDM",
        "KSMRRRSSMMSSAAASSMMMDMMMNNNNNNNMMM",
        "KSMRRRSSDDDDDDDDDDDDSSDDDDDDDDDDDS",
        "KSMdddSSDDCCCCCCDDDDSSDDPPPPPPPDDs".replace('s', 'S'),
        "KSMXXXSSDDCWWWWCDDDDSSDDPWWWWWPPDS",
        "KSMXXXSSDDCWWWWCDDDDSSDDPWCCCCWPDS",
        "KSMdddSSDDCCCCCCDDDDSSDDPWWWWWPPDS",
        "KSMMMMSSDDDDDDDDDDDDSSDDPPPPPPPDDs".replace('s', 'S'),
        "KSSAAASSMMMNNNNNMMMMSSDDDDDDDDDDDS",
        ".KSDDDSSDDXXXXXXXDDDSSMMAAAAAAAAAM",
        ".KSDDDSSDDXRRRRRXDDDSSMDDDDDDDDDDM",
        ".KSRRRSSDDXROOORXDDDSSMDDYYYYYYDDM",
        ".KSROOSSDDXROWWORXDDSSMDDYOOOOYDDM",
        ".KSRRRSSDDXROOORXDDDSSMDDYOWWWYDDM",
        ".KSDDDSSDDXRRRRRXDDDSSMDDYOOOOYDDM",
        ".KSDDDSSDDXXXXXXXDDDSSMDDYYYYYYDDM",
        ".KSSSSSSDDDDDDDDDDDDSSMDDDDDDDDDDM",
        "..KKKK.KSSMMMMMMMMMMSSSMMMMMMMMMMS",
        ".......KSSDDDDDDDDDDSSSSSSSSSSSSSD",
        "........KRRRRdddRRRRDDDDDDDDDDDDDD",
        "........KROOORRRROOORRRddddRRRRRRR",
        ".........KWWK...KWWK..KROOORRRROOR",
        "..........KK.....KK....KWWK...KWWK",
        "........................KK.....KK.",
        "..................................",
    ))

    // 12. ECLIPSE JUGGERNAUT — Colossal crescent doomsday core with lance spikes
    private val eclipseJuggernautP1 = normalize(listOf(
        "..................................",
        "..........KKKKKK........KKKKKKKKKK",
        ".......KKKRRRRRRKK....KKPPPPPPPPPP",
        ".....KKRRRddddddRRKKKKPPdddddddddd",
        "....KRRddXXXXXXXXddRRPPdXXXXXXXXXX",
        "...KRRdXXSSSSSSSSXXdPPdXSSSSSSSSSS",
        "..KRRdXSMMDDDDDDMMSXdPdXSMDDDDDDDD",
        ".KRRdXSMDDPPPPPPDDMSXdXXSMDDWWWWWW",
        ".KRdXSMDDPPWWWWPPDDMSXXXSMDWCCCCCC",
        "KRRdXSMDDPWWCCWWPDDMSXXXSMDWCCWWWW",
        "KRdXXSMDDPWCCCCWPDDMSXXXSMDWCCWWWW",
        "KRdXXSMDDPWWCCWWPDDMSXXXSMDWCCCCCC",
        "KRdXXSMDDPPWWWWPPDDMSXXXSMDDWWWWWW",
        "KRdXXSMDDDPPPPPPDDDMSXXXSMDDDDDDDD",
        "KRdXXSMDDDDDDDDDDDDMSXXXSMMMNNNNNM",
        "KRdXXSSMMMNNNNNNMMMSSXXXSSDDDDDDDS",
        "KRRdXXSSDDDDDDDDDDSSRRRRSSDDPPPPDS",
        ".KRdXXSSDDYYYYYYDDSRROOORSDDPWWPDS",
        ".KRRdXSSDDYOOOOYDDSROWWORSDDPWCPDS",
        "..KRdXSSDDYOWWWYDDSROWWORSDDPWWPDS",
        "..KRRdSSDDYOOOOYDDSRROOORSDDPPPPDS",
        "...KRdSSDDYYYYYYDDSRRRRRSSDDDDDDDS",
        "...KRRSSDDDDDDDDDDSSdddSSMMSSSSSSM",
        "..KRRRSSMMMAAAAAMMSSXXXSSMDDDDDDDM",
        ".KRRdRSSDDDDDDDDDDSSXXXSMDDRRRRRDM",
        "KRRdXRRSSDDCCCCDDSSXXXXSMDDROOORDM",
        "KROdXRRSSDDCWWCDDSSKXXXSMDDROWWODM",
        "KRWdXRRSSDDCWWCDDSSK.KKSMDDROOORDM",
        "KROdXRRSSDDCCCCDDSSK...KMDDRRRRRDM",
        ".KRdXRRSSDDDDDDDDSSK....KMDDDDDDDM",
        "..KK.KRRSSSSSSSSSSK......KSSSSSSSK",
        "......KRRddddddRRK........KPPPPPPK",
        ".......KRRROOORRK..........KROOORK",
        "........KRROWWOK............KRWWK.",
        ".........KRRRRK..............KRRK.",
        "..........KKKK................KK..",
        "..................................",
        "..................................",
    ))

    // =========================================================================
    // RARE & SECRET ENCOUNTER BOSSES (4)
    // =========================================================================

    // 13. CRIMSON VALKYRIE-X (RARE) — Razor-swept twin-canard crimson supersonic interceptor
    private val crimsonValkyrieXP1 = normalize(listOf(
        "..................................",
        "..............................KKKK",
        ".............................KWWSS",
        "............................KWSSMM",
        "...........................KWSRMDD",
        "...............KKKK.......KWSRRMDD",
        "..............KRRRRK.....KWSRRMMDX",
        ".............KRddddRK...KWSRRMMDDX",
        "............KRdWWWWdRK.KWSRRMDDYYX",
        "...........KRdWCCCCWdRKKWSRRMDDYOX",
        "..........KRdWCWWWWCWdRWSRRMDDYWWX",
        ".........KRdWWCCCCCCWWdRSRRMDDYOOX",
        "....KKKKKKRdWWWWWWWWWWdRSRRMDDYYYX",
        "...KRRRRRRRddddddddddddRSRRMDDDDDX",
        "..KRRddddddSSSSSSSSSSSdRSRRMNNNNNX",
        ".KRRdXXSSMMMDDDDDDDDMMSRSRRMDDDDDX",
        "KRRdXSSMMDDPPPPPPPPPDDMRSRRMDDCCCX",
        "KRdXSSMDDPPWWWWWWWWWPPDRSRRMDCWWWX",
        "KRdXSMDDPPWCCCCCCCCCWPDKSRRMDCWCWX",
        ".KRdXMDDPPWCWWWWWWWCWPDKSSMMDCWWWX",
        "..KRdXMDDPPWCCCCCCCWPDDKSSMMDCCCCC",
        "...KRdXMDDPPWWWWWWWPPDDKSSMMDDDDDX",
        "....KRdXMMDDPPPPPPPDDDKKSSMMMAAAAX",
        ".....KRdXMMDDDDDDDDDDDKKSSMMDDDDDX",
        "......KRdXMMMNNNNNNMMKKKSSMMDRRRRX",
        ".......KRdXXSSSSSSSSKK..KSMDDROOOX",
        "........KRdXXDDDDDDKK...KSMDDROWWX",
        ".........KRdXRRRRRKK.....KMDDROOOX",
        "..........KRdROOORK......KMDDROOOK",
        "...........KRROWWOK.......KMDRRRRK",
        "............KRRRRRK........KDDDDK.",
        ".............KKKKKK.........KKKK..",
        "..............KOOOK...............",
        "..............KWWWK...............",
        "...............KKK................",
        "..................................",
        "..................................",
        "..................................",
    ))

    // 14. ABYSSAL HYDRA APEX (RARE) — Tri-prow deep-sea leviathan battleship with glowing abyssal cores
    private val abyssalHydraApexP1 = normalize(listOf(
        "..................................",
        "........KKKKK............KKKKKKK..",
        ".......KCCCCCK..........KBBBBBBBBB",
        "......KCCWWWCCK........KBBLLLLLLLB",
        ".....KCCWLLLWCcK......KBBLCCCCCCLB",
        "....KCCWLCWWCLcCK....KBBLCCWWWWCCL",
        "...KCCWLCWCCWCLcCK..KBBLCCWCCCCWCL",
        "..KbbCCWLCWWCLcCCbKKBBLCCWCWWWWCWC",
        ".KbbbCCWLCCCCLcCCbbBBLCCWCCCCCCCCW",
        "KbuuubCCWWWWWWcCCCbBLCCWCCWWWWWWCC",
        "KbuSSubCCCCCCCCCCcbBLCCWCWLLLLLLWC",
        "KbuSMSubbbSSSSbbccbBLCCWCWLLLLLLWC",
        ".KbuSMDDbbDDDDbbcbbBLCCWCCWWWWWWCC",
        "..KbuSMDDbNNNNbDDDDLLCCWCCCCCCCCWC",
        "..KbuSMDDDDDDDDDDDDLLCCWCWWWWWWCWC",
        ".KbbuSSMDDCCCCDDDDDLLCCWCCCCCCCCWC",
        "KbbuuSSMDCWWWWCDDDDLLCCWCCYYYYYYCC",
        "KbuSSSMMDCWCCWCDDDDLLCCWCYOOOOOOYC",
        "KbuSMDDMDCWWWWCDDDDKKCCWCYOWWWWOYC",
        ".KbuSMDDMDCCCCDDDDDK.KCCCYOOOOOOYC",
        "..KbuSMDDDDDDDDDDDK...KCCYYYYYYYYC",
        "...KbuSMMMAAAAAMMK.....KCCCCCCCCCC",
        "....KbuSSDDDDDDDK.......KBBBBBBBBB",
        "....KbuSSDDPPDDDK........KBBDDDDDB",
        "...KbuSSDDPWWPDDK.........KBDDDDDB",
        "..KbbuSSDDPCCPDDK..........KBBBBBB",
        ".KbbuuSSDDPWWPDDK...........KCCCK.",
        "KbbuuSSSDDDPPDDDK............KCK..",
        "KbuuSSSSDDDDDDDDK.................",
        ".KbuSSSSSSSSSSSK..................",
        "..KbbuuuuuuuuuK...................",
        "...KbbbCCCCbbbK...................",
        "....KbbCWWCbbK....................",
        ".....KKKCCKKK.....................",
        "........KK........................",
        "..................................",
        "..................................",
        "..................................",
    ))

    // 15. VOID SOVEREIGN (SECRET) — Quantum ring mothership with dark singularity core
    private val voidSovereignP1 = normalize(listOf(
        "..................................",
        "................KKKKKKKKKKKKKK....",
        ".............KKKPPPPPPPPPPPPPPKKKK",
        "...........KKPPddddddddddddddPPPPK",
        ".........KKPPddXXXXXXXXXXXXXXddPPK",
        "........KPPddXXSSSSSSSSSSSSXXddPPK",
        ".......KPPdXXSSDDDDDDDDDDDDSSXXdPK",
        "......KPPdXSSDKKKKKKKKKKKKKKDSSXdK",
        ".....KPPdXSDDKPPPPPWWWWPPPPPKDSXdK",
        "....KPPdXSDKPPWWWWCCCCCCWWWWPPKDSX",
        "...KPPdXSDKPWWCCCCCCCCCCCCCCWWPKDX",
        "..KPPdXSDKPWCWWWWKKKKKKKKWWWWCPKDX",
        ".KPPdXSDKPWCWWKKKPPPPPPPPKKKWWCPKX",
        ".KPdXSDKPWCWWKPPPYYYYYYYYPPPKWWCPK",
        "KPdXXSDKPWCWKPPYYWWWWWWWWYYPPKWCPK",
        "KPdXSDKPPWCWKPYWWCCCCCCCCWWYPKWCPK",
        "KPdXSDKPWCWKPYWCWWWWWWWWWWCYPKWCPK",
        "KPdXSDKPWCWKPYWCWWKKKKKKWWCYPKWCPK",
        "KPdXSDKPWCWKPYWCWKCCCCCCKWCYPKWCPK",
        "KPdXSDKPWCWKPYWCWKCCWWCCKWCYPKWCPK",
        "KPdXSDKPWCWKPYWCWKCCCCCCKWCYPKWCPK",
        "KPdXSDKPWCWKPYWCWWKKKKKKWWCYPKWCPK",
        "KPdXSDKPWCWKPYWCWWWWWWWWWWCYPKWCPK",
        ".KPdXSDKPWCWKPYWWCCCCCCCCWWYPKWCPK",
        ".KPdXSDKPWCWKPPYYWWWWWWWWYYPPKWCPK",
        "..KPdXSDKPWCWWKPPPYYYYYYYYPPPKWCPK",
        "...KPdXSDKPWCWWKKKPPPPPPPPKKKWCPKX",
        "....KPdXSDKPPWCWWWWKKKKKKWWWWCPKDX",
        ".....KPdXSDKPPWWCCCCCCCCCCCCWWPKDX",
        "......KPdXSDKKPPPWWWWWWWWWPPPKDSXd",
        ".......KPdXSSDDKKKKKKKKKKKKKKDSXdK",
        "........KPPdXXSSDDDDDDDDDDDDSSXdPK",
        ".........KKPPddXXSSSSSSSSSSXXddPPK",
        "...........KKPPddddXXXXXXddddPPPK.",
        ".............KKKKPPPPPPPPPPKKKK...",
        ".................KKKKKKKKKK.......",
        "..................................",
        "..................................",
    ))

    // 16. CHRONO SERAPH (SECRET) — Radiant 6-winged hyper-dimensional golden seraph
    private val chronoSeraphP1 = normalize(listOf(
        "..................................",
        "..KKKKK.......................KKKK",
        ".KWWWWWKK...................KKWWWW",
        "KWYYYYYWWKK...............KKWWYYYY",
        "KWYWWWWYYWWKK...........KKWWYYWWWW",
        ".KWYYCCCCYYWWKK.......KKWWYYCCCCCC",
        "..KWYCCCCCCYYWWKK...KKWWYYCCWWWWWW",
        "...KWYYCCCCSSYYWWKKKWWYYCCWCCCCCCC",
        "....KKWYYYYSSDDYYWWWYYCCWCWWYYYYWW",
        "..KKKKWSSYYSSDDSSYYYSSCCWCWYOOOOYW",
        ".KWWWWWWSSSDDDDDDSSSSCWCWYOWWWWWYO",
        "KWYYYYYYSSDDPPPPPDSSSCWCWYOWCCCCWO",
        "KWYCCCCYSSDTPWWWWPDSSCWCWYOWCCCCWO",
        ".KWYCCCYSSDPWCCCCWPDSCWCWYOWWWWWYO",
        "..KWYYYYSSDPWCWWCWPDSCWCWCWYOOOOYW",
        "...KKSSSDDDPWCWWCWPDSCWCWCWWYYYYWW",
        ".KKKKSSDDDDPWCCCCWPDSCWCWCCCCCCCCC",
        "KCCCCSSDDDTPPWWWWPDSSCCWCWCWWWWWWC",
        "KCWWWSSDDDDDPPPPPDDSSCCWCWCCCCCCCC",
        ".KCCWSSDDDDDDDDDDDDSSCCCWCCCCCCCCC",
        "..KCCSSMMMNNNNNNMMMSSCCCCWWWWWWWWC",
        "...KCSSDDDDDDDDDDDDSSCCCCYYYYYYYYC",
        "..KKSSSDDRRRRRRRRDDSSCCCCCOOOOOOOC",
        ".KWWSSDDDRROOOORRDDSSCCCCRRRRRRRRC",
        "KWYYSSDDDROWWWWORDDSSCCCRROWWWWORR",
        "KWYCSSDDDRROOOORRDDSSCCCRROCCCCORR",
        ".KWYSSDDDRRRRRRRRDDSSCCCRROWWWWORR",
        "..KWSSDDDDDDDDDDDDDSSCCCRRRRRRRRRC",
        "...KKSSSDDDDDDDDDDDSSKKKKCCCCCCCC.",
        "....KYYYYSSSSSSSSSSK....KYYYYYYK..",
        ".....KYYOOOOOOYYYYK......KYYYYK...",
        "......KYYWWWWOOYYK........KKKK....",
        ".......KYYYYYYYYK.................",
        "........KYYYYYYK..................",
        ".........KKKKKK...................",
        "..................................",
        "..................................",
        "..................................",
    ))

    private val vineGoliathP1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(vineGoliathP1, SpriteAtlas.commonPalette) }
    private val vineGoliathP2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(phase2Recolor(vineGoliathP1, 1), SpriteAtlas.commonPalette) }
    private val hydroStalkerP1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(hydroStalkerP1, SpriteAtlas.commonPalette) }
    private val hydroStalkerP2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(phase2Recolor(hydroStalkerP1, 1), SpriteAtlas.commonPalette) }
    private val jungleBastionP1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(jungleBastionP1, SpriteAtlas.commonPalette) }
    private val jungleBastionP2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(phase2Recolor(jungleBastionP1, 1), SpriteAtlas.commonPalette) }
    private val verdantLeviathanP1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(verdantLeviathanP1, SpriteAtlas.commonPalette) }
    private val verdantLeviathanP2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(phase2Recolor(verdantLeviathanP1, 1), SpriteAtlas.commonPalette) }

    private val duneScarabP1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(duneScarabP1, SpriteAtlas.commonPalette) }
    private val duneScarabP2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(phase2Recolor(duneScarabP1, 2), SpriteAtlas.commonPalette) }
    private val mirageStrikerP1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(mirageStrikerP1, SpriteAtlas.commonPalette) }
    private val mirageStrikerP2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(phase2Recolor(mirageStrikerP1, 2), SpriteAtlas.commonPalette) }
    private val saharaMonolithP1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(saharaMonolithP1, SpriteAtlas.commonPalette) }
    private val saharaMonolithP2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(phase2Recolor(saharaMonolithP1, 2), SpriteAtlas.commonPalette) }
    private val solarTyrantP1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(solarTyrantP1, SpriteAtlas.commonPalette) }
    private val solarTyrantP2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(phase2Recolor(solarTyrantP1, 2), SpriteAtlas.commonPalette) }

    private val magmaDrakeP1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(magmaDrakeP1, SpriteAtlas.commonPalette) }
    private val magmaDrakeP2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(phase2Recolor(magmaDrakeP1, 3), SpriteAtlas.commonPalette) }
    private val plasmaSentinelP1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(plasmaSentinelP1, SpriteAtlas.commonPalette) }
    private val plasmaSentinelP2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(phase2Recolor(plasmaSentinelP1, 3), SpriteAtlas.commonPalette) }
    private val bastionOverlordP1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(bastionOverlordP1, SpriteAtlas.commonPalette) }
    private val bastionOverlordP2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(phase2Recolor(bastionOverlordP1, 3), SpriteAtlas.commonPalette) }
    private val eclipseJuggernautP1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(eclipseJuggernautP1, SpriteAtlas.commonPalette) }
    private val eclipseJuggernautP2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(phase2Recolor(eclipseJuggernautP1, 3), SpriteAtlas.commonPalette) }

    private val crimsonValkyrieXP1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(crimsonValkyrieXP1, SpriteAtlas.commonPalette) }
    private val crimsonValkyrieXP2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(phase2Recolor(crimsonValkyrieXP1, 2), SpriteAtlas.commonPalette) }
    private val abyssalHydraApexP1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(abyssalHydraApexP1, SpriteAtlas.commonPalette) }
    private val abyssalHydraApexP2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(phase2Recolor(abyssalHydraApexP1, 1), SpriteAtlas.commonPalette) }
    private val voidSovereignP1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(voidSovereignP1, SpriteAtlas.commonPalette) }
    private val voidSovereignP2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(phase2Recolor(voidSovereignP1, 3), SpriteAtlas.commonPalette) }
    private val chronoSeraphP1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(chronoSeraphP1, SpriteAtlas.commonPalette) }
    private val chronoSeraphP2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(phase2Recolor(chronoSeraphP1, 3), SpriteAtlas.commonPalette) }

    fun getSprite(kind: BossKind, phase: Int): CompiledSprite? = when (kind) {
        BossKind.VINE_GOLIATH -> if (phase <= 1) vineGoliathP1Sprite else vineGoliathP2Sprite
        BossKind.HYDRO_STALKER -> if (phase <= 1) hydroStalkerP1Sprite else hydroStalkerP2Sprite
        BossKind.JUNGLE_BASTION -> if (phase <= 1) jungleBastionP1Sprite else jungleBastionP2Sprite
        BossKind.VERDANT_LEVIATHAN -> if (phase <= 1) verdantLeviathanP1Sprite else verdantLeviathanP2Sprite
        BossKind.DUNE_SCARAB -> if (phase <= 1) duneScarabP1Sprite else duneScarabP2Sprite
        BossKind.MIRAGE_STRIKER -> if (phase <= 1) mirageStrikerP1Sprite else mirageStrikerP2Sprite
        BossKind.SAHARA_MONOLITH -> if (phase <= 1) saharaMonolithP1Sprite else saharaMonolithP2Sprite
        BossKind.SOLAR_TYRANT -> if (phase <= 1) solarTyrantP1Sprite else solarTyrantP2Sprite
        BossKind.MAGMA_DRAKE -> if (phase <= 1) magmaDrakeP1Sprite else magmaDrakeP2Sprite
        BossKind.PLASMA_SENTINEL -> if (phase <= 1) plasmaSentinelP1Sprite else plasmaSentinelP2Sprite
        BossKind.BASTION_OVERLORD -> if (phase <= 1) bastionOverlordP1Sprite else bastionOverlordP2Sprite
        BossKind.ECLIPSE_JUGGERNAUT -> if (phase <= 1) eclipseJuggernautP1Sprite else eclipseJuggernautP2Sprite
        BossKind.CRIMSON_VALKYRIE_X -> if (phase <= 1) crimsonValkyrieXP1Sprite else crimsonValkyrieXP2Sprite
        BossKind.ABYSSAL_HYDRA_APEX -> if (phase <= 1) abyssalHydraApexP1Sprite else abyssalHydraApexP2Sprite
        BossKind.VOID_SOVEREIGN -> if (phase <= 1) voidSovereignP1Sprite else voidSovereignP2Sprite
        BossKind.CHRONO_SERAPH -> if (phase <= 1) chronoSeraphP1Sprite else chronoSeraphP2Sprite
        else -> null
    }

    fun preloadAll() {
        for (boss in BossKind.entries) {
            getSprite(boss, 1)
            getSprite(boss, 2)
        }
    }
}

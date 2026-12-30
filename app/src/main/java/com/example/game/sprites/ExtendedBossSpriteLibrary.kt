package com.example.game.sprites

import com.example.game.model.BossKind

/**
 * 12 additional camp-exclusive boss pixel-art sprite matrices (Phase 1 & Phase 2 Overdrive),
 * compiled symmetrically with [PixelSpriteCompiler.compileSymmetric] for crisp 120 FPS rendering.
 */
internal object ExtendedBossSpriteLibrary {

    private fun phase2Recolor(rows: List<String>): List<String> =
        rows.map { row ->
            row
                .replace('C', 'Y')
                .replace('c', 'O')
                .replace('T', 'R')
                .replace('t', 'd')
                .replace('G', 'O')
                .replace('g', 'r')
                .replace('B', 'P')
                .replace('b', 'p')
        }

    // --- CAMP 1 BOSS: CANOPY WYVERN (Jungle Tilt-Rotor Gunship, 68x38) ---
    private val canopyWyvernP1 = listOf(
        "....KKKKKKKKK............KKKKKK...",
        "...KWWWWWWWWWKK.........KGGGGGGK..",
        "..KSSDDDDDDDDSSK.......KGGTTTTGGK.",
        ".KGGDDDDDDDDDDGGK.....KGGTTSSSTTG.",
        "KGGAAKKKKKKKKKAAGGKKKKGGTTSSCCCTTG",
        "KGGAKDDDDDDDDKAAggggggGTTSSCCCCCTG",
        ".KKKDDDDSSDDDDggggggggGTTSSWWWWCTG",
        "....KDDSSSSDDGGeeeeeeeGTTSSCCCCCTG",
        "....KDDSSSSDDGGeeYYYYeGTTSSSTTTTTG",
        "....KDDDDDDDDGGeeYOOYeGTTTTTTTTTTG",
        ".....KKKKKKKGGGGeeeeeeeeTTTTTTTTTG",
        ".........KGGGGGGGGGGGGGGTTTTDDDDDG",
        "........KGGSSMMMMMMMMSSGTTTDDSSSSD",
        ".......KGGSSMMDDDDDDMMSSGTDDSSCCCD",
        "......KGGSSMDCCCCCCCCDMSSGDSSCCWWD",
        ".....KGGSSMDCCWWWWWWCCDMSGDSSCCWWD",
        ".....KGGSSMDDCCccccccCDMSGDSSCCCCD",
        "......KGGSSMDDDDDDDDDDMSSGDSSDDDDD",
        ".......KGGGSSMMNNNNMMSSGGGDSSMMMMD",
        "........KKGGGSSSSSSSSGGGDDSSDDDDDD",
        "..........KKGGGGGGGGGGDDSSDDDDYYYY",
        "............KGGeeeeGGDDSSDDDDYOOOY",
        ".............KGeXXeGGDSSDDDDDYOWWY",
        "..............KGGGGGDSSDDDDDDYOOOY",
        "...............KGGGDDSSDDDDDDDYYYY",
        "................KGGDSSDDDDDDDDDDDD",
        ".................KGSSDDDDDDDDDDDDD",
        "..................KSSDDDDDDDDDDDDD",
        "...................KSSDDDDDDSSDDDD",
        "....................KSSDDDDSSSDDDD",
        ".....................KSSDDSSDDDDDD",
        "......................KSSSSDDDDDDD",
        ".......................KSSDDDDDDDD",
        "........................KSDDDDDDDD",
        ".........................KDDDDDDDD",
        "..........................KGGGGGGG",
        "...........................KKKKKKK",
        "..................................",
    )
    private val canopyWyvernP2 = phase2Recolor(canopyWyvernP1)

    // --- CAMP 1 BOSS: DELTA HYDRA (Tri-Hull River Monitor, 68x38) ---
    private val deltaHydraP1 = listOf(
        "......KKKKK..............KKKKKK...",
        ".....KTTTTTK............KTTTTTTK..",
        "....KTSSSSSTK..........KTTSSSSSTK.",
        "...KTSSDDDSSTK........KTSSDDDDDSTK",
        "...KTSSDDDSSTK..KKKK..KTSSDDCCCDTK",
        "..KTTSSDDDSSTKKTTTTTTKKTSSDCWWCDTK",
        "..KTTSSYYYSSSTTTTSSSTTTTSSDCWWCDTK",
        ".KTTTSSYOYSSSTTTSSMMSSSTTSSCCCCDTK",
        ".KTTTSSSSSSSSTTTSSDDSSSTTSSDDDDDTK",
        ".KTTDDDDDDDDDTTTSSDDSSSTTSSYYYYYDK",
        "KTTTDDDDDDDDDTTTSSDDSSSTTSSYOOOYDK",
        "KTTTDDCCCCCCDDTTSSDDSSSTTSSYOWWYDK",
        "KTTTDDCCWWCCDDTTSSDDSSSTTSSYOOOYDK",
        "KTTTDDCCCCCCDDTTSSDDSSSTTSSYYYYYDK",
        "KTTTDDDDDDDDDDTTSSMMSSSTTSSDDDDDDK",
        ".KTTTDDDDDDDDDTTTSSSSSTTTSSMMMMMDK",
        ".KTTTTTDDDDDDTTTTSSSDDTTTSSDDDDDDK",
        "..KKKKTTTDDTTTTTTSSSDDTTTSSCCDDDDK",
        "......KTTTTTTTTTTSSSDDTTTSSCCWDDDK",
        ".......KTTTTTDDDDSSSDDTTTSSCCWDDDK",
        "........KKKKDDDDDSSSDDTTTSSCCDDDDK",
        "...........KDDDDDSSSDDTTTSSDDDDDDK",
        "............KDDDDSSSDDTTTSSDDDDDDK",
        ".............KDDDSSSDDTTTSSDDDDDDK",
        "..............KDDSSSDDTTTSSDDDDDDK",
        "...............KDSSSDDTTTSSDDDDDDK",
        "................KSSSDDTTTSSDDDDDDK",
        ".................KSSDDTTTSSDDDDDDK",
        "..................KSDDTTTSSDDDDDDK",
        "...................KDDTTTSSDDDDDDK",
        "....................KDTTTSSDDDDDDK",
        ".....................KTTTSSDDDDDDK",
        "......................KTTSSDDDDDDK",
        ".......................KTSSDDDDDDK",
        "........................KSSDDDDDDK",
        ".........................KTTTTTTTK",
        "..........................KKKKKKKK",
        "..................................",
    )
    private val deltaHydraP2 = phase2Recolor(deltaHydraP1)

    // --- CAMP 1 BOSS: TIMBER COLOSSUS (Armored Canopy Airship, 68x38) ---
    private val timberColossusP1 = listOf(
        "....................KKKKKKKKKKKKKK",
        "..................KKGGGGGGGGGGGGGG",
        ".................KGGSSDDDDDDDDDDSS",
        "......KKKKK.....KGGSSDDDDMMMMDDDDD",
        ".....KHHHHHK...KGGSSDDDDMSSSSMDDDD",
        "....KHHYYYHHK.KGGSSDDDDMSCCCCSMDDD",
        "...KHHYYYYYHHKKGGSSDDDDMSCWWCCSMDD",
        "..KHHDDHHHDDHHGGSSDDDDDMSCWWCCSMDD",
        ".KGGGGDDDDDDDGGSSDDDDDDMSCCCCSMDDD",
        "KGGGGGGDDDDDGGSSDDDDDDDDMSSSSMDDDD",
        "KGGSSGGGDDDDGGSSDDHHHHDDMMMMMMDDDD",
        "KGGSSGGGGDDDGGSSDDHYYHDDSSDDDDDDDD",
        "KGGDDDDGGGGGSSSDDDHYYHDDSSCCDDDDDD",
        "KGGYYYYGGGGGSSSDDDHHHHDDSSCCWWDDDD",
        "KGGYOOYGGGGGSSSDDDDDDDDDSSCCWWDDDD",
        "KGGYYYYGGGGGSSSDDDSSSSDDSSCCCCDDDD",
        "KGGDDDDGGGGGSSSDDDSSSSDDSSDDDDDDDD",
        ".KGGGGGGGGGGSSSDDDDDDDDDSSYYYYDDDD",
        "..KKKKKKGGGGSSSDDDMMMMDDSSYOOYDDDD",
        "........KKKKSSSDDDMMMMDDSSYWWYDDDD",
        "...........KSSSDDDDDDDDDSSYOOYDDDD",
        "............KSSDDDDDDDDDSSYYYYDDDD",
        ".............KSSDDDDDDDDSSDDDDDDDD",
        "..............KSSDDDDDDDSSMMMMDDDD",
        "...............KSSDDDDDDSSDDDDDDDD",
        "................KSSDDDDDSSDDDDDDDD",
        ".................KSSDDDDSSDDDDDDDD",
        "..................KSSDDDSSDDDDDDDD",
        "...................KSSDSSDDDDDDDDD",
        "....................KSSSSDDDDDDDDD",
        ".....................KSSSDDDDDDDDD",
        "......................KSSDDDDDDDDD",
        ".......................KSDDDDDDDDD",
        "........................KDDDDDDDDD",
        ".........................KHHHHHHHH",
        "..........................KYYYYYYY",
        "...........................KKKKKKK",
        "..................................",
    )
    private val timberColossusP2 = phase2Recolor(timberColossusP1)

    // --- CAMP 1 BOSS: EMERALD TEMPEST (Verdant Apex Command Carrier, 68x38) ---
    private val emeraldTempestP1 = listOf(
        ".......................KKKKKKKKKKK",
        ".....................KKGGGGGGGGGGG",
        "....................KGGYYYYYYYYYYY",
        "......KKKKK........KGGYSSSSSSSSSSS",
        ".....KGGGGGK......KGGYSSDDDDDDDDDD",
        "....KGGYYYGGK....KGGYSSDCCCCCCCCCC",
        "...KGGYWWWYGGK..KGGYSSDCCWWWWWWWWC",
        "..KGGGYWWWYGGGK.KGGYSSDCCWWWWWWWWC",
        ".KGGGGYYYYYGGGGKKGGYSSDCCCCCCCCCCC",
        "KGGGGGGGGGGGGGGGGGYYSSDDDDDDDDDDDD",
        "KGGSSDDDDDDDDDDGGGYYSSDDMMMMMMMMDD",
        "KGGSSDDDDYYDDDDGGGYYSSDDMSSWWSSSDD",
        "KGGSSDDDYOOYDDDGGGYYSSDDMSSWWSSSDD",
        "KGGSSDDDDYYDDDDGGGYYSSDDMMMMMMMMDD",
        "KGGSSDDDDDDDDDDGGGYYSSDDDDDDDDDDDD",
        "KGGSSSSSSSSSSSSGGGYYSSDDDDYYYYDDDD",
        "KGGGGGGGGGGGGGGGGGYYSSDDDYOOOOYDDD",
        ".KKKKKKKGGGGGGGGGYYYSSDDDYOWWWODDD",
        "........KKKKKKKKGYYYSSDDDYOOOOYDDD",
        "...............KGYYYSSDDDDYYYYDDDD",
        "................KGYYSSDDDDDDDDDDDD",
        ".................KGYSSDDDDCCCCDDDD",
        "..................KYSSDDDDCCCCDDDD",
        "...................KSSDDDDDDDDDDDD",
        "....................KSSDDDDDDDDDDD",
        ".....................KSSDDDDDDDDDD",
        "......................KSSDDDDDDDDD",
        ".......................KSSDDDDDDDD",
        "........................KSSDDDDDDD",
        ".........................KSSDDDDDD",
        "..........................KSSDDDDD",
        "...........................KSSDDDD",
        "............................KSSDDD",
        ".............................KGGGG",
        "..............................KYYY",
        "...............................KKK",
        "..................................",
        "..................................",
    )
    private val emeraldTempestP2 = phase2Recolor(emeraldTempestP1)

    // --- CAMP 2 BOSS: SCORPION SCYTHE (Twin-Pincer Dune Striker, 68x38) ---
    private val scorpionScytheP1 = listOf(
        "....KKKKKKKK......................",
        "...KYYYYYYYYKK....................",
        "..KYYOOOOOOOYYKK..................",
        ".KYYOODDDDDDOOYYK........KKKKKKKK.",
        "KYYOODDDDDDDDOOYYK......KYYYYYYYYK",
        "KYYODDDSSSDDDDOYYK.....KYYOOOOOOYK",
        "KYYODDSSCCSDDDOYYK....KYYODDDDDDYK",
        ".KYYDDSSCCSDDDOYYK...KYYODDSSSDDYK",
        "..KYYDDSSSDDDDOYYKK.KYYOODSSCCSDYK",
        "...KYYDDDDDDDOOYYKKKKYYOODSSWWSDYK",
        "....KYYYYOOOOOOYYKKKYYOOODSSCCSDYK",
        ".....KKKKYYYYYYYYKKKYYOOODSSSSSDYK",
        ".........KYYYYYYYKKKYYOOODDDDDDDYK",
        "..........KYYOOOYKKKYYOOOOYYYYYDYK",
        "...........KYYYYYKKKYYOOOOYOOOYDYK",
        "............KKKKKKKYYYYYYOYOWWYDYK",
        "................KYYYYYYYYOYOOOYDYK",
        ".................KYYDDDDDOYYYYYDYK",
        "..................KYDDDDDDDDDDDDYK",
        "...................KDDDDDDDDDDDDYK",
        "....................KDDSSSSSSSSDYK",
        ".....................KDSCCCCCCSDYK",
        "......................KSCWWWWCSDYK",
        ".......................KCCCCCCSDYK",
        "........................KDDDDDDDYK",
        ".........................KDDDDDDYK",
        "..........................KDDDDDYK",
        "...........................KDDDDYK",
        "............................KDDDYK",
        ".............................KDDYK",
        "..............................KDYK",
        "...............................KYK",
        "................................KK",
        "..................................",
        "..................................",
        "..................................",
        "..................................",
        "..................................",
    )
    private val scorpionScytheP2 = phase2Recolor(scorpionScytheP1)

    // --- CAMP 2 BOSS: SPHINX MONOLITH (Floating Obelisk Citadel, 68x38) ---
    private val sphinxMonolithP1 = listOf(
        ".............................KKKKK",
        "............................KYYYYY",
        "...........................KYYWWWW",
        "..........................KYYWWYYY",
        ".........................KYYWWYHHH",
        "........................KYYWWYHHHH",
        ".......................KYYWWYHHCCC",
        "......................KYYWWYHHCWWW",
        ".....................KYYWWYHHCWWWW",
        "....................KYYWWYHHHCWWWW",
        "...................KYYWWYHHHHHCCCC",
        "..................KYYWWYHHHHHHHHHH",
        ".................KYYWWYHHHDDDDDDDD",
        "................KYYWWYHHHDDDDSSSSS",
        "...............KYYWWYHHHDDDDSCCCCC",
        "..............KYYWWYHHHDDDDSCWWWWW",
        ".............KYYWWYHHHDDDDSCWWWWWW",
        "............KYYWWYHHHDDDDDDSCCCCCC",
        "...........KYYWWYHHHDDDDDDDDSSSSSS",
        "..........KYYWWYHHHDDDDDDDDDDDDDDD",
        ".........KYYWWYHHHDDDDYYYYYDDDDDDD",
        "........KYYWWYHHHDDDDYOOOOOYDDDDDD",
        ".......KYYWWYHHHDDDDDYOWWWOYDDDDDD",
        "......KYYWWYHHHDDDDDDYOOOOOYDDDDDD",
        ".....KYYWWYHHHDDDDDDDDYYYYYDDDDDDD",
        "....KYYWWYHHHDDDDDDDDDDDDDDDDDDDDD",
        "...KYYWWYHHHDDDDDDDDSSSSSSSSSSSSSS",
        "..KYYWWYHHHDDDDDDDDDDDDDDDDDDDDDDD",
        ".KYYYYYHHHDDDDDDDDCCCCCCCCCCCCCCCC",
        "KYYYYYHHHDDDDDDDDDCCCCCCCCCCCCCCCC",
        ".KKKKKKKKKKKKKDDDDDDDDDDDDDDDDDDDD",
        "..............KKKKKKKKKKKKKKKKKKKK",
        "..................................",
        "..................................",
        "..................................",
        "..................................",
        "..................................",
        "..................................",
    )
    private val sphinxMonolithP2 = phase2Recolor(sphinxMonolithP1)

    // --- CAMP 2 BOSS: SIROCCO RAIDER (Sandstorm Variable Bomber, 68x38) ---
    private val siroccoRaiderP1 = listOf(
        "...............................KKK",
        ".............................KKYYY",
        "...........................KKYYOOO",
        ".........................KKYYOOYYY",
        ".......................KKYYOOYYDDD",
        ".....................KKYYOOYYDDSSS",
        "...................KKYYOOYYDDSSCCC",
        ".................KKYYOOYYDDSSCCWWW",
        "...............KKYYOOYYDDSSCCWWWWW",
        ".............KKYYOOYYDDSSCCWWWWWWW",
        "...........KKYYOOYYDDDDSSCCCCCCCCC",
        ".........KKYYOOYYDDDDDDSSSSSSSSSSS",
        ".......KKYYOOYYDDDDDDDDDDDDDDDDDDD",
        ".....KKYYOOYYDDDDDDYYYYYDDDDDDDDDD",
        "...KKYYOOYYDDDDDDDYOOOOOYDDDDDDDDD",
        "..KYYYYYYDDDDDDDDDYOWWWOYDDDDDDDDD",
        ".KYYOOOYDDDDDDDDDDYOOOOOYDDDDDDDDD",
        "KYYOOOYDDDDDDDDDDDDYYYYYDDDDDDDDDD",
        "KYYYYYDDDDDDDDDDDDDDDDDDDDDDDDDDDD",
        ".KKKKDDDDDDSSSSSSDDDDDDDDDDSSSSSSD",
        ".....KKKKKKSSMMSSDDDDDDDDDDSSCCSSD",
        "..........KSSMMSSDDDDDDDDDDSSCWWSD",
        "...........KSSSSSDDDDDDDDDDSSCCSSD",
        "............KDDDDDDDDDDDDDDSSSSSSD",
        ".............KDDDDDDDDDDDDDDDDDDDD",
        "..............KDDDDDDDDDDDDDDDDDDD",
        "...............KDDDDDDDDDDDDDDDDDD",
        "................KDDDDDDDDDDDDDDDDD",
        ".................KDDDDDDDDDDDDDDDD",
        "..................KDDDDDDDDDDDDDDD",
        "...................KYYYYYDDDDDDDDD",
        "....................KOOOOODDDDDDDD",
        ".....................KYYYYDDDDDDDD",
        "......................KOOODDDDDDDD",
        ".......................KYYDDDDDDDD",
        "........................KDDDDDDDDD",
        ".........................KKKKKKKKK",
        "..................................",
    )
    private val siroccoRaiderP2 = phase2Recolor(siroccoRaiderP1)

    // --- CAMP 2 BOSS: SUNBURST DREADNOUGHT (Mirage Refinery Sky-Rig, 68x38) ---
    private val sunburstDreadnoughtP1 = listOf(
        "...................KKKKKKKKKKKKKKK",
        ".................KKYYYYYYYYYYYYYYY",
        "................KYYSSSSSSSSSSSSSSS",
        ".....KKKKKK....KYYSSDDDDDDDDDDDDDD",
        "....KOOOOOOK..KYYSSDDDDMMMMMMDDDDD",
        "...KOOYYYYOOKKYYSSDDDDMSSSSSSMDDDD",
        "..KOOYWWWWYOOYYSSDDDDMSCCCCCCSMDDD",
        ".KOOYYWWWWYYOOSSDDDDDMSCWWWWCCSMDD",
        "KOOYYYWWWWYYYSSDDDDDDMSCWWWWCCSMDD",
        "KDDDDDDDDDDDDSSDDDDDDMSCCCCCCSMDDD",
        "KDDSSSSSSSSDDSSDDDDDDDMSSSSSSMDDDD",
        "KDDSCCCCCCSDDSSDDDDDDDDMMMMMMDDDDD",
        "KDDSCWWWWCSDDSSDDYYYYDDDDDDDDDDDDD",
        "KDDSCCCCCCSDDSSDDYOOYDDSSSSSSDDDDD",
        "KDDSSSSSSSSDDSSDDYYYYDDSCCCCSDDDDD",
        "KDDDDDDDDDDDDSSDDDDDDDDSCWWCSDDDDD",
        ".KKKKDDDDDDDDSSDDDDDDDDSCCCCSDDDDD",
        ".....KKKKDDDDSSDDMMMMDDSDDDDDDDDDD",
        "........KDDDDSSDDMMMMDDSDDDDDDDDDD",
        ".........KDDDSSDDDDDDDDSSSSSSSSSSS",
        "..........KDDSSDDDDDDDDDDDDDDDDDDD",
        "...........KDSSDDDDDDDDYYYYYDDDDDD",
        "............KSSDDDDDDDYOOOOOYDDDDD",
        ".............KSDDDDDDDYOWWWOYDDDDD",
        "..............KDDDDDDDYOOOOOYDDDDD",
        "...............KDDDDDDDYYYYYDDDDDD",
        "................KDDDDDDDDDDDDDDDDD",
        ".................KDDDDDDDDDDDDDDDD",
        "..................KDDDDDDDDDDDDDDD",
        "...................KSSDDDDDDDDDDDD",
        "....................KSSDDDDDDDDDDD",
        ".....................KSSDDDDDDDDDD",
        "......................KSSDDDDDDDDD",
        ".......................KSSDDDDDDDD",
        "........................KOOOOOOOOO",
        ".........................KYYYYYYYY",
        "..........................KKKKKKKK",
        "..................................",
    )
    private val sunburstDreadnoughtP2 = phase2Recolor(sunburstDreadnoughtP1)

    // --- CAMP 3 BOSS: CALDERA WYRM (Articulated Magma Cruiser, 68x38) ---
    private val calderaWyrmP1 = listOf(
        "..........................KKKKKKKK",
        "........................KKRRRRRRRR",
        "......................KKRRXXXXXXXX",
        "....................KKRRXXDDDDDDDD",
        ".......KKKK.......KKRRXXDDYYYYYYYY",
        "......KRRRRK....KKRRXXDDYYOOOOOOOO",
        ".....KRRYYRRK..KRRXXDDYYOOWWWWWWWW",
        "....KRRYWWYRRKKRRXXDDYYOOWWWWWWWWW",
        "...KRRRYWWYRRRXXDDDYYOOOOOOOOOOOOO",
        "..KRRRRYYYYRRRXXDDDYYYYYYYYYYYYYYY",
        ".KRRRRDDDDDRRRXXDDDDDDDDDDDDDDDDDD",
        "KRRRRDDDDDDDRRXXDDDDXXXXDDDDDDDDDD",
        "KRRXXDDDDDDDRRXXDDXXRRRRXXDDDDDDDD",
        "KRRXXDDCCCDDRRXXDDXRRRRRRXDDDDDDDD",
        "KRRXXDCWCCD-RRXXDDXRWWWWWRXDDDDDDD",
        "KRRXXDDCCCDDRRXXDDXRRRRRRXDDDDDDDD",
        ".KXXXDDDDDDDRRXXDDXXRRRRXXDDDDDDDD",
        "..KKKDDDDDDDRRXXDDDDXXXXDDDDDDDDDD",
        ".....KKKKKKRRRXXDDDDDDDDDDDDDDDDDD",
        "..........KRRRXXDDDDMMMMMMDDDDDDDD",
        "...........KRRXXDDDDMSSSSMDDDDDDDD",
        "............KRXXDDDDMSCCSMDDDDDDDD",
        ".............KXXDDDDMSCWWSDDDDDDDD",
        "..............KXDDDDMSCCSMDDDDDDDD",
        "...............KDDDDMSSSSMDDDDDDDD",
        "................KDDDMMMMMMDDDDDDDD",
        ".................KDDDDDDDDDDDDDDDD",
        "..................KDDDDDDDDDDDDDDD",
        "...................KRRRRDDDDDDDDDD",
        "....................KRRRRDDDDDDDDD",
        ".....................KRRRRDDDDDDDD",
        "......................KRRRRDDDDDDD",
        ".......................KRRRRDDDDDD",
        "........................KYYYYDDDDD",
        ".........................KOOOODDDD",
        "..........................KRRRRRRR",
        "...........................KKKKKKK",
        "..................................",
    ).map { it.replace('-', 'D') }
    private val calderaWyrmP2 = phase2Recolor(calderaWyrmP1)

    // --- CAMP 3 BOSS: OBSIDIAN BASTION (Heavy Reactor Platform, 68x38) ---
    private val obsidianBastionP1 = listOf(
        "....................KKKKKKKKKKKKKK",
        "..................KKXXXXXXXXXXXXXX",
        "................KKXXPPPPPPPPPPPPPP",
        "..............KKXXPPDDDDDDDDDDDDDD",
        "............KKXXPPDDDDSSSSSSSSSSSS",
        "..........KKXXPPDDDDSSDDDDDDDDDDDD",
        "........KKXXPPDDDDSSDDPPPPPPPPDDDD",
        "......KKXXPPDDDDSSDDPPWWWWWWWWPPDD",
        "....KKXXPPDDDDSSDDPPWWCCCCCCCCWWPD",
        "...KXXXXDDDDSSDDPPWWCCWWWWWWWWCCPD",
        "..KXXPPXDDDDSSDDPPWWCCWWWWWWWWCCPD",
        ".KXXPPPXDDDDSSDDPPWWCCCCCCCCCCCCPD",
        "KXXPPPPXDDDDSSDDPPWWWWWWWWWWWWWWPD",
        "KXXPPPPXDDDDSSDDPPPPPPPPPPPPPPPPPD",
        "KXXXXXXDDDDDSSDDDDDDDDDDDDDDDDDDDD",
        "KXXDDDDDDDDDSSDDDDSSSSSSSSSSSSDDDD",
        "KXXDDYYYYDDDSSDDDDSSDDDDDDDDSSDDDD",
        "KXXDDYOOYDDDSSDDDDSSDDXXXXDDSSDDDD",
        "KXXDDYYYYDDDSSDDDDSSDDXXXXDDSSDDDD",
        ".KXXDDDDDDDDSSDDDDSSSSSSSSSSSSDDDD",
        "..KKXXDDDDDDSSDDDDDDDDDDDDDDDDDDDD",
        "....KKXXDDDDSSDDDDDDDDYYYYDDDDDDDD",
        "......KKXXDDSSDDDDDDDYOOOOYDDDDDDD",
        "........KKXXSSDDDDDDDYOWWOYDDDDDDD",
        "..........KKSSDDDDDDDYOOOOYDDDDDDD",
        "...........KSSDDDDDDDDYYYYDDDDDDDD",
        "............KSSDDDDDDDDDDDDDDDDDDD",
        ".............KSSDDDDDDDDDDDDDDDDDD",
        "..............KSSDDDDDDDDDDDDDDDDD",
        "...............KSSPPPPDDDDDDDDDDDD",
        "................KSSPPPDDDDDDDDDDDD",
        ".................KSSPPDDDDDDDDDDDD",
        "..................KSSPDDDDDDDDDDDD",
        "...................KSSDDDDDDDDDDDD",
        "....................KXXXXXXXXXXXXX",
        ".....................KPPPPPPPPPPPP",
        "......................KKKKKKKKKKKK",
        "..................................",
    )
    private val obsidianBastionP2 = phase2Recolor(obsidianBastionP1)

    // --- CAMP 3 BOSS: INFERNO AEGIS (Crimson Prism Battleship, 68x38) ---
    private val infernoAegisP1 = listOf(
        "...........................KKKKKKK",
        ".........................KKRRRRRRR",
        ".......................KKRRWWWWWWW",
        ".....................KKRRWWCCCCCCC",
        "...................KKRRWWCCcWWWWWW",
        ".................KKRRWWCCccWWWWWWW",
        "...............KKRRWWCCccWWWWWWWWW",
        ".............KKRRWWCCccWWCCCCCCCCC",
        "...........KKRRWWDDDDCCccDDDDDDDDD",
        ".........KKRRWWDDDDDDCCCCDDDDDDDDD",
        ".......KKRRWWDDDDDDDDDDDDDDDDDDDDD",
        ".....KKRRWWDDDDSSSSSSDDDDDDDDSSSSS",
        "...KKRRWWDDDDSSMMMMMMSSDDDDSSCCCCC",
        "..KRRRRDDDDSSMMDDDDDDMMSDDSSCWWWWW",
        ".KRRRXXDDDDSSMDCCCCCCDMSSDSSCWWWWW",
        "KRRRXXXDDDDSSMDCWWWWCCDMSSDSSCCCCC",
        "KXXXDDDDDDDSSMDCCCCCCDMSSDSSDDDDDD",
        ".KKKKDDDDDDSSMMDDDDDDMMSDDSSRRRRRR",
        ".....KKKKDDSSMMMMMMMMMSSDDSSRYYYYR",
        ".........KKSSSSSSSSSSSSSDDSSRWWWWY",
        "..........KDDDDDDDDDDDDDDDSSRYYYYR",
        "...........KDDDDDDDDDDDDDDSSRRRRRR",
        "............KDDDDDDDDDDDDDSSDDDDDD",
        ".............KDDDDDDDDDDDDSSDDDDDD",
        "..............KDDDDDDDDDDDSSDDDDDD",
        "...............KDDDDDDDDDDSSDDDDDD",
        "................KRRRRDDDDDSSDDDDDD",
        ".................KRRRDDDDDSSDDDDDD",
        "..................KRRDDDDDSSDDDDDD",
        "...................KRDDDDDSSDDDDDD",
        "....................KDDDDDSSDDDDDD",
        ".....................KDDDDSSDDDDDD",
        "......................KDDDSSDDDDDD",
        ".......................KDDSSDDDDDD",
        "........................KRRRRRRRRR",
        ".........................KYYYYYYYY",
        "..........................KKKKKKKK",
        "..................................",
    )
    private val infernoAegisP2 = phase2Recolor(infernoAegisP1)

    // --- CAMP 3 BOSS: ECLIPSE OVERLORD (Citadel Core Superweapon, 68x38) ---
    private val eclipseOverlordP1 = listOf(
        "........................KKKKKKKKKK",
        "......................KKRRRRRRRRRR",
        "....................KKRRYYYYYYYYYY",
        ".....KKKKKK.......KKRRYYXXXXXXXXXX",
        "....KRRRRRRK....KKRRYYXXDDDDDDDDDD",
        "...KRRYYYYRRK..KRRYYXXDDSSSSSSSSSS",
        "..KRRYWWWWYRRKKRRYXXDDSSCCCCCCCCCC",
        ".KRRYYWWWWYYRRRRYXDDSSCCWWWWWWWWWW",
        "KRRXXXWWWWXXXRRYXXDDSSCCWWWWWWWWWW",
        "KRRXXDDDDDDXXRRYXXDDSSCCCCCCCCCCCC",
        "KRRXXDDPPDDXXRRYXXDDSSDDDDDDDDDDDD",
        "KRRXXDPWWPDXXRRYXXDDSSDDPPPPPPPPDD",
        "KRRXXDDPPDDXXRRYXXDDSSDDPWWWWWWPDD",
        "KRRXXDDDDDDXXRRYXXDDSSDDPWCCCCWPDD",
        "KRRXXXXXXXXXXRRYXXDDSSDDPWCWWCWPDD",
        ".KRRRRRRRRRRRRRYXXDDSSDDPWCCCCWPDD",
        "..KKKKKKKKRRRRRYXXDDSSDDPWWWWWWPDD",
        "..........KKKKKYXXDDSSDDPPPPPPPPDD",
        "..............KYXXDDSSDDDDDDDDDDDD",
        "...............KXXDDSSDDDDYYYYDDDD",
        "................KXDDSSDDDYOOOOYDDD",
        ".................KDDSSDDDYOWWWODDD",
        "..................KDSSDDDYOOOOYDDD",
        "...................KSSDDDDYYYYDDDD",
        "....................KSSDDDDDDDDDDD",
        ".....................KSSDDDDDDDDDD",
        "......................KSSDDDDDDDDD",
        ".......................KSSDDDDDDDD",
        "........................KSSDDDDDDD",
        ".........................KSSDDDDDD",
        "..........................KSSDDDDD",
        "...........................KSSDDDD",
        "............................KRRRRR",
        ".............................KYYYY",
        "..............................KOOO",
        "...............................KRR",
        "................................KK",
        "..................................",
    )
    private val eclipseOverlordP2 = phase2Recolor(eclipseOverlordP1)

    private val canopyWyvernP1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(canopyWyvernP1, SpriteAtlas.commonPalette) }
    private val canopyWyvernP2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(canopyWyvernP2, SpriteAtlas.commonPalette) }
    private val deltaHydraP1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(deltaHydraP1, SpriteAtlas.commonPalette) }
    private val deltaHydraP2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(deltaHydraP2, SpriteAtlas.commonPalette) }
    private val timberColossusP1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(timberColossusP1, SpriteAtlas.commonPalette) }
    private val timberColossusP2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(timberColossusP2, SpriteAtlas.commonPalette) }
    private val emeraldTempestP1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(emeraldTempestP1, SpriteAtlas.commonPalette) }
    private val emeraldTempestP2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(emeraldTempestP2, SpriteAtlas.commonPalette) }

    private val scorpionScytheP1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(scorpionScytheP1, SpriteAtlas.commonPalette) }
    private val scorpionScytheP2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(scorpionScytheP2, SpriteAtlas.commonPalette) }
    private val sphinxMonolithP1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(sphinxMonolithP1, SpriteAtlas.commonPalette) }
    private val sphinxMonolithP2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(sphinxMonolithP2, SpriteAtlas.commonPalette) }
    private val siroccoRaiderP1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(siroccoRaiderP1, SpriteAtlas.commonPalette) }
    private val siroccoRaiderP2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(siroccoRaiderP2, SpriteAtlas.commonPalette) }
    private val sunburstDreadnoughtP1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(sunburstDreadnoughtP1, SpriteAtlas.commonPalette) }
    private val sunburstDreadnoughtP2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(sunburstDreadnoughtP2, SpriteAtlas.commonPalette) }

    private val calderaWyrmP1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(calderaWyrmP1, SpriteAtlas.commonPalette) }
    private val calderaWyrmP2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(calderaWyrmP2, SpriteAtlas.commonPalette) }
    private val obsidianBastionP1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(obsidianBastionP1, SpriteAtlas.commonPalette) }
    private val obsidianBastionP2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(obsidianBastionP2, SpriteAtlas.commonPalette) }
    private val infernoAegisP1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(infernoAegisP1, SpriteAtlas.commonPalette) }
    private val infernoAegisP2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(infernoAegisP2, SpriteAtlas.commonPalette) }
    private val eclipseOverlordP1Sprite by lazy { PixelSpriteCompiler.compileSymmetric(eclipseOverlordP1, SpriteAtlas.commonPalette) }
    private val eclipseOverlordP2Sprite by lazy { PixelSpriteCompiler.compileSymmetric(eclipseOverlordP2, SpriteAtlas.commonPalette) }

    fun getSprite(kind: BossKind, phase: Int): CompiledSprite? = when (kind) {
        BossKind.CANOPY_WYVERN -> if (phase <= 1) canopyWyvernP1Sprite else canopyWyvernP2Sprite
        BossKind.DELTA_HYDRA -> if (phase <= 1) deltaHydraP1Sprite else deltaHydraP2Sprite
        BossKind.TIMBER_COLOSSUS -> if (phase <= 1) timberColossusP1Sprite else timberColossusP2Sprite
        BossKind.EMERALD_TEMPEST -> if (phase <= 1) emeraldTempestP1Sprite else emeraldTempestP2Sprite
        BossKind.SCORPION_SCYTHE -> if (phase <= 1) scorpionScytheP1Sprite else scorpionScytheP2Sprite
        BossKind.SPHINX_MONOLITH -> if (phase <= 1) sphinxMonolithP1Sprite else sphinxMonolithP2Sprite
        BossKind.SIROCCO_RAIDER -> if (phase <= 1) siroccoRaiderP1Sprite else siroccoRaiderP2Sprite
        BossKind.SUNBURST_DREADNOUGHT -> if (phase <= 1) sunburstDreadnoughtP1Sprite else sunburstDreadnoughtP2Sprite
        BossKind.CALDERA_WYRM -> if (phase <= 1) calderaWyrmP1Sprite else calderaWyrmP2Sprite
        BossKind.OBSIDIAN_BASTION -> if (phase <= 1) obsidianBastionP1Sprite else obsidianBastionP2Sprite
        BossKind.INFERNO_AEGIS -> if (phase <= 1) infernoAegisP1Sprite else infernoAegisP2Sprite
        BossKind.ECLIPSE_OVERLORD -> if (phase <= 1) eclipseOverlordP1Sprite else eclipseOverlordP2Sprite
        else -> null
    }

    fun preloadAll() {
        for (boss in BossKind.entries) {
            getSprite(boss, 1)
            getSprite(boss, 2)
        }
    }
}

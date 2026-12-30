package com.example.game.sprites

/**
 * Classic arcade insectoid (Galaga-inspired) 2-frame animated pixel-art sprites compiled once
 * through PixelSpriteCompiler with crisp metallic sheen, glowing compound eyes, and flapping wings.
 */
object GalagaSpriteLibrary {

    private val galagaPalette: Map<Char, Int> = SpriteAtlas.commonPalette + mapOf(
        'V' to 0xFFD946EF.toInt(), // Vivid electric violet wing
        'v' to 0xFF7E22CE.toInt(), // Deep royal violet shade
        'I' to 0xFF38BDF8.toInt(), // Bright sky-cyan chitin
        'i' to 0xFF0369A1.toInt(), // Deep sapphire chitin
        'E' to 0xFFFF3D00.toInt(), // Glowing compound eye orange-red
        'Z' to 0xFF10B981.toInt(), // Emerald carapace highlight
        'z' to 0xFF047857.toInt(), // Deep jade carapace shade
        'F' to 0xFFFDE047.toInt(), // Bright honey-gold thorax
        'f' to 0xFFCA8A04.toInt(), // Warm gold shadow
    )

    // Bee Alien (24x22 symmetric, wings spread frame 0 & tucked frame 1, pointing down toward player)
    private val beeLeftHalf0 = listOf(
        "......KK....",
        ".....KYYK...",
        "....KYYFK...",
        "KKK.KFFfK.KK",
        "KBBKKFFfKKBB",
        "KBBBBFFfKBBb",
        ".KBBBFFfKbbB",
        "..KBBFFfKbb.",
        "...KBBBBKK..",
        "...KbbYYbK..",
        "..KBBFWWFBK.",
        "..KBBFWEEBK.",
        "..KbbFEEEbK.",
        "...KBFWWFBK.",
        "...KbbFFbK..",
        "....KYYYYK..",
        "....KffKKK..",
        "....KRR.K...",
        "...KRR..K...",
        "...KR.......",
        "............",
        "............",
    )

    private val beeLeftHalf1 = listOf(
        "......KK....",
        ".....KYYK...",
        "....KYYFK...",
        "....KFFfK...",
        "...KKFFfKK..",
        "..KBBFFfKBB.",
        ".KBBBFFfKbbK",
        ".KBBBFFfKbbK",
        "..KBBBBBKK..",
        "...KbbYYbK..",
        "..KBBFWWFBK.",
        "..KBBFWEEBK.",
        "..KbbFEEEbK.",
        "...KBFWWFBK.",
        "...KbbFFbK..",
        "....KYYYYK..",
        "....KffKKK..",
        "....KRR.K...",
        "....KR..K...",
        "....K.......",
        "............",
        "............",
    )

    // Butterfly Alien (26x24 symmetric, wide ornate wings flapping between frame 0 & frame 1)
    private val butterflyLeftHalf0 = listOf(
        "....KK.......",
        "...KRRK...KK.",
        "..KRRRRK.KWWK",
        ".KRRWWWRKKWWK",
        "KRRWYYWRRRWKK",
        "KRRRRRRRRrWK.",
        "KrrRRWWWRrRK.",
        ".KrrRRRRRrK..",
        "..KrrRRrRRK..",
        ".KVVVRRrVVK..",
        "KVVWWRRrVVK..",
        "KVVVRRrRVVK..",
        ".KvvREERvvK..",
        "..KRRWWERRK..",
        "...KRRRRRK...",
        "...KrrfRRK...",
        "....KRRRK....",
        "....KR.RK....",
        "...KRR..K....",
        "...KR...K....",
        ".............",
        ".............",
        ".............",
        ".............",
    )

    private val butterflyLeftHalf1 = listOf(
        ".....KK......",
        "....KRRK..KK.",
        "...KRRRRKKWWK",
        "..KRRWWWRKWWK",
        "..KRRYYWRRWKK",
        "..KRRRRRRrWK.",
        "..KrrRWWWrRK.",
        "...KrrRRRrK..",
        "...KrrRRrRK..",
        "...KVVRRrVK..",
        "..KVVWWRrVK..",
        "..KVVVRRrVK..",
        "...KvvREEvK..",
        "...KRRWWERK..",
        "....KRRRRK...",
        "....KrrfRK...",
        "....KRRRK....",
        "....KR.RK....",
        "....KR..K....",
        "....K...K....",
        ".............",
        ".............",
        ".............",
        ".............",
    )

    // Boss Galaga Crowned Beetle (30x26 symmetric, horned royal crest, wide armored carapace, glowing core)
    private val bossBugLeftHalf0 = listOf(
        "..KK........KK.",
        ".KYYK......KZZK",
        ".KYYYK....KZZZK",
        "..KYYKKKKKZZZGK",
        ".KKGGGGGGGGGGZK",
        "KZZZGGYYYYGGZZK",
        "KZZGGYWWWWYGZZK",
        "KzzGGYCCCCYGzzK",
        "KzzGZZYYYYZZzzK",
        ".KzzZZGGGGZZzK.",
        ".KIIZZGGGGZZIK.",
        "KIIIZZGGCCZZIIK",
        "KIiiZZGCEEGZiiK",
        "KiiZZZZEEERZZiK",
        ".KiiZZGGGGZZiK.",
        "..KZZZGGGGZZK..",
        "..KzZZYYYYZZK..",
        "...KZZYWWYZZK..",
        "...KYYK..KYYK..",
        "..KYYYK..KYYK..",
        "..KRRK....KRRK.",
        ".KRRK......KRK.",
        ".KRK........K..",
        "...............",
        "...............",
        "...............",
    )

    private val bossBugLeftHalf1 = listOf(
        "...KK.......KK.",
        "..KYYK.....KZZK",
        "..KYYYK...KZZZK",
        "..KYYKKKKKZZZGK",
        ".KKGGGGGGGGGGZK",
        ".KZZGGYYYYGGZZK",
        "KZZGGYWWWWYGZZK",
        "KzzGGYCCCCYGzzK",
        "KzzGZZYYYYZZzzK",
        ".KzzZZGGGGZZzK.",
        "..KIZZGGGGZZIK.",
        ".KIIZZGGCCZZIIK",
        ".KIiZZGCEEGZiiK",
        ".KiiZZZEEERZZiK",
        "..KiZZGGGGZZiK.",
        "..KZZZGGGGZZK..",
        "..KzZZYYYYZZK..",
        "...KZZYWWYZZK..",
        "...KYYK..KYYK..",
        "...KYYK..KYYK..",
        "...KRRK..KRRK..",
        "...KRK....KRK..",
        "...............",
        "...............",
        "...............",
        "...............",
    )

    val bee0: CompiledSprite by lazy { PixelSpriteCompiler.compileSymmetric(beeLeftHalf0, galagaPalette) }
    val bee1: CompiledSprite by lazy { PixelSpriteCompiler.compileSymmetric(beeLeftHalf1, galagaPalette) }
    val butterfly0: CompiledSprite by lazy { PixelSpriteCompiler.compileSymmetric(butterflyLeftHalf0, galagaPalette) }
    val butterfly1: CompiledSprite by lazy { PixelSpriteCompiler.compileSymmetric(butterflyLeftHalf1, galagaPalette) }
    val bossBug0: CompiledSprite by lazy { PixelSpriteCompiler.compileSymmetric(bossBugLeftHalf0, galagaPalette) }
    val bossBug1: CompiledSprite by lazy { PixelSpriteCompiler.compileSymmetric(bossBugLeftHalf1, galagaPalette) }

    fun preloadAll() {
        bee0; bee1; butterfly0; butterfly1; bossBug0; bossBug1
    }
}

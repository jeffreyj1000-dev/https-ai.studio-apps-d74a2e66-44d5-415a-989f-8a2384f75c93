package com.example.game.model

import androidx.compose.ui.graphics.Color

data class CampaignCinematicEnding(
    val campId: String,
    val cinematicTitle: String,
    val operationSubtitle: String,
    val epilogueNarrative: String,
    val tacticalOutcome: String,
    val medalName: String,
    val badgeDescription: String,
    val primaryColor: Color,
    val secondaryColor: Color,
)

object CampaignEndingRepository {
    fun getEnding(campaign: CampaignPack): CampaignCinematicEnding {
        return when (campaign) {
            CampaignPack.VERDANT_SHIELD -> CampaignCinematicEnding(
                campId = "VERDANT_SHIELD",
                cinematicTitle = "THE CANOPY RESTORED",
                operationSubtitle = "OP: EMERALD SHIELD • FINAL EPILOGUE",
                epilogueNarrative = "Following 1,000 grueling sorties across the Emerald Forest and delta waterways, the insurgent canopy network has been completely dismantled. Bio-filtering arrays have purged the toxic industrial runoff, restoring pristine crystal rivers to the jungle lowlands. Orbital command confirms absolute regional pacification. The Verdant Fleet stands victorious, and freedom echoes through the ancient pines.",
                tacticalOutcome = "1,000/1,000 Jungle Outposts Secured • Zero Environmental Breaches • Forest Biosphere Stabilized",
                medalName = "Emerald Laurel Wreath of Valor",
                badgeDescription = "Awarded for exceptional tactical supremacy and preservation of the biosphere across all emerald front sectors.",
                primaryColor = Color(0xFF4ADE80),
                secondaryColor = Color(0xFF22C55E),
            )
            CampaignPack.SUNBURST_FURY -> CampaignCinematicEnding(
                campId = "SUNBURST_FURY",
                cinematicTitle = "THE SANDS OF FREEDOM",
                operationSubtitle = "OP: DESERT FURY • FINAL EPILOGUE",
                epilogueNarrative = "Through 1,000 blistering sorties across the Golden Desert canyons and petroleum refineries, the iron warlord blockade has been utterly shattered. Strato-bomber fleets have been grounded and underground supply vaults secured. The desert oases now flow with clean artesian water under a radiant horizon. The sun shines bright and unobstructed over a liberated desert frontier.",
                tacticalOutcome = "1,000/1,000 Desert Strongholds Eradicated • Refinery Grids Neutralized • Artesian Waters Restored",
                medalName = "Sunburst Emblem of the Golden Horizon",
                badgeDescription = "Awarded for unmatched endurance, precision strike accuracy, and liberation of the arid continental sectors.",
                primaryColor = Color(0xFFFBBF24),
                secondaryColor = Color(0xFFF59E0B),
            )
            CampaignPack.CRIMSON_ECLIPSE -> CampaignCinematicEnding(
                campId = "CRIMSON_ECLIPSE",
                cinematicTitle = "EXTINGUISHING THE CORE",
                operationSubtitle = "OP: CRIMSON ECLIPSE • FINAL EPILOGUE",
                epilogueNarrative = "After 1,000 fiery sorties deep within the Magma Citadel and volcanic abyss, every single breakable sub-turret and reactor core of the Eclipse Dreadnought has been successfully annihilated. The catastrophic plasma chain reaction has neutralized the syndicate's ultimate superweapon. As the crimson skies part, a peaceful planetary dawn breaks at last. The tyranny of the Eclipse is over.",
                tacticalOutcome = "1,000/1,000 Citadel Pylons Demolished • Reactor Core Collapsed • Global Liberty Secured",
                medalName = "Diamond Eclipse Star & Supreme Ace Cross",
                badgeDescription = "The highest military decoration in existence, bestowed for destroying the ultimate citadel stronghold against impossible odds.",
                primaryColor = Color(0xFFFB7185),
                secondaryColor = Color(0xFFF43F5E),
            )
        }
    }
}

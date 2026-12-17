package com.example.data

import com.example.model.ActiveCrisis
import com.example.model.LeagueState
import kotlin.random.Random

data class BatchACrisisMeta(
    val key: String,
    val title: String,
    val category: String,
    val summary: String
)

object CrisisBatchACatalog {

    val allBatchAKeys: List<BatchACrisisMeta> = listOf(
        BatchACrisisMeta("rsn_bankruptcy", "RSN Bankruptcy", "Media / Economy", "3-Act RSN missed payment, Ch. 11 blackout, and revenue hole vote."),
        BatchACrisisMeta("sneaker_revolt", "Sneaker Revolt", "Sponsors / Union", "3-Act ambush taping, $25M escrow freeze, and merch royalty split."),
        BatchACrisisMeta("brawl_in_stands", "Brawl in the Stands", "Discipline / Arenas", "3-Act live TV brawl, Union appeal vs. morality clause, alcohol cutoffs."),
        BatchACrisisMeta("gambling_scandal", "Gambling Scandal (3x Betting)", "Integrity / Box Score", "4 manipulation modes + inspectable Box Score anomaly + prop-bet vote."),
        BatchACrisisMeta("scorched_earth_podcast", "Scorched-Earth Podcast", "Talent / Media", "3-Act MVP rant, mid-game booth texts, Rival poach & +12% Cinderella Run."),
        BatchACrisisMeta("midnight_relocation", "Midnight Relocation", "Owners / Antitrust", "3-Act 2AM convoy, heritage split, Congress hearings & 3/4 vote rule."),
        BatchACrisisMeta("league_receivership", "League Receivership", "Governance / Sale", "3-Act -$30M team seizure, conflict meter watch & 3-buyer auction."),
        BatchACrisisMeta("stadium_divorce", "Stadium Divorce", "Dual-Market / Venues", "3-Act co-tenant lease breakup, standalone mega-arena & Derby +25 hype."),
        BatchACrisisMeta("retaliation_powder_keg", "Retaliation Powder Keg", "Player Safety", "3-Act cheap shot & rematch vendetta (8-game ban prevents Act 2!)."),
        BatchACrisisMeta("championship_riots", "Championship Riots", "Postseason / Civic", "3-Act Finals street unrest, $15M policing bill & host-city security.")
    )

    fun isBatchAKey(key: String): Boolean = allBatchAKeys.any { it.key == key }

    /**
     * Triggers any Batch A 3-act crisis (returning both the updated LeagueState—e.g. BoxScore anomaly
     * injected for gambling_scandal—and the ActiveCrisis).
     */
    fun triggerBatchACrisis(
        key: String,
        act: Int = 1,
        state: LeagueState,
        contextData: String = "",
        rng: Random = Random.Default
    ): Pair<LeagueState, ActiveCrisis> {
        val crisis = buildAct(key, act, state, contextData, rng)
        val preparedState = if (key == "gambling_scandal" && act == 1) {
            val parsed = CrisisBatchACommercial.parseCtx(crisis.contextData)
            CrisisBatchAIntegrity.injectGamblingAnomaly(
                state = state,
                gameId = crisis.affectedGameId,
                playerId = crisis.affectedPlayerId,
                manipulation = parsed["manip"] ?: "Prop-Bet Manipulation"
            )
        } else state
        return preparedState to crisis
    }

    fun buildAct(
        key: String,
        act: Int,
        state: LeagueState,
        contextData: String = "",
        rng: Random = Random.Default
    ): ActiveCrisis = when (key) {
        "rsn_bankruptcy" -> CrisisBatchACommercial.buildRsnBankruptcy(act, state, contextData)
        "sneaker_revolt" -> CrisisBatchACommercial.buildSneakerRevolt(act, state, contextData, rng)
        "brawl_in_stands" -> CrisisBatchAIntegrity.buildBrawlInStands(act, state, contextData)
        "gambling_scandal" -> CrisisBatchAIntegrity.buildGamblingScandal(act, state, contextData, rng)
        "scorched_earth_podcast" -> CrisisBatchATalent.buildScorchedEarthPodcast(act, state, contextData, rng)
        "midnight_relocation" -> CrisisBatchATalent.buildMidnightRelocation(act, state, contextData, rng)
        "league_receivership" -> CrisisBatchATalent.buildLeagueReceivership(act, state, contextData, rng)
        "stadium_divorce" -> CrisisBatchACompetition.buildStadiumDivorce(act, state, contextData)
        "retaliation_powder_keg" -> CrisisBatchACompetition.buildRetaliationPowderKeg(act, state, contextData, rng)
        "championship_riots" -> CrisisBatchACompetition.buildChampionshipRiots(act, state, contextData)
        else -> CrisisBatchACommercial.buildRsnBankruptcy(act, state, contextData)
    }

    fun evaluateWeeklyBatchACrisis(state: LeagueState, rng: Random): Pair<LeagueState, ActiveCrisis>? {
        if (state.activeCrisis != null) return null

        // Gambling scandal: 3x odds if Betting Sponsor active, -75% if propBetsBanned
        val bettingMult = if (state.leagueSponsors.betting != null) 3.0 else 1.0
        val propReduction = if (state.propBetsBanned) 0.25 else 1.0
        val tradFactor = if (state.archetype == "traditionalist") 0.6 else 1.0
        val gamblingChance = 0.035 * bettingMult * propReduction * tradFactor
        if (state.week >= 2 && state.schedule.any { it.played && it.boxScore != null } && rng.nextDouble() < gamblingChance) {
            return triggerBatchACrisis("gambling_scandal", 1, state, "", rng)
        }

        // General Batch A roll (approx 11% weekly across remaining keys)
        if (state.week >= 2 && rng.nextDouble() < 0.11) {
            val candidates = mutableListOf(
                "rsn_bankruptcy",
                "sneaker_revolt",
                "brawl_in_stands",
                "scorched_earth_podcast",
                "midnight_relocation",
                "league_receivership",
                "retaliation_powder_keg"
            )
            if (state.teams.any { t -> state.teams.count { it.city.equals(t.city, ignoreCase = true) } > 1 || t.stadiumStatus == "Shared" }) {
                candidates += "stadium_divorce"
            }
            if (state.championsHistory.isNotEmpty() && state.week <= 4) {
                candidates += "championship_riots"
            }
            val chosen = candidates.random(rng)
            return triggerBatchACrisis(chosen, 1, state, "", rng)
        }
        return null
    }
}

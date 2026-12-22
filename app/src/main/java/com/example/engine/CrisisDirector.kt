package com.example.engine

import com.example.data.CrisisBatchACatalog
import com.example.data.CrisisBatchBCatalog
import com.example.data.CrisisData
import com.example.model.ActiveCrisis
import com.example.model.CrisisHistoryEntry
import com.example.model.LeagueState
import kotlin.random.Random

data class SimPaceProfile(
    val id: String,
    val label: String,
    val subtitle: String,
    val maxCrisesPerSeason: Int,
    val cooldownWeeks: Int,
    val baseWeeklyChance: Double,
    val maxWeeklyChance: Double,
    val rivalPoachMultiplier: Double
)

/**
 * Centralized Crisis Director enforcing realistic pacing, cooldowns,
 * seasonal caps, 4-year repeat exclusion, dynamic risk-based odds, and
 * user-selectable Simulation Pace ('calm' | 'balanced' | 'chaos').
 */
object CrisisDirector {

    const val BASE_WEEKLY_CHANCE = 0.04
    const val MAX_WEEKLY_CHANCE = 0.15
    const val COOLDOWN_WEEKS_ON_RESOLUTION = 7
    const val MAX_CRISES_PER_SEASON = 2
    const val REPEAT_EXCLUSION_YEARS = 4
    const val MIN_TRIGGER_WEEK = 4

    val paceProfiles: List<SimPaceProfile> = listOf(
        SimPaceProfile(
            id = "calm",
            label = "Calm",
            subtitle = "Dynasty Builder • Max 1/yr • 10-wk cooldown • 2.5% base",
            maxCrisesPerSeason = 1,
            cooldownWeeks = 10,
            baseWeeklyChance = 0.025,
            maxWeeklyChance = 0.10,
            rivalPoachMultiplier = 1.0
        ),
        SimPaceProfile(
            id = "balanced",
            label = "Balanced",
            subtitle = "Standard • Max 2/yr • 7-wk cooldown • 4% base",
            maxCrisesPerSeason = 2,
            cooldownWeeks = 7,
            baseWeeklyChance = 0.04,
            maxWeeklyChance = 0.15,
            rivalPoachMultiplier = 1.0
        ),
        SimPaceProfile(
            id = "chaos",
            label = "Chaos",
            subtitle = "Peak Drama • Max 4/yr • 2-wk cooldown • 12% base • 2× Poaching",
            maxCrisesPerSeason = 4,
            cooldownWeeks = 2,
            baseWeeklyChance = 0.12,
            maxWeeklyChance = 0.25,
            rivalPoachMultiplier = 2.0
        )
    )

    fun paceProfileFor(simPace: String): SimPaceProfile =
        paceProfiles.find { it.id.equals(simPace, ignoreCase = true) } ?: paceProfiles[1]

    /** Hard guard preventing back-to-back crises, early-season interruptions, or exceeding pace cap. */
    fun canTriggerNewCrisis(state: LeagueState): Boolean {
        val profile = paceProfileFor(state.simPace)
        if (state.activeCrisis != null) return false
        if (state.crisisCooldownWeeks > 0) return false
        if (state.crisesThisSeason >= profile.maxCrisesPerSeason) return false
        if (state.week < MIN_TRIGGER_WEEK) return false
        if (state.pendingCrisisActs.isNotEmpty()) return false
        return true
    }

    /** Crisis types/keys that already appeared within the last 4 seasons (inclusive of current year). */
    fun recentlyUsedTypes(state: LeagueState): Set<String> =
        state.recentCrisisHistory
            .filter { state.year - it.year < REPEAT_EXCLUSION_YEARS }
            .map { it.type }
            .toSet()

    fun isTypeEligible(type: String, state: LeagueState): Boolean =
        type.isNotBlank() && type !in recentlyUsedTypes(state)

    /**
     * Scales from the active simPace base chance (2.5% calm / 4% balanced / 12% chaos)
     * up to the profile's max cap based on risky commissioner actions.
     */
    fun calculateWeeklyCrisisChance(state: LeagueState): Double {
        val profile = paceProfileFor(state.simPace)
        var chance = profile.baseWeeklyChance

        // Sportsbook sponsor risk (mitigated if prop bets banned)
        if (state.leagueSponsors.betting != null) {
            chance += if (state.propBetsBanned) 0.015 else 0.04
        }

        // Tier-3 shady/high-risk league sponsors or startup naming rights deals
        val activeSponsors = listOfNotNull(
            state.leagueSponsors.apparel,
            state.leagueSponsors.beverage,
            state.leagueSponsors.tech,
            state.leagueSponsors.betting
        )
        if (activeSponsors.any { it.scandalMultiplier >= 2 || it.tier.equals("high", ignoreCase = true) }) {
            chance += 0.02
        }
        if (state.teams.any { (it.namingRights?.tier ?: 0) >= 3 || (it.namingRights?.bankruptcyScandalRisk ?: 0.0) > 0.0 }) {
            chance += 0.025
        }

        // Forced short-rest TV Flex games
        if (state.shortRestFlexGames > 0) {
            chance += (state.shortRestFlexGames * 0.015).coerceAtMost(0.03)
        }

        // Low stakeholder sentiment (< 40)
        if (state.unionHappiness < 40) chance += 0.025
        if (state.fanSentiment < 40) chance += 0.025

        return chance.coerceIn(profile.baseWeeklyChance, profile.maxWeeklyChance)
    }

    /** Decrements crisisCooldownWeeks by 1 each simulated week (floored at 0). */
    fun tickWeeklyCooldown(state: LeagueState): LeagueState {
        if (state.crisisCooldownWeeks <= 0) return state
        return state.copy(crisisCooldownWeeks = (state.crisisCooldownWeeks - 1).coerceAtLeast(0))
    }

    /** Resets per-season crisis counters at the start of a new season while pruning expired history. */
    fun resetForNewSeason(state: LeagueState, nextYear: Int = state.year): LeagueState {
        val prunedHistory = state.recentCrisisHistory.filter { nextYear - it.year < REPEAT_EXCLUSION_YEARS }
        return state.copy(
            crisesThisSeason = 0,
            shortRestFlexGames = 0,
            recentCrisisHistory = prunedHistory
        )
    }

    /**
     * Records a fully concluded crisis (e.g., Act 3 completed or standalone resolution):
     * increments crisesThisSeason, logs { type, year }, and enforces the simPace cooldown.
     */
    fun recordCrisisResolved(state: LeagueState, crisis: ActiveCrisis): LeagueState {
        val profile = paceProfileFor(state.simPace)
        val key = crisis.eventKey.ifBlank { crisis.type }
        val newEntry = CrisisHistoryEntry(type = key, year = state.year)
        val updatedHistory = (state.recentCrisisHistory + newEntry).takeLast(24)
        return state.copy(
            crisesThisSeason = state.crisesThisSeason + 1,
            crisisCooldownWeeks = profile.cooldownWeeks,
            recentCrisisHistory = updatedHistory
        )
    }

    /** Single unified weekly Crisis Director roll respecting simPace and 4-year repeat exclusion. */
    fun evaluateWeeklyCrisis(state: LeagueState, rng: Random): Pair<LeagueState, ActiveCrisis>? {
        if (!canTriggerNewCrisis(state)) return null

        val weeklyChance = calculateWeeklyCrisisChance(state)
        if (rng.nextDouble() >= weeklyChance) return null

        val excluded = recentlyUsedTypes(state)
        val hasBox = state.schedule.any { it.played && it.boxScore != null }
        val hasSharedStadium = state.teams.any { t ->
            state.teams.count { it.city.equals(t.city, ignoreCase = true) } > 1 || t.stadiumStatus == "Shared"
        }
        val hasAgingStadium = state.teams.any {
            it.stadiumStatus == "Aging" || it.stadiumStatus == "Expansion_Temp"
        }

        val candidates = buildList {
            add("rsn_bankruptcy")
            add("sneaker_revolt")
            add("brawl_in_stands")
            add("scorched_earth_podcast")
            add("midnight_relocation")
            add("league_receivership")
            add("retaliation_powder_keg")
            if (hasBox) {
                add("gambling_scandal")
                if (state.leagueSponsors.betting != null && !state.propBetsBanned) {
                    add("gambling_scandal")
                    add("gambling_scandal")
                }
            }
            if (hasSharedStadium) add("stadium_divorce")
            if (state.championsHistory.isNotEmpty() && state.week <= 6) add("championship_riots")

            add("extended_netting")
            add("concussion_science_arc")
            add("bountygate_scandal")
            add("fraudulent_owner")
            add("load_management_strike")
            add("party_yacht_scandal")
            add("superteam_tampering")
            add("ped_record_scandal")
            if (hasBox) {
                add("promotion_catastrophe")
                add("blown_call_override")
                if ("automated_officiating" !in state.alignment.leagueRules && !state.centralReplayCenterActive) {
                    add("replacement_refs")
                }
                if (rng.nextDouble() < 0.08) {
                    add(if (rng.nextBoolean()) "medical_emergency" else "disaster_draft")
                }
            }
            if (hasAgingStadium) add("tiny_college_arena")
        }.filter { it !in excluded }

        if (candidates.isNotEmpty()) {
            val chosen = candidates.random(rng)
            return if (CrisisBatchBCatalog.isBatchBKey(chosen)) {
                CrisisBatchBCatalog.triggerBatchBCrisis(chosen, 1, state, "", rng)
            } else {
                CrisisBatchACatalog.triggerBatchACrisis(chosen, 1, state, "", rng)
            }
        }

        val legacy = CrisisData.evaluateWeeklyCrisis(state, rng)
        return if (legacy != null && isTypeEligible(legacy.eventKey.ifBlank { legacy.type }, state)) {
            state to legacy
        } else {
            null
        }
    }
}

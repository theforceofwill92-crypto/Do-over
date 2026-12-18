package com.example.engine

import com.example.model.*
import kotlin.math.roundToInt
import kotlin.random.Random

object DebugToolsEngine {

    fun spawnGenerationalProspect(state: LeagueState, rng: Random = Random.Default): LeagueState {
        val sportMeta = SportsConfig.sports[state.sport] ?: SportsConfig.sports.getValue("football")
        val targetTeam = state.teams.minByOrNull { it.wins } ?: state.teams.firstOrNull() ?: return state
        val nextId = "pl_dev_wk_${state.year}_${state.week}_${rng.nextInt(1000, 9999)}"
        val prospect = LeagueGenerator.generatePlayer(
            id = nextId,
            teamId = targetTeam.id,
            position = sportMeta.positions.first(),
            rating = 95,
            isGenerational = true,
            playerMakeup = state.playerMakeup,
            currentYear = state.year,
            rng = rng,
            slotIndex = 0
        ).copy(
            age = 19,
            draftYear = state.year,
            draftPick = 1,
            morale = 92,
            milestones = listOf("${state.year} #1 Generational Prospect")
        )
        val news = listOf(
            NewsItem(
                id = "n_dev_wk_${System.currentTimeMillis()}",
                year = state.year,
                week = state.week,
                category = "GAME",
                headline = "GENERATIONAL PROSPECT ARRIVES: ${prospect.name} (95 OVR) joins ${targetTeam.city} ${targetTeam.name}!"
            )
        ) + state.newsTicker
        val nextState = state.copy(
            players = state.players + prospect,
            tvHype = (state.tvHype + 10).coerceIn(0, 100),
            newsTicker = news.take(40)
        )
        return SportsTalkTickerEngine.recordEvent(
            nextState,
            "CRISIS",
            "Generational 95 OVR phenom ${prospect.name} debuts for ${targetTeam.abbreviation}"
        )
    }

    fun mutateCash(state: LeagueState, deltaMillions: Double): LeagueState {
        val nextCash = ((state.leagueCash + deltaMillions) * 10.0).roundToInt() / 10.0
        return state.copy(
            leagueCash = nextCash,
            peakCash = maxOf(state.peakCash, nextCash)
        )
    }

    fun boostAllApprovals(state: LeagueState, delta: Int): LeagueState {
        return state.copy(
            smallMarketApproval = (state.smallMarketApproval + delta).coerceIn(0, 100),
            bigMarketApproval = (state.bigMarketApproval + delta).coerceIn(0, 100),
            unionHappiness = (state.unionHappiness + delta).coerceIn(0, 100),
            fanSentiment = (state.fanSentiment + delta).coerceIn(0, 100),
            sponsorTrust = (state.sponsorTrust + delta).coerceIn(0, 100),
            tvHype = (state.tvHype + delta).coerceIn(0, 100)
        )
    }

    fun triggerOwnerMutinyTest(state: LeagueState): LeagueState {
        val mutated = state.copy(smallMarketApproval = 14, bigMarketApproval = 16)
        val reason = EndgameEngine.evaluateSeasonFiringTriggers(mutated)
        return mutated.copy(firedReason = reason)
    }

    fun triggerIntegrityCollapseTest(state: LeagueState): LeagueState {
        val mutated = state.copy(fanSentiment = 12, sponsorTrust = 12)
        val reason = EndgameEngine.evaluateSeasonFiringTriggers(mutated)
        return mutated.copy(firedReason = reason)
    }

    fun triggerConflictOfInterestTest(state: LeagueState): LeagueState {
        val first = state.teams.firstOrNull() ?: return state
        val mutated = state.copy(
            teams = state.teams.map { t ->
                if (t.id == first.id) t.copy(isLeagueOwned = true, blindTrustActive = false, conflictMeter = 100) else t
            }
        )
        val reason = EndgameEngine.evaluateSeasonFiringTriggers(mutated)
        return mutated.copy(firedReason = reason)
    }

    fun fastForwardToSeason30(state: LeagueState): LeagueState {
        val addSeasons = (30 - state.seasonsCompleted).coerceAtLeast(0)
        val targetSeasons = maxOf(state.seasonsCompleted, 30)
        val nextYear = state.year + addSeasons
        val news = listOf(
            NewsItem(
                id = "n_ff30_${System.currentTimeMillis()}",
                year = nextYear,
                week = state.week,
                category = "BUSINESS",
                headline = "GOLDEN GAVEL UNLOCKED: ${state.commissionerName} reaches Season 30 ($nextYear) — Retirement ceremony ready!"
            )
        ) + state.newsTicker
        return state.copy(
            seasonsCompleted = targetSeasons,
            year = nextYear,
            championshipsAwarded = maxOf(state.championshipsAwarded, targetSeasons),
            newsTicker = news.take(40)
        )
    }

    fun prepareMergerModalState(state: LeagueState): LeagueState {
        if (state.rivalLeague.isActive) return state
        return state.copy(
            rivalLeague = RivalLeague(
                isActive = true,
                name = state.rivalLeague.name.ifBlank { "Continental Rebel League" },
                capital = 110.0,
                hype = 68,
                poachedPlayers = state.rivalLeague.poachedPlayers
            )
        )
    }
}

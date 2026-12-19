package com.example.data

import com.example.engine.EndgameEngine
import com.example.engine.LegacyScoreBreakdown
import com.example.model.LeagueState
import com.example.model.LegacyArchiveEntry

/**
 * Dynasty records vault helpers wrapping local LeaguePersistence and the 5-pillar Legacy Calculator.
 */
object DynastyRecords {

    fun loadLegacyArchive(persistence: LeaguePersistence): List<LegacyArchiveEntry> =
        persistence.loadLegacyArchive()

    fun archiveCommissionerCareer(
        persistence: LeaguePersistence,
        league: LeagueState,
        status: String,
        successorArchetype: String? = null,
        reasonOverride: String? = null
    ): List<LegacyArchiveEntry> {
        val isFired = status.equals("Fired", ignoreCase = true)
        val score = calculateLegacyScore(league, status)
        val successorNote = successorArchetype?.let {
            " Successor: ${EndgameEngine.successorLabel(it)}."
        } ?: ""
        val yearsServed = league.seasonsCompleted.coerceAtLeast(1)
        val entry = LegacyArchiveEntry(
            id = "leg_${System.currentTimeMillis()}",
            commissionerName = league.commissionerName,
            leagueName = league.leagueName,
            sport = league.sport,
            eraId = league.eraId,
            archetype = league.archetype,
            yearsServed = yearsServed,
            finalYear = league.year,
            championshipsAwarded = league.championshipsAwarded,
            finalCash = league.leagueCash,
            peakCash = league.peakCash,
            endStatus = if (isFired) "FIRED" else "RETIRED",
            reason = reasonOverride
                ?: league.firedReason
                ?: "Stepped down honorably after ${league.seasonsCompleted} seasons.$successorNote",
            legacyScore = score.finalScore,
            successorArchetype = successorArchetype,
            rankTitle = score.rankTitle,
            peakSalaryCap = maxOf(league.peakSalaryCap, league.salaryCap),
            franchiseCount = league.teams.size,
            startYear = (league.year - yearsServed).coerceAtLeast(1950)
        )
        return persistence.appendLegacyEntry(entry)
    }

    fun logDynastyMilestone(state: LeagueState, text: String): LeagueState =
        EndgameEngine.logDynastyMilestone(state, text)

    fun calculateLegacyScore(state: LeagueState, status: String): LegacyScoreBreakdown =
        EndgameEngine.calculateLegacyScore(state, isFired = status.equals("Fired", ignoreCase = true))

    fun rankTitleFor(score: Int): String = EndgameEngine.rankTitleFor(score)

    fun recordSeasonSnapshot(state: LeagueState, snapshotYear: Int = state.year): LeagueState {
        val avgOwner = ((state.smallMarketApproval + state.bigMarketApproval) / 2.0).toInt().coerceIn(0, 100)
        val snap = com.example.model.SeasonTrendSnapshot(
            year = snapshotYear,
            leagueCash = ((state.leagueCash * 10.0).toInt() / 10.0),
            salaryCap = ((state.salaryCap * 10.0).toInt() / 10.0),
            avgOwnerApproval = avgOwner,
            unionHappiness = state.unionHappiness.coerceIn(0, 100),
            fanSentiment = state.fanSentiment.coerceIn(0, 100),
            sponsorTrust = state.sponsorTrust.coerceIn(0, 100),
            tvHype = state.tvHype.coerceIn(0, 100),
            franchiseCount = state.teams.size
        )
        val updated = (state.trendHistory.filterNot { it.year == snapshotYear } + snap)
            .sortedBy { it.year }
            .takeLast(40)
        return state.copy(
            peakSalaryCap = maxOf(state.peakSalaryCap, state.salaryCap),
            trendHistory = updated
        )
    }
}

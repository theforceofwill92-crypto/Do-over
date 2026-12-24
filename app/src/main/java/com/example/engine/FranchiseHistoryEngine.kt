package com.example.engine

import com.example.model.AllTimeLeaderRow
import com.example.model.DynastyTimelineEntry
import com.example.model.FranchiseHistoryRow
import com.example.model.LeagueState

/**
 * Aggregates franchise-level all-time history, active + retired player leaders,
 * and a unified chronological dynasty timeline.
 */
object FranchiseHistoryEngine {

    fun buildFranchiseRows(state: LeagueState): List<FranchiseHistoryRow> {
        val hofByTeam = state.hallOfFame.groupBy { it.primaryTeamAbbr }
        val titlesByTeam = state.championsHistory.groupingBy { it.teamId }.eachCount()
        return state.teams.map { t ->
            val teamPlayers = state.players.filter { it.teamId == t.id }
            val topActive = teamPlayers.maxByOrNull { it.rating + it.potwCount * 2 }
            val teamHof = hofByTeam[t.abbreviation]?.maxByOrNull { it.careerPeakRating }
            val legendName = teamHof?.name ?: topActive?.name ?: t.headCoach.name
            val legendSummary = when {
                teamHof != null -> "Hall of Fame (${teamHof.inductedYear})"
                topActive != null -> "${topActive.position} • ${topActive.rating} OVR"
                else -> "Head Coach (${t.headCoach.scheme})"
            }
            FranchiseHistoryRow(
                teamId = t.id,
                city = t.city,
                name = t.name,
                abbreviation = t.abbreviation,
                primaryColor = t.branding.primaryColor,
                secondaryColor = t.branding.secondaryColor,
                badgeStyle = t.branding.badgeStyle,
                titles = maxOf(t.championships, titlesByTeam[t.id] ?: 0),
                currentRecord = "${t.wins}-${t.losses}${if (t.ties > 0) "-${t.ties}" else ""}",
                retiredJerseyCount = t.retiredNumbers.size,
                legendName = legendName,
                legendSummary = legendSummary
            )
        }.sortedWith(compareByDescending<FranchiseHistoryRow> { it.titles }.thenByDescending { it.retiredJerseyCount }.thenBy { it.city })
    }

    fun buildAllTimeLeaders(state: LeagueState): List<AllTimeLeaderRow> {
        val teamsById = state.teams.associateBy { it.id }
        val hofNames = state.hallOfFame.map { it.name.lowercase() }.toSet()

        val activeRows = state.players.map { p ->
            val loggedPrimary = p.seasonLogs.sumOf { it.primaryStat }
            val careerPrimary = maxOf(p.careerPrimaryStat, loggedPrimary + p.currentPrimaryStat)
            AllTimeLeaderRow(
                playerId = p.id,
                playerName = p.name,
                teamAbbr = teamsById[p.teamId]?.abbreviation ?: "FA",
                position = p.position,
                isRetired = false,
                isHallOfFame = p.name.lowercase() in hofNames,
                primaryStatTotal = careerPrimary,
                championships = 0,
                mvps = 0,
                peakRating = p.rating
            )
        }
        val retiredRows = state.retiredPlayers.map { r ->
            AllTimeLeaderRow(
                playerId = r.playerId,
                playerName = r.name,
                teamAbbr = r.primaryTeamAbbr.ifBlank { "RET" },
                position = r.position,
                isRetired = true,
                isHallOfFame = r.name.lowercase() in hofNames,
                primaryStatTotal = r.careerPrimaryStat,
                championships = r.championships,
                mvps = r.mvps,
                peakRating = r.peakRating
            )
        }
        return (activeRows + retiredRows)
            .sortedWith(
                compareByDescending<AllTimeLeaderRow> { it.primaryStatTotal }
                    .thenByDescending { it.championships * 10 + it.mvps * 15 }
                    .thenByDescending { it.peakRating }
            )
            .take(30)
    }

    fun buildDynastyTimeline(state: LeagueState): List<DynastyTimelineEntry> {
        val entries = mutableListOf<DynastyTimelineEntry>()
        state.championsHistory.forEach { c ->
            entries += DynastyTimelineEntry(
                id = "tl_champ_${c.year}_${c.teamId}",
                year = c.year,
                tag = "TITLE",
                title = "${c.teamName} (${c.teamAbbr}) crowned Champion",
                subtitle = "Def. ${c.runnerUpAbbr} (${c.finalsScore}) • MVP: ${c.mvpName}"
            )
        }
        state.hallOfFame.forEach { h ->
            entries += DynastyTimelineEntry(
                id = "tl_hof_${h.playerId}",
                year = h.inductedYear,
                tag = "HOF",
                title = "${h.name} inducted to Hall of Fame",
                subtitle = "${h.primaryTeamAbbr} • ${h.position} • ${h.careerHighlight}"
            )
        }
        state.dynastyMilestones.forEachIndexed { idx, raw ->
            val yearMatch = Regex("S(\\d{4})").find(raw)?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: Regex("(\\d{4})").find(raw)?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: state.year
            entries += DynastyTimelineEntry(
                id = "tl_ms_$idx",
                year = yearMatch,
                tag = "MILESTONE",
                title = raw,
                subtitle = "Dynasty Ledger"
            )
        }
        return entries.sortedByDescending { it.year }
    }
}

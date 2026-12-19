package com.example.data

import com.example.model.DisciplineCase
import com.example.model.LeagueState
import com.example.model.NewsItem
import com.example.model.displayNameWithNickname
import kotlin.random.Random

data class DisciplineRuling(
    val id: String,
    val label: String,
    val subtitle: String,
    val unionDelta: Int,
    val sponsorDelta: Int,
    val fanDelta: Int,
    val moraleDelta: Int,
    val suspensionWeeks: Int
)

object InfractionsData {

    private data class InfractionTemplate(
        val type: String,
        val severity: String,
        val summaryTemplate: String
    )

    private val templates = listOf(
        InfractionTemplate(
            type = "Dirty Hit / Targeting",
            severity = "MAJOR",
            summaryTemplate = "{PLAYER} ({TEAM}) delivered a high, late contact play that forced an injury review."
        ),
        InfractionTemplate(
            type = "Postgame Officiating Tirade",
            severity = "STANDARD",
            summaryTemplate = "{PLAYER} ({TEAM}) blasted referees in a viral postgame press conference and implied bias."
        ),
        InfractionTemplate(
            type = "First-Time PED Violation",
            severity = "MAJOR",
            summaryTemplate = "{PLAYER} ({TEAM}) triggered a positive banned-substance screening under league protocol."
        ),
        InfractionTemplate(
            type = "Practice Altercation",
            severity = "MINOR",
            summaryTemplate = "{PLAYER} ({TEAM}) sparked a sideline scuffle with a teammate caught on leaked video."
        ),
        InfractionTemplate(
            type = "Uniform & Sponsor Ambush",
            severity = "MINOR",
            summaryTemplate = "{PLAYER} ({TEAM}) taped over the league sponsor logo during a national interview."
        )
    )

    val rulingOptions: List<DisciplineRuling> = listOf(
        DisciplineRuling(
            id = "fine_only",
            label = "Fine Only",
            subtitle = "+4 Union, -4 Sponsors (No missed games)",
            unionDelta = 4,
            sponsorDelta = -4,
            fanDelta = -1,
            moraleDelta = -2,
            suspensionWeeks = 0
        ),
        DisciplineRuling(
            id = "standard_suspension",
            label = "Standard 2–4 Game Suspension",
            subtitle = "Balanced ruling (+2 Sponsors, -2 Union, 3-wk ban)",
            unionDelta = -2,
            sponsorDelta = 2,
            fanDelta = 2,
            moraleDelta = -6,
            suspensionWeeks = 3
        ),
        DisciplineRuling(
            id = "heavy_hammer",
            label = "Heavy 10-Game Hammer",
            subtitle = "+10 Sponsors, -10 Union, -15 Morale (Flight Risk!)",
            unionDelta = -10,
            sponsorDelta = 10,
            fanDelta = 3,
            moraleDelta = -15,
            suspensionWeeks = 10
        )
    )

    fun generateWeeklyCases(state: LeagueState, week: Int, rng: Random): List<DisciplineCase> {
        val eligible = state.players.filter { !it.bannedForLife && it.suspensionWeeks == 0 }
        if (eligible.isEmpty()) return emptyList()
        val count = if (rng.nextFloat() < 0.55f) 1 else 2
        val chosen = eligible.shuffled(rng).take(count)
        return chosen.mapIndexed { idx, player ->
            val team = state.teams.find { it.id == player.teamId }
            val abbr = team?.abbreviation ?: "FA"
            val tpl = templates.random(rng)
            val summary = tpl.summaryTemplate
                .replace("{PLAYER}", player.name)
                .replace("{TEAM}", abbr)
            DisciplineCase(
                id = "disc_${state.year}_${week}_${idx}_${player.id}",
                week = week,
                playerId = player.id,
                playerName = player.name,
                teamId = player.teamId,
                teamAbbr = abbr,
                position = player.position,
                infractionType = tpl.type,
                summary = summary,
                severity = tpl.severity
            )
        }
    }

    fun applyRuling(state: LeagueState, caseId: String, rulingId: String): LeagueState {
        val target = state.disciplineCases.find { it.id == caseId && !it.resolved } ?: return state
        val ruling = rulingOptions.find { it.id == rulingId } ?: return state

        var triggeredFlightRisk = false
        val updatedPlayers = state.players.map { p ->
            if (p.id == target.playerId) {
                val nextMorale = (p.morale + ruling.moraleDelta).coerceIn(5, 100)
                val flightRisk = if (
                    ruling.id == "heavy_hammer" &&
                    state.rivalLeague.isActive &&
                    (nextMorale < 55 || p.rating >= 80)
                ) {
                    triggeredFlightRisk = true
                    maxOf(p.flightRiskWeeks, 1)
                } else {
                    p.flightRiskWeeks
                }
                val newBadge = if (ruling.suspensionWeeks > 0) {
                    (p.milestones + "${state.year} Suspended (${ruling.suspensionWeeks}G)").distinct().takeLast(10)
                } else p.milestones
                p.copy(
                    morale = nextMorale,
                    suspensionWeeks = maxOf(p.suspensionWeeks, ruling.suspensionWeeks),
                    flightRiskWeeks = flightRisk,
                    grievanceTag = if (ruling.id == "heavy_hammer") "Discipline" else p.grievanceTag,
                    milestones = newBadge
                )
            } else p
        }

        val updatedCases = state.disciplineCases.map { c ->
            if (c.id == caseId) c.copy(resolved = true, rulingLabel = ruling.label) else c
        }

        val targetPlayer = updatedPlayers.find { it.id == target.playerId }
        val displayPlayer = targetPlayer?.displayNameWithNickname() ?: target.playerName
        val riskNote = if (triggeredFlightRisk) " • FLIGHT RISK TRIGGERED!" else ""
        val headline = "DISCIPLINE: $displayPlayer (${target.infractionType}) -> ${ruling.label}$riskNote"
        val news = listOf(
            NewsItem(
                id = "n_disc_${caseId}",
                year = state.year,
                week = state.week,
                category = "CRISIS",
                headline = headline
            )
        ) + state.newsTicker

        return state.copy(
            players = updatedPlayers,
            disciplineCases = updatedCases,
            unionHappiness = (state.unionHappiness + ruling.unionDelta).coerceIn(0, 100),
            sponsorTrust = (state.sponsorTrust + ruling.sponsorDelta).coerceIn(0, 100),
            fanSentiment = (state.fanSentiment + ruling.fanDelta).coerceIn(0, 100),
            newsTicker = news.take(40)
        )
    }
}

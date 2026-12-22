package com.example.engine

import com.example.model.AllLeagueSelection
import com.example.model.AwardFinalist
import com.example.model.AwardWinnerCard
import com.example.model.LeagueState
import com.example.model.NewsItem
import com.example.model.Player
import com.example.model.SeasonAwardsGala
import com.example.model.SportsConfig
import com.example.model.Team
import kotlin.math.roundToInt

/**
 * Calculates the 4 major sport-adapted season trophies with top-3 finalists
 * (MVP, ROY, Defensive/Specialist, Coach of the Year) plus All-League Teams,
 * and applies career/morale/hype/dynasty impacts once per season.
 */
object AwardsGalaEngine {

    fun specialistAwardLabel(sport: String): String = when (sport) {
        "baseball" -> "Cy Young Award"
        "hockey" -> "Vezina Trophy"
        "soccer" -> "Golden Boot"
        else -> "Defensive Player of the Year"
    }

    fun generateGala(state: LeagueState): SeasonAwardsGala {
        val sportMeta = SportsConfig.sports[state.sport] ?: SportsConfig.sports.getValue("basketball")
        val teamsById = state.teams.associateBy { it.id }
        val eligible = state.players.filter { !it.bannedForLife }
        val pool = eligible.ifEmpty { state.players }

        fun statLine(p: Player): String =
            "${p.currentPrimaryStat} ${sportMeta.leaderLabel1.take(3).uppercase()} • ${p.currentSecondaryStat} ${sportMeta.leaderLabel2.take(3).uppercase()} • ${p.rating} OVR"

        fun abbrOf(p: Player): String = teamsById[p.teamId]?.abbreviation ?: "PRO"

        // 1. League MVP (season gameScore + team win weight)
        val mvpRanked = pool.sortedByDescending { p ->
            val teamWins = teamsById[p.teamId]?.wins ?: 0
            p.currentPrimaryStat * 1.4 + p.currentSecondaryStat * 0.6 + p.rating * 1.8 + teamWins * 2.5
        }.take(3)
        val mvp = mvpRanked.firstOrNull()

        // 2. Rookie of the Year (top 1st-year player, highlighting isGenerational Wonderkids)
        val rookies = pool.filter { it.draftYear >= state.year || (it.draftYear >= state.year - 1 && it.age <= 22) }
            .ifEmpty { pool.filter { it.age <= 22 }.ifEmpty { pool } }
        val royRanked = rookies.sortedByDescending { p ->
            p.currentPrimaryStat * 1.2 + p.rating * 1.6 + if (p.isGenerational) 20.0 else 0.0
        }.take(3)
        val roy = royRanked.firstOrNull()

        // 3. Defensive / Top Specialist of the Year (DPOY / Cy Young / Vezina / Golden Boot)
        val specLabel = specialistAwardLabel(state.sport)
        val specRanked = pool.sortedByDescending { p ->
            when (state.sport) {
                "soccer" -> p.currentPrimaryStat * 2.4 + p.currentSecondaryStat * 1.2 + p.rating * 1.4
                "baseball" -> p.currentTertiaryStat * 2.2 + p.currentPrimaryStat * 1.3 + p.rating * 1.6
                else -> p.currentTertiaryStat * 2.2 + p.rating * 1.6 + (teamsById[p.teamId]?.wins ?: 0) * 1.5
            }
        }.take(3)
        val spec = specRanked.firstOrNull()

        // 4. Coach of the Year (outperformed pre-season roster rating projection the most)
        val avgRatingByTeam: Map<String, Double> = state.teams.associate { t ->
            val roster = state.players.filter { it.teamId == t.id }.map { it.rating }
            t.id to (if (roster.isEmpty()) 75.0 else roster.average())
        }
        val coyRanked: List<Pair<Team, Double>> = state.teams.map { t ->
            val totalGames = (t.wins + t.losses + t.ties).coerceAtLeast(1)
            val actualWinPct = t.wins.toDouble() / totalGames.toDouble()
            val expectedWinPct = (((avgRatingByTeam[t.id] ?: 75.0) - 60.0) / 35.0).coerceIn(0.2, 0.8)
            val overperformance = (actualWinPct - expectedWinPct) * 100.0 + t.wins * 0.4
            t to overperformance
        }.sortedByDescending { it.second }.take(3)
        val coyEntry = coyRanked.firstOrNull()

        val winners = buildList {
            mvp?.let {
                add(
                    AwardWinnerCard(
                        awardKey = "MVP",
                        awardLabel = "League MVP",
                        playerId = it.id,
                        playerName = it.name,
                        teamId = it.teamId,
                        teamAbbr = abbrOf(it),
                        statLine = statLine(it),
                        blurb = "Headline superstar powering ${abbrOf(it)} across the ${state.year} campaign.",
                        isGenerational = it.isGenerational,
                        finalists = mvpRanked.mapIndexed { i, f ->
                            AwardFinalist(f.id, f.name, f.teamId, abbrOf(f), statLine(f), isWinner = i == 0)
                        }
                    )
                )
            }
            roy?.let {
                add(
                    AwardWinnerCard(
                        awardKey = "ROY",
                        awardLabel = "Rookie of the Year",
                        playerId = it.id,
                        playerName = it.name,
                        teamId = it.teamId,
                        teamAbbr = abbrOf(it),
                        statLine = statLine(it),
                        blurb = if (it.isGenerational) "Generational Wonderkid took the league by storm in Year 1!"
                        else "Instant impact newcomer redefining ${abbrOf(it)}'s future.",
                        isGenerational = it.isGenerational,
                        finalists = royRanked.mapIndexed { i, f ->
                            AwardFinalist(f.id, f.name, f.teamId, abbrOf(f), statLine(f), isWinner = i == 0)
                        }
                    )
                )
            }
            spec?.let {
                add(
                    AwardWinnerCard(
                        awardKey = "DPOY",
                        awardLabel = specLabel,
                        playerId = it.id,
                        playerName = it.name,
                        teamId = it.teamId,
                        teamAbbr = abbrOf(it),
                        statLine = statLine(it),
                        blurb = "Dominant specialist defining ${state.year}'s toughest matchups.",
                        isGenerational = it.isGenerational,
                        finalists = specRanked.mapIndexed { i, f ->
                            AwardFinalist(f.id, f.name, f.teamId, abbrOf(f), statLine(f), isWinner = i == 0)
                        }
                    )
                )
            }
            coyEntry?.let { (team, delta) ->
                val coachName = team.headCoach.name.ifBlank { "${team.city} Skipper" }
                val signedDelta = "${if (delta >= 0) "+" else ""}${delta.roundToInt()} vs proj"
                add(
                    AwardWinnerCard(
                        awardKey = "COY",
                        awardLabel = "Coach of the Year",
                        playerId = "coach_${team.id}",
                        playerName = coachName,
                        teamId = team.id,
                        teamAbbr = team.abbreviation,
                        statLine = "${team.wins}-${team.losses} • ${team.headCoach.scheme} • $signedDelta",
                        blurb = "Led ${team.city} ${team.name} past preseason projections with ${team.headCoach.scheme} execution.",
                        isCoachAward = true,
                        finalists = coyRanked.mapIndexed { i, (t, d) ->
                            val cn = t.headCoach.name.ifBlank { "${t.city} Skipper" }
                            AwardFinalist("coach_${t.id}", cn, t.id, t.abbreviation, "${t.wins}-${t.losses} (${if (d >= 0) "+" else ""}${d.roundToInt()} proj)", isWinner = i == 0)
                        }
                    )
                )
            }
        }

        // All-League 1st & 2nd Teams
        val ranked = pool.sortedByDescending {
            it.currentPrimaryStat * 1.1 + it.currentSecondaryStat * 0.5 + it.rating * 2.0
        }.take(10)
        val allLeague = ranked.mapIndexed { idx, p ->
            AllLeagueSelection(
                tierLabel = if (idx < 5) "1st Team" else "2nd Team",
                position = p.position,
                playerId = p.id,
                playerName = p.name,
                teamAbbr = abbrOf(p),
                rating = p.rating,
                statLine = "${p.currentPrimaryStat} ${sportMeta.leaderLabel1.take(3).uppercase()} • ${p.rating} OVR"
            )
        }

        val lastChamp = state.championsHistory.lastOrNull()
        val champTeam = lastChamp?.let { c -> state.teams.find { it.id == c.teamId || it.abbreviation == c.teamAbbr } }
            ?: state.teams.maxByOrNull { it.wins * 10 + (it.pointsFor - it.pointsAgainst) }

        val execTeam = state.teams.maxByOrNull { t ->
            t.wins * 4 + (if (t.id == champTeam?.id) 15 else 0) + t.ownerGroup.individualApproval / 4
        } ?: champTeam

        return SeasonAwardsGala(
            year = state.year,
            championTeamId = champTeam?.id ?: "",
            championTeamName = champTeam?.let { "${it.city} ${it.name}" } ?: "League Champion",
            championTeamAbbr = champTeam?.abbreviation ?: "PRO",
            finalsSummary = state.finalsSeriesSummary ?: lastChamp?.finalsScore ?: "Crowned ${state.year} champion.",
            executiveOfYearTeamId = execTeam?.id ?: "",
            executiveOfYearOwner = execTeam?.ownerGroup?.name ?: "Ownership Group",
            executiveOfYearReason = execTeam?.let {
                "${it.city} ${it.name} (${it.wins}-${it.losses}) • ${it.ownerGroup.personality} strategy paid off."
            } ?: "Guided franchise excellence.",
            winners = winners,
            allLeagueTeams = allLeague,
            impactApplied = false
        )
    }

    /** Applies trophies to player career cards, +10 morale, +10 tvHype, Coach reputation boost, and MVP dynasty milestone. */
    fun applyGalaImpacts(state: LeagueState, gala: SeasonAwardsGala): LeagueState {
        if (gala.impactApplied) return state
        val trophiesByPlayer = mutableMapOf<String, MutableList<String>>()
        gala.winners.filter { !it.isCoachAward }.forEach { w ->
            trophiesByPlayer.getOrPut(w.playerId) { mutableListOf() }
                .add("${gala.year} ${w.awardLabel}")
        }
        val updatedPlayers = state.players.map { p ->
            val earned = trophiesByPlayer[p.id]
            if (earned.isNullOrEmpty()) p
            else p.copy(
                milestones = (p.milestones + earned).distinct(),
                morale = (p.morale + 10).coerceIn(10, 100)
            )
        }
        val coyTeamId = gala.winners.firstOrNull { it.isCoachAward }?.teamId
        val updatedTeams = state.teams.map { t ->
            if (t.id == coyTeamId) {
                t.copy(headCoach = t.headCoach.copy(reputation = (t.headCoach.reputation + 12).coerceIn(10, 100)))
            } else t
        }
        val finalizedGala = gala.copy(impactApplied = true)
        val history = (listOf(finalizedGala) + state.awardsGalaHistory.filterNot { it.year == finalizedGala.year }).take(25)
        val mvp = gala.winners.firstOrNull { it.awardKey == "MVP" }
        val baseNext = state.copy(
            players = updatedPlayers,
            teams = updatedTeams,
            tvHype = (state.tvHype + 10).coerceIn(0, 100),
            lastAwardsGala = finalizedGala,
            awardsGalaHistory = history
        )
        return if (mvp != null) {
            EndgameEngine.logDynastyMilestone(
                baseNext,
                "${gala.year}: ${mvp.playerName} (${mvp.teamAbbr}) won League MVP at the Annual Honors Gala."
            )
        } else baseNext
    }

    fun recordGala(state: LeagueState): Pair<LeagueState, SeasonAwardsGala> {
        val rawGala = generateGala(state)
        val impacted = applyGalaImpacts(state, rawGala)
        val gala = impacted.lastAwardsGala ?: rawGala.copy(impactApplied = true)
        val mvp = gala.winners.firstOrNull { it.awardKey == "MVP" }
        val headline = if (mvp != null) {
            "HONORS GALA: ${mvp.playerName} (${mvp.teamAbbr}) claims ${gala.year} League MVP!"
        } else {
            "HONORS GALA: ${gala.championTeamName} honored at the ${gala.year} Season Finale!"
        }
        val news = NewsTickerHelper.prepend(
            impacted.newsTicker,
            NewsItem(
                id = "n_gala_${state.year}",
                year = state.year,
                week = state.week,
                category = "general",
                headline = headline,
                targetType = if (mvp != null) "player" else "team",
                targetId = mvp?.playerId ?: gala.championTeamId
            )
        )
        return impacted.copy(newsTicker = news) to gala
    }
}

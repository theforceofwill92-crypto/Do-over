package com.example.engine

import com.example.model.*

object WeeklyAwardsEngine {

    /**
     * Single-pass calculation of the highest-performing player per conference from a week's boxScores.
     * Boosts winners' morale by +5, increments potwCount, and appends a 'POTW' badge to milestones.
     */
    fun computeAndApply(
        week: Int,
        year: Int,
        sport: String,
        weekGames: List<ScheduledGame>,
        teamsMap: Map<String, Team>,
        playersList: MutableList<Player>
    ): List<WeeklyAwardEntry> {
        val sportMeta = SportsConfig.sports[sport] ?: SportsConfig.sports.getValue("football")
        val bestByConf = mutableMapOf<String, WeeklyAwardEntry>()

        val nickById = playersList.associate { it.id to it.displayNameWithNickname() }
        for (game in weekGames) {
            val box = game.boxScore ?: continue
            for (st in box.playerStats) {
                val team = teamsMap[st.teamId] ?: continue
                val conf = team.conferenceId
                val perfScore = st.gameGrade * 10.0 + st.stat1 * 0.4 + st.stat2 * 1.2 + st.stat3 * 0.5
                val prev = bestByConf[conf]
                if (prev == null || perfScore > prev.score) {
                    val summary = "${st.stat1} ${sportMeta.statHeaders.getOrElse(0) { "S1" }} • " +
                        "${st.stat2} ${sportMeta.statHeaders.getOrElse(1) { "S2" }} • " +
                        "${st.stat3} ${sportMeta.statHeaders.getOrElse(2) { "S3" }}"
                    bestByConf[conf] = WeeklyAwardEntry(
                        week = week,
                        conferenceId = conf,
                        playerId = st.playerId,
                        playerName = nickById[st.playerId] ?: st.playerName,
                        teamId = st.teamId,
                        teamAbbr = team.abbreviation,
                        position = st.position,
                        statSummary = summary,
                        score = perfScore
                    )
                }
            }
        }

        val winners = bestByConf.values.toList()
        if (winners.isNotEmpty()) {
            val winnerIds = winners.map { it.playerId }.toSet()
            for (idx in playersList.indices) {
                val p = playersList[idx]
                if (p.id in winnerIds) {
                    val badge = "POTW ($year Wk $week)"
                    playersList[idx] = p.copy(
                        morale = (p.morale + 5).coerceIn(0, 100),
                        potwCount = p.potwCount + 1,
                        milestones = (p.milestones + badge).distinct().takeLast(12)
                    )
                }
            }
        }
        return winners
    }
}

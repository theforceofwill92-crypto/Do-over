package com.example.engine

import com.example.model.*
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

object ScheduleEngine {

    fun generateRegularSchedule(
        teams: List<Team>,
        players: List<Player>,
        gamesPerTeam: Int,
        byeWeeksPerTeam: Int,
        lockedMatchups: List<LockedMatchupSpec> = emptyList(),
        explicitByeWeeks: Map<String, Set<Int>> = emptyMap(),
        rng: Random = Random.Default
    ): List<ScheduledGame> {
        val n = teams.size
        if (n < 2) return emptyList()

        val clampedByes = byeWeeksPerTeam.coerceIn(0, 3)
        val totalWeeks = gamesPerTeam + clampedByes
        val teamById = teams.associateBy { it.id }
        val genTeamIds = players.filter { it.isGenerational && !it.bannedForLife }.map { it.teamId }.toSet()
        val bigTeamIds = teams.filter { it.marketTier == "big" }.map { it.id }.toSet()

        // 1. Validate locked matchups (max 3, distinct weeks per team, within 1..totalWeeks)
        val validLocked = mutableListOf<LockedMatchupSpec>()
        val lockedBusy = mutableMapOf<Int, MutableSet<String>>()
        for (spec in lockedMatchups.take(3)) {
            if (spec.week in 1..totalWeeks &&
                spec.homeId != spec.awayId &&
                teamById.containsKey(spec.homeId) &&
                teamById.containsKey(spec.awayId)
            ) {
                val busy = lockedBusy.getOrPut(spec.week) { mutableSetOf() }
                if (spec.homeId !in busy && spec.awayId !in busy) {
                    busy.add(spec.homeId)
                    busy.add(spec.awayId)
                    validLocked.add(spec)
                }
            }
        }

        // 2. Plan Overseas Showcases (in early-mid weeks) & Post-Overseas Automatic Byes
        val midStart = (totalWeeks * 0.22).roundToInt().coerceAtLeast(3).coerceAtMost((totalWeeks - 2).coerceAtLeast(1))
        val midEnd = (totalWeeks * 0.78).roundToInt().coerceAtLeast(midStart).coerceAtMost((totalWeeks - 1).coerceAtLeast(midStart))
        val middleWeeks = (midStart..midEnd).toList().ifEmpty { (1..totalWeeks).toList() }

        val byesByWeek = (1..totalWeeks).associateWith { mutableSetOf<String>() }.toMutableMap()
        val teamByeWeeks = teams.associate { it.id to mutableSetOf<Int>() }.toMutableMap()

        // Apply any explicit bye weeks passed in first
        explicitByeWeeks.forEach { (tid, wks) ->
            if (teamById.containsKey(tid)) {
                wks.filter { it in 1..totalWeeks && tid !in lockedBusy[it].orEmpty() }
                    .take(clampedByes)
                    .forEach { wk ->
                        byesByWeek[wk]?.add(tid)
                        teamByeWeeks[tid]?.add(wk)
                    }
            }
        }

        // Select Overseas Showcases and auto-schedule post-overseas bye in showcaseWeek + 1
        val overseasShowcases = mutableListOf<Triple<Int, Team, Team>>()
        if (clampedByes > 0 && explicitByeWeeks.isEmpty() && totalWeeks >= 6) {
            val overseasClubs = teams.filter { it.continentBloc != "NorthAmerica" }
            val domesticClubs = teams.filter { it.continentBloc == "NorthAmerica" }
            if (overseasClubs.isNotEmpty() && domesticClubs.isNotEmpty()) {
                val usedInShowcase = mutableSetOf<String>()
                val candidateWeeks = middleWeeks.filter { it < totalWeeks - 1 && it >= 3 }
                var wkPtr = 0
                for (ov in overseasClubs.take(3)) {
                    if (wkPtr >= candidateWeeks.size) break
                    val showcaseWeek = candidateWeeks[wkPtr]
                    val byeWeek = showcaseWeek + 1
                    val lockedInShowcase = lockedBusy[showcaseWeek].orEmpty()
                    val lockedInBye = lockedBusy[byeWeek].orEmpty()
                    if (ov.id in lockedInShowcase || ov.id in lockedInBye) {
                        wkPtr++
                        continue
                    }
                    // Prefer a partner that avoids putting 2 Big-Market or 2 Generational stars on bye together
                    val partner = domesticClubs
                        .filter { d ->
                            d.id !in usedInShowcase &&
                                d.id !in lockedInShowcase &&
                                d.id !in lockedInBye &&
                                teamByeWeeks[d.id]?.isEmpty() == true
                        }
                        .sortedBy { d ->
                            val bigPenalty = if (ov.id in bigTeamIds && d.id in bigTeamIds) 10 else 0
                            val genPenalty = if (ov.id in genTeamIds && d.id in genTeamIds) 10 else 0
                            bigPenalty + genPenalty
                        }
                        .firstOrNull()

                    if (partner != null) {
                        overseasShowcases.add(Triple(showcaseWeek, ov, partner))
                        usedInShowcase.add(ov.id)
                        usedInShowcase.add(partner.id)
                        byesByWeek[byeWeek]?.add(ov.id)
                        byesByWeek[byeWeek]?.add(partner.id)
                        teamByeWeeks[ov.id]?.add(byeWeek)
                        teamByeWeeks[partner.id]?.add(byeWeek)
                        wkPtr += 2 // space overseas showcases apart
                    }
                }
            }
        }

        // 3. Distribute remaining bye weeks evenly across middle weeks
        // Guarantee even number of active teams per week, and avoid >1 big-market or >1 generational star on bye together
        if (clampedByes > 0) {
            val needByeTeams = teams.filter { (teamByeWeeks[it.id]?.size ?: 0) < clampedByes }
                .sortedWith(
                    compareByDescending<Team> { it.id in genTeamIds }
                        .thenByDescending { it.id in bigTeamIds }
                        .thenBy { it.id }
                )

            val showcaseBusyByWeek = overseasShowcases.groupBy { it.first }
                .mapValues { (_, list) -> list.flatMap { listOf(it.second.id, it.third.id) }.toSet() }

            for (team in needByeTeams) {
                while ((teamByeWeeks[team.id]?.size ?: 0) < clampedByes) {
                    val isBig = team.id in bigTeamIds
                    val isGen = team.id in genTeamIds
                    val currentTeamByes = teamByeWeeks[team.id].orEmpty()

                    val bestWeek = middleWeeks
                        .filter { wk ->
                            wk !in currentTeamByes &&
                                team.id !in lockedBusy[wk].orEmpty() &&
                                team.id !in showcaseBusyByWeek[wk].orEmpty()
                        }
                        .minByOrNull { wk ->
                            val weekByes = byesByWeek[wk].orEmpty()
                            val bigCount = weekByes.count { it in bigTeamIds }
                            val genCount = weekByes.count { it in genTeamIds }
                            val bigPenalty = if (isBig && bigCount >= 1) 1000 * bigCount else 0
                            val genPenalty = if (isGen && genCount >= 1) 1200 * genCount else 0
                            val spreadScore = weekByes.size * 10
                            val adjacentPenalty = if ((wk - 1) in currentTeamByes || (wk + 1) in currentTeamByes) 500 else 0
                            bigPenalty + genPenalty + spreadScore + adjacentPenalty
                        } ?: (1..totalWeeks).firstOrNull { wk ->
                        wk !in currentTeamByes && team.id !in lockedBusy[wk].orEmpty()
                    } ?: break

                    byesByWeek[bestWeek]?.add(team.id)
                    teamByeWeeks[team.id]?.add(bestWeek)
                }
            }

            // Ensure every week has an even number of active teams so no team is stranded
            val oddByeWeeks = (1..totalWeeks).filter { wk ->
                val activeCount = n - (byesByWeek[wk]?.size ?: 0)
                activeCount % 2 != 0
            }.toMutableList()

            // Repair parity across weeks by shifting a non-star team between two odd weeks if possible
            while (oddByeWeeks.size >= 2) {
                val wFrom = oddByeWeeks.removeAt(0)
                val wTo = oddByeWeeks.removeAt(0)
                val movable = byesByWeek[wFrom].orEmpty().firstOrNull { tid ->
                    tid !in lockedBusy[wTo].orEmpty() &&
                        tid !in showcaseBusyByWeek[wTo].orEmpty() &&
                        wTo !in teamByeWeeks[tid].orEmpty()
                }
                if (movable != null) {
                    byesByWeek[wFrom]?.remove(movable)
                    byesByWeek[wTo]?.add(movable)
                    teamByeWeeks[movable]?.remove(wFrom)
                    teamByeWeeks[movable]?.add(wTo)
                }
            }
        }

        // 4. Pair active teams each week prioritizing: 2x Division -> Conference -> Interleague Showcase
        val pairMeetings = mutableMapOf<String, Int>()
        val homeCounts = mutableMapOf<String, Int>()
        val awayCounts = mutableMapOf<String, Int>()
        val allGames = mutableListOf<ScheduledGame>()
        var gameCounter = 1

        fun pairKey(a: String, b: String): String = if (a < b) "$a|$b" else "$b|$a"

        fun coTenantIds(team: Team): Set<String> {
            val sameCity = teams.filter { it.id != team.id && it.city.equals(team.city, ignoreCase = true) }.map { it.id }
            return (sameCity + listOfNotNull(team.sharedStadiumWithTeamId)).toSet()
        }

        for (week in 1..totalWeeks) {
            val weekGamesRaw = mutableListOf<RawMatchup>()
            val assignedTeams = mutableSetOf<String>()
            val byeSet = byesByWeek[week].orEmpty()

            // Pre-place locked matchups
            for (spec in validLocked.filter { it.week == week }) {
                if (spec.homeId !in byeSet && spec.awayId !in byeSet &&
                    spec.homeId !in assignedTeams && spec.awayId !in assignedTeams
                ) {
                    assignedTeams.add(spec.homeId)
                    assignedTeams.add(spec.awayId)
                    val k = pairKey(spec.homeId, spec.awayId)
                    pairMeetings[k] = (pairMeetings[k] ?: 0) + 1
                    weekGamesRaw.add(
                        RawMatchup(
                            homeId = spec.homeId,
                            awayId = spec.awayId,
                            isLocked = true,
                            holidayTag = spec.holidayTag,
                            isOverseasShowcase = (teamById[spec.homeId]?.continentBloc != teamById[spec.awayId]?.continentBloc)
                        )
                    )
                }
            }

            // Pre-place overseas showcases
            for ((wk, ov, dom) in overseasShowcases) {
                if (wk == week && ov.id !in byeSet && dom.id !in byeSet &&
                    ov.id !in assignedTeams && dom.id !in assignedTeams
                ) {
                    assignedTeams.add(ov.id)
                    assignedTeams.add(dom.id)
                    val k = pairKey(ov.id, dom.id)
                    pairMeetings[k] = (pairMeetings[k] ?: 0) + 1
                    val ovHome = (wk % 2 == 0)
                    weekGamesRaw.add(
                        RawMatchup(
                            homeId = if (ovHome) ov.id else dom.id,
                            awayId = if (ovHome) dom.id else ov.id,
                            isLocked = false,
                            holidayTag = null,
                            isOverseasShowcase = true
                        )
                    )
                }
            }

            val remaining = teams.filter { it.id !in byeSet && it.id !in assignedTeams }.toMutableList()
            remaining.shuffle(rng)

            // Match remaining teams with preference: 2x Division -> Conference -> Interleague
            val pairs = buildBestMatching(remaining, pairMeetings)
            val weekHomeTeams = weekGamesRaw.map { it.homeId }.toMutableSet()

            for ((t1, t2) in pairs) {
                val k = pairKey(t1.id, t2.id)
                pairMeetings[k] = (pairMeetings[k] ?: 0) + 1

                val t1CoTenants = coTenantIds(t1)
                val t2CoTenants = coTenantIds(t2)
                val t1BlockedHome = t1CoTenants.any { it in weekHomeTeams }
                val t2BlockedHome = t2CoTenants.any { it in weekHomeTeams }

                val t1Home = when {
                    t1BlockedHome && !t2BlockedHome -> false
                    t2BlockedHome && !t1BlockedHome -> true
                    else -> {
                        val t1Diff = (homeCounts[t1.id] ?: 0) - (awayCounts[t1.id] ?: 0)
                        val t2Diff = (homeCounts[t2.id] ?: 0) - (awayCounts[t2.id] ?: 0)
                        t1Diff <= t2Diff
                    }
                }
                val homeTeam = if (t1Home) t1 else t2
                val awayTeam = if (t1Home) t2 else t1
                weekHomeTeams.add(homeTeam.id)
                homeCounts[homeTeam.id] = (homeCounts[homeTeam.id] ?: 0) + 1
                awayCounts[awayTeam.id] = (awayCounts[awayTeam.id] ?: 0) + 1

                weekGamesRaw.add(
                    RawMatchup(
                        homeId = homeTeam.id,
                        awayId = awayTeam.id,
                        isLocked = false,
                        holidayTag = null,
                        isOverseasShowcase = (homeTeam.continentBloc != awayTeam.continentBloc)
                    )
                )
            }

            // Score hype and assign broadcast slots ('primeTime', 'streaming', 'regional')
            val scoredGames = weekGamesRaw.map { raw ->
                val home = teamById[raw.homeId]
                val away = teamById[raw.awayId]
                val homeStar = players.filter { it.teamId == raw.homeId }.maxOfOrNull { it.rating } ?: 78
                val awayStar = players.filter { it.teamId == raw.awayId }.maxOfOrNull { it.rating } ?: 78
                val bigBonus = (if (home?.marketTier == "big") 8 else 0) + (if (away?.marketTier == "big") 8 else 0)
                val divBonus = if (home != null && away != null && home.divisionId == away.divisionId) 7 else 0
                val genBonus = if (raw.homeId in genTeamIds || raw.awayId in genTeamIds) 15 else 0
                val overseasBonus = if (raw.isOverseasShowcase) 8 else 0
                val baseHype = ((homeStar + awayStar) / 2 - 24 + bigBonus + divBonus + genBonus + overseasBonus + rng.nextInt(-3, 6))
                    .coerceIn(42, 99)
                val finalHype = if (raw.isLocked) maxOf(baseHype, 95) else baseHype
                raw to finalHype
            }.sortedByDescending { it.second }

            val primeCount = if (scoredGames.size >= 10) 2 else 1
            val streamCutoff = primeCount + 3

            scoredGames.forEachIndexed { idx, (raw, hype) ->
                val slot = when {
                    raw.isLocked || idx < primeCount -> "primeTime"
                    raw.isOverseasShowcase || idx < streamCutoff -> "streaming"
                    else -> "regional"
                }
                allGames.add(
                    ScheduledGame(
                        id = "g_w${week}_${gameCounter++}",
                        week = week,
                        homeId = raw.homeId,
                        awayId = raw.awayId,
                        broadcastSlot = slot,
                        hypeScore = hype,
                        isLockedMatchup = raw.isLocked,
                        holidayTag = raw.holidayTag,
                        isOverseasShowcase = raw.isOverseasShowcase
                    )
                )
            }
        }

        return allGames.sortedWith(compareBy<ScheduledGame> { it.week }.thenByDescending { it.hypeScore })
    }

    private fun buildBestMatching(
        remaining: MutableList<Team>,
        pairMeetings: Map<String, Int>
    ): List<Pair<Team, Team>> {
        val result = mutableListOf<Pair<Team, Team>>()
        val pool = remaining.toMutableList()
        while (pool.size >= 2) {
            val a = pool.removeAt(0)
            val bestIdx = pool.indices.minByOrNull { idx ->
                val b = pool[idx]
                val key = if (a.id < b.id) "${a.id}|${b.id}" else "${b.id}|${a.id}"
                val played = pairMeetings[key] ?: 0
                val tierScore = when {
                    a.divisionId == b.divisionId && played < 2 -> 0
                    a.conferenceId == b.conferenceId && played == 0 -> 10
                    a.divisionId == b.divisionId -> 15
                    a.conferenceId == b.conferenceId -> 25
                    else -> 40
                }
                tierScore + played * 30
            } ?: 0
            val b = pool.removeAt(bestIdx)
            result.add(a to b)
        }
        return result
    }

    /**
     * Pre-season Bye Week Swap between two teams.
     * Swaps a bye week from Team A with a bye week from Team B while preserving game counts,
     * locked matchups, and dual-market stadium co-tenant separation.
     */
    fun swapTeamByes(
        schedule: List<ScheduledGame>,
        teams: List<Team>,
        players: List<Player>,
        teamAId: String,
        teamBId: String,
        gamesPerTeam: Int,
        byeWeeksPerTeam: Int,
        lockedMatchups: List<LockedMatchupSpec>
    ): List<ScheduledGame>? {
        if (teamAId == teamBId) return null
        val totalWeeks = gamesPerTeam + byeWeeksPerTeam
        if (byeWeeksPerTeam <= 0 || schedule.any { it.played }) return null

        val teamAByes = (1..totalWeeks).filter { wk ->
            schedule.none { it.week == wk && (it.homeId == teamAId || it.awayId == teamAId) }
        }
        val teamBByes = (1..totalWeeks).filter { wk ->
            schedule.none { it.week == wk && (it.homeId == teamBId || it.awayId == teamBId) }
        }

        val lockedSetA = lockedMatchups.filter { it.homeId == teamAId || it.awayId == teamAId }.map { it.week }.toSet()
        val lockedSetB = lockedMatchups.filter { it.homeId == teamBId || it.awayId == teamBId }.map { it.week }.toSet()

        val wkA = teamAByes.firstOrNull { it !in teamBByes && it !in lockedSetB } ?: return null
        val wkB = teamBByes.firstOrNull { it !in teamAByes && it !in lockedSetA } ?: return null

        val gameBInWkA = schedule.find { it.week == wkA && (it.homeId == teamBId || it.awayId == teamBId) }
        val gameAInWkB = schedule.find { it.week == wkB && (it.homeId == teamAId || it.awayId == teamAId) }

        val oppB = gameBInWkA?.let { if (it.homeId == teamBId) it.awayId else it.homeId }
        val oppA = gameAInWkB?.let { if (it.homeId == teamAId) it.awayId else it.homeId }

        val canSurgicalSwap = gameBInWkA != null && gameAInWkB != null &&
            !gameBInWkA.isLockedMatchup && !gameAInWkB.isLockedMatchup &&
            oppB != teamAId && oppA != teamBId

        if (canSurgicalSwap && oppB != null && oppA != null) {
            val teamById = teams.associateBy { it.id }
            fun homeSafe(week: Int, prefHome: String, other: String, currentSchedule: List<ScheduledGame>): Pair<String, String> {
                val prefTeam = teamById[prefHome]
                val coId = prefTeam?.sharedStadiumWithTeamId
                val coAtHome = coId != null && currentSchedule.any { it.week == week && it.homeId == coId }
                return if (coAtHome) other to prefHome else prefHome to other
            }

            val updated = schedule.map { g ->
                when (g.id) {
                    gameBInWkA!!.id -> {
                        val prefH = if (g.homeId == teamBId) teamAId else g.homeId
                        val prefA = if (g.homeId == teamBId) oppB else teamAId
                        val (h, a) = homeSafe(wkA, prefH, prefA, schedule.filterNot { it.id == g.id })
                        g.copy(homeId = h, awayId = a)
                    }
                    gameAInWkB!!.id -> {
                        val prefH = if (g.homeId == teamAId) teamBId else g.homeId
                        val prefA = if (g.homeId == teamAId) oppA else teamBId
                        val (h, a) = homeSafe(wkB, prefH, prefA, schedule.filterNot { it.id == g.id })
                        g.copy(homeId = h, awayId = a)
                    }
                    else -> g
                }
            }
            return updated
        }

        // Fallback: rebuild schedule cleanly with explicit swapped bye weeks
        val explicit = mutableMapOf<String, Set<Int>>()
        teams.forEach { t ->
            val currentByes = (1..totalWeeks).filter { wk ->
                schedule.none { it.week == wk && (it.homeId == t.id || it.awayId == t.id) }
            }.toMutableSet()
            when (t.id) {
                teamAId -> {
                    currentByes.remove(wkA)
                    currentByes.add(wkB)
                }
                teamBId -> {
                    currentByes.remove(wkB)
                    currentByes.add(wkA)
                }
            }
            explicit[t.id] = currentByes
        }
        return generateRegularSchedule(
            teams = teams,
            players = players,
            gamesPerTeam = gamesPerTeam,
            byeWeeksPerTeam = byeWeeksPerTeam,
            lockedMatchups = lockedMatchups,
            explicitByeWeeks = explicit
        )
    }

    fun teamsOnByeForWeek(state: LeagueState, week: Int): List<Team> {
        val sportMeta = SportsConfig.sports[state.sport] ?: SportsConfig.sports.getValue("football")
        val regWeeks = sportMeta.gamesPerTeam + state.alignment.byeWeeksPerTeam
        if (week !in 1..regWeeks) return emptyList()
        val playingIds = state.schedule.filter { it.week == week && !it.isPlayoff }
            .flatMap { listOf(it.homeId, it.awayId) }
            .toSet()
        return state.teams.filter { it.id !in playingIds }
    }

    private data class RawMatchup(
        val homeId: String,
        val awayId: String,
        val isLocked: Boolean,
        val holidayTag: String?,
        val isOverseasShowcase: Boolean
    )
}

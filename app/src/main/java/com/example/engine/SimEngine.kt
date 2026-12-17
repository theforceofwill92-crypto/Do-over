package com.example.engine

import com.example.data.CrisisData
import com.example.model.*
import kotlin.math.roundToInt
import kotlin.random.Random

object SimEngine {

    fun advanceWeek(currentState: LeagueState, rng: Random = Random.Default): LeagueState {
        if (currentState.firedReason != null || currentState.isRetired) return currentState
        // Single Active Modal Guard
        if (currentState.activeCrisis != null) return currentState

        val sportMeta = SportsConfig.sports[currentState.sport] ?: SportsConfig.sports.getValue("football")
        val regWeeks = SportsConfig.totalRegularWeeks(currentState.sport, currentState.alignment.byeWeeksPerTeam)
        val maxPlayoffWeek = regWeeks + if (currentState.alignment.playoffPreset == "pennant_only") 1 else 3

        // Check if season is finished -> Run Offseason Rollover
        if (currentState.week > maxPlayoffWeek || currentState.lockoutState.stage == 3) {
            return processOffseasonRollover(currentState, rng)
        }

        val currentWeek = currentState.week
        val teamsMap = currentState.teams.associateBy { it.id }.toMutableMap()
        val playersList = currentState.players.toMutableList()
        val news = currentState.newsTicker.toMutableList()
        val updatedRecords = currentState.recordBook.toMutableMap()
        val updatedSchedule = currentState.schedule.toMutableList()
        var cash = currentState.leagueCash
        var smApp = currentState.smallMarketApproval
        var bmApp = currentState.bigMarketApproval
        var unionApp = currentState.unionHappiness
        var fanApp = currentState.fanSentiment
        var sponsorApp = currentState.sponsorTrust
        var tvHype = currentState.tvHype
        var lowFanWeeks = currentState.lowFanBoycottWeeks
        var championshipsAwarded = currentState.championshipsAwarded
        val champHistory = currentState.championsHistory.toMutableList()

        // Lockout stage cancellations
        val isWeekCanceledByLockout = currentState.lockoutState.active && (
            currentState.lockoutState.stage >= 3 ||
                (currentState.lockoutState.stage == 2 && currentWeek > regWeeks / 2) ||
                (currentState.lockoutState.stage == 1 && currentWeek <= 2)
            )

        if (isWeekCanceledByLockout) {
            for (i in updatedSchedule.indices) {
                if (updatedSchedule[i].week == currentWeek && !updatedSchedule[i].played) {
                    updatedSchedule[i] = updatedSchedule[i].copy(canceledByLockout = true)
                }
            }
            fanApp = (fanApp - 5).coerceIn(0, 100)
            sponsorApp = (sponsorApp - 4).coerceIn(0, 100)
            cash -= 4.0
            news.add(
                0,
                NewsItem(
                    id = "n_lock_${currentState.year}_$currentWeek",
                    year = currentState.year,
                    week = currentWeek,
                    category = "LABOR",
                    headline = "Week $currentWeek wiped out by ongoing Lockout! Fans & sponsors fuming."
                )
            )
        } else {
            // Simulate all scheduled games for currentWeek
            for (i in updatedSchedule.indices) {
                val game = updatedSchedule[i]
                if (game.week == currentWeek && !game.played && !game.canceledByLockout) {
                    val home = teamsMap[game.homeId] ?: continue
                    val away = teamsMap[game.awayId] ?: continue
                    val homeRoster = playersList.filter { it.teamId == home.id }
                    val awayRoster = playersList.filter { it.teamId == away.id }

                    val box = BoxScoreGenerator.simulateGame(
                        game = game,
                        home = home,
                        away = away,
                        homeRoster = homeRoster,
                        awayRoster = awayRoster,
                        state = currentState,
                        rng = rng
                    )
                    updatedSchedule[i] = game.copy(played = true, boxScore = box)

                    // Update standings (regular season) or playoff news
                    if (!game.isPlayoff) {
                        val homeWon = box.homeScore > box.awayScore
                        val awayWon = box.awayScore > box.homeScore
                        val tie = box.homeScore == box.awayScore
                        teamsMap[home.id] = home.copy(
                            wins = home.wins + if (homeWon) 1 else 0,
                            losses = home.losses + if (awayWon) 1 else 0,
                            ties = home.ties + if (tie) 1 else 0,
                            pointsFor = home.pointsFor + box.homeScore,
                            pointsAgainst = home.pointsAgainst + box.awayScore,
                            fatigue = (home.fatigue + if (home.continentBloc != away.continentBloc) 6 else 2).coerceAtMost(40),
                            cinderellaBuffWeeks = (home.cinderellaBuffWeeks - 1).coerceAtLeast(0),
                            weeksHeld = if (home.isLeagueOwned) home.weeksHeld + 1 else home.weeksHeld,
                            conflictMeter = if (home.isLeagueOwned && !home.blindTrustActive) (home.conflictMeter + 4).coerceAtMost(100) else home.conflictMeter
                        )
                        teamsMap[away.id] = away.copy(
                            wins = away.wins + if (awayWon) 1 else 0,
                            losses = away.losses + if (homeWon) 1 else 0,
                            ties = away.ties + if (tie) 1 else 0,
                            pointsFor = away.pointsFor + box.awayScore,
                            pointsAgainst = away.pointsAgainst + box.awayScore,
                            fatigue = (away.fatigue + if (home.continentBloc != away.continentBloc) 8 else 3).coerceAtMost(40),
                            cinderellaBuffWeeks = (away.cinderellaBuffWeeks - 1).coerceAtLeast(0),
                            weeksHeld = if (away.isLeagueOwned) away.weeksHeld + 1 else away.weeksHeld,
                            conflictMeter = if (away.isLeagueOwned && !away.blindTrustActive) (away.conflictMeter + 4).coerceAtMost(100) else away.conflictMeter
                        )
                    }

                    // Update player cumulative season stats & records
                    val statsById = box.playerStats.associateBy { it.playerId }
                    for (pIdx in playersList.indices) {
                        val p = playersList[pIdx]
                        val st = statsById[p.id]
                        if (st != null) {
                            playersList[pIdx] = p.copy(
                                currentPrimaryStat = p.currentPrimaryStat + st.stat1,
                                currentSecondaryStat = p.currentSecondaryStat + st.stat2,
                                currentTertiaryStat = p.currentTertiaryStat + st.stat3,
                                gamesPlayedThisYear = p.gamesPlayedThisYear + 1
                            )
                        }
                    }

                    if (box.isRecordBreaking && box.recordNote != null) {
                        val top = box.playerStats.maxByOrNull { it.stat1 }
                        if (top != null) {
                            val tAbbr = teamsMap[top.teamId]?.abbreviation ?: "PRO"
                            updatedRecords["single_game_1"] = RecordEntry(
                                recordKey = "single_game_1",
                                label = "Single-Game ${sportMeta.leaderLabel1}",
                                holderName = top.playerName,
                                teamAbbr = tAbbr,
                                value = top.stat1,
                                yearSet = currentState.year
                            )
                            tvHype = (tvHype + 3).coerceAtMost(100)
                            fanApp = (fanApp + 2).coerceAtMost(100)
                            news.add(0, NewsItem("n_rec_${game.id}", currentState.year, currentWeek, "GAME", box.recordNote))
                        }
                    }
                }
            }

            // Bye-week rest recovery for teams not playing in currentWeek
            if (currentWeek <= regWeeks) {
                val playingIds = updatedSchedule
                    .filter { it.week == currentWeek && !it.canceledByLockout }
                    .flatMap { listOf(it.homeId, it.awayId) }
                    .toSet()
                teamsMap.keys.forEach { tid ->
                    if (tid !in playingIds) {
                        val t = teamsMap[tid] ?: return@forEach
                        teamsMap[tid] = t.copy(fatigue = (t.fatigue - 12).coerceAtLeast(0))
                    }
                }
            }

            // Injuries & recovery
            val safetyMod = if ("player_safety_protocol" in currentState.alignment.leagueRules) 0.7 else 1.0
            for (pIdx in playersList.indices) {
                val p = playersList[pIdx]
                if (p.injuryWeeks > 0) {
                    playersList[pIdx] = p.copy(injuryWeeks = p.injuryWeeks - 1)
                } else if (!p.bannedForLife && rng.nextDouble() < 0.006 * safetyMod) {
                    playersList[pIdx] = p.copy(
                        injuryWeeks = rng.nextInt(1, 5),
                        careerInjuries = p.careerInjuries + 1
                    )
                }
            }

            // Weekly revenue & expenses
            val mogulTvMult = if (currentState.archetype == "mogul") 1.15 else 1.0
            val weeklyMedia = (
                (currentState.broadcastDeals.flagshipNetwork?.annualValueMillions ?: 0.0) +
                    (currentState.broadcastDeals.cablePackage?.annualValueMillions ?: 0.0) +
                    (currentState.broadcastDeals.streamingExclusive?.annualValueMillions ?: 0.0) +
                    (currentState.broadcastDeals.pacificStreamingSlot?.annualValueMillions ?: 0.0)
                ) / regWeeks.toDouble()
            val weeklySponsor = (
                (currentState.leagueSponsors.apparel?.annualValueMillions ?: 0.0) +
                    (currentState.leagueSponsors.beverage?.annualValueMillions ?: 0.0) +
                    (currentState.leagueSponsors.tech?.annualValueMillions ?: 0.0) +
                    (currentState.leagueSponsors.betting?.annualValueMillions ?: 0.0)
                ) / regWeeks.toDouble()
            val leagueOwnedDrain = teamsMap.values.count { it.isLeagueOwned } * 1.4
            val replayTechCost = if ("automated_officiating" in currentState.alignment.leagueRules) 0.4 else 0.0
            val netWeekly = (weeklyMedia * mogulTvMult) + weeklySponsor + 1.1 - leagueOwnedDrain - replayTechCost
            cash = ((cash + netWeekly) * 10.0).roundToInt() / 10.0

            // Rule drift
            val ruleList = SportsConfig.availableRules.filter { it.id in currentState.alignment.leagueRules }
            if (ruleList.isNotEmpty() && currentWeek % 4 == 0) {
                tvHype = (tvHype + ruleList.sumOf { it.tvHypeMod } / 2).coerceIn(0, 100)
                unionApp = (unionApp + ruleList.sumOf { it.unionMod } / 2).coerceIn(0, 100)
                fanApp = (fanApp + ruleList.sumOf { it.fanMod } / 2).coerceIn(0, 100)
            }
        }

        // Seed Playoffs if regular season just finished, or advance playoff bracket
        if (currentWeek == regWeeks) {
            val playoffGames = buildPlayoffNextRound(
                teams = teamsMap.values.toList(),
                roundWeek = regWeeks + 1,
                preset = currentState.alignment.playoffPreset,
                conferences = currentState.alignment.conferences,
                existingGames = updatedSchedule,
                regWeeks = regWeeks
            )
            updatedSchedule.addAll(playoffGames)
            news.add(0, NewsItem("n_po_start_${currentState.year}", currentState.year, currentWeek, "GAME", "Regular season concludes! Playoff bracket is set for ${sportMeta.championshipName}."))
        } else if (currentWeek in (regWeeks + 1) until maxPlayoffWeek) {
            val nextRoundGames = buildPlayoffNextRound(
                teams = teamsMap.values.toList(),
                roundWeek = currentWeek + 1,
                preset = currentState.alignment.playoffPreset,
                conferences = currentState.alignment.conferences,
                existingGames = updatedSchedule,
                regWeeks = regWeeks
            )
            updatedSchedule.addAll(nextRoundGames)
        } else if (currentWeek == maxPlayoffWeek) {
            val finalsGame = updatedSchedule.lastOrNull { it.week == maxPlayoffWeek && it.isPlayoff && it.played }
            val box = finalsGame?.boxScore
            if (finalsGame != null && box != null) {
                val winnerId = if (box.homeScore >= box.awayScore) finalsGame.homeId else finalsGame.awayId
                val loserId = if (winnerId == finalsGame.homeId) finalsGame.awayId else finalsGame.homeId
                val winner = teamsMap[winnerId]
                val loser = teamsMap[loserId]
                if (winner != null) {
                    teamsMap[winner.id] = winner.copy(championships = winner.championships + 1)
                    championshipsAwarded += 1
                    champHistory.add(
                        0,
                        ChampionRecord(
                            year = currentState.year,
                            teamId = winner.id,
                            teamName = "${winner.city} ${winner.name}",
                            teamAbbr = winner.abbreviation,
                            runnerUpAbbr = loser?.abbreviation ?: "OPP",
                            finalsScore = "${box.homeScore}-${box.awayScore}",
                            mvpName = box.mvpName
                        )
                    )
                    news.add(
                        0,
                        NewsItem(
                            id = "n_champ_${currentState.year}",
                            year = currentState.year,
                            week = currentWeek,
                            category = "GAME",
                            headline = "${winner.city} ${winner.name} win ${currentState.year} ${sportMeta.championshipName}! MVP: ${box.mvpName}"
                        )
                    )
                }
            }
        }

        // Boycott counter
        lowFanWeeks = if (fanApp < 25) lowFanWeeks + 1 else 0
        var firedReason: String? = null
        if (lowFanWeeks >= 3) {
            firedReason = "Sustained Fan Boycott (<25% sentiment for 3 consecutive weeks) forced your resignation."
        }

        var intermediateState = currentState.copy(
            week = currentWeek + 1,
            leagueCash = cash,
            peakCash = maxOf(currentState.peakCash, cash),
            smallMarketApproval = smApp,
            bigMarketApproval = bmApp,
            unionHappiness = unionApp,
            fanSentiment = fanApp,
            sponsorTrust = sponsorApp,
            tvHype = tvHype,
            lowFanBoycottWeeks = lowFanWeeks,
            championshipsAwarded = championshipsAwarded,
            teams = teamsMap.values.toList(),
            players = playersList,
            schedule = updatedSchedule,
            newsTicker = news.take(40),
            recordBook = updatedRecords,
            championsHistory = champHistory,
            firedReason = firedReason
        )

        // Rival League growth
        if (intermediateState.rivalLeague.isActive) {
            val rival = intermediateState.rivalLeague
            intermediateState = intermediateState.copy(
                rivalLeague = rival.copy(
                    hype = (rival.hype + rng.nextInt(-1, 3)).coerceIn(10, 99)
                )
            )
        }

        // Evaluate Crisis Director (strictly guarded inside CrisisData)
        if (intermediateState.firedReason == null && currentWeek <= regWeeks) {
            val crisis = CrisisData.evaluateWeeklyCrisis(intermediateState, rng)
            if (crisis != null) {
                intermediateState = intermediateState.copy(activeCrisis = crisis)
            }
        }

        return intermediateState
    }

    private fun buildPlayoffNextRound(
        teams: List<Team>,
        roundWeek: Int,
        preset: String,
        conferences: List<String>,
        existingGames: List<ScheduledGame>,
        regWeeks: Int
    ): List<ScheduledGame> {
        val confChamps = conferences.mapNotNull { conf ->
            teams.filter { it.conferenceId == conf }
                .maxByOrNull { it.wins * 1000 + (it.pointsFor - it.pointsAgainst) }
        }
        val rankedAll = teams.sortedByDescending { it.wins * 1000 + (it.pointsFor - it.pointsAgainst) }

        if (preset == "pennant_only") {
            val t1 = confChamps.getOrNull(0) ?: rankedAll.getOrNull(0) ?: return emptyList()
            val t2 = confChamps.getOrNull(1) ?: rankedAll.firstOrNull { it.id != t1.id } ?: return emptyList()
            return listOf(
                ScheduledGame("po_f_$roundWeek", roundWeek, t1.id, t2.id, "primeTime", 99, isPlayoff = true, playoffRoundLabel = "Championship Final")
            )
        }

        val roundIndex = roundWeek - regWeeks
        return when (roundIndex) {
            1 -> {
                val seeded = (confChamps + rankedAll.filter { r -> confChamps.none { it.id == r.id } }).take(8)
                val games = mutableListOf<ScheduledGame>()
                if (seeded.size >= 8) {
                    games += ScheduledGame("po_qf_1", roundWeek, seeded[0].id, seeded[7].id, "primeTime", 91, isPlayoff = true, playoffRoundLabel = "Quarterfinal 1")
                    games += ScheduledGame("po_qf_2", roundWeek, seeded[3].id, seeded[4].id, "streaming", 88, isPlayoff = true, playoffRoundLabel = "Quarterfinal 2")
                    games += ScheduledGame("po_qf_3", roundWeek, seeded[1].id, seeded[6].id, "primeTime", 90, isPlayoff = true, playoffRoundLabel = "Quarterfinal 3")
                    games += ScheduledGame("po_qf_4", roundWeek, seeded[2].id, seeded[5].id, "streaming", 89, isPlayoff = true, playoffRoundLabel = "Quarterfinal 4")
                }
                games
            }
            2 -> {
                val prevWinners = existingGames.filter { it.week == roundWeek - 1 && it.isPlayoff && it.played }
                    .mapNotNull { g ->
                        val b = g.boxScore ?: return@mapNotNull null
                        if (b.homeScore >= b.awayScore) g.homeId else g.awayId
                    }
                val games = mutableListOf<ScheduledGame>()
                if (prevWinners.size >= 4) {
                    games += ScheduledGame("po_cf_1", roundWeek, prevWinners[0], prevWinners[1], "primeTime", 95, isPlayoff = true, playoffRoundLabel = "Semifinal 1")
                    games += ScheduledGame("po_cf_2", roundWeek, prevWinners[2], prevWinners[3], "primeTime", 95, isPlayoff = true, playoffRoundLabel = "Semifinal 2")
                }
                games
            }
            else -> {
                val confWinners = existingGames.filter { it.week == roundWeek - 1 && it.isPlayoff && it.played }
                    .mapNotNull { g ->
                        val b = g.boxScore ?: return@mapNotNull null
                        if (b.homeScore >= b.awayScore) g.homeId else g.awayId
                    }
                if (confWinners.size >= 2) {
                    listOf(
                        ScheduledGame("po_final", roundWeek, confWinners[0], confWinners[1], "primeTime", 99, isPlayoff = true, playoffRoundLabel = "World Championship")
                    )
                } else emptyList()
            }
        }
    }

    private fun processOffseasonRollover(state: LeagueState, rng: Random): LeagueState {
        val sportMeta = SportsConfig.sports[state.sport] ?: SportsConfig.sports.getValue("football")
        val nextYear = state.year + 1
        val news = state.newsTicker.toMutableList()
        val hof = state.hallOfFame.toMutableList()
        val updatedRecords = state.recordBook.toMutableMap()

        // 1. Insurance premium & rate hike countdown
        val premium = SportsConfig.insurancePremiumForTier(state.leagueInsurance.tier, state.leagueInsurance.rateHikeYears)
        var cash = ((state.leagueCash - premium) * 10.0).roundToInt() / 10.0
        val nextRateHike = (state.leagueInsurance.rateHikeYears - 1).coerceAtLeast(0)

        // Check Insolvency Firing at Offseason (< -25M)
        if (cash < -25.0) {
            return state.copy(
                leagueCash = cash,
                firedReason = "Insolvency: League treasury fell to $${cash}M (below -$25M threshold) at $nextYear offseason audit."
            )
        }

        // 2. Lockout / CBA rollover
        val nextCbaYears = (state.cbaYearsLeft - 1).coerceAtLeast(0)
        val canceledFull = state.lockoutState.stage == 3
        val nextConsecutiveCanceled = if (canceledFull) state.lockoutState.consecutiveCanceledSeasons + 1 else 0
        if (nextConsecutiveCanceled >= 2) {
            return state.copy(
                lockoutState = state.lockoutState.copy(consecutiveCanceledSeasons = nextConsecutiveCanceled),
                firedReason = "Labor Collapse: Two consecutive canceled seasons forced the owners to fire you."
            )
        }

        // 3. Check season records & induct Hall of Fame
        val topSeasonPlayer = state.players.maxByOrNull { it.currentPrimaryStat }
        val prevSeasonRec = updatedRecords["season_1"]?.value ?: 0
        if (topSeasonPlayer != null && topSeasonPlayer.currentPrimaryStat > prevSeasonRec) {
            val abbr = state.teams.find { it.id == topSeasonPlayer.teamId }?.abbreviation ?: "PRO"
            updatedRecords["season_1"] = RecordEntry(
                recordKey = "season_1",
                label = "Single-Season ${sportMeta.leaderLabel1}",
                holderName = topSeasonPlayer.name,
                teamAbbr = abbr,
                value = topSeasonPlayer.currentPrimaryStat,
                yearSet = state.year
            )
        }

        var nextPlayerIdCounter = state.players.size + state.seasonsCompleted * 40 + 500
        val nextPlayers = mutableListOf<Player>()
        for (p in state.players) {
            if (p.bannedForLife) continue
            val teamAbbr = state.teams.find { it.id == p.teamId }?.abbreviation ?: "PRO"
            val log = PlayerSeasonLog(
                year = state.year,
                teamAbbr = teamAbbr,
                gamesPlayed = p.gamesPlayedThisYear,
                primaryStat = p.currentPrimaryStat,
                secondaryStat = p.currentSecondaryStat,
                tertiaryStat = p.currentTertiaryStat
            )
            val newAge = p.age + 1
            val retires = newAge >= 38 || (newAge >= 35 && rng.nextFloat() < 0.4f)
            if (retires) {
                if (p.rating >= 86 || p.isGenerational) {
                    hof.add(
                        0,
                        HallOfFameEntry(
                            playerId = p.id,
                            name = p.name,
                            position = p.position,
                            inductedYear = nextYear,
                            primaryTeamAbbr = teamAbbr,
                            careerPeakRating = p.rating,
                            careerHighlight = "${p.seasonLogs.size + 1} Pro Seasons • ${if (p.isGenerational) "Generational Icon" else "All-League Star"}"
                        )
                    )
                    news.add(0, NewsItem("n_hof_${p.id}", nextYear, 1, "HOF", "${p.name} ($teamAbbr) inducted into the Hall of Fame!"))
                }
                // Draft replacement rookie
                nextPlayers += LeagueGenerator.generatePlayer(
                    id = "pl_${nextPlayerIdCounter++}",
                    teamId = p.teamId,
                    position = p.position,
                    rating = rng.nextInt(70, 86),
                    isGenerational = rng.nextFloat() < 0.08f,
                    playerMakeup = state.playerMakeup,
                    currentYear = nextYear,
                    rng = rng
                )
            } else {
                val progression = when {
                    newAge <= 25 -> rng.nextInt(0, 4)
                    newAge <= 30 -> rng.nextInt(-1, 2)
                    else -> rng.nextInt(-4, 0)
                }
                nextPlayers += p.copy(
                    age = newAge,
                    rating = (p.rating + progression).coerceIn(62, 99),
                    seasonLogs = (p.seasonLogs + log).takeLast(12),
                    currentPrimaryStat = 0,
                    currentSecondaryStat = 0,
                    currentTertiaryStat = 0,
                    gamesPlayedThisYear = 0,
                    injuryWeeks = 0
                )
            }
        }

        // 4. Reset teams & compress regular season box scores (note: fresh schedule generated, while notable playoff/record/scandal games could be summarized in news)
        val resetTeams = state.teams.map { t ->
            t.copy(wins = 0, losses = 0, ties = 0, pointsFor = 0, pointsAgainst = 0, fatigue = 0, cinderellaBuffWeeks = 0)
        }

        val freshSchedule = ScheduleEngine.generateRegularSchedule(
            teams = resetTeams,
            players = nextPlayers,
            gamesPerTeam = sportMeta.gamesPerTeam,
            byeWeeksPerTeam = state.alignment.byeWeeksPerTeam,
            lockedMatchups = emptyList(),
            rng = rng
        )

        // Check CBA expiration lockout trigger
        val nextLockout = if (nextCbaYears == 0 && !state.lockoutState.active) {
            LockoutState(active = true, stage = 1, consecutiveCanceledSeasons = nextConsecutiveCanceled)
        } else {
            LockoutState(active = false, stage = 0, consecutiveCanceledSeasons = nextConsecutiveCanceled)
        }

        val lockoutCrisis = if (nextLockout.active) {
            ActiveCrisis(
                id = "crisis_cba_$nextYear",
                type = "cba_lockout",
                stage = 1,
                title = "CBA EXPIRED: LOCKOUT STAGE 1",
                headline = "Owners & Union fail to reach deal! Preseason & opening weeks threatened.",
                description = "Your Collective Bargaining Agreement has expired. Negotiate a new 5-year CBA immediately or risk escalating season cancellations (2 canceled seasons = firing).",
                severity = "EMERGENCY",
                options = listOf(
                    CrisisOption(
                        id = "union_friendly_cba",
                        label = "Raise Cap +12% & Revenue Share (-$15M)",
                        subtitle = "Ends Lockout immediately with a 5-year CBA.",
                        cashDelta = -15.0,
                        unionDelta = 16,
                        bigMarketDelta = -6,
                        smallMarketDelta = -4,
                        fanDelta = 10,
                        specialEffect = "resolve_cba_cap_up"
                    ),
                    CrisisOption(
                        id = "owner_friendly_cba",
                        label = "Enforce Hard Split & Guarantee 4 Years",
                        subtitle = "Requires Union Happiness >= 45 or risks escalation.",
                        cashDelta = -5.0,
                        smallMarketDelta = 10,
                        bigMarketDelta = 10,
                        unionDelta = -10,
                        fanDelta = 4,
                        specialEffect = "resolve_cba_owner"
                    ),
                    CrisisOption(
                        id = "stall_lockout",
                        label = "Hold the Line & Escalate Lockout",
                        subtitle = "Saves cash now, advances Lockout toward Half-Season Cancellation.",
                        unionDelta = -15,
                        fanDelta = -12,
                        sponsorDelta = -8,
                        specialEffect = "escalate_lockout"
                    )
                )
            )
        } else null

        // Broadcast deals decrement
        val decDeal: (BroadcastDeal?) -> BroadcastDeal? = { d ->
            if (d == null) null else if (d.yearsRemaining <= 1) null else d.copy(yearsRemaining = d.yearsRemaining - 1)
        }
        val nextDeals = BroadcastDeals(
            flagshipNetwork = decDeal(state.broadcastDeals.flagshipNetwork),
            cablePackage = decDeal(state.broadcastDeals.cablePackage),
            streamingExclusive = decDeal(state.broadcastDeals.streamingExclusive),
            pacificStreamingSlot = decDeal(state.broadcastDeals.pacificStreamingSlot)
        )

        news.add(0, NewsItem("n_off_$nextYear", nextYear, 1, "BUSINESS", "Welcome to the $nextYear season! Insurance premium -$${premium.toInt()}M paid."))

        val compressedNotable = (
            state.schedule.filter { game ->
                game.played && game.boxScore != null && (
                    game.isPlayoff || game.boxScore.isRecordBreaking || game.boxScore.isScandalTagged || game.isFlaggedScandal
                )
            } + state.notableArchiveGames
            ).distinctBy { it.id }.take(80)

        return state.copy(
            year = nextYear,
            week = 1,
            seasonsCompleted = state.seasonsCompleted + 1,
            leagueCash = cash,
            peakCash = maxOf(state.peakCash, cash),
            leagueInsurance = state.leagueInsurance.copy(annualPremium = premium, rateHikeYears = nextRateHike),
            cbaYearsLeft = nextCbaYears,
            lockoutState = nextLockout,
            broadcastDeals = nextDeals,
            alignment = state.alignment.copy(lockedMatchups = emptyList()),
            teams = resetTeams,
            players = nextPlayers,
            schedule = freshSchedule,
            activeCrisis = lockoutCrisis,
            newsTicker = news.take(40),
            hallOfFame = hof,
            recordBook = updatedRecords,
            notableArchiveGames = compressedNotable
        )
    }

    fun applyCrisisResolution(state: LeagueState, option: CrisisOption): LeagueState {
        val crisis = state.activeCrisis ?: return state
        var cash = ((state.leagueCash + option.cashDelta) * 10.0).roundToInt() / 10.0
        var sm = (state.smallMarketApproval + option.smallMarketDelta).coerceIn(0, 100)
        var bm = (state.bigMarketApproval + option.bigMarketDelta).coerceIn(0, 100)
        var union = (state.unionHappiness + option.unionDelta).coerceIn(0, 100)
        var fan = (state.fanSentiment + option.fanDelta).coerceIn(0, 100)
        var sponsor = (state.sponsorTrust + option.sponsorDelta).coerceIn(0, 100)
        var tv = (state.tvHype + option.tvHypeDelta).coerceIn(0, 100)
        var salaryCap = state.salaryCap
        var cbaYears = state.cbaYearsLeft
        var lockout = state.lockoutState
        var sponsors = state.leagueSponsors
        var alignment = state.alignment
        var rival = state.rivalLeague
        var teams = state.teams
        var players = state.players
        var schedule = state.schedule
        var firedReason = state.firedReason
        val news = state.newsTicker.toMutableList()

        when {
            option.specialEffect == "confidence_gamble" -> {
                if (fan < 12) {
                    firedReason = "Board of Governors voted No Confidence after you defied them with Fan Sentiment at $fan%."
                }
            }
            option.specialEffect == "ban_player_for_life" -> {
                players = players.map { if (it.id == crisis.affectedPlayerId) it.copy(bannedForLife = true) else it }
                schedule = schedule.map { if (it.id == crisis.affectedGameId) it.copy(isFlaggedScandal = true) else it }
            }
            option.specialEffect == "suspend_player" -> {
                players = players.map { if (it.id == crisis.affectedPlayerId) it.copy(injuryWeeks = 8) else it }
            }
            option.specialEffect == "ban_and_drop_betting" -> {
                players = players.map { if (it.id == crisis.affectedPlayerId) it.copy(bannedForLife = true) else it }
                sponsors = sponsors.copy(betting = null)
            }
            option.specialEffect == "enable_blind_trust" -> {
                teams = teams.map {
                    if (it.id == crisis.affectedTeamId) it.copy(blindTrustActive = true, conflictMeter = 0) else it
                }
            }
            option.specialEffect == "sell_league_team" -> {
                teams = teams.map {
                    if (it.id == crisis.affectedTeamId) it.copy(isLeagueOwned = false, blindTrustActive = false, conflictMeter = 0) else it
                }
            }
            option.specialEffect == "rival_poach_player" -> {
                val pid = crisis.affectedPlayerId
                if (pid != null) {
                    players = players.filterNot { it.id == pid }
                    rival = rival.copy(hype = (rival.hype + 12).coerceAtMost(100), poachedPlayers = rival.poachedPlayers + pid)
                }
            }
            option.specialEffect == "team_dtc_tv" -> {
                teams = teams.map { if (it.id == crisis.affectedTeamId) it.copy(localTvModel = "Direct_To_Consumer") else it }
            }
            option.specialEffect == "team_pooled_tv" -> {
                teams = teams.map { if (it.id == crisis.affectedTeamId) it.copy(localTvModel = "League_Pooled") else it }
            }
            option.specialEffect == "flag_rematch_target" -> {
                schedule = schedule.map { if (it.id == crisis.affectedGameId) it.copy(isRematchTarget = true) else it }
            }
            option.specialEffect.startsWith("promise_city:") -> {
                val city = option.specialEffect.removePrefix("promise_city:")
                alignment = alignment.copy(promisedExpansionCity = city)
            }
            option.specialEffect == "resolve_cba_cap_up" -> {
                salaryCap = (salaryCap * 1.12).roundToInt().toDouble()
                cbaYears = 5
                lockout = lockout.copy(active = false, stage = 0)
            }
            option.specialEffect == "resolve_cba_owner" -> {
                cbaYears = 4
                lockout = lockout.copy(active = false, stage = 0)
            }
            option.specialEffect == "escalate_lockout" -> {
                val step = if (state.archetype == "diplomat") 1 else 1
                lockout = lockout.copy(active = true, stage = (lockout.stage + step).coerceAtMost(3))
            }
        }

        news.add(0, NewsItem("n_res_${crisis.id}", state.year, state.week, "CRISIS", "RESOLVED: ${crisis.title} -> ${option.label}"))

        return state.copy(
            leagueCash = cash,
            peakCash = maxOf(state.peakCash, cash),
            salaryCap = salaryCap,
            smallMarketApproval = sm,
            bigMarketApproval = bm,
            unionHappiness = union,
            fanSentiment = fan,
            sponsorTrust = sponsor,
            tvHype = tv,
            cbaYearsLeft = cbaYears,
            lockoutState = lockout,
            leagueSponsors = sponsors,
            alignment = alignment,
            rivalLeague = rival,
            teams = teams,
            players = players,
            schedule = schedule,
            activeCrisis = null,
            firedReason = firedReason,
            newsTicker = news.take(40)
        )
    }
}

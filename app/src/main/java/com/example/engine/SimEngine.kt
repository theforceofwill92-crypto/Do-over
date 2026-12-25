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
        val maxPlayoffWeek = PostseasonEngine.maxPlayoffWeekFor(currentState)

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
        var finalsSeriesSummary = currentState.finalsSeriesSummary
        var finalsSeries = currentState.finalsSeries
        val champHistory = currentState.championsHistory.toMutableList()
        val ringsList = currentState.championshipRings.toMutableList()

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
            // Simulate all scheduled games for currentWeek (Finals handled via PostseasonEngine below)
            val processedGameIds = mutableSetOf<String>()
            for (i in updatedSchedule.indices) {
                val game = updatedSchedule[i]
                if (game.played) continue
                if (game.week == currentWeek && !game.canceledByLockout) {
                    if (currentWeek == maxPlayoffWeek && game.isPlayoff && game.id == "po_final") continue
                    if (!processedGameIds.add(game.id)) continue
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
                            pointsAgainst = away.pointsAgainst + box.homeScore,
                            fatigue = (away.fatigue + if (home.continentBloc != away.continentBloc) 8 else 3).coerceAtMost(40),
                            cinderellaBuffWeeks = (away.cinderellaBuffWeeks - 1).coerceAtLeast(0),
                            weeksHeld = if (away.isLeagueOwned) away.weeksHeld + 1 else away.weeksHeld,
                            conflictMeter = if (away.isLeagueOwned && !away.blindTrustActive) (away.conflictMeter + 4).coerceAtMost(100) else away.conflictMeter
                        )
                    }

                    // Update player cumulative season & career stats & records
                    val statsById = box.playerStats.associateBy { it.playerId }
                    for (pIdx in playersList.indices) {
                        val p = playersList[pIdx]
                        val st = statsById[p.id]
                        if (st != null) {
                            val nextCareer1 = p.careerPrimaryStat + st.stat1
                            val nextCareer2 = p.careerSecondaryStat + st.stat2
                            val nextCareer3 = p.careerTertiaryStat + st.stat3
                            playersList[pIdx] = p.copy(
                                currentPrimaryStat = p.currentPrimaryStat + st.stat1,
                                currentSecondaryStat = p.currentSecondaryStat + st.stat2,
                                currentTertiaryStat = p.currentTertiaryStat + st.stat3,
                                careerPrimaryStat = nextCareer1,
                                careerSecondaryStat = nextCareer2,
                                careerTertiaryStat = nextCareer3,
                                gamesPlayedThisYear = p.gamesPlayedThisYear + 1
                            )
                            val abbr = teamsMap[p.teamId]?.abbreviation ?: "PRO"
                            if (nextCareer1 > (updatedRecords["career_1"]?.value ?: 0)) {
                                updatedRecords["career_1"] = RecordEntry(
                                    recordKey = "career_1",
                                    label = "Career ${sportMeta.leaderLabel1} Leader",
                                    holderName = p.name,
                                    teamAbbr = abbr,
                                    value = nextCareer1,
                                    yearSet = currentState.year
                                )
                            }
                            if (nextCareer2 > (updatedRecords["career_2"]?.value ?: 0)) {
                                updatedRecords["career_2"] = RecordEntry(
                                    recordKey = "career_2",
                                    label = "Career ${sportMeta.leaderLabel2} Leader",
                                    holderName = p.name,
                                    teamAbbr = abbr,
                                    value = nextCareer2,
                                    yearSet = currentState.year
                                )
                            }
                        }
                    }

                    if (game.isPlayoff && (home.country != "USA" || away.country != "USA")) {
                        // +15% Playoff Global Merch Boost when non-US clubs compete in postseason
                        cash = ((cash + 2.5) * 10.0).roundToInt() / 10.0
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
                            news.add(0, NewsItem("n_rec_${game.id}", currentState.year, currentWeek, "GAME", box.recordNote, targetType = "boxScore", targetId = game.id))
                        }
                    }
                }
            }

            // Championship Finals Week Resolution (Neutral-Site Super Bowl vs Best-of-7 2-2-1-1-1 / 2-3-2)
            if (currentWeek == maxPlayoffWeek) {
                val finalsIdx = updatedSchedule.indexOfFirst {
                    it.week == maxPlayoffWeek && it.isPlayoff && !it.played && !it.canceledByLockout && it.id == "po_final"
                }
                if (finalsIdx >= 0) {
                    val finalsTemplate = updatedSchedule[finalsIdx]
                    val outcome = PostseasonEngine.simulateFinalsWeek(
                        state = currentState,
                        finalsTemplate = finalsTemplate,
                        teamsMap = teamsMap,
                        playersList = playersList,
                        rng = rng
                    )
                    val decidingGame = outcome.playedGames.last()
                    // Keep only the single summary entry in league.schedule; full Best-of-7 games live in finalsSeries.games
                    updatedSchedule[finalsIdx] = finalsTemplate.copy(
                        played = true,
                        boxScore = decidingGame.boxScore,
                        seriesGameNumber = outcome.playedGames.size,
                        seriesScoreLabel = outcome.finalScoreSummary
                    )
                    finalsSeries = outcome.series
                    outcome.playedGames.forEach { pg ->
                        if (!processedGameIds.add(pg.id)) return@forEach
                        val b = pg.boxScore ?: return@forEach
                        val statsById = b.playerStats.associateBy { it.playerId }
                        for (pIdx in playersList.indices) {
                            val p = playersList[pIdx]
                            val st = statsById[p.id]
                            if (st != null) {
                                playersList[pIdx] = p.copy(
                                    currentPrimaryStat = p.currentPrimaryStat + st.stat1,
                                    currentSecondaryStat = p.currentSecondaryStat + st.stat2,
                                    currentTertiaryStat = p.currentTertiaryStat + st.stat3,
                                    careerPrimaryStat = p.careerPrimaryStat + st.stat1,
                                    careerSecondaryStat = p.careerSecondaryStat + st.stat2,
                                    careerTertiaryStat = p.careerTertiaryStat + st.stat3,
                                    gamesPlayedThisYear = p.gamesPlayedThisYear + 1
                                )
                            }
                        }
                        val hCountry = teamsMap[pg.homeId]?.country ?: "USA"
                        val aCountry = teamsMap[pg.awayId]?.country ?: "USA"
                        if (hCountry != "USA" || aCountry != "USA") {
                            cash = ((cash + 2.5) * 10.0).roundToInt() / 10.0
                        }
                    }
                    cash = ((cash + outcome.gateCashEarned) * 10.0).roundToInt() / 10.0
                    finalsSeriesSummary = outcome.finalScoreSummary
                    if (outcome.hitGame7Jackpot) {
                        tvHype = (tvHype + 10).coerceAtMost(100)
                        fanApp = (fanApp + 8).coerceAtMost(100)
                        news.add(
                            0,
                            NewsItem(
                                id = "n_g7_${currentState.year}",
                                year = currentState.year,
                                week = currentWeek,
                                category = "GAME",
                                headline = "GAME 7 RATINGS JACKPOT: Epic 7-game Finals delivers +$14M gate/ad windfall & +10 TV Hype!"
                            )
                        )
                    }
                    val winner = teamsMap[outcome.championId]
                    val loser = teamsMap[outcome.runnerUpId]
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
                                finalsScore = outcome.finalScoreSummary,
                                mvpName = outcome.mvpName
                            )
                        )
                        if (ringsList.none { it.year == currentState.year }) {
                            ringsList.add(
                                0,
                                ChampionshipRing(
                                    year = currentState.year,
                                    teamId = winner.id,
                                    teamName = "${winner.city} ${winner.name}",
                                    teamAbbr = winner.abbreviation,
                                    primaryColor = winner.branding.primaryColor,
                                    secondaryColor = winner.branding.secondaryColor,
                                    badgeStyle = winner.branding.badgeStyle,
                                    mvpName = outcome.mvpName,
                                    finalsSummary = outcome.finalScoreSummary,
                                    sport = currentState.sport
                                )
                            )
                        }
                        val hostTag = currentState.finalsHostCity?.let { " in $it" } ?: ""
                        news.add(
                            0,
                            NewsItem(
                                id = "n_champ_${currentState.year}",
                                year = currentState.year,
                                week = currentWeek,
                                category = "GAME",
                                headline = "${winner.city} ${winner.name} win ${currentState.year} ${sportMeta.championshipName}$hostTag (${outcome.finalScoreSummary})! MVP: ${outcome.mvpName}"
                            )
                        )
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
            val concussionMod = if (currentState.concussionProtocolActive) 0.7 else 1.0
            for (pIdx in playersList.indices) {
                val p = playersList[pIdx]
                if (p.injuryWeeks > 0) {
                    playersList[pIdx] = p.copy(injuryWeeks = p.injuryWeeks - 1)
                } else if (!p.bannedForLife && rng.nextDouble() < 0.006 * safetyMod * concussionMod) {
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
            val effSponsor: (SponsorDeal?) -> Double = { d ->
                if (d == null) 0.0 else if (d.slashedByDemandFailure) d.annualValueMillions * 0.5 else d.annualValueMillions
            }
            val ceremonyBoostTeams = teamsMap.values.count { it.merchBoostSeasonYear == currentState.year }
            val ceremonyMerchMult = 1.0 + if (teamsMap.isNotEmpty()) (ceremonyBoostTeams.toDouble() / teamsMap.size) * 0.10 else 0.0
            val apparelRev = effSponsor(currentState.leagueSponsors.apparel) *
                (if (currentState.merchBoostActive) 1.15 else 1.0) *
                ceremonyMerchMult
            val bettingRev = effSponsor(currentState.leagueSponsors.betting) * (if (currentState.propBetsBanned) 0.75 else 1.0)
            val weeklySponsor = (
                apparelRev +
                    effSponsor(currentState.leagueSponsors.beverage) +
                    effSponsor(currentState.leagueSponsors.tech) +
                    bettingRev
                ) / regWeeks.toDouble()
            val concessionsMult = if (currentState.concessionsPenaltyActive) 0.88 else 1.0
            val weeklyNamingRights = (teamsMap.values.sumOf { it.namingRights?.annualRevenueMillions ?: 0.0 } / (regWeeks.toDouble() * 4.0)) * concessionsMult
            val luxuryGateBonus = teamsMap.values.count { it.luxurySuiteBoost } * 0.20 * concessionsMult
            val sharingStabilizer = (currentState.revenueSharingRate / 25.0) * 0.45
            val leagueOwnedDrain = teamsMap.values.count { it.isLeagueOwned } * 1.4
            val replayTechCost = if ("automated_officiating" in currentState.alignment.leagueRules) 0.4 else 0.0
            val nonUsSalaryPremiumCost = teamsMap.values.count { it.country != "USA" } * 0.25
            val netWeekly = (weeklyMedia * mogulTvMult) + weeklySponsor + weeklyNamingRights + luxuryGateBonus + sharingStabilizer + 1.0 - leagueOwnedDrain - replayTechCost - nonUsSalaryPremiumCost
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
            val playoffGames = PostseasonEngine.buildNextPlayoffRound(
                state = currentState,
                teams = teamsMap.values.toList(),
                roundWeek = regWeeks + 1,
                existingGames = updatedSchedule,
                regWeeks = regWeeks
            )
            updatedSchedule.addAll(playoffGames)
            val bracketNote = if (PostseasonEngine.isWorldBracketActive(currentState)) {
                "Regional North American & Overseas playoffs set for the World Championship Bracket!"
            } else {
                "Regular season concludes! Playoff bracket is set for ${sportMeta.championshipName}."
            }
            news.add(0, NewsItem("n_po_start_${currentState.year}", currentState.year, currentWeek, "general", bracketNote))
        } else if (currentWeek in (regWeeks + 1) until maxPlayoffWeek) {
            val nextRoundGames = PostseasonEngine.buildNextPlayoffRound(
                state = currentState,
                teams = teamsMap.values.toList(),
                roundWeek = currentWeek + 1,
                existingGames = updatedSchedule,
                regWeeks = regWeeks
            )
            updatedSchedule.addAll(nextRoundGames)
        } else if (currentWeek == maxPlayoffWeek && finalsSeriesSummary == null) {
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

        // Weekly Awards (Players of the Week per conference), injury/suspension ticks, & FA auto-signings
        val weekPlayedGames = updatedSchedule.filter { it.week == currentWeek && it.played && it.boxScore != null }
        val weeklyAwardsList = if (weekPlayedGames.isNotEmpty()) {
            WeeklyAwardsEngine.computeAndApply(
                week = currentWeek,
                year = currentState.year,
                sport = currentState.sport,
                weekGames = weekPlayedGames,
                teamsMap = teamsMap,
                playersList = playersList
            )
        } else {
            currentState.weeklyAwards
        }

        if (weeklyAwardsList.isNotEmpty()) {
            val topAward = weeklyAwardsList.first()
            val potwGameId = weekPlayedGames.firstOrNull { g ->
                g.boxScore?.playerStats?.any { it.playerId == topAward.playerId } == true
            }?.id ?: weekPlayedGames.firstOrNull()?.id
            news.add(
                0,
                NewsItem(
                    id = "n_potw_${currentState.year}_$currentWeek",
                    year = currentState.year,
                    week = currentWeek,
                    category = "general",
                    headline = "PLAYER OF THE WEEK: ${topAward.playerName} (${topAward.teamAbbr}) leads Week $currentWeek (${topAward.statSummary}).",
                    targetType = if (potwGameId != null) "boxScore" else "player",
                    targetId = potwGameId ?: topAward.playerId
                )
            )
        }

        // Tick down injuries/suspensions & roll rare minor injury so depth charts & FA signing stay alive
        var hadInjuryEvent = false
        for (pIdx in playersList.indices) {
            val p = playersList[pIdx]
            var nextInj = (p.injuryWeeks - 1).coerceAtLeast(0)
            val nextSusp = (p.suspensionWeeks - 1).coerceAtLeast(0)
            var careerInj = p.careerInjuries
            if (nextInj == 0 && !p.bannedForLife && rng.nextDouble() < 0.015) {
                nextInj = rng.nextInt(2, 5)
                careerInj += 1
                hadInjuryEvent = true
                if (p.rating >= 79) {
                    val tAbbr = teamsMap[p.teamId]?.abbreviation ?: "PRO"
                    news.add(
                        0,
                        NewsItem(
                            id = "n_inj_${currentState.year}_${currentWeek}_${p.id}",
                            year = currentState.year,
                            week = currentWeek,
                            category = "injury",
                            headline = "INJURY REPORT: ${p.displayNameWithNickname()} ($tAbbr) sidelined $nextInj wks.",
                            targetType = "player",
                            targetId = p.id
                        )
                    )
                }
            }
            if (nextInj != p.injuryWeeks || nextSusp != p.suspensionWeeks || careerInj != p.careerInjuries) {
                playersList[pIdx] = p.copy(injuryWeeks = nextInj, suspensionWeeks = nextSusp, careerInjuries = careerInj)
            }
        }
        val (postCallUpPlayers, hadInjuryCallUp) = MinorLeagueEngine.autoCallUpInjuredGaps(
            teams = teamsMap.values.toList(),
            players = playersList,
            year = currentState.year,
            week = currentWeek,
            newsOut = news
        )
        val (depthPlayers, depthFreeAgents) = RosterDepthEngine.autoSignInjuredGaps(
            teams = teamsMap.values.toList(),
            players = postCallUpPlayers,
            freeAgents = currentState.freeAgents,
            salaryCap = currentState.salaryCap,
            year = currentState.year,
            week = currentWeek,
            newsOut = news
        )

        // Officiating blown-call headline check (sharply reduced by Hawk-Eye / Sky Judge)
        var nextOfficiating = currentState.officiating
        val blownChance = if (nextOfficiating.replayTech == "Hawk-Eye / Sky Judge") 0.03 else 0.14
        if (weekPlayedGames.isNotEmpty() && rng.nextDouble() < blownChance) {
            nextOfficiating = nextOfficiating.copy(blownCallCount = nextOfficiating.blownCallCount + 1)
            fanApp = (fanApp - 1).coerceIn(0, 100)
            news.add(
                0,
                NewsItem(
                    id = "n_ref_blown_${currentState.year}_$currentWeek",
                    year = currentState.year,
                    week = currentWeek,
                    category = "GAME",
                    headline = "OFFICIATING CONTROVERSY: Fans erupt over late-game missed call in Week $currentWeek."
                )
            )
        }

        // Keep at most 6 unresolved discipline cases; generate 1-2 fresh weekly cases during regular season
        val baseCases = currentState.disciplineCases.filter { !it.resolved || it.week >= currentWeek - 1 }
        val newDisciplineCases = if (currentWeek <= regWeeks && baseCases.count { !it.resolved } < 4) {
            com.example.data.InfractionsData.generateWeeklyCases(
                currentState.copy(players = depthPlayers, teams = teamsMap.values.toList()),
                currentWeek,
                rng
            )
        } else emptyList()

        // Boycott counter (2-week grace period when fanSentiment < 25)
        lowFanWeeks = if (fanApp < 25) lowFanWeeks + 1 else 0
        var firedReason: String? = null
        if (lowFanWeeks >= 3) {
            firedReason = "Sustained Fan Boycott (<25% sentiment after 2-week grace period) forced your resignation."
        }

        val updatedAnalytics = if (currentWeek == regWeeks) {
            val snap = SeasonAnalyticsEngine.computeSeasonSnapshot(
                state = currentState.copy(players = depthPlayers),
                schedule = updatedSchedule,
                teams = teamsMap.values.toList()
            )
            (currentState.seasonAnalytics.filterNot { it.year == currentState.year } + snap)
                .sortedBy { it.year }
                .takeLast(40)
        } else {
            currentState.seasonAnalytics
        }
        val nextPendingRules = if (currentWeek == regWeeks) emptyList() else currentState.pendingNewlyPassedRules

        val hasUpsetEvent = weekPlayedGames.any { g ->
            val box = g.boxScore ?: return@any false
            val homeTeam = teamsMap[g.homeId] ?: return@any false
            val awayTeam = teamsMap[g.awayId] ?: return@any false
            val margin = kotlin.math.abs(box.homeScore - box.awayScore)
            (homeTeam.wins > awayTeam.wins + 2 && box.awayScore > box.homeScore) ||
                (awayTeam.wins > homeTeam.wins + 2 && box.homeScore > box.awayScore) ||
                margin in 1..2
        }
        val hasTvFlexEvent = weekPlayedGames.any { it.broadcastSlot == "primeTime" || it.isLockedMatchup } ||
            currentState.shortRestFlexGames > 0
        val emittedWeekTags = buildList {
            if (hadInjuryEvent) add("INJURY")
            if (newDisciplineCases.isNotEmpty()) add("DISCIPLINE")
            if (hadInjuryCallUp) add("CALLUP")
            if (hasUpsetEvent) add("UPSET")
            if (hasTvFlexEvent) add("TV_FLEX")
            if (currentState.rivalLeague.isActive) add("RIVAL_LEAGUE")
            if (fanApp < 45) add("LOW_SENTIMENT")
            // Carry over manual user action tags (TRADE / CALLUP / DISCIPLINE) once into the current week
            addAll(currentState.weeklyEventTags.filter { it == "TRADE" || it == "CALLUP" || it == "DISCIPLINE" })
        }.distinct()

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
            finalsSeriesSummary = finalsSeriesSummary,
            finalsSeries = finalsSeries,
            teams = teamsMap.values.toList(),
            players = depthPlayers,
            freeAgents = depthFreeAgents,
            weeklyAwards = weeklyAwardsList,
            disciplineCases = (newDisciplineCases + baseCases).take(12),
            officiating = nextOfficiating,
            schedule = updatedSchedule,
            newsTicker = NewsTickerHelper.cap(news),
            recordBook = updatedRecords,
            championsHistory = champHistory,
            championshipRings = ringsList,
            seasonAnalytics = updatedAnalytics,
            pendingNewlyPassedRules = nextPendingRules,
            weeklyEventTags = emittedWeekTags,
            firedReason = firedReason
        )
            .let { FreeAgentPoolManager.replenishFreeAgentsIfLow(it, rng) }
            .let { MinorLeagueEngine.simulateWeeklyTick(it, rng) }
        // Update rivalry heat & records for all games completed this week
        var rivalryState = RivalryEngine.ensureSeedRivalries(intermediateState)
        val tLookup = rivalryState.teams.associateBy { it.id }
        rivalryState.schedule.filter { it.week == currentWeek && it.played && it.boxScore != null }.forEach { pg ->
            val h = tLookup[pg.homeId]
            val a = tLookup[pg.awayId]
            val b = pg.boxScore
            if (h != null && a != null && b != null) {
                rivalryState = RivalryEngine.recordGameResult(
                    state = rivalryState,
                    game = pg,
                    homeTeam = h,
                    awayTeam = a,
                    homeScore = b.homeScore,
                    awayScore = b.awayScore,
                    isPlayoff = pg.isPlayoff
                )
            }
        }
        // Boost broadcast hype for upcoming rivalry clashes next week
        val nextWeek = currentWeek + 1
        val hypedSchedule = rivalryState.schedule.map { g ->
            if (g.week == nextWeek && !g.played) {
                val bonus = RivalryEngine.matchupHypeBonus(rivalryState, g.homeId, g.awayId)
                if (bonus > 0) g.copy(hypeScore = (g.hypeScore + bonus).coerceAtMost(99)) else g
            } else g
        }
        intermediateState = rivalryState.copy(schedule = hypedSchedule)
        // Periodic arena/relocation funding bid check (calm ~10% weekly chance when aging arenas exist)
        if (!isWeekCanceledByLockout && currentWeek in 4..regWeeks && rng.nextDouble() < 0.10) {
            intermediateState = RelocationEngine.generateBidIfNeeded(intermediateState, rng, force = false)
        }
        intermediateState = CommissionerMandatesEngine.refreshProgress(intermediateState)
        if (intermediateState.firedReason == null) {
            val midSeasonFired = EndgameEngine.evaluateMidSeasonFiringTriggers(intermediateState)
            if (midSeasonFired != null) {
                intermediateState = intermediateState.copy(firedReason = midSeasonFired)
            }
        }

        // Rival League growth & 1-week Flight Risk defection pipeline
        if (intermediateState.rivalLeague.isActive) {
            var rival = intermediateState.rivalLeague
            val updatedPlayers = intermediateState.players.toMutableList()
            val teamsLookup = intermediateState.teams.associateBy { it.id }
            val extraNews = intermediateState.newsTicker.toMutableList()

            val poachMult = CrisisDirector.paceProfileFor(intermediateState.simPace).rivalPoachMultiplier
            val moraleThreshold = if (poachMult >= 2.0) 58 else 40
            val ratingThreshold = if (poachMult >= 2.0) 78 else 82
            val defectionHypeGain = (20 * poachMult).toInt()

            for (idx in updatedPlayers.indices) {
                val p = updatedPlayers[idx]
                if (p.bannedForLife || p.id in rival.poachedPlayers) continue
                val teamScheme = teamsLookup[p.teamId]?.headCoach?.scheme
                val moraleShift = if (teamScheme == "Hardliner" && p.grievanceTag != null) -2 else 0
                val nextMorale = (p.morale + moraleShift).coerceIn(10, 100)

                if (p.flightRiskWeeks >= 1 && p.rating >= ratingThreshold) {
                    // 1-week window expired without intervention -> defects to Rival
                    rival = rival.copy(
                        hype = (rival.hype + defectionHypeGain).coerceAtMost(100),
                        poachedPlayers = (rival.poachedPlayers + p.id).distinct()
                    )
                    updatedPlayers[idx] = p.copy(morale = nextMorale, flightRiskWeeks = 0)
                    extraNews.add(
                        0,
                        NewsItem(
                            id = "n_def_${currentState.year}_${currentWeek}_${p.id}",
                            year = currentState.year,
                            week = currentWeek,
                            category = "LABOR",
                            headline = "DEFECTION: ${p.name} jumps to ${rival.name} (+$defectionHypeGain Rival Hype)!",
                            targetType = "player",
                            targetId = p.id
                        )
                    )
                } else if (nextMorale < moraleThreshold && p.rating >= ratingThreshold && p.flightRiskWeeks == 0) {
                    updatedPlayers[idx] = p.copy(
                        morale = nextMorale,
                        flightRiskWeeks = 1,
                        grievanceTag = p.grievanceTag ?: "Flight Risk"
                    )
                    extraNews.add(
                        0,
                        NewsItem(
                            id = "n_fr_${currentState.year}_${currentWeek}_${p.id}",
                            year = currentState.year,
                            week = currentWeek,
                            category = "LABOR",
                            headline = "FLIGHT RISK: ${p.displayNameWithNickname()} ($nextMorale% morale) may defect in 1 week!",
                            targetType = "player",
                            targetId = p.id
                        )
                    )
                } else if (moraleShift != 0) {
                    updatedPlayers[idx] = p.copy(morale = nextMorale)
                }
            }

            intermediateState = intermediateState.copy(
                players = updatedPlayers,
                rivalLeague = rival.copy(
                    hype = (rival.hype + rng.nextInt(-1, 3)).coerceIn(10, 99)
                ),
                newsTicker = extraNews.take(40)
            )
        }

        // Mid-season Trade Wire & Rumors (morale < 45 demands + contender/rebuilder proposals)
        if (intermediateState.firedReason == null && currentWeek <= regWeeks) {
            val (rumors, proposals, tradeNews) = TradeEngine.generateWeeklyTradeActivity(intermediateState, rng)
            if (tradeNews.isNotEmpty() || rumors != intermediateState.tradeRumors || proposals != intermediateState.tradeProposals) {
                intermediateState = intermediateState.copy(
                    tradeRumors = rumors,
                    tradeProposals = proposals,
                    weeklyEventTags = (intermediateState.weeklyEventTags + if (tradeNews.isNotEmpty()) listOf("TRADE") else emptyList()).distinct(),
                    newsTicker = (tradeNews + intermediateState.newsTicker).take(40)
                )
            }
        }

        // Tick down crisis cooldown (1 per simulated week) & pending multi-act escalations
        intermediateState = CrisisDirector.tickWeeklyCooldown(intermediateState)
        if (intermediateState.pendingCrisisActs.isNotEmpty()) {
            val decremented = intermediateState.pendingCrisisActs.map { p ->
                p.copy(weeksUntilDue = (p.weeksUntilDue - 1).coerceAtLeast(0))
            }
            intermediateState = intermediateState.copy(pendingCrisisActs = decremented)
        }

        // Evaluate Crisis Director (strictly guarded) & Postseason Showcases
        if (intermediateState.firedReason == null) {
            val duePending = if (intermediateState.activeCrisis == null) {
                intermediateState.pendingCrisisActs.firstOrNull { it.weeksUntilDue <= 0 }
            } else null

            if (duePending != null) {
                val remaining = intermediateState.pendingCrisisActs.filterNot {
                    it.eventKey == duePending.eventKey && it.nextAct == duePending.nextAct
                }
                val baseForNextAct = intermediateState.copy(pendingCrisisActs = remaining)
                val (prepared, nextActCrisis) = if (com.example.data.CrisisBatchBCatalog.isBatchBKey(duePending.eventKey)) {
                    com.example.data.CrisisBatchBCatalog.triggerBatchBCrisis(
                        key = duePending.eventKey,
                        act = duePending.nextAct,
                        state = baseForNextAct,
                        contextData = duePending.contextData,
                        rng = rng
                    )
                } else {
                    com.example.data.CrisisBatchACatalog.triggerBatchACrisis(
                        key = duePending.eventKey,
                        act = duePending.nextAct,
                        state = baseForNextAct,
                        contextData = duePending.contextData,
                        rng = rng
                    )
                }
                intermediateState = prepared.copy(activeCrisis = nextActCrisis)
            } else if (currentWeek <= regWeeks) {
                val directorResult = CrisisDirector.evaluateWeeklyCrisis(intermediateState, rng)
                if (directorResult != null) {
                    intermediateState = directorResult.first.copy(activeCrisis = directorResult.second)
                }
            }
            if (intermediateState.activeCrisis == null && intermediateState.week in (regWeeks + 1)..maxPlayoffWeek) {
                val showcase = com.example.data.InternationalCrisisBuilders.evaluatePostseasonShowcaseCrisis(
                    state = intermediateState,
                    regWeeks = regWeeks,
                    maxPlayoffWeek = maxPlayoffWeek
                )
                if (showcase != null) {
                    intermediateState = intermediateState.copy(activeCrisis = showcase)
                }
            }
        }

        return intermediateState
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

        // Check all 5 Seasonal Firing Triggers (Owner Mutiny, Bankruptcy, Labor War, Conflict of Interest, Integrity Collapse)
        val nextCbaYears = (state.cbaYearsLeft - 1).coerceAtLeast(0)
        val canceledFull = state.lockoutState.stage == 3
        val nextConsecutiveCanceled = if (canceledFull) state.lockoutState.consecutiveCanceledSeasons + 1 else 0
        val auditedState = state.copy(
            leagueCash = cash,
            lockoutState = state.lockoutState.copy(consecutiveCanceledSeasons = nextConsecutiveCanceled)
        )
        val seasonalFiring = EndgameEngine.evaluateSeasonFiringTriggers(auditedState)
        if (seasonalFiring != null) {
            return auditedState.copy(firedReason = seasonalFiring)
        }

        // 3. Check season records, milestones, age curves (19-23 growth, 24-29 peak, 30+ decline) & Hall of Fame
        val topSeasonPlayer = state.players.filter { !it.pedTainted }.maxByOrNull { it.currentPrimaryStat }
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

        val seasonChampTeamId = state.championsHistory.firstOrNull { it.year == state.year }?.teamId
        val teamsById = state.teams.associateBy { it.id }

        var nextPlayerIdCounter = state.players.size + state.seasonsCompleted * 40 + 500
        val nextPlayers = mutableListOf<Player>()
        for (p in state.players) {
            if (p.bannedForLife) continue
            val team = teamsById[p.teamId]
            val teamAbbr = team?.abbreviation ?: "PRO"
            val log = PlayerSeasonLog(
                year = state.year,
                teamAbbr = teamAbbr,
                gamesPlayed = p.gamesPlayedThisYear,
                primaryStat = p.currentPrimaryStat,
                secondaryStat = p.currentSecondaryStat,
                tertiaryStat = p.currentTertiaryStat
            )
            val newMilestones = p.milestones.toMutableList()
            if (p.teamId == seasonChampTeamId) {
                newMilestones += "${state.year} Champion ($teamAbbr)"
            }
            if (topSeasonPlayer?.id == p.id && p.currentPrimaryStat > 0) {
                newMilestones += "${state.year} ${sportMeta.leaderLabel1} Leader"
            }
            val totalLogs = p.seasonLogs.size + 1
            if (totalLogs == 5) newMilestones += "5-Year Pro Veteran"
            if (totalLogs == 10) newMilestones += "10-Year Ironman"

            val newAge = p.age + 1
            val retires = newAge >= 38 || (newAge >= 34 && rng.nextFloat() < 0.35f)
            if (retires) {
                if (p.rating >= 85 || p.isGenerational || newMilestones.size >= 2) {
                    hof.add(
                        0,
                        HallOfFameEntry(
                            playerId = p.id,
                            name = p.name,
                            position = p.position,
                            inductedYear = nextYear,
                            primaryTeamAbbr = teamAbbr,
                            careerPeakRating = p.rating,
                            careerHighlight = "$totalLogs Pro Seasons • ${newMilestones.distinct().take(2).joinToString(", ").ifEmpty { if (p.isGenerational) "Generational Icon" else "All-League Star" }}"
                        )
                    )
                    news.add(0, NewsItem("n_hof_${p.id}", nextYear, 1, "HOF", "${p.name} ($teamAbbr) inducted into the Hall of Fame!"))
                }
                // Draft replacement rookie (age 19-21)
                nextPlayers += LeagueGenerator.generatePlayer(
                    id = "pl_${nextPlayerIdCounter++}",
                    teamId = p.teamId,
                    position = p.position,
                    rating = rng.nextInt(70, 85),
                    isGenerational = false,
                    playerMakeup = state.playerMakeup,
                    currentYear = nextYear,
                    rng = rng
                ).copy(age = rng.nextInt(19, 22), draftYear = nextYear)
            } else {
                val devBonus = if (team?.headCoach?.scheme == "Player Developer" && newAge <= 23) 1 else 0
                val progression = when {
                    newAge in 19..23 -> rng.nextInt(1, 5) + devBonus // 19-23 growth
                    newAge in 24..29 -> rng.nextInt(-1, 3)            // 24-29 peak
                    else -> rng.nextInt(-4, 0)                        // 30+ decline
                }
                nextPlayers += p.copy(
                    age = newAge,
                    rating = (p.rating + progression).coerceIn(62, 99),
                    seasonLogs = (p.seasonLogs + log).takeLast(12),
                    milestones = newMilestones.distinct().takeLast(10),
                    currentPrimaryStat = 0,
                    currentSecondaryStat = 0,
                    currentTertiaryStat = 0,
                    gamesPlayedThisYear = 0,
                    injuryWeeks = 0
                )
            }
        }

        // 18% Wonderkid Draft Spawn -> +15 game hypeScore & Tank-a-Thon Draft Lottery Vote
        var wonderkidCrisis: ActiveCrisis? = null
        val priorityTeam = state.disasterDraftPriorityTeamId?.let { pid -> state.teams.find { it.id == pid } }
        if ((rng.nextDouble() < 0.18 || priorityTeam != null) && state.teams.isNotEmpty()) {
            val lotteryClub = priorityTeam ?: state.teams
                .filter { !(state.alignment.expansionLotteryBan && it.stadiumStatus == "Expansion_Temp") }
                .minByOrNull { it.wins * 1000 + (it.pointsFor - it.pointsAgainst) }
                ?: state.teams.minByOrNull { it.wins }!!
            val wk = LeagueGenerator.generatePlayer(
                id = "pl_wk_${nextYear}_${nextPlayerIdCounter++}",
                teamId = lotteryClub.id,
                position = sportMeta.positions.first(),
                rating = rng.nextInt(89, 95),
                isGenerational = true,
                playerMakeup = state.playerMakeup,
                currentYear = nextYear,
                rng = rng,
                slotIndex = 0
            ).copy(
                age = 19,
                draftYear = nextYear,
                draftPick = 1,
                milestones = listOf("$nextYear #1 Wonderkid")
            )
            nextPlayers += wk
            news.add(0, NewsItem("n_wk_$nextYear", nextYear, 1, "GAME", "WONDERKID ARRIVES: ${wk.name} (${wk.rating} OVR) drafted #1 by ${lotteryClub.city} (+15 Hype)!"))
            wonderkidCrisis = com.example.data.TalentRivalCrisisBuilders.buildTankAThonCrisis(
                year = nextYear,
                wonderkidName = wk.name,
                teamAbbr = lotteryClub.abbreviation
            )
        }

        // 4. Reset teams, age stadiums, roll naming rights, and compress regular season box scores
        val resetTeams = state.teams.map { t ->
            val nextNr = t.namingRights?.let { nr ->
                if (nr.yearsRemaining <= 1) null else nr.copy(yearsRemaining = nr.yearsRemaining - 1)
            }
            val nextAge = t.stadiumAge + 1
            val nextCond = (t.stadiumCondition - rng.nextInt(1, 4)).coerceIn(20, 100)
            t.copy(
                wins = 0,
                losses = 0,
                ties = 0,
                pointsFor = 0,
                pointsAgainst = 0,
                fatigue = 0,
                cinderellaBuffWeeks = 0,
                stadiumAge = nextAge,
                stadiumCondition = nextCond,
                stadiumStatus = if (nextAge > 25 && t.stadiumStatus != "Shared") "Aging" else t.stadiumStatus,
                namingRights = nextNr
            )
        }

        val freshSchedule = ScheduleEngine.generateRegularSchedule(
            teams = resetTeams,
            players = nextPlayers,
            gamesPerTeam = sportMeta.gamesPerTeam,
            byeWeeksPerTeam = state.alignment.byeWeeksPerTeam,
            lockedMatchups = emptyList(),
            rng = rng
        )

        // Check CBA expiration -> open full-screen CBA Bargaining Summit
        val nextLockout = if (nextCbaYears == 0 && !state.lockoutState.active) {
            LockoutState(active = true, stage = 1, consecutiveCanceledSeasons = nextConsecutiveCanceled)
        } else {
            LockoutState(active = false, stage = 0, consecutiveCanceledSeasons = nextConsecutiveCanceled)
        }
        val nextCbaSummit = if (nextCbaYears == 0) state.cbaSummit.copy(active = true) else state.cbaSummit.copy(active = false)
        val lockoutCrisis: ActiveCrisis? = null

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

        // Build Offseason Rules Committee votes for active sponsors with ruleDemandId
        val activeSponsorList = listOfNotNull(
            state.leagueSponsors.apparel,
            state.leagueSponsors.beverage,
            state.leagueSponsors.tech,
            state.leagueSponsors.betting
        )
        val ruleVotes = activeSponsorList.mapNotNull { sp ->
            val rid = sp.ruleDemandId ?: return@mapNotNull null
            PendingRuleVote(
                ruleId = rid,
                sponsorId = sp.id,
                sponsorBrandName = sp.brandName,
                category = sp.category,
                annualValueMillions = sp.annualValueMillions
            )
        }

        val freshSatiricalSponsors = com.example.data.SatiricalBrandGenerator.generateSponsorSlate(rng)

        return state.copy(
            year = nextYear,
            week = 1,
            seasonsCompleted = state.seasonsCompleted + 1,
            leagueCash = cash,
            peakCash = maxOf(state.peakCash, cash),
            leagueInsurance = state.leagueInsurance.copy(annualPremium = premium, rateHikeYears = nextRateHike),
            cbaYearsLeft = nextCbaYears,
            lockoutState = nextLockout,
            cbaSummit = nextCbaSummit,
            broadcastDeals = nextDeals,
            alignment = state.alignment.copy(lockedMatchups = emptyList()),
            teams = resetTeams,
            players = nextPlayers,
            draftPicks = DraftPickEngine.ensureLeaguePicks(resetTeams, nextYear, state.draftPicks),
            schedule = freshSchedule,
            activeCrisis = lockoutCrisis ?: wonderkidCrisis,
            newsTicker = news.take(40),
            hallOfFame = hof,
            recordBook = updatedRecords,
            notableArchiveGames = compressedNotable,
            prActionUsageThisSeason = emptyMap(),
            pendingRuleVotes = ruleVotes,
            availableSatiricalSponsors = freshSatiricalSponsors,
            openMarketPool = com.example.data.WorldMarkets.refreshOpenMarketPool(resetTeams, rng),
            tradeProposals = emptyList(),
            tradeRumors = emptyList(),
            finalsHostCity = null,
            finalsSeriesSummary = null,
            finalsSeries = null,
            disasterDraftPriorityTeamId = null,
            offseasonWizard = OffseasonWizardState(active = false)
        )
            .let { CrisisDirector.resetForNewSeason(it, nextYear) }
            .let { CommissionerMandatesEngine.evaluateAndRollover(it, nextYear) }
            .let { EconomyCycleEngine.rolloverSeason(it, nextYear, rng) }
            .let { s -> s.copy(teams = MinorLeagueEngine.resetSeasonRecords(s.teams), coachMarket = CoachingMarketEngine.ensureCandidates(s.copy(coachMarket = emptyList()), rng)) }
            .let { MinorLeagueEngine.ensureAffiliates(it, rng) }
            .let { FreeAgentPoolManager.replenishFreeAgentsIfLow(it, rng) }
            .let { RetentionVoteEngine.checkUltimatum(it) }
    }

    fun applyCrisisResolution(state: LeagueState, option: CrisisOption, rng: Random = Random.Default): LeagueState {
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
        var insurance = state.leagueInsurance
        var firedReason = state.firedReason
        var finalsHostCity = state.finalsHostCity
        var globalTz = state.globalBroadcastTimezone
        var lastFinalsAuctionYear = state.lastFinalsAuctionYear
        var lastGlobalTzYear = state.lastGlobalTimezoneYear
        var shortRestFlexGames = state.shortRestFlexGames
        val news = state.newsTicker.toMutableList()

        // Automatic Insurance Reimbursement on covered disaster / lockout / injury / blackout payouts
        val coveredTypes = setOf(
            "catastrophe_claim",
            "cba_lockout",
            "stadium_ultimatum",
            "cable_blackout",
            "uninsurable_superstar",
            "tv_collapse"
        )
        if (option.cashDelta < 0.0 && crisis.type in coveredTypes && insurance.tier != "none") {
            val reimbursementPct = if (insurance.tier == "comprehensive") 0.85 else 0.50
            val reimbursed = (((-option.cashDelta) * reimbursementPct) * 10.0).roundToInt() / 10.0
            if (reimbursed > 0.0) {
                cash = ((cash + reimbursed) * 10.0).roundToInt() / 10.0
                val nextPremium = SportsConfig.insurancePremiumForTier(insurance.tier, 3)
                insurance = insurance.copy(rateHikeYears = 3, annualPremium = nextPremium)
                news.add(
                    0,
                    NewsItem(
                        id = "n_ins_${crisis.id}",
                        year = state.year,
                        week = state.week,
                        category = "BUSINESS",
                        headline = "INSURANCE CLAIM PAID: +$${reimbursed}M reimbursed (${insurance.tier.uppercase()}); +40% rate hike active for 3 yrs."
                    )
                )
            }
        }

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
            option.specialEffect == "load_manage_player" -> {
                players = players.map { if (it.id == crisis.affectedPlayerId) it.copy(injuryWeeks = 2) else it }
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
                teams = teams.map { if (it.id == crisis.affectedTeamId) it.copy(localTvModel = "Direct_To_Consumer", metroPoolSplit = false) else it }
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
            option.specialEffect.startsWith("approve_flex:") -> {
                val parts = option.specialEffect.removePrefix("approve_flex:").split(":")
                val hotId = parts.getOrNull(0)
                val lowId = parts.getOrNull(1)
                val flexedTeamIds = mutableSetOf<String>()
                schedule = schedule.map { g ->
                    when (g.id) {
                        hotId -> {
                            flexedTeamIds.add(g.homeId)
                            flexedTeamIds.add(g.awayId)
                            g.copy(broadcastSlot = "primeTime", hypeScore = (g.hypeScore + 6).coerceAtMost(99))
                        }
                        lowId -> g.copy(broadcastSlot = "regional")
                        else -> g
                    }
                }
                teams = teams.map { t ->
                    if (t.id in flexedTeamIds) t.copy(fatigue = (t.fatigue + 10).coerceAtMost(40)) else t
                }
                shortRestFlexGames += 1
            }
            option.specialEffect.startsWith("stadium_public:") ||
                option.specialEffect.startsWith("stadium_private:") ||
                option.specialEffect.startsWith("stadium_subsidy:") ||
                option.specialEffect.startsWith("stadium_relocation_auction:") -> {
                val tid = option.specialEffect.substringAfter(":")
                teams = teams.map { t ->
                    if (t.id == tid) t.copy(stadiumAge = 0, stadiumCondition = 100, stadiumStatus = "Modern") else t
                }
            }
            option.specialEffect.startsWith("clear_naming_rights:") -> {
                val tid = option.specialEffect.substringAfter(":")
                teams = teams.map { if (it.id == tid) it.copy(namingRights = null) else it }
            }
            option.specialEffect.startsWith("civic_naming_fallback:") -> {
                val tid = option.specialEffect.substringAfter(":")
                teams = teams.map { t ->
                    if (t.id == tid) {
                        val fallback = com.example.data.SatiricalBrandGenerator.generateNamingRightsCatalog(t.city).first()
                        t.copy(namingRights = fallback)
                    } else t
                }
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
                lockout = lockout.copy(active = true, stage = (lockout.stage + 1).coerceAtMost(3))
            }
            option.specialEffect == "all_star_east_west" ||
                option.specialEffect == "all_star_usa_world" ||
                option.specialEffect == "all_star_elam_target" -> {
                val fmtLabel = when (option.specialEffect) {
                    "all_star_usa_world" -> "USA vs. World"
                    "all_star_elam_target" -> "Elam Target Score"
                    else -> "East vs. West"
                }
                val mvpStar = players.filter { !it.bannedForLife && it.id !in rival.poachedPlayers }
                    .maxByOrNull { it.rating * 10 + it.currentPrimaryStat }
                if (mvpStar != null) {
                    players = players.map {
                        if (it.id == mvpStar.id) {
                            it.copy(milestones = (it.milestones + "${state.year} All-Star MVP ($fmtLabel)").distinct())
                        } else it
                    }
                    news.add(0, NewsItem("n_as_${state.year}", state.year, state.week, "GAME", "ALL-STAR WEEKEND ($fmtLabel): ${mvpStar.name} captures All-Star MVP!"))
                }
            }
            option.specialEffect == "flight_risk_intervene" -> {
                players = players.map {
                    if (it.id == crisis.affectedPlayerId) {
                        it.copy(morale = 72, flightRiskWeeks = 0, grievanceTag = null)
                    } else it
                }
            }
            option.specialEffect == "flight_risk_defect" -> {
                val pid = crisis.affectedPlayerId
                if (pid != null) {
                    players = players.map { if (it.id == pid) it.copy(flightRiskWeeks = 0) else it }
                    rival = rival.copy(
                        hype = (rival.hype + 20).coerceAtMost(100),
                        poachedPlayers = (rival.poachedPlayers + pid).distinct()
                    )
                }
            }
            option.specialEffect == "tankathon_lottery_reform" -> {
                alignment = alignment.copy(expansionLotteryBan = true)
            }
            option.specialEffect == "rule_loophole_codify" -> {
                if ("pace_clock" !in alignment.leagueRules) {
                    alignment = alignment.copy(leagueRules = alignment.leagueRules + "pace_clock")
                }
            }
            option.specialEffect == "coaching_scandal_suspend" -> {
                val tid = crisis.affectedTeamId
                val rngCoach = Random(System.currentTimeMillis())
                teams = teams.map { t ->
                    if (t.id == tid) {
                        t.copy(
                            headCoach = HeadCoach(
                                name = "${com.example.data.NamePools.coachFirstNames.random(rngCoach)} ${com.example.data.NamePools.coachLastNames.random(rngCoach)}",
                                scheme = "Player Developer"
                            )
                        )
                    } else t
                }
            }
            option.specialEffect == "unify_rules_yes" -> {
                val unified = alignment.conferenceRules.values.flatten().distinct()
                val newConfRules = alignment.conferences.associateWith { emptyList<String>() }
                alignment = alignment.copy(
                    leagueRules = (alignment.leagueRules + unified).distinct(),
                    conferenceRules = newConfRules
                )
            }
            option.specialEffect.startsWith("finals_host:") -> {
                finalsHostCity = option.specialEffect.removePrefix("finals_host:")
                lastFinalsAuctionYear = state.year
            }
            option.specialEffect.startsWith("global_tz:") -> {
                globalTz = option.specialEffect.removePrefix("global_tz:")
                lastGlobalTzYear = state.year
            }
            option.specialEffect == "border_delay_fatigue" -> {
                val tid = crisis.affectedTeamId
                teams = teams.map { t ->
                    if (t.id == tid) t.copy(fatigue = (t.fatigue + 4).coerceAtMost(40)) else t
                }
            }
        }

        val nextAllStarFormat = when (option.specialEffect) {
            "all_star_east_west" -> "east_west"
            "all_star_usa_world" -> "usa_world"
            "all_star_elam_target" -> "elam_target"
            else -> state.allStarFormat
        }
        val nextLastAllStarYear = if (crisis.type == "all_star_weekend") state.year else state.lastAllStarYear
        val nextPeriodicUnification = if (option.specialEffect == "unify_rules_yes") false else state.periodicRuleUnificationActive

        news.add(0, NewsItem("n_res_${crisis.id}", state.year, state.week, "CRISIS", "RESOLVED: ${crisis.title} -> ${option.label}"))

        val baseResolved = state.copy(
            leagueCash = cash,
            peakCash = maxOf(state.peakCash, cash),
            salaryCap = salaryCap,
            peakSalaryCap = maxOf(state.peakSalaryCap, salaryCap),
            leagueInsurance = insurance,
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
            allStarFormat = nextAllStarFormat,
            lastAllStarYear = nextLastAllStarYear,
            periodicRuleUnificationActive = nextPeriodicUnification,
            finalsHostCity = finalsHostCity,
            globalBroadcastTimezone = globalTz,
            lastFinalsAuctionYear = lastFinalsAuctionYear,
            lastGlobalTimezoneYear = lastGlobalTzYear,
            activeCrisis = null,
            shortRestFlexGames = shortRestFlexGames,
            firedReason = firedReason,
            newsTicker = news.take(40)
        )
        val eventCategory = when {
            crisis.eventKey in listOf("disaster_draft", "medical_emergency") -> "SOLEMN"
            option.specialEffect in listOf("suspend_player", "ban_player_for_life", "ban_and_drop_betting") -> "SUSPENSION"
            else -> "CRISIS"
        }
        val withTalk = SportsTalkTickerEngine.recordEvent(
            baseResolved,
            eventCategory,
            "${crisis.title}: ${option.label}"
        )
        val resolved = if (com.example.data.CrisisBatchBCatalog.isBatchBKey(crisis.eventKey) || option.specialEffect.startsWith("batchb_")) {
            CrisisBatchBEffects.applyBatchBResolution(withTalk, option, crisis, rng)
        } else {
            CbaBargainingEngine.applyBatchAResolution(withTalk, option, crisis, rng)
        }
        val hasQueuedNextAct = crisis.eventKey.isNotBlank() &&
            resolved.pendingCrisisActs.any { it.eventKey == crisis.eventKey }
        return if (resolved.activeCrisis == null && !hasQueuedNextAct) {
            CrisisDirector.recordCrisisResolved(resolved, crisis)
        } else {
            resolved
        }
    }
}

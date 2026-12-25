package com.example.engine

import com.example.data.NamePools
import com.example.data.SatiricalBrandGenerator
import com.example.data.TalentRivalCrisisBuilders
import com.example.data.WorldMarkets
import com.example.model.*
import kotlin.math.roundToInt
import kotlin.random.Random

object OffseasonEngine {

    val stepTitles: List<String> = listOf(
        "1. Rings & Awards",
        "2. Hall of Fame Ballot",
        "3. Retirements & Progression",
        "4. Coaching Carousel",
        "5. Stadiums, Insurance & Naming",
        "6. Broadcast & Sponsor Auctions",
        "7. CBA & Rules Committee",
        "8. 2-4 Team Expansion Draft",
        "9. Realignment & Playoff Format",
        "10. Draft Lottery & Schedule"
    )

    fun startOffseasonWizard(state: LeagueState, rng: Random = Random.Default): LeagueState {
        if (state.offseasonWizard.active) return state
        val nextYear = state.year + 1

        // 1. Insurance premium & all 5 Board Firing Triggers
        val premium = SportsConfig.insurancePremiumForTier(state.leagueInsurance.tier, state.leagueInsurance.rateHikeYears)
        val cashAfterIns = ((state.leagueCash - premium) * 10.0).roundToInt() / 10.0
        val canceledFull = state.lockoutState.stage == 3
        val nextConsecutiveCanceled = if (canceledFull) state.lockoutState.consecutiveCanceledSeasons + 1 else 0
        val audited = state.copy(
            leagueCash = cashAfterIns,
            lockoutState = state.lockoutState.copy(consecutiveCanceledSeasons = nextConsecutiveCanceled)
        )
        val seasonalFiring = EndgameEngine.evaluateSeasonFiringTriggers(audited)
        if (seasonalFiring != null) {
            return audited.copy(firedReason = seasonalFiring)
        }

        // Identify eligible HOF ballot candidates (3-year waiting period, non-banned)
        val eligibleHofIds = HallOfFameEngine.evaluateEligibleBallot(audited).map { it.record.playerId }
        val existingHofIds = state.hallOfFame.map { it.playerId }.toSet()
        val ballotIds = if (eligibleHofIds.isNotEmpty()) {
            eligibleHofIds
        } else {
            state.players
                .filter { p ->
                    !p.bannedForLife &&
                        p.id !in existingHofIds &&
                        p.age >= 33 &&
                        (p.rating >= 82 || p.isGenerational || p.milestones.size >= 2)
                }
                .sortedByDescending { it.rating }
                .take(5)
                .map { it.id }
        }

        val refreshedMarkets = if (state.openMarketPool.isEmpty()) {
            WorldMarkets.refreshOpenMarketPool(state.teams, rng)
        } else {
            state.openMarketPool
        }

        val (prospects, reports) = ScoutingGenerator.generateDraftClass(audited, size = 8, rng = rng)
        val ruleSlate = com.example.data.RulesPool.getCommitteeSlate(audited.sport)

        return audited.copy(
            leagueInsurance = audited.leagueInsurance.copy(
                annualPremium = premium,
                rateHikeYears = (audited.leagueInsurance.rateHikeYears - 1).coerceAtLeast(0)
            ),
            openMarketPool = refreshedMarkets,
            activeRuleProposals = ruleSlate,
            draftProspects = prospects,
            scoutingReports = reports,
            offseasonWizard = OffseasonWizardState(
                active = true,
                currentStep = 1,
                hofBallotCandidateIds = ballotIds,
                jerseyCeremonies = JerseyRetirementEngine.buildCeremonyOffers(audited),
                completedSteps = emptyList()
            )
        )
    }

    fun goToStep(state: LeagueState, step: Int): LeagueState {
        if (!state.offseasonWizard.active) return state
        val clamped = step.coerceIn(1, 10)
        return state.copy(offseasonWizard = state.offseasonWizard.copy(currentStep = clamped))
    }

    // Step 1: Championship Rings & Awards
    fun executeStep1RingsAndAwards(state: LeagueState): LeagueState {
        val sportMeta = SportsConfig.sports[state.sport] ?: SportsConfig.sports.getValue("football")
        val updatedRecords = state.recordBook.toMutableMap()
        val topSeason = state.players.filter { !it.bannedForLife }.maxByOrNull { it.currentPrimaryStat }
        if (topSeason != null && topSeason.currentPrimaryStat > (updatedRecords["season_1"]?.value ?: 0)) {
            val abbr = state.teams.find { it.id == topSeason.teamId }?.abbreviation ?: "PRO"
            updatedRecords["season_1"] = RecordEntry(
                recordKey = "season_1",
                label = "Single-Season ${sportMeta.leaderLabel1}",
                holderName = topSeason.name,
                teamAbbr = abbr,
                value = topSeason.currentPrimaryStat,
                yearSet = state.year
            )
        }

        val champRecord = state.championsHistory.firstOrNull { it.year == state.year }
        val rings = state.championshipRings.toMutableList()
        if (champRecord != null && rings.none { it.year == state.year }) {
            val champTeam = state.teams.find { it.id == champRecord.teamId }
            if (champTeam != null) {
                rings.add(
                    0,
                    ChampionshipRing(
                        year = state.year,
                        teamId = champTeam.id,
                        teamName = "${champTeam.city} ${champTeam.name}",
                        teamAbbr = champTeam.abbreviation,
                        primaryColor = champTeam.branding.primaryColor,
                        secondaryColor = champTeam.branding.secondaryColor,
                        badgeStyle = champTeam.branding.badgeStyle,
                        mvpName = champRecord.mvpName,
                        finalsSummary = champRecord.finalsScore,
                        sport = state.sport
                    )
                )
            }
        }

        val minted = state.copy(
            recordBook = updatedRecords,
            championshipRings = rings,
            offseasonWizard = state.offseasonWizard.copy(
                ringMinted = true,
                completedSteps = (state.offseasonWizard.completedSteps + 1).distinct(),
                currentStep = 2
            )
        )
        return if (champRecord != null) {
            EndgameEngine.logDynastyMilestone(
                minted,
                "Minted ${champRecord.year} Championship Ring for ${champRecord.teamName} (MVP: ${champRecord.mvpName})."
            )
        } else minted
    }

    // Step 2: Hall of Fame Ballot
    fun castHofBallot(state: LeagueState, playerId: String, induct: Boolean): LeagueState {
        val player = state.players.find { it.id == playerId } ?: return state
        val teamAbbr = state.teams.find { it.id == player.teamId }?.abbreviation ?: "PRO"
        val wiz = state.offseasonWizard
        val hof = state.hallOfFame.toMutableList()
        val news = state.newsTicker.toMutableList()

        val nextInducted = if (induct) (wiz.hofInductedIds + playerId).distinct() else wiz.hofInductedIds - playerId
        val nextDeferred = if (!induct) (wiz.hofDeferredIds + playerId).distinct() else wiz.hofDeferredIds - playerId

        if (induct && hof.none { it.playerId == playerId }) {
            hof.add(
                0,
                HallOfFameEntry(
                    playerId = player.id,
                    name = player.name,
                    position = player.position,
                    inductedYear = state.year + 1,
                    primaryTeamAbbr = teamAbbr,
                    careerPeakRating = player.rating,
                    careerHighlight = "${player.seasonLogs.size + 1} Seasons • ${player.milestones.take(2).joinToString(", ").ifEmpty { "All-League Icon" }}"
                )
            )
            news.add(0, NewsItem("n_hof_wiz_${player.id}", state.year, state.week, "HOF", "HALL OF FAME: ${player.name} ($teamAbbr) voted into the Hall of Fame!"))
        }

        val nextState = state.copy(
            hallOfFame = hof,
            newsTicker = news.take(40),
            offseasonWizard = wiz.copy(hofInductedIds = nextInducted, hofDeferredIds = nextDeferred)
        )
        return if (induct) {
            EndgameEngine.logDynastyMilestone(nextState, "Inducted ${player.name} ($teamAbbr) into the Hall of Fame.")
        } else nextState
    }

    fun finishStep2Hof(state: LeagueState): LeagueState {
        val certified = HallOfFameEngine.certifyClassAndAdvance(state)
        val ceremonies = JerseyRetirementEngine.buildCeremonyOffers(certified)
        return certified.copy(
            offseasonWizard = certified.offseasonWizard.copy(jerseyCeremonies = ceremonies)
        )
    }

    // Step 3: Retirements & Player Progression
    fun executeStep3Progression(state: LeagueState, rng: Random = Random.Default): LeagueState {
        if (state.offseasonWizard.progressionApplied) {
            return goToStep(state, 4)
        }
        val nextYear = state.year + 1
        val sportMeta = SportsConfig.sports[state.sport] ?: SportsConfig.sports.getValue("football")
        val teamsById = state.teams.associateBy { it.id }
        val seasonChampTeamId = state.championsHistory.firstOrNull { it.year == state.year }?.teamId
        val topSeasonPlayer = state.players.maxByOrNull { it.currentPrimaryStat }

        var nextCounter = state.players.size + state.seasonsCompleted * 40 + 700
        val nextPlayers = mutableListOf<Player>()
        val newlyRetired = mutableListOf<RetiredPlayerRecord>()
        val rivalPoachedSet = state.rivalLeague.poachedPlayers.toSet()
        val notes = mutableListOf<String>()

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
            if (p.teamId == seasonChampTeamId) newMilestones += "${state.year} Champion ($teamAbbr)"
            if (topSeasonPlayer?.id == p.id && p.currentPrimaryStat > 0) newMilestones += "${state.year} ${sportMeta.leaderLabel1} Leader"

            val newAge = p.age + 1
            val retires = p.id in state.offseasonWizard.hofInductedIds ||
                newAge >= 38 ||
                (newAge >= 34 && rng.nextFloat() < 0.35f)

            if (retires) {
                notes += "Retired: ${p.name} ($teamAbbr, Age ${p.age}, ${p.rating} OVR)"
                newlyRetired += HallOfFameEngine.recordRetiree(
                    player = p.copy(seasonLogs = (p.seasonLogs + log).takeLast(12)),
                    teamAbbr = teamAbbr,
                    retiredYear = state.year,
                    rivalPoachedIds = rivalPoachedSet,
                    extraMilestones = newMilestones
                )
                val retiredSet = team?.retiredNumbers?.map { it.number }?.toSet().orEmpty()
                val takenSet = nextPlayers.filter { it.teamId == p.teamId }.map { it.jerseyNumber }.toSet()
                nextPlayers += LeagueGenerator.generatePlayer(
                    id = "pl_${nextCounter++}",
                    teamId = p.teamId,
                    position = p.position,
                    rating = rng.nextInt(70, 84),
                    isGenerational = false,
                    playerMakeup = state.playerMakeup,
                    currentYear = nextYear,
                    rng = rng
                ).copy(
                    age = rng.nextInt(19, 22),
                    draftYear = nextYear,
                    jerseyNumber = JerseyRetirementEngine.assignAvailableNumber(takenSet, retiredSet, rng)
                )
            } else {
                val devBonus = if (team?.headCoach?.scheme == "Player Developer" && newAge <= 23) 1 else 0
                val prog = when {
                    newAge in 19..23 -> rng.nextInt(1, 5) + devBonus
                    newAge in 24..29 -> rng.nextInt(-1, 3)
                    else -> rng.nextInt(-4, 0)
                }
                val newRating = (p.rating + prog).coerceIn(62, 99)
                if (prog >= 3) notes += "Breakout: ${p.name} ($teamAbbr) +$prog -> $newRating OVR"
                nextPlayers += p.copy(
                    age = newAge,
                    rating = newRating,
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

        // Age stadiums and tick naming rights
        val agedTeams = state.teams.map { t ->
            val nextNr = t.namingRights?.let { nr ->
                if (nr.yearsRemaining <= 1) null else nr.copy(yearsRemaining = nr.yearsRemaining - 1)
            }
            val nextAge = t.stadiumAge + 1
            val nextCond = (t.stadiumCondition - rng.nextInt(1, 4)).coerceIn(20, 100)
            t.copy(
                stadiumAge = nextAge,
                stadiumCondition = nextCond,
                stadiumStatus = if (nextAge > 25 && t.stadiumStatus != "Shared") "Aging" else t.stadiumStatus,
                namingRights = nextNr
            )
        }

        return state.copy(
            teams = agedTeams,
            players = nextPlayers,
            retiredPlayers = (state.retiredPlayers + newlyRetired).distinctBy { it.playerId },
            offseasonWizard = state.offseasonWizard.copy(
                progressionApplied = true,
                progressionNotes = notes.take(8),
                completedSteps = (state.offseasonWizard.completedSteps + 3).distinct(),
                currentStep = 4
            )
        )
    }

    // Step 4: Coaching Carousel
    fun hireCoachScheme(state: LeagueState, teamId: String, newScheme: String): LeagueState {
        val rng = Random(System.currentTimeMillis())
        val updatedTeams = state.teams.map { t ->
            if (t.id == teamId) {
                val newCoach = HeadCoach(
                    name = "${NamePools.coachFirstNames.random(rng)} ${NamePools.coachLastNames.random(rng)}",
                    scheme = newScheme
                )
                t.copy(headCoach = newCoach)
            } else t
        }
        val team = updatedTeams.find { it.id == teamId }
        val note = if (team != null) "${team.abbreviation} hired ${team.headCoach.name} ($newScheme)" else "Coaching hire complete"
        return state.copy(
            teams = updatedTeams,
            offseasonWizard = state.offseasonWizard.copy(
                coachingChanges = (state.offseasonWizard.coachingChanges + note).take(6)
            )
        )
    }

    fun finishStep(state: LeagueState, stepNum: Int): LeagueState {
        val next = (stepNum + 1).coerceAtMost(10)
        return state.copy(
            offseasonWizard = state.offseasonWizard.copy(
                completedSteps = (state.offseasonWizard.completedSteps + stepNum).distinct(),
                currentStep = next
            )
        )
    }

    // Step 10: Rookie Draft Lottery, Generational Prospects & Launch Next Season
    fun completeStep10AndLaunchNextSeason(
        state: LeagueState,
        rng: Random = Random.Default,
        lotteryResult: DraftLotteryResult? = null,
        draftSession: RookieDraftNightSession? = null
    ): LeagueState {
        val nextYear = state.year + 1
        val sportMeta = SportsConfig.sports[state.sport] ?: SportsConfig.sports.getValue("football")
        val nextPlayers = state.players.map { p ->
            val movedTo = draftSession?.rosterUpdates?.get(p.id)
            if (movedTo != null) p.copy(teamId = movedTo, morale = (p.morale + 6).coerceIn(40, 99)) else p
        }.toMutableList()
        val news = state.newsTicker.toMutableList()

        val resolvedLottery = draftSession?.lotteryResult ?: lotteryResult ?: DraftPickEngine.drawLottery(state, rng)
        val (updatedDraftPicks, protectionNews) = if (draftSession != null) {
            val remaining = draftSession.updatedDraftPicks.filter { it.year > nextYear }
            DraftPickEngine.ensureLeaguePicks(state.teams, nextYear, remaining) to
                draftSession.tradeNews.mapIndexed { idx, line ->
                    NewsItem("n_drn_${nextYear}_$idx", nextYear, 1, "BUSINESS", line)
                }
        } else {
            DraftPickEngine.resolveAndRolloverPicks(state, resolvedLottery)
        }
        news.addAll(0, protectionNews)

        var wonderkidCrisis: ActiveCrisis? = null
        if (draftSession != null) {
            nextPlayers.addAll(draftSession.draftedPlayers)
            val draftedWk = draftSession.draftedPlayers.firstOrNull { it.isGenerational }
            if (draftedWk != null) {
                val wkAbbr = state.teams.find { it.id == draftedWk.teamId }?.abbreviation ?: "PRO"
                news.add(0, NewsItem("n_wk_$nextYear", nextYear, 1, "GAME", "WONDERKID ARRIVES: ${draftedWk.name} (${draftedWk.rating} OVR) drafted #${draftedWk.draftPick} by $wkAbbr (+15 Hype)!"))
                wonderkidCrisis = TalentRivalCrisisBuilders.buildTankAThonCrisis(nextYear, draftedWk.name, wkAbbr)
            }
        } else {
            // Determine #1 pick winner (honoring resolved pick protection & traded ownership)
            val numberOneTeamId = resolvedLottery.reveals.firstOrNull { it.pickNumber == 1 }?.winningTeamId
            val numberOneClub = numberOneTeamId?.let { id -> state.teams.find { it.id == id } }
                ?: state.disasterDraftPriorityTeamId?.let { pid -> state.teams.find { it.id == pid } }
                ?: state.teams
                    .filter { !(state.alignment.expansionLotteryBan && it.stadiumStatus == "Expansion_Temp") }
                    .minByOrNull { it.wins * 1000 + (it.pointsFor - it.pointsAgainst) }
                ?: state.teams.firstOrNull()

            val boardWonderkid = state.draftProspects.firstOrNull { it.isGenerational }
            val shouldSpawnWonderkid = boardWonderkid != null ||
                rng.nextDouble() < 0.18 ||
                state.disasterDraftPriorityTeamId != null

            if (shouldSpawnWonderkid && numberOneClub != null) {
                val wk = if (boardWonderkid != null) {
                    boardWonderkid.copy(
                        id = "pl_wk_${nextYear}_${nextPlayers.size + 100}",
                        teamId = numberOneClub.id,
                        age = 19,
                        draftYear = nextYear,
                        draftPick = 1,
                        milestones = listOf("$nextYear #1 Wonderkid")
                    )
                } else {
                    LeagueGenerator.generatePlayer(
                        id = "pl_wk_${nextYear}_${nextPlayers.size + 100}",
                        teamId = numberOneClub.id,
                        position = sportMeta.positions.first(),
                        rating = rng.nextInt(89, 95),
                        isGenerational = true,
                        playerMakeup = state.playerMakeup,
                        currentYear = nextYear,
                        rng = rng,
                        slotIndex = 0
                    ).copy(age = 19, draftYear = nextYear, draftPick = 1, milestones = listOf("$nextYear #1 Wonderkid"))
                }
                nextPlayers += wk
                news.add(0, NewsItem("n_wk_$nextYear", nextYear, 1, "GAME", "WONDERKID ARRIVES: ${wk.name} (${wk.rating} OVR) drafted #1 by ${numberOneClub.city} (+15 Hype)!"))
                wonderkidCrisis = TalentRivalCrisisBuilders.buildTankAThonCrisis(nextYear, wk.name, numberOneClub.abbreviation)
            }
        }

        // Reset team season W-L & stats (recalculate payroll if draft trade-ups moved veterans)
        val resetTeams = state.teams.map { t ->
            val teamPayroll = if (draftSession != null && draftSession.rosterUpdates.isNotEmpty()) {
                val sum = nextPlayers.filter { it.teamId == t.id }.sumOf { TradeEngine.effectiveSalary(it, state.salaryCap) }
                (sum * 10.0).roundToInt() / 10.0
            } else t.payroll
            t.copy(wins = 0, losses = 0, ties = 0, pointsFor = 0, pointsAgainst = 0, fatigue = 0, cinderellaBuffWeeks = 0, payroll = teamPayroll)
        }

        // Decrement broadcast deals & prepare sponsor rule votes
        val decDeal: (BroadcastDeal?) -> BroadcastDeal? = { d ->
            if (d == null) null else if (d.yearsRemaining <= 1) null else d.copy(yearsRemaining = d.yearsRemaining - 1)
        }
        val nextDeals = BroadcastDeals(
            flagshipNetwork = decDeal(state.broadcastDeals.flagshipNetwork),
            cablePackage = decDeal(state.broadcastDeals.cablePackage),
            streamingExclusive = decDeal(state.broadcastDeals.streamingExclusive),
            pacificStreamingSlot = decDeal(state.broadcastDeals.pacificStreamingSlot)
        )

        val nextCbaYears = (state.cbaYearsLeft - 1).coerceAtLeast(0)
        val canceledFull = state.lockoutState.stage == 3
        val nextConsec = if (canceledFull) state.lockoutState.consecutiveCanceledSeasons + 1 else 0
        val nextLockout = if (nextCbaYears == 0 && !state.lockoutState.active) {
            LockoutState(active = true, stage = 1, consecutiveCanceledSeasons = nextConsec)
        } else {
            LockoutState(active = false, stage = 0, consecutiveCanceledSeasons = nextConsec)
        }
        val nextCbaSummit = if (nextCbaYears == 0) state.cbaSummit.copy(active = true) else state.cbaSummit.copy(active = false)

        val compressedNotable = (
            state.schedule.filter { g ->
                g.played && g.boxScore != null && (g.isPlayoff || g.boxScore.isRecordBreaking || g.boxScore.isScandalTagged || g.isFlaggedScandal)
            } + state.notableArchiveGames
            ).distinctBy { it.id }.take(80)

        val freshSchedule = ScheduleEngine.generateRegularSchedule(
            teams = resetTeams,
            players = nextPlayers,
            gamesPerTeam = sportMeta.gamesPerTeam,
            byeWeeksPerTeam = state.alignment.byeWeeksPerTeam,
            lockedMatchups = state.alignment.lockedMatchups,
            rng = rng
        )

        val freshMarkets = WorldMarkets.refreshOpenMarketPool(resetTeams, rng)
        val freshSponsors = SatiricalBrandGenerator.generateSponsorSlate(rng)
        news.add(0, NewsItem("n_off_$nextYear", nextYear, 1, "BUSINESS", "Welcome to the $nextYear season! 10 open expansion markets refreshed."))

        val withSnapshot = com.example.data.DynastyRecords.recordSeasonSnapshot(state, snapshotYear = state.year)
        return state.copy(
            year = nextYear,
            week = 1,
            seasonsCompleted = state.seasonsCompleted + 1,
            cbaYearsLeft = nextCbaYears,
            lockoutState = nextLockout,
            cbaSummit = nextCbaSummit,
            broadcastDeals = nextDeals,
            teams = resetTeams,
            players = nextPlayers,
            draftPicks = updatedDraftPicks,
            schedule = freshSchedule,
            activeCrisis = state.activeCrisis ?: wonderkidCrisis,
            newsTicker = news.take(40),
            notableArchiveGames = compressedNotable,
            prActionUsageThisSeason = emptyMap(),
            availableSatiricalSponsors = freshSponsors,
            openMarketPool = freshMarkets,
            tradeProposals = emptyList(),
            tradeRumors = emptyList(),
            finalsHostCity = null,
            finalsSeriesSummary = null,
            finalsSeries = null,
            disasterDraftPriorityTeamId = null,
            weeklyAwards = emptyList(),
            disciplineCases = emptyList(),
            freeAgents = RosterDepthEngine.generateFreeAgentPool(state.sport, state.playerMakeup, nextYear, maxOf(16, (resetTeams.size * 1.25).roundToInt()), rng),
            draftProspects = emptyList(),
            scoutingReports = emptyMap(),
            trendHistory = withSnapshot.trendHistory,
            peakSalaryCap = maxOf(state.peakSalaryCap, state.salaryCap),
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
}

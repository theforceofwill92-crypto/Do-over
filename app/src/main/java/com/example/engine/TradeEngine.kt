package com.example.engine

import com.example.model.*
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

object TradeEngine {

    /** Trade deadline locks after 70% of the regular season completes. */
    fun tradeDeadlineWeek(state: LeagueState): Int {
        val regWeeks = SportsConfig.totalRegularWeeks(state.sport, state.alignment.byeWeeksPerTeam)
        return (regWeeks * 0.70).roundToInt().coerceAtLeast(3)
    }

    fun weeksUntilDeadline(state: LeagueState): Int {
        return (tradeDeadlineWeek(state) - state.week).coerceAtLeast(0)
    }

    fun isDeadlinePassed(state: LeagueState): Boolean {
        return state.week > tradeDeadlineWeek(state)
    }

    fun effectiveSalary(player: Player, salaryCap: Double): Double {
        if (player.salaryMillions > 0.0) return player.salaryMillions
        val share = when {
            player.rating >= 92 -> 0.24
            player.rating >= 86 -> 0.18
            player.rating >= 80 -> 0.12
            player.rating >= 74 -> 0.07
            else -> 0.04
        }
        return ((salaryCap * share) * 10.0).roundToInt() / 10.0
    }

    /** Finds the weakest or vacant starting position on a team's Depth Chart. */
    private fun findDepthNeedPosition(
        teamId: String,
        sport: String,
        players: List<Player>
    ): String {
        val sportMeta = SportsConfig.sports[sport] ?: SportsConfig.sports.getValue("football")
        val healthy = players.filter { it.teamId == teamId && it.injuryWeeks == 0 && it.suspensionWeeks == 0 && !it.bannedForLife }
        val byPos = healthy.groupBy { it.position }
        return sportMeta.positions.minByOrNull { pos ->
            byPos[pos]?.maxOfOrNull { it.rating } ?: 0
        } ?: sportMeta.positions.first()
    }

    /**
     * Generates realistic mid-season Trade Rumors (stars with morale < 45)
     * and AI GM 2-team & 3-team Trade Proposals driven by Depth Chart needs.
     * Activity triples (up to 3 attempts/week) in the final 2 weeks before the 70% Trade Deadline.
     */
    fun generateWeeklyTradeActivity(
        state: LeagueState,
        rng: Random = Random.Default
    ): Triple<List<TradeRumor>, List<TradeProposal>, List<NewsItem>> {
        val deadline = tradeDeadlineWeek(state)
        if (state.week < 2 || state.week > deadline) {
            return Triple(state.tradeRumors, state.tradeProposals, emptyList())
        }

        val teamsById = state.teams.associateBy { it.id }
        val availablePicks = DraftPickEngine.ensureStatePicks(state)
        val activePlayers = state.players.filter { !it.bannedForLife && it.id !in state.rivalLeague.poachedPlayers }
        val extraNews = mutableListOf<NewsItem>()

        // 1. Trade Demands & Rumors from unhappy stars (morale < 45)
        val newRumors = activePlayers
            .filter { it.morale < 45 && it.rating >= 78 }
            .sortedByDescending { it.rating }
            .take(5)
            .map { p ->
                val team = teamsById[p.teamId]
                val reason = when {
                    p.grievanceTag != null -> "${p.grievanceTag} dispute; demands contender move"
                    (team?.losses ?: 0) > (team?.wins ?: 0) -> "Frustrated by losing record; wants out"
                    else -> "Unhappy with role & minutes (${p.morale}% morale)"
                }
                TradeRumor(
                    id = "rum_${state.year}_${state.week}_${p.id}",
                    week = state.week,
                    playerId = p.id,
                    playerName = p.displayNameWithNickname(),
                    position = p.position,
                    rating = p.rating,
                    teamId = p.teamId,
                    teamAbbr = team?.abbreviation ?: "PRO",
                    morale = p.morale,
                    reason = reason
                )
            }

        // 2. Depth-Chart-Driven 2-Team & 3-Team Trade Proposals (3x frenzy in final 2 weeks)
        val weeksLeft = deadline - state.week
        val isFrenzy = weeksLeft in 0..2
        val maxPending = if (isFrenzy) 6 else 4
        val attempts = if (isFrenzy) 3 else 1
        val triggerChance = if (isFrenzy) 0.85f else 0.58f

        val pendingCount = state.tradeProposals.count { it.status == "PENDING" }
        val generated = mutableListOf<TradeProposal>()
        val ranked = state.teams.sortedByDescending {
            val gp = (it.wins + it.losses + it.ties).coerceAtLeast(1)
            (it.wins.toDouble() / gp) * 1000.0 + (it.pointsFor - it.pointsAgainst)
        }
        val contenders = ranked.take((ranked.size / 2).coerceAtLeast(2))
        val rebuilders = ranked.takeLast((ranked.size / 2).coerceAtLeast(2))

        repeat(attempts) {
            if (pendingCount + generated.size >= maxPending) return@repeat
            if (rng.nextFloat() > triggerChance) return@repeat

            val makeThreeTeam = state.teams.size >= 4 && rng.nextFloat() < 0.35f
            val buyer = contenders.randomOrNull(rng) ?: return@repeat
            val seller = rebuilders.filter { it.id != buyer.id }.randomOrNull(rng) ?: return@repeat
            val needPos = findDepthNeedPosition(buyer.id, state.sport, activePlayers)

            val sellerPool = activePlayers.filter { it.teamId == seller.id }
            val targetVet = sellerPool
                .filter { it.position == needPos || it.morale < 45 || it.age >= 26 }
                .maxByOrNull {
                    it.rating + (if (it.position == needPos) 10 else 0) + (if (it.morale < 45) 12 else 0)
                } ?: return@repeat
            val buyerPool = activePlayers.filter { it.teamId == buyer.id && !it.isGenerational }
            if (buyerPool.isEmpty()) return@repeat

            val targetSal = effectiveSalary(targetVet, state.salaryCap)
            val buyerChip = buyerPool.minByOrNull { abs(effectiveSalary(it, state.salaryCap) - targetSal) } ?: return@repeat
            val chipSal = effectiveSalary(buyerChip, state.salaryCap)
            if (abs(targetSal - chipSal) > (state.salaryCap * 0.16 + 4.0)) return@repeat

            val isBlockbuster = targetVet.rating >= 85 || targetVet.isGenerational || buyer.id == ranked.firstOrNull()?.id
            val picks = if (targetVet.rating >= 86) 2 else 1
            val buyerIsWeak = buyer.losses > buyer.wins
            val attachedPicks = DraftPickEngine.selectPicksForTrade(
                state = state,
                allPicks = availablePicks,
                senderTeamId = buyer.id,
                recipientTeamId = seller.id,
                count = picks,
                isWeakTeam = buyerIsWeak,
                rng = rng
            )
            val pickSummaryText = if (attachedPicks.isNotEmpty()) {
                attachedPicks.joinToString(" + ") { DraftPickEngine.formatPickLabel(it) }
            } else {
                "$picks pick(s)"
            }
            val vetLabel = targetVet.displayNameWithNickname()
            val chipLabel = buyerChip.displayNameWithNickname()

            if (makeThreeTeam) {
                val facilitator = state.teams.filter { it.id != buyer.id && it.id != seller.id }.randomOrNull(rng)
                val facAsset = facilitator?.let { fac ->
                    activePlayers.filter { it.teamId == fac.id && !it.isGenerational }
                        .minByOrNull { abs(effectiveSalary(it, state.salaryCap) - chipSal) }
                }
                if (facilitator != null && facAsset != null) {
                    val facSal = effectiveSalary(facAsset, state.salaryCap)
                    val facLabel = facAsset.displayNameWithNickname()
                    val prop = TradeProposal(
                        id = "tr3_${state.year}_${state.week}_${buyer.abbreviation}_${seller.abbreviation}_${facilitator.abbreviation}_${rng.nextInt(100, 999)}",
                        week = state.week,
                        buyerTeamId = buyer.id,
                        buyerTeamAbbr = buyer.abbreviation,
                        sellerTeamId = seller.id,
                        sellerTeamAbbr = seller.abbreviation,
                        buyerIncomingPlayers = listOf(TradeAssetSummary(targetVet.id, vetLabel, targetVet.position, targetVet.rating, targetSal)),
                        sellerIncomingPlayers = listOf(TradeAssetSummary(facAsset.id, facLabel, facAsset.position, facAsset.rating, facSal)),
                        draftPicksToSeller = picks,
                        buyerOutgoingSalary = chipSal,
                        sellerOutgoingSalary = targetSal,
                        rationale = "3-Team Depth Trade: ${buyer.abbreviation} fills $needPos hole; ${seller.abbreviation} adds $pickSummaryText; ${facilitator.abbreviation} flips depth.",
                        isSuperteamBlockbuster = isBlockbuster,
                        status = "PENDING",
                        thirdTeamId = facilitator.id,
                        thirdTeamAbbr = facilitator.abbreviation,
                        thirdIncomingPlayers = listOf(TradeAssetSummary(buyerChip.id, chipLabel, buyerChip.position, buyerChip.rating, chipSal)),
                        isThreeTeam = true,
                        summaryLines = listOf(
                            "${buyer.abbreviation} gets $vetLabel (${targetVet.position}, ${targetVet.rating} OVR)",
                            "${seller.abbreviation} gets $facLabel (${facAsset.position}, ${facAsset.rating} OVR) + $pickSummaryText",
                            "${facilitator.abbreviation} gets $chipLabel (${buyerChip.position}, ${buyerChip.rating} OVR)"
                        ),
                        tradedDraftPicks = attachedPicks
                    )
                    generated += prop
                    extraNews += NewsItem(
                        id = "n_tr_${prop.id}",
                        year = state.year,
                        week = state.week,
                        category = "BUSINESS",
                        headline = "3-TEAM TRADE WIRE: ${buyer.abbreviation}/${seller.abbreviation}/${facilitator.abbreviation} deal involving $vetLabel & $pickSummaryText!"
                    )
                    return@repeat
                }
            }

            val proposal = TradeProposal(
                id = "tr_${state.year}_${state.week}_${buyer.abbreviation}_${seller.abbreviation}_${rng.nextInt(100, 999)}",
                week = state.week,
                buyerTeamId = buyer.id,
                buyerTeamAbbr = buyer.abbreviation,
                sellerTeamId = seller.id,
                sellerTeamAbbr = seller.abbreviation,
                buyerIncomingPlayers = listOf(TradeAssetSummary(targetVet.id, vetLabel, targetVet.position, targetVet.rating, targetSal)),
                sellerIncomingPlayers = listOf(TradeAssetSummary(buyerChip.id, chipLabel, buyerChip.position, buyerChip.rating, chipSal)),
                draftPicksToSeller = picks,
                buyerOutgoingSalary = chipSal,
                sellerOutgoingSalary = targetSal,
                rationale = "${buyer.city} upgrades $needPos (${buyer.wins}-${buyer.losses}); ${seller.city} adds $pickSummaryText & sheds $${targetSal}M.",
                isSuperteamBlockbuster = isBlockbuster,
                status = "PENDING",
                summaryLines = listOf(
                    "${buyer.abbreviation} gets $vetLabel (${targetVet.position}, ${targetVet.rating} OVR)",
                    "${seller.abbreviation} gets $chipLabel (${buyerChip.position}, ${buyerChip.rating} OVR) + $pickSummaryText"
                ),
                tradedDraftPicks = attachedPicks
            )
            generated += proposal
            extraNews += NewsItem(
                id = "n_tr_${proposal.id}",
                year = state.year,
                week = state.week,
                category = "BUSINESS",
                headline = "TRADE WIRE: ${buyer.abbreviation} & ${seller.abbreviation} discuss $vetLabel (${targetVet.rating} OVR)${if (isBlockbuster) " [BLOCKBUSTER]" else ""}."
            )
        }

        val combinedProposals = (generated + state.tradeProposals).distinctBy { it.id }.take(14)
        val combinedRumors = newRumors.ifEmpty { state.tradeRumors }
        return Triple(combinedRumors, combinedProposals, extraNews)
    }

    fun approveTrade(state: LeagueState, proposalId: String): LeagueState {
        val proposal = state.tradeProposals.find { it.id == proposalId && it.status == "PENDING" } ?: return state
        if (isDeadlinePassed(state)) return state

        val buyerInIds = proposal.buyerIncomingPlayers.map { it.playerId }.toSet()
        val sellerInIds = proposal.sellerIncomingPlayers.map { it.playerId }.toSet()
        val thirdInIds = proposal.thirdIncomingPlayers.map { it.playerId }.toSet()

        val updatedPlayers = state.players.map { p ->
            when {
                p.id in buyerInIds -> p.copy(
                    teamId = proposal.buyerTeamId,
                    morale = (p.morale + 14).coerceIn(50, 99),
                    flightRiskWeeks = 0,
                    grievanceTag = null
                )
                p.id in sellerInIds -> p.copy(
                    teamId = proposal.sellerTeamId,
                    morale = (p.morale + 2).coerceIn(30, 95)
                )
                p.id in thirdInIds && proposal.thirdTeamId != null -> p.copy(
                    teamId = proposal.thirdTeamId,
                    morale = (p.morale + 6).coerceIn(40, 98)
                )
                else -> p
            }
        }

        val updatedTeams = state.teams.map { t ->
            val teamPayroll = updatedPlayers.filter { it.teamId == t.id }
                .sumOf { effectiveSalary(it, state.salaryCap) }
            t.copy(payroll = (teamPayroll * 10.0).roundToInt() / 10.0)
        }

        val updatedProposals = state.tradeProposals.map {
            if (it.id == proposalId) it.copy(status = "APPROVED") else it
        }
        val movedHeadline = if (proposal.isThreeTeam && proposal.thirdTeamAbbr != null) {
            "3-TEAM OFFICIAL TRADE (${proposal.buyerTeamAbbr}/${proposal.sellerTeamAbbr}/${proposal.thirdTeamAbbr}): ${proposal.summaryLines.joinToString(" • ")}"
        } else {
            val movedNames = proposal.buyerIncomingPlayers.joinToString { it.playerName }
            "OFFICIAL TRADE: ${proposal.buyerTeamAbbr} acquire $movedNames from ${proposal.sellerTeamAbbr} for ${proposal.draftPicksToSeller} pick(s)."
        }

        val news = listOf(
            NewsItem(
                id = "n_tr_app_$proposalId",
                year = state.year,
                week = state.week,
                category = "trade",
                headline = movedHeadline,
                targetType = "tradeWire",
                targetId = proposalId
            )
        ) + state.newsTicker

        val updatedDraftPicks = DraftPickEngine.applyTradedPicks(
            existingPicks = DraftPickEngine.ensureStatePicks(state),
            tradedAssets = proposal.tradedDraftPicks
        )

        val approvedState = state.copy(
            teams = updatedTeams,
            players = updatedPlayers,
            draftPicks = updatedDraftPicks,
            tradeProposals = updatedProposals,
            tradeRumors = state.tradeRumors.filterNot { it.playerId in buyerInIds || it.playerId in sellerInIds || it.playerId in thirdInIds },
            completedTradesCount = state.completedTradesCount + 1,
            tvHype = (state.tvHype + if (proposal.isSuperteamBlockbuster) 5 else 2).coerceIn(0, 100),
            fanSentiment = (state.fanSentiment + 2).coerceIn(0, 100),
            newsTicker = NewsTickerHelper.cap(news)
        )
        return SportsTalkTickerEngine.recordEvent(approvedState, "TRADE", movedHeadline)
    }

    /**
     * Commissioner Veto for lopsided/superteam trades (-10 unionHappiness, -10 bigMarketApproval).
     */
    fun vetoTrade(state: LeagueState, proposalId: String): LeagueState {
        val proposal = state.tradeProposals.find { it.id == proposalId && it.status == "PENDING" } ?: return state
        val updatedProposals = state.tradeProposals.map {
            if (it.id == proposalId) it.copy(status = "VETOED") else it
        }
        val movedNames = proposal.buyerIncomingPlayers.joinToString { it.playerName }
        val news = listOf(
            NewsItem(
                id = "n_tr_veto_$proposalId",
                year = state.year,
                week = state.week,
                category = "CRISIS",
                headline = "COMMISSIONER VETO: $movedNames -> ${proposal.buyerTeamAbbr} blocked (-10 Union, -10 Big Market)!",
                targetType = "tradeWire",
                targetId = proposalId
            )
        ) + state.newsTicker

        val vetoedState = state.copy(
            tradeProposals = updatedProposals,
            unionHappiness = (state.unionHappiness - 10).coerceIn(0, 100),
            bigMarketApproval = (state.bigMarketApproval - 10).coerceIn(0, 100),
            tvHype = (state.tvHype + 4).coerceIn(0, 100),
            newsTicker = NewsTickerHelper.cap(news)
        )
        return SportsTalkTickerEngine.recordEvent(
            vetoedState,
            "VETO",
            "$movedNames to ${proposal.buyerTeamAbbr} vetoed for League Reasons"
        )
    }
}

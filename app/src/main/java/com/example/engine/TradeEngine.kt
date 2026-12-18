package com.example.engine

import com.example.model.*
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

object TradeEngine {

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

    /**
     * Generates realistic mid-season Trade Rumors (stars with morale < 45)
     * and AI GM Trade Proposals (contenders buying veterans for picks + matching salary,
     * rebuilders dumping contracts).
     */
    fun generateWeeklyTradeActivity(
        state: LeagueState,
        rng: Random = Random.Default
    ): Triple<List<TradeRumor>, List<TradeProposal>, List<NewsItem>> {
        val regWeeks = SportsConfig.totalRegularWeeks(state.sport, state.alignment.byeWeeksPerTeam)
        if (state.week < 3 || state.week > regWeeks - 1) {
            return Triple(state.tradeRumors, state.tradeProposals, emptyList())
        }

        val teamsById = state.teams.associateBy { it.id }
        val activePlayers = state.players.filter { !it.bannedForLife && it.id !in state.rivalLeague.poachedPlayers }
        val extraNews = mutableListOf<NewsItem>()

        // 1. Trade Demands & Rumors from stars with morale < 45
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
                    playerName = p.name,
                    position = p.position,
                    rating = p.rating,
                    teamId = p.teamId,
                    teamAbbr = team?.abbreviation ?: "PRO",
                    morale = p.morale,
                    reason = reason
                )
            }

        // 2. AI GM Trade Proposals (cap at 3 pending proposals at once)
        val pendingExisting = state.tradeProposals.filter { it.status == "PENDING" }
        val generated = mutableListOf<TradeProposal>()
        if (pendingExisting.size < 3 && rng.nextFloat() < 0.60f) {
            val ranked = state.teams.sortedByDescending {
                val gp = (it.wins + it.losses + it.ties).coerceAtLeast(1)
                (it.wins.toDouble() / gp) * 1000.0 + (it.pointsFor - it.pointsAgainst)
            }
            val contenders = ranked.take((ranked.size / 3).coerceAtLeast(2))
            val rebuilders = ranked.takeLast((ranked.size / 3).coerceAtLeast(2))

            val buyer = contenders.randomOrNull(rng)
            val seller = rebuilders.filter { it.id != buyer?.id }.randomOrNull(rng)
            if (buyer != null && seller != null) {
                val sellerPool = activePlayers.filter { it.teamId == seller.id }
                val targetVet = sellerPool
                    .filter { it.rating >= 80 && (it.age >= 26 || it.morale < 45) }
                    .maxByOrNull { if (it.morale < 45) it.rating + 12 else it.rating }
                    ?: sellerPool.maxByOrNull { it.rating }

                val buyerPool = activePlayers.filter { it.teamId == buyer.id }
                if (targetVet != null && buyerPool.size >= 3) {
                    val targetSal = effectiveSalary(targetVet, state.salaryCap)
                    val matchingFiller = buyerPool
                        .filter { !it.isGenerational }
                        .minByOrNull { abs(effectiveSalary(it, state.salaryCap) - targetSal) }

                    if (matchingFiller != null) {
                        val fillerSal = effectiveSalary(matchingFiller, state.salaryCap)
                        val salaryDiffOk = abs(targetSal - fillerSal) <= (state.salaryCap * 0.14 + 3.0)
                        val isBlockbuster = targetVet.rating >= 86 || targetVet.isGenerational ||
                            buyer.id == ranked.firstOrNull()?.id
                        val picks = if (targetVet.rating >= 86) 2 else 1

                        if (salaryDiffOk) {
                            val proposal = TradeProposal(
                                id = "tr_${state.year}_${state.week}_${buyer.abbreviation}_${seller.abbreviation}_${rng.nextInt(100, 999)}",
                                week = state.week,
                                buyerTeamId = buyer.id,
                                buyerTeamAbbr = buyer.abbreviation,
                                sellerTeamId = seller.id,
                                sellerTeamAbbr = seller.abbreviation,
                                buyerIncomingPlayers = listOf(
                                    TradeAssetSummary(targetVet.id, targetVet.name, targetVet.position, targetVet.rating, targetSal)
                                ),
                                sellerIncomingPlayers = listOf(
                                    TradeAssetSummary(matchingFiller.id, matchingFiller.name, matchingFiller.position, matchingFiller.rating, fillerSal)
                                ),
                                draftPicksToSeller = picks,
                                buyerOutgoingSalary = fillerSal,
                                sellerOutgoingSalary = targetSal,
                                rationale = "${buyer.city} pushes for title (${buyer.wins}-${buyer.losses}); ${seller.city} sheds $${targetSal}M deal & adds $picks pick(s).",
                                isSuperteamBlockbuster = isBlockbuster,
                                status = "PENDING"
                            )
                            generated += proposal
                            extraNews += NewsItem(
                                id = "n_tr_${proposal.id}",
                                year = state.year,
                                week = state.week,
                                category = "BUSINESS",
                                headline = "TRADE WIRE: ${buyer.abbreviation} & ${seller.abbreviation} agree on ${targetVet.name} (${targetVet.rating} OVR) deal${if (isBlockbuster) " [BLOCKBUSTER]" else ""}."
                            )
                        }
                    }
                }
            }
        }

        val combinedProposals = (generated + state.tradeProposals).distinctBy { it.id }.take(12)
        val combinedRumors = newRumors.ifEmpty { state.tradeRumors }
        return Triple(combinedRumors, combinedProposals, extraNews)
    }

    fun approveTrade(state: LeagueState, proposalId: String): LeagueState {
        val proposal = state.tradeProposals.find { it.id == proposalId && it.status == "PENDING" } ?: return state
        val incomingIds = proposal.buyerIncomingPlayers.map { it.playerId }.toSet()
        val outgoingIds = proposal.sellerIncomingPlayers.map { it.playerId }.toSet()

        val updatedPlayers = state.players.map { p ->
            when (p.id) {
                in incomingIds -> p.copy(teamId = proposal.buyerTeamId, morale = (p.morale + 14).coerceIn(50, 99), flightRiskWeeks = 0, grievanceTag = null)
                in outgoingIds -> p.copy(teamId = proposal.sellerTeamId, morale = (p.morale - 4).coerceIn(25, 95))
                else -> p
            }
        }
        val salDelta = proposal.sellerOutgoingSalary - proposal.buyerOutgoingSalary
        val updatedTeams = state.teams.map { t ->
            when (t.id) {
                proposal.buyerTeamId -> t.copy(payroll = (t.payroll + salDelta).coerceAtLeast(10.0))
                proposal.sellerTeamId -> t.copy(payroll = (t.payroll - salDelta).coerceAtLeast(10.0))
                else -> t
            }
        }
        val updatedProposals = state.tradeProposals.map {
            if (it.id == proposalId) it.copy(status = "APPROVED") else it
        }
        val movedNames = proposal.buyerIncomingPlayers.joinToString { it.playerName }
        val news = listOf(
            NewsItem(
                id = "n_tr_app_$proposalId",
                year = state.year,
                week = state.week,
                category = "BUSINESS",
                headline = "OFFICIAL TRADE: ${proposal.buyerTeamAbbr} acquire $movedNames from ${proposal.sellerTeamAbbr} for ${proposal.draftPicksToSeller} pick(s)."
            )
        ) + state.newsTicker

        val approvedState = state.copy(
            teams = updatedTeams,
            players = updatedPlayers,
            tradeProposals = updatedProposals,
            tradeRumors = state.tradeRumors.filterNot { it.playerId in incomingIds },
            completedTradesCount = state.completedTradesCount + 1,
            tvHype = (state.tvHype + if (proposal.isSuperteamBlockbuster) 5 else 2).coerceIn(0, 100),
            fanSentiment = (state.fanSentiment + 2).coerceIn(0, 100),
            newsTicker = news.take(40)
        )
        return SportsTalkTickerEngine.recordEvent(
            approvedState,
            "TRADE",
            "${proposal.buyerTeamAbbr} acquire $movedNames from ${proposal.sellerTeamAbbr}"
        )
    }

    /**
     * Commissioner "Veto Trade for Basketball/League Reasons" (-10 Union, -10 Owner Approval).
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
                headline = "COMMISSIONER VETO: Blockbuster $movedNames -> ${proposal.buyerTeamAbbr} blocked for League Reasons (-10 Union, -10 Owners)!"
            )
        ) + state.newsTicker

        val vetoedState = state.copy(
            tradeProposals = updatedProposals,
            unionHappiness = (state.unionHappiness - 10).coerceIn(0, 100),
            smallMarketApproval = (state.smallMarketApproval - 10).coerceIn(0, 100),
            bigMarketApproval = (state.bigMarketApproval - 10).coerceIn(0, 100),
            tvHype = (state.tvHype + 4).coerceIn(0, 100),
            newsTicker = news.take(40)
        )
        return SportsTalkTickerEngine.recordEvent(
            vetoedState,
            "VETO",
            "$movedNames to ${proposal.buyerTeamAbbr} vetoed for League Reasons"
        )
    }
}

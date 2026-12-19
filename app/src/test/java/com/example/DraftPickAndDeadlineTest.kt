package com.example

import com.example.engine.DraftPickEngine
import com.example.engine.LeagueGenerator
import com.example.engine.OffseasonEngine
import com.example.engine.TradeDeadlineEngine
import com.example.engine.TradeEngine
import com.example.model.DraftPick
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class DraftPickAndDeadlineTest {

    private fun sampleLeague(teamCount: Int = 8, seed: Long = 101L) = LeagueGenerator.createNewLeague(
        commissionerName = "Alex Vance",
        leagueName = "Test League",
        sport = "basketball",
        playerMakeup = "men",
        eraId = "modern_streaming",
        archetype = "mogul",
        seed = seed,
        customTeamCount = teamCount
    )

    @Test
    fun initializesThreeYearsOfRound1AndRound2PicksForEveryTeam() {
        val state = sampleLeague(teamCount = 10)
        assertEquals(10 * 3 * 2, state.draftPicks.size)
        val years = state.draftPicks.map { it.year }.toSet()
        assertEquals(setOf(state.year, state.year + 1, state.year + 2), years)
        val rounds = state.draftPicks.map { it.round }.toSet()
        assertEquals(setOf(1, 2), rounds)
        assertTrue(state.draftPicks.all { it.originalTeamId == it.currentOwnerId && it.protection == "Unprotected" })
    }

    @Test
    fun tradesAttachProtectedDraftPicksAndTransferOwnershipOnApprove() {
        val base = sampleLeague(teamCount = 10, seed = 777L)
        val midSeason = base.copy(week = TradeEngine.tradeDeadlineWeek(base) - 1)
        var proposals = emptyList<com.example.model.TradeProposal>()
        var seed = 10L
        while (proposals.isEmpty() && seed < 40L) {
            val (_, p, _) = TradeEngine.generateWeeklyTradeActivity(midSeason, Random(seed++))
            proposals = p
        }
        assertTrue("Expected trade proposal with attached picks", proposals.isNotEmpty())
        val prop = proposals.first()
        assertTrue("Proposal should include concrete DraftPick assets", prop.tradedDraftPicks.isNotEmpty())
        assertTrue(prop.tradedDraftPicks.all { it.protection in DraftPickEngine.PROTECTION_OPTIONS })

        val stateWithProp = midSeason.copy(tradeProposals = listOf(prop))
        val approved = TradeEngine.approveTrade(stateWithProp, prop.id)
        val movedPick = prop.tradedDraftPicks.first()
        val updatedRecord = approved.draftPicks.find { it.id == movedPick.pickId }
        assertNotNull(updatedRecord)
        assertEquals(movedPick.recipientTeamId, updatedRecord!!.currentOwnerId)
        assertEquals(movedPick.protection, updatedRecord.protection)
    }

    @Test
    fun lotteryOddsRespectExpansionLotteryBanAndSumTo100() {
        val base = sampleLeague(teamCount = 10)
        val expansionTeam = base.teams.last().copy(wins = 0, losses = 12, stadiumStatus = "Expansion_Temp")
        val updatedTeams = base.teams.dropLast(1) + expansionTeam
        val state = base.copy(
            teams = updatedTeams,
            alignment = base.alignment.copy(expansionLotteryBan = true)
        )
        val odds = DraftPickEngine.buildLotteryOddsTable(state)
        val expRow = odds.find { it.teamId == expansionTeam.id }
        assertNotNull(expRow)
        assertTrue(expRow!!.expansionBanned)
        assertEquals(0.0, expRow.numberOnePct, 0.001)
        assertEquals(0.0, expRow.topFourPct, 0.001)

        val sum1 = odds.sumOf { it.numberOnePct }
        assertEquals(100.0, sum1, 0.8)
    }

    @Test
    fun protectionTriggeredReturnsPickAndRollsDebtToNextYearUnprotected() {
        val base = sampleLeague(teamCount = 8)
        val draftYear = base.year + 1
        val seller = base.teams[0] // weakest / lottery team
        val buyer = base.teams[1]

        // Force seller's draftYear R1 pick to be owned by buyer with Top-5 Protected
        val customPicks = DraftPickEngine.ensureLeaguePicks(base.teams, draftYear, base.draftPicks).map { pk ->
            if (pk.year == draftYear && pk.round == 1 && pk.originalTeamId == seller.id) {
                pk.copy(currentOwnerId = buyer.id, protection = "Top-5 Protected")
            } else pk
        }
        val state = base.copy(
            draftPicks = customPicks,
            disasterDraftPriorityTeamId = seller.id // guarantee seller lands at #1 (inside Top-5!)
        )
        val result = DraftPickEngine.drawLottery(state, Random(5L))
        val pick1 = result.reveals.first { it.pickNumber == 1 }
        assertEquals(seller.id, pick1.drawnTeamId)
        assertTrue(pick1.isTraded)
        assertTrue(pick1.protectionTriggered)
        assertEquals(seller.id, pick1.winningTeamId)
        assertEquals(draftYear + 1, pick1.rolloverYear)

        val (resolvedPicks, protNews) = DraftPickEngine.resolveAndRolloverPicks(state, result)
        assertTrue(protNews.any { it.headline.contains("PROTECTION TRIGGERED") })
        val rolledOverPick = resolvedPicks.find {
            it.year == draftYear + 1 && it.round == 1 && it.originalTeamId == seller.id
        }
        assertNotNull(rolledOverPick)
        assertEquals(buyer.id, rolledOverPick!!.currentOwnerId)
        assertEquals("Unprotected", rolledOverPick.protection)
        assertEquals(draftYear, rolledOverPick.rolledOverFromYear)

        // Ensure Step 10 uses the resolved result cleanly
        val nextSeason = OffseasonEngine.completeStep10AndLaunchNextSeason(state, Random(5L), result)
        assertEquals(draftYear, nextSeason.year)
        val persistedRollover = nextSeason.draftPicks.find {
            it.year == draftYear + 1 && it.round == 1 && it.originalTeamId == seller.id
        }
        assertEquals(buyer.id, persistedRollover?.currentOwnerId)
        assertEquals("Unprotected", persistedRollover?.protection)
    }

    @Test
    fun ownerInterferenceCallAppliesExactApprovalDeltas() {
        val state = sampleLeague(teamCount = 8).copy(
            smallMarketApproval = 50,
            bigMarketApproval = 50,
            unionHappiness = 50
        )
        val call = TradeDeadlineEngine.buildOwnerInterferenceCall(state, Random(9L))

        val greenlit = TradeDeadlineEngine.applyOwnerInterferenceDecision(state, call, greenlightBlockbuster = true)
        assertEquals(60, greenlit.smallMarketApproval)
        assertEquals(60, greenlit.bigMarketApproval)
        assertEquals(42, greenlit.unionHappiness)

        val vetoed = TradeDeadlineEngine.applyOwnerInterferenceDecision(state, call, greenlightBlockbuster = false)
        assertEquals(60, vetoed.smallMarketApproval)
        assertEquals(38, vetoed.bigMarketApproval)
        assertEquals(50, vetoed.unionHappiness)
    }
}

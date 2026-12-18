package com.example

import com.example.data.CrisisBatchBCatalog
import com.example.engine.LeagueGenerator
import com.example.engine.SimEngine
import com.example.engine.SportsTalkTickerEngine
import com.example.engine.TradeEngine
import com.example.model.PlayerSeasonLog
import com.example.model.TradeAssetSummary
import com.example.model.TradeProposal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CrisisBatchBAndTickerTest {

    @Test
    fun `verify all 14 Batch B crises build Acts 1 to 3 and sport-adaptive netting`() {
        assertEquals(14, CrisisBatchBCatalog.allBatchBKeys.size)

        var state = LeagueGenerator.createNewLeague(
            commissionerName = "Alex Vance",
            leagueName = "Batch B Pro League",
            sport = "basketball",
            playerMakeup = "mixed",
            eraId = "modern_streaming",
            archetype = "mogul",
            seed = 777L
        )
        repeat(2) {
            if (state.activeCrisis != null) state = SimEngine.applyCrisisResolution(state, state.activeCrisis!!.options.first())
            state = SimEngine.advanceWeek(state, Random(777L + it))
        }
        state = state.copy(activeCrisis = null)

        CrisisBatchBCatalog.allBatchBKeys.forEach { meta ->
            val (prepared, act1) = CrisisBatchBCatalog.triggerBatchBCrisis(meta.key, 1, state, "", Random(5L))
            assertEquals(meta.key, act1.eventKey)
            assertEquals(1, act1.stage)
            assertEquals(3, act1.totalActs)
            assertTrue("${meta.key} Act 1 should have 2-3 options", act1.options.size in 2..3)

            val act2 = CrisisBatchBCatalog.buildAct(meta.key, 2, prepared, act1.contextData, Random(5L))
            assertEquals(2, act2.stage)
            assertTrue("${meta.key} Act 2 should have 2-3 options", act2.options.size in 2..3)

            val act3 = CrisisBatchBCatalog.buildAct(meta.key, 3, prepared, act1.contextData, Random(5L))
            assertEquals(3, act3.stage)
            assertTrue("${meta.key} Act 3 should have 2-3 options", act3.options.size in 2..3)
        }

        // Sport-adaptive Extended Netting checks
        val baseballCrisis = CrisisBatchBCatalog.buildAct("extended_netting", 1, state.copy(sport = "baseball"), "", Random(1L))
        assertTrue(baseballCrisis.headline.contains("foul ball", ignoreCase = true))

        val hockeyCrisis = CrisisBatchBCatalog.buildAct("extended_netting", 1, state.copy(sport = "hockey"), "", Random(1L))
        assertTrue(hockeyCrisis.headline.contains("puck", ignoreCase = true))

        val footballCrisis = CrisisBatchBCatalog.buildAct("extended_netting", 1, state.copy(sport = "football"), "", Random(1L))
        assertTrue(footballCrisis.headline.contains("sideline", ignoreCase = true))
    }

    @Test
    fun `verify PED voiding, Concussion protocol, Disaster Draft restock, and Solemn ticker mute`() {
        var state = LeagueGenerator.createNewLeague(
            commissionerName = "Alex Vance",
            leagueName = "Integrity League",
            sport = "baseball",
            playerMakeup = "men",
            eraId = "modern_streaming",
            archetype = "traditionalist",
            seed = 888L
        )
        // Seed a top star with a prior season log and active single-season record
        val mvp = state.players.maxByOrNull { it.rating }!!
        val seededPlayers = state.players.map { p ->
            if (p.id == mvp.id) {
                p.copy(
                    currentPrimaryStat = 220,
                    seasonLogs = listOf(PlayerSeasonLog(2025, "PRO", 23, 210, 62, 140))
                )
            } else p
        }
        val seededRecords = state.recordBook + ("season_1" to state.recordBook.getValue("season_1").copy(holderName = mvp.name, value = 220))
        state = state.copy(players = seededPlayers, recordBook = seededRecords)

        // 1. PED Record Scandal -> Act 2 void records flags Career Card and vacates season_1
        val (pedPrep, pedAct1) = CrisisBatchBCatalog.triggerBatchBCrisis("ped_record_scandal", 1, state, "", Random(10L))
        val pedAct2State = SimEngine.applyCrisisResolution(pedPrep.copy(activeCrisis = pedAct1), pedAct1.options[0])
        assertEquals(2, pedAct2State.activeCrisis?.stage)
        val pedAct3State = SimEngine.applyCrisisResolution(pedAct2State, pedAct2State.activeCrisis!!.options[0]) // Void & flag
        val flaggedMvp = pedAct3State.players.find { it.id == mvp.id }!!
        assertTrue(flaggedMvp.pedTainted)
        assertTrue(flaggedMvp.seasonLogs.last().isTainted)
        assertTrue(pedAct3State.recordBook["season_1"]?.holderName?.contains("VACATED") == true)
        val pedDone = SimEngine.applyCrisisResolution(pedAct3State, pedAct3State.activeCrisis!!.options[0])
        assertNull(pedDone.activeCrisis)

        // 2. Concussion Science Arc -> Act 3 sets concussionProtocolActive = true
        val (concPrep, concAct1) = CrisisBatchBCatalog.triggerBatchBCrisis("concussion_science_arc", 1, pedDone, "", Random(11L))
        val conc2 = SimEngine.applyCrisisResolution(concPrep.copy(activeCrisis = concAct1), concAct1.options[0])
        val conc3 = SimEngine.applyCrisisResolution(conc2, conc2.activeCrisis!!.options[0])
        val concDone = SimEngine.applyCrisisResolution(conc3, conc3.activeCrisis!!.options[0])
        assertTrue(concDone.concussionProtocolActive)

        // 3. Disaster Draft -> mutes tabloid news, executes 1-player-cap restocking draft, grants #1 pick
        val (disPrep, disAct1) = CrisisBatchBCatalog.triggerBatchBCrisis("disaster_draft", 1, concDone, "", Random(12L))
        assertTrue(disPrep.solemnNewsMuted)
        assertTrue(SportsTalkTickerEngine.isSolemnActive(disPrep.copy(activeCrisis = disAct1)))
        assertTrue(SportsTalkTickerEngine.visibleFeed(disPrep.copy(activeCrisis = disAct1)).all { it.isSolemn })

        val targetTeamId = disAct1.affectedTeamId!!
        val initialRosterCount = disPrep.players.count { it.teamId == targetTeamId }
        val dis2 = SimEngine.applyCrisisResolution(disPrep.copy(activeCrisis = disAct1), disAct1.options[0])
        val dis3 = SimEngine.applyCrisisResolution(dis2, dis2.activeCrisis!!.options[0]) // Execute 1-player-cap restocking draft
        val afterRestockCount = dis3.players.count { it.teamId == targetTeamId }
        assertTrue("Affected club should receive restocked players", afterRestockCount > initialRosterCount)
        val disDone = SimEngine.applyCrisisResolution(dis3, dis3.activeCrisis!!.options[0]) // Grant #1 pick
        assertEquals(targetTeamId, disDone.disasterDraftPriorityTeamId)
        assertFalse(disDone.solemnNewsMuted)

        // 4. Medical Emergency -> mutes ticker and retires jersey on cardiac mandate
        val (medPrep, medAct1) = CrisisBatchBCatalog.triggerBatchBCrisis("medical_emergency", 1, disDone, "", Random(13L))
        assertTrue(SportsTalkTickerEngine.isSolemnActive(medPrep.copy(activeCrisis = medAct1)))
        val med2 = SimEngine.applyCrisisResolution(medPrep.copy(activeCrisis = medAct1), medAct1.options[0])
        val med3 = SimEngine.applyCrisisResolution(med2, med2.activeCrisis!!.options[0])
        val medDone = SimEngine.applyCrisisResolution(med3, med3.activeCrisis!!.options[0])
        assertTrue(medDone.retiredJerseyNumbers.isNotEmpty())
        assertFalse(medDone.solemnNewsMuted)
    }

    @Test
    fun `verify Live SportsTalkTicker updates on trade, veto, and rule changes`() {
        val base = LeagueGenerator.createNewLeague(
            commissionerName = "Alex Vance",
            leagueName = "Media Buzz League",
            sport = "football",
            playerMakeup = "men",
            eraId = "modern_streaming",
            archetype = "mogul",
            seed = 909L
        )
        assertTrue(base.sportsTalkFeed.isNotEmpty())

        val buyer = base.teams[0]
        val seller = base.teams[1]
        val pIn = base.players.first { it.teamId == seller.id }
        val pOut = base.players.first { it.teamId == buyer.id }
        val proposal = TradeProposal(
            id = "tr_test_1",
            week = 3,
            buyerTeamId = buyer.id,
            buyerTeamAbbr = buyer.abbreviation,
            sellerTeamId = seller.id,
            sellerTeamAbbr = seller.abbreviation,
            buyerIncomingPlayers = listOf(TradeAssetSummary(pIn.id, pIn.name, pIn.position, pIn.rating, 15.0)),
            sellerIncomingPlayers = listOf(TradeAssetSummary(pOut.id, pOut.name, pOut.position, pOut.rating, 12.0)),
            draftPicksToSeller = 1,
            buyerOutgoingSalary = 12.0,
            sellerOutgoingSalary = 15.0,
            rationale = "Test trade",
            isSuperteamBlockbuster = true
        )
        val withProposal = base.copy(tradeProposals = listOf(proposal))
        val afterTrade = TradeEngine.approveTrade(withProposal, "tr_test_1")
        assertTrue(afterTrade.sportsTalkFeed.first().quote.contains(pIn.name) || afterTrade.sportsTalkFeed.any { it.quote.contains(pIn.name) })

        val afterVeto = TradeEngine.vetoTrade(withProposal, "tr_test_1")
        assertTrue(afterVeto.sportsTalkFeed.any { it.quote.contains("vetoed", ignoreCase = true) })

        val afterRule = SportsTalkTickerEngine.recordEvent(afterTrade, "RULE", "Adopted 20-Second Pace Clock")
        assertNotNull(afterRule.sportsTalkFeed.find { it.quote.contains("20-Second Pace Clock") })
    }
}

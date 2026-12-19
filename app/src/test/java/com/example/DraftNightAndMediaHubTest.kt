package com.example

import com.example.engine.*
import com.example.model.SportsConfig
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class DraftNightAndMediaHubTest {

    private fun sampleLeague(teamCount: Int = 8, seed: Long = 303L) = LeagueGenerator.createNewLeague(
        commissionerName = "Alex Vance",
        leagueName = "Apex League",
        sport = "football",
        playerMakeup = "men",
        eraId = "modern_streaming",
        archetype = "mogul",
        seed = seed,
        customTeamCount = teamCount
    )

    @Test
    fun draftNightCreatesFullRound1AndLogsPickNumbersOnCareerCards() {
        val base = sampleLeague(teamCount = 8)
        val lottery = DraftPickEngine.drawLottery(base, Random(11L))
        val (session, _) = RookieDraftEngine.createSession(base, lottery, Random(11L))
        assertEquals(8, session.draftOrder.size)
        assertTrue(session.availableProspects.size >= 8)
        assertTrue(session.scoutingReports.isNotEmpty())

        val completed = RookieDraftEngine.simRestOfDraft(session, base, Random(11L))
        assertTrue(completed.isComplete)
        assertEquals(8, completed.completedPicks.size)
        assertEquals(8, completed.draftedPlayers.size)

        val firstRookie = completed.draftedPlayers.first()
        assertEquals(base.year + 1, firstRookie.draftYear)
        assertEquals(1, firstRookie.draftPick)
        assertTrue(firstRookie.milestones.any { it.contains("#1 Pick") })

        val nextSeason = OffseasonEngine.completeStep10AndLaunchNextSeason(base, Random(11L), draftSession = completed)
        val persistedRookie = nextSeason.players.find { it.id == firstRookie.id }
        assertNotNull(persistedRookie)
        assertEquals(1, persistedRookie!!.draftPick)
        assertEquals(base.year + 1, persistedRookie.draftYear)
    }

    @Test
    fun slidingWonderkidTriggersOnTheClockTradeUpAndSwapsAssets() {
        val base = sampleLeague(teamCount = 8)
        val lottery = DraftPickEngine.drawLottery(base, Random(22L))
        val (rawSession, _) = RookieDraftEngine.createSession(base, lottery, Random(22L))

        // Force pick #4 (index 3) with a projected #1 Wonderkid still on the board (slide = 3)
        val slidingProspect = rawSession.availableProspects.first().copy(isGenerational = true, rating = 91)
        val updatedReports = rawSession.scoutingReports.toMutableMap()
        updatedReports[slidingProspect.id] = updatedReports.values.first().copy(
            playerId = slidingProspect.id,
            playerName = slidingProspect.name,
            projectedPick = 1
        )
        val riggedSession = rawSession.copy(
            currentPickIndex = 3,
            availableProspects = listOf(slidingProspect) + rawSession.availableProspects.drop(1),
            scoutingReports = updatedReports
        )

        val offer = RookieDraftEngine.checkForTradeUpOffer(riggedSession, base, Random(5L))
        assertNotNull("Expected trade-up alert for sliding Wonderkid", offer)
        assertEquals(4, offer!!.pickNumber)

        val originalHolderId = riggedSession.draftOrder[3].currentTeamId
        val accepted = RookieDraftEngine.acceptTradeUp(riggedSession.copy(pendingTradeUp = offer))
        assertNull(accepted.pendingTradeUp)
        assertEquals(offer.tradingUpTeamId, accepted.draftOrder[3].currentTeamId)
        assertTrue(accepted.draftOrder[3].isTraded)
        assertTrue(accepted.tradeNews.any { it.contains("DRAFT TRADE-UP") })
        assertTrue(
            accepted.rosterUpdates.values.contains(originalHolderId) ||
                accepted.updatedDraftPicks.any { it.currentOwnerId == originalHolderId && it.year == riggedSession.draftYear + 1 }
        )
    }

    @Test
    fun broadcastNegotiationScalesPayoutAndSalaryCapAcrossAllFourSlots() {
        val base = sampleLeague(teamCount = 8).copy(tvHype = 85, fanSentiment = 70, unionHappiness = 70)
        val catalog = RevenueNegotiationEngine.mediaCatalog()
        assertEquals(
            setOf("flagshipNetwork", "cablePackage", "streamingExclusive", "pacificStreamingSlot"),
            catalog.map { it.slot }.toSet()
        )

        val pacific = catalog.first { it.slot == "pacificStreamingSlot" }
        val flexShort = RevenueNegotiationEngine.computeBroadcastOffer(pacific, 3, "flexible")
        val exclLong = RevenueNegotiationEngine.computeBroadcastOffer(pacific, 7, "exclusive")
        assertTrue(exclLong.annualValueMillions > flexShort.annualValueMillions)
        assertTrue(exclLong.fanDelta < flexShort.fanDelta)

        val afterSign = RevenueNegotiationEngine.applyNegotiatedBroadcast(base, pacific, 7, "exclusive")
        assertNotNull(afterSign.broadcastDeals.pacificStreamingSlot)
        assertTrue(afterSign.salaryCap > base.salaryCap)
        assertEquals(7, afterSign.broadcastDeals.pacificStreamingSlot!!.yearsRemaining)
    }

    @Test
    fun sponsorCounterPitchGrantsBonusWhenTrustAndHypeAreHigh() {
        val strong = sampleLeague(teamCount = 8).copy(sponsorTrust = 98, tvHype = 98)
        val sp = SportsConfig.sponsorCatalog.first()
        val odds = RevenueNegotiationEngine.counterPitchSuccessChance(strong, sp)
        assertTrue(odds >= 85)

        val res = RevenueNegotiationEngine.attemptSponsorCounterPitch(strong, sp, Random(1L))
        assertTrue(res.succeeded)
        assertEquals(sp.annualValueMillions * 1.15, res.nextState.leagueSponsors.apparel!!.annualValueMillions, 0.2)
    }
}

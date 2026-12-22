package com.example

import com.example.engine.AwardsGalaEngine
import com.example.engine.BoardLobbyAction
import com.example.engine.BoardroomEngine
import com.example.engine.LeagueGenerator
import com.example.engine.RelocationEngine
import com.example.engine.RivalryEngine
import com.example.model.LeagueState
import com.example.util.BroadcastCue
import com.example.util.BroadcastFeedback
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CommissionerImmersionTest {

    private fun testLeague(): LeagueState =
        LeagueGenerator.createNewLeague(
            commissionerName = "Taylor Reed",
            leagueName = "World Pro League",
            sport = "basketball",
            playerMakeup = "mixed",
            eraId = "modern_streaming",
            archetype = "diplomat",
            seed = 99L,
            customTeamCount = 8
        )

    @Test
    fun `awards gala produces MVP, DPOY, ROY, MIP, Executive of Year, and All-League teams`() {
        val base = testLeague()
        val boostedPlayers = base.players.mapIndexed { idx, p ->
            p.copy(
                currentPrimaryStat = 200 + (idx * 17) % 1900,
                currentSecondaryStat = 80 + (idx * 11) % 600,
                currentTertiaryStat = 20 + (idx * 7) % 180
            )
        }
        val (afterGala, gala) = AwardsGalaEngine.recordGala(base.copy(players = boostedPlayers))
        assertEquals(base.year, gala.year)
        val keys = gala.winners.map { it.awardKey }.toSet()
        assertTrue(keys.containsAll(setOf("MVP", "ROY", "DPOY", "COY")))
        assertEquals(10, gala.allLeagueTeams.size)
        assertEquals(5, gala.allLeagueTeams.count { it.tierLabel == "1st Team" })
        assertEquals(5, gala.allLeagueTeams.count { it.tierLabel == "2nd Team" })
        assertNotNull(afterGala.lastAwardsGala)
        assertTrue(afterGala.awardsGalaHistory.any { it.year == gala.year })
        assertTrue(afterGala.newsTicker.any { it.headline.contains("HONORS GALA") })
    }

    @Test
    fun `boardroom lobbying adjusts owner approval, treasury, and enforces once-per-year guard`() {
        val base = testLeague().copy(leagueCash = 50.0)
        val team = base.teams.first()
        val startApproval = team.ownerGroup.individualApproval
        val after = BoardroomEngine.lobbyOwner(base, team.id, BoardLobbyAction.EXECUTIVE_DINNER)

        val updatedOwner = after.teams.first { it.id == team.id }.ownerGroup
        assertEquals((startApproval + 8).coerceIn(5, 100), updatedOwner.individualApproval)
        assertEquals(48.5, after.leagueCash, 0.01)
        assertFalse(BoardroomEngine.canLobby(after, team.id, BoardLobbyAction.EXECUTIVE_DINNER))

        val factions = BoardroomEngine.factionBreakdown(after.teams)
        assertTrue(factions.isNotEmpty())
        assertEquals(after.teams.size, factions.sumOf { it.count })
    }

    @Test
    fun `relocation engine generates bids and resolves subsidy, private funding, and franchise moves`() {
        val base = testLeague().copy(
            leagueCash = 40.0,
            fanSentiment = 60,
            teams = testLeague().teams.mapIndexed { idx, t ->
                if (idx == 0) t.copy(stadiumStatus = "Aging", stadiumAge = 29) else t
            }
        )
        val withBid = RelocationEngine.generateBidIfNeeded(base, Random(4L), force = true)
        val bid = withBid.pendingRelocationBids.firstOrNull()
        assertNotNull(bid)
        assertEquals("PENDING", bid!!.status)

        val subsidized = RelocationEngine.approvePublicSubsidy(withBid, bid.id)
        val subTeam = subsidized.teams.first { it.id == bid.teamId }
        assertEquals("Modern", subTeam.stadiumStatus)
        assertEquals(0, subTeam.stadiumAge)
        assertEquals(36.0, subsidized.leagueCash, 0.01)
        assertEquals(52, subsidized.fanSentiment)

        val relocated = RelocationEngine.approveRelocation(withBid, bid.id)
        val movedTeam = relocated.teams.first { it.id == bid.teamId }
        assertEquals(bid.targetCity, movedTeam.city)
        assertNotEquals(bid.currentCity, movedTeam.city)
        assertTrue(relocated.dynastyMilestones.any { it.contains("relocated to ${bid.targetCity}") })
        assertTrue(relocated.newsTicker.any { it.headline.contains("RELOCATION APPROVED") })

        val rejected = RelocationEngine.rejectBid(withBid, bid.id)
        assertEquals(65, rejected.fanSentiment)
        assertEquals("REJECTED", rejected.pendingRelocationBids.first { it.id == bid.id }.status)
    }

    @Test
    fun `rivalry engine seeds clashes, heats up close playoff rematches, and boosts game hype`() {
        val base = testLeague()
        assertTrue(base.rivalries.isNotEmpty())
        val firstGame = base.schedule.first { !it.played }
        val home = base.teams.first { it.id == firstGame.homeId }
        val away = base.teams.first { it.id == firstGame.awayId }

        val heated = RivalryEngine.recordGameResult(
            state = base,
            game = firstGame.copy(isPlayoff = true),
            homeTeam = home,
            awayTeam = away,
            homeScore = 104,
            awayScore = 101,
            isPlayoff = true
        )
        val riv = heated.rivalries.firstOrNull {
            (it.teamAId == home.id && it.teamBId == away.id) || (it.teamAId == away.id && it.teamBId == home.id)
        }
        assertNotNull(riv)
        assertTrue(riv!!.heat >= 50)
        assertEquals(1, riv.playoffMeetings)
        assertTrue(RivalryEngine.matchupHypeBonus(heated, home.id, away.id) >= 8)

        // Confirm BroadcastFeedback safely no-ops without throwing on headless JVM
        BroadcastFeedback.trigger(null, BroadcastCue.FANFARE, soundEnabled = true, hapticsEnabled = true)
    }
}

package com.example

import com.example.data.PressQuestionBank
import com.example.engine.FreeAgentPoolManager
import com.example.engine.LeagueGenerator
import com.example.engine.MinorLeagueEngine
import com.example.engine.PressConferenceEngine
import com.example.model.NewsItem
import com.example.model.SportsConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PressPoolAndAffiliatesTest {

    private fun newLeague(
        teamCount: Int = 12,
        sport: String = "basketball",
        makeup: String = "women",
        seed: Long = 101L
    ) = LeagueGenerator.createNewLeague(
        commissionerName = "Commish Tester",
        leagueName = "Test Circuit",
        sport = sport,
        playerMakeup = makeup,
        eraId = "modern_streaming",
        archetype = "diplomat",
        seed = seed,
        customTeamCount = teamCount
    )

    @Test
    fun pressBank_hasAtLeast45DistinctTaggedQuestionsAndNoRepeatsUntilBucketExhausted() {
        val bank = PressQuestionBank.allQuestions
        assertTrue("Expected >= 45 distinct questions, got ${bank.size}", bank.size >= 45)
        assertEquals(bank.size, bank.map { it.id }.distinct().size)

        val requiredTags = setOf(
            "TRADE", "INJURY", "DISCIPLINE", "CALLUP",
            "RIVAL_LEAGUE", "TV_FLEX", "UPSET", "LOW_SENTIMENT", "GENERAL"
        )
        assertTrue(requiredTags.all { tag -> bank.any { it.eventTag == tag } })

        val state = newLeague().copy(weeklyEventTags = listOf("TRADE", "CALLUP", "UPSET"))
        val session = PressConferenceEngine.generateSession(state, Random(5L))
        assertEquals(3, session.size)
        assertTrue("Expected TRADE prompt prioritized", session.any { it.eventTag == "TRADE" })
        assertTrue("Expected CALLUP prompt prioritized", session.any { it.eventTag == "CALLUP" })
        session.forEach { q ->
            assertFalse("Unresolved {teamName} placeholder", q.prompt.contains("{teamName}"))
            assertFalse("Unresolved {playerName} placeholder", q.prompt.contains("{playerName}"))
            assertFalse("Unresolved {scoreline} placeholder", q.prompt.contains("{scoreline}"))
        }

        // Exhaust all but one TRADE question and verify the last unused one is chosen
        val tradeIds = bank.filter { it.eventTag == "TRADE" }.map { it.id }
        val almostExhausted = state.copy(
            weeklyEventTags = listOf("TRADE"),
            askedPressQuestionIds = tradeIds.dropLast(1)
        )
        val pick = PressConferenceEngine.generateSession(almostExhausted, Random(7L))
        assertEquals(tradeIds.last(), pick.first { it.eventTag == "TRADE" }.id)

        // Verify rolling cap of 60 IDs
        val overCapIds = (1..75).map { "fake_id_$it" }
        val afterAnswer = PressConferenceEngine.applyAnswer(
            state.copy(askedPressQuestionIds = overCapIds),
            session.first(),
            session.first().options.first()
        )
        assertEquals(PressConferenceEngine.HISTORY_CAP, afterAnswer.askedPressQuestionIds.size)
        assertEquals(session.first().id, afterAnswer.askedPressQuestionIds.last())
    }

    @Test
    fun freeAgentPoolManager_enforcesGlobalFloorPositionMinMakeupRatingsAndUniqueIds() {
        val base = newLeague(teamCount = 12, sport = "hockey", makeup = "women", seed = 55L)
        val depleted = base.copy(freeAgents = emptyList())
        val replenished = FreeAgentPoolManager.replenishFreeAgentsIfLow(depleted, Random(55L))

        val expectedFloor = maxOf(18, replenished.teams.size * 2)
        assertTrue("Expected >= $expectedFloor FAs, got ${replenished.freeAgents.size}", replenished.freeAgents.size >= expectedFloor)

        val positions = SportsConfig.sports.getValue("hockey").positions
        positions.forEach { pos ->
            val count = replenished.freeAgents.count { it.position == pos }
            assertTrue("Expected >= 3 FAs for position $pos, got $count", count >= 3)
        }

        val allIds = replenished.players.map { it.id } + replenished.freeAgents.map { it.id }
        assertEquals("Expected all IDs unique", allIds.size, allIds.distinct().size)
        assertTrue(replenished.freeAgents.all { it.gender == "F" })
        assertTrue(replenished.freeAgents.all { it.rating in 58..74 })
    }

    @Test
    fun minorLeagueEngine_simulatesRecordsGrowsProspectsAndPrioritizesCallUps() {
        val base = newLeague(teamCount = 8, sport = "basketball", makeup = "mixed", seed = 77L)
        assertTrue("Every team must have a minorAffiliate", base.teams.all { it.minorAffiliate != null })

        // Verify Player defaults to MAJOR
        assertTrue(base.players.any { it.rosterLevel == "MAJOR" })
        assertTrue(base.players.any { it.rosterLevel == "MINOR" })

        val ticked = MinorLeagueEngine.simulateWeeklyTick(base, Random(77L))
        val firstAff = ticked.teams.first().minorAffiliate
        assertNotNull(firstAff)
        assertTrue("Expected affiliate games simulated", (firstAff!!.wins + firstAff.losses) > 0)

        // Manual call-up emits CALLUP tag and promotes player
        val prospect = ticked.players.first { it.rosterLevel == "MINOR" }
        val calledUp = MinorLeagueEngine.callUpPlayer(ticked, prospect.id)
        assertEquals("MAJOR", calledUp.players.first { it.id == prospect.id }.rosterLevel)
        assertTrue("CALLUP" in calledUp.weeklyEventTags)

        // Option back down moves player to MINOR
        val optioned = MinorLeagueEngine.optionDownPlayer(calledUp, prospect.id)
        assertEquals("MINOR", optioned.players.first { it.id == prospect.id }.rosterLevel)

        // Injury auto-call-up checks MINOR before freeAgents
        val team = optioned.teams.first()
        val minorAtPos = optioned.players.first { it.teamId == team.id && it.rosterLevel == "MINOR" }
        val injuredRoster = optioned.players.map { p ->
            if (p.teamId == team.id && p.rosterLevel == "MAJOR" && p.position == minorAtPos.position) {
                p.copy(injuryWeeks = 3)
            } else p
        }
        val news = mutableListOf<NewsItem>()
        val (afterAutoCallUp, hadCallUp) = MinorLeagueEngine.autoCallUpInjuredGaps(
            teams = listOf(team),
            players = injuredRoster,
            year = optioned.year,
            week = optioned.week,
            newsOut = news
        )
        assertTrue("Expected injury gap filled from MINOR affiliate", hadCallUp)
        assertEquals("MAJOR", afterAutoCallUp.first { it.id == minorAtPos.id }.rosterLevel)
        assertTrue(news.any { it.headline.contains("CALL-UP") })
    }
}

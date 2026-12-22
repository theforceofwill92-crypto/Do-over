package com.example

import com.example.engine.HallOfFameEngine
import com.example.engine.LeagueGenerator
import com.example.model.LeagueState
import com.example.model.OffseasonWizardState
import com.example.model.RetiredPlayerRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HallOfFameCommitteeTest {

    private fun baseLeague(): LeagueState = LeagueGenerator.createNewLeague(
        commissionerName = "Alex Vance",
        leagueName = "Legacy Pro League",
        sport = "basketball",
        playerMakeup = "mixed",
        eraId = "modern_streaming",
        archetype = "diplomat",
        seed = 42L,
        customTeamCount = 8
    ).copy(
        year = 2030,
        unionHappiness = 60,
        fanSentiment = 60,
        sponsorTrust = 60,
        offseasonWizard = OffseasonWizardState(active = true, currentStep = 2)
    )

    @Test
    fun `waiting period excludes recent retirees and banned players`() {
        val base = baseLeague().copy(
            retiredPlayers = listOf(
                RetiredPlayerRecord("r_elig", "Eligible Legend", "PG", "t1", "NYK", retiredYear = 2027, draftYear = 2012, peakRating = 96, championships = 3, mvps = 2, allStarNods = 8, potwAwards = 6, careerPrimaryStat = 20000, isGenerational = true),
                RetiredPlayerRecord("r_wait", "Too Soon Star", "SG", "t1", "NYK", retiredYear = 2028, draftYear = 2014, peakRating = 94, championships = 2, mvps = 1),
                RetiredPlayerRecord("r_ban", "Lifetime Banned", "SF", "t1", "NYK", retiredYear = 2025, draftYear = 2010, peakRating = 99, championships = 5, mvps = 4, bannedForLife = true)
            )
        )

        val eligible = HallOfFameEngine.evaluateEligibleBallot(base)
        assertEquals(1, eligible.size)
        assertEquals("r_elig", eligible.first().record.playerId)
        assertEquals(1, HallOfFameEngine.waitingPeriodCount(base))
    }

    @Test
    fun `weighted ballot score formula and 75 percent induction work accurately`() {
        val legend = RetiredPlayerRecord(
            playerId = "r_goat",
            name = "Marcus Stone",
            position = "C",
            primaryTeamId = "t1",
            primaryTeamAbbr = "BOS",
            retiredYear = 2027,
            draftYear = 2010,
            peakRating = 95, // +14 peak bonus
            championships = 2, // +30
            mvps = 1, // +20
            allStarNods = 6, // +36
            potwAwards = 5, // +10
            careerPrimaryStat = 12500, // +18 stat bonus (total bonus = 30 capped)
            isGenerational = true // +15
        )
        val expectedBonus = (18 + 14).coerceAtMost(30)
        val expectedScore = (2 * 15) + (1 * 20) + (6 * 6) + (5 * 2) + expectedBonus + 15
        assertEquals(expectedBonus, HallOfFameEngine.careerStatThresholdBonus(legend))
        assertEquals(expectedScore, HallOfFameEngine.calculateBallotScore(legend))

        val league = baseLeague().copy(retiredPlayers = listOf(legend))
        val candidate = HallOfFameEngine.evaluateEligibleBallot(league).first()
        assertTrue(candidate.votePercent >= 75.0)
        assertTrue(candidate.autoInducted)

        val certified = HallOfFameEngine.certifyClassAndAdvance(league)
        assertTrue(certified.hallOfFame.any { it.playerId == "r_goat" })
        assertTrue(certified.newsTicker.any { it.headline.contains("Marcus Stone") })
        assertEquals(3, certified.offseasonWizard.currentStep)
        assertTrue(2 in certified.offseasonWizard.completedSteps)
    }

    @Test
    fun `flagged rival and ped candidates trigger executive committee rulings`() {
        val pedStar = RetiredPlayerRecord(
            playerId = "r_ped",
            name = "Victor Vance",
            position = "PF",
            primaryTeamId = "t1",
            primaryTeamAbbr = "MIA",
            retiredYear = 2027,
            draftYear = 2012,
            peakRating = 93,
            championships = 1,
            mvps = 1,
            allStarNods = 5,
            potwAwards = 4,
            careerPrimaryStat = 10000,
            pedTainted = true
        )
        val rivalStar = RetiredPlayerRecord(
            playerId = "r_riv",
            name = "Cole Mercer",
            position = "SG",
            primaryTeamId = "t1",
            primaryTeamAbbr = "CHI",
            retiredYear = 2027,
            draftYear = 2013,
            peakRating = 91,
            championships = 1,
            mvps = 1,
            allStarNods = 5,
            potwAwards = 3,
            careerPrimaryStat = 9000,
            rivalLeagueEra = true
        )
        val league = baseLeague().copy(retiredPlayers = listOf(pedStar, rivalStar))
        val ballot = HallOfFameEngine.evaluateEligibleBallot(league)
        assertEquals(2, ballot.size)
        assertTrue(ballot.all { it.needsCommitteeRuling && !it.autoInducted })
        assertTrue(ballot.first { it.record.playerId == "r_ped" }.isFlaggedPed)
        assertTrue(ballot.first { it.record.playerId == "r_riv" }.isFlaggedRival)

        // Endorse rivalStar (+8 union, -6 fans, inducted)
        val endorsed = HallOfFameEngine.applyCommitteeRuling(league, "r_riv", endorse = true)
        assertEquals(68, endorsed.unionHappiness)
        assertEquals(54, endorsed.fanSentiment)
        assertTrue(endorsed.hallOfFame.any { it.playerId == "r_riv" && it.endorsedByCommittee })

        // Uphold strict standards on pedStar (+8 sponsors, +6 fans, -6 union, excluded)
        val upheld = HallOfFameEngine.applyCommitteeRuling(league, "r_ped", endorse = false)
        assertEquals(68, upheld.sponsorTrust)
        assertEquals(66, upheld.fanSentiment)
        assertEquals(54, upheld.unionHappiness)
        assertFalse(upheld.hallOfFame.any { it.playerId == "r_ped" })
    }

    @Test
    fun `ballot retention keeps 5 to 74 percent candidates and closes expired ones`() {
        val borderline = RetiredPlayerRecord(
            playerId = "r_keep",
            name = "Steady Vet",
            position = "C",
            primaryTeamId = "t1",
            primaryTeamAbbr = "DEN",
            retiredYear = 2027,
            draftYear = 2015,
            peakRating = 86,
            championships = 1,
            allStarNods = 3,
            potwAwards = 2,
            careerPrimaryStat = 4000,
            yearsOnBallot = 2
        )
        val expired = borderline.copy(playerId = "r_exp", name = "Last Year Vet", yearsOnBallot = 9)
        val certified = HallOfFameEngine.certifyClassAndAdvance(baseLeague().copy(retiredPlayers = listOf(borderline, expired)))
        val keepAfter = certified.retiredPlayers.first { it.playerId == "r_keep" }
        val expAfter = certified.retiredPlayers.first { it.playerId == "r_exp" }
        assertEquals(3, keepAfter.yearsOnBallot)
        assertFalse(keepAfter.ballotClosed)
        assertEquals(10, expAfter.yearsOnBallot)
        assertTrue(expAfter.ballotClosed)
    }
}

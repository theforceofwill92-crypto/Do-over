package com.example

import com.example.engine.LeagueGenerator
import com.example.engine.SimEngine
import com.example.model.SportsConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SimEngineTest {

    @Test
    fun `create league and simulate full season through offseason`() {
        val rng = Random(42L)
        var state = LeagueGenerator.createNewLeague(
            commissionerName = "Alex Vance",
            leagueName = "Apex League",
            sport = "basketball",
            playerMakeup = "mixed",
            eraId = "global_superleague",
            archetype = "diplomat",
            seed = 42L
        )
        assertEquals(24, state.teams.size)
        assertTrue(state.players.size >= 160)

        val sportMeta = SportsConfig.sports.getValue("basketball")
        val maxPlayoffWeek = sportMeta.regularSeasonWeeks + 3

        var safetySteps = 0
        while (state.seasonsCompleted == 0 && state.firedReason == null && safetySteps < 40) {
            if (state.activeCrisis != null) {
                state = SimEngine.applyCrisisResolution(state, state.activeCrisis!!.options.first())
            }
            state = SimEngine.advanceWeek(state, rng)
            safetySteps++
        }

        assertEquals(1, state.seasonsCompleted)
        assertEquals(1, state.week)
        assertEquals(2036, state.year)
        assertTrue(state.championshipsAwarded >= 1 || state.championsHistory.isNotEmpty())
        assertTrue(state.notableArchiveGames.isNotEmpty())
        assertNotNull(state.schedule.firstOrNull())
        assertTrue(maxPlayoffWeek > sportMeta.regularSeasonWeeks)
    }

    @Test
    fun `verify eras and archetypes match spec`() {
        val merger = LeagueGenerator.createNewLeague(
            commissionerName = "Pat Quinn",
            leagueName = "Merger Bowl",
            sport = "football",
            playerMakeup = "women",
            eraId = "1970s_merger",
            archetype = "mogul",
            seed = 7L
        )
        assertEquals(1976, merger.year)
        assertEquals(12.0, merger.salaryCap, 0.01)
        assertTrue(merger.rivalLeague.isActive)
        assertEquals(80, merger.smallMarketApproval)
        assertEquals(55, merger.unionHappiness)
        assertEquals(50.0, merger.leagueCash, 0.01)
        assertTrue(merger.players.all { it.gender == "F" })

        val global = LeagueGenerator.createNewLeague(
            commissionerName = "Jordan Vance",
            leagueName = "World League",
            sport = "hockey",
            playerMakeup = "men",
            eraId = "global_superleague",
            archetype = "traditionalist",
            seed = 9L
        )
        assertEquals(2035, global.year)
        assertEquals(300.0, global.salaryCap, 0.01)
        assertEquals(listOf("North America", "Overseas"), global.alignment.conferences)
        assertEquals(90, global.sponsorTrust)
        assertEquals(80, global.fanSentiment)
    }

    @Test
    fun `verify monogram extraction and 2-tier auto realignment rules`() {
        assertEquals("EMP", com.example.ui.components.extractTeamMonogram("Empire"))
        assertEquals("VT", com.example.ui.components.extractTeamMonogram("Vice Tide"))
        assertEquals("BH", com.example.ui.components.extractTeamMonogram("Bay Hawks"))

        val base = LeagueGenerator.createNewLeague(
            commissionerName = "Alex Vance",
            leagueName = "Test League",
            sport = "football",
            playerMakeup = "men",
            eraId = "modern_streaming",
            archetype = "mogul",
            seed = 11L
        )
        // Add 2 overseas teams (< 4 threshold) + 1 dual-franchise New York team
        val extraTeams = listOf(
            base.teams[0].copy(id = "ov_1", city = "London", name = "Royals", abbreviation = "LDN", continentBloc = "Europe", timeZoneBelt = "UTC+0"),
            base.teams[1].copy(id = "ov_2", city = "Tokyo", name = "Shoguns", abbreviation = "TYO", continentBloc = "AsiaOceania", timeZoneBelt = "UTC+9"),
            base.teams[0].copy(id = "ny_2", city = "New York", name = "Metros", abbreviation = "NYB", continentBloc = "NorthAmerica", timeZoneBelt = "UTC-5")
        )
        val under4 = com.example.engine.AlignmentEngine.autoRealign(base.copy(teams = base.teams + extraTeams))
        assertEquals(listOf("National", "American"), under4.alignment.conferences)
        assertNotNull(under4.alignment.travelWarning)
        val nyTeamsUnder4 = under4.teams.filter { it.city == "New York" }
        assertEquals(2, nyTeamsUnder4.size)
        assertTrue(nyTeamsUnder4[0].conferenceId != nyTeamsUnder4[1].conferenceId)

        // Add 2 more overseas teams (4 total >= threshold) -> Overseas conference strictly reserved for non-NorthAmerica
        val moreOv = listOf(
            base.teams[0].copy(id = "ov_3", city = "Berlin", name = "Eagles", abbreviation = "BER", continentBloc = "Europe", timeZoneBelt = "UTC+1"),
            base.teams[1].copy(id = "ov_4", city = "Sao Paulo", name = "Samba", abbreviation = "SAO", continentBloc = "SouthAmerica", timeZoneBelt = "UTC-3")
        )
        val at4 = com.example.engine.AlignmentEngine.autoRealign(under4.copy(teams = under4.teams + moreOv))
        assertTrue("Overseas" in at4.alignment.conferences)
        assertEquals(null, at4.alignment.travelWarning)
        assertTrue(at4.teams.filter { it.conferenceId == "Overseas" }.all { it.continentBloc != "NorthAmerica" })
        assertTrue(at4.teams.filter { it.continentBloc == "NorthAmerica" }.all { it.conferenceId != "Overseas" })
        val nyTeamsAt4 = at4.teams.filter { it.city == "New York" }
        assertTrue(nyTeamsAt4[0].conferenceId != nyTeamsAt4[1].conferenceId)
    }

    @Test
    fun `verify schedule bye constraints co-tenants and bye swapping`() {
        val state = LeagueGenerator.createNewLeague(
            commissionerName = "Alex Vance",
            leagueName = "Gridiron Pro",
            sport = "football",
            playerMakeup = "men",
            eraId = "global_superleague",
            archetype = "mogul",
            seed = 99L
        )
        val sportMeta = SportsConfig.sports.getValue("football")
        val totalWeeks = sportMeta.gamesPerTeam + state.alignment.byeWeeksPerTeam
        assertEquals(17, totalWeeks)

        // Every team plays gamesPerTeam games
        state.teams.forEach { t ->
            val playedCount = state.schedule.count { it.homeId == t.id || it.awayId == t.id }
            assertEquals(sportMeta.gamesPerTeam, playedCount)
        }

        // Every week has even number of teams on bye (for even-team league) & valid broadcastSlot tags
        val validSlots = setOf("regional", "primeTime", "streaming")
        assertTrue(state.schedule.all { it.broadcastSlot in validSlots })
        for (wk in 1..totalWeeks) {
            val onBye = com.example.engine.ScheduleEngine.teamsOnByeForWeek(state, wk)
            assertEquals(0, onBye.size % 2)
        }

        // Dual-market co-tenants never at home in same week
        val baseWithDual = state.copy(
            teams = state.teams + state.teams[0].copy(
                id = "team_dual_ny",
                city = state.teams[0].city,
                name = "Empire B",
                abbreviation = "NYB"
            )
        ).let { com.example.engine.AlignmentEngine.autoRealign(it) }
        val dualSched = com.example.engine.ScheduleEngine.generateRegularSchedule(
            teams = baseWithDual.teams,
            players = baseWithDual.players,
            gamesPerTeam = sportMeta.gamesPerTeam,
            byeWeeksPerTeam = baseWithDual.alignment.byeWeeksPerTeam,
            rng = Random(55L)
        )
        val coTenantA = baseWithDual.teams.first { it.sharedStadiumWithTeamId != null }
        val coTenantBId = coTenantA.sharedStadiumWithTeamId!!
        for (wk in 1..totalWeeks) {
            val homeIds = dualSched.filter { it.week == wk }.map { it.homeId }.toSet()
            assertTrue(!(coTenantA.id in homeIds && coTenantBId in homeIds))
        }

        // Bye swap preserves game counts
        val swapped = com.example.engine.ScheduleEngine.swapTeamByes(
            schedule = state.schedule,
            teams = state.teams,
            players = state.players,
            teamAId = state.teams[0].id,
            teamBId = state.teams[1].id,
            gamesPerTeam = sportMeta.gamesPerTeam,
            byeWeeksPerTeam = state.alignment.byeWeeksPerTeam,
            lockedMatchups = emptyList()
        )
        assertNotNull(swapped)
        state.teams.forEach { t ->
            assertEquals(sportMeta.gamesPerTeam, swapped!!.count { it.homeId == t.id || it.awayId == t.id })
        }
    }

    @Test
    fun `verify score-first box score splits and stat reconciliation`() {
        val state = LeagueGenerator.createNewLeague(
            commissionerName = "Alex Vance",
            leagueName = "Hoop Showcase",
            sport = "basketball",
            playerMakeup = "mixed",
            eraId = "modern_streaming",
            archetype = "diplomat",
            seed = 123L
        )
        val game = state.schedule.first()
        val home = state.teams.first { it.id == game.homeId }
        val away = state.teams.first { it.id == game.awayId }
        val modifiedState = state.copy(
            alignment = state.alignment.copy(
                conferenceRules = state.alignment.conferenceRules + (home.conferenceId to listOf("designated_offense"))
            )
        )
        val box = com.example.engine.BoxScoreGenerator.simulateGame(
            game = game,
            home = home,
            away = away,
            homeRoster = state.players.filter { it.teamId == home.id },
            awayRoster = state.players.filter { it.teamId == away.id },
            state = modifiedState,
            rng = Random(123L)
        )

        assertTrue(box.periodSplits.isNotEmpty())
        assertEquals(box.homeScore, box.periodSplits.sumOf { it.homeScore })
        assertEquals(box.awayScore, box.periodSplits.sumOf { it.awayScore })
        assertTrue("designated_offense" in box.homeConferenceRulesApplied)
        assertEquals(box.homeScore, box.playerStats.filter { it.teamId == home.id }.sumOf { it.stat1 })
        assertEquals(box.awayScore, box.playerStats.filter { it.teamId == away.id }.sumOf { it.stat1 })
    }
}

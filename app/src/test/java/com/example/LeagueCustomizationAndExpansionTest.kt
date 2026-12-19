package com.example

import com.example.engine.AlignmentEngine
import com.example.engine.BoxScoreGenerator
import com.example.engine.LeagueGenerator
import com.example.engine.MergerAndExpansionEngine
import com.example.engine.TradeEngine
import com.example.model.Division
import com.example.model.PlayerSeasonLog
import com.example.model.SportsConfig
import com.example.model.TradeAssetSummary
import com.example.model.TradeProposal
import com.example.model.displayNameWithNickname
import com.example.model.displayNickname
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LeagueCustomizationAndExpansionTest {

    @Test
    fun compactStartingLeagueSizes6_8_10CreateTwoConferencesOneDivEach() {
        listOf(6, 8, 10).forEach { count ->
            val state = LeagueGenerator.createNewLeague(
                commissionerName = "Taylor Reed",
                leagueName = "Compact $count",
                sport = "basketball",
                playerMakeup = "men",
                eraId = "modern_streaming",
                archetype = "balanced",
                seed = count.toLong(),
                customTeamCount = count
            )
            assertEquals(count, state.teams.size)
            assertEquals(2, state.alignment.conferences.size)
            assertEquals(2, state.alignment.divisions.size)
            val confCounts = state.teams.groupingBy { it.conferenceId }.eachCount()
            assertEquals(count / 2, confCounts[state.alignment.conferences[0]])
            assertEquals(count / 2, confCounts[state.alignment.conferences[1]])
            assertTrue("Schedule must be generated for $count teams", state.schedule.isNotEmpty())
        }
    }

    @Test
    fun playerAndTeamNicknamesPropagateToBoxScoreMvpAndDisplayHelpers() {
        val base = LeagueGenerator.createNewLeague(
            commissionerName = "Commish",
            leagueName = "Nicknames League",
            sport = "football",
            playerMakeup = "men",
            eraId = "modern_streaming",
            archetype = "balanced",
            seed = 55L,
            customTeamCount = 6
        )
        val home = base.teams[0].copy(nickname = "Metro Surge")
        assertEquals("Metro Surge", home.displayNickname())
        val away = base.teams[1]
        val nicknamedPlayers = base.players.map {
            if (it.teamId == home.id || it.teamId == away.id) it.copy(nickname = "Primetime") else it
        }
        val samplePlayer = nicknamedPlayers.first()
        assertTrue(samplePlayer.displayNameWithNickname().contains("\"Primetime\""))

        val game = base.schedule.first()
        val box = BoxScoreGenerator.simulateGame(
            game = game,
            home = home,
            away = away,
            homeRoster = nicknamedPlayers.filter { it.teamId == home.id },
            awayRoster = nicknamedPlayers.filter { it.teamId == away.id },
            state = base,
            rng = Random(9)
        )
        assertTrue("Expected Box Score MVP name to contain custom nickname: ${box.mvpName}", box.mvpName.contains("\"Primetime\""))
    }

    @Test
    fun divisionEditorWarningsDetectTravelMismatchAndRivalBreakup() {
        val base = LeagueGenerator.createNewLeague(
            commissionerName = "Commish",
            leagueName = "Global Warnings",
            sport = "soccer",
            playerMakeup = "mixed",
            eraId = "global_superleague",
            archetype = "balanced",
            seed = 88L,
            customTeamCount = 8
        )
        val mixedDiv = Division("div_mix", "Mixed Global", base.alignment.conferences[0], "NorthAmerica")
        val naClub = base.teams.first { it.continentBloc == "NorthAmerica" }.copy(divisionId = mixedDiv.id, conferenceId = mixedDiv.conferenceId)
        val ovClub = base.teams.first { it.continentBloc != "NorthAmerica" }.copy(divisionId = mixedDiv.id, conferenceId = mixedDiv.conferenceId)
        val twinClub = naClub.copy(id = "team_twin", name = "Twin Club")
        val warnings = AlignmentEngine.evaluateDivisionWarnings(
            conferences = base.alignment.conferences,
            divisions = listOf(mixedDiv),
            teams = listOf(naClub, ovClub, twinClub)
        )
        assertTrue("Expected travel mismatch warning", warnings.any { it.contains("Travel Mismatch") })
        assertTrue("Expected rival warning for same-city clubs", warnings.any { it.contains("Rival") })
    }

    @Test
    fun tradeDeadlineLockThreeTeamApprovalAndVetoPenalties() {
        val base = LeagueGenerator.createNewLeague(
            commissionerName = "Commish",
            leagueName = "Trade Test",
            sport = "football",
            playerMakeup = "men",
            eraId = "modern_streaming",
            archetype = "balanced",
            seed = 19L,
            customTeamCount = 8
        )
        val deadline = TradeEngine.tradeDeadlineWeek(base)
        val regWeeks = SportsConfig.totalRegularWeeks(base.sport, base.alignment.byeWeeksPerTeam)
        assertTrue("Deadline should be near 70% of regWeeks", deadline in (regWeeks * 0.6).toInt()..(regWeeks * 0.8).toInt())
        assertFalse(TradeEngine.isDeadlinePassed(base.copy(week = deadline)))
        assertTrue(TradeEngine.isDeadlinePassed(base.copy(week = deadline + 1)))

        val tA = base.teams[0]
        val tB = base.teams[1]
        val tC = base.teams[2]
        val pA = base.players.first { it.teamId == tA.id }
        val pB = base.players.first { it.teamId == tB.id }
        val pC = base.players.first { it.teamId == tC.id }

        val threeTeamProp = TradeProposal(
            id = "tr3_test",
            week = 4,
            buyerTeamId = tA.id,
            buyerTeamAbbr = tA.abbreviation,
            sellerTeamId = tB.id,
            sellerTeamAbbr = tB.abbreviation,
            buyerIncomingPlayers = listOf(TradeAssetSummary(pB.id, pB.name, pB.position, pB.rating, 10.0)),
            sellerIncomingPlayers = listOf(TradeAssetSummary(pC.id, pC.name, pC.position, pC.rating, 9.0)),
            draftPicksToSeller = 1,
            buyerOutgoingSalary = 8.0,
            sellerOutgoingSalary = 10.0,
            rationale = "3-team test",
            isSuperteamBlockbuster = true,
            thirdTeamId = tC.id,
            thirdTeamAbbr = tC.abbreviation,
            thirdIncomingPlayers = listOf(TradeAssetSummary(pA.id, pA.name, pA.position, pA.rating, 8.0)),
            isThreeTeam = true,
            summaryLines = listOf("A gets pB", "B gets pC", "C gets pA")
        )
        val primed = base.copy(week = 4, tradeProposals = listOf(threeTeamProp))
        val approved = TradeEngine.approveTrade(primed, "tr3_test")
        assertEquals(tA.id, approved.players.first { it.id == pB.id }.teamId)
        assertEquals(tB.id, approved.players.first { it.id == pC.id }.teamId)
        assertEquals(tC.id, approved.players.first { it.id == pA.id }.teamId)
        assertTrue(approved.newsTicker.first().headline.contains("3-TEAM OFFICIAL TRADE"))

        val vetoed = TradeEngine.vetoTrade(primed, "tr3_test")
        assertEquals((primed.unionHappiness - 10).coerceIn(0, 100), vetoed.unionHappiness)
        assertEquals((primed.bigMarketApproval - 10).coerceIn(0, 100), vetoed.bigMarketApproval)
    }

    @Test
    fun snakeExpansionDraftExemptsRookiesAndCapsLossesPerTeam() {
        val base = LeagueGenerator.createNewLeague(
            commissionerName = "Commish",
            leagueName = "Snake Expansion",
            sport = "basketball",
            playerMakeup = "men",
            eraId = "modern_streaming",
            archetype = "balanced",
            seed = 64L,
            customTeamCount = 8
        )
        // Mark first player of each team as a rookie (1 season played -> auto exempt)
        // Give all other players 3 seasons so they enter veteran protection pool
        val seasonedPlayers = base.players.map { p ->
            val isRookie = p.id.endsWith("1")
            val logs = if (isRookie) {
                listOf(PlayerSeasonLog(2025, "PRO", 20, 100, 40, 20))
            } else {
                listOf(
                    PlayerSeasonLog(2023, "PRO", 20, 100, 40, 20),
                    PlayerSeasonLog(2024, "PRO", 20, 100, 40, 20),
                    PlayerSeasonLog(2025, "PRO", 20, 100, 40, 20)
                )
            }
            p.copy(seasonLogs = logs)
        }
        val state = base.copy(players = seasonedPlayers)
        val rookieIds = state.players.filter { it.seasonLogs.size <= 1 }.map { it.id }.toSet()
        val pickCities = listOf("Austin", "Las Vegas", "Montreal")

        val expanded = MergerAndExpansionEngine.executeMultiTeamExpansionDraft(
            state = state,
            selectedCities = pickCities,
            protectionLimit = 7,
            maxLossesPerTeam = 2,
            expansionLotteryBan = true,
            rng = Random(64)
        )
        assertEquals(state.teams.size + 3, expanded.teams.size)
        val newTeamIds = expanded.teams.takeLast(3).map { it.id }.toSet()
        // Rookies must never have been drafted away
        assertTrue(expanded.players.filter { it.id in rookieIds }.none { it.teamId in newTeamIds })
        assertEquals(7, expanded.expansionDraftConfig.protectionLimit)
        assertEquals(2, expanded.expansionDraftConfig.maxLossesPerTeam)
        // Every expansion team gets players covering sport positions
        val sportPos = SportsConfig.sports.getValue("basketball").positions.toSet()
        expanded.teams.filter { it.city in pickCities }.forEach { nt ->
            val teamPos = expanded.players.filter { it.teamId == nt.id }.map { it.position }.toSet()
            assertTrue("Expected ${nt.city} to cover sport positions", teamPos.containsAll(sportPos))
        }
    }
}

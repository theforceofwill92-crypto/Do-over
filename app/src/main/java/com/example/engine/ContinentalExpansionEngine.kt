package com.example.engine

import com.example.data.WorldMarkets
import com.example.model.Division
import com.example.model.LeagueState
import com.example.model.NewsItem
import com.example.model.Team
import kotlin.math.roundToInt

/**
 * Handles Phased Continental Territory Unlocks (USA -> NorthAmerica -> individual
 * overseas continents), coastal North American temporary division placement for new
 * overseas clubs, and Manual Overseas Conference Creation (setting worldChampionshipActive = true).
 */
object ContinentalExpansionEngine {

    /**
     * Unlocks the next territory in deliberate stages:
     * - Stage 2 ('NorthAmerica' — Canada & Mexico): requires teams.size >= 10, costs -$15M, +8 bigMarketApproval.
     * - Stage 3 ('Europe' | 'SouthAmerica' | 'AsiaOceania'): costs -$25M each.
     */
    fun unlockTerritory(state: LeagueState, region: String): LeagueState {
        val currentRegions = state.alignment.unlockedRegions.ifEmpty { listOf("USA") }
        if (!WorldMarkets.canUnlockRegion(region, state)) return state

        val cost = WorldMarkets.unlockCostFor(region)
        val bigMarketBonus = if (region == "NorthAmerica") 8 else 0
        val nextCash = ((state.leagueCash - cost) * 10.0).roundToInt() / 10.0
        val nextRegions = (currentRegions + region).distinct()
        val label = WorldMarkets.continentLabel(region)

        val news = NewsTickerHelper.prepend(
            state.newsTicker,
            NewsItem(
                id = "n_unlock_${state.year}_${state.week}_$region",
                year = state.year,
                week = state.week,
                category = "general",
                headline = "TERRITORY CHARTER: $label unlocked for expansion (-$${cost.toInt()}M${if (bigMarketBonus > 0) ", +$bigMarketBonus Big Mkt" else ""})!"
            )
        )

        val updated = state.copy(
            leagueCash = nextCash,
            bigMarketApproval = (state.bigMarketApproval + bigMarketBonus).coerceIn(0, 100),
            tvHype = (state.tvHype + if (region == "NorthAmerica") 3 else 5).coerceIn(0, 100),
            alignment = state.alignment.copy(unlockedRegions = nextRegions),
            newsTicker = news
        )
        return EndgameEngine.logDynastyMilestone(
            updated,
            "${state.year}: Unlocked $label expansion territory (-$${cost.toInt()}M)."
        )
    }

    /**
     * Keeps newly added overseas teams in coastal North American divisions (East for Europe/SouthAmerica,
     * West for AsiaOceania) until the commissioner manually creates a dedicated overseas conference.
     */
    fun attachOverseasToCoastalDivisions(state: LeagueState): LeagueState {
        val divisions = state.alignment.divisions
        val conferences = state.alignment.conferences.ifEmpty { listOf("National", "American") }
        if (divisions.isEmpty()) return AlignmentEngine.autoRealign(state)

        // Locate coastal NA divisions (or fall back to first/last division)
        val eastDiv = divisions.find {
            it.continentBloc == "NorthAmerica" &&
                (it.name.contains("East", ignoreCase = true) || it.name.contains("Atlantic", ignoreCase = true) || it.id.contains("east", ignoreCase = true))
        } ?: divisions.first()

        val westDiv = divisions.find {
            it.continentBloc == "NorthAmerica" &&
                (it.name.contains("West", ignoreCase = true) || it.name.contains("Pacific", ignoreCase = true) || it.id.contains("west", ignoreCase = true))
        } ?: divisions.last()

        val dedicatedConfByBloc = WorldMarkets.OVERSEAS_CONTINENTS.associateWith { bloc ->
            conferences.find { c ->
                c.equals(conferenceNameFor(bloc), ignoreCase = true) ||
                    divisions.any { d -> d.conferenceId == c && d.continentBloc == bloc }
            }
        }

        val updatedTeams = state.teams.map { t ->
            if (t.continentBloc == "NorthAmerica") {
                val hasValidDiv = divisions.any { it.id == t.divisionId }
                if (hasValidDiv) t else {
                    val target = if (t.timeZoneBelt in listOf("UTC-5", "UTC-4", "UTC-6")) eastDiv else westDiv
                    t.copy(conferenceId = target.conferenceId, divisionId = target.id)
                }
            } else {
                val existingDedicated = dedicatedConfByBloc[t.continentBloc]
                if (existingDedicated != null) {
                    val d = divisions.firstOrNull { it.conferenceId == existingDedicated } ?: eastDiv
                    t.copy(conferenceId = existingDedicated, divisionId = d.id)
                } else {
                    val alreadyAssigned = divisions.find { it.id == t.divisionId }
                    if (alreadyAssigned != null) t else {
                        val coastal = if (t.continentBloc == "AsiaOceania") westDiv else eastDiv
                        t.copy(conferenceId = coastal.conferenceId, divisionId = coastal.id)
                    }
                }
            }
        }

        val unseparatedOverseas = updatedTeams.count { t ->
            t.continentBloc != "NorthAmerica" && dedicatedConfByBloc[t.continentBloc] == null
        }
        val warning = if (unseparatedOverseas > 0) {
            "$unseparatedOverseas overseas club(s) placed in coastal NA divisions. Create a dedicated Conference in Alignment when ready."
        } else null

        return state.copy(
            teams = updatedTeams,
            alignment = state.alignment.copy(travelWarning = warning)
        )
    }

    fun conferenceNameFor(continentBloc: String): String = when (continentBloc) {
        "Europe" -> "Europe"
        "SouthAmerica" -> "South America"
        "AsiaOceania" -> "Asia-Oceania"
        else -> continentBloc
    }

    /**
     * Returns overseas continentBlocs that have 2+ teams and do not yet have their own
     * dedicated conference.
     */
    fun eligibleOverseasBlocs(
        conferences: List<String>,
        divisions: List<Division>,
        teams: List<Team>
    ): List<String> = WorldMarkets.OVERSEAS_CONTINENTS.filter { bloc ->
        val count = teams.count { it.continentBloc == bloc }
        val confName = conferenceNameFor(bloc)
        val alreadyHasConf = conferences.any { it.equals(confName, ignoreCase = true) } ||
            divisions.any { it.continentBloc == bloc && it.conferenceId != "National" && it.conferenceId != "American" && it.conferenceId != "North America" }
        count >= 2 && !alreadyHasConf
    }

    data class ConferenceCreationResult(
        val conferences: List<String>,
        val divisions: List<Division>,
        val teams: List<Team>,
        val createdConferenceName: String
    )

    /** Pure helper usable both live inside DivisionEditorModal and via ViewModel/Engine. */
    fun buildOverseasConferenceUpdate(
        conferences: List<String>,
        divisions: List<Division>,
        teams: List<Team>,
        continentBloc: String
    ): ConferenceCreationResult {
        val confName = conferenceNameFor(continentBloc)
        val nextConfs = if (conferences.any { it.equals(confName, ignoreCase = true) }) {
            conferences
        } else {
            conferences + confName
        }

        val slug = continentBloc.lowercase()
        val divA = Division("div_${slug}_a", "$confName North/West", confName, continentBloc)
        val divB = Division("div_${slug}_b", "$confName South/East", confName, continentBloc)
        val nextDivs = divisions.filterNot { it.id == divA.id || it.id == divB.id } + listOf(divA, divB)

        val blocTeams = teams.filter { it.continentBloc == continentBloc }
        val assignedIds = blocTeams.mapIndexed { idx, t ->
            t.id to if (idx % 2 == 0) divA.id else divB.id
        }.toMap()

        val nextTeams = teams.map { t ->
            val newDiv = assignedIds[t.id]
            if (newDiv != null) t.copy(conferenceId = confName, divisionId = newDiv) else t
        }
        return ConferenceCreationResult(nextConfs, nextDivs, nextTeams, confName)
    }

    /** Creates a dedicated overseas conference, moves its teams in, and enables worldChampionshipActive. */
    fun createOverseasConference(state: LeagueState, continentBloc: String): LeagueState {
        val count = state.teams.count { it.continentBloc == continentBloc }
        if (count < 2) return state

        val built = buildOverseasConferenceUpdate(
            conferences = state.alignment.conferences,
            divisions = state.alignment.divisions,
            teams = state.teams,
            continentBloc = continentBloc
        )
        val confRules = built.conferences.associateWith { state.alignment.conferenceRules[it].orEmpty() }
        val remainingEligible = eligibleOverseasBlocs(built.conferences, built.divisions, built.teams)
        val nextWarning = if (remainingEligible.isEmpty()) null else state.alignment.travelWarning

        val news = NewsTickerHelper.prepend(
            state.newsTicker,
            NewsItem(
                id = "n_ovconf_${state.year}_${state.week}_$continentBloc",
                year = state.year,
                week = state.week,
                category = "general",
                headline = "WORLD CHAMPIONSHIP ERA: ${built.createdConferenceName} Conference launched ($count clubs)! Regional Playoffs -> World Finals active."
            )
        )

        val next = state.copy(
            teams = built.teams,
            alignment = state.alignment.copy(
                conferences = built.conferences,
                divisions = built.divisions,
                conferenceRules = confRules,
                worldChampionshipActive = true,
                travelWarning = nextWarning
            ),
            tvHype = (state.tvHype + 6).coerceIn(0, 100),
            newsTicker = news
        )
        return EndgameEngine.logDynastyMilestone(
            next,
            "${state.year}: Launched ${built.createdConferenceName} Conference ($count teams) & activated World Championship Finals."
        )
    }
}

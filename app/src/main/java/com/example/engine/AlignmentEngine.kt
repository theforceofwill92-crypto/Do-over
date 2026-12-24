package com.example.engine

import com.example.model.*

object AlignmentEngine {

    /**
     * 2-Tier Geography & Auto-Realignment:
     * 1. Keeps all 'NorthAmerica' (USA, Canada, Mexico) teams together in domestic time-zone divisions.
     * 2. Reserves Overseas Conference(s) strictly for continentBloc != 'NorthAmerica'.
     * 3. If fewer than 4 overseas teams exist, attaches them to coastal NorthAmerica divisions and sets a travel warning.
     * 4. Always places dual-franchise same-city teams into opposite conferences.
     */
    fun autoRealign(state: LeagueState, isGlobalStart: Boolean = false): LeagueState {
        val naTeams = state.teams.filter { it.continentBloc == "NorthAmerica" }
        val overseasTeams = state.teams.filter { it.continentBloc != "NorthAmerica" }

        val hasOverseasConf = overseasTeams.size >= 4
        val hasDualCityInNa = naTeams.groupBy { it.city.trim().lowercase() }.any { it.value.size > 1 }

        val conferences: List<String>
        val divisions = mutableListOf<Division>()
        val updatedTeamsMap = mutableMapOf<String, Team>()
        var travelWarning: String? = null

        if (hasOverseasConf) {
            if (isGlobalStart && !hasDualCityInNa) {
                conferences = listOf("North America", "Overseas")
                divisions += Division("div_na_east", "North America East", "North America", "NorthAmerica")
                divisions += Division("div_na_west", "North America Central/West", "North America", "NorthAmerica")
                divisions += Division("div_ov_eu", "Overseas Europe & Atlantic", "Overseas", "Europe")
                divisions += Division("div_ov_ap", "Overseas Asia-Oceania & South", "Overseas", "AsiaOceania")

                naTeams.forEach { t ->
                    val divId = if (t.timeZoneBelt in listOf("UTC-5", "UTC-4")) "div_na_east" else "div_na_west"
                    updatedTeamsMap[t.id] = t.copy(conferenceId = "North America", divisionId = divId)
                }
            } else {
                // Two domestic NA conferences + Overseas conference so dual-city NA teams sit in opposite conferences
                conferences = listOf("National", "American", "Overseas")
                divisions += Division("div_nat_east", "National East (UTC-5)", "National", "NorthAmerica")
                divisions += Division("div_nat_west", "National West (UTC-7/-8)", "National", "NorthAmerica")
                divisions += Division("div_ame_cent", "American Central (UTC-6)", "American", "NorthAmerica")
                divisions += Division("div_ame_coast", "American Coastal", "American", "NorthAmerica")
                divisions += Division("div_ov_eu", "Overseas Europe & Atlantic", "Overseas", "Europe")
                divisions += Division("div_ov_ap", "Overseas Asia-Oceania & South", "Overseas", "AsiaOceania")

                assignNorthAmericaWithDualCitySplit(
                    naTeams = naTeams,
                    confA = "National",
                    confB = "American",
                    eastDivA = "div_nat_east",
                    westDivA = "div_nat_west",
                    centralDivB = "div_ame_cent",
                    coastalDivB = "div_ame_coast",
                    out = updatedTeamsMap
                )
            }

            // Assign overseas teams strictly to Overseas conference
            overseasTeams.forEach { t ->
                val divId = if (t.continentBloc == "Europe" || t.continentBloc == "SouthAmerica") {
                    "div_ov_eu"
                } else {
                    "div_ov_ap"
                }
                updatedTeamsMap[t.id] = t.copy(conferenceId = "Overseas", divisionId = divId)
            }

            // If dual-franchise same-city exists inside Overseas, split between available conferences if needed
            val overseasDuals = overseasTeams.groupBy { it.city.trim().lowercase() }.filter { it.value.size > 1 }
            if (overseasDuals.isNotEmpty() && conferences.size >= 2) {
                overseasDuals.values.forEach { cityGroup ->
                    cityGroup.drop(1).forEachIndexed { i, dupTeam ->
                        val altConf = conferences.first { it != "Overseas" }
                        val altDiv = divisions.first { it.conferenceId == altConf }.id
                        updatedTeamsMap[dupTeam.id] = dupTeam.copy(conferenceId = altConf, divisionId = altDiv)
                    }
                }
            }
        } else {
            // < 4 overseas teams: Keep NA conferences only, attach overseas teams to coastal NA divisions with warning
            conferences = listOf("National", "American")
            val isCompactDomestic = state.teams.size <= 10
            if (isCompactDomestic) {
                divisions += Division("div_nat_all", "National Division", "National", "NorthAmerica")
                divisions += Division("div_ame_all", "American Division", "American", "NorthAmerica")
                assignNorthAmericaWithDualCitySplit(
                    naTeams = naTeams,
                    confA = "National",
                    confB = "American",
                    eastDivA = "div_nat_all",
                    westDivA = "div_nat_all",
                    centralDivB = "div_ame_all",
                    coastalDivB = "div_ame_all",
                    out = updatedTeamsMap
                )
            } else {
                divisions += Division("div_nat_east", "National East Coastal (UTC-5)", "National", "NorthAmerica")
                divisions += Division("div_nat_west", "National West Coastal (UTC-8)", "National", "NorthAmerica")
                divisions += Division("div_ame_east", "American Central/East (UTC-5/-6)", "American", "NorthAmerica")
                divisions += Division("div_ame_west", "American Pacific/West (UTC-7/-8)", "American", "NorthAmerica")
                assignNorthAmericaWithDualCitySplit(
                    naTeams = naTeams,
                    confA = "National",
                    confB = "American",
                    eastDivA = "div_nat_east",
                    westDivA = "div_nat_west",
                    centralDivB = "div_ame_east",
                    coastalDivB = "div_ame_west",
                    out = updatedTeamsMap
                )
            }

            if (overseasTeams.isNotEmpty()) {
                overseasTeams.forEachIndexed { idx, t ->
                    val isAtlanticSide = t.continentBloc == "Europe" || t.continentBloc == "SouthAmerica"
                    val conf = if (idx % 2 == 0) "National" else "American"
                    val divId = if (isCompactDomestic) {
                        if (conf == "National") "div_nat_all" else "div_ame_all"
                    } else {
                        when {
                            conf == "National" && isAtlanticSide -> "div_nat_east"
                            conf == "National" -> "div_nat_west"
                            isAtlanticSide -> "div_ame_east"
                            else -> "div_ame_west"
                        }
                    }
                    updatedTeamsMap[t.id] = t.copy(conferenceId = conf, divisionId = divId)
                }
                travelWarning = "Travel Alert: ${overseasTeams.size} overseas club(s) temporarily attached to coastal NorthAmerica divisions (<4 overseas minimum for Overseas Conference)."
            }
        }

        // Enforce dual-franchise same-city opposite conference guarantee across the entire league
        val finalTeams = enforceSameCityOppositeConferences(
            teams = state.teams.map { updatedTeamsMap[it.id] ?: it },
            conferences = conferences,
            divisions = divisions
        )

        val news = if (travelWarning != null) {
            listOf(NewsItem("n_align_${System.currentTimeMillis()}", state.year, state.week, "BUSINESS", travelWarning)) + state.newsTicker
        } else {
            listOf(NewsItem("n_align_${System.currentTimeMillis()}", state.year, state.week, "BUSINESS", "Auto-Realignment complete: ${conferences.joinToString(" / ")} (${divisions.size} divisions).")) + state.newsTicker
        }

        val confRules = conferences.associateWith { state.alignment.conferenceRules[it].orEmpty() }
        return state.copy(
            teams = finalTeams,
            alignment = state.alignment.copy(
                conferences = conferences,
                divisions = divisions,
                conferenceRules = confRules,
                travelWarning = travelWarning
            ),
            newsTicker = news.take(40)
        )
    }

    private fun assignNorthAmericaWithDualCitySplit(
        naTeams: List<Team>,
        confA: String,
        confB: String,
        eastDivA: String,
        westDivA: String,
        centralDivB: String,
        coastalDivB: String,
        out: MutableMap<String, Team>
    ) {
        val seenCitiesInA = mutableSetOf<String>()
        naTeams.forEachIndexed { idx, t ->
            val cityKey = t.city.trim().lowercase()
            val forceB = cityKey in seenCitiesInA
            val putInA = if (forceB) false else (idx % 2 == 0)
            if (putInA) seenCitiesInA.add(cityKey)

            val isEastern = t.timeZoneBelt in listOf("UTC-5", "UTC-4")
            val isCentral = t.timeZoneBelt == "UTC-6"
            if (putInA) {
                val divId = if (isEastern || isCentral) eastDivA else westDivA
                out[t.id] = t.copy(conferenceId = confA, divisionId = divId)
            } else {
                val divId = if (isEastern || isCentral) centralDivB else coastalDivB
                out[t.id] = t.copy(conferenceId = confB, divisionId = divId)
            }
        }
    }

    private fun enforceSameCityOppositeConferences(
        teams: List<Team>,
        conferences: List<String>,
        divisions: List<Division>
    ): List<Team> {
        if (conferences.size < 2) return teams
        val mutable = teams.toMutableList()
        val byCity = mutable.withIndex().groupBy { it.value.city.trim().lowercase() }
        byCity.values.filter { it.size > 1 }.forEach { group ->
            val firstConf = group[0].value.conferenceId
            // Pick opposite domestic conference if NA, else any opposite conference
            val oppositeCandidates = if (group[0].value.continentBloc == "NorthAmerica") {
                conferences.filter { it != firstConf && it != "Overseas" }.ifEmpty { conferences.filter { it != firstConf } }
            } else {
                conferences.filter { it != firstConf }
            }
            val oppConf = oppositeCandidates.firstOrNull() ?: return@forEach
            val oppDiv = divisions.firstOrNull { it.conferenceId == oppConf }?.id ?: group[0].value.divisionId
            val isSeparateRival = group.any { it.value.stadiumStatus == "Separate_Rival" }
            group.drop(1).forEach { indexed ->
                val cur = indexed.value
                val updatedConf = if (cur.conferenceId == firstConf) oppConf else cur.conferenceId
                val updatedDiv = if (cur.conferenceId == firstConf) oppDiv else cur.divisionId
                mutable[indexed.index] = cur.copy(
                    conferenceId = updatedConf,
                    divisionId = updatedDiv,
                    sharedStadiumWithTeamId = if (isSeparateRival) null else group[0].value.id,
                    stadiumStatus = if (isSeparateRival) "Separate_Rival" else "Shared"
                )
            }
            val first = mutable[group[0].index]
            mutable[group[0].index] = first.copy(
                sharedStadiumWithTeamId = if (isSeparateRival) null else group[1].value.id,
                stadiumStatus = if (isSeparateRival) first.stadiumStatus else "Shared"
            )
        }
        return mutable
    }

    private fun parseUtcOffset(tz: String): Int {
        val cleaned = tz.replace("UTC", "").trim()
        return cleaned.toIntOrNull() ?: -5
    }

    /**
     * Real-time alignment audit checking for:
     * 1. Geographic travel mismatches (mixed continentBloc or >= 4h time-zone spread in a division).
     * 2. Rival breakups (dual-market / same-city clubs unexpectedly sharing a division or separated inconsistently).
     */
    fun evaluateDivisionWarnings(
        conferences: List<String>,
        divisions: List<Division>,
        teams: List<Team>
    ): List<String> {
        val warnings = mutableListOf<String>()
        val teamsByDiv = teams.groupBy { it.divisionId }

        divisions.forEach { div ->
            val members = teamsByDiv[div.id].orEmpty()
            if (members.size >= 2) {
                val blocs = members.map { it.continentBloc }.distinct()
                if (blocs.size > 1) {
                    warnings += "Travel Mismatch in ${div.name}: mixes ${blocs.joinToString(" + ")}."
                }
                val offsets = members.map { parseUtcOffset(it.timeZoneBelt) }
                val spread = (offsets.maxOrNull() ?: 0) - (offsets.minOrNull() ?: 0)
                if (spread >= 4) {
                    warnings += "Jet-Lag Alert in ${div.name}: ${spread}hr time-zone spread."
                }
            }
        }

        // Check same-city / dual-market rivals
        teams.groupBy { it.city.trim().lowercase() }
            .filter { it.value.size > 1 }
            .forEach { (_, pair) ->
                val sameDiv = pair.map { it.divisionId }.distinct().size == 1
                val sameConf = pair.map { it.conferenceId }.distinct().size == 1
                if (sameDiv) {
                    warnings += "Rival Warning: ${pair[0].city} franchises share a division (cross-conference split recommended)."
                } else if (sameConf) {
                    warnings += "Rival Breakup Alert: ${pair[0].city} co-market clubs sit in the same conference (${pair[0].conferenceId})."
                }
            }

        // Check empty conferences or divisions
        conferences.forEach { conf ->
            val confDivs = divisions.filter { it.conferenceId == conf }
            if (confDivs.isEmpty()) {
                warnings += "Structure Warning: Conference '$conf' has no divisions."
            }
        }
        return warnings
    }
}

package com.example.data

import com.example.data.CrisisBatchACommercial.encodeCtx
import com.example.data.CrisisBatchACommercial.parseCtx
import com.example.model.ActiveCrisis
import com.example.model.CrisisOption
import com.example.model.LeagueState
import kotlin.random.Random

object CrisisBatchACompetition {

    fun buildStadiumDivorce(act: Int, state: LeagueState, ctxRaw: String): ActiveCrisis {
        val parsedPrev = parseCtx(ctxRaw)
        val tenant = parsedPrev["teamId"]?.let { tid -> state.teams.find { it.id == tid } }
            ?: state.teams.firstOrNull { t -> state.teams.count { it.city.equals(t.city, ignoreCase = true) } > 1 || t.stadiumStatus == "Shared" }
            ?: state.teams.filter { it.marketTier == "big" }.firstOrNull()
            ?: state.teams.firstOrNull()
        val coTenant = state.teams.firstOrNull { it.id != tenant?.id && it.city.equals(tenant?.city, ignoreCase = true) }
            ?: state.teams.firstOrNull { it.id != tenant?.id }
        val ctx = ctxRaw.ifBlank {
            encodeCtx(
                mapOf(
                    "teamId" to (tenant?.id ?: ""),
                    "city" to (tenant?.city ?: "Metro"),
                    "tenantName" to (tenant?.name ?: "Metros"),
                    "rivalName" to (coTenant?.name ?: "Monarchs")
                )
            )
        }
        val parsed = parseCtx(ctx)
        val city = parsed["city"] ?: tenant?.city ?: "Metro"
        val tenantName = parsed["tenantName"] ?: tenant?.name ?: "Metros"
        val rivalName = parsed["rivalName"] ?: coTenant?.name ?: "Monarchs"

        return when (act) {
            1 -> ActiveCrisis(
                id = "batcha_divorce_${state.year}_${state.week}_1",
                type = "stadium_divorce",
                eventKey = "stadium_divorce",
                stage = 1,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = tenant?.id,
                title = "CO-TENANT STADIUM DIVORCE",
                headline = "Act I: $city $tenantName owner blasts playing in $rivalName's shadow & demands breakup!",
                description = "Tired of covering up $rivalName championship banners and losing Friday scheduling priority, the $city $tenantName filed a notice to tear up the shared stadium lease. Big-market landlords warn a split could trigger a brutal metro arms race.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "divorce_authorize",
                        label = "Authorize Standalone Arena Exploration",
                        subtitle = "Satisfies $tenantName ownership and fans, worries shared-venue debt holders.",
                        bigMarketDelta = 4,
                        smallMarketDelta = -3,
                        fanDelta = 5,
                        tvHypeDelta = 4,
                        nextAct = 2
                    ),
                    CrisisOption(
                        id = "divorce_enforce_lease",
                        label = "Enforce Shared Co-Tenant Lease",
                        subtitle = "Protects municipal stadium bonds, triggers bitter locker-room & ownership feud.",
                        bigMarketDelta = -8,
                        smallMarketDelta = 6,
                        fanDelta = -4,
                        nextAct = 2
                    )
                )
            )
            2 -> ActiveCrisis(
                id = "batcha_divorce_${state.year}_${state.week}_2",
                type = "stadium_divorce",
                eventKey = "stadium_divorce",
                stage = 2,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = tenant?.id,
                title = "TURF WAR & SUBURBAN THREAT",
                headline = "Act II: $tenantName file turf-war lawsuit and threaten suburban relocation!",
                description = "Lawyers for $city $tenantName unveiled renderings for an out-of-county complex while suing $rivalName over naming-rights lockouts. Three construction models are on your desk.",
                severity = "CRITICAL",
                options = listOf(
                    CrisisOption(
                        id = "divorce_private_mega",
                        label = "Broker Privately Funded Mega-Arena + 2nd Naming Deal (-$12M)",
                        subtitle = "Grants standalone Modern stadium and installs a second Tier-2 Naming Rights deal!",
                        cashDelta = -12.0,
                        bigMarketDelta = 10,
                        fanDelta = 8,
                        sponsorDelta = 8,
                        specialEffect = "batcha_standalone_arena",
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "divorce_suburban_public",
                        label = "Approve Publicly Subsidized Suburban Move (-$6M)",
                        subtitle = "Saves private capital, ignites taxpayer backlash in downtown $city.",
                        cashDelta = -6.0,
                        fanDelta = -10,
                        bigMarketDelta = 6,
                        specialEffect = "batcha_standalone_arena",
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "divorce_5050_parity",
                        label = "Mandate 50/50 Suite & Naming Rights Parity",
                        subtitle = "Forces equal signage, locker rooms, and suite splits inside the shared venue.",
                        smallMarketDelta = 6,
                        bigMarketDelta = -4,
                        fanDelta = 3,
                        nextAct = 3
                    )
                )
            )
            else -> ActiveCrisis(
                id = "batcha_divorce_${state.year}_${state.week}_3",
                type = "stadium_divorce",
                eventKey = "stadium_divorce",
                stage = 3,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = tenant?.id,
                title = "THE $city DERBY RESOLUTION",
                headline = "Act III: Capitalize on the $tenantName-$rivalName rivalry or enforce co-tenant peace.",
                description = "With the dust settling on the $city venue showdown, broadcast partners want to market the crosstown hostility while bondholders ask for clear co-tenancy bylaws.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "divorce_derby_hype",
                        label = "Unlock Cross-Town Derby Prime-Time Package (+25 Hype)",
                        subtitle = "Turns bad blood into must-see TV ratings and boosts national broadcast appeal.",
                        tvHypeDelta = 25,
                        fanDelta = 8,
                        sponsorDelta = 6
                    ),
                    CrisisOption(
                        id = "divorce_harmony_bylaws",
                        label = "Codify Co-Tenant Harmony & Lease Bylaws",
                        subtitle = "Stabilizes dual-market franchises and reassures civic stadium authorities.",
                        smallMarketDelta = 8,
                        bigMarketDelta = 8,
                        sponsorDelta = 8
                    )
                )
            )
        }
    }

    fun buildRetaliationPowderKeg(act: Int, state: LeagueState, ctxRaw: String, rng: Random): ActiveCrisis {
        val parsedPrev = parseCtx(ctxRaw)
        val aggressor = parsedPrev["playerId"]?.let { pid -> state.players.find { it.id == pid } }
            ?: state.players.filter { !it.bannedForLife }.randomOrNull(rng)
        val teamA = state.teams.find { it.id == aggressor?.teamId } ?: state.teams.firstOrNull()
        val teamB = state.teams.firstOrNull { it.id != teamA?.id } ?: teamA
        val rematch = parsedPrev["gameId"]?.let { gid -> state.schedule.find { it.id == gid } }
            ?: state.schedule.firstOrNull { !it.played && ((it.homeId == teamA?.id && it.awayId == teamB?.id) || (it.homeId == teamB?.id && it.awayId == teamA?.id)) }
            ?: state.schedule.firstOrNull { !it.played }
        val ctx = ctxRaw.ifBlank {
            encodeCtx(
                mapOf(
                    "playerId" to (aggressor?.id ?: ""),
                    "playerName" to (aggressor?.name ?: "Enforcer"),
                    "teamA" to (teamA?.abbreviation ?: "CLB"),
                    "teamB" to (teamB?.abbreviation ?: "OPP"),
                    "teamId" to (teamA?.id ?: ""),
                    "gameId" to (rematch?.id ?: "")
                )
            )
        }
        val parsed = parseCtx(ctx)
        val playerName = parsed["playerName"] ?: aggressor?.name ?: "Enforcer"
        val abbrA = parsed["teamA"] ?: teamA?.abbreviation ?: "CLB"
        val abbrB = parsed["teamB"] ?: teamB?.abbreviation ?: "OPP"

        return when (act) {
            1 -> ActiveCrisis(
                id = "batcha_retal_${state.year}_${state.week}_1",
                type = "retaliation_powder_keg",
                eventKey = "retaliation_powder_keg",
                stage = 1,
                totalActs = 3,
                contextData = ctx,
                affectedPlayerId = aggressor?.id,
                affectedTeamId = teamA?.id,
                affectedGameId = parsed["gameId"]?.takeIf { it.isNotBlank() },
                title = "RETALIATION POWDER KEG",
                headline = "Act I: Cheap shot by $playerName ($abbrA) injures $abbrB star; rematch looms!",
                description = "A reckless late hit by $playerName knocked $abbrB's top star out of the lineup. Inside the $abbrB locker room, veterans openly vowed 'eye-for-an-eye payback' when the two clubs clash again in the upcoming rematch.",
                severity = "CRITICAL",
                options = listOf(
                    CrisisOption(
                        id = "retal_8_game_ban",
                        label = "Levy 8-Game Ban & Probation (Prevents Act II Escalation)",
                        subtitle = "Removes $playerName before the rematch; cools both benches and skips straight to safety reform!",
                        unionDelta = -6,
                        sponsorDelta = 8,
                        fanDelta = 6,
                        specialEffect = "suspend_player",
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "retal_minor_fine",
                        label = "Issue Minor Fine & Market Rematch TV Hype",
                        subtitle = "Maximizes national hype for the grudge match, leaves powder keg wide open for Act II!",
                        cashDelta = 0.5,
                        tvHypeDelta = 12,
                        fanDelta = 4,
                        sponsorDelta = -4,
                        specialEffect = "flag_rematch_target",
                        nextAct = 2
                    )
                )
            )
            2 -> ActiveCrisis(
                id = "batcha_retal_${state.year}_${state.week}_2",
                type = "retaliation_powder_keg",
                eventKey = "retaliation_powder_keg",
                stage = 2,
                totalActs = 3,
                contextData = ctx,
                affectedPlayerId = aggressor?.id,
                affectedTeamId = teamA?.id,
                affectedGameId = parsed["gameId"]?.takeIf { it.isNotBlank() },
                title = "BLINDSIDE SUCKER PUNCH ON LIVE TV",
                headline = "Act II: Predicable vendetta erupts — blindside sucker punch floors $abbrA star in rematch!",
                description = "Exactly as analysts feared, the grudge rematch turned ugly in the second quarter. A blindside retaliatory cheap shot knocked a star unconscious on national broadcast as medical carts rolled out.",
                severity = "EMERGENCY",
                options = listOf(
                    CrisisOption(
                        id = "retal_indefinite_ban",
                        label = "Indefinite Suspension + $2M Fine on Team",
                        subtitle = "Maximum deterrence; owners swallow fine to stop sponsor walkouts.",
                        cashDelta = 2.0,
                        sponsorDelta = 12,
                        fanDelta = 6,
                        unionDelta = -12,
                        bigMarketDelta = -6,
                        specialEffect = "suspend_player",
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "retal_10_game_ban",
                        label = "Standard 10-Game Suspension",
                        subtitle = "Follows precedent, draws sharp criticism from medical and sponsor groups.",
                        unionDelta = 2,
                        sponsorDelta = -8,
                        fanDelta = -6,
                        specialEffect = "load_manage_player",
                        nextAct = 3
                    )
                )
            )
            else -> ActiveCrisis(
                id = "batcha_retal_${state.year}_${state.week}_3",
                type = "retaliation_powder_keg",
                eventKey = "retaliation_powder_keg",
                stage = 3,
                totalActs = 3,
                contextData = ctx,
                affectedPlayerId = aggressor?.id,
                affectedTeamId = teamA?.id,
                title = "PLAYER SAFETY CHARTER",
                headline = "Act III: Establish permanent anti-retaliation enforcement.",
                description = "Following the powder-keg fallout, the Competition Committee asks you to install a permanent safety mechanism across all franchises.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "retal_zero_tolerance",
                        label = "Pass Zero-Tolerance Punch Ejection Bylaws",
                        subtitle = "Enacts player safety rules automatically; boosts sponsor confidence.",
                        sponsorDelta = 10,
                        fanDelta = 6,
                        unionDelta = -6,
                        specialEffect = "batcha_safety_rule"
                    ),
                    CrisisOption(
                        id = "retal_safety_czar",
                        label = "Fund Former-Player Safety Czar (-$5M)",
                        subtitle = "Hires respected retired legend to arbitrate hits; wins strong Union & fan backing.",
                        cashDelta = -5.0,
                        unionDelta = 12,
                        fanDelta = 8,
                        sponsorDelta = 6,
                        specialEffect = "batcha_safety_rule"
                    )
                )
            )
        }
    }

    fun buildChampionshipRiots(act: Int, state: LeagueState, ctxRaw: String): ActiveCrisis {
        val parsedPrev = parseCtx(ctxRaw)
        val champTeam = parsedPrev["teamId"]?.let { tid -> state.teams.find { it.id == tid } }
            ?: state.championsHistory.firstOrNull()?.let { ch -> state.teams.find { it.id == ch.teamId } }
            ?: state.teams.maxByOrNull { it.wins }
            ?: state.teams.firstOrNull()
        val hostCity = parsedPrev["city"] ?: state.finalsHostCity ?: champTeam?.city ?: "Boston"
        val ctx = ctxRaw.ifBlank {
            encodeCtx(mapOf("teamId" to (champTeam?.id ?: ""), "city" to hostCity, "name" to (champTeam?.name ?: "Champions")))
        }
        val parsed = parseCtx(ctx)
        val city = parsed["city"] ?: hostCity
        val name = parsed["name"] ?: champTeam?.name ?: "Champions"

        return when (act) {
            1 -> ActiveCrisis(
                id = "batcha_riot_${state.year}_${state.week}_1",
                type = "championship_riots",
                eventKey = "championship_riots",
                stage = 1,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = champTeam?.id,
                title = "CHAMPIONSHIP DOWNTOWN RIOTS",
                headline = "Act I: Post-Finals street unrest in $city leaves storefronts smashed and police overwhelmed!",
                description = "Hours after $city $name clinched victory, celebratory crowds outside the arena spilled into downtown riots, flipping patrol cars and forcing local businesses to board up before sunrise.",
                severity = "CRITICAL",
                options = listOf(
                    CrisisOption(
                        id = "riot_civic_relief",
                        label = "Pledge $10M League Civic Relief Fund",
                        subtitle = "Supports local small businesses and shields league reputation.",
                        cashDelta = -10.0,
                        fanDelta = 10,
                        sponsorDelta = 10,
                        bigMarketDelta = -4,
                        nextAct = 2
                    ),
                    CrisisOption(
                        id = "riot_deny_liability",
                        label = "Deny League Liability Outside Arena Gates",
                        subtitle = "Saves cash now, sparks explosive backlash from $city officials and national media.",
                        fanDelta = -12,
                        sponsorDelta = -10,
                        bigMarketDelta = 4,
                        nextAct = 2
                    )
                )
            )
            2 -> ActiveCrisis(
                id = "batcha_riot_${state.year}_${state.week}_2",
                type = "championship_riots",
                eventKey = "championship_riots",
                stage = 2,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = champTeam?.id,
                title = "MAYORAL $15M POLICING ULTIMATUM",
                headline = "Act II: $city Mayor sends $15M policing bill as rival cities boycott hosting Finals!",
                description = "The Mayor of $city hand-delivered a $15M overtime policing invoice and three top neutral-site host cities suspended Championship bidding until security liabilities are resolved.",
                severity = "EMERGENCY",
                options = listOf(
                    CrisisOption(
                        id = "riot_cover_15m",
                        label = "Cover $15M Policing Costs & Reassure Host Cities",
                        subtitle = "Restores calm with civic leaders and keeps future neutral-site Finals bids open.",
                        cashDelta = -15.0,
                        fanDelta = 8,
                        sponsorDelta = 10,
                        smallMarketDelta = 4,
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "riot_blacklist_city",
                        label = "Refuse Invoice & Blacklist $city From Finals for 10 Years",
                        subtitle = "Protects league treasury, infuriates $city fans and creates deep civic resentment.",
                        fanDelta = -10,
                        bigMarketDelta = -8,
                        sponsorDelta = -4,
                        specialEffect = "batcha_blacklist_city",
                        nextAct = 3
                    )
                )
            )
            else -> ActiveCrisis(
                id = "batcha_riot_${state.year}_${state.week}_3",
                type = "championship_riots",
                eventKey = "championship_riots",
                stage = 3,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = champTeam?.id,
                title = "FINALS SECURITY COMPACT",
                headline = "Act III: Set permanent Championship night security standards.",
                description = "Before awarding the next championship site, governors vote on whether the league enforces strict alcohol and crowd mandates or delegates perimeter safety to municipalities.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "riot_crowd_mandate",
                        label = "Enforce Strict Finals Crowd & Alcohol Mandate",
                        subtitle = "Reassures sponsors and host mayors (-12% Finals concessions margin).",
                        sponsorDelta = 10,
                        fanDelta = 4,
                        specialEffect = "batcha_concessions_penalty"
                    ),
                    CrisisOption(
                        id = "riot_municipal_security",
                        label = "Delegate Security to Local Municipal Agreements",
                        subtitle = "No league concessions cut, leaves risk of future civic disputes.",
                        bigMarketDelta = 6,
                        smallMarketDelta = 4,
                        sponsorDelta = -4
                    )
                )
            )
        }
    }
}

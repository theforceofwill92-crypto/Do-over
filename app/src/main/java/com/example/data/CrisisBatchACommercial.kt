package com.example.data

import com.example.model.*
import kotlin.random.Random

object CrisisBatchACommercial {

    private val manipulationModes = listOf(
        "Prop-Bet Manipulation",
        "Point-Shaving",
        "Outright Game-Throwing",
        "Insider Injury/Interpreter Leak"
    )

    fun parseCtx(raw: String): Map<String, String> = raw.split("|")
        .mapNotNull { part ->
            val idx = part.indexOf("=")
            if (idx > 0) part.substring(0, idx) to part.substring(idx + 1) else null
        }.toMap()

    fun encodeCtx(map: Map<String, String>): String =
        map.entries.joinToString("|") { "${it.key}=${it.value}" }

    fun injectGamblingAnomaly(
        state: LeagueState,
        gameId: String?,
        playerId: String?,
        manipulation: String
    ): LeagueState {
        if (gameId == null) return state
        val suspect = state.players.find { it.id == playerId }
        val anomalyNote = when (manipulation) {
            "Prop-Bet Manipulation" -> "ANOMALY LOG: ${suspect?.name ?: "Starter"} pulled after 3 MIN, 0 PTS ('Illness') as 94% of late micro-bets hammered the Under."
            "Point-Shaving" -> "ANOMALY LOG: Suspicious Q4 spread blow — 4 consecutive late turnovers swung the closing -4.5 line in the final 90 seconds."
            "Outright Game-Throwing" -> "ANOMALY LOG: Unexplained late-game tactical collapse; ${suspect?.name ?: "Star"} posted 3 MIN, 0 PTS before bizarre benching while offshore money poured in."
            else -> "ANOMALY LOG: Encrypted interpreter/injury leak 11 minutes before tipoff moved the Vegas total by 6.5 points; ${suspect?.name ?: "Player"} sat with 3 MIN, 0 PTS."
        }
        val updatedSchedule = state.schedule.map { g ->
            if (g.id != gameId) g
            else {
                val box = g.boxScore
                val updatedBox = box?.let { b ->
                    val patchedStats = if (playerId != null) {
                        b.playerStats.map { st ->
                            if (st.playerId == playerId) {
                                st.copy(stat1 = 0, stat2 = 0, stat3 = 0, stat4 = 3, gameGrade = 2.1)
                            } else st
                        }
                    } else b.playerStats
                    val patchedSplits = if (manipulation == "Point-Shaving" && b.periodSplits.isNotEmpty()) {
                        b.periodSplits.dropLast(1) + b.periodSplits.last().copy(
                            label = "${b.periodSplits.last().label}*",
                            homeScore = (b.periodSplits.last().homeScore - 9).coerceAtLeast(0)
                        )
                    } else b.periodSplits
                    b.copy(
                        isScandalTagged = true,
                        scandalAnomalyNote = anomalyNote,
                        playerStats = patchedStats,
                        periodSplits = patchedSplits
                    )
                }
                g.copy(isFlaggedScandal = true, boxScore = updatedBox)
            }
        }
        return state.copy(schedule = updatedSchedule)
    }

    fun buildRsnBankruptcy(act: Int, state: LeagueState, ctxRaw: String): ActiveCrisis {
        val smTeams = state.teams.filter { it.marketTier == "small" }.take(5).ifEmpty { state.teams.take(5) }
        val leadTeam = smTeams.firstOrNull()
        val teamNames = smTeams.joinToString(", ") { it.abbreviation }.ifBlank { "5 Clubs" }
        val ctx = ctxRaw.ifBlank { encodeCtx(mapOf("teamId" to (leadTeam?.id ?: ""), "clubs" to teamNames)) }
        val parsed = parseCtx(ctx)
        val clubsLabel = parsed["clubs"] ?: teamNames
        return when (act) {
            1 -> ActiveCrisis(
                id = "batcha_rsn_${state.year}_${state.week}_1",
                type = "rsn_bankruptcy",
                eventKey = "rsn_bankruptcy",
                stage = 1,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = parsed["teamId"]?.takeIf { it.isNotBlank() },
                title = "RSN BANKRUPTCY: CHECKS BOUNCE",
                headline = "Act I: Regional Sports Network misses rights payment to 5 small-market clubs ($clubsLabel).",
                description = "At 7:15 AM, Diamond-Apex Regional Sports failed to wire $28M in quarterly rights fees to $clubsLabel. Small-market owners are already warning they cannot make Friday's player payroll without an emergency league lifeline, while big-market governors grumble about subsidizing failing regional cable.",
                severity = "CRITICAL",
                options = listOf(
                    CrisisOption(
                        id = "rsn_bridge_loan",
                        label = "Issue $15M League Bridge Loan",
                        subtitle = "Covers small-market payroll immediately; drains league treasury ahead of bankruptcy court.",
                        cashDelta = -15.0,
                        smallMarketDelta = 10,
                        bigMarketDelta = -4,
                        unionDelta = 4,
                        specialEffect = "team_pooled_tv",
                        nextAct = 2
                    ),
                    CrisisOption(
                        id = "rsn_refuse_aid",
                        label = "Refuse Bailout & Enforce Contract",
                        subtitle = "Protects league cash, triggers furious small-market owners and player grievance filings.",
                        smallMarketDelta = -14,
                        bigMarketDelta = 5,
                        unionDelta = -6,
                        fanDelta = -4,
                        nextAct = 2
                    )
                )
            )
            2 -> ActiveCrisis(
                id = "batcha_rsn_${state.year}_${state.week}_2",
                type = "rsn_bankruptcy",
                eventKey = "rsn_bankruptcy",
                stage = 2,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = parsed["teamId"]?.takeIf { it.isNotBlank() },
                title = "CHAPTER 11 BLACKOUT THREAT",
                headline = "Act II: Bankruptcy judge threatens midnight signal shutoff across 5 metro markets!",
                description = "Federal bankruptcy trustees have ordered Diamond-Apex RSN to pull the plug on local feeds tonight unless the league assumes distribution. Millions of loyal fans face dark screens for tomorrow's slate, and national sponsors are demanding immediate reach guarantees.",
                severity = "EMERGENCY",
                options = listOf(
                    CrisisOption(
                        id = "rsn_free_app",
                        label = "Launch Free League DTC Streaming App (-$10M)",
                        subtitle = "Builds direct-to-consumer streaming infrastructure; huge fan win and modernizes distribution.",
                        cashDelta = -10.0,
                        fanDelta = 14,
                        tvHypeDelta = 6,
                        smallMarketDelta = 6,
                        specialEffect = "team_dtc_tv",
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "rsn_tech_bundle",
                        label = "Sell Emergency Tech-Streamer Bundle (+$14M)",
                        subtitle = "Big upfront cash from Silicon Valley streamer, but cord-cut paywall frustrates older fans.",
                        cashDelta = 14.0,
                        fanDelta = -8,
                        tvHypeDelta = 4,
                        sponsorDelta = 6,
                        specialEffect = "team_dtc_tv",
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "rsn_antenna_tv",
                        label = "Partner With Local Over-the-Air Antenna TV (-$3M)",
                        subtitle = "Zero paywall, skyrockets local household ratings and fan goodwill.",
                        cashDelta = -3.0,
                        fanDelta = 10,
                        smallMarketDelta = 8,
                        tvHypeDelta = 8,
                        specialEffect = "team_pooled_tv",
                        nextAct = 3
                    )
                )
            )
            else -> ActiveCrisis(
                id = "batcha_rsn_${state.year}_${state.week}_3",
                type = "rsn_bankruptcy",
                eventKey = "rsn_bankruptcy",
                stage = 3,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = parsed["teamId"]?.takeIf { it.isNotBlank() },
                title = "THE RSN REVENUE RECKONING",
                headline = "Act III: Permanent $22M annual local-TV revenue hole threatens cap math.",
                description = "With the bankruptcy dust settling, the Board of Governors convenes in closed session to close the permanent local broadcast shortfall. Small-market clubs demand big-market metro TV sharing, while big-market owners want to slash the player salary cap instead.",
                severity = "CRITICAL",
                options = listOf(
                    CrisisOption(
                        id = "rsn_rev_share",
                        label = "Force Big-Market Revenue Sharing",
                        subtitle = "Raises league revenue sharing toward 35%; saves Union & Small Markets, angers Big Markets.",
                        smallMarketDelta = 14,
                        bigMarketDelta = -12,
                        unionDelta = 8,
                        fanDelta = 4,
                        specialEffect = "batcha_force_rev_share"
                    ),
                    CrisisOption(
                        id = "rsn_drop_cap",
                        label = "Drop Salary Cap by 8% Next Cycle",
                        subtitle = "Protects owner profit margins across markets, sparks fierce Union strike threats.",
                        bigMarketDelta = 10,
                        smallMarketDelta = 4,
                        unionDelta = -16,
                        fanDelta = -5,
                        specialEffect = "batcha_drop_cap"
                    )
                )
            )
        }
    }

    fun buildSneakerRevolt(act: Int, state: LeagueState, ctxRaw: String, rng: Random): ActiveCrisis {
        val parsedPrev = parseCtx(ctxRaw)
        val star = parsedPrev["playerId"]?.let { pid -> state.players.find { it.id == pid } }
            ?: state.players.filter { !it.bannedForLife }.maxByOrNull { it.rating }
        val apparelName = parsedPrev["apparel"] ?: state.leagueSponsors.apparel?.brandName ?: "Apex Threads"
        val ctx = ctxRaw.ifBlank {
            encodeCtx(mapOf("playerId" to (star?.id ?: ""), "playerName" to (star?.name ?: "MVP Star"), "apparel" to apparelName))
        }
        val starName = parseCtx(ctx)["playerName"] ?: star?.name ?: "MVP Star"
        return when (act) {
            1 -> ActiveCrisis(
                id = "batcha_sneaker_${state.year}_${state.week}_1",
                type = "sneaker_revolt",
                eventKey = "sneaker_revolt",
                stage = 1,
                totalActs = 3,
                contextData = ctx,
                affectedPlayerId = star?.id,
                title = "LIVE TV SNEAKER REVOLT",
                headline = "Act I: $starName tapes over $apparelName logo during prime-time postgame interview!",
                description = "Millions watching the national broadcast saw $starName cover the official $apparelName crest on his warmups with black athletic tape to promote an independent shoe drop. $apparelName's CEO called your personal cell before the broadcast credits finished rolling.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "sneaker_fine_100k",
                        label = "Fine $starName $100K for Uniform Violation",
                        subtitle = "Enforces sponsor exclusivity; minor Union grumble while stars rally online.",
                        cashDelta = 0.1,
                        sponsorDelta = 6,
                        unionDelta = -6,
                        fanDelta = -2,
                        nextAct = 2
                    ),
                    CrisisOption(
                        id = "sneaker_ignore",
                        label = "Issue Warning Only & Downplay Tape",
                        subtitle = "Avoids player confrontation today, leaves $apparelName fuming over breach.",
                        unionDelta = 5,
                        sponsorDelta = -10,
                        tvHypeDelta = 4,
                        nextAct = 2
                    )
                )
            )
            2 -> ActiveCrisis(
                id = "batcha_sneaker_${state.year}_${state.week}_2",
                type = "sneaker_revolt",
                eventKey = "sneaker_revolt",
                stage = 2,
                totalActs = 3,
                contextData = ctx,
                affectedPlayerId = star?.id,
                title = "AMBUSH MARKETING FREEZE",
                headline = "Act II: 3 more stars join ambush revolt; $apparelName freezes $25M payment!",
                description = "Seeing the viral clips, three All-League stars arrived in rival custom footwear and taped-over logos. $apparelName immediately placed $25M in escrow and threatened to terminate the league's apparel pact within 48 hours.",
                severity = "CRITICAL",
                options = listOf(
                    CrisisOption(
                        id = "sneaker_arena_ban",
                        label = "Enforce Strict Arena Gear Ban & Suspensions",
                        subtitle = "Unlocks frozen sponsor cash; triggers Union boycott of media sessions.",
                        sponsorDelta = 12,
                        unionDelta = -14,
                        fanDelta = -4,
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "sneaker_carveout",
                        label = "Negotiate Press-Conference Carve-Out (-$6M)",
                        subtitle = "Players keep custom footwear at podiums while wearing $apparelName on-field.",
                        cashDelta = -6.0,
                        unionDelta = 8,
                        sponsorDelta = 4,
                        fanDelta = 5,
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "sneaker_void_exclusivity",
                        label = "Void Sponsor Apparel Exclusivity",
                        subtitle = "Terminates $apparelName deal permanently; superstars celebrate total freedom.",
                        unionDelta = 14,
                        sponsorDelta = -18,
                        fanDelta = 4,
                        specialEffect = "batcha_void_apparel",
                        nextAct = 3
                    )
                )
            )
            else -> ActiveCrisis(
                id = "batcha_sneaker_${state.year}_${state.week}_3",
                type = "sneaker_revolt",
                eventKey = "sneaker_revolt",
                stage = 3,
                totalActs = 3,
                contextData = ctx,
                affectedPlayerId = star?.id,
                title = "MERCHANDISING & ROYALTY SHOWDOWN",
                headline = "Act III: Rewrite league licensing before next jersey cycle.",
                description = "With locker rooms demanding a cut of signature apparel and sponsors demanding ironclad protections, your final directive will govern player endorsement rights for the next decade.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "sneaker_royalty_pool",
                        label = "Fund $10M Superstar Royalty Pool (+15% Merch)",
                        subtitle = "Boosts merch revenue +15% long-term and turns players into vocal league partners.",
                        cashDelta = -10.0,
                        unionDelta = 12,
                        fanDelta = 6,
                        sponsorDelta = 4,
                        specialEffect = "batcha_enable_merch_boost"
                    ),
                    CrisisOption(
                        id = "sneaker_bylaws",
                        label = "Codify Strict Corporate Gear Bylaws",
                        subtitle = "Locks in corporate exclusivity; sponsors love predictability, Union simmers.",
                        sponsorDelta = 12,
                        bigMarketDelta = 6,
                        unionDelta = -10
                    )
                )
            )
        }
    }
}

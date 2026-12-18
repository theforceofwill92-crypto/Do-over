package com.example.data

import com.example.data.CrisisBatchACommercial.encodeCtx
import com.example.data.CrisisBatchACommercial.parseCtx
import com.example.model.ActiveCrisis
import com.example.model.CrisisOption
import com.example.model.LeagueState

object CrisisBatchBChaos {

    fun injectBoxScoreEventNote(
        state: LeagueState,
        gameId: String?,
        note: String,
        asForfeit: Boolean = false
    ): LeagueState {
        if (gameId == null) return state
        val updatedSchedule = state.schedule.map { g ->
            if (g.id != gameId) g
            else {
                val box = g.boxScore?.let { b ->
                    b.copy(
                        isScandalTagged = true,
                        scandalAnomalyNote = note,
                        homeScore = if (asForfeit) 0 else b.homeScore,
                        awayScore = if (asForfeit && b.awayScore == 0) 1 else b.awayScore,
                        penaltySummary = if (asForfeit) "FORFEIT DECLARED BY COMMISSIONER OFFICE" else b.penaltySummary
                    )
                }
                g.copy(isFlaggedScandal = true, boxScore = box)
            }
        }
        return state.copy(schedule = updatedSchedule)
    }

    fun buildPromotionCatastrophe(act: Int, state: LeagueState, ctxRaw: String): ActiveCrisis {
        val parsedPrev = parseCtx(ctxRaw)
        val game = parsedPrev["gameId"]?.let { gid -> state.schedule.find { it.id == gid } }
            ?: state.schedule.filter { it.played && it.boxScore != null }.lastOrNull()
        val team = state.teams.find { it.id == (parsedPrev["teamId"] ?: game?.homeId) } ?: state.teams.firstOrNull()
        val ctx = ctxRaw.ifBlank {
            encodeCtx(
                mapOf(
                    "teamId" to (team?.id ?: ""),
                    "city" to (team?.city ?: "Metro"),
                    "gameId" to (game?.id ?: "")
                )
            )
        }
        val city = parseCtx(ctx)["city"] ?: team?.city ?: "Metro"
        val gameId = parseCtx(ctx)["gameId"]?.takeIf { it.isNotBlank() }

        return when (act) {
            1 -> ActiveCrisis(
                id = "batchb_promo_${state.year}_${state.week}_1",
                type = "promotion_catastrophe",
                eventKey = "promotion_catastrophe",
                stage = 1,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = team?.id,
                affectedGameId = gameId,
                title = "5-CENT BREW & BONFIRE RIOT",
                headline = "Act I: $city's reckless '5-Cent Brew / Halftime Bonfire Night' sparks chaotic field invasion!",
                description = "A desperate marketing stunt by $city ownership turned into national pandemonium tonight when thousands of overserved fans stormed the playing surface during halftime pyrotechnics. Officials fled to the tunnel with a full quarter left on the clock.",
                severity = "EMERGENCY",
                options = listOf(
                    CrisisOption(
                        id = "promo_forfeit_fine",
                        label = "Declare Official Forfeit Loss & Fine $city Owner $5M",
                        subtitle = "Flags the box score as a formal Forfeit and sends a stern deterrence message.",
                        cashDelta = 5.0,
                        sponsorDelta = 8,
                        fanDelta = -4,
                        bigMarketDelta = -6,
                        smallMarketDelta = -4,
                        specialEffect = "batchb_promo_forfeit",
                        nextAct = 2
                    ),
                    CrisisOption(
                        id = "promo_suspend_reschedule",
                        label = "Suspend Contest & Order Closed-Door Replay (-$3M)",
                        subtitle = "Protects competitive standings integrity; costs league logistics cash.",
                        cashDelta = -3.0,
                        fanDelta = 4,
                        unionDelta = -4,
                        sponsorDelta = 2,
                        nextAct = 2
                    )
                )
            )
            2 -> ActiveCrisis(
                id = "batchb_promo_${state.year}_${state.week}_2",
                type = "promotion_catastrophe",
                eventKey = "promotion_catastrophe",
                stage = 2,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = team?.id,
                affectedGameId = gameId,
                title = "MUNICIPAL LICENSE THREAT",
                headline = "Act II: $city Police & Stadium Authority threaten to padlock venue!",
                description = "Fire marshals revoked $city's event permit after charred turf and 40 arrests made morning front pages. Without an immediate settlement or temporary relocation, $city has nowhere to host next week's slate.",
                severity = "CRITICAL",
                options = listOf(
                    CrisisOption(
                        id = "promo_city_settlement",
                        label = "Pay $8M Municipal Security & Overtime Settlement",
                        subtitle = "Restores stadium permit immediately and placates civic officials.",
                        cashDelta = -8.0,
                        fanDelta = 4,
                        sponsorDelta = 6,
                        smallMarketDelta = 4,
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "promo_neutral_site",
                        label = "Evict $city to Neutral Regional Venue for 3 Weeks",
                        subtitle = "Zero municipal payout, embarrasses local ownership and disrupts ticket holders.",
                        fanDelta = -8,
                        smallMarketDelta = -8,
                        sponsorDelta = 4,
                        nextAct = 3
                    )
                )
            )
            else -> ActiveCrisis(
                id = "batchb_promo_${state.year}_${state.week}_3",
                type = "promotion_catastrophe",
                eventKey = "promotion_catastrophe",
                stage = 3,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = team?.id,
                affectedGameId = gameId,
                title = "PROMOTIONAL & ALCOHOL GUARDRAILS",
                headline = "Act III: Ban reckless stadium stunts or mandate heavy hazard bonding.",
                description = "National beverage and family sponsors demand clear guardrails before next month's holiday promotions hit the calendar.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "promo_ban_discount_booze",
                        label = "Ban Discount-Alcohol Nights & In-Bowl Pyrotechnics",
                        subtitle = "Makes arenas safer for families; trims minor concession upside.",
                        sponsorDelta = 12,
                        fanDelta = 6,
                        specialEffect = "batcha_concessions_penalty"
                    ),
                    CrisisOption(
                        id = "promo_hazard_bond",
                        label = "Require $10M League Promo Approval & Insurance Bond",
                        subtitle = "Lets creative promos survive under strict oversight; adds red tape for owners.",
                        sponsorDelta = 6,
                        bigMarketDelta = 4,
                        smallMarketDelta = -4
                    )
                )
            )
        }
    }

    fun buildFraudulentOwner(act: Int, state: LeagueState, ctxRaw: String): ActiveCrisis {
        val team = parseCtx(ctxRaw)["teamId"]?.let { tid -> state.teams.find { it.id == tid } }
            ?: state.teams.filter { !it.isLeagueOwned }.randomOrNull()
            ?: state.teams.firstOrNull()
        val ctx = ctxRaw.ifBlank {
            encodeCtx(mapOf("teamId" to (team?.id ?: ""), "teamName" to "${team?.city ?: "Metro"} ${team?.name ?: "Club"}"))
        }
        val teamLabel = parseCtx(ctx)["teamName"] ?: "${team?.city ?: "Metro"} ${team?.name ?: "Club"}"
        return when (act) {
            1 -> ActiveCrisis(
                id = "batchb_fraud_${state.year}_${state.week}_1",
                type = "fraudulent_owner",
                eventKey = "fraudulent_owner",
                stage = 1,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = team?.id,
                title = "FRAUDULENT OWNER: BOUNCED WIRES",
                headline = "Act I: $teamLabel owner's wire transfers bounce across player payroll and arena vendors!",
                description = "Federal prosecutors unsealed fraud indictments against the majority owner of $teamLabel after three consecutive payroll wires bounced. Players are refusing to board tomorrow's charter until checks clear.",
                severity = "EMERGENCY",
                options = listOf(
                    CrisisOption(
                        id = "fraud_receivership_takeover",
                        label = "Seize Franchise into League Receivership (-$25M Payroll)",
                        subtitle = "Covers player payroll immediately and strips the fraudulent owner of voting rights.",
                        cashDelta = -25.0,
                        unionDelta = 12,
                        sponsorDelta = 10,
                        fanDelta = 8,
                        specialEffect = "batcha_seize_receivership",
                        nextAct = 2
                    ),
                    CrisisOption(
                        id = "fraud_minority_bridge",
                        label = "Force Emergency Minority-Partner Bridge Loan",
                        subtitle = "Avoids direct league cash drain today; leaves ownership chaos unresolved.",
                        unionDelta = -8,
                        sponsorDelta = -8,
                        bigMarketDelta = -6,
                        nextAct = 2
                    )
                )
            )
            2 -> ActiveCrisis(
                id = "batchb_fraud_${state.year}_${state.week}_2",
                type = "fraudulent_owner",
                eventKey = "fraudulent_owner",
                stage = 2,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = team?.id,
                title = "CREDITORS STORM THE GATES",
                headline = "Act II: Predatory lenders and arena landlords file emergency asset liens against $teamLabel!",
                description = "Offshore creditors claim the disgraced owner pledged team broadcast equity as collateral on dummy loans. Bankruptcy court could freeze $teamLabel's locker room and stadium access before Friday.",
                severity = "CRITICAL",
                options = listOf(
                    CrisisOption(
                        id = "fraud_buyout_blind_trust",
                        label = "Pay $15M Lien Settlement & Activate Blind Trust",
                        subtitle = "Protects franchise stability and clears conflict-of-interest alarms.",
                        cashDelta = -15.0,
                        sponsorDelta = 8,
                        fanDelta = 6,
                        specialEffect = "enable_blind_trust",
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "fraud_distressed_sale",
                        label = "Fast-Track Distressed Ownership Auction (+$20M Fee)",
                        subtitle = "Installs new vetted owner immediately; fire-sale price depresses franchise valuations.",
                        cashDelta = 20.0,
                        bigMarketDelta = -10,
                        smallMarketDelta = -6,
                        specialEffect = "sell_league_team",
                        nextAct = 3
                    )
                )
            )
            else -> ActiveCrisis(
                id = "batchb_fraud_${state.year}_${state.week}_3",
                type = "fraudulent_owner",
                eventKey = "fraudulent_owner",
                stage = 3,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = team?.id,
                title = "OWNERSHIP VETTING & ESCROW REFORM",
                headline = "Act III: Prevent another paper-billionaire fraud from slipping past the Board.",
                description = "Embarrassed governors demand strict vetting guardrails for every future majority buyer and minority partner.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "fraud_50m_escrow",
                        label = "Mandate $50M Liquid Escrow & Forensic CPA Vetting",
                        subtitle = "Bulletproofs league payrolls; slows down splashy leveraged buyouts.",
                        sponsorDelta = 12,
                        unionDelta = 8,
                        smallMarketDelta = 6,
                        bigMarketDelta = -4
                    ),
                    CrisisOption(
                        id = "fraud_light_audit",
                        label = "Require Standard Annual Credit Certifications",
                        subtitle = "Keeps ownership market fluid and attractive to private equity bidders.",
                        bigMarketDelta = 8,
                        sponsorDelta = -4,
                        unionDelta = -4
                    )
                )
            )
        }
    }

    fun buildTinyCollegeArena(act: Int, state: LeagueState, ctxRaw: String): ActiveCrisis {
        val team = parseCtx(ctxRaw)["teamId"]?.let { tid -> state.teams.find { it.id == tid } }
            ?: state.teams.filter { it.stadiumStatus == "Aging" || it.stadiumStatus == "Expansion_Temp" }.randomOrNull()
            ?: state.teams.firstOrNull()
        val ctx = ctxRaw.ifBlank {
            encodeCtx(mapOf("teamId" to (team?.id ?: ""), "city" to (team?.city ?: "Metro"), "teamName" to (team?.name ?: "Club")))
        }
        val city = parseCtx(ctx)["city"] ?: team?.city ?: "Metro"
        val name = parseCtx(ctx)["teamName"] ?: team?.name ?: "Club"
        return when (act) {
            1 -> ActiveCrisis(
                id = "batchb_tiny_${state.year}_${state.week}_1",
                type = "tiny_college_arena",
                eventKey = "tiny_college_arena",
                stage = 1,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = team?.id,
                title = "4,600-SEAT COLLEGE GYM FIASCO",
                headline = "Act I: Lease chaos strands $city $name in 4,600-seat college gym; visiting stars refuse to play!",
                description = "After a municipal lease collapse, $city $name moved into a cramped campus gymnasium with lukewarm showers and zero visiting training tables. Visiting All-Stars posted viral locker-room videos refusing to suit up.",
                severity = "CRITICAL",
                options = listOf(
                    CrisisOption(
                        id = "tiny_modular_upgrade",
                        label = "Rush $4M Modular Locker & Broadcast Lighting Upgrade",
                        subtitle = "Fixes player safety and TV lighting by tipoff; prevents wildcat player sit-out.",
                        cashDelta = -4.0,
                        unionDelta = 8,
                        tvHypeDelta = 4,
                        nextAct = 2
                    ),
                    CrisisOption(
                        id = "tiny_suspend_visitors",
                        label = "Threaten Fines on Visiting Stars Refusing to Suit Up",
                        subtitle = "Protects league schedule authority; ignites massive Union & social-media ridicule.",
                        unionDelta = -12,
                        fanDelta = -8,
                        sponsorDelta = -6,
                        nextAct = 2
                    )
                )
            )
            2 -> ActiveCrisis(
                id = "batchb_tiny_${state.year}_${state.week}_2",
                type = "tiny_college_arena",
                eventKey = "tiny_college_arena",
                stage = 2,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = team?.id,
                title = "NATIONAL TV HUMILIATION",
                headline = "Act II: Broadcast partners mock bush-league camera angles; Union files grievance!",
                description = "High-school-style bleachers and obstructed camera wells are dominating late-night comedy monologues. National TV executives want $city out of the gym immediately.",
                severity = "EMERGENCY",
                options = listOf(
                    CrisisOption(
                        id = "tiny_20m_arena_loan",
                        label = "Issue $20M Arena Bridge Loan to Build Pro Venue",
                        subtitle = "Modernizes $city's stadium rapidly while keeping the club anchored in its home market.",
                        cashDelta = -20.0,
                        fanDelta = 10,
                        smallMarketDelta = 8,
                        tvHypeDelta = 6,
                        specialEffect = "batchb_upgrade_arena_loan",
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "tiny_emergency_relocation",
                        label = "Order Emergency Relocation/Sale to Pro-Ready City (+$12M)",
                        subtitle = "Moves franchise to an open market with a major-league arena; devastates $city locals.",
                        cashDelta = 12.0,
                        fanDelta = -8,
                        bigMarketDelta = 8,
                        sponsorDelta = 6,
                        specialEffect = "batcha_relocate_full",
                        nextAct = 3
                    )
                )
            )
            else -> ActiveCrisis(
                id = "batchb_tiny_${state.year}_${state.week}_3",
                type = "tiny_college_arena",
                eventKey = "tiny_college_arena",
                stage = 3,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = team?.id,
                title = "MINIMUM VENUE STANDARDS CHARTER",
                headline = "Act III: Lock in mandatory capacity & locker-room rules for all clubs.",
                description = "TV networks and players insist no major-league club should ever play inside a sub-5,000-seat gym again.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "tiny_15k_minimum",
                        label = "Enact 15,000-Seat & Broadcast-Grade Venue Minimum",
                        subtitle = "Guarantees major-league optics and medical standards nationwide.",
                        sponsorDelta = 8,
                        unionDelta = 8,
                        tvHypeDelta = 6,
                        smallMarketDelta = -4
                    ),
                    CrisisOption(
                        id = "tiny_hardship_waiver",
                        label = "Allow Temporary Hardship Venue Waivers",
                        subtitle = "Gives struggling small markets breathing room during stadium construction.",
                        smallMarketDelta = 8,
                        unionDelta = -6,
                        tvHypeDelta = -4
                    )
                )
            )
        }
    }
}

package com.example.data

import com.example.data.CrisisBatchACommercial.encodeCtx
import com.example.data.CrisisBatchACommercial.parseCtx
import com.example.model.ActiveCrisis
import com.example.model.CrisisOption
import com.example.model.LeagueState
import kotlin.random.Random

object CrisisBatchATalent {

    fun buildScorchedEarthPodcast(act: Int, state: LeagueState, ctxRaw: String, rng: Random): ActiveCrisis {
        val parsedPrev = parseCtx(ctxRaw)
        val vet = parsedPrev["playerId"]?.let { pid -> state.players.find { it.id == pid } }
            ?: state.players.filter { !it.bannedForLife }.sortedByDescending { it.age * 2 + it.rating }.firstOrNull()
        val team = state.teams.find { it.id == vet?.teamId } ?: state.teams.firstOrNull()
        val ctx = ctxRaw.ifBlank {
            encodeCtx(
                mapOf(
                    "playerId" to (vet?.id ?: ""),
                    "playerName" to (vet?.name ?: "4x MVP Vet"),
                    "teamId" to (team?.id ?: ""),
                    "teamAbbr" to (team?.abbreviation ?: "PRO"),
                    "coach" to (team?.headCoach?.name ?: "Head Coach")
                )
            )
        }
        val parsed = parseCtx(ctx)
        val vetName = parsed["playerName"] ?: vet?.name ?: "4x MVP Vet"
        val abbr = parsed["teamAbbr"] ?: team?.abbreviation ?: "PRO"
        val coach = parsed["coach"] ?: team?.headCoach?.name ?: "Head Coach"

        return when (act) {
            1 -> ActiveCrisis(
                id = "batcha_pod_${state.year}_${state.week}_1",
                type = "scorched_earth_podcast",
                eventKey = "scorched_earth_podcast",
                stage = 1,
                totalActs = 3,
                contextData = ctx,
                affectedPlayerId = vet?.id,
                affectedTeamId = team?.id,
                title = "SCORCHED-EARTH PODCAST",
                headline = "Act I: Aging 4x MVP $vetName blasts $abbr coach $coach on viral mega-podcast!",
                description = "Hours after a leaked memo revealed $abbr planned to bench $vetName, the iconic veteran went on a 2-hour live podcast, calling $coach 'clueless' and accusing the front office of disrespecting legends. The clip already has 18M views.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "pod_fine_250k",
                        label = "Fine $vetName $250K for Conduct Detrimental",
                        subtitle = "Backs coaching authority; veteran fans and Union cry censorship.",
                        cashDelta = 0.2,
                        bigMarketDelta = 4,
                        smallMarketDelta = 4,
                        unionDelta = -8,
                        tvHypeDelta = 6,
                        nextAct = 2
                    ),
                    CrisisOption(
                        id = "pod_investigate_coach",
                        label = "Investigate $coach Over Benching Leak (-$1M)",
                        subtitle = "Reassures aging superstars, infuriates ownership & coaching fraternity.",
                        cashDelta = -1.0,
                        unionDelta = 8,
                        bigMarketDelta = -6,
                        smallMarketDelta = -6,
                        tvHypeDelta = 5,
                        nextAct = 2
                    ),
                    CrisisOption(
                        id = "pod_hands_off",
                        label = "Stay Hands-Off & Enjoy the Ratings Circus",
                        subtitle = "Massive social engagement and TV hype while locker-room discipline erodes.",
                        tvHypeDelta = 10,
                        fanDelta = 3,
                        sponsorDelta = -5,
                        nextAct = 2
                    )
                )
            )
            2 -> ActiveCrisis(
                id = "batcha_pod_${state.year}_${state.week}_2",
                type = "scorched_earth_podcast",
                eventKey = "scorched_earth_podcast",
                stage = 2,
                totalActs = 3,
                contextData = ctx,
                affectedPlayerId = vet?.id,
                affectedTeamId = team?.id,
                title = "TEXTING THE BOOTH MID-GAME",
                headline = "Act II: $abbr bars $vetName from facility & waives him — he texts live TV booth mid-game!",
                description = "Locked out of the training facility and placed on waivers, $vetName started live-texting the broadcast booth during the second quarter with insider play-calls. Your Rival League is already dangling a massive player-ownership contract.",
                severity = "CRITICAL",
                options = listOf(
                    CrisisOption(
                        id = "pod_expedite_waivers",
                        label = "Expedite Waivers (Allows Rival League Poach)",
                        subtitle = "Clears toxic distraction from $abbr locker room, hands Rival League a marquee icon.",
                        tvHypeDelta = 4,
                        unionDelta = 6,
                        fanDelta = -4,
                        specialEffect = "batcha_podcast_rival_poach",
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "pod_gag_order",
                        label = "Issue Emergency Broadcast & Podcast Gag Order",
                        subtitle = "Muzzles booth leaks immediately; Union calls an emergency grievance press conference.",
                        sponsorDelta = 6,
                        unionDelta = -12,
                        tvHypeDelta = -4,
                        nextAct = 3
                    )
                )
            )
            else -> ActiveCrisis(
                id = "batcha_pod_${state.year}_${state.week}_3",
                type = "scorched_earth_podcast",
                eventKey = "scorched_earth_podcast",
                stage = 3,
                totalActs = 3,
                contextData = ctx,
                affectedPlayerId = vet?.id,
                affectedTeamId = team?.id,
                title = "BACKUP CINDERELLA RUN",
                headline = "Act III: $abbr wins blowout behind fiery backup (+12% Cinderella Run buff)!",
                description = "In a stunning twist, $abbr's unheralded backup rallied the locker room to a dominant victory, igniting a 'Backup Cinderella Run' (+12% win surge for 8 weeks). Now owners and the Union square off on player media bylaws.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "pod_anti_disparagement",
                        label = "Pass Anti-Disparagement Podcast Clause",
                        subtitle = "Protects coaches & sponsors from live mic ambushes; activates Cinderella Run buff.",
                        sponsorDelta = 8,
                        bigMarketDelta = 6,
                        unionDelta = -10,
                        fanDelta = 4,
                        specialEffect = "batcha_cinderella_buff"
                    ),
                    CrisisOption(
                        id = "pod_vet_protections",
                        label = "Enact Veteran Facility Access Protections",
                        subtitle = "Bans petty facility lockouts & boosts Union trust; activates Cinderella Run buff.",
                        unionDelta = 12,
                        fanDelta = 6,
                        bigMarketDelta = -4,
                        specialEffect = "batcha_cinderella_buff"
                    )
                )
            )
        }
    }

    fun buildMidnightRelocation(act: Int, state: LeagueState, ctxRaw: String, rng: Random): ActiveCrisis {
        val parsedPrev = parseCtx(ctxRaw)
        val rogueTeam = parsedPrev["teamId"]?.let { tid -> state.teams.find { it.id == tid } }
            ?: state.teams.filter { it.marketTier == "small" || it.stadiumAge >= 18 }.randomOrNull(rng)
            ?: state.teams.firstOrNull()
        val destCity = parsedPrev["destCity"] ?: state.openMarketPool.firstOrNull() ?: "Las Vegas"
        val ctx = ctxRaw.ifBlank {
            encodeCtx(
                mapOf(
                    "teamId" to (rogueTeam?.id ?: ""),
                    "originCity" to (rogueTeam?.city ?: "Cleveland"),
                    "teamName" to (rogueTeam?.name ?: "Guardians"),
                    "destCity" to destCity
                )
            )
        }
        val parsed = parseCtx(ctx)
        val originCity = parsed["originCity"] ?: rogueTeam?.city ?: "Origin City"
        val clubName = parsed["teamName"] ?: rogueTeam?.name ?: "Franchise"
        val targetCity = parsed["destCity"] ?: destCity

        return when (act) {
            1 -> ActiveCrisis(
                id = "batcha_reloc_${state.year}_${state.week}_1",
                type = "midnight_relocation",
                eventKey = "midnight_relocation",
                stage = 1,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = rogueTeam?.id,
                title = "MIDNIGHT RELOCATION CONVOY",
                headline = "Act I: Rogue owner loads 15 moving vans in 2:00 AM blizzard to flee $originCity for $targetCity!",
                description = "Helicopter cameras caught 15 unmarked Mayflower-style vans pulling out of the $originCity $clubName facility under heavy snow at 2:00 AM without Board approval. Thousands of heartbroken fans are protesting outside the empty stadium.",
                severity = "EMERGENCY",
                options = listOf(
                    CrisisOption(
                        id = "reloc_heritage_split",
                        label = "Force Heritage Name & History Split",
                        subtitle = "Team moves to $targetCity, but $originCity retains the $clubName name, colors, and trophy history.",
                        cashDelta = 10.0,
                        fanDelta = 4,
                        smallMarketDelta = -6,
                        bigMarketDelta = 4,
                        specialEffect = "batcha_relocate_heritage",
                        nextAct = 2
                    ),
                    CrisisOption(
                        id = "reloc_approve_25m",
                        label = "Approve Midnight Move for $25M Relocation Fee",
                        subtitle = "Massive treasury windfall, triggers brutal fan outrage in heartland markets.",
                        cashDelta = 25.0,
                        fanDelta = -16,
                        smallMarketDelta = -12,
                        bigMarketDelta = 8,
                        specialEffect = "batcha_relocate_full",
                        nextAct = 2
                    ),
                    CrisisOption(
                        id = "reloc_veto",
                        label = "Emergency Commissioner Veto — Halt Trucks",
                        subtitle = "Orders convoy back to $originCity; rogue owner threatens federal antitrust lawsuit.",
                        fanDelta = 12,
                        smallMarketDelta = 10,
                        bigMarketDelta = -10,
                        nextAct = 2
                    )
                )
            )
            2 -> ActiveCrisis(
                id = "batcha_reloc_${state.year}_${state.week}_2",
                type = "midnight_relocation",
                eventKey = "midnight_relocation",
                stage = 2,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = rogueTeam?.id,
                title = "CONGRESSIONAL ANTITRUST HEARINGS",
                headline = "Act II: Senators haul you before Judiciary Committee as $originCity sues!",
                description = "Lawmakers threaten to strip the league's broadcast antitrust exemption unless $originCity is made whole. Mayors across the country are watching whether small cities are disposable.",
                severity = "CRITICAL",
                options = listOf(
                    CrisisOption(
                        id = "reloc_promise_expansion",
                        label = "Promise $originCity Priority in Next Expansion Draft",
                        subtitle = "Appeases Congress and guarantees $originCity an expansion slot without burning cash.",
                        fanDelta = 10,
                        smallMarketDelta = 8,
                        sponsorDelta = 6,
                        specialEffect = "promise_city:$originCity",
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "reloc_pay_20m",
                        label = "Pay $20M Municipal Stadium Settlement",
                        subtitle = "Kills the city lawsuit cleanly at heavy cost to the league treasury.",
                        cashDelta = -20.0,
                        fanDelta = 6,
                        sponsorDelta = 8,
                        nextAct = 3
                    )
                )
            )
            else -> ActiveCrisis(
                id = "batcha_reloc_${state.year}_${state.week}_3",
                type = "midnight_relocation",
                eventKey = "midnight_relocation",
                stage = 3,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = rogueTeam?.id,
                title = "FRANCHISE MOBILITY CHARTER",
                headline = "Act III: Rewrite league relocation bylaws permanently.",
                description = "To restore stability after the blizzard convoy chaos, owners must choose between strict relocation safeguards or laissez-faire owner mobility.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "reloc_supermajority",
                        label = "Mandate 3/4 Owner Vote & 1-Year Notice",
                        subtitle = "Ends midnight ambushes forever; small markets and fans cheer.",
                        fanDelta = 10,
                        smallMarketDelta = 12,
                        bigMarketDelta = -6,
                        specialEffect = "batcha_supermajority_reloc"
                    ),
                    CrisisOption(
                        id = "reloc_unrestricted",
                        label = "Allow Unrestricted Owner Relocation Rights",
                        subtitle = "Maximizes franchise valuations for billionaires, terrifies loyal fanbases.",
                        bigMarketDelta = 12,
                        smallMarketDelta = -10,
                        fanDelta = -8
                    )
                )
            )
        }
    }

    fun buildLeagueReceivership(act: Int, state: LeagueState, ctxRaw: String, rng: Random): ActiveCrisis {
        val parsedPrev = parseCtx(ctxRaw)
        val target = parsedPrev["teamId"]?.let { tid -> state.teams.find { it.id == tid } }
            ?: state.teams.firstOrNull { it.isLeagueOwned }
            ?: state.teams.minByOrNull { it.wins }
            ?: state.teams.firstOrNull()
        val relocateMarket = parsedPrev["tycoonCity"] ?: state.openMarketPool.firstOrNull() ?: "Austin"
        val ctx = ctxRaw.ifBlank {
            encodeCtx(
                mapOf(
                    "teamId" to (target?.id ?: ""),
                    "city" to (target?.city ?: "Metro"),
                    "name" to (target?.name ?: "Club"),
                    "tycoonCity" to relocateMarket
                )
            )
        }
        val parsed = parseCtx(ctx)
        val city = parsed["city"] ?: target?.city ?: "Metro"
        val name = parsed["name"] ?: target?.name ?: "Club"
        val tycoonCity = parsed["tycoonCity"] ?: relocateMarket

        return when (act) {
            1 -> ActiveCrisis(
                id = "batcha_recv_${state.year}_${state.week}_1",
                type = "league_receivership",
                eventKey = "league_receivership",
                stage = 1,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = target?.id,
                title = "FRANCHISE INSOLVENCY SEIZURE",
                headline = "Act I: Disgraced $city $name owner defaults — league must seize club (-$30M)!",
                description = "Creditors froze the $city $name bank accounts overnight amid an ownership scandal. You must take the team into league receivership (-$30M stabilization), starting a ticking weekly Conflict Meter toward a 1-year Vote of No Confidence unless sold cleanly.",
                severity = "EMERGENCY",
                options = listOf(
                    CrisisOption(
                        id = "recv_seize_team",
                        label = "Seize $city $name Into League Receivership (-$30M)",
                        subtitle = "Sets isLeagueOwned = true, stabilizes payroll, and opens emergency trusteeship.",
                        cashDelta = -30.0,
                        sponsorDelta = 6,
                        unionDelta = 6,
                        smallMarketDelta = -4,
                        bigMarketDelta = -4,
                        specialEffect = "batcha_seize_receivership",
                        nextAct = 2
                    ),
                    CrisisOption(
                        id = "recv_emergency_loan",
                        label = "Seize Club + Tap $12M Credit Line (-$18M Net)",
                        subtitle = "Preserves more league liquidity while absorbing conflict scrutiny from rival GMs.",
                        cashDelta = -18.0,
                        unionDelta = 2,
                        smallMarketDelta = -8,
                        bigMarketDelta = -8,
                        specialEffect = "batcha_seize_receivership",
                        nextAct = 2
                    )
                )
            )
            2 -> ActiveCrisis(
                id = "batcha_recv_${state.year}_${state.week}_2",
                type = "league_receivership",
                eventKey = "league_receivership",
                stage = 2,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = target?.id,
                title = "CONFLICT OF INTEREST WATCH",
                headline = "Act II: Rival GMs accuse League Office of steering $city $name operations!",
                description = "Operating $city $name mid-season has pushed the Conflict Meter into the red zone. A blockbuster trade deadline inquiry and nervous sponsors require immediate interim governance before an owner No-Confidence petition hits the floor.",
                severity = "CRITICAL",
                options = listOf(
                    CrisisOption(
                        id = "recv_blind_trust",
                        label = "Appoint $4M Independent Blind Trust",
                        subtitle = "Resets Conflict Meter to 0 and protects competitive integrity.",
                        cashDelta = -4.0,
                        smallMarketDelta = 8,
                        bigMarketDelta = 8,
                        sponsorDelta = 6,
                        specialEffect = "enable_blind_trust",
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "recv_veto_trade",
                        label = "Veto Blockbuster Trade for 'League Reasons'",
                        subtitle = "Protects $city's resale roster value, sparks massive Union & GM conspiracy backlash.",
                        tvHypeDelta = 8,
                        unionDelta = -10,
                        bigMarketDelta = -8,
                        fanDelta = -6,
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "recv_slash_payroll",
                        label = "Slash Team Payroll Immediately (+$8M Saved)",
                        subtitle = "Stops the financial bleeding, enrages $city fans and the Players Union.",
                        cashDelta = 8.0,
                        fanDelta = -10,
                        unionDelta = -10,
                        smallMarketDelta = 4,
                        nextAct = 3
                    )
                )
            )
            else -> ActiveCrisis(
                id = "batcha_recv_${state.year}_${state.week}_3",
                type = "league_receivership",
                eventKey = "league_receivership",
                stage = 3,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = target?.id,
                title = "3-BUYER FRANCHISE AUCTION",
                headline = "Act III: Three billionaire groups submit sealed bids for $city $name!",
                description = "Final bids have arrived to exit league receivership. Choose who wins the keys to $city $name — balancing net league windfall against market stability and relocation chaos.",
                severity = "CRITICAL",
                options = listOf(
                    CrisisOption(
                        id = "recv_bid_hometown",
                        label = "Local Hometown Hero Group ($280M Sale -> +$45M Net)",
                        subtitle = "Keeps club rooted in $city; huge fan celebration, modest sale fee.",
                        cashDelta = 45.0,
                        fanDelta = 14,
                        smallMarketDelta = 10,
                        sponsorDelta = 6,
                        specialEffect = "sell_league_team"
                    ),
                    CrisisOption(
                        id = "recv_bid_tycoon",
                        label = "Relocation Tycoon ($450M Sale -> +$85M Net, Moves to $tycoonCity)",
                        subtitle = "Record windfall to league treasury, relocates club out of $city immediately.",
                        cashDelta = 85.0,
                        bigMarketDelta = 10,
                        smallMarketDelta = -8,
                        fanDelta = -10,
                        specialEffect = "batcha_auction_relocate"
                    ),
                    CrisisOption(
                        id = "recv_bid_tech",
                        label = "Aggressive Tech Billionaire ($380M Sale -> +$65M Net)",
                        subtitle = "Keeps club in $city, promises futuristic arena & aggressive spending.",
                        cashDelta = 65.0,
                        tvHypeDelta = 10,
                        bigMarketDelta = 6,
                        unionDelta = 6,
                        specialEffect = "sell_league_team"
                    )
                )
            )
        }
    }
}

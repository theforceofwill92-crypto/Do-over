package com.example.model

data class SportMeta(
    val id: String,
    val displayName: String,
    val gamesPerTeam: Int,
    val regularSeasonWeeks: Int,
    val playoffWeeks: Int,
    val positions: List<String>,
    val statHeaders: List<String>, // 4 headers for BoxScore columns
    val periodHeaders: List<String>,
    val overtimeLabel: String,
    val leaderLabel1: String,
    val leaderLabel2: String,
    val leaderLabel3: String,
    val baseScore: Int,
    val scoreSpread: Int,
    val championshipName: String,
    val defaultPlayoffPreset: String,
    val defaultFinalsFormat: String
)

data class EraMeta(
    val id: String,
    val title: String,
    val startYear: Int,
    val subtitle: String,
    val startCash: Double,
    val salaryCap: Double,
    val teamCount: Int,
    val isGlobal: Boolean
)

data class ArchetypeMeta(
    val id: String,
    val title: String,
    val subtitle: String,
    val bonusDescription: String
)

data class RuleMeta(
    val id: String,
    val name: String,
    val description: String,
    val tvHypeMod: Int,
    val unionMod: Int,
    val fanMod: Int,
    val injuryRiskMod: Double
)

object SportsConfig {
    val coachSchemes: List<String> = listOf(
        "Pace & Space",
        "Grind-It-Out",
        "Player Developer",
        "Hardliner"
    )

    fun totalRegularWeeks(sportId: String, byeWeeksPerTeam: Int): Int {
        val meta = sports[sportId] ?: sports.getValue("football")
        return meta.gamesPerTeam + byeWeeksPerTeam.coerceIn(0, 3)
    }

    fun formatBroadcastSlot(slot: String): String = when (slot) {
        "primeTime", "Prime_Flagship" -> "PRIME TIME"
        "streaming", "Global_Stream", "Pacific_Late" -> "STREAMING"
        "regional", "Regional", "National_Cable" -> "REGIONAL"
        else -> slot.replace("_", " ").uppercase()
    }

    val sports: Map<String, SportMeta> = mapOf(
        "football" to SportMeta(
            id = "football",
            displayName = "Gridiron Football",
            gamesPerTeam = 16,
            regularSeasonWeeks = 17,
            playoffWeeks = 4,
            positions = listOf("QB", "RB", "WR", "TE", "LB", "CB"),
            statHeaders = listOf("YDS", "TD", "REC", "TKL"),
            periodHeaders = listOf("Q1", "Q2", "Q3", "Q4"),
            overtimeLabel = "OT",
            leaderLabel1 = "YDS",
            leaderLabel2 = "TD",
            leaderLabel3 = "TKL",
            baseScore = 21,
            scoreSpread = 14,
            championshipName = "Gridiron Bowl",
            defaultPlayoffPreset = "wildcard",
            defaultFinalsFormat = "superBowlNeutral"
        ),
        "basketball" to SportMeta(
            id = "basketball",
            displayName = "Pro Basketball",
            gamesPerTeam = 21,
            regularSeasonWeeks = 22,
            playoffWeeks = 4,
            positions = listOf("PG", "SG", "SF", "PF", "C"),
            statHeaders = listOf("PTS", "REB", "AST", "3PM"),
            periodHeaders = listOf("Q1", "Q2", "Q3", "Q4"),
            overtimeLabel = "OT",
            leaderLabel1 = "PTS",
            leaderLabel2 = "REB",
            leaderLabel3 = "AST",
            baseScore = 108,
            scoreSpread = 18,
            championshipName = "World Finals",
            defaultPlayoffPreset = "expanded_14",
            defaultFinalsFormat = "bestOf7"
        ),
        "baseball" to SportMeta(
            id = "baseball",
            displayName = "Major Baseball",
            gamesPerTeam = 23,
            regularSeasonWeeks = 24,
            playoffWeeks = 4,
            positions = listOf("SP", "RP", "C", "1B", "SS", "OF"),
            statHeaders = listOf("H", "HR", "RBI", "SO"),
            periodHeaders = listOf("1-3", "4-6", "7-9"),
            overtimeLabel = "EXT",
            leaderLabel1 = "H",
            leaderLabel2 = "HR",
            leaderLabel3 = "RBI",
            baseScore = 4,
            scoreSpread = 4,
            championshipName = "Diamond Classic",
            defaultPlayoffPreset = "pennant_only",
            defaultFinalsFormat = "bestOf7"
        ),
        "hockey" to SportMeta(
            id = "hockey",
            displayName = "Pro Ice Hockey",
            gamesPerTeam = 21,
            regularSeasonWeeks = 22,
            playoffWeeks = 4,
            positions = listOf("C", "LW", "RW", "D", "G"),
            statHeaders = listOf("G", "A", "PTS", "SOG"),
            periodHeaders = listOf("P1", "P2", "P3"),
            overtimeLabel = "OT",
            leaderLabel1 = "G",
            leaderLabel2 = "A",
            leaderLabel3 = "PTS",
            baseScore = 3,
            scoreSpread = 3,
            championshipName = "Ice Crown Cup",
            defaultPlayoffPreset = "expanded_14",
            defaultFinalsFormat = "bestOf7"
        ),
        "soccer" to SportMeta(
            id = "soccer",
            displayName = "World Soccer",
            gamesPerTeam = 38,
            regularSeasonWeeks = 38,
            playoffWeeks = 3,
            positions = listOf("GK", "DEF", "MID", "FWD"),
            statHeaders = listOf("G", "A", "SH", "SV", "YC", "RC", "MIN"),
            periodHeaders = listOf("1H", "2H"),
            overtimeLabel = "ET/PK",
            leaderLabel1 = "G",
            leaderLabel2 = "A",
            leaderLabel3 = "SV",
            baseScore = 1,
            scoreSpread = 2,
            championshipName = "Champions Cup",
            defaultPlayoffPreset = "wildcard",
            defaultFinalsFormat = "superBowlNeutral"
        )
    )

    val eras: List<EraMeta> = listOf(
        EraMeta(
            id = "1970s_merger",
            title = "1970s Merger Era",
            startYear = 1976,
            subtitle = "Active Rival League, tape-delay TV, and wild expansion battles.",
            startCash = 30.0,
            salaryCap = 12.0,
            teamCount = 16,
            isGlobal = false
        ),
        EraMeta(
            id = "1990s_boom",
            title = "1990s Cable Boom",
            startYear = 1995,
            subtitle = "RSN megadeals, shoe wars, and soaring big-market payrolls.",
            startCash = 45.0,
            salaryCap = 45.0,
            teamCount = 20,
            isGlobal = false
        ),
        EraMeta(
            id = "modern_streaming",
            title = "Modern Streaming Era",
            startYear = 2026,
            subtitle = "Global streaming exclusives, legalized betting partners, and player empowerment.",
            startCash = 50.0,
            salaryCap = 150.0,
            teamCount = 20,
            isGlobal = false
        ),
        EraMeta(
            id = "global_superleague",
            title = "Global Superleague",
            startYear = 2035,
            subtitle = "North American + Overseas conferences active, multi-currency caps, and jet-lag fatigue.",
            startCash = 80.0,
            salaryCap = 300.0,
            teamCount = 24,
            isGlobal = true
        ),
        EraMeta(
            id = "futuristic_2050",
            title = "2050 Futuristic Apex",
            startYear = 2050,
            subtitle = "AI officiating, holographic global feeds, hyper-caps, and transcontinental franchises.",
            startCash = 120.0,
            salaryCap = 420.0,
            teamCount = 24,
            isGlobal = true
        )
    )

    val archetypes: List<ArchetypeMeta> = listOf(
        ArchetypeMeta(
            id = "mogul",
            title = "Media Mogul",
            subtitle = "Broadcast & Commercial Shark",
            bonusDescription = "+15 Owners, +$20M Cash, +15% TV Deals, -10 Union"
        ),
        ArchetypeMeta(
            id = "diplomat",
            title = "Labor Diplomat",
            subtitle = "Union Whisperer & Peacekeeper",
            bonusDescription = "+15 Union, +10 Fans, -10 Owners"
        ),
        ArchetypeMeta(
            id = "traditionalist",
            title = "Purist Traditionalist",
            subtitle = "Integrity & Heritage Guardian",
            bonusDescription = "+15 Sponsors, +10 Purist Fans"
        )
    )

    val availableRules: List<RuleMeta> = listOf(
        RuleMeta(
            id = "pace_clock",
            name = "20-Second Pace Clock",
            description = "Speeds up games for broadcast windows; boosts TV Hype, mild Union pushback.",
            tvHypeMod = 4,
            unionMod = -2,
            fanMod = 3,
            injuryRiskMod = 1.05
        ),
        RuleMeta(
            id = "automated_officiating",
            name = "Automated Replay & Sensor Tech",
            description = "Eliminates blown calls & scandal risk, expensive to operate.",
            tvHypeMod = 2,
            unionMod = 2,
            fanMod = 4,
            injuryRiskMod = 1.0
        ),
        RuleMeta(
            id = "hard_cap_floor",
            name = "Strict Parity Hard Cap",
            description = "Delights Small Markets, angers Big Market owners and Union.",
            tvHypeMod = 0,
            unionMod = -4,
            fanMod = 2,
            injuryRiskMod = 1.0
        ),
        RuleMeta(
            id = "overtime_shootout",
            name = "Sudden-Death Showcase OT",
            description = "Guaranteed thrilling finishes for Prime Time TV.",
            tvHypeMod = 5,
            unionMod = -1,
            fanMod = 4,
            injuryRiskMod = 1.1
        ),
        RuleMeta(
            id = "player_safety_protocol",
            name = "Enhanced Safety & Load Mgmt",
            description = "Cuts injury rate by 30% and thrills the Union, dips TV ratings slightly.",
            tvHypeMod = -2,
            unionMod = 5,
            fanMod = 1,
            injuryRiskMod = 0.7
        ),
        RuleMeta(
            id = "designated_offense",
            name = "High-Scoring Offense Rules",
            description = "Unleashes record-breaking stats; fans love it, purists grumble.",
            tvHypeMod = 4,
            unionMod = 2,
            fanMod = 3,
            injuryRiskMod = 1.05
        )
    )

    data class PrActionMeta(
        val id: String,
        val title: String,
        val description: String,
        val costMillions: Double,
        val baseFanGain: Int,
        val sponsorGain: Int = 0,
        val unionGain: Int = 0,
        val tvHypeGain: Int = 0,
        val bigMarketDelta: Int = 0
    )

    val prActions: List<PrActionMeta> = listOf(
        PrActionMeta(
            id = "apology_tour",
            title = "Fan Town Hall & Apology Tour",
            description = "Commissioner meets supporters live across flagship markets.",
            costMillions = 4.0,
            baseFanGain = 10,
            sponsorGain = 3
        ),
        PrActionMeta(
            id = "ticket_subsidy",
            title = "50% Ticket & Concession Rollback",
            description = "Subsidizes stadium prices nationwide; big-market owners grumble.",
            costMillions = 8.0,
            baseFanGain = 14,
            bigMarketDelta = -3
        ),
        PrActionMeta(
            id = "youth_clinic",
            title = "Grassroots Youth & Union Showcase",
            description = "Players host free clinics with community & civic partners.",
            costMillions = 3.0,
            baseFanGain = 7,
            sponsorGain = 3,
            unionGain = 4
        ),
        PrActionMeta(
            id = "heritage_night",
            title = "Throwback Heritage & Legend Night",
            description = "Honors league legends on free broadcasts to reignite excitement.",
            costMillions = 5.0,
            baseFanGain = 9,
            tvHypeGain = 5
        ),
        PrActionMeta(
            id = "transparency_report",
            title = "Open Officiating & Integrity Audit",
            description = "Publishes full officiating grades and compliance telemetry.",
            costMillions = 2.0,
            baseFanGain = 6,
            sponsorGain = 7
        )
    )

    val broadcastCatalog: List<BroadcastDeal> = listOf(
        BroadcastDeal("b_flag_1", "flagshipNetwork", "Apex Broadcast Network (Free OTA)", 28.0, 8, 4, 45, fanDelta = 5),
        BroadcastDeal("b_flag_2", "flagshipNetwork", "Titan National Over-The-Air", 38.0, 12, 3, 65, fanDelta = 5),
        BroadcastDeal("b_cable_1", "cablePackage", "Metro Sports Cable (MSC)", 24.0, 5, 4, 40, fanDelta = -2),
        BroadcastDeal("b_cable_2", "cablePackage", "All-Sports Cable Bundle", 34.0, 7, 3, 60, fanDelta = -2),
        BroadcastDeal("b_stream_1", "streamingExclusive", "StreamMax Paywall Exclusive", 42.0, 6, 3, 50, fanDelta = -6),
        BroadcastDeal("b_stream_2", "streamingExclusive", "Pulse+ Global Pay-Per-Stream", 56.0, 10, 3, 70, fanDelta = -6)
    )

    val sponsorCatalog: List<SponsorDeal> = listOf(
        SponsorDeal("s_app_1", "apparel", "Veloce Athletics", 12.0, 40, 1, "standard", null),
        SponsorDeal("s_app_2", "apparel", "Apex Gear Pro", 21.0, 65, 1, "high", "pace_clock"),
        SponsorDeal("s_bev_1", "beverage", "Volt Hydration", 10.0, 40, 1, "standard", null),
        SponsorDeal("s_bev_2", "beverage", "FizzBlast Zero", 18.0, 60, 1, "high", "overtime_shootout"),
        SponsorDeal("s_tech_1", "tech", "CloudCore Analytics", 14.0, 50, 1, "standard", null),
        SponsorDeal("s_tech_2", "tech", "Aether AI Telemetry", 24.0, 70, 1, "high", "automated_officiating"),
        SponsorDeal("s_bet_1", "betting", "OddsKing Sportsbook", 28.0, 45, 3, "standard", null),
        SponsorDeal("s_bet_2", "betting", "CrownBet Global", 40.0, 60, 3, "high", "designated_offense")
    )

    fun insurancePremiumForTier(tier: String, rateHikeYears: Int): Double {
        val base = when (tier) {
            "none" -> 0.0
            "comprehensive" -> 20.0
            else -> 8.0
        }
        return if (rateHikeYears > 0 && base > 0) base * 1.4 else base
    }
}

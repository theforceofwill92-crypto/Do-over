package com.example.model

/**
 * Dynamic league economy state tracking business cycle, inflation-driven cap growth,
 * broadcast ad demand, and luxury tax redistribution pool.
 */
data class EconomyState(
    val cycle: String = "STEADY", // "BOOM" | "STEADY" | "CORD_CUTTING" | "RECESSION"
    val inflationRatePct: Double = 3.2,
    val capGrowthMultiplier: Double = 1.03,
    val tvAdDemandIndex: Int = 100, // 70..130
    val luxuryTaxPoolMillions: Double = 0.0,
    val lastRedistributionYear: Int = 0,
    val lastRedistributionSummary: String = "Luxury tax checks distribute automatically each offseason or on demand."
)

/**
 * Play-by-play moment rendered in the Live Game-Day & Finals Broadcast Modal.
 */
data class PlayByPlayEvent(
    val id: String,
    val periodLabel: String,
    val clockLabel: String,
    val scoringTeamAbbr: String?,
    val headline: String,
    val homeScore: Int,
    val awayScore: Int,
    val isKeyMoment: Boolean = false
)

/**
 * Available coaching candidate for the Coaching Carousel & Hiring Market.
 */
data class CoachCandidate(
    val id: String,
    val name: String,
    val scheme: String,
    val reputation: Int,
    val specialty: String,
    val buyoutMillions: Double,
    val expectedImpact: String
)

/**
 * Low job-security ultimatum triggering an emergency Board of Governors retention vote.
 */
data class RetentionUltimatumState(
    val active: Boolean = false,
    val triggeredYear: Int = 0,
    val resolvedYear: Int = 0,
    val triggerReason: String = "",
    val lastOutcomeSummary: String? = null
)

/**
 * Result summary of an emergency Board of Governors retention vote.
 */
data class RetentionVoteResult(
    val yesVotes: Int,
    val noVotes: Int,
    val totalVotes: Int,
    val survived: Boolean,
    val summary: String
)

/**
 * Franchise all-time summary row for the Franchise History & Dynasty Timeline browser.
 */
data class FranchiseHistoryRow(
    val teamId: String,
    val city: String,
    val name: String,
    val abbreviation: String,
    val primaryColor: Long,
    val secondaryColor: Long,
    val badgeStyle: String,
    val titles: Int,
    val currentRecord: String,
    val retiredJerseyCount: Int,
    val legendName: String,
    val legendSummary: String
)

/**
 * All-time player leaderboard entry spanning active and retired players.
 */
data class AllTimeLeaderRow(
    val playerId: String,
    val playerName: String,
    val teamAbbr: String,
    val position: String,
    val isRetired: Boolean,
    val isHallOfFame: Boolean,
    val primaryStatTotal: Int,
    val championships: Int,
    val mvps: Int,
    val peakRating: Int
)

/**
 * Unified dynasty timeline milestone item combining titles, HOF inductions, and milestones.
 */
data class DynastyTimelineEntry(
    val id: String,
    val year: Int,
    val tag: String, // "TITLE" | "HOF" | "MILESTONE"
    val title: String,
    val subtitle: String
)

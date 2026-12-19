package com.example.model

/**
 * Future draft pick asset owned by a franchise.
 * Protection options: "Unprotected", "Top-3 Protected", "Top-5 Protected", "Lottery Protected".
 */
data class DraftPick(
    val id: String,
    val year: Int,
    val round: Int, // 1 or 2
    val originalTeamId: String,
    val currentOwnerId: String,
    val protection: String = "Unprotected",
    val rolledOverFromYear: Int? = null
)

/**
 * Snapshot of a specific DraftPick attached to a TradeProposal.
 */
data class TradedPickAsset(
    val pickId: String,
    val year: Int,
    val round: Int,
    val originalTeamId: String,
    val originalTeamAbbr: String,
    val protection: String = "Unprotected",
    val recipientTeamId: String,
    val recipientTeamAbbr: String
)

/**
 * Pre-draw odds row for one non-playoff lottery team.
 */
data class LotteryOddsEntry(
    val teamId: String,
    val teamAbbr: String,
    val teamName: String,
    val recordLabel: String,
    val primaryColor: Long,
    val secondaryColor: Long,
    val badgeStyle: String,
    val oddsRank: Int,
    val numberOnePct: Double,
    val topFourPct: Double,
    val expansionBanned: Boolean = false
)

/**
 * Single pick slot revealed during the reverse-order Draft Lottery Live Broadcast.
 */
data class LotteryRevealEntry(
    val pickNumber: Int, // 1..N (revealed in reverse order N down to 1)
    val drawnTeamId: String, // Team whose record/odds slot landed here
    val drawnTeamAbbr: String,
    val drawnTeamName: String,
    val winningTeamId: String, // Final franchise keeping this pick after protection check
    val winningTeamAbbr: String,
    val winningTeamName: String,
    val primaryColor: Long,
    val secondaryColor: Long,
    val badgeStyle: String,
    val pickId: String? = null,
    val isTraded: Boolean = false,
    val protection: String = "Unprotected",
    val protectionTriggered: Boolean = false,
    val rolloverYear: Int? = null,
    val commentary: String = ""
)

/**
 * Complete pre-computed result driving the animated Draft Lottery Broadcast modal.
 */
data class DraftLotteryResult(
    val draftYear: Int,
    val oddsTable: List<LotteryOddsEntry>,
    val reveals: List<LotteryRevealEntry>, // Ordered pick 1..N (UI reveals from last index down to 0)
    val wonderkidProspectId: String? = null,
    val wonderkidName: String? = null,
    val wonderkidPosition: String? = null,
    val wonderkidRating: Int = 0
)

/**
 * Last-minute Owner Interference Call triggered during the final hour of Trade Deadline Day.
 */
data class OwnerInterferenceCall(
    val id: String,
    val ownerName: String,
    val teamId: String,
    val teamAbbr: String,
    val teamCity: String,
    val primaryColor: Long,
    val secondaryColor: Long,
    val badgeStyle: String,
    val headline: String,
    val pitchText: String,
    val rivalTeamAbbr: String,
    val starName: String,
    val resolved: Boolean = false,
    val choiceLabel: String? = null
)

/**
 * Real-time rumor feed item shown inside the Trade Deadline Day broadcast.
 */
data class DeadlineRumorFeedItem(
    val id: String,
    val timestampLabel: String, // e.g., "3:42 LEFT"
    val source: String,
    val text: String,
    val teamAbbr: String,
    val isUrgent: Boolean = false
)

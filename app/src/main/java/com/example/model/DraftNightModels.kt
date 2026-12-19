package com.example.model

/**
 * Single pick slot on the Live Rookie Draft Night Round 1 board.
 */
data class DraftOrderSlot(
    val pickNumber: Int,
    val originalTeamId: String,
    val originalTeamAbbr: String,
    val currentTeamId: String,
    val currentTeamAbbr: String,
    val teamName: String,
    val primaryColor: Long,
    val secondaryColor: Long,
    val isTraded: Boolean = false,
    val protectionTriggered: Boolean = false,
    val tradedNote: String? = null
)

/**
 * Completed pick logged on the Draft Night broadcast ticker.
 */
data class CompletedDraftPick(
    val pickNumber: Int,
    val teamId: String,
    val teamAbbr: String,
    val teamName: String,
    val primaryColor: Long,
    val playerId: String,
    val playerName: String,
    val position: String,
    val rating: Int,
    val isGenerational: Boolean = false,
    val projectedPick: Int = 1,
    val wasTradeUp: Boolean = false,
    val tradeSummary: String? = null
)

/**
 * Live On-the-Clock Trade-Up alert triggered when a Wonderkid or 85+ prospect slides 3+ spots.
 */
data class DraftTradeUpOffer(
    val id: String,
    val pickNumber: Int,
    val slidingProspectId: String,
    val slidingProspectName: String,
    val slidingProspectPos: String,
    val slidingProspectRating: Int,
    val projectedPick: Int,
    val isGenerational: Boolean,
    val currentSlotTeamId: String,
    val currentSlotTeamAbbr: String,
    val tradingUpTeamId: String,
    val tradingUpTeamAbbr: String,
    val tradingUpFromPick: Int,
    val includesVeteranId: String? = null,
    val includesVeteranName: String? = null,
    val includesVeteranPos: String? = null,
    val includesVeteranRating: Int = 0,
    val includesFuturePickId: String? = null,
    val includesFuturePickLabel: String? = null,
    val headline: String,
    val packageSummary: String
)

/**
 * Live state driving the RookieDraftNightModal.
 */
data class RookieDraftNightSession(
    val draftYear: Int,
    val lotteryResult: DraftLotteryResult,
    val draftOrder: List<DraftOrderSlot>,
    val currentPickIndex: Int = 0, // 0..draftOrder.size
    val availableProspects: List<Player>,
    val scoutingReports: Map<String, ScoutingReport>,
    val completedPicks: List<CompletedDraftPick> = emptyList(),
    val draftedPlayers: List<Player> = emptyList(),
    val pendingTradeUp: DraftTradeUpOffer? = null,
    val resolvedOfferKeys: Set<String> = emptySet(),
    val updatedDraftPicks: List<DraftPick> = emptyList(),
    val rosterUpdates: Map<String, String> = emptyMap(), // veteran playerId -> new teamId
    val tradeNews: List<String> = emptyList(),
    val isComplete: Boolean = false
)

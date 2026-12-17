package com.example.model

data class ChampionshipRing(
    val year: Int,
    val teamId: String,
    val teamName: String,
    val teamAbbr: String,
    val primaryColor: Long,
    val secondaryColor: Long,
    val badgeStyle: String,
    val mvpName: String,
    val finalsSummary: String,
    val sport: String
)

data class TradeRumor(
    val id: String,
    val week: Int,
    val playerId: String,
    val playerName: String,
    val position: String,
    val rating: Int,
    val teamId: String,
    val teamAbbr: String,
    val morale: Int,
    val reason: String
)

data class TradeAssetSummary(
    val playerId: String,
    val playerName: String,
    val position: String,
    val rating: Int,
    val salaryMillions: Double
)

data class TradeProposal(
    val id: String,
    val week: Int,
    val buyerTeamId: String,
    val buyerTeamAbbr: String,
    val sellerTeamId: String,
    val sellerTeamAbbr: String,
    val buyerIncomingPlayers: List<TradeAssetSummary>,
    val sellerIncomingPlayers: List<TradeAssetSummary>,
    val draftPicksToSeller: Int,
    val buyerOutgoingSalary: Double,
    val sellerOutgoingSalary: Double,
    val rationale: String,
    val isSuperteamBlockbuster: Boolean,
    val status: String = "PENDING" // "PENDING" | "APPROVED" | "VETOED"
)

data class OffseasonWizardState(
    val active: Boolean = false,
    val currentStep: Int = 1, // 1..10
    val ringMinted: Boolean = false,
    val hofBallotCandidateIds: List<String> = emptyList(),
    val hofInductedIds: List<String> = emptyList(),
    val hofDeferredIds: List<String> = emptyList(),
    val progressionApplied: Boolean = false,
    val progressionNotes: List<String> = emptyList(),
    val coachingChanges: List<String> = emptyList(),
    val expansionDone: Boolean = false,
    val lotteryDone: Boolean = false,
    val draftedWonderkidSummary: String? = null,
    val completedSteps: List<Int> = emptyList()
)

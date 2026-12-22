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
    val status: String = "PENDING", // "PENDING" | "APPROVED" | "VETOED"
    val thirdTeamId: String? = null,
    val thirdTeamAbbr: String? = null,
    val thirdIncomingPlayers: List<TradeAssetSummary> = emptyList(),
    val isThreeTeam: Boolean = false,
    val summaryLines: List<String> = emptyList(),
    val tradedDraftPicks: List<TradedPickAsset> = emptyList()
)

data class OffseasonWizardState(
    val active: Boolean = false,
    val currentStep: Int = 1, // 1..10
    val ringMinted: Boolean = false,
    val hofBallotCandidateIds: List<String> = emptyList(),
    val hofInductedIds: List<String> = emptyList(),
    val hofDeferredIds: List<String> = emptyList(),
    val hofCommitteeDecisions: Map<String, String> = emptyMap(), // playerId -> "ENDORSED" | "UPHELD"
    val jerseyCeremonies: List<JerseyCeremonyOffer> = emptyList(),
    val progressionApplied: Boolean = false,
    val progressionNotes: List<String> = emptyList(),
    val coachingChanges: List<String> = emptyList(),
    val expansionDone: Boolean = false,
    val lotteryDone: Boolean = false,
    val draftedWonderkidSummary: String? = null,
    val completedSteps: List<Int> = emptyList()
)

data class JerseyCeremonyOffer(
    val playerId: String,
    val playerName: String,
    val teamId: String,
    val teamAbbr: String,
    val number: Int,
    val reason: String,
    val yearToRetire: Int,
    val completed: Boolean = false
)

data class CbaSummitState(
    val active: Boolean = false,
    val revenueSplitClause: Int = 1, // 0 = Owner 53/47, 1 = Balanced 50/50, 2 = Player 47/53
    val capStructureClause: Int = 1, // 0 = Hard Cap Freeze, 1 = Soft Cap + Luxury Tax, 2 = +12% Cap Surge
    val scheduleByeClause: Int = 0, // 0 = Standard 1 Bye, 1 = +1 Game & 2nd Bye Week, 2 = Reduced Load Slate
    val disciplineClause: Int = 1 // 0 = Commish Final Authority, 1 = Neutral Arbiter, 2 = Player Speech Shield
)

data class SportsTalkItem(
    val id: String,
    val category: String, // "TALK_RADIO" | "SOCIAL" | "PODCAST" | "SOLEMN"
    val author: String,
    val quote: String,
    val week: Int,
    val isSolemn: Boolean = false
)


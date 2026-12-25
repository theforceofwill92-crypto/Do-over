package com.example.model

data class SaveSlotMeta(
    val slotId: String,
    val leagueName: String,
    val commissionerName: String,
    val sport: String,
    val year: Int,
    val week: Int,
    val teamsCount: Int,
    val cashMillions: Double,
    val lastSavedMs: Long,
    val isActive: Boolean = false
)

data class AwardFinalist(
    val playerId: String,
    val name: String,
    val teamId: String,
    val teamAbbr: String,
    val statLine: String,
    val isWinner: Boolean = false
)

data class AwardWinnerCard(
    val awardKey: String, // "MVP" | "ROY" | "DPOY" | "COY"
    val awardLabel: String,
    val playerId: String,
    val playerName: String,
    val teamId: String,
    val teamAbbr: String,
    val statLine: String,
    val blurb: String,
    val finalists: List<AwardFinalist> = emptyList(),
    val isCoachAward: Boolean = false,
    val isGenerational: Boolean = false
)

data class AllLeagueSelection(
    val tierLabel: String, // "1st Team" | "2nd Team"
    val position: String,
    val playerId: String,
    val playerName: String,
    val teamAbbr: String,
    val rating: Int,
    val statLine: String
)

data class SeasonAwardsGala(
    val year: Int,
    val championTeamId: String,
    val championTeamName: String,
    val championTeamAbbr: String,
    val finalsSummary: String,
    val executiveOfYearTeamId: String,
    val executiveOfYearOwner: String,
    val executiveOfYearReason: String,
    val winners: List<AwardWinnerCard> = emptyList(),
    val allLeagueTeams: List<AllLeagueSelection> = emptyList(),
    val impactApplied: Boolean = false
)

data class MunicipalityBidOption(
    val city: String,
    val abbr: String,
    val country: String,
    val continentBloc: String,
    val marketTier: String,
    val stadiumName: String,
    val cashIncentiveMillions: Double,
    val timeZoneBelt: String,
    val currencyZone: String
)

data class RelocationBid(
    val id: String,
    val teamId: String,
    val teamName: String,
    val teamAbbr: String,
    val currentCity: String,
    val targetCity: String,
    val targetMarketTier: String,
    val currentStadiumStatus: String,
    val stadiumAge: Int,
    val publicSubsidyMillions: Double,
    val privateCostMillions: Double,
    val reason: String,
    val status: String = "PENDING", // "PENDING" | "SUBSIDY_APPROVED" | "PRIVATE_FORCED" | "RELOCATED" | "REJECTED"
    val ownerApprovalDelta: Int = 0,
    val fanDelta: Int = 0
)

data class RivalryRecord(
    val id: String,
    val teamAId: String,
    val teamBId: String,
    val teamAAbbr: String,
    val teamBAbbr: String,
    val label: String,
    val heat: Int = 30, // 0..100
    val totalMeetings: Int = 0,
    val teamAWins: Int = 0,
    val teamBWins: Int = 0,
    val playoffMeetings: Int = 0,
    val lastScoreSummary: String = "",
    val lastPlayedYear: Int = 0,
    val lastPlayedWeek: Int = 0,
    val streakTeamId: String = "",
    val streakCount: Int = 0,
    val storylineNote: String = "Historic matchup brewing."
)

data class SeasonMandate(
    val id: String,
    val year: Int,
    val title: String,
    val description: String,
    val metricKey: String, // "CASH" | "TV_HYPE" | "FANS" | "OWNER_AVG" | "VENUES"
    val targetValue: Int,
    val currentValue: Int,
    val met: Boolean = false
)

data class TeamCapAlert(
    val teamId: String,
    val teamName: String,
    val teamAbbr: String,
    val payroll: Double,
    val salaryCap: Double,
    val delta: Double, // positive = over cap, negative = space remaining
    val status: String // "UNDER_CAP" | "LUXURY_TAX" | "SECOND_APRON"
)

data class PressAnswerOption(
    val id: String,
    val tone: String, // "DIPLOMATIC" | "BOLD" | "TRANSPARENT"
    val label: String,
    val quote: String,
    val fanDelta: Int = 0,
    val ownerDelta: Int = 0,
    val unionDelta: Int = 0,
    val sponsorDelta: Int = 0,
    val tvHypeDelta: Int = 0,
    val securityDelta: Int = 0
)

data class PressQuestion(
    val id: String,
    val outlet: String,
    val topic: String,
    val prompt: String,
    val options: List<PressAnswerOption>,
    val eventTag: String = "GENERAL"
)


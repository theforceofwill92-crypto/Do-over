package com.example.model

data class WeeklyAwardEntry(
    val week: Int,
    val conferenceId: String,
    val playerId: String,
    val playerName: String,
    val teamId: String,
    val teamAbbr: String,
    val position: String,
    val statSummary: String,
    val score: Double
)

data class DisciplineCase(
    val id: String,
    val week: Int,
    val playerId: String,
    val playerName: String,
    val teamId: String,
    val teamAbbr: String,
    val position: String,
    val infractionType: String,
    val summary: String,
    val severity: String = "STANDARD", // "MINOR" | "STANDARD" | "MAJOR"
    val resolved: Boolean = false,
    val rulingLabel: String? = null
)

data class OwnerGroup(
    val name: String = "Municipal Sports Partners",
    val structure: String = "Sole Billionaire", // "Sole Billionaire" | "Corporate Syndicate" | "Family Trust"
    val personality: String = "Traditionalist", // "Win-Now" | "Penny-Pincher" | "Traditionalist" | "Global Mogul"
    val individualApproval: Int = 65
)

data class RuleProposal(
    val id: String,
    val title: String,
    val description: String,
    val scope: String, // "general" | "sport"
    val sport: String? = null,
    val tvHypeMod: Int = 0,
    val unionMod: Int = 0,
    val fanMod: Int = 0,
    val injuryRiskMod: Double = 1.0,
    val favoredPersonalities: List<String> = emptyList(),
    val opposedPersonalities: List<String> = emptyList()
)

data class OfficiatingState(
    val crewQuality: Int = 70,
    val replayTech: String = "Standard", // "Standard" | "Hawk-Eye / Sky Judge"
    val refUnionHappiness: Int = 70,
    val blownCallCount: Int = 0
)

data class ScoutingMeasurable(
    val label: String,
    val value: String
)

data class ScoutingReport(
    val playerId: String,
    val playerName: String,
    val position: String,
    val projectedPick: Int,
    val potentialGrade: String,
    val measurables: List<ScoutingMeasurable> = emptyList(),
    val proComparison: String = "",
    val strength: String = "",
    val redFlag: String = ""
)

data class OwnerVoteTally(
    val yesVotes: Int,
    val noVotes: Int,
    val passed: Boolean,
    val summary: String
)

data class MinorAffiliate(
    val id: String,
    val name: String,
    val city: String,
    val wins: Int = 0,
    val losses: Int = 0
)


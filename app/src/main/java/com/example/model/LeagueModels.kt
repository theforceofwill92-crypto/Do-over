package com.example.model

data class LeagueState(
    // Identity & Meta
    val commissionerName: String = "Alex Vance",
    val leagueName: String = "Premier Pro League",
    val sport: String = "football", // "football" | "basketball" | "baseball" | "hockey"
    val playerMakeup: String = "men", // "men" | "women" | "mixed"
    val eraId: String = "modern_streaming", // "1970s_merger" | "1990s_boom" | "modern_streaming" | "global_superleague"
    val archetype: String = "mogul", // "mogul" | "diplomat" | "traditionalist"
    val year: Int = 2026,
    val week: Int = 1,
    val seasonsCompleted: Int = 0,
    val simPace: String = "balanced", // "calm" | "balanced" | "chaos"
    val firedReason: String? = null,
    val isRetired: Boolean = false,
    val championshipsAwarded: Int = 0,
    val peakCash: Double = 50.0,
    val lowFanBoycottWeeks: Int = 0,

    // Economy, Insurance & Political Faction Meters (0-100)
    val leagueCash: Double = 50.0, // $Millions (< -25 at offseason triggers Insolvency Firing)
    val salaryCap: Double = 150.0, // $Millions
    val luxuryTaxPool: Double = 0.0,
    val smallMarketApproval: Int = 65,
    val bigMarketApproval: Int = 65,
    val unionHappiness: Int = 65,
    val fanSentiment: Int = 70, // 30-40 Social Outrage, <25 Boycott (2+ weeks), <10 Confidence Vote
    val sponsorTrust: Int = 75,
    val tvHype: Int = 65,

    val leagueInsurance: LeagueInsurance = LeagueInsurance(),

    // Labor & CBA
    val cbaYearsLeft: Int = 5,
    val lockoutState: LockoutState = LockoutState(),

    // Structural Alignment, Rules & Postseason
    val alignment: LeagueAlignment = LeagueAlignment(),

    // Media, Sponsors & Rival League
    val broadcastDeals: BroadcastDeals = BroadcastDeals(),
    val leagueSponsors: LeagueSponsors = LeagueSponsors(),
    val rivalLeague: RivalLeague = RivalLeague(),

    // Entities & Crisis Director
    val teams: List<Team> = emptyList(),
    val players: List<Player> = emptyList(),
    val schedule: List<ScheduledGame> = emptyList(),
    val activeCrisis: ActiveCrisis? = null,
    val pendingCrisisActs: List<PendingCrisisAct> = emptyList(),
    val crisisCooldownWeeks: Int = 0,
    val crisesThisSeason: Int = 0,
    val recentCrisisHistory: List<CrisisHistoryEntry> = emptyList(),
    val shortRestFlexGames: Int = 0,
    val newsTicker: List<NewsItem> = emptyList(),
    val hallOfFame: List<HallOfFameEntry> = emptyList(),
    val retiredPlayers: List<RetiredPlayerRecord> = emptyList(),
    val recordBook: Map<String, RecordEntry> = emptyMap(),
    val championsHistory: List<ChampionRecord> = emptyList(),
    val notableArchiveGames: List<ScheduledGame> = emptyList(),
    val revenueSharingRate: Int = 20, // 10, 20, 35, 50 %
    val prActionUsageThisSeason: Map<String, Int> = emptyMap(),
    val pendingRuleVotes: List<PendingRuleVote> = emptyList(),
    val availableSatiricalSponsors: List<SponsorDeal> = emptyList(),
    val allStarFormat: String = "east_west",
    val lastAllStarYear: Int = 0,
    val periodicRuleUnificationActive: Boolean = false,
    val lastMergerOutcome: String? = null,
    val expansionDraftConfig: ExpansionDraftConfig = ExpansionDraftConfig(),
    val finalsHostCity: String? = null,
    val finalsSeriesSummary: String? = null,
    val finalsSeries: FinalsSeriesState? = null,
    val globalBroadcastTimezone: String = "atlantic_balanced",
    val lastFinalsAuctionYear: Int = 0,
    val lastGlobalTimezoneYear: Int = 0,
    val openMarketPool: List<String> = emptyList(),
    val championshipRings: List<ChampionshipRing> = emptyList(),
    val tradeProposals: List<TradeProposal> = emptyList(),
    val tradeRumors: List<TradeRumor> = emptyList(),
    val completedTradesCount: Int = 0,
    val offseasonWizard: OffseasonWizardState = OffseasonWizardState(),
    val cbaSummit: CbaSummitState = CbaSummitState(),
    val propBetsBanned: Boolean = false,
    val merchBoostActive: Boolean = false,
    val concessionsPenaltyActive: Boolean = false,
    val supermajorityRelocationRequired: Boolean = false,
    val blacklistHostCities: List<String> = emptyList(),
    val sportsTalkFeed: List<SportsTalkItem> = emptyList(),
    val solemnNewsMuted: Boolean = false,
    val invisibleNettingMandated: Boolean = false,
    val concussionProtocolActive: Boolean = false,
    val centralReplayCenterActive: Boolean = false,
    val secondApronTaxActive: Boolean = false,
    val supermaxExceptionActive: Boolean = false,
    val award65GameRuleActive: Boolean = false,
    val disasterDraftPriorityTeamId: String? = null,
    val retiredJerseyNumbers: List<String> = emptyList(),
    val weeklyAwards: List<WeeklyAwardEntry> = emptyList(),
    val disciplineCases: List<DisciplineCase> = emptyList(),
    val freeAgents: List<Player> = emptyList(),
    val officiating: OfficiatingState = OfficiatingState(),
    val activeRuleProposals: List<RuleProposal> = emptyList(),
    val draftProspects: List<Player> = emptyList(),
    val scoutingReports: Map<String, ScoutingReport> = emptyMap(),
    val draftPicks: List<DraftPick> = emptyList(),
    val lastDeadlineDayYear: Int = 0,
    val dynastyMilestones: List<String> = emptyList(),
    val peakSalaryCap: Double = 150.0,
    val trendHistory: List<SeasonTrendSnapshot> = emptyList(),
    val seasonAnalytics: List<SeasonAnalyticsSnapshot> = emptyList(),
    val pendingNewlyPassedRules: List<String> = emptyList(),
    val soundEffectsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val activeSaveSlotId: String = "slot_1",
    val lastAwardsGala: SeasonAwardsGala? = null,
    val awardsGalaHistory: List<SeasonAwardsGala> = emptyList(),
    val pendingRelocationBids: List<RelocationBid> = emptyList(),
    val rivalries: List<RivalryRecord> = emptyList(),
    val boardLobbyUsedKeys: List<String> = emptyList(),
    val seasonMandates: List<SeasonMandate> = emptyList(),
    val jobSecurity: Int = 82,
    val lastPressConferenceWeek: Int = 0,
    val lastPressConferenceYear: Int = 0,
    val economyState: EconomyState = EconomyState(),
    val retentionUltimatum: RetentionUltimatumState = RetentionUltimatumState(),
    val coachMarket: List<CoachCandidate> = emptyList(),
    val askedPressQuestionIds: List<String> = emptyList(),
    val weeklyEventTags: List<String> = emptyList()
)

data class ExpansionDraftConfig(
    val protectionLimit: Int = 7,
    val maxLossesPerTeam: Int = 2,
    val expansionLotteryBan: Boolean = true
)

data class LeagueInsurance(
    val tier: String = "standard", // "none" ($0) | "standard" ($8M) | "comprehensive" ($20M)
    val annualPremium: Double = 8.0,
    val rateHikeYears: Int = 0
)

data class LockoutState(
    val active: Boolean = false,
    val stage: Int = 0, // 0 = None, 1 = Preseason Canceled, 2 = Half-Season Canceled, 3 = Full Season Canceled
    val consecutiveCanceledSeasons: Int = 0 // >= 2 triggers Firing Game Over
)

data class Division(
    val id: String,
    val name: String,
    val conferenceId: String,
    val continentBloc: String
)

data class LockedMatchupSpec(
    val id: String,
    val week: Int,
    val homeId: String,
    val awayId: String,
    val holidayTag: String = "Prime Showcase"
)

data class LeagueAlignment(
    val conferences: List<String> = listOf("National", "American"),
    val divisions: List<Division> = emptyList(),
    val leagueRules: List<String> = emptyList(),
    val conferenceRules: Map<String, List<String>> = emptyMap(),
    val byeWeeksPerTeam: Int = 1,
    val playoffPreset: String = "wildcard", // "pennant_only" | "wildcard" | "expanded_14"
    val finalsFormat: String = "superBowlNeutral", // "superBowlNeutral" | "bestOf7"
    val worldChampionshipFormat: String = "neutralSuperBowl", // "neutralSuperBowl" | "split232" | "finalFour"
    val expansionLotteryBan: Boolean = true,
    val promisedExpansionCity: String? = null,
    val travelWarning: String? = null,
    val lockedMatchups: List<LockedMatchupSpec> = emptyList(),
    val singleTableStandings: Boolean = false,
    val unlockedRegions: List<String> = listOf("USA"),
    val worldChampionshipActive: Boolean = false
)

data class BroadcastDeal(
    val id: String,
    val slot: String, // "flagshipNetwork" | "cablePackage" | "streamingExclusive" | "pacificStreamingSlot"
    val partnerName: String,
    val annualValueMillions: Double,
    val hypeBonus: Int,
    val yearsRemaining: Int,
    val marketRequirement: Int = 50,
    val fanDelta: Int = 0
)

data class BroadcastDeals(
    val flagshipNetwork: BroadcastDeal? = null,
    val cablePackage: BroadcastDeal? = null,
    val streamingExclusive: BroadcastDeal? = null,
    val pacificStreamingSlot: BroadcastDeal? = null
)

data class SponsorDeal(
    val id: String,
    val category: String, // "apparel" | "beverage" | "tech" | "betting"
    val brandName: String,
    val annualValueMillions: Double,
    val minSponsorTrust: Int,
    val scandalMultiplier: Int = 1,
    val tier: String = "standard", // "value" | "standard" | "high"
    val ruleDemandId: String? = null,
    val slashedByDemandFailure: Boolean = false
)

data class PendingRuleVote(
    val ruleId: String,
    val sponsorId: String,
    val sponsorBrandName: String,
    val category: String,
    val annualValueMillions: Double
)

data class NamingRightsDeal(
    val id: String,
    val tier: Int, // 1 = Civic ($2M), 2 = Enterprise ($5M), 3 = Startup ($11M, 20% bankruptcy risk)
    val sponsorName: String,
    val annualRevenueMillions: Double,
    val yearsRemaining: Int,
    val bankruptcyScandalRisk: Double = 0.0
)

data class LeagueSponsors(
    val apparel: SponsorDeal? = null,
    val beverage: SponsorDeal? = null,
    val tech: SponsorDeal? = null,
    val betting: SponsorDeal? = null // 3x Gambling Scandal multiplier when active
)

data class RivalLeague(
    val isActive: Boolean = false,
    val name: String = "",
    val capital: Double = 0.0,
    val hype: Int = 0,
    val poachedPlayers: List<String> = emptyList()
)

data class HeadCoach(
    val name: String = "",
    val scheme: String = "Pace & Space", // "Pace & Space" | "Grind-It-Out" | "Player Developer" | "Hardliner"
    val reputation: Int = 60
)

data class TeamBranding(
    val primaryColor: Long,
    val secondaryColor: Long,
    val badgeStyle: String // "shield" | "circle" | "hexagon" | "diamond"
)

data class Team(
    val id: String,
    val name: String,
    val city: String,
    val abbreviation: String,
    val country: String,
    val continentBloc: String,
    val timeZoneBelt: String,
    val currencyZone: String,
    val marketTier: String, // "small" | "medium" | "big"
    val conferenceId: String,
    val divisionId: String,
    val wins: Int = 0,
    val losses: Int = 0,
    val ties: Int = 0,
    val pointsFor: Int = 0,
    val pointsAgainst: Int = 0,
    val fatigue: Int = 0,
    val isLeagueOwned: Boolean = false,
    val conflictMeter: Int = 0,
    val weeksHeld: Int = 0,
    val blindTrustActive: Boolean = false,
    val sharedStadiumWithTeamId: String? = null,
    val localTvModel: String = "RSN_Traditional", // "RSN_Traditional" | "Direct_To_Consumer" | "League_Pooled" | "Metro_Pool_Split" | "Collapsed"
    val stadiumStatus: String = "Modern", // "Modern" | "Aging" | "Shared" | "Expansion_Temp"
    val stadiumAge: Int = 12,
    val stadiumCondition: Int = 82,
    val namingRights: NamingRightsDeal? = null,
    val metroPoolSplit: Boolean = false,
    val headCoach: HeadCoach = HeadCoach(),
    val branding: TeamBranding,
    val cinderellaBuffWeeks: Int = 0,
    val payroll: Double = 120.0,
    val championships: Int = 0,
    val ownerGroup: OwnerGroup = OwnerGroup(),
    val nickname: String = "",
    val retiredNumbers: List<RetiredNumberEntry> = emptyList(),
    val merchBoostSeasonYear: Int = 0,
    val stadiumName: String = "",
    val stadiumCapacity: Int = 0,
    val luxurySuiteBoost: Boolean = false,
    val minorAffiliate: MinorAffiliate? = null
)

data class RetiredNumberEntry(
    val number: Int,
    val playerName: String,
    val playerId: String,
    val yearRetired: Int
)

data class PlayerSeasonLog(
    val year: Int,
    val teamAbbr: String,
    val gamesPlayed: Int,
    val primaryStat: Int,
    val secondaryStat: Int,
    val tertiaryStat: Int,
    val mvpVotes: Int = 0,
    val isTainted: Boolean = false
)

data class Player(
    val id: String,
    val name: String,
    val gender: String, // "M" | "F"
    val age: Int,
    val position: String,
    val rating: Int,
    val usageRate: Int,
    val teamId: String,
    val morale: Int = 75,
    val grievanceTag: String? = null, // "Contract" | "Role" | "Market" | "Safety" | "Rule_Bias"
    val isGenerational: Boolean = false,
    val archetype: String,
    val draftYear: Int,
    val draftPick: Int,
    val seasonLogs: List<PlayerSeasonLog> = emptyList(),
    val milestones: List<String> = emptyList(),
    val injuryWeeks: Int = 0,
    val careerInjuries: Int = 0,
    val bannedForLife: Boolean = false,
    val currentPrimaryStat: Int = 0,
    val currentSecondaryStat: Int = 0,
    val currentTertiaryStat: Int = 0,
    val gamesPlayedThisYear: Int = 0,
    val flightRiskWeeks: Int = 0,
    val salaryMillions: Double = 0.0,
    val careerPrimaryStat: Int = 0,
    val careerSecondaryStat: Int = 0,
    val careerTertiaryStat: Int = 0,
    val pedTainted: Boolean = false,
    val potwCount: Int = 0,
    val suspensionWeeks: Int = 0,
    val nickname: String? = null,
    val jerseyNumber: Int = -1,
    val rosterLevel: String = "MAJOR" // "MAJOR" | "MINOR"
)

fun Player.displayNameWithNickname(): String {
    val nick = nickname?.trim().orEmpty()
    if (nick.isBlank()) return name
    val parts = name.trim().split(" ", limit = 2)
    return if (parts.size == 2) "${parts[0]} \"$nick\" ${parts[1]}" else "$name \"$nick\""
}

fun Team.displayNickname(): String = nickname.trim().ifBlank { name }

data class PeriodSplit(
    val label: String,
    val homeScore: Int,
    val awayScore: Int
)

data class BoxScorePlayerStat(
    val playerId: String,
    val playerName: String,
    val teamId: String,
    val position: String,
    val stat1: Int,
    val stat2: Int,
    val stat3: Int,
    val stat4: Int,
    val gameGrade: Double,
    val stat5: Int = 0,
    val stat6: Int = 0,
    val stat7: Int = 0
)

data class BoxScore(
    val gameId: String,
    val week: Int,
    val homeScore: Int,
    val awayScore: Int,
    val mvpPlayerId: String,
    val mvpName: String,
    val mvpSummary: String,
    val attendance: Int,
    val tvViewersMillions: Double,
    val isPlayoff: Boolean = false,
    val isRecordBreaking: Boolean = false,
    val recordNote: String? = null,
    val isScandalTagged: Boolean = false,
    val periodSplits: List<PeriodSplit> = emptyList(),
    val homeConferenceRulesApplied: List<String> = emptyList(),
    val playerStats: List<BoxScorePlayerStat> = emptyList(),
    val penaltySummary: String? = null,
    val shootoutWinnerId: String? = null,
    val scandalAnomalyNote: String? = null
)

data class ScheduledGame(
    val id: String,
    val week: Int,
    val homeId: String,
    val awayId: String,
    val broadcastSlot: String, // "regional" | "primeTime" | "streaming"
    val hypeScore: Int,
    val played: Boolean = false,
    val canceledByLockout: Boolean = false,
    val isPlayoff: Boolean = false,
    val playoffRoundLabel: String? = null,
    val boxScore: BoxScore? = null,
    val isFlaggedScandal: Boolean = false,
    val isRematchTarget: Boolean = false,
    val isLockedMatchup: Boolean = false,
    val holidayTag: String? = null,
    val isOverseasShowcase: Boolean = false,
    val seriesGameNumber: Int = 0,
    val seriesScoreLabel: String? = null
)

data class CrisisOption(
    val id: String,
    val label: String,
    val subtitle: String,
    val cashDelta: Double = 0.0,
    val smallMarketDelta: Int = 0,
    val bigMarketDelta: Int = 0,
    val unionDelta: Int = 0,
    val fanDelta: Int = 0,
    val sponsorDelta: Int = 0,
    val tvHypeDelta: Int = 0,
    val specialEffect: String = "none",
    val nextAct: Int? = null
)

data class ActiveCrisis(
    val id: String,
    val type: String, // "gambling_scandal" | "cba_lockout" | "fan_boycott" | "confidence_vote" | "league_owned_conflict" | "rival_poaching" | "expansion_drama" | "tv_collapse" | "rule_controversy" | "catastrophe_claim" | Batch A keys
    val stage: Int = 1,
    val title: String,
    val headline: String,
    val description: String,
    val severity: String, // "WARNING" | "CRITICAL" | "EMERGENCY"
    val affectedTeamId: String? = null,
    val affectedPlayerId: String? = null,
    val affectedGameId: String? = null,
    val options: List<CrisisOption> = emptyList(),
    val eventKey: String = "",
    val totalActs: Int = 1,
    val contextData: String = ""
)

data class PendingCrisisAct(
    val eventKey: String,
    val title: String,
    val nextAct: Int,
    val totalActs: Int = 3,
    val contextData: String = "",
    val weeksUntilDue: Int = 1
)

data class CrisisHistoryEntry(
    val type: String,
    val year: Int
)

data class NewsItem(
    val id: String,
    val year: Int,
    val week: Int,
    val category: String, // "trade" | "injury" | "crisis" | "general" (or legacy "GAME"|"CRISIS"|"BUSINESS"|"LABOR"|"HOF")
    val headline: String,
    val targetType: String? = null, // "boxScore" | "player" | "team" | "tradeWire" | "stats"
    val targetId: String? = null
) {
    val text: String get() = headline
}

data class HallOfFameEntry(
    val playerId: String,
    val name: String,
    val position: String,
    val inductedYear: Int,
    val primaryTeamAbbr: String,
    val careerPeakRating: Int,
    val careerHighlight: String,
    val votePercent: Double = 75.0,
    val endorsedByCommittee: Boolean = false
)

data class RetiredPlayerRecord(
    val playerId: String,
    val name: String,
    val position: String,
    val primaryTeamId: String,
    val primaryTeamAbbr: String,
    val retiredYear: Int,
    val draftYear: Int,
    val peakRating: Int,
    val championships: Int = 0,
    val mvps: Int = 0,
    val allStarNods: Int = 0,
    val potwAwards: Int = 0,
    val careerPrimaryStat: Int = 0,
    val careerSecondaryStat: Int = 0,
    val careerTertiaryStat: Int = 0,
    val isGenerational: Boolean = false,
    val bannedForLife: Boolean = false,
    val rivalLeagueEra: Boolean = false,
    val pedTainted: Boolean = false,
    val milestones: List<String> = emptyList(),
    val yearsOnBallot: Int = 0,
    val lastVotePercent: Double = 0.0,
    val ballotClosed: Boolean = false,
    val jerseyNumber: Int = -1
)

data class RecordEntry(
    val recordKey: String,
    val label: String,
    val holderName: String,
    val teamAbbr: String,
    val value: Int,
    val yearSet: Int
)

data class ChampionRecord(
    val year: Int,
    val teamId: String,
    val teamName: String,
    val teamAbbr: String,
    val runnerUpAbbr: String,
    val finalsScore: String,
    val mvpName: String
)

data class LegacyArchiveEntry(
    val id: String,
    val commissionerName: String,
    val leagueName: String,
    val sport: String,
    val eraId: String,
    val archetype: String,
    val yearsServed: Int,
    val finalYear: Int,
    val championshipsAwarded: Int,
    val finalCash: Double,
    val peakCash: Double,
    val endStatus: String, // "RETIRED" | "FIRED"
    val reason: String,
    val legacyScore: Int = 0,
    val successorArchetype: String? = null,
    val rankTitle: String = "Cautionary Tale",
    val peakSalaryCap: Double = 150.0,
    val franchiseCount: Int = 16,
    val startYear: Int = 2026
)

data class SeasonTrendSnapshot(
    val year: Int,
    val leagueCash: Double,
    val salaryCap: Double,
    val avgOwnerApproval: Int,
    val unionHappiness: Int,
    val fanSentiment: Int,
    val sponsorTrust: Int,
    val tvHype: Int,
    val franchiseCount: Int
)

data class SeasonAnalyticsSnapshot(
    val year: Int,
    val avgScore: Double,
    val efficiencyMetric: Double,
    val efficiencyLabel: String,
    val activeRules: List<String> = emptyList(),
    val newlyPassedRules: List<String> = emptyList(),
    val injuryCount: Int = 0,
    val topOffense: String = "N/A",
    val topDefense: String = "N/A",
    val avgFatigue: Double = 0.0
)

data class FinalsSeriesState(
    val year: Int,
    val label: String,
    val championId: String = "",
    val runnerUpId: String = "",
    val summary: String = "",
    val isBestOf7: Boolean = false,
    val games: List<ScheduledGame> = emptyList()
)


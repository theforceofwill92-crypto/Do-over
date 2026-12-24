package com.example.data

import com.example.engine.EndgameEngine
import com.example.engine.LegacyScoreBreakdown
import com.example.model.LeagueState
import com.example.model.LegacyArchiveEntry

/**
 * Dynasty records vault helpers wrapping local LeaguePersistence and the 5-pillar Legacy Calculator.
 */
object DynastyRecords {

    suspend fun loadLegacyArchive(persistence: LeaguePersistence): List<LegacyArchiveEntry> =
        persistence.loadLegacyArchive()

    suspend fun archiveCommissionerCareer(
        persistence: LeaguePersistence,
        league: LeagueState,
        status: String,
        successorArchetype: String? = null,
        reasonOverride: String? = null
    ): List<LegacyArchiveEntry> {
        val isFired = status.equals("Fired", ignoreCase = true)
        val score = calculateLegacyScore(league, status)
        val successorNote = successorArchetype?.let {
            " Successor: ${EndgameEngine.successorLabel(it)}."
        } ?: ""
        val yearsServed = league.seasonsCompleted.coerceAtLeast(1)
        val entry = LegacyArchiveEntry(
            id = "leg_${System.currentTimeMillis()}",
            commissionerName = league.commissionerName,
            leagueName = league.leagueName,
            sport = league.sport,
            eraId = league.eraId,
            archetype = league.archetype,
            yearsServed = yearsServed,
            finalYear = league.year,
            championshipsAwarded = league.championshipsAwarded,
            finalCash = league.leagueCash,
            peakCash = league.peakCash,
            endStatus = if (isFired) "FIRED" else "RETIRED",
            reason = reasonOverride
                ?: league.firedReason
                ?: "Stepped down honorably after ${league.seasonsCompleted} seasons.$successorNote",
            legacyScore = score.finalScore,
            successorArchetype = successorArchetype,
            rankTitle = score.rankTitle,
            peakSalaryCap = maxOf(league.peakSalaryCap, league.salaryCap),
            franchiseCount = league.teams.size,
            startYear = (league.year - yearsServed).coerceAtLeast(1950)
        )
        return persistence.appendLegacyEntry(entry)
    }

    fun logDynastyMilestone(state: LeagueState, text: String): LeagueState =
        EndgameEngine.logDynastyMilestone(state, text)

    fun calculateLegacyScore(state: LeagueState, status: String): LegacyScoreBreakdown =
        EndgameEngine.calculateLegacyScore(state, isFired = status.equals("Fired", ignoreCase = true))

    fun rankTitleFor(score: Int): String = EndgameEngine.rankTitleFor(score)

    fun recordSeasonSnapshot(state: LeagueState, snapshotYear: Int = state.year): LeagueState {
        val avgOwner = ((state.smallMarketApproval + state.bigMarketApproval) / 2.0).toInt().coerceIn(0, 100)
        val snap = com.example.model.SeasonTrendSnapshot(
            year = snapshotYear,
            leagueCash = ((state.leagueCash * 10.0).toInt() / 10.0),
            salaryCap = ((state.salaryCap * 10.0).toInt() / 10.0),
            avgOwnerApproval = avgOwner,
            unionHappiness = state.unionHappiness.coerceIn(0, 100),
            fanSentiment = state.fanSentiment.coerceIn(0, 100),
            sponsorTrust = state.sponsorTrust.coerceIn(0, 100),
            tvHype = state.tvHype.coerceIn(0, 100),
            franchiseCount = state.teams.size
        )
        val updated = (state.trendHistory.filterNot { it.year == snapshotYear } + snap)
            .sortedBy { it.year }
            .takeLast(40)
        return state.copy(
            peakSalaryCap = maxOf(state.peakSalaryCap, state.salaryCap),
            trendHistory = updated
        )
    }

    private val moshi: com.squareup.moshi.Moshi by lazy {
        com.squareup.moshi.Moshi.Builder()
            .addLast(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
            .build()
    }

    private val bundleAdapter by lazy {
        moshi.adapter(LegacyExportBundle::class.java).indent("  ")
    }

    fun suggestedExportFileName(league: LeagueState?): String {
        val raw = league?.leagueName?.trim().orEmpty().ifBlank { "Commissioner_Dynasty" }
        val safe = raw.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').ifBlank { "Commissioner_Dynasty" }
        return "${safe}_Legacy_Archive.json"
    }

    fun exportArchiveJson(
        legacyArchive: List<LegacyArchiveEntry>,
        league: LeagueState?
    ): String {
        val bundle = LegacyExportBundle(
            leagueName = league?.leagueName ?: legacyArchive.firstOrNull()?.leagueName ?: "Commissioner Dynasty",
            legacyArchive = legacyArchive,
            hallOfFame = league?.hallOfFame.orEmpty(),
            championshipRings = league?.championshipRings.orEmpty(),
            recordBook = league?.recordBook.orEmpty(),
            dynastyMilestones = league?.dynastyMilestones.orEmpty()
        )
        return bundleAdapter.toJson(bundle)
    }

    fun parseArchiveJson(json: String): Result<LegacyExportBundle> = runCatching {
        require(json.isNotBlank()) { "File is empty." }
        bundleAdapter.fromJson(json) ?: error("Unrecognized archive format.")
    }

    fun buildShareableSummary(
        league: LeagueState?,
        entries: List<LegacyArchiveEntry>
    ): String {
        val topEntry = entries.maxByOrNull { it.legacyScore }
        val liveScore = league?.let { calculateLegacyScore(it, "Retired") }
        val title = league?.leagueName ?: topEntry?.leagueName ?: "Sports Dynasty"
        val commish = league?.commissionerName ?: topEntry?.commissionerName ?: "Commissioner"
        val scoreVal = liveScore?.finalScore ?: topEntry?.legacyScore ?: 0
        val rank = liveScore?.rankTitle ?: topEntry?.rankTitle?.ifBlank { rankTitleFor(scoreVal) } ?: rankTitleFor(scoreVal)
        val peakCap = league?.let { maxOf(it.peakSalaryCap, it.salaryCap) } ?: topEntry?.peakSalaryCap ?: 0.0
        val ringCount = league?.championshipRings?.size ?: topEntry?.championshipsAwarded ?: 0
        val hofList = league?.hallOfFame.orEmpty()

        return buildString {
            appendLine("🏆 $title — Official Dynasty Almanac")
            appendLine("👔 Commissioner: $commish")
            appendLine("⭐ Legacy Score: $scoreVal / 1000 ($rank)")
            appendLine("💰 Peak Salary Cap: $${peakCap.toInt()}M")
            appendLine("💍 Championship Rings Minted: $ringCount")
            if (league != null && league.championshipRings.isNotEmpty()) {
                val recent = league.championshipRings.takeLast(3).reversed()
                appendLine("   Latest: " + recent.joinToString(" • ") { "${it.year} ${it.teamAbbr}" })
            }
            appendLine("🏛️ Hall of Fame Class: ${hofList.size} Legend(s)")
            if (hofList.isNotEmpty()) {
                hofList.take(3).forEach { h ->
                    appendLine("   • ${h.name} (${h.position}, ${h.primaryTeamAbbr}) — ${h.careerPeakRating} OVR")
                }
            }
            if (entries.isNotEmpty()) {
                appendLine("📜 Archived Plaques: ${entries.size}")
            }
        }.trimEnd()
    }
}

data class LegacyExportBundle(
    val version: Int = 1,
    val leagueName: String = "Commissioner Dynasty",
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val legacyArchive: List<LegacyArchiveEntry> = emptyList(),
    val hallOfFame: List<com.example.model.HallOfFameEntry> = emptyList(),
    val championshipRings: List<com.example.model.ChampionshipRing> = emptyList(),
    val recordBook: Map<String, com.example.model.RecordEntry> = emptyMap(),
    val dynastyMilestones: List<String> = emptyList()
)

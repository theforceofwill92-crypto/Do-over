package com.example.engine

import com.example.model.HallOfFameEntry
import com.example.model.LeagueState
import com.example.model.NewsItem
import com.example.model.Player
import com.example.model.RetiredPlayerRecord
import kotlin.math.roundToInt

data class HofBallotCandidate(
    val record: RetiredPlayerRecord,
    val ballotScore: Int,
    val statThresholdBonus: Int,
    val votePercent: Double,
    val isBorderline: Boolean,
    val isFlaggedRival: Boolean,
    val isFlaggedPed: Boolean,
    val needsCommitteeRuling: Boolean,
    val autoInducted: Boolean
)

/**
 * Interactive End-of-Season Hall of Fame Voting Committee engine.
 * Enforces a 3-year waiting period, lifetime ban exclusion, weighted Writers' Ballot
 * scoring (75.0% induction line, 10-year ballot cap), controversial flags, and
 * executive Commissioner Committee tie-breaker rulings.
 */
object HallOfFameEngine {

    const val WAITING_PERIOD_YEARS = 3
    const val INDUCTION_THRESHOLD = 75.0
    const val BORDERLINE_MIN = 68.0
    const val STAY_ON_BALLOT_MIN = 5.0
    const val MAX_YEARS_ON_BALLOT = 10

    /** Converts a retiring Player into a durable RetiredPlayerRecord for future ballots. */
    fun recordRetiree(
        player: Player,
        teamAbbr: String,
        retiredYear: Int,
        rivalPoachedIds: Set<String> = emptySet(),
        extraMilestones: List<String> = emptyList()
    ): RetiredPlayerRecord {
        val allMilestones = (player.milestones + extraMilestones).distinct()
        val rings = allMilestones.count { it.contains("Champion", ignoreCase = true) || it.contains("Ring", ignoreCase = true) }
        val mvps = allMilestones.count { it.contains("MVP", ignoreCase = true) } +
            player.seasonLogs.count { it.mvpVotes >= 100 }
        val allStars = allMilestones.count { it.contains("All-Star", ignoreCase = true) || it.contains("All-League", ignoreCase = true) } +
            player.seasonLogs.count { it.gamesPlayed >= 10 && it.primaryStat > 0 }.let { seasons ->
                if (player.rating >= 88) (seasons / 2).coerceAtLeast(1) else (seasons / 3)
            }
        val rivalFlag = player.id in rivalPoachedIds ||
            allMilestones.any { it.contains("Rival", ignoreCase = true) || it.contains("Poached", ignoreCase = true) }
        val pedFlag = player.pedTainted ||
            player.seasonLogs.any { it.isTainted } ||
            allMilestones.any {
                it.contains("PED", ignoreCase = true) ||
                    it.contains("Taint", ignoreCase = true) ||
                    it.contains("Voided", ignoreCase = true)
            }
        val careerPrimary = maxOf(player.careerPrimaryStat, player.seasonLogs.sumOf { it.primaryStat } + player.currentPrimaryStat)
        val careerSecondary = maxOf(player.careerSecondaryStat, player.seasonLogs.sumOf { it.secondaryStat } + player.currentSecondaryStat)
        val careerTertiary = maxOf(player.careerTertiaryStat, player.seasonLogs.sumOf { it.tertiaryStat } + player.currentTertiaryStat)

        return RetiredPlayerRecord(
            playerId = player.id,
            name = player.name,
            position = player.position,
            primaryTeamId = player.teamId,
            primaryTeamAbbr = teamAbbr,
            retiredYear = retiredYear,
            draftYear = player.draftYear,
            peakRating = player.rating,
            championships = rings,
            mvps = mvps,
            allStarNods = allStars,
            potwAwards = player.potwCount,
            careerPrimaryStat = careerPrimary,
            careerSecondaryStat = careerSecondary,
            careerTertiaryStat = careerTertiary,
            isGenerational = player.isGenerational,
            bannedForLife = player.bannedForLife,
            rivalLeagueEra = rivalFlag,
            pedTainted = pedFlag,
            milestones = allMilestones.takeLast(12),
            jerseyNumber = player.jerseyNumber
        )
    }

    fun careerStatThresholdBonus(record: RetiredPlayerRecord): Int {
        val fromStats = when {
            record.careerPrimaryStat >= 18000 -> 25
            record.careerPrimaryStat >= 12000 -> 18
            record.careerPrimaryStat >= 7500 -> 12
            record.careerPrimaryStat >= 3500 -> 7
            record.careerPrimaryStat >= 1200 -> 4
            else -> 0
        }
        val fromPeak = when {
            record.peakRating >= 94 -> 14
            record.peakRating >= 90 -> 10
            record.peakRating >= 85 -> 6
            else -> 0
        }
        return (fromStats + fromPeak).coerceAtMost(30)
    }

    /**
     * Exact formula:
     * (championships * 15) + (mvps * 20) + (allStarNods * 6) + (potwAwards * 2)
     * + careerStatThresholdBonus + (isGenerational ? 15 : 0)
     */
    fun calculateBallotScore(record: RetiredPlayerRecord): Int {
        val bonus = careerStatThresholdBonus(record)
        val genBonus = if (record.isGenerational) 15 else 0
        return (record.championships * 15) +
            (record.mvps * 20) +
            (record.allStarNods * 6) +
            (record.potwAwards * 2) +
            bonus +
            genBonus
    }

    /** Converts weighted score to realistic Writers' Ballot Vote % (0.0–100.0). */
    fun scoreToVotePercent(score: Int, record: RetiredPlayerRecord): Double {
        val raw = when {
            score >= 125 -> 92.0 + ((score - 125) * 0.25)
            score >= 95 -> 75.0 + ((score - 95) * (17.0 / 30.0))
            score >= 70 -> 60.0 + ((score - 70) * (15.0 / 25.0))
            score >= 40 -> 30.0 + ((score - 40) * 1.0)
            else -> score * 0.75
        }
        // Subtle Writers' skepticism for Rival League or PED/taint flags
        val flagPenalty = (if (record.pedTainted) 6.5 else 0.0) + (if (record.rivalLeagueEra) 4.0 else 0.0)
        // Slight momentum on returning ballot years (up to +5%)
        val tenureBump = (record.yearsOnBallot * 0.8).coerceAtMost(5.0)
        val finalPct = (raw - flagPenalty + tenureBump).coerceIn(0.0, 99.6)
        return (finalPct * 10.0).roundToInt() / 10.0
    }

    /**
     * Evaluates all eligible retired players who completed the 3-year waiting period
     * (retiredYear <= league.year - 3), excluding lifetime-banned players and anyone
     * already inducted or expired past 10 ballot years.
     */
    fun evaluateEligibleBallot(state: LeagueState): List<HofBallotCandidate> {
        val existingHofIds = state.hallOfFame.map { it.playerId }.toSet()
        return state.retiredPlayers
            .filter { r ->
                !r.bannedForLife &&
                    !r.ballotClosed &&
                    r.playerId !in existingHofIds &&
                    r.yearsOnBallot < MAX_YEARS_ON_BALLOT &&
                    r.retiredYear <= state.year - WAITING_PERIOD_YEARS
            }
            .map { r ->
                val bonus = careerStatThresholdBonus(r)
                val score = calculateBallotScore(r)
                val pct = scoreToVotePercent(score, r)
                val isBorderline = pct in BORDERLINE_MIN..74.99
                val needsRuling = isBorderline || r.rivalLeagueEra || r.pedTainted
                HofBallotCandidate(
                    record = r,
                    ballotScore = score,
                    statThresholdBonus = bonus,
                    votePercent = pct,
                    isBorderline = isBorderline,
                    isFlaggedRival = r.rivalLeagueEra,
                    isFlaggedPed = r.pedTainted,
                    needsCommitteeRuling = needsRuling,
                    autoInducted = pct >= INDUCTION_THRESHOLD && !r.rivalLeagueEra && !r.pedTainted
                )
            }
            .sortedByDescending { it.votePercent }
    }

    /** Count of retired players currently inside the 3-year waiting window (for UI context). */
    fun waitingPeriodCount(state: LeagueState): Int {
        val existingHofIds = state.hallOfFame.map { it.playerId }.toSet()
        return state.retiredPlayers.count {
            !it.bannedForLife &&
                it.playerId !in existingHofIds &&
                it.retiredYear > state.year - WAITING_PERIOD_YEARS
        }
    }

    /**
     * Applies Commissioner Executive Committee ruling for borderline or flagged nominees:
     * - endorse == true:  "Count Rival/Contested Eras & Endorse Induction" (+8 union, -6 fans)
     * - endorse == false: "Uphold Strict Character & League-Only Standards" (+8 sponsors, +6 fans, -6 union)
     */
    fun applyCommitteeRuling(
        state: LeagueState,
        playerId: String,
        endorse: Boolean
    ): LeagueState {
        val candidate = evaluateEligibleBallot(state).find { it.record.playerId == playerId } ?: return state
        val r = candidate.record
        val wiz = state.offseasonWizard
        val hof = state.hallOfFame.toMutableList()
        var news = state.newsTicker
        val decisions = wiz.hofCommitteeDecisions.toMutableMap()
        val prevDecision = decisions[playerId]
        if (prevDecision == (if (endorse) "ENDORSED" else "UPHELD")) return state

        decisions[playerId] = if (endorse) "ENDORSED" else "UPHELD"

        val nextUnion: Int
        val nextFans: Int
        val nextSponsors: Int
        val nextInducted: List<String>
        val nextDeferred: List<String>

        if (endorse) {
            nextUnion = (state.unionHappiness + 8).coerceIn(0, 100)
            nextFans = (state.fanSentiment - 6).coerceIn(0, 100)
            nextSponsors = state.sponsorTrust
            nextInducted = (wiz.hofInductedIds + playerId).distinct()
            nextDeferred = wiz.hofDeferredIds - playerId
            if (hof.none { it.playerId == playerId }) {
                hof.add(0, buildEntry(r, state.year + 1, candidate.votePercent, endorsed = true))
            }
            news = NewsTickerHelper.prepend(
                news,
                NewsItem(
                    id = "n_hof_comm_${r.playerId}_${state.year}",
                    year = state.year,
                    week = state.week,
                    category = "general",
                    headline = "HALL OF FAME: Committee endorses ${r.name} (${r.primaryTeamAbbr}) — inducted into the Hall!",
                    targetType = "stats",
                    targetId = null
                )
            )
        } else {
            nextSponsors = (state.sponsorTrust + 8).coerceIn(0, 100)
            nextFans = (state.fanSentiment + 6).coerceIn(0, 100)
            nextUnion = (state.unionHappiness - 6).coerceIn(0, 100)
            nextInducted = wiz.hofInductedIds - playerId
            nextDeferred = (wiz.hofDeferredIds + playerId).distinct()
            hof.removeAll { it.playerId == playerId }
            news = NewsTickerHelper.prepend(
                news,
                NewsItem(
                    id = "n_hof_upheld_${r.playerId}_${state.year}",
                    year = state.year,
                    week = state.week,
                    category = "general",
                    headline = "HALL OF FAME: Strict standards upheld — ${r.name} (${r.primaryTeamAbbr}) held off induction.",
                    targetType = "stats",
                    targetId = null
                )
            )
        }

        val updated = state.copy(
            unionHappiness = nextUnion,
            fanSentiment = nextFans,
            sponsorTrust = nextSponsors,
            hallOfFame = hof,
            newsTicker = news,
            offseasonWizard = wiz.copy(
                hofInductedIds = nextInducted,
                hofDeferredIds = nextDeferred,
                hofCommitteeDecisions = decisions
            )
        )
        return if (endorse) {
            EndgameEngine.logDynastyMilestone(updated, "Committee endorsed ${r.name} (${r.primaryTeamAbbr}) into the Hall of Fame.")
        } else {
            updated
        }
    }

    /** Finalizes Step 2: auto-inducts clean 75%+ legends, updates ballot years (5%–74.9%), closes expired ones. */
    fun certifyClassAndAdvance(state: LeagueState): LeagueState {
        val candidates = evaluateEligibleBallot(state)
        val wiz = state.offseasonWizard
        val hof = state.hallOfFame.toMutableList()
        var news = state.newsTicker
        val inductedIds = wiz.hofInductedIds.toMutableSet()
        val candidateMap = candidates.associateBy { it.record.playerId }

        for (c in candidates) {
            val r = c.record
            val decision = wiz.hofCommitteeDecisions[r.playerId]
            val shouldInduct = (c.autoInducted && decision != "UPHELD") || decision == "ENDORSED"
            if (shouldInduct && hof.none { it.playerId == r.playerId }) {
                inductedIds += r.playerId
                hof.add(0, buildEntry(r, state.year + 1, c.votePercent, endorsed = decision == "ENDORSED"))
                news = NewsTickerHelper.prepend(
                    news,
                    NewsItem(
                        id = "n_hof_cls_${r.playerId}_${state.year}",
                        year = state.year,
                        week = state.week,
                        category = "general",
                        headline = "HALL OF FAME CLASS: ${r.name} (${r.primaryTeamAbbr}) elected with ${c.votePercent}% of the vote!",
                        targetType = "stats",
                        targetId = null
                    )
                )
            }
        }

        val updatedRetired = state.retiredPlayers.map { r ->
            val eval = candidateMap[r.playerId] ?: return@map r
            if (r.playerId in inductedIds || hof.any { it.playerId == r.playerId }) {
                r.copy(yearsOnBallot = r.yearsOnBallot + 1, lastVotePercent = eval.votePercent, ballotClosed = true)
            } else {
                val nextYears = r.yearsOnBallot + 1
                val dropsOff = eval.votePercent < STAY_ON_BALLOT_MIN || nextYears >= MAX_YEARS_ON_BALLOT
                r.copy(yearsOnBallot = nextYears, lastVotePercent = eval.votePercent, ballotClosed = dropsOff)
            }
        }

        return state.copy(
            hallOfFame = hof,
            retiredPlayers = updatedRetired,
            newsTicker = news,
            offseasonWizard = wiz.copy(
                hofInductedIds = inductedIds.toList(),
                completedSteps = (wiz.completedSteps + 2).distinct(),
                currentStep = 3
            )
        )
    }

    private fun buildEntry(
        r: RetiredPlayerRecord,
        inductedYear: Int,
        votePercent: Double,
        endorsed: Boolean
    ): HallOfFameEntry = HallOfFameEntry(
        playerId = r.playerId,
        name = r.name,
        position = r.position,
        inductedYear = inductedYear,
        primaryTeamAbbr = r.primaryTeamAbbr,
        careerPeakRating = r.peakRating,
        careerHighlight = "${r.retiredYear - r.draftYear + 1} yrs • ${r.championships}R/${r.mvps}MVP • ${votePercent}%",
        votePercent = votePercent,
        endorsedByCommittee = endorsed
    )
}

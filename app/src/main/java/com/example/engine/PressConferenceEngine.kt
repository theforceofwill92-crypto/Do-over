package com.example.engine

import com.example.data.PressQuestionBank
import com.example.model.LeagueState
import com.example.model.NewsItem
import com.example.model.PressAnswerOption
import com.example.model.PressQuestion
import kotlin.random.Random

/**
 * Generates non-repeating, event-reactive Weekly Press Conference sessions
 * backed by PressQuestionBank (48 questions across 9 tag buckets) with dynamic
 * {teamName}, {playerName}, and {scoreline} placeholders and a rolling 60-ID history cap.
 */
object PressConferenceEngine {

    const val HISTORY_CAP = 60

    fun isDue(state: LeagueState): Boolean {
        if (state.week < 2) return false
        return state.lastPressConferenceYear != state.year || (state.week - state.lastPressConferenceWeek) >= 3
    }

    fun generateSession(state: LeagueState, rng: Random = Random(state.year * 1009L + state.week * 37L)): List<PressQuestion> {
        val context = resolvePlaceholders(state)
        val askedSet = state.askedPressQuestionIds.toSet()

        // Prioritize tags emitted by SimEngine & user actions, plus live state signals
        val priorityTags = buildList {
            addAll(state.weeklyEventTags.map { it.uppercase() })
            if (state.fanSentiment < 45) add("LOW_SENTIMENT")
            if (state.rivalLeague.isActive) add("RIVAL_LEAGUE")
            if (state.disciplineCases.any { !it.resolved }) add("DISCIPLINE")
        }.distinct()

        val selected = mutableListOf<PressQuestion>()
        val usedIdsThisSession = mutableSetOf<String>()

        // Pick up to 3 distinct event-reactive questions first
        for (tag in priorityTags) {
            if (selected.size >= 3) break
            val picked = pickFromTagBucket(tag, askedSet, usedIdsThisSession, rng)
            if (picked != null) {
                usedIdsThisSession += picked.id
                selected += applyPlaceholders(picked, context)
            }
        }

        // Fill remaining slots from GENERAL bucket (or any unused prompt if needed)
        while (selected.size < 3) {
            val picked = pickFromTagBucket("GENERAL", askedSet, usedIdsThisSession, rng)
                ?: PressQuestionBank.allQuestions.filter { it.id !in usedIdsThisSession }.randomOrNull(rng)
                ?: break
            usedIdsThisSession += picked.id
            selected += applyPlaceholders(picked, context)
        }

        return selected
    }

    private fun pickFromTagBucket(
        tag: String,
        askedIds: Set<String>,
        excludeSession: Set<String>,
        rng: Random
    ): PressQuestion? {
        val bucket = PressQuestionBank.allQuestions.filter { it.eventTag == tag && it.id !in excludeSession }
        if (bucket.isEmpty()) return null
        val fresh = bucket.filter { it.id !in askedIds }
        // Only recycle a tag bucket once EVERY prompt in that bucket has been asked
        val pool = if (fresh.isNotEmpty()) fresh else bucket
        return pool.random(rng)
    }

    private data class PlaceholderContext(
        val teamName: String,
        val playerName: String,
        val scoreline: String
    )

    private fun resolvePlaceholders(state: LeagueState): PlaceholderContext {
        val recentGame = state.schedule.lastOrNull { it.played && it.boxScore != null }
        val home = recentGame?.let { g -> state.teams.find { it.id == g.homeId } }
        val away = recentGame?.let { g -> state.teams.find { it.id == g.awayId } }
        val box = recentGame?.boxScore

        val featuredTeam = state.teams
            .firstOrNull { t -> state.players.any { it.teamId == t.id && (it.injuryWeeks > 0 || it.suspensionWeeks > 0) } }
            ?: home
            ?: state.teams.maxByOrNull { it.wins }
        val teamName = featuredTeam?.let { "${it.city} ${it.name}" } ?: state.leagueName

        val featuredPlayer = state.players
            .firstOrNull { it.milestones.any { m -> m.contains("Called Up", ignoreCase = true) } }
            ?: state.players.firstOrNull { it.injuryWeeks > 0 || it.suspensionWeeks > 0 }
            ?: state.players.maxByOrNull { it.rating }
        val playerName = featuredPlayer?.name ?: "their franchise star"

        val scoreline = if (home != null && away != null && box != null) {
            "${away.abbreviation} ${box.awayScore}–${home.abbreviation} ${box.homeScore}"
        } else {
            "last week's showcase thriller"
        }

        return PlaceholderContext(teamName = teamName, playerName = playerName, scoreline = scoreline)
    }

    private fun applyPlaceholders(question: PressQuestion, ctx: PlaceholderContext): PressQuestion {
        fun fill(text: String): String = text
            .replace("{teamName}", ctx.teamName)
            .replace("{playerName}", ctx.playerName)
            .replace("{scoreline}", ctx.scoreline)

        return question.copy(
            prompt = fill(question.prompt),
            options = question.options.map { opt ->
                opt.copy(quote = fill(opt.quote))
            }
        )
    }

    fun applyAnswer(state: LeagueState, question: PressQuestion, option: PressAnswerOption): LeagueState {
        val updatedHistory = (state.askedPressQuestionIds.filterNot { it == question.id } + question.id)
            .takeLast(HISTORY_CAP)
        return state.copy(
            fanSentiment = (state.fanSentiment + option.fanDelta).coerceIn(0, 100),
            smallMarketApproval = (state.smallMarketApproval + option.ownerDelta).coerceIn(0, 100),
            bigMarketApproval = (state.bigMarketApproval + option.ownerDelta).coerceIn(0, 100),
            unionHappiness = (state.unionHappiness + option.unionDelta).coerceIn(0, 100),
            sponsorTrust = (state.sponsorTrust + option.sponsorDelta).coerceIn(0, 100),
            tvHype = (state.tvHype + option.tvHypeDelta).coerceIn(0, 100),
            jobSecurity = (state.jobSecurity + option.securityDelta).coerceIn(10, 100),
            askedPressQuestionIds = updatedHistory,
            newsTicker = NewsTickerHelper.prepend(
                state.newsTicker,
                NewsItem(
                    id = "n_press_${state.year}_${state.week}_${question.id}",
                    year = state.year,
                    week = state.week,
                    category = "general",
                    headline = "PRESSER (${question.topic.uppercase()}): \"${option.quote}\""
                )
            )
        )
    }

    fun markCompleted(state: LeagueState): LeagueState =
        state.copy(
            lastPressConferenceWeek = state.week,
            lastPressConferenceYear = state.year
        )
}

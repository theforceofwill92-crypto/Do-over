package com.example.engine

import com.example.model.NewsItem

data class TickerTarget(
    val targetType: String, // "boxScore" | "player" | "team" | "tradeWire" | "stats"
    val targetId: String? = null
)

/**
 * Classifies and caps structured league news ticker items (max 15 recent items)
 * into four distinct priority categories: "trade", "injury", "crisis", "general",
 * and resolves deep-link navigation targets for clickable headlines.
 */
object NewsTickerHelper {

    const val MAX_TICKER_ITEMS = 15

    fun normalizeCategory(item: NewsItem): String = normalizeCategory(item.category, item.headline)

    fun normalizeCategory(rawCategory: String, headline: String): String {
        val cat = rawCategory.trim().lowercase()
        val lower = headline.lowercase()
        return when {
            cat == "trade" || lower.contains("official trade") || lower.contains("3-team") || lower.contains("trade deadline") || lower.contains("blockbuster") -> "trade"
            cat == "injury" || lower.contains("injur") || lower.contains("concussion") || (lower.contains("out ") && lower.contains("wk")) || lower.contains("emergency call-up") -> "injury"
            cat == "crisis" || cat == "labor" || lower.contains("veto") || lower.contains("lockout") || lower.contains("scandal") || lower.contains("boycott") || lower.contains("breaking") || lower.contains("resolved:") -> "crisis"
            else -> "general"
        }
    }

    fun badgeLabelFor(priorityCategory: String): String = when (priorityCategory) {
        "trade" -> "TRADE ALERT"
        "injury" -> "INJURY REPORT"
        "crisis" -> "BREAKING"
        else -> "LEAGUE WIRE"
    }

    fun resolveTarget(item: NewsItem, league: com.example.model.LeagueState): TickerTarget? {
        if (!item.targetType.isNullOrBlank()) {
            return TickerTarget(item.targetType, item.targetId)
        }
        val lower = item.headline.lowercase()
        val priority = normalizeCategory(item)
        return when {
            priority == "trade" -> TickerTarget("tradeWire", null)
            lower.contains("rule") && (lower.contains("passed") || lower.contains("adopted") || lower.contains("repealed") || lower.contains("enacted") || lower.contains("vote")) -> {
                TickerTarget("stats", null)
            }
            priority == "injury" || lower.contains("suspend") || lower.contains("milestone") || lower.contains("hall of fame") -> {
                val matched = league.players.firstOrNull { lower.contains(it.name.lowercase()) }
                matched?.let { TickerTarget("player", it.id) }
            }
            lower.contains("player of the week") || lower.contains("record") || lower.contains("championship") || lower.contains("finals") -> {
                val wkGame = league.schedule.firstOrNull { it.week == item.week && it.played && it.boxScore != null }
                    ?: league.schedule.lastOrNull { it.played && it.boxScore != null }
                wkGame?.let { TickerTarget("boxScore", it.id) }
            }
            else -> null
        }
    }

    fun cap(items: List<NewsItem>): List<NewsItem> = items.take(MAX_TICKER_ITEMS)

    fun prepend(existing: List<NewsItem>, item: NewsItem): List<NewsItem> =
        (listOf(item) + existing).distinctBy { it.id }.take(MAX_TICKER_ITEMS)
}

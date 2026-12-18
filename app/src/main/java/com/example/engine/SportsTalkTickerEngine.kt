package com.example.engine

import com.example.model.LeagueState
import com.example.model.SportsTalkItem
import kotlin.random.Random

object SportsTalkTickerEngine {

    private val solemnKeys = setOf("disaster_draft", "medical_emergency")

    fun isSolemnActive(state: LeagueState): Boolean {
        return state.solemnNewsMuted || state.activeCrisis?.eventKey in solemnKeys
    }

    fun visibleFeed(state: LeagueState): List<SportsTalkItem> {
        val solemn = isSolemnActive(state)
        if (solemn) {
            val existingSolemn = state.sportsTalkFeed.filter { it.isSolemn }
            if (existingSolemn.isNotEmpty()) return existingSolemn
            return listOf(
                SportsTalkItem(
                    id = "st_solemn_default_${state.week}",
                    category = "SOLEMN",
                    author = "${state.leagueName} Commissioner's Office",
                    quote = "League media channels are in respectful tribute mode. All commercial hot-takes are suspended.",
                    week = state.week,
                    isSolemn = true
                )
            )
        }
        return state.sportsTalkFeed.ifEmpty { seedInitialFeed(state.leagueName, state.sport, state.commissionerName) }
    }

    fun seedInitialFeed(leagueName: String, sport: String, commishName: String): List<SportsTalkItem> {
        return listOf(
            SportsTalkItem(
                id = "st_init_1",
                category = "TALK_RADIO",
                author = "Maddog & Rico AM",
                quote = "\"New Commissioner $commishName walks into a powder-keg $sport slate — let's see if the owners blink first!\"",
                week = 1
            ),
            SportsTalkItem(
                id = "st_init_2",
                category = "SOCIAL",
                author = "@TapeDontLie_HQ",
                quote = "Power rankings drop tonight. Half the front offices in $leagueName are already calling about cap space.",
                week = 1
            ),
            SportsTalkItem(
                id = "st_init_3",
                category = "PODCAST",
                author = "No Filter Locker Room Pod",
                quote = "\"Players respect transparency, not 2 AM memos. Keep the locker room healthy and ratings print money.\"",
                week = 1
            )
        )
    }

    fun recordEvent(
        state: LeagueState,
        eventType: String, // "TRADE" | "VETO" | "SUSPENSION" | "PR" | "RULE" | "CRISIS" | "SOLEMN"
        subject: String,
        rng: Random = Random.Default
    ): LeagueState {
        val wk = state.week
        if (eventType == "SOLEMN" || isSolemnActive(state)) {
            val solemnItem = SportsTalkItem(
                id = "st_solemn_${state.year}_${wk}_${System.currentTimeMillis()}_${rng.nextInt(100, 999)}",
                category = "SOLEMN",
                author = "League Memorial Wire",
                quote = subject,
                week = wk,
                isSolemn = true
            )
            val updated = (listOf(solemnItem) + state.sportsTalkFeed).take(24)
            return state.copy(sportsTalkFeed = updated)
        }

        val items = when (eventType) {
            "TRADE" -> listOf(
                SportsTalkItem(
                    id = "st_tr_${wk}_${rng.nextInt(1000, 9999)}",
                    category = "SOCIAL",
                    author = "@CapologistDaily",
                    quote = "WOAH. $subject — that locker room balance just shifted overnight!",
                    week = wk
                ),
                SportsTalkItem(
                    id = "st_trp_${wk}_${rng.nextInt(1000, 9999)}",
                    category = "PODCAST",
                    author = "Ex-MVP V. Sterling Pod",
                    quote = "\"As a former captain, you feel that deal in your gut. Somebody just went all-in for a ring.\"",
                    week = wk
                )
            )
            "VETO" -> listOf(
                SportsTalkItem(
                    id = "st_vt_${wk}_${rng.nextInt(1000, 9999)}",
                    category = "TALK_RADIO",
                    author = "Coast-to-Coast Drive Time",
                    quote = "\"COMMISSIONER VETO?! $subject — phones are melting down from coast to coast!\"",
                    week = wk
                ),
                SportsTalkItem(
                    id = "st_vts_${wk}_${rng.nextInt(1000, 9999)}",
                    category = "SOCIAL",
                    author = "@UnionVoiceNow",
                    quote = "Blocking players' movement for 'League Reasons' is going straight into the next CBA grievance file. ($subject)",
                    week = wk
                )
            )
            "SUSPENSION" -> listOf(
                SportsTalkItem(
                    id = "st_sus_${wk}_${rng.nextInt(1000, 9999)}",
                    category = "PODCAST",
                    author = "Tunnel Walk Podcast",
                    quote = "\"League office dropped the hammer: $subject. Union lawyers are already drafting the appeal.\"",
                    week = wk
                ),
                SportsTalkItem(
                    id = "st_susr_${wk}_${rng.nextInt(1000, 9999)}",
                    category = "TALK_RADIO",
                    author = "Midday Press Box",
                    quote = "\"Zero tolerance or overkill? Caller line 4 says $subject sets the tone for the whole season.\"",
                    week = wk
                )
            )
            "PR" -> listOf(
                SportsTalkItem(
                    id = "st_pr_${wk}_${rng.nextInt(1000, 9999)}",
                    category = "SOCIAL",
                    author = "@Section112Ultras",
                    quote = "PR spin or real goodwill? $subject — fans are actually reacting in the mentions today.",
                    week = wk
                )
            )
            "RULE" -> listOf(
                SportsTalkItem(
                    id = "st_rl_${wk}_${rng.nextInt(1000, 9999)}",
                    category = "TALK_RADIO",
                    author = "The Rules & Analytics Hour",
                    quote = "\"Rulebook alert: $subject. Coaches are already hunting for loopholes before Sunday!\"",
                    week = wk
                ),
                SportsTalkItem(
                    id = "st_rlp_${wk}_${rng.nextInt(1000, 9999)}",
                    category = "PODCAST",
                    author = "Old School Legends Pod",
                    quote = "\"Back in our era we never needed a memo for that: $subject. Game's changing fast.\"",
                    week = wk
                )
            )
            else -> listOf(
                SportsTalkItem(
                    id = "st_cr_${wk}_${rng.nextInt(1000, 9999)}",
                    category = "TALK_RADIO",
                    author = "PrimeTime Sports Desk",
                    quote = "\"Breaking from Park Ave: $subject. Sponsors, owners, and players are glued to the wire!\"",
                    week = wk
                ),
                SportsTalkItem(
                    id = "st_crs_${wk}_${rng.nextInt(1000, 9999)}",
                    category = "SOCIAL",
                    author = "@BleacherChatter",
                    quote = "This league never sleeps: $subject. Trending #1 nationwide.",
                    week = wk
                )
            )
        }

        val combined = (items + state.sportsTalkFeed).distinctBy { it.id }.take(24)
        return state.copy(sportsTalkFeed = combined)
    }
}

package com.example.engine

import com.example.model.*
import kotlin.random.Random

object TradeDeadlineEngine {

    /** Generates a live rumor feed item tailored to team Depth Chart holes and unhappy stars. */
    fun buildInitialRumorFeed(
        state: LeagueState,
        rng: Random = Random.Default
    ): List<DeadlineRumorFeedItem> {
        val teamsById = state.teams.associateBy { it.id }
        val sportMeta = SportsConfig.sports[state.sport] ?: SportsConfig.sports.getValue("football")
        val items = mutableListOf<DeadlineRumorFeedItem>()

        // Low-morale stars first
        state.players
            .filter { !it.bannedForLife && it.morale < 55 && it.rating >= 76 }
            .sortedBy { it.morale }
            .take(4)
            .forEachIndexed { idx, p ->
                val abbr = teamsById[p.teamId]?.abbreviation ?: "PRO"
                items += DeadlineRumorFeedItem(
                    id = "dl_rum_m_${p.id}_$idx",
                    timestampLabel = if (idx == 0) "3:55 LEFT" else "3:${48 - idx * 7} LEFT",
                    source = listOf("@InsiderWire", "League Buzz Desk", "Front Office Pulse").random(rng),
                    text = "${p.displayNameWithNickname()} ($abbr, ${p.position} ${p.rating} OVR) drawing heavy calls — morale at ${p.morale}%.",
                    teamAbbr = abbr,
                    isUrgent = p.morale < 42
                )
            }

        // Depth chart holes on contenders
        state.teams.sortedByDescending { it.wins }.take(4).forEachIndexed { idx, t ->
            val roster = state.players.filter { it.teamId == t.id && !it.bannedForLife }
            val byPos = roster.groupBy { it.position }
            val holePos = sportMeta.positions.minByOrNull { pos -> byPos[pos]?.maxOfOrNull { it.rating } ?: 0 }
                ?: sportMeta.positions.first()
            items += DeadlineRumorFeedItem(
                id = "dl_rum_h_${t.id}_$idx",
                timestampLabel = "3:${32 - idx * 6} LEFT",
                source = "@CapAndRosterHQ",
                text = "${t.city} (${t.wins}-${t.losses}) aggressively hunting $holePos upgrade — dangling future protected picks.",
                teamAbbr = t.abbreviation,
                isUrgent = false
            )
        }

        return items.ifEmpty {
            listOf(
                DeadlineRumorFeedItem(
                    id = "dl_rum_default",
                    timestampLabel = "3:58 LEFT",
                    source = "@DeadlineCentral",
                    text = "Phone lines are heating up across all ${state.teams.size} front offices ahead of the 4-hour buzzer.",
                    teamAbbr = state.teams.firstOrNull()?.abbreviation ?: "PRO"
                )
            )
        }
    }

    /** Generates a real-time rumor line tied to a live deadline clock timestamp. */
    fun generateClockRumor(
        state: LeagueState,
        clockLabel: String,
        rng: Random = Random.Default
    ): DeadlineRumorFeedItem {
        val teams = state.teams
        val t = teams.randomOrNull(rng)
        val star = state.players
            .filter { !it.bannedForLife && it.teamId == t?.id }
            .maxByOrNull { it.rating }
        val sources = listOf("@InsiderWire", "Radio Row Live", "@CapologistDaily", "Executive Desk")
        val templates = listOf(
            "Multiple GMs calling ${t?.city ?: "contenders"} about ${star?.displayNameWithNickname() ?: "a veteran wing"} — price is a protected R1 pick.",
            "Breaking whisper: ${t?.abbreviation ?: "A club"} willing to absorb luxury-tax salary to swing a 3-team buzzer deal.",
            "Front office exec: 'Expect at least one Top-5 Protected pick to move before the clock strikes 0:00.'",
            "Contenders circling ${t?.abbreviation ?: "rebuilders"}' depth chart as the final hour nears."
        )
        return DeadlineRumorFeedItem(
            id = "dl_tick_${System.currentTimeMillis()}_${rng.nextInt(100, 999)}",
            timestampLabel = "$clockLabel LEFT",
            source = sources.random(rng),
            text = templates.random(rng),
            teamAbbr = t?.abbreviation ?: "PRO",
            isUrgent = clockLabel.startsWith("0:") || clockLabel.startsWith("1:0")
        )
    }

    /** Builds a dramatic Last-Minute Owner Interference Call during the final hour. */
    fun buildOwnerInterferenceCall(
        state: LeagueState,
        rng: Random = Random.Default
    ): OwnerInterferenceCall {
        val ranked = state.teams.sortedByDescending { it.wins * 100 + (it.pointsFor - it.pointsAgainst) }
        val caller = ranked.drop(1).take(6).randomOrNull(rng) ?: state.teams.first()
        val rival = ranked.firstOrNull { it.id != caller.id } ?: state.teams.last()
        val star = state.players
            .filter { !it.bannedForLife && it.rating >= 80 }
            .sortedByDescending { it.rating }
            .firstOrNull()
        val ownerName = caller.ownerGroup.name.ifBlank { "${caller.city} Ownership Group" }
        val starName = star?.displayNameWithNickname() ?: "an All-League Veteran"

        return OwnerInterferenceCall(
            id = "call_${state.year}_${caller.id}",
            ownerName = ownerName,
            teamId = caller.id,
            teamAbbr = caller.abbreviation,
            teamCity = caller.city,
            primaryColor = caller.branding.primaryColor,
            secondaryColor = caller.branding.secondaryColor,
            badgeStyle = caller.branding.badgeStyle,
            headline = "DIRECT LINE: $ownerName (${caller.abbreviation})",
            pitchText = "\"Commissioner, we have 45 minutes left! Either greenlight our luxury-tax blockbuster for $starName or block ${rival.abbreviation}'s superteam collusion right now!\"",
            rivalTeamAbbr = rival.abbreviation,
            starName = starName
        )
    }

    /**
     * Resolves the Last-Minute Owner Interference Call:
     * - [greenlightBlockbuster] = true: +10 Owner Approval (Small & Big Markets), -8 Union Happiness, +6 TV Hype
     * - [greenlightBlockbuster] = false: Veto rival's superteam collusion (+10 Small Markets, -12 Big Markets, +5 TV Hype)
     */
    fun applyOwnerInterferenceDecision(
        state: LeagueState,
        call: OwnerInterferenceCall,
        greenlightBlockbuster: Boolean
    ): LeagueState {
        val headline = if (greenlightBlockbuster) {
            "DEADLINE CALL: Commissioner greenlights ${call.teamAbbr}'s luxury-tax blockbuster (+10 Owners, -8 Union)!"
        } else {
            "DEADLINE CALL: Commissioner blocks ${call.rivalTeamAbbr}'s superteam collusion (+10 Small Markets, -12 Big Markets)!"
        }
        val nextSm = if (greenlightBlockbuster) state.smallMarketApproval + 10 else state.smallMarketApproval + 10
        val nextBm = if (greenlightBlockbuster) state.bigMarketApproval + 10 else state.bigMarketApproval - 12
        val nextUnion = if (greenlightBlockbuster) state.unionHappiness - 8 else state.unionHappiness
        val nextHype = state.tvHype + if (greenlightBlockbuster) 6 else 5
        val news = listOf(
            NewsItem(
                id = "n_dl_call_${state.year}_${System.currentTimeMillis()}",
                year = state.year,
                week = state.week,
                category = "BUSINESS",
                headline = headline
            )
        ) + state.newsTicker
        val updated = state.copy(
            smallMarketApproval = nextSm.coerceIn(0, 100),
            bigMarketApproval = nextBm.coerceIn(0, 100),
            unionHappiness = nextUnion.coerceIn(0, 100),
            tvHype = nextHype.coerceIn(0, 100),
            newsTicker = news.take(40)
        )
        return SportsTalkTickerEngine.recordEvent(
            updated,
            if (greenlightBlockbuster) "TRADE" else "VETO",
            headline
        )
    }
}

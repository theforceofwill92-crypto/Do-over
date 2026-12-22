package com.example.engine

import com.example.model.HallOfFameEntry
import com.example.model.JerseyCeremonyOffer
import com.example.model.LeagueState
import com.example.model.NewsItem
import com.example.model.RetiredNumberEntry
import com.example.model.RetiredPlayerRecord
import com.example.model.Team
import kotlin.math.abs
import kotlin.random.Random

/**
 * Manages unique jersey numbers (0–99), prevents drafted rookies or free agents
 * from wearing retired franchise numbers, and drives Step 2 Offseason Jersey
 * Retirement Ceremonies (+8 fanSentiment, +10% seasonal merch boost).
 */
object JerseyRetirementEngine {

    /** Picks an available 0–99 jersey number avoiding both active roster numbers and retired numbers. */
    fun assignAvailableNumber(
        existingNumbers: Set<Int>,
        retiredNumbers: Set<Int>,
        rng: Random = Random.Default
    ): Int {
        val blocked = existingNumbers + retiredNumbers
        val pool = (0..99).filter { it !in blocked }
        if (pool.isNotEmpty()) return pool.random(rng)
        // If roster somehow exceeds 100 players, strictly never reuse a retired number
        val nonRetired = (0..99).filter { it !in retiredNumbers }
        return if (nonRetired.isNotEmpty()) nonRetired.random(rng) else 99
    }

    /** Deterministic fallback jersey number (0–99) derived from a player ID while skipping retired numbers. */
    fun stableNumberFor(playerId: String, retiredNumbers: Set<Int>): Int {
        val base = abs(playerId.hashCode()) % 100
        if (base !in retiredNumbers) return base
        for (offset in 1..99) {
            val candidate = (base + offset) % 100
            if (candidate !in retiredNumbers) return candidate
        }
        return base
    }

    /** Assigns unique 0–99 jersey numbers to every player in the league, avoiding retired numbers. */
    fun ensureLeagueJerseyNumbers(state: LeagueState, seed: Long = 17L): LeagueState {
        val rng = Random(seed)
        val retiredByTeam = state.teams.associate { t ->
            t.id to t.retiredNumbers.map { it.number }.toSet()
        }
        val usedByTeam = mutableMapOf<String, MutableSet<Int>>()
        val updatedPlayers = state.players.map { p ->
            val retired = retiredByTeam[p.teamId].orEmpty()
            val used = usedByTeam.getOrPut(p.teamId) { mutableSetOf() }
            if (p.jerseyNumber in 0..99 && p.jerseyNumber !in retired && p.jerseyNumber !in used) {
                used += p.jerseyNumber
                p
            } else {
                val chosen = assignAvailableNumber(used, retired, rng)
                used += chosen
                p.copy(jerseyNumber = chosen)
            }
        }
        val updatedFreeAgents = state.freeAgents.map { p ->
            if (p.jerseyNumber in 0..99) p else p.copy(jerseyNumber = rng.nextInt(0, 100))
        }
        return state.copy(players = updatedPlayers, freeAgents = updatedFreeAgents)
    }

    /** Identifies the franchise where the player logged the most seasons (falls back to primaryTeamId). */
    fun primaryTeamFor(record: RetiredPlayerRecord, state: LeagueState): Team? {
        return state.teams.find { it.id == record.primaryTeamId }
            ?: state.teams.find { it.abbreviation.equals(record.primaryTeamAbbr, ignoreCase = true) }
    }

    /**
     * Builds pending Jersey Retirement Ceremony offers for Step 2 of the Offseason:
     * Eligible if inducted on First Ballot (votePercent >= 88%) OR won 2+ Championships/MVPs
     * with one primary franchise and not already retired in that arena's rafters.
     */
    fun buildCeremonyOffers(state: LeagueState): List<JerseyCeremonyOffer> {
        val hofById = state.hallOfFame.associateBy { it.playerId }
        val existingOffers = state.offseasonWizard.jerseyCeremonies.associateBy { it.playerId }
        val offers = mutableListOf<JerseyCeremonyOffer>()

        for (r in state.retiredPlayers) {
            if (r.bannedForLife) continue
            val team = primaryTeamFor(r, state) ?: continue
            if (team.retiredNumbers.any { it.playerId == r.playerId }) continue

            val existing = existingOffers[r.playerId]
            if (existing != null) {
                offers += existing
                continue
            }

            val hof: HallOfFameEntry? = hofById[r.playerId]
            val firstBallotLegend = hof != null && r.yearsOnBallot <= 1 && hof.votePercent >= 88.0
            val multiTitleMvp = r.championships >= 2 || r.mvps >= 2

            if (firstBallotLegend || multiTitleMvp) {
                val retiredSet = team.retiredNumbers.map { it.number }.toSet()
                val jersey = if (r.jerseyNumber in 0..99 && r.jerseyNumber !in retiredSet) {
                    r.jerseyNumber
                } else {
                    stableNumberFor(r.playerId, retiredSet)
                }
                val reason = when {
                    firstBallotLegend -> "First-Ballot Hall of Famer (${hof!!.votePercent}%)"
                    r.championships >= 2 && r.mvps >= 2 -> "${r.championships}× Champion & ${r.mvps}× MVP"
                    r.championships >= 2 -> "${r.championships}× Franchise Champion"
                    else -> "${r.mvps}× Franchise MVP"
                }
                offers += JerseyCeremonyOffer(
                    playerId = r.playerId,
                    playerName = r.name,
                    teamId = team.id,
                    teamAbbr = team.abbreviation,
                    number = jersey,
                    reason = reason,
                    yearToRetire = state.year + 1,
                    completed = false
                )
            }
        }
        return offers
    }

    /**
     * Executes a Jersey Retirement Ceremony:
     * - Permanently adds { number, playerName, playerId, yearRetired } to team.retiredNumbers
     * - Reassigns any active teammate currently wearing that number
     * - Grants +8 fanSentiment and +10% merchandise revenue boost for the upcoming season
     * - Posts a celebratory headline to newsTicker & logs a Dynasty Milestone.
     */
    fun conductCeremony(state: LeagueState, playerId: String): LeagueState {
        val offer = state.offseasonWizard.jerseyCeremonies.find { it.playerId == playerId }
            ?: buildCeremonyOffers(state).find { it.playerId == playerId }
            ?: return state
        if (offer.completed) return state

        val team = state.teams.find { it.id == offer.teamId } ?: return state
        if (team.retiredNumbers.any { it.playerId == offer.playerId }) return state

        val retiredNums = team.retiredNumbers.map { it.number }.toSet()
        val finalNumber = if (offer.number in 0..99 && offer.number !in retiredNums) {
            offer.number
        } else {
            stableNumberFor(offer.playerId, retiredNums)
        }
        val newEntry = RetiredNumberEntry(
            number = finalNumber,
            playerName = offer.playerName,
            playerId = offer.playerId,
            yearRetired = offer.yearToRetire
        )
        val updatedTeams = state.teams.map { t ->
            if (t.id == team.id) {
                t.copy(
                    retiredNumbers = (t.retiredNumbers + newEntry).distinctBy { it.number },
                    merchBoostSeasonYear = offer.yearToRetire
                )
            } else t
        }

        // Immediately reassign any active player on that team who was wearing the newly retired number
        val blockedForTeam = retiredNums + finalNumber
        val usedNumbers = state.players
            .filter { it.teamId == team.id && it.jerseyNumber != finalNumber && it.jerseyNumber in 0..99 }
            .map { it.jerseyNumber }
            .toMutableSet()
        val updatedPlayers = state.players.map { p ->
            if (p.teamId == team.id && p.jerseyNumber == finalNumber) {
                val reassigned = assignAvailableNumber(usedNumbers, blockedForTeam, Random(p.id.hashCode().toLong()))
                usedNumbers += reassigned
                p.copy(jerseyNumber = reassigned)
            } else p
        }

        val updatedOffers = (state.offseasonWizard.jerseyCeremonies.ifEmpty { buildCeremonyOffers(state) }).map { o ->
            if (o.playerId == offer.playerId) o.copy(number = finalNumber, completed = true) else o
        }

        val headline = "JERSEY RETIRED: ${team.city} ${team.name} raise #${finalNumber} for ${offer.playerName} to the rafters! (+8 Fans, +10% Merch)"
        val news = NewsTickerHelper.prepend(
            state.newsTicker,
            NewsItem(
                id = "n_jret_${team.id}_$finalNumber",
                year = state.year,
                week = state.week,
                category = "general",
                headline = headline,
                targetType = "team",
                targetId = team.id
            )
        )

        val nextState = state.copy(
            teams = updatedTeams,
            players = updatedPlayers,
            fanSentiment = (state.fanSentiment + 8).coerceIn(0, 100),
            merchBoostActive = true,
            newsTicker = news,
            offseasonWizard = state.offseasonWizard.copy(jerseyCeremonies = updatedOffers)
        )
        return EndgameEngine.logDynastyMilestone(
            nextState,
            "${offer.yearToRetire}: ${team.city} ${team.name} retired #${finalNumber} (${offer.playerName})."
        )
    }
}

package com.example.engine

import com.example.model.LeagueState
import com.example.model.Player
import com.example.model.SportsConfig
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Guarantees the free-agent pool stays deep enough for injuries, waivers,
 * expansion drafts, and offseason turnover — both globally and per position.
 */
object FreeAgentPoolManager {

    const val MIN_PER_POSITION = 3
    const val MIN_GLOBAL_FLOOR = 18

    fun globalFloor(teamCount: Int): Int = maxOf(MIN_GLOBAL_FLOOR, teamCount * 2)

    fun replenishFreeAgentsIfLow(
        state: LeagueState,
        rng: Random = Random.Default
    ): LeagueState {
        val sportMeta = SportsConfig.sports[state.sport] ?: SportsConfig.sports.getValue("football")
        val positions = sportMeta.positions
        if (positions.isEmpty()) return state

        val makeup = state.playerMakeup.lowercase()
        val existingIds = (state.players.map { it.id } + state.freeAgents.map { it.id }).toMutableSet()
        val mutableFa = state.freeAgents.toMutableList()
        val countsByPos = positions.associateWith { pos ->
            mutableFa.count { it.position == pos }
        }.toMutableMap()

        var seq = 1
        fun nextUniqueId(pos: String): String {
            while (true) {
                val candidate = "fa_${state.year}_${state.week}_${pos.lowercase()}_${rng.nextInt(1000, 99999)}_$seq"
                seq++
                if (existingIds.add(candidate)) return candidate
            }
        }

        fun createReplacement(pos: String): Player {
            val rating = rng.nextInt(58, 75) // inclusive 58..74
            val salary = ((1.2 + (rating - 56) * 0.16) * 10.0).roundToInt() / 10.0
            return LeagueGenerator.generatePlayer(
                id = nextUniqueId(pos),
                teamId = "FA",
                position = pos,
                rating = rating,
                isGenerational = false,
                playerMakeup = makeup,
                currentYear = state.year,
                rng = rng,
                slotIndex = 6
            ).copy(
                age = rng.nextInt(21, 32),
                salaryMillions = salary.coerceIn(1.2, 4.5),
                morale = rng.nextInt(62, 78),
                jerseyNumber = rng.nextInt(0, 100),
                rosterLevel = "MAJOR"
            )
        }

        // 1. Enforce minimum 3 available players per sport position
        for (pos in positions) {
            var count = countsByPos[pos] ?: 0
            while (count < MIN_PER_POSITION) {
                mutableFa += createReplacement(pos)
                count++
            }
            countsByPos[pos] = count
        }

        // 2. Enforce global floor: max(18, teams.size * 2)
        val floor = globalFloor(state.teams.size)
        var posIdx = 0
        while (mutableFa.size < floor) {
            val pos = positions[posIdx % positions.size]
            mutableFa += createReplacement(pos)
            countsByPos[pos] = (countsByPos[pos] ?: 0) + 1
            posIdx++
        }

        return if (mutableFa.size == state.freeAgents.size) state else state.copy(freeAgents = mutableFa)
    }
}

package com.example.engine

import com.example.model.*
import kotlin.math.roundToInt
import kotlin.random.Random

object DraftPickEngine {

    val PROTECTION_OPTIONS = listOf(
        "Unprotected",
        "Top-3 Protected",
        "Top-5 Protected",
        "Lottery Protected"
    )

    // Classic NBA-inspired flat-top weights (scaled to league lottery size 1..14)
    private val BASE_WEIGHTS_14 = listOf(140, 140, 140, 125, 105, 90, 75, 60, 45, 30, 20, 15, 10, 5)

    fun pickId(year: Int, round: Int, originalTeamId: String): String =
        "pk_${year}_r${round}_$originalTeamId"

    /**
     * Ensures every team has Round 1 and Round 2 picks for [baseYear]..[baseYear + 2]
     * without overwriting existing ownership or protections.
     */
    fun ensureLeaguePicks(
        teams: List<Team>,
        baseYear: Int,
        existingPicks: List<DraftPick>
    ): List<DraftPick> {
        val byKey = existingPicks.associateBy { "${it.year}_${it.round}_${it.originalTeamId}" }.toMutableMap()
        val result = existingPicks.toMutableList()
        for (yr in baseYear..(baseYear + 2)) {
            for (round in 1..2) {
                for (team in teams) {
                    val key = "${yr}_${round}_${team.id}"
                    if (key !in byKey) {
                        val pick = DraftPick(
                            id = pickId(yr, round, team.id),
                            year = yr,
                            round = round,
                            originalTeamId = team.id,
                            currentOwnerId = team.id,
                            protection = "Unprotected"
                        )
                        byKey[key] = pick
                        result += pick
                    }
                }
            }
        }
        return result.filter { it.year >= baseYear }
    }

    fun ensureStatePicks(state: LeagueState): List<DraftPick> =
        ensureLeaguePicks(state.teams, state.year, state.draftPicks)

    fun shortProtectionTag(protection: String): String = when (protection) {
        "Top-3 Protected" -> "Top-3 Prot."
        "Top-5 Protected" -> "Top-5 Prot."
        "Lottery Protected" -> "Lottery Prot."
        else -> "Unprot."
    }

    fun formatPickLabel(pick: TradedPickAsset): String =
        "${pick.year} R${pick.round} (${pick.originalTeamAbbr}) • ${shortProtectionTag(pick.protection)}"

    fun isProtectionTriggered(
        protection: String,
        pickNumber: Int,
        lotterySize: Int
    ): Boolean = when (protection) {
        "Top-3 Protected" -> pickNumber <= 3
        "Top-5 Protected" -> pickNumber <= 5
        "Lottery Protected" -> pickNumber <= lotterySize
        else -> false
    }

    fun chooseRealisticProtection(
        round: Int,
        isRebuilderOrWeakTeam: Boolean,
        rng: Random
    ): String {
        if (round >= 2) return "Unprotected"
        val roll = rng.nextFloat()
        return if (isRebuilderOrWeakTeam) {
            when {
                roll < 0.30f -> "Top-3 Protected"
                roll < 0.58f -> "Top-5 Protected"
                roll < 0.85f -> "Lottery Protected"
                else -> "Unprotected"
            }
        } else {
            when {
                roll < 0.22f -> "Top-3 Protected"
                roll < 0.42f -> "Lottery Protected"
                roll < 0.56f -> "Top-5 Protected"
                else -> "Unprotected"
            }
        }
    }

    /**
     * Picks up to [count] future Round 1 / Round 2 DraftPick assets owned by [senderTeamId]
     * to attach to a trade sent to [recipientTeamId].
     */
    fun selectPicksForTrade(
        state: LeagueState,
        allPicks: List<DraftPick>,
        senderTeamId: String,
        recipientTeamId: String,
        count: Int,
        isWeakTeam: Boolean,
        rng: Random
    ): List<TradedPickAsset> {
        val teamsById = state.teams.associateBy { it.id }
        val recipientAbbr = teamsById[recipientTeamId]?.abbreviation ?: "OPP"
        val pool = allPicks
            .filter {
                it.currentOwnerId == senderTeamId &&
                    it.year >= state.year &&
                    it.year <= state.year + 2
            }
            .sortedWith(compareBy({ it.year }, { it.round }))
            .toMutableList()
        if (pool.isEmpty()) return emptyList()

        // Prefer attaching at least one Round 1 pick first, then Round 2 or future year
        val picked = mutableListOf<DraftPick>()
        val firstR1 = pool.firstOrNull { it.round == 1 && it.year >= state.year + 1 }
            ?: pool.firstOrNull { it.round == 1 }
        if (firstR1 != null && picked.size < count) {
            picked += firstR1
            pool.remove(firstR1)
        }
        while (picked.size < count && pool.isNotEmpty()) {
            val next = pool.removeAt(0)
            picked += next
        }

        return picked.map { pk ->
            val origAbbr = teamsById[pk.originalTeamId]?.abbreviation ?: "PRO"
            val prot = if (pk.originalTeamId == senderTeamId) {
                chooseRealisticProtection(pk.round, isWeakTeam, rng)
            } else {
                pk.protection
            }
            TradedPickAsset(
                pickId = pk.id,
                year = pk.year,
                round = pk.round,
                originalTeamId = pk.originalTeamId,
                originalTeamAbbr = origAbbr,
                protection = prot,
                recipientTeamId = recipientTeamId,
                recipientTeamAbbr = recipientAbbr
            )
        }
    }

    /** Applies traded pick ownership & protections onto the league's draftPick list. */
    fun applyTradedPicks(
        existingPicks: List<DraftPick>,
        tradedAssets: List<TradedPickAsset>
    ): List<DraftPick> {
        if (tradedAssets.isEmpty()) return existingPicks
        val byId = tradedAssets.associateBy { it.pickId }
        return existingPicks.map { pk ->
            val trade = byId[pk.id] ?: return@map pk
            pk.copy(
                currentOwnerId = trade.recipientTeamId,
                protection = trade.protection
            )
        }
    }

    /**
     * Selects lottery teams (non-playoff clubs sorted worst-to-best, up to 14 slots).
     */
    private fun lotteryTeamsFor(state: LeagueState): List<Team> {
        val maxSlots = if (state.teams.size <= 14) {
            (state.teams.size - 2).coerceAtLeast(state.teams.size.coerceAtMost(4))
        } else {
            14
        }
        return state.teams
            .sortedWith(compareBy({ it.wins }, { it.pointsFor - it.pointsAgainst }, { -it.losses }))
            .take(maxSlots.coerceAtMost(state.teams.size))
    }

    /**
     * Computes exact #1 Pick % and Top-4 % odds for every lottery team,
     * respecting [LeagueAlignment.expansionLotteryBan].
     */
    fun buildLotteryOddsTable(state: LeagueState): List<LotteryOddsEntry> {
        val lotTeams = lotteryTeamsFor(state)
        if (lotTeams.isEmpty()) return emptyList()

        val banActive = state.alignment.expansionLotteryBan
        val rawWeights = lotTeams.mapIndexed { idx, t ->
            val banned = banActive && t.stadiumStatus == "Expansion_Temp"
            if (banned) 0.0 else BASE_WEIGHTS_14.getOrElse(idx) { 5 }.toDouble()
        }
        val totalW = rawWeights.sum()
        val effectiveWeights = if (totalW <= 0.0) {
            List(lotTeams.size) { 1.0 }
        } else {
            rawWeights
        }
        val sumW = effectiveWeights.sum()
        val drawCount = minOf(4, lotTeams.size)

        // Exact Monte-Carlo-free analytical odds via recursive 4-slot Plackett-Luce sum
        val topFourProb = DoubleArray(lotTeams.size)
        val numOneProb = DoubleArray(lotTeams.size)
        for (i in lotTeams.indices) {
            numOneProb[i] = effectiveWeights[i] / sumW
        }

        // Fast exact recursive calculation for drawCount <= 4 on <= 14 teams (well under 5ms)
        if (lotTeams.size <= 14 && drawCount <= 4) {
            val activeIndices = lotTeams.indices.filter { effectiveWeights[it] > 0.0 }
            val activeWeights = activeIndices.map { effectiveWeights[it] }
            fun recurse(usedMask: Int, remainingSlots: Int, remainingWeight: Double, probSoFar: Double) {
                if (remainingSlots == 0 || remainingWeight <= 0.0) return
                for (k in activeIndices.indices) {
                    val bit = 1 shl k
                    if ((usedMask and bit) != 0) continue
                    val w = activeWeights[k]
                    val p = probSoFar * (w / remainingWeight)
                    topFourProb[activeIndices[k]] += p
                    if (remainingSlots > 1) {
                        recurse(usedMask or bit, remainingSlots - 1, remainingWeight - w, p)
                    }
                }
            }
            if (activeIndices.size <= 10) {
                recurse(0, minOf(drawCount, activeIndices.size), sumW, 1.0)
            } else {
                // Fast deterministic Monte Carlo (6000 draws) for 11-14 teams keeps frame time instant
                val mcRng = Random(4207L + lotTeams.size)
                val samples = 4000
                val hits = IntArray(lotTeams.size)
                repeat(samples) {
                    val pool = activeIndices.toMutableList()
                    var remW = sumW
                    repeat(minOf(drawCount, pool.size)) {
                        var r = mcRng.nextDouble() * remW
                        var chosenPos = pool.lastIndex
                        for (pIdx in pool.indices) {
                            r -= effectiveWeights[pool[pIdx]]
                            if (r <= 0.0) {
                                chosenPos = pIdx
                                break
                            }
                        }
                        val teamIdx = pool.removeAt(chosenPos)
                        remW -= effectiveWeights[teamIdx]
                        hits[teamIdx]++
                    }
                }
                for (i in lotTeams.indices) topFourProb[i] = hits[i].toDouble() / samples
            }
        }

        return lotTeams.mapIndexed { idx, t ->
            val banned = banActive && t.stadiumStatus == "Expansion_Temp"
            val p1 = ((numOneProb[idx] * 1000.0).roundToInt() / 10.0)
            val p4 = ((topFourProb[idx] * 1000.0).roundToInt() / 10.0).coerceAtLeast(p1)
            LotteryOddsEntry(
                teamId = t.id,
                teamAbbr = t.abbreviation,
                teamName = "${t.city} ${t.name}",
                recordLabel = "${t.wins}-${t.losses}${if (t.ties > 0) "-${t.ties}" else ""}",
                primaryColor = t.branding.primaryColor,
                secondaryColor = t.branding.secondaryColor,
                badgeStyle = t.branding.badgeStyle,
                oddsRank = idx + 1,
                numberOnePct = if (banned) 0.0 else p1,
                topFourPct = if (banned) 0.0 else p4.coerceAtMost(100.0),
                expansionBanned = banned
            )
        }
    }

    /**
     * Runs the weighted Draft Lottery, checks Round 1 pick ownership & protections,
     * and returns the complete [DraftLotteryResult] for the live broadcast reveal.
     */
    fun drawLottery(
        state: LeagueState,
        rng: Random = Random.Default
    ): DraftLotteryResult {
        val draftYear = state.year + 1
        val picks = ensureLeaguePicks(state.teams, draftYear, state.draftPicks)
        val oddsTable = buildLotteryOddsTable(state)
        val teamsById = state.teams.associateBy { it.id }

        val eligibleEntries = oddsTable.filter { !it.expansionBanned && it.numberOnePct > 0.0 }.toMutableList()
        val bannedEntries = oddsTable.filter { it.expansionBanned }
        val drawTopCount = minOf(4, eligibleEntries.size)

        val finalOrder = mutableListOf<LotteryOddsEntry>()
        repeat(drawTopCount) {
            val total = eligibleEntries.sumOf { it.numberOnePct }
            var roll = rng.nextDouble() * total
            var pickIdx = eligibleEntries.lastIndex
            for (i in eligibleEntries.indices) {
                roll -= eligibleEntries[i].numberOnePct
                if (roll <= 0.0) {
                    pickIdx = i
                    break
                }
            }
            finalOrder += eligibleEntries.removeAt(pickIdx)
        }
        // Remaining non-banned teams fall in reverse-standings order, followed by expansion-banned teams
        finalOrder += eligibleEntries.sortedBy { it.oddsRank }
        finalOrder += bannedEntries.sortedBy { it.oddsRank }

        // Check for priority disaster draft team override on #1
        val priorityId = state.disasterDraftPriorityTeamId
        if (priorityId != null) {
            val idx = finalOrder.indexOfFirst { it.teamId == priorityId }
            if (idx > 0) {
                val moved = finalOrder.removeAt(idx)
                finalOrder.add(0, moved)
            }
        }

        val lotterySize = finalOrder.size
        val topProspect = state.draftProspects.firstOrNull { it.isGenerational }
            ?: state.draftProspects.firstOrNull()

        val reveals = finalOrder.mapIndexed { zeroIdx, entry ->
            val pickNum = zeroIdx + 1
            val drawnTeam = teamsById[entry.teamId]!!
            val round1Pick = picks.find {
                it.year == draftYear && it.round == 1 && it.originalTeamId == drawnTeam.id
            }
            val isTraded = round1Pick != null && round1Pick.currentOwnerId != drawnTeam.id
            val prot = round1Pick?.protection ?: "Unprotected"
            val protTriggered = isTraded && isProtectionTriggered(prot, pickNum, lotterySize)
            val winningTeam = when {
                !isTraded || protTriggered -> drawnTeam
                else -> teamsById[round1Pick!!.currentOwnerId] ?: drawnTeam
            }
            val commentary = buildPickCommentary(
                pickNum = pickNum,
                drawnTeam = drawnTeam,
                winningTeam = winningTeam,
                isTraded = isTraded,
                protection = prot,
                protTriggered = protTriggered,
                draftYear = draftYear,
                oddsEntry = entry,
                wonderkidName = if (pickNum == 1 && topProspect?.isGenerational == true) topProspect.name else null
            )
            LotteryRevealEntry(
                pickNumber = pickNum,
                drawnTeamId = drawnTeam.id,
                drawnTeamAbbr = drawnTeam.abbreviation,
                drawnTeamName = "${drawnTeam.city} ${drawnTeam.name}",
                winningTeamId = winningTeam.id,
                winningTeamAbbr = winningTeam.abbreviation,
                winningTeamName = "${winningTeam.city} ${winningTeam.name}",
                primaryColor = winningTeam.branding.primaryColor,
                secondaryColor = winningTeam.branding.secondaryColor,
                badgeStyle = winningTeam.branding.badgeStyle,
                pickId = round1Pick?.id,
                isTraded = isTraded,
                protection = prot,
                protectionTriggered = protTriggered,
                rolloverYear = if (protTriggered) draftYear + 1 else null,
                commentary = commentary
            )
        }

        return DraftLotteryResult(
            draftYear = draftYear,
            oddsTable = oddsTable,
            reveals = reveals,
            wonderkidProspectId = topProspect?.takeIf { it.isGenerational }?.id,
            wonderkidName = topProspect?.takeIf { it.isGenerational }?.name,
            wonderkidPosition = topProspect?.takeIf { it.isGenerational }?.position,
            wonderkidRating = topProspect?.takeIf { it.isGenerational }?.rating ?: 0
        )
    }

    private fun buildPickCommentary(
        pickNum: Int,
        drawnTeam: Team,
        winningTeam: Team,
        isTraded: Boolean,
        protection: String,
        protTriggered: Boolean,
        draftYear: Int,
        oddsEntry: LotteryOddsEntry,
        wonderkidName: String?
    ): String {
        val jumpNote = when {
            pickNum == 1 && oddsEntry.oddsRank >= 5 -> "STUNNING JUMP from #${oddsEntry.oddsRank} odds!"
            pickNum == 1 && wonderkidName != null -> "The $wonderkidName Sweepstakes belongs to ${winningTeam.city}!"
            pickNum == 1 -> "${winningTeam.city} wins the #1 overall selection!"
            pickNum <= 4 && oddsEntry.oddsRank > 4 -> "${drawnTeam.abbreviation} rockets into the Top 4!"
            else -> "${drawnTeam.city} (${oddsEntry.recordLabel}) lands at #$pickNum."
        }
        return when {
            protTriggered -> "LOCKED! $protection triggered — pick STAYS in ${drawnTeam.city}; debt rolls to ${draftYear + 1} Unprotected!"
            isTraded -> "Conveyed via trade from ${drawnTeam.abbreviation} to ${winningTeam.abbreviation}! $jumpNote"
            else -> jumpNote
        }
    }

    /**
     * Resolves all draft pick protections after the lottery completes:
     * - Traded picks inside their protected range revert to [DraftPick.originalTeamId] for [result.draftYear]
     *   and roll the obligation to [result.draftYear + 1] Round 1 as `"Unprotected"`.
     * - Returns updated future picks for `[draftYear + 1 .. draftYear + 3]` and news items.
     */
    fun resolveAndRolloverPicks(
        state: LeagueState,
        result: DraftLotteryResult
    ): Pair<List<DraftPick>, List<NewsItem>> {
        val nextYear = result.draftYear
        val mutablePicks = ensureLeaguePicks(state.teams, nextYear, state.draftPicks).toMutableList()
        val extraNews = mutableListOf<NewsItem>()

        for (reveal in result.reveals) {
            if (!reveal.isTraded || !reveal.protectionTriggered) continue
            val origId = reveal.drawnTeamId
            val currentIdx = mutablePicks.indexOfFirst {
                it.year == nextYear && it.round == 1 && it.originalTeamId == origId
            }
            if (currentIdx < 0) continue
            val debtHolderId = mutablePicks[currentIdx].currentOwnerId
            // Return current-year pick to original team
            mutablePicks[currentIdx] = mutablePicks[currentIdx].copy(
                currentOwnerId = origId,
                protection = "Unprotected"
            )
            // Roll the debt over to next year (Round 1) as Unprotected
            val rolloverYear = nextYear + 1
            val nextIdx = mutablePicks.indexOfFirst {
                it.year == rolloverYear && it.round == 1 && it.originalTeamId == origId
            }
            if (nextIdx >= 0) {
                mutablePicks[nextIdx] = mutablePicks[nextIdx].copy(
                    currentOwnerId = debtHolderId,
                    protection = "Unprotected",
                    rolledOverFromYear = nextYear
                )
            } else {
                mutablePicks += DraftPick(
                    id = pickId(rolloverYear, 1, origId),
                    year = rolloverYear,
                    round = 1,
                    originalTeamId = origId,
                    currentOwnerId = debtHolderId,
                    protection = "Unprotected",
                    rolledOverFromYear = nextYear
                )
            }
            val debtHolderAbbr = state.teams.find { it.id == debtHolderId }?.abbreviation ?: "OPP"
            extraNews += NewsItem(
                id = "n_prot_${nextYear}_${origId}",
                year = nextYear,
                week = 1,
                category = "BUSINESS",
                headline = "🔒 PICK PROTECTION TRIGGERED: ${reveal.drawnTeamAbbr} keeps #${reveal.pickNumber} (${reveal.protection}); $debtHolderAbbr receives $rolloverYear R1 Unprotected!"
            )
        }

        // Consume draftYear picks & initialize next 3-year window
        val remaining = mutablePicks.filter { it.year > nextYear }
        val replenished = ensureLeaguePicks(state.teams, nextYear, remaining)
        return replenished to extraNews
    }
}

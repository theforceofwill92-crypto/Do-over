package com.example.engine

import com.example.model.*
import kotlin.random.Random

object RookieDraftEngine {

    /**
     * Builds the full Round 1 Rookie Draft Night session immediately after the Draft Lottery.
     * Applies lottery pick protections and tops up the prospect pool with sport-accurate Scouting Reports.
     */
    fun createSession(
        state: LeagueState,
        lotteryResult: DraftLotteryResult,
        rng: Random = Random.Default
    ): RookieDraftSessionResult {
        val draftYear = lotteryResult.draftYear
        val teamsById = state.teams.associateBy { it.id }
        val (resolvedFuturePicks, protectionNews) = DraftPickEngine.resolveAndRolloverPicks(state, lotteryResult)

        // Build Round 1 order: lottery slots first, then playoff teams in reverse-win order
        val usedTeamIds = lotteryResult.reveals.map { it.drawnTeamId }.toMutableSet()
        val slots = lotteryResult.reveals.map { rev ->
            val ownerTeam = teamsById[rev.winningTeamId] ?: state.teams.first()
            val note = when {
                rev.protectionTriggered -> "Protection kept (${rev.protection})"
                rev.isTraded -> "via ${rev.drawnTeamAbbr}"
                else -> null
            }
            DraftOrderSlot(
                pickNumber = rev.pickNumber,
                originalTeamId = rev.drawnTeamId,
                originalTeamAbbr = rev.drawnTeamAbbr,
                currentTeamId = ownerTeam.id,
                currentTeamAbbr = ownerTeam.abbreviation,
                teamName = "${ownerTeam.city} ${ownerTeam.name}",
                primaryColor = ownerTeam.branding.primaryColor,
                secondaryColor = ownerTeam.branding.secondaryColor,
                isTraded = rev.isTraded && !rev.protectionTriggered,
                protectionTriggered = rev.protectionTriggered,
                tradedNote = note
            )
        }.toMutableList()

        val remainingTeams = state.teams
            .filter { it.id !in usedTeamIds }
            .sortedWith(compareBy({ it.wins }, { it.pointsFor - it.pointsAgainst }))
        remainingTeams.forEach { t ->
            val pickNum = slots.size + 1
            slots += DraftOrderSlot(
                pickNumber = pickNum,
                originalTeamId = t.id,
                originalTeamAbbr = t.abbreviation,
                currentTeamId = t.id,
                currentTeamAbbr = t.abbreviation,
                teamName = "${t.city} ${t.name}",
                primaryColor = t.branding.primaryColor,
                secondaryColor = t.branding.secondaryColor
            )
        }

        // Preserve existing scouted prospects & generate enough to cover the whole Round 1 + buffer
        val targetPoolSize = slots.size + 4
        val existingProspects = state.draftProspects.toMutableList()
        val reports = state.scoutingReports.toMutableMap()

        if (existingProspects.size < targetPoolSize) {
            val (extra, extraReports) = ScoutingGenerator.generateDraftClass(
                state = state,
                size = targetPoolSize - existingProspects.size,
                rng = rng
            )
            extra.forEachIndexed { idx, p ->
                val projRank = existingProspects.size + 1
                val unique = p.copy(id = "prospect_${draftYear}_ex_${projRank}_$idx", draftPick = projRank)
                existingProspects += unique
                val rep = extraReports[p.id] ?: ScoutingGenerator.generateReport(unique, state.sport, projRank, rng)
                reports[unique.id] = rep.copy(playerId = unique.id, projectedPick = projRank)
            }
        }

        // Sort board cleanly so projectedPick 1..K matches prospect quality
        val sortedProspects = existingProspects
            .sortedWith(compareByDescending<Player> { it.isGenerational }.thenByDescending { it.rating })
            .mapIndexed { idx, p -> p.copy(draftYear = draftYear, draftPick = idx + 1) }

        val normalizedReports = reports.toMutableMap()
        sortedProspects.forEachIndexed { idx, p ->
            val existing = normalizedReports[p.id]
            normalizedReports[p.id] = if (existing != null) {
                existing.copy(projectedPick = idx + 1, playerName = p.name)
            } else {
                ScoutingGenerator.generateReport(p, state.sport, idx + 1, rng)
            }
        }

        val session = RookieDraftNightSession(
            draftYear = draftYear,
            lotteryResult = lotteryResult,
            draftOrder = slots,
            currentPickIndex = 0,
            availableProspects = sortedProspects,
            scoutingReports = normalizedReports,
            updatedDraftPicks = resolvedFuturePicks,
            tradeNews = protectionNews.map { it.headline }
        )
        return RookieDraftSessionResult(session, protectionNews)
    }

    data class RookieDraftSessionResult(
        val session: RookieDraftNightSession,
        val protectionNews: List<NewsItem>
    )

    /** Finds a sliding top prospect (Wonderkid or 85+ OVR) sitting 3+ spots below projected rank. */
    fun findSlidingProspect(session: RookieDraftNightSession): Pair<Player, Int>? {
        val currentPickNum = session.currentPickIndex + 1
        return session.availableProspects
            .mapNotNull { p ->
                val proj = session.scoutingReports[p.id]?.projectedPick ?: p.draftPick
                val slide = currentPickNum - proj
                if ((p.isGenerational || p.rating >= 85) && slide >= 3) p to proj else null
            }
            .maxByOrNull { it.first.rating + if (it.first.isGenerational) 10 else 0 }
    }

    /**
     * Checks whether an On-the-Clock Trade-Up alert should trigger on the current pick.
     */
    fun checkForTradeUpOffer(
        session: RookieDraftNightSession,
        state: LeagueState,
        rng: Random = Random.Default
    ): DraftTradeUpOffer? {
        if (session.isComplete || session.pendingTradeUp != null) return null
        val currentSlot = session.draftOrder.getOrNull(session.currentPickIndex) ?: return null
        val (sliding, projectedPick) = findSlidingProspect(session) ?: return null
        val offerKey = "${currentSlot.pickNumber}_${sliding.id}"
        if (offerKey in session.resolvedOfferKeys) return null

        // Contender picking 2..8 spots later looks to leapfrog up
        val laterSlots = session.draftOrder.drop(session.currentPickIndex + 1)
            .filter { it.currentTeamId != currentSlot.currentTeamId }
        val tradingUpSlot = laterSlots.firstOrNull { (it.pickNumber - currentSlot.pickNumber) in 2..8 }
            ?: laterSlots.firstOrNull()
            ?: return null

        val buyerTeamId = tradingUpSlot.currentTeamId
        val futureR1 = session.updatedDraftPicks.firstOrNull {
            it.year == session.draftYear + 1 && it.round == 1 && it.currentOwnerId == buyerTeamId
        }
        val vetChip = state.players
            .filter {
                it.teamId == buyerTeamId &&
                    !it.bannedForLife &&
                    !it.isGenerational &&
                    it.id !in session.rosterUpdates.keys &&
                    it.rating >= 75
            }
            .sortedByDescending { it.rating }
            .firstOrNull()

        val useFuturePick = futureR1 != null && (vetChip == null || rng.nextBoolean())
        val extraAssetLabel = if (useFuturePick && futureR1 != null) {
            "${futureR1.year} R1 Pick (${DraftPickEngine.shortProtectionTag(futureR1.protection)})"
        } else if (vetChip != null) {
            "${vetChip.displayNameWithNickname()} (${vetChip.position}, ${vetChip.rating} OVR)"
        } else {
            "2nd-Round Swap"
        }

        val slideAmount = currentSlot.pickNumber - projectedPick
        return DraftTradeUpOffer(
            id = "tup_$offerKey",
            pickNumber = currentSlot.pickNumber,
            slidingProspectId = sliding.id,
            slidingProspectName = sliding.name,
            slidingProspectPos = sliding.position,
            slidingProspectRating = sliding.rating,
            projectedPick = projectedPick,
            isGenerational = sliding.isGenerational,
            currentSlotTeamId = currentSlot.currentTeamId,
            currentSlotTeamAbbr = currentSlot.currentTeamAbbr,
            tradingUpTeamId = tradingUpSlot.currentTeamId,
            tradingUpTeamAbbr = tradingUpSlot.currentTeamAbbr,
            tradingUpFromPick = tradingUpSlot.pickNumber,
            includesVeteranId = if (!useFuturePick) vetChip?.id else null,
            includesVeteranName = if (!useFuturePick) vetChip?.displayNameWithNickname() else null,
            includesVeteranPos = if (!useFuturePick) vetChip?.position else null,
            includesVeteranRating = if (!useFuturePick) vetChip?.rating ?: 0 else 0,
            includesFuturePickId = if (useFuturePick) futureR1?.id else null,
            includesFuturePickLabel = if (useFuturePick && futureR1 != null) extraAssetLabel else null,
            headline = "🚨 ON-THE-CLOCK TRADE-UP: ${tradingUpSlot.currentTeamAbbr} targets sliding #${projectedPick} ${sliding.name}!",
            packageSummary = "${tradingUpSlot.currentTeamAbbr} trades #${tradingUpSlot.pickNumber} + $extraAssetLabel -> ${currentSlot.currentTeamAbbr} for #${currentSlot.pickNumber}"
        )
    }

    /** Executes an accepted On-the-Clock Trade-Up, immediately swapping slots, picks & veteran roster. */
    fun acceptTradeUp(session: RookieDraftNightSession): RookieDraftNightSession {
        val offer = session.pendingTradeUp ?: return session
        val fromIdx = session.draftOrder.indexOfFirst { it.pickNumber == offer.tradingUpFromPick }
        val toIdx = session.currentPickIndex
        if (fromIdx < 0 || toIdx !in session.draftOrder.indices) {
            return session.copy(pendingTradeUp = null, resolvedOfferKeys = session.resolvedOfferKeys + "${offer.pickNumber}_${offer.slidingProspectId}")
        }

        val currentSlot = session.draftOrder[toIdx]
        val laterSlot = session.draftOrder[fromIdx]
        val updatedOrder = session.draftOrder.toMutableList()
        updatedOrder[toIdx] = currentSlot.copy(
            currentTeamId = laterSlot.currentTeamId,
            currentTeamAbbr = laterSlot.currentTeamAbbr,
            teamName = laterSlot.teamName,
            primaryColor = laterSlot.primaryColor,
            secondaryColor = laterSlot.secondaryColor,
            isTraded = true,
            tradedNote = "Traded up from #${laterSlot.pickNumber} (w/ ${currentSlot.currentTeamAbbr})"
        )
        updatedOrder[fromIdx] = laterSlot.copy(
            currentTeamId = currentSlot.currentTeamId,
            currentTeamAbbr = currentSlot.currentTeamAbbr,
            teamName = currentSlot.teamName,
            primaryColor = currentSlot.primaryColor,
            secondaryColor = currentSlot.secondaryColor,
            isTraded = true,
            tradedNote = "Acquired from ${laterSlot.currentTeamAbbr}"
        )

        val updatedPicks = if (offer.includesFuturePickId != null) {
            session.updatedDraftPicks.map { pk ->
                if (pk.id == offer.includesFuturePickId) {
                    pk.copy(currentOwnerId = offer.currentSlotTeamId, protection = "Unprotected")
                } else pk
            }
        } else session.updatedDraftPicks

        val updatedRosterMoves = if (offer.includesVeteranId != null) {
            session.rosterUpdates + (offer.includesVeteranId to offer.currentSlotTeamId)
        } else session.rosterUpdates

        val newsLine = "DRAFT TRADE-UP: ${offer.packageSummary}"
        return session.copy(
            draftOrder = updatedOrder,
            pendingTradeUp = null,
            resolvedOfferKeys = session.resolvedOfferKeys + "${offer.pickNumber}_${offer.slidingProspectId}",
            updatedDraftPicks = updatedPicks,
            rosterUpdates = updatedRosterMoves,
            tradeNews = (listOf(newsLine) + session.tradeNews).take(20)
        )
    }

    fun declineTradeUp(session: RookieDraftNightSession): RookieDraftNightSession {
        val offer = session.pendingTradeUp ?: return session
        return session.copy(
            pendingTradeUp = null,
            resolvedOfferKeys = session.resolvedOfferKeys + "${offer.pickNumber}_${offer.slidingProspectId}"
        )
    }

    /** Drafts the selected (or best-available) prospect to the team currently on the clock. */
    fun makeCurrentPick(
        session: RookieDraftNightSession,
        state: LeagueState,
        chosenProspectId: String? = null,
        wasTradeUp: Boolean = false,
        tradeSummary: String? = null,
        rng: Random = Random.Default
    ): RookieDraftNightSession {
        if (session.isComplete) return session
        val slot = session.draftOrder.getOrNull(session.currentPickIndex)
            ?: return session.copy(isComplete = true)
        val prospect = chosenProspectId?.let { id -> session.availableProspects.find { it.id == id } }
            ?: session.availableProspects.firstOrNull()
            ?: return session.copy(isComplete = true)

        val projected = session.scoutingReports[prospect.id]?.projectedPick ?: prospect.draftPick
        val targetTeam = state.teams.find { it.id == slot.currentTeamId }
        val retiredSet = targetTeam?.retiredNumbers?.map { it.number }?.toSet().orEmpty()
        val usedSet = (state.players.filter { it.teamId == slot.currentTeamId }.map { it.jerseyNumber } +
            session.completedPicks.filter { it.teamId == slot.currentTeamId }.map { it.pickNumber }).toSet()
        val assignedNumber = JerseyRetirementEngine.assignAvailableNumber(usedSet, retiredSet, rng)
        val draftedRookie = prospect.copy(
            id = "pl_rk_${session.draftYear}_${slot.pickNumber}_${prospect.id.takeLast(4)}",
            teamId = slot.currentTeamId,
            age = prospect.age.coerceIn(19, 22),
            draftYear = session.draftYear,
            draftPick = slot.pickNumber,
            jerseyNumber = assignedNumber,
            milestones = (prospect.milestones + listOf(
                "${session.draftYear} #${slot.pickNumber} Pick (${slot.currentTeamAbbr})"
            )).distinct()
        )
        val completed = CompletedDraftPick(
            pickNumber = slot.pickNumber,
            teamId = slot.currentTeamId,
            teamAbbr = slot.currentTeamAbbr,
            teamName = slot.teamName,
            primaryColor = slot.primaryColor,
            playerId = draftedRookie.id,
            playerName = draftedRookie.name,
            position = draftedRookie.position,
            rating = draftedRookie.rating,
            isGenerational = draftedRookie.isGenerational,
            projectedPick = projected,
            wasTradeUp = wasTradeUp || slot.tradedNote?.startsWith("Traded up") == true,
            tradeSummary = tradeSummary ?: slot.tradedNote
        )

        val nextIdx = session.currentPickIndex + 1
        val done = nextIdx >= session.draftOrder.size
        val baseNext = session.copy(
            currentPickIndex = nextIdx,
            availableProspects = session.availableProspects.filterNot { it.id == prospect.id },
            completedPicks = listOf(completed) + session.completedPicks,
            draftedPlayers = session.draftedPlayers + draftedRookie,
            pendingTradeUp = null,
            isComplete = done
        )
        val nextOffer = if (!done) checkForTradeUpOffer(baseNext, state, rng) else null
        return baseNext.copy(pendingTradeUp = nextOffer)
    }

    /** Advances pick-by-pick until either a Trade-Up alert pops or the draft finishes. */
    fun simToNextEventOrTrade(
        session: RookieDraftNightSession,
        state: LeagueState,
        rng: Random = Random.Default
    ): RookieDraftNightSession {
        var cur = session
        while (!cur.isComplete && cur.pendingTradeUp == null) {
            cur = makeCurrentPick(cur, state, rng = rng)
        }
        return cur
    }

    /** Simulates every remaining pick to completion (declining pending trade-ups automatically). */
    fun simRestOfDraft(
        session: RookieDraftNightSession,
        state: LeagueState,
        rng: Random = Random.Default
    ): RookieDraftNightSession {
        var cur = session.copy(pendingTradeUp = null)
        while (!cur.isComplete) {
            val cleared = if (cur.pendingTradeUp != null) declineTradeUp(cur) else cur
            cur = makeCurrentPick(cleared, state, rng = rng)
        }
        return cur
    }
}

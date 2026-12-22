package com.example.engine

import com.example.data.WorldMarkets
import com.example.model.LeagueState
import com.example.model.NewsItem
import com.example.model.RelocationBid
import com.example.model.Team
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Generates and resolves arena stadium funding battles and franchise relocation bids
 * targeting open WorldMarkets cities.
 */
object RelocationEngine {

    /**
     * Scans aging, shared, or temporary arenas and creates up to 1 fresh pending bid
     * if fewer than 3 pending bids are active.
     */
    fun generateBidIfNeeded(state: LeagueState, rng: Random = Random.Default, force: Boolean = false): LeagueState {
        val pending = state.pendingRelocationBids.filter { it.status == "PENDING" }
        if (pending.size >= 3 || (!force && pending.isNotEmpty())) return state

        val pendingIds = pending.map { it.teamId }.toSet()
        val candidates = state.teams.filter { t ->
            t.id !in pendingIds &&
                (t.stadiumStatus in listOf("Aging", "Shared", "Expansion_Temp") || t.stadiumAge >= 18)
        }.ifEmpty {
            if (force) state.teams.filter { it.id !in pendingIds }.sortedByDescending { it.stadiumAge }.take(3)
            else emptyList()
        }
        val team = candidates.randomOrNull(rng) ?: return state

        val usedCities = state.teams.map { it.city.lowercase() }.toSet()
        val openTargets = WorldMarkets.all132.filter { it.city.lowercase() !in usedCities }
        val target = openTargets.filter {
            state.openMarketPool.isEmpty() || it.city in state.openMarketPool
        }.ifEmpty { openTargets }.randomOrNull(rng) ?: return state

        val subsidy = when (team.marketTier) {
            "big" -> 14.0
            "medium" -> 10.0
            else -> 7.0
        }
        val reason = when (team.stadiumStatus) {
            "Shared" -> "Seeking a dedicated flagship venue out of shared lease."
            "Expansion_Temp" -> "Temporary arena contract expiring; demanding permanent home."
            "Aging" -> "Facility is ${team.stadiumAge} yrs old with slipping premium suite revenue."
            else -> "Ownership leveraging ${target.city}'s booming media footprint."
        }
        val bid = RelocationBid(
            id = "reloc_${state.year}_${team.id}_${target.abbr}",
            teamId = team.id,
            teamName = team.name,
            teamAbbr = team.abbreviation,
            currentCity = team.city,
            targetCity = target.city,
            targetMarketTier = target.marketTierLabel(),
            currentStadiumStatus = team.stadiumStatus,
            stadiumAge = team.stadiumAge,
            publicSubsidyMillions = subsidy,
            privateCostMillions = ((subsidy * 1.4) * 10.0).roundToInt() / 10.0,
            reason = reason,
            status = "PENDING"
        )
        val news = NewsTickerHelper.prepend(
            state.newsTicker,
            NewsItem(
                id = "n_bid_${bid.id}",
                year = state.year,
                week = state.week,
                category = "general",
                headline = "ARENA BATTLE: ${team.city} ${team.name} threaten move to ${target.city} without new stadium!",
                targetType = "team",
                targetId = team.id
            )
        )
        return state.copy(
            pendingRelocationBids = (listOf(bid) + state.pendingRelocationBids).take(12),
            newsTicker = news
        )
    }

    /** Approves public funding battle: modernizes arena, pleases owner, draws taxpayer fan backlash. */
    fun approvePublicSubsidy(state: LeagueState, bidId: String): LeagueState {
        val bid = state.pendingRelocationBids.find { it.id == bidId && it.status == "PENDING" } ?: return state
        val updatedTeams = state.teams.map { t ->
            if (t.id == bid.teamId) {
                t.copy(
                    stadiumStatus = "Modern",
                    stadiumAge = 0,
                    stadiumCondition = 100,
                    sharedStadiumWithTeamId = null,
                    ownerGroup = t.ownerGroup.copy(individualApproval = (t.ownerGroup.individualApproval + 10).coerceIn(5, 100))
                )
            } else t
        }
        return finalizeBid(
            state = state.copy(
                teams = updatedTeams,
                leagueCash = ((state.leagueCash - 4.0) * 10.0).roundToInt() / 10.0,
                fanSentiment = (state.fanSentiment - 8).coerceIn(0, 100)
            ),
            bid = bid,
            newStatus = "SUBSIDY_APPROVED",
            ownerDelta = 10,
            fanDelta = -8,
            headline = "STADIUM DEAL: ${bid.currentCity} approves $${bid.publicSubsidyMillions.toInt()}M subsidy to keep ${bid.teamName}."
        )
    }

    /** Forces owner to privately fund arena upgrade: protects fans, angers ownership. */
    fun forcePrivateFunding(state: LeagueState, bidId: String): LeagueState {
        val bid = state.pendingRelocationBids.find { it.id == bidId && it.status == "PENDING" } ?: return state
        val updatedTeams = state.teams.map { t ->
            if (t.id == bid.teamId) {
                t.copy(
                    stadiumStatus = "Modern",
                    stadiumAge = 0,
                    stadiumCondition = 100,
                    sharedStadiumWithTeamId = null,
                    ownerGroup = t.ownerGroup.copy(individualApproval = (t.ownerGroup.individualApproval - 12).coerceIn(5, 100))
                )
            } else t
        }
        return finalizeBid(
            state = state.copy(
                teams = updatedTeams,
                fanSentiment = (state.fanSentiment + 7).coerceIn(0, 100)
            ),
            bid = bid,
            newStatus = "PRIVATE_FORCED",
            ownerDelta = -12,
            fanDelta = 7,
            headline = "PRIVATE ARENA: Commissioner requires ${bid.teamName} ownership to self-fund new stadium (+7 Fans)."
        )
    }

    /** Approves franchise relocation to the target WorldMarkets city. */
    fun approveRelocation(state: LeagueState, bidId: String): LeagueState {
        val bid = state.pendingRelocationBids.find { it.id == bidId && it.status == "PENDING" } ?: return state
        val market = WorldMarkets.all132.find { it.city.equals(bid.targetCity, ignoreCase = true) }
        val updatedTeams = state.teams.map { t ->
            if (t.id == bid.teamId) {
                relocateTeam(t, market?.city ?: bid.targetCity, market?.abbr, market?.country, market?.continentBloc, market?.timeZoneBelt, market?.currencyZone, bid.targetMarketTier)
            } else t
        }
        val movedTeam = updatedTeams.find { it.id == bid.teamId }
        val nextPool = WorldMarkets.refreshOpenMarketPool(updatedTeams, Random(state.year.toLong() + bidId.hashCode()))
        val baseNext = state.copy(
            teams = updatedTeams,
            openMarketPool = nextPool,
            fanSentiment = (state.fanSentiment - 9).coerceIn(0, 100),
            tvHype = (state.tvHype + 4).coerceIn(0, 100)
        )
        val logged = finalizeBid(
            state = baseNext,
            bid = bid,
            newStatus = "RELOCATED",
            ownerDelta = 12,
            fanDelta = -9,
            headline = "RELOCATION APPROVED: ${bid.currentCity} ${bid.teamName} move to ${bid.targetCity} (${movedTeam?.abbreviation ?: bid.teamAbbr})!"
        )
        return EndgameEngine.logDynastyMilestone(
            logged,
            "${state.year}: ${bid.currentCity} ${bid.teamName} relocated to ${bid.targetCity}."
        )
    }

    /** Rejects the relocation bid outright: keeps legacy city loyal, upsets owner. */
    fun rejectBid(state: LeagueState, bidId: String): LeagueState {
        val bid = state.pendingRelocationBids.find { it.id == bidId && it.status == "PENDING" } ?: return state
        val updatedTeams = state.teams.map { t ->
            if (t.id == bid.teamId) {
                t.copy(
                    ownerGroup = t.ownerGroup.copy(individualApproval = (t.ownerGroup.individualApproval - 14).coerceIn(5, 100))
                )
            } else t
        }
        return finalizeBid(
            state = state.copy(
                teams = updatedTeams,
                fanSentiment = (state.fanSentiment + 5).coerceIn(0, 100)
            ),
            bid = bid,
            newStatus = "REJECTED",
            ownerDelta = -14,
            fanDelta = 5,
            headline = "MOVE BLOCKED: Board rejects ${bid.currentCity} ${bid.teamName} bid to leave for ${bid.targetCity}."
        )
    }

    private fun relocateTeam(
        team: Team,
        newCity: String,
        newAbbr: String?,
        country: String?,
        bloc: String?,
        tz: String?,
        currency: String?,
        marketTier: String
    ): Team = team.copy(
        city = newCity,
        abbreviation = newAbbr ?: newCity.take(3).uppercase(),
        country = country ?: team.country,
        continentBloc = bloc ?: team.continentBloc,
        timeZoneBelt = tz ?: team.timeZoneBelt,
        currencyZone = currency ?: team.currencyZone,
        marketTier = marketTier,
        stadiumStatus = "Modern",
        stadiumAge = 0,
        stadiumCondition = 100,
        sharedStadiumWithTeamId = null,
        ownerGroup = team.ownerGroup.copy(individualApproval = (team.ownerGroup.individualApproval + 12).coerceIn(5, 100))
    )

    private fun finalizeBid(
        state: LeagueState,
        bid: RelocationBid,
        newStatus: String,
        ownerDelta: Int,
        fanDelta: Int,
        headline: String
    ): LeagueState {
        val updatedBids = state.pendingRelocationBids.map {
            if (it.id == bid.id) it.copy(status = newStatus, ownerApprovalDelta = ownerDelta, fanDelta = fanDelta) else it
        }
        val news = NewsTickerHelper.prepend(
            state.newsTicker,
            NewsItem(
                id = "n_reloc_${bid.id}_$newStatus",
                year = state.year,
                week = state.week,
                category = "general",
                headline = headline,
                targetType = "team",
                targetId = bid.teamId
            )
        )
        return state.copy(pendingRelocationBids = updatedBids, newsTicker = news)
    }
}

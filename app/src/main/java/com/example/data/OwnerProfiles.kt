package com.example.data

import com.example.model.OwnerGroup
import com.example.model.OwnerVoteTally
import com.example.model.RuleProposal
import com.example.model.Team
import kotlin.random.Random

object OwnerProfiles {
    val structures: List<String> = listOf(
        "Sole Billionaire",
        "Corporate Syndicate",
        "Family Trust"
    )

    val personalities: List<String> = listOf(
        "Win-Now",
        "Penny-Pincher",
        "Traditionalist",
        "Global Mogul"
    )

    private val ownerPrefixes = listOf(
        "Vance", "Sterling", "Mercer", "Kensington", "Vanguard", "Summit",
        "Bramwell", "Caldwell", "Apex", "Harbor", "Meridian", "Halcyon",
        "Thornton", "Crown", "Pacific", "Liberty", "Legacy", "Ironwood"
    )

    private val ownerSuffixes = mapOf(
        "Sole Billionaire" to listOf("Capital Group", "Holdings", "Enterprises", "Ventures"),
        "Corporate Syndicate" to listOf("Sports Consortium", "Media Partners", "Global Group", "Athletic Syndicate"),
        "Family Trust" to listOf("Family Trust", "Heritage Ownership", "Athletic Estate", "Dynasty Trust")
    )

    fun generateOwnerGroup(city: String, marketTier: String, index: Int, rng: Random): OwnerGroup {
        val structure = structures[index % structures.size]
        val personality = when {
            marketTier == "big" && rng.nextFloat() < 0.45f -> "Global Mogul"
            marketTier == "small" && rng.nextFloat() < 0.45f -> "Penny-Pincher"
            structure == "Family Trust" && rng.nextFloat() < 0.55f -> "Traditionalist"
            else -> personalities.random(rng)
        }
        val prefix = ownerPrefixes[(index * 3 + rng.nextInt(ownerPrefixes.size)) % ownerPrefixes.size]
        val suffix = ownerSuffixes[structure].orEmpty().random(rng)
        val displayPrefix = if (rng.nextBoolean()) prefix else city.substringBefore(" ")
        return OwnerGroup(
            name = "$displayPrefix $suffix",
            structure = structure,
            personality = personality,
            individualApproval = (60 + rng.nextInt(-5, 11)).coerceIn(40, 85)
        )
    }

    /**
     * Votes on a Rules Committee proposal using each owner's personality and approval.
     */
    fun tallyRuleVote(teams: List<Team>, proposal: RuleProposal): OwnerVoteTally {
        var yes = 0
        var no = 0
        teams.forEach { t ->
            val p = t.ownerGroup.personality
            val score = when {
                p in proposal.favoredPersonalities -> 2
                p in proposal.opposedPersonalities -> -2
                p == "Global Mogul" && proposal.tvHypeMod >= 3 -> 1
                p == "Penny-Pincher" && proposal.injuryRiskMod < 1.0 -> 1
                p == "Traditionalist" && proposal.scope == "sport" && proposal.tvHypeMod >= 4 -> -1
                else -> if (t.ownerGroup.individualApproval >= 62) 1 else -1
            }
            if (score >= 0) yes++ else no++
        }
        val passed = yes > no
        return OwnerVoteTally(
            yesVotes = yes,
            noVotes = no,
            passed = passed,
            summary = "$yes YES – $no NO (${if (passed) "Projected Pass" else "Projected Fail"})"
        )
    }

    /**
     * Votes on a Stadium Deal (public subsidy vs private financing) using owner personalities.
     */
    fun evaluateStadiumDealVote(teams: List<Team>, requiresLeagueSubsidy: Boolean): OwnerVoteTally {
        var yes = 0
        var no = 0
        teams.forEach { t ->
            val support = when (t.ownerGroup.personality) {
                "Win-Now" -> true
                "Global Mogul" -> true
                "Penny-Pincher" -> !requiresLeagueSubsidy
                "Traditionalist" -> !requiresLeagueSubsidy || t.marketTier == "small"
                else -> t.ownerGroup.individualApproval >= 60
            }
            if (support) yes++ else no++
        }
        val passed = yes > no
        return OwnerVoteTally(
            yesVotes = yes,
            noVotes = no,
            passed = passed,
            summary = "$yes YES – $no NO (${if (passed) "Approved" else "Blocked"})"
        )
    }
}

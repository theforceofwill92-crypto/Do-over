package com.example.data

import com.example.model.NamingRightsDeal
import com.example.model.SponsorDeal
import com.example.model.SportsConfig
import kotlin.random.Random

object SatiricalBrandGenerator {

    private val apparelPrefixes = listOf("SweatFlex", "AeroJock", "LaceUp", "KnitTech", "UltraCleat", "BlingStitch")
    private val beveragePrefixes = listOf("TurboFizz", "ElectraGulp", "MegaHops", "HyperCaffe", "SeltzerBomb", "HydroSurge")
    private val techPrefixes = listOf("SynergyCloud", "QuantumBuzz", "CryptoMetrics", "OmniWidget", "HyperScale", "MetaGaze")
    private val bettingPrefixes = listOf("ParlayPal", "YOLOOdds", "LockItIn", "CashOutKing", "PropShark", "VegasPulse")
    private val suffixes = listOf("Corp", "Labs", "Global", "Pro", "Interactive", "Holdings", "Direct")

    private val civicNames = listOf("First Metro Trust", "Liberty Civic Bank", "Harbor Mutual", "Heritage Insurance")
    private val corpNames = listOf("Apex Freight", "Continental Telecom", "Summit Energy", "Pinnacle Motors")
    private val startupNames = listOf("MoonCoin Exchange", "HyperVibe AI", "RugPull Cloud", "NFT Arenaverse", "QuantumBucks")

    fun generateNamingRightsCatalog(city: String, rng: Random = Random.Default): List<NamingRightsDeal> {
        val civic = "${city.split(" ").first()} ${civicNames.random(rng)} Field"
        val corp = "${corpNames.random(rng)} Center"
        val startup = "${startupNames.random(rng)} Dome"
        return listOf(
            NamingRightsDeal(
                id = "nr_t1_${System.currentTimeMillis()}",
                tier = 1,
                sponsorName = civic,
                annualRevenueMillions = 2.0,
                yearsRemaining = 6,
                bankruptcyScandalRisk = 0.0
            ),
            NamingRightsDeal(
                id = "nr_t2_${System.currentTimeMillis()}",
                tier = 2,
                sponsorName = corp,
                annualRevenueMillions = 5.0,
                yearsRemaining = 5,
                bankruptcyScandalRisk = 0.0
            ),
            NamingRightsDeal(
                id = "nr_t3_${System.currentTimeMillis()}",
                tier = 3,
                sponsorName = startup,
                annualRevenueMillions = 11.0,
                yearsRemaining = 4,
                bankruptcyScandalRisk = 0.20
            )
        )
    }

    fun generateSponsorSlate(rng: Random = Random.Default): List<SponsorDeal> {
        val rules = SportsConfig.availableRules.map { it.id }
        val categories = listOf("apparel", "beverage", "tech", "betting")
        val deals = mutableListOf<SponsorDeal>()
        categories.forEachIndexed { idx, cat ->
            val pool = when (cat) {
                "apparel" -> apparelPrefixes
                "beverage" -> beveragePrefixes
                "tech" -> techPrefixes
                else -> bettingPrefixes
            }
            val stdBrand = "${pool.random(rng)} ${suffixes.random(rng)}"
            val highBrand = "${pool.filterNot { stdBrand.startsWith(it) }.random(rng)} ${suffixes.random(rng)}"
            val baseStdPay = if (cat == "betting") 26.0 else 11.0 + idx * 2.0
            val baseHighPay = if (cat == "betting") 40.0 else 20.0 + idx * 2.5
            val demandedRule = rules[(idx + rng.nextInt(rules.size)) % rules.size]

            deals += SponsorDeal(
                id = "sat_${cat}_std_${rng.nextInt(1000, 9999)}",
                category = cat,
                brandName = stdBrand,
                annualValueMillions = baseStdPay,
                minSponsorTrust = 40,
                scandalMultiplier = if (cat == "betting") 3 else 1,
                tier = "standard",
                ruleDemandId = null
            )
            deals += SponsorDeal(
                id = "sat_${cat}_high_${rng.nextInt(1000, 9999)}",
                category = cat,
                brandName = highBrand,
                annualValueMillions = baseHighPay,
                minSponsorTrust = 58,
                scandalMultiplier = if (cat == "betting") 3 else 1,
                tier = "high",
                ruleDemandId = demandedRule
            )
        }
        return deals
    }
}

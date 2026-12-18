package com.example.data

import com.example.engine.SportsTalkTickerEngine
import com.example.model.ActiveCrisis
import com.example.model.LeagueState
import kotlin.random.Random

object CrisisBatchBCatalog {

    val allBatchBKeys: List<BatchACrisisMeta> = listOf(
        BatchACrisisMeta("extended_netting", "Extended Safety Netting", "Safety / Venues", "Sport-adaptive spectator injury, VIP sightline pushback & retrofit mandate."),
        BatchACrisisMeta("promotion_catastrophe", "Promotion Catastrophe", "Venues / Chaos", "5-Cent Brew / Bonfire Night field invasion, box-score forfeit & permit bailout."),
        BatchACrisisMeta("fraudulent_owner", "Fraudulent Owner", "Ownership / Crime", "Bounced payroll wires, -$25M League Receivership & $50M escrow reform."),
        BatchACrisisMeta("tiny_college_arena", "4,600-Seat College Gym", "Venues / Optics", "Visiting stars refuse to play, $20M arena bridge loan vs. relocation."),
        BatchACrisisMeta("load_management_strike", "Load Management Strike", "TV / Talent", "Healthy MVP sits prime-time, fake soreness checks & 65-Game Award Rule."),
        BatchACrisisMeta("bountygate_scandal", "Bountygate Audio Leak", "Discipline / Safety", "Cash-for-injury bounty tapes, Union appeal & zero-tolerance clubhouse audits."),
        BatchACrisisMeta("blown_call_override", "Blown Call Executive Override", "Officiating / TV", "Botched historic ending, Executive Override vs. Human Element & Sky Judge."),
        BatchACrisisMeta("concussion_science_arc", "Concussion Science Arc", "Player Health", "Independent spotters, short-rest trauma & helmet tech (-30% injury rate)."),
        BatchACrisisMeta("replacement_refs", "Replacement Refs Strike", "Labor / Officiating", "Ref pension strike, Fail Mary prime-time blunder & Central Replay Center."),
        BatchACrisisMeta("party_yacht_scandal", "Bye-Week Party Yacht", "PR / Sponsors", "8 contenders in viral yacht photos, sponsor freeze & personal conduct vote."),
        BatchACrisisMeta("superteam_tampering", "Superteam Tampering", "Cap / Parity", "3-star TV pay-cut collusion, pick stripping & Supermax vs. Second-Apron Tax."),
        BatchACrisisMeta("ped_record_scandal", "PED Record Scandal", "Integrity / Records", "Bio-lab raid on 18 stars, Congressional subpoena & voided [TAINTED*] records."),
        BatchACrisisMeta("disaster_draft", "Disaster Draft (Solemn)", "Emergency Protocol", "Solemn tribute muting tabloids, $15M relief & 1-player-cap Restocking Draft."),
        BatchACrisisMeta("medical_emergency", "On-Field Medical Emergency", "Emergency Protocol", "Live cardiac collapse, solemn ticker mute, ICU care & AED safety mandate.")
    )

    private val keySet: Set<String> = allBatchBKeys.map { it.key }.toSet()

    fun isBatchBKey(key: String): Boolean = key in keySet

    fun triggerBatchBCrisis(
        key: String,
        act: Int = 1,
        state: LeagueState,
        contextData: String = "",
        rng: Random = Random.Default
    ): Pair<LeagueState, ActiveCrisis> {
        val crisis = buildAct(key, act, state, contextData, rng)
        var prepared = state
        if (key == "disaster_draft" || key == "medical_emergency") {
            val tributeLine = if (key == "disaster_draft") {
                "All league broadcasts and social wires stand united in mourning and solemn support."
            } else {
                "Prayers and solidarity across the entire league following tonight's on-field medical emergency."
            }
            prepared = SportsTalkTickerEngine.recordEvent(
                prepared.copy(solemnNewsMuted = true),
                "SOLEMN",
                tributeLine,
                rng
            )
        } else if (key == "blown_call_override" && act == 1 && crisis.affectedGameId != null) {
            prepared = CrisisBatchBChaos.injectBoxScoreEventNote(
                state = prepared,
                gameId = crisis.affectedGameId,
                note = "OFFICIATING DISPUTE: Final-second call overturned historic shutout/berth; League HQ reviewing executive override."
            )
        } else if (key == "replacement_refs" && act == 2 && crisis.affectedGameId != null) {
            prepared = CrisisBatchBChaos.injectBoxScoreEventNote(
                state = prepared,
                gameId = crisis.affectedGameId,
                note = "REPLACEMENT REF BOTCH: Simultaneous conflicting signals decided final play in prime time."
            )
        }
        return prepared to crisis
    }

    fun buildAct(
        key: String,
        act: Int,
        state: LeagueState,
        contextData: String = "",
        rng: Random = Random.Default
    ): ActiveCrisis = when (key) {
        "extended_netting" -> CrisisBatchBSafety.buildExtendedNetting(act, state, contextData)
        "concussion_science_arc" -> CrisisBatchBSafety.buildConcussionScienceArc(act, state, contextData)
        "bountygate_scandal" -> CrisisBatchBSafety.buildBountygateScandal(act, state, contextData)
        "promotion_catastrophe" -> CrisisBatchBChaos.buildPromotionCatastrophe(act, state, contextData)
        "fraudulent_owner" -> CrisisBatchBChaos.buildFraudulentOwner(act, state, contextData)
        "tiny_college_arena" -> CrisisBatchBChaos.buildTinyCollegeArena(act, state, contextData)
        "blown_call_override" -> CrisisBatchBOfficiating.buildBlownCallOverride(act, state, contextData)
        "replacement_refs" -> CrisisBatchBOfficiating.buildReplacementRefs(act, state, contextData)
        "load_management_strike" -> CrisisBatchBOfficiating.buildLoadManagementStrike(act, state, contextData)
        "party_yacht_scandal" -> CrisisBatchBTalentRules.buildPartyYachtScandal(act, state, contextData)
        "superteam_tampering" -> CrisisBatchBTalentRules.buildSuperteamTampering(act, state, contextData)
        "ped_record_scandal" -> CrisisBatchBTalentRules.buildPedRecordScandal(act, state, contextData)
        "disaster_draft" -> CrisisBatchBSolemn.buildDisasterDraft(act, state, contextData)
        "medical_emergency" -> CrisisBatchBSolemn.buildMedicalEmergency(act, state, contextData)
        else -> CrisisBatchBSafety.buildExtendedNetting(act, state, contextData)
    }

    fun evaluateWeeklyBatchBCrisis(state: LeagueState, rng: Random): Pair<LeagueState, ActiveCrisis>? {
        if (state.activeCrisis != null || state.week < 2) return null
        if (rng.nextDouble() >= 0.12) return null

        val hasBox = state.schedule.any { it.played && it.boxScore != null }
        val candidates = mutableListOf(
            "extended_netting",
            "concussion_science_arc",
            "bountygate_scandal",
            "fraudulent_owner",
            "load_management_strike",
            "party_yacht_scandal",
            "superteam_tampering",
            "ped_record_scandal"
        )
        if (hasBox) {
            candidates += "promotion_catastrophe"
            candidates += "blown_call_override"
            if ("automated_officiating" !in state.alignment.leagueRules && !state.centralReplayCenterActive) {
                candidates += "replacement_refs"
            }
        }
        if (state.teams.any { it.stadiumStatus == "Aging" || it.stadiumStatus == "Expansion_Temp" }) {
            candidates += "tiny_college_arena"
        }
        // Rare solemn triggers (~2% of rolls when conditions allow)
        if (rng.nextDouble() < 0.04 && hasBox) {
            candidates += if (rng.nextBoolean()) "medical_emergency" else "disaster_draft"
        }

        val chosen = candidates.random(rng)
        return triggerBatchBCrisis(chosen, 1, state, "", rng)
    }
}

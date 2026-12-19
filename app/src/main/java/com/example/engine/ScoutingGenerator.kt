package com.example.engine

import com.example.model.*
import java.util.Locale
import kotlin.random.Random

object ScoutingGenerator {

    private val strengths = listOf(
        "Elite closing speed & transition burst",
        "High-pressure clutch composure in late moments",
        "Relentless off-ball motor and conditioning",
        "Advanced spatial IQ and anticipation",
        "Rare size-to-agility mismatch profile",
        "Instant locker-room leadership presence"
    )

    private val redFlags = listOf(
        "Minor durability history in lower body",
        "Inconsistent focus during blowout games",
        "Needs refinement against elite tactical schemes",
        "High usage expectations from representation",
        "Raw footwork requiring Year 1 patience",
        "Foul/penalty discipline still developing"
    )

    private val compsBySport = mapOf(
        "football" to listOf("Prime Field General", "Two-Way Shutdown Icon", "YAC Bulldozer", "Sideline Eraser"),
        "basketball" to listOf("Point-Forward Engine", "3-and-D Wing Prototype", "Rim-Running Force", "Microwave Scorer"),
        "baseball" to listOf("Five-Tool Phenom", "High-Spin Ace", "Middle-Order Masher", "Gold-Glove Sparkplug"),
        "hockey" to listOf("200-Foot Center", "Puck-Moving Blueliner", "Sniper Winger", "Vezina-Caliber Wall"),
        "soccer" to listOf("Box-to-Box Maestro", "Inverted Winger", "Ball-Playing Sweeper", "Clinical Poacher")
    )

    fun generateDraftClass(
        state: LeagueState,
        size: Int = 8,
        rng: Random = Random.Default
    ): Pair<List<Player>, Map<String, ScoutingReport>> {
        val sportMeta = SportsConfig.sports[state.sport] ?: SportsConfig.sports.getValue("football")
        val nextYear = state.year + 1
        val prospects = mutableListOf<Player>()
        val reports = mutableMapOf<String, ScoutingReport>()

        for (i in 0 until size) {
            val isGen = (i == 0 && rng.nextDouble() < 0.25)
            val rating = when {
                isGen -> rng.nextInt(88, 95)
                i < 2 -> rng.nextInt(81, 88)
                i < 5 -> rng.nextInt(74, 82)
                else -> rng.nextInt(68, 76)
            }
            val pos = sportMeta.positions[i % sportMeta.positions.size]
            val p = LeagueGenerator.generatePlayer(
                id = "prospect_${nextYear}_${i + 1}",
                teamId = "DRAFT",
                position = pos,
                rating = rating,
                isGenerational = isGen,
                playerMakeup = state.playerMakeup,
                currentYear = nextYear,
                rng = rng,
                slotIndex = i
            ).copy(
                age = rng.nextInt(19, 22),
                draftYear = nextYear,
                draftPick = i + 1
            )
            prospects += p
            reports[p.id] = generateReport(p, state.sport, i + 1, rng)
        }
        return prospects to reports
    }

    fun generateReport(
        player: Player,
        sport: String,
        projectedPick: Int,
        rng: Random = Random.Default
    ): ScoutingReport {
        val grade = when {
            player.isGenerational || player.rating >= 88 -> "A+ (Generational)"
            player.rating >= 83 -> "A (All-Star Upside)"
            player.rating >= 77 -> "B+ (Starter Ready)"
            player.rating >= 72 -> "B (High-Upside Rotation)"
            else -> "C+ (Developmental)"
        }
        val measurables = when (sport) {
            "football" -> listOf(
                ScoutingMeasurable("40-Yard Dash", String.format(Locale.US, "%.2fs", 4.32 + rng.nextDouble() * 0.42)),
                ScoutingMeasurable("Arm Talent", "${(player.rating - 4 + rng.nextInt(0, 10)).coerceIn(65, 99)}"),
                ScoutingMeasurable("Football IQ", "${(player.rating - 3 + rng.nextInt(0, 9)).coerceIn(65, 99)}")
            )
            "basketball" -> listOf(
                ScoutingMeasurable("Wingspan", "${rng.nextInt(6, 7)}'${rng.nextInt(4, 11)}\""),
                ScoutingMeasurable("3PT Range", "${(player.rating - 5 + rng.nextInt(0, 11)).coerceIn(60, 99)}"),
                ScoutingMeasurable("Motor", "${(player.rating - 2 + rng.nextInt(0, 9)).coerceIn(65, 99)}")
            )
            "baseball" -> listOf(
                ScoutingMeasurable("Fastball Velo", "${rng.nextInt(91, 102)} mph"),
                ScoutingMeasurable("Exit Velo", "${rng.nextInt(104, 117)} mph"),
                ScoutingMeasurable("Plate Discipline", "${(player.rating - 4 + rng.nextInt(0, 10)).coerceIn(60, 99)}")
            )
            "hockey" -> listOf(
                ScoutingMeasurable("Skating Edgework", "${(player.rating - 3 + rng.nextInt(0, 10)).coerceIn(65, 99)}"),
                ScoutingMeasurable("Shot Release", "${(player.rating - 4 + rng.nextInt(0, 10)).coerceIn(65, 99)}"),
                ScoutingMeasurable("Physicality", "${(player.rating - 6 + rng.nextInt(0, 12)).coerceIn(60, 99)}")
            )
            "soccer" -> listOf(
                ScoutingMeasurable("Pace", "${(player.rating - 3 + rng.nextInt(0, 10)).coerceIn(68, 99)}"),
                ScoutingMeasurable("xG / 90", String.format(Locale.US, "%.2f", 0.25 + rng.nextDouble() * 0.65)),
                ScoutingMeasurable("Vision", "${(player.rating - 4 + rng.nextInt(0, 10)).coerceIn(64, 99)}")
            )
            else -> listOf(
                ScoutingMeasurable("Athleticism", "${player.rating}"),
                ScoutingMeasurable("IQ", "${player.rating - 2}"),
                ScoutingMeasurable("Durability", "82")
            )
        }
        val comps = compsBySport[sport] ?: compsBySport.getValue("football")
        return ScoutingReport(
            playerId = player.id,
            playerName = player.name,
            position = player.position,
            projectedPick = projectedPick,
            potentialGrade = grade,
            measurables = measurables,
            proComparison = comps.random(rng),
            strength = strengths.random(rng),
            redFlag = if (player.isGenerational) "Sky-high media expectations" else redFlags.random(rng)
        )
    }
}

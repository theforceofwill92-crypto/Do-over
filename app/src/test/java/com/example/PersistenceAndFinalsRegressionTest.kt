package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.LeaguePersistence
import com.example.engine.LeagueGenerator
import com.example.engine.PostseasonEngine
import com.example.engine.SimEngine
import com.example.model.LeagueState
import com.example.model.ScheduledGame
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PersistenceAndFinalsRegressionTest {

    private fun sampleLeague(name: String = "Test Pro League", slot: String = "slot_1"): LeagueState =
        LeagueGenerator.createNewLeague(
            commissionerName = "Alex Vance",
            leagueName = name,
            sport = "basketball",
            playerMakeup = "mixed",
            eraId = "modern_streaming",
            archetype = "diplomat",
            seed = 123L,
            customTeamCount = 8
        ).copy(activeSaveSlotId = slot)

    @Test
    fun `atomic save writes slot index and pointer without leaving tmp or legacy file`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val filesDir = context.filesDir
        filesDir.listFiles()?.forEach { it.deleteRecursively() }

        val persistence = LeaguePersistence(context)
        val league = sampleLeague("Metro Hoops", "slot_2")

        val result = persistence.saveLeagueToSlot("slot_2", league)
        assertTrue(result.isSuccess)
        val slots = result.getOrThrow()
        assertEquals(1, slots.size)
        assertEquals("slot_2", slots.first().slotId)
        assertTrue(slots.first().isActive)
        assertEquals("slot_2", persistence.getActiveSlotId())

        assertTrue(File(filesDir, "leagueSave_slot_2.json").exists())
        assertTrue(File(filesDir, "activeSaveSlotId.txt").exists())
        assertFalse(File(filesDir, "leagueSave_slot_2.json.tmp").exists())
        assertFalse(File(filesDir, "activeLeagueSave.json").exists())

        val reloaded = persistence.loadActiveLeague()
        assertNotNull(reloaded)
        assertEquals("Metro Hoops", reloaded!!.leagueName)
        assertEquals("slot_2", reloaded.activeSaveSlotId)
    }

    @Test
    fun `save failure returns Result failure and leaves active pointer and index unchanged`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val filesDir = context.filesDir
        filesDir.listFiles()?.forEach { it.deleteRecursively() }

        val persistence = LeaguePersistence(context)
        val good = sampleLeague("Healthy Slot 1", "slot_1")
        assertTrue(persistence.saveLeagueToSlot("slot_1", good).isSuccess)

        // Make slot_3 target a non-empty directory so atomic move & delete fallback both fail
        val blockingDir = File(filesDir, "leagueSave_slot_3.json")
        assertTrue(blockingDir.mkdirs())
        assertTrue(File(blockingDir, "locked_child").writeText("block").let { true })

        val bad = sampleLeague("Broken Slot 3", "slot_3")
        val failResult = persistence.saveLeagueToSlot("slot_3", bad)
        assertTrue("Expected Result.failure when target cannot be replaced", failResult.isFailure)
        assertFalse("Temp file must be cleaned up on failure", File(filesDir, "leagueSave_slot_3.json.tmp").exists())
        assertEquals("slot_1", persistence.getActiveSlotId())

        val slots = persistence.listSaveSlots()
        assertEquals(1, slots.size)
        assertEquals("slot_1", slots.first().slotId)
        assertTrue(slots.first().isActive)
    }

    @Test
    fun `deleting active slot removes pointer and legacy migration file preventing resurrection`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val filesDir = context.filesDir
        filesDir.listFiles()?.forEach { it.deleteRecursively() }

        val persistence = LeaguePersistence(context)
        val slot1 = sampleLeague("Dynasty One", "slot_1")
        val slot2 = sampleLeague("Dynasty Two", "slot_2")
        assertTrue(persistence.saveLeagueToSlot("slot_1", slot1).isSuccess)
        assertTrue(persistence.saveLeagueToSlot("slot_2", slot2).isSuccess)

        // Simulate legacy files lingering on disk alongside active slot_2
        File(filesDir, "activeLeagueSave.json").writeText("""{"leagueName":"Ghost"}""")
        File(filesDir, "activeSlotId.txt").writeText("slot_2")
        File(filesDir, "leagueSave_slot_2.json.tmp").writeText("partial")

        val deleteResult = persistence.deleteSaveSlot("slot_2")
        assertTrue(deleteResult.isSuccess)
        val remaining = deleteResult.getOrThrow()
        assertEquals(1, remaining.size)
        assertEquals("slot_1", remaining.first().slotId)
        assertFalse(remaining.first().isActive)

        assertFalse(File(filesDir, "leagueSave_slot_2.json").exists())
        assertFalse(File(filesDir, "leagueSave_slot_2.json.tmp").exists())
        assertFalse(File(filesDir, "activeSaveSlotId.txt").exists())
        assertFalse(File(filesDir, "activeSlotId.txt").exists())
        assertFalse(File(filesDir, "activeLeagueSave.json").exists())

        // Restarting must NOT resurrect deleted dynasty via legacy migration fallback
        assertNull(persistence.loadActiveLeague())
    }

    @Test
    fun `concurrent saves are serialized cleanly under mutex with intact JSON`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val filesDir = context.filesDir
        filesDir.listFiles()?.forEach { it.deleteRecursively() }

        val persistence = LeaguePersistence(context)
        val base = sampleLeague("Concurrent League", "slot_1")

        val results = (1..8).map { weekNum ->
            async {
                persistence.saveLeagueToSlot("slot_1", base.copy(week = weekNum))
            }
        }.awaitAll()

        assertTrue(results.all { it.isSuccess })
        val loaded = persistence.loadLeagueFromSlot("slot_1")
        assertNotNull(loaded)
        assertTrue(loaded!!.week in 1..8)
        assertFalse(File(filesDir, "leagueSave_slot_1.json.tmp").exists())
    }

    @Test
    fun `best of 7 finals stay inside finalsSeries without bloating schedule or double-counting played games`() {
        val base = sampleLeague("Finals Test League", "slot_1").let {
            it.copy(alignment = it.alignment.copy(finalsFormat = "bestOf7"))
        }
        val maxPlayoffWeek = PostseasonEngine.maxPlayoffWeekFor(base)
        val t1 = base.teams[0]
        val t2 = base.teams[1]
        val finalsTemplate = ScheduledGame(
            id = "po_final",
            week = maxPlayoffWeek,
            homeId = t1.id,
            awayId = t2.id,
            broadcastSlot = "primeTime",
            hypeScore = 99,
            isPlayoff = true,
            playoffRoundLabel = "Finals Best-of-7 (2-2-1-1-1)"
        )
        val alreadyPlayedGame = base.schedule.first().copy(
            week = maxPlayoffWeek,
            played = true
        )
        val preFinals = base.copy(
            week = maxPlayoffWeek,
            schedule = listOf(alreadyPlayedGame, finalsTemplate),
            players = base.players.map { it.copy(gamesPlayedThisYear = 0, currentPrimaryStat = 0, careerPrimaryStat = 0) }
        )

        val afterFinals = SimEngine.advanceWeek(preFinals, Random(7L))

        // Schedule must NOT have extra po_final_g2..g7 appended
        assertEquals(2, afterFinals.schedule.size)
        val finalsSummaryEntry = afterFinals.schedule.first { it.id == "po_final" }
        assertTrue(finalsSummaryEntry.played)

        // All Best-of-7 games must live inside finalsSeries.games
        val series = afterFinals.finalsSeries
        assertNotNull(series)
        assertTrue(series!!.isBestOf7)
        assertTrue(series.games.size in 4..7)
        assertTrue(series.games.all { it.played && it.boxScore != null })

        // Already-played game must have been skipped (0 gamesPlayed added for its teams unless they are finalists)
        val nonFinalistPlayer = afterFinals.players.firstOrNull { it.teamId != t1.id && it.teamId != t2.id }
        if (nonFinalistPlayer != null) {
            assertEquals(0, nonFinalistPlayer.gamesPlayedThisYear)
        }
        // Each finalist player's gamesPlayedThisYear must never exceed series.games.size (no double-counting)
        afterFinals.players.filter { it.teamId == t1.id || it.teamId == t2.id }.forEach { p ->
            assertTrue(
                "Expected gamesPlayedThisYear <= ${series.games.size}, got ${p.gamesPlayedThisYear}",
                p.gamesPlayedThisYear <= series.games.size
            )
        }
    }
}

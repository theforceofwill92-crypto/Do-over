package com.example.data

import android.content.Context
import com.example.model.LeagueState
import com.example.model.LegacyArchiveEntry
import com.example.model.SaveSlotMeta
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File

class LeaguePersistence(context: Context) {
    private val appContext = context.applicationContext
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val leagueAdapter = moshi.adapter(LeagueState::class.java)
    private val archiveType = Types.newParameterizedType(List::class.java, LegacyArchiveEntry::class.java)
    private val archiveAdapter = moshi.adapter<List<LegacyArchiveEntry>>(archiveType)
    private val slotsType = Types.newParameterizedType(List::class.java, SaveSlotMeta::class.java)
    private val slotsAdapter = moshi.adapter<List<SaveSlotMeta>>(slotsType)

    private fun activeSaveFile(): File = File(appContext.filesDir, "activeLeagueSave.json")
    private fun activeSlotPointerFile(): File = File(appContext.filesDir, "activeSlotId.txt")
    private fun slotSaveFile(slotId: String): File = File(appContext.filesDir, "leagueSave_${sanitizeSlot(slotId)}.json")
    private fun slotsIndexFile(): File = File(appContext.filesDir, "saveSlotsIndex.json")
    private fun legacyArchiveFile(): File = File(appContext.filesDir, "commissionerLegacyArchive.json")

    private fun sanitizeSlot(slotId: String): String =
        slotId.filter { it.isLetterOrDigit() || it == '_' }.ifBlank { "slot_1" }

    fun getActiveSlotId(): String = runCatching {
        val f = activeSlotPointerFile()
        if (f.exists()) sanitizeSlot(f.readText().trim()) else "slot_1"
    }.getOrDefault("slot_1")

    fun setActiveSlotId(slotId: String) {
        runCatching { activeSlotPointerFile().writeText(sanitizeSlot(slotId)) }
    }

    /** Backwards-compatible loader for the currently active dynasty slot. */
    fun loadActiveLeague(): LeagueState? {
        val activeSlot = getActiveSlotId()
        val slotted = loadLeagueFromSlot(activeSlot)
        if (slotted != null) return slotted
        // Seamless migration from legacy single-save file into slot_1
        return runCatching {
            val legacy = activeSaveFile()
            if (!legacy.exists()) return null
            val json = legacy.readText()
            if (json.isBlank()) null else {
                val parsed = leagueAdapter.fromJson(json)?.copy(activeSaveSlotId = "slot_1")
                if (parsed != null) saveLeagueToSlot("slot_1", parsed)
                parsed
            }
        }.getOrNull()
    }

    fun saveActiveLeague(state: LeagueState?) {
        val slot = sanitizeSlot(state?.activeSaveSlotId ?: getActiveSlotId())
        if (state == null) {
            deleteSaveSlot(slot)
            runCatching { activeSaveFile().let { if (it.exists()) it.delete() } }
        } else {
            saveLeagueToSlot(slot, state.copy(activeSaveSlotId = slot))
        }
    }

    fun loadLeagueFromSlot(slotId: String): LeagueState? {
        val clean = sanitizeSlot(slotId)
        return runCatching {
            val file = slotSaveFile(clean)
            if (!file.exists()) return null
            val json = file.readText()
            if (json.isBlank()) null else leagueAdapter.fromJson(json)?.copy(activeSaveSlotId = clean)
        }.getOrNull()
    }

    fun saveLeagueToSlot(slotId: String, state: LeagueState): List<SaveSlotMeta> {
        val clean = sanitizeSlot(slotId)
        val stamped = state.copy(activeSaveSlotId = clean)
        runCatching {
            val serialized = leagueAdapter.toJson(stamped)
            slotSaveFile(clean).writeText(serialized)
            activeSaveFile().writeText(serialized)
            setActiveSlotId(clean)
        }
        val meta = SaveSlotMeta(
            slotId = clean,
            leagueName = stamped.leagueName,
            commissionerName = stamped.commissionerName,
            sport = stamped.sport,
            year = stamped.year,
            week = stamped.week,
            teamsCount = stamped.teams.size,
            cashMillions = stamped.leagueCash,
            lastSavedMs = System.currentTimeMillis(),
            isActive = true
        )
        val updated = listSaveSlotsInternal()
            .filterNot { it.slotId == clean }
            .map { it.copy(isActive = false) }
            .toMutableList()
        updated.add(0, meta)
        val ordered = updated.sortedBy { ALL_SLOTS.indexOf(it.slotId).let { idx -> if (idx < 0) 99 else idx } }
        writeSlotsIndex(ordered)
        return ordered
    }

    fun deleteSaveSlot(slotId: String): List<SaveSlotMeta> {
        val clean = sanitizeSlot(slotId)
        runCatching {
            val f = slotSaveFile(clean)
            if (f.exists()) f.delete()
        }
        val remaining = listSaveSlotsInternal().filterNot { it.slotId == clean }
        writeSlotsIndex(remaining)
        return remaining
    }

    fun listSaveSlots(): List<SaveSlotMeta> {
        val active = getActiveSlotId()
        val stored = listSaveSlotsInternal()
        if (stored.isNotEmpty()) {
            return stored.map { it.copy(isActive = it.slotId == active) }
        }
        // Check if legacy single file exists and index it
        val legacy = loadActiveLeague()
        return if (legacy != null) {
            listOf(
                SaveSlotMeta(
                    slotId = active,
                    leagueName = legacy.leagueName,
                    commissionerName = legacy.commissionerName,
                    sport = legacy.sport,
                    year = legacy.year,
                    week = legacy.week,
                    teamsCount = legacy.teams.size,
                    cashMillions = legacy.leagueCash,
                    lastSavedMs = System.currentTimeMillis(),
                    isActive = true
                )
            )
        } else {
            emptyList()
        }
    }

    private fun listSaveSlotsInternal(): List<SaveSlotMeta> = runCatching {
        val f = slotsIndexFile()
        if (!f.exists()) return emptyList()
        val json = f.readText()
        if (json.isBlank()) emptyList() else slotsAdapter.fromJson(json) ?: emptyList()
    }.getOrDefault(emptyList())

    private fun writeSlotsIndex(slots: List<SaveSlotMeta>) {
        runCatching { slotsIndexFile().writeText(slotsAdapter.toJson(slots)) }
    }

    fun loadLegacyArchive(): List<LegacyArchiveEntry> {
        return runCatching {
            val file = legacyArchiveFile()
            if (!file.exists()) return emptyList()
            val json = file.readText()
            if (json.isBlank()) emptyList() else archiveAdapter.fromJson(json) ?: emptyList()
        }.getOrDefault(emptyList())
    }

    fun appendLegacyEntry(entry: LegacyArchiveEntry): List<LegacyArchiveEntry> {
        val current = loadLegacyArchive().toMutableList()
        current.add(0, entry)
        val trimmed = current.take(30)
        runCatching {
            legacyArchiveFile().writeText(archiveAdapter.toJson(trimmed))
        }
        return trimmed
    }

    fun replaceLegacyArchive(entries: List<LegacyArchiveEntry>): List<LegacyArchiveEntry> {
        val trimmed = entries.distinctBy { it.id }.take(30)
        runCatching {
            legacyArchiveFile().writeText(archiveAdapter.toJson(trimmed))
        }
        return trimmed
    }

    companion object {
        val ALL_SLOTS: List<String> = listOf("slot_1", "slot_2", "slot_3", "slot_4")
    }
}

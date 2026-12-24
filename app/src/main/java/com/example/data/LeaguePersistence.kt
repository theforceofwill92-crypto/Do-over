package com.example.data

import android.content.Context
import android.os.Build
import com.example.model.LeagueState
import com.example.model.LegacyArchiveEntry
import com.example.model.SaveSlotMeta
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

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

    private val ioMutex = Mutex()

    @Volatile
    private var cachedActiveSlotId: String? = null

    private fun activeSaveFile(): File = File(appContext.filesDir, "activeLeagueSave.json")
    private fun activeSlotPointerFile(): File = File(appContext.filesDir, "activeSaveSlotId.txt")
    private fun legacySlotPointerFile(): File = File(appContext.filesDir, "activeSlotId.txt")
    private fun slotSaveFile(slotId: String): File = File(appContext.filesDir, "leagueSave_${sanitizeSlot(slotId)}.json")
    private fun tempFileFor(target: File): File = File(target.parentFile ?: appContext.filesDir, "${target.name}.tmp")
    private fun slotsIndexFile(): File = File(appContext.filesDir, "saveSlotsIndex.json")
    private fun legacyArchiveFile(): File = File(appContext.filesDir, "commissionerLegacyArchive.json")

    private fun sanitizeSlot(slotId: String): String =
        slotId.filter { it.isLetterOrDigit() || it == '_' }.ifBlank { "slot_1" }

    private fun readActiveSlotPointerInternal(): String? {
        val current = activeSlotPointerFile()
        if (current.exists()) {
            val raw = runCatching { current.readText().trim() }.getOrNull()
            if (!raw.isNullOrBlank()) return sanitizeSlot(raw)
        }
        val legacy = legacySlotPointerFile()
        if (legacy.exists()) {
            val raw = runCatching { legacy.readText().trim() }.getOrNull()
            if (!raw.isNullOrBlank()) return sanitizeSlot(raw)
        }
        return null
    }

    private fun writeTextAtomically(target: File, content: String) {
        val parent = target.parentFile ?: appContext.filesDir
        if (!parent.exists() && !parent.mkdirs()) {
            throw IOException("Failed to create directory: ${parent.absolutePath}")
        }
        val tmp = tempFileFor(target)
        try {
            FileOutputStream(tmp).use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
                out.flush()
                runCatching { out.fd.sync() }
            }
            var moved = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                try {
                    Files.move(
                        tmp.toPath(),
                        target.toPath(),
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE
                    )
                    moved = true
                } catch (_: AtomicMoveNotSupportedException) {
                    // Fallback to delete-then-rename on filesystems rejecting ATOMIC_MOVE
                } catch (_: IOException) {
                    // Fallback to delete-then-rename
                }
            }
            if (!moved) {
                if (target.exists() && !target.delete()) {
                    throw IOException("Failed to replace existing file: ${target.name}")
                }
                if (!tmp.renameTo(target)) {
                    throw IOException("Failed to rename temporary file to ${target.name}")
                }
            }
        } catch (t: Throwable) {
            runCatching { if (tmp.exists()) tmp.delete() }
            throw t
        }
    }

    private fun deleteIfExistsOrThrow(file: File) {
        if (file.exists() && !file.delete()) {
            throw IOException("Failed to delete file: ${file.name}")
        }
    }

    /** Non-blocking read of the currently selected save slot ID. */
    fun getActiveSlotId(): String {
        cachedActiveSlotId?.let { return it }
        val resolved = readActiveSlotPointerInternal() ?: "slot_1"
        cachedActiveSlotId = resolved
        return resolved
    }

    suspend fun setActiveSlotId(slotId: String): Result<String> = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            runCatching {
                val clean = sanitizeSlot(slotId)
                writeTextAtomically(activeSlotPointerFile(), clean)
                cachedActiveSlotId = clean
                clean
            }
        }
    }

    /** Backwards-compatible loader for the currently active dynasty slot. */
    suspend fun loadActiveLeague(): LeagueState? = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            loadActiveLeagueInternal()
        }
    }

    private fun loadActiveLeagueInternal(): LeagueState? {
        val pointer = readActiveSlotPointerInternal()
        if (pointer != null) {
            cachedActiveSlotId = pointer
            val slotted = loadLeagueFromSlotInternal(pointer)
            if (slotted != null) return slotted
        }
        // Seamless migration from legacy single-save file only when it exists and wasn't cleared
        return runCatching {
            val legacy = activeSaveFile()
            if (!legacy.exists()) return null
            val json = legacy.readText()
            if (json.isBlank()) null else {
                val parsed = leagueAdapter.fromJson(json)?.copy(activeSaveSlotId = "slot_1")
                if (parsed != null) {
                    saveLeagueToSlotInternal("slot_1", parsed).getOrThrow()
                }
                parsed
            }
        }.getOrNull()
    }

    suspend fun saveActiveLeague(state: LeagueState?): Result<List<SaveSlotMeta>> = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            val slot = sanitizeSlot(state?.activeSaveSlotId ?: readActiveSlotPointerInternal() ?: cachedActiveSlotId ?: "slot_1")
            if (state == null) {
                deleteSaveSlotInternal(slot)
            } else {
                saveLeagueToSlotInternal(slot, state.copy(activeSaveSlotId = slot))
            }
        }
    }

    suspend fun loadLeagueFromSlot(slotId: String): LeagueState? = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            loadLeagueFromSlotInternal(slotId)
        }
    }

    private fun loadLeagueFromSlotInternal(slotId: String): LeagueState? {
        val clean = sanitizeSlot(slotId)
        return runCatching {
            val file = slotSaveFile(clean)
            if (!file.exists()) return null
            val json = file.readText()
            if (json.isBlank()) null else leagueAdapter.fromJson(json)?.copy(activeSaveSlotId = clean)
        }.getOrNull()
    }

    suspend fun saveLeagueToSlot(slotId: String, state: LeagueState): Result<List<SaveSlotMeta>> =
        withContext(Dispatchers.IO) {
            ioMutex.withLock {
                saveLeagueToSlotInternal(slotId, state)
            }
        }

    private fun saveLeagueToSlotInternal(slotId: String, state: LeagueState): Result<List<SaveSlotMeta>> {
        val clean = sanitizeSlot(slotId)
        val stamped = state.copy(activeSaveSlotId = clean)
        return try {
            val serialized = leagueAdapter.toJson(stamped)
            // 1. Atomically write slot JSON first; abort before touching pointer or index on failure
            writeTextAtomically(slotSaveFile(clean), serialized)

            // 2. Build updated metadata index and write it atomically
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
            val ordered = updated.sortedBy {
                ALL_SLOTS.indexOf(it.slotId).let { idx -> if (idx < 0) 99 else idx }
            }
            writeTextAtomically(slotsIndexFile(), slotsAdapter.toJson(ordered))

            // 3. Update active-slot pointer atomically only after slot + index succeed
            writeTextAtomically(activeSlotPointerFile(), clean)
            cachedActiveSlotId = clean

            Result.success(ordered)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteSaveSlot(slotId: String): Result<List<SaveSlotMeta>> = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            deleteSaveSlotInternal(slotId)
        }
    }

    private fun deleteSaveSlotInternal(slotId: String): Result<List<SaveSlotMeta>> {
        val clean = sanitizeSlot(slotId)
        return try {
            val currentActiveRaw = readActiveSlotPointerInternal()
            val slotFile = slotSaveFile(clean)
            deleteIfExistsOrThrow(slotFile)
            deleteIfExistsOrThrow(tempFileFor(slotFile))

            val remaining = listSaveSlotsInternal().filterNot { it.slotId == clean }
            val deletingActive = currentActiveRaw == null ||
                currentActiveRaw == clean ||
                remaining.none { it.slotId == currentActiveRaw }

            val updatedIndex = if (deletingActive) {
                remaining.map { it.copy(isActive = false) }
            } else {
                remaining.map { it.copy(isActive = it.slotId == currentActiveRaw) }
            }
            writeTextAtomically(slotsIndexFile(), slotsAdapter.toJson(updatedIndex))

            if (deletingActive) {
                deleteIfExistsOrThrow(activeSlotPointerFile())
                deleteIfExistsOrThrow(tempFileFor(activeSlotPointerFile()))
                deleteIfExistsOrThrow(legacySlotPointerFile())
                deleteIfExistsOrThrow(activeSaveFile())
                deleteIfExistsOrThrow(tempFileFor(activeSaveFile()))
                cachedActiveSlotId = null
            }

            Result.success(updatedIndex)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun listSaveSlots(): List<SaveSlotMeta> = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            val active = readActiveSlotPointerInternal()
            val stored = listSaveSlotsInternal()
            if (stored.isNotEmpty()) {
                return@withLock stored.map { it.copy(isActive = active != null && it.slotId == active) }
            }
            val legacy = loadActiveLeagueInternal()
            if (legacy != null) {
                val resolvedSlot = legacy.activeSaveSlotId
                listOf(
                    SaveSlotMeta(
                        slotId = resolvedSlot,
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
    }

    private fun listSaveSlotsInternal(): List<SaveSlotMeta> = runCatching {
        val f = slotsIndexFile()
        if (!f.exists()) return emptyList()
        val json = f.readText()
        if (json.isBlank()) emptyList() else slotsAdapter.fromJson(json) ?: emptyList()
    }.getOrDefault(emptyList())

    suspend fun loadLegacyArchive(): List<LegacyArchiveEntry> = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            loadLegacyArchiveInternal()
        }
    }

    private fun loadLegacyArchiveInternal(): List<LegacyArchiveEntry> = runCatching {
        val file = legacyArchiveFile()
        if (!file.exists()) return emptyList()
        val json = file.readText()
        if (json.isBlank()) emptyList() else archiveAdapter.fromJson(json) ?: emptyList()
    }.getOrDefault(emptyList())

    suspend fun appendLegacyEntry(entry: LegacyArchiveEntry): List<LegacyArchiveEntry> = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            val current = loadLegacyArchiveInternal().toMutableList()
            current.add(0, entry)
            val trimmed = current.take(30)
            runCatching {
                writeTextAtomically(legacyArchiveFile(), archiveAdapter.toJson(trimmed))
            }
            trimmed
        }
    }

    suspend fun replaceLegacyArchive(entries: List<LegacyArchiveEntry>): List<LegacyArchiveEntry> =
        withContext(Dispatchers.IO) {
            ioMutex.withLock {
                val trimmed = entries.distinctBy { it.id }.take(30)
                runCatching {
                    writeTextAtomically(legacyArchiveFile(), archiveAdapter.toJson(trimmed))
                }
                trimmed
            }
        }

    companion object {
        val ALL_SLOTS: List<String> = listOf("slot_1", "slot_2", "slot_3", "slot_4")
    }
}

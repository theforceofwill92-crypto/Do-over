package com.example.data

import android.content.Context
import com.example.model.LeagueState
import com.example.model.LegacyArchiveEntry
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

    private fun activeSaveFile(): File = File(appContext.filesDir, "activeLeagueSave.json")
    private fun legacyArchiveFile(): File = File(appContext.filesDir, "commissionerLegacyArchive.json")

    fun loadActiveLeague(): LeagueState? {
        return runCatching {
            val file = activeSaveFile()
            if (!file.exists()) return null
            val json = file.readText()
            if (json.isBlank()) null else leagueAdapter.fromJson(json)
        }.getOrNull()
    }

    fun saveActiveLeague(state: LeagueState?) {
        runCatching {
            val file = activeSaveFile()
            if (state == null) {
                if (file.exists()) file.delete()
            } else {
                file.writeText(leagueAdapter.toJson(state))
            }
        }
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
}

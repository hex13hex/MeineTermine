package com.example.meinetermine

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.Locale

/** Stores frequently used appointment descriptions only on this device. */
class DescriptionHistoryStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun topDescriptions(existingTermine: List<TerminEntity>): List<String> {
        var entries = load()
        if (entries.isEmpty() && existingTermine.isNotEmpty()) {
            entries = aggregate(existingTermine.map { it.description })
            save(entries)
        }
        return entries
            .sortedWith(compareByDescending<DescriptionUsage> { it.count }.thenBy { it.description })
            .take(MAX_DESCRIPTIONS)
            .map { it.description }
    }

    fun recordAll(descriptions: Collection<String>) {
        val entries = load().toMutableList()
        descriptions.map { it.trim() }.filter { it.isNotBlank() }.forEach { description ->
            val index = entries.indexOfFirst { it.description.equals(description, ignoreCase = true) }
            if (index >= 0) {
                val old = entries[index]
                entries[index] = old.copy(count = old.count + 1)
            } else {
                entries += DescriptionUsage(description, 1)
            }
        }
        save(entries)
    }

    private fun aggregate(descriptions: List<String>): List<DescriptionUsage> {
        val entries = mutableListOf<DescriptionUsage>()
        descriptions.map { it.trim() }.filter { it.isNotBlank() }.forEach { description ->
            val index = entries.indexOfFirst { it.description.lowercase(Locale.ROOT) == description.lowercase(Locale.ROOT) }
            if (index >= 0) {
                entries[index] = entries[index].copy(count = entries[index].count + 1)
            } else {
                entries += DescriptionUsage(description, 1)
            }
        }
        return entries
    }

    private fun load(): List<DescriptionUsage> = runCatching {
        val type = object : TypeToken<List<DescriptionUsage>>() {}.type
        Gson().fromJson<List<DescriptionUsage>>(preferences.getString(ENTRIES_KEY, "[]"), type)
            ?: emptyList()
    }.getOrDefault(emptyList())

    private fun save(entries: List<DescriptionUsage>) {
        preferences.edit().putString(ENTRIES_KEY, Gson().toJson(entries)).apply()
    }

    private data class DescriptionUsage(val description: String, val count: Int)

    private companion object {
        const val PREFERENCES_NAME = "description_history"
        const val ENTRIES_KEY = "entries"
        const val MAX_DESCRIPTIONS = 10
    }
}

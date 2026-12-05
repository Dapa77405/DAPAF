package com.horizon.workdeck.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class SavedNote(
    val id: String,
    val title: String,
    val content: String,
    val updatedAt: Long
)

class LocalStorageRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("workdeck_local_store", Context.MODE_PRIVATE)

    fun saveNote(note: SavedNote) {
        val allNotes = getAllNotes().toMutableList()
        val index = allNotes.indexOfFirst { it.id == note.id }
        if (index >= 0) {
            allNotes[index] = note
        } else {
            allNotes.add(0, note)
        }
        persistNotes(allNotes)
    }

    fun getNoteById(id: String): SavedNote? {
        return getAllNotes().find { it.id == id }
    }

    fun getLatestNote(): SavedNote? {
        return getAllNotes().maxByOrNull { it.updatedAt }
    }

    fun getAllNotes(): List<SavedNote> {
        val raw = prefs.getString(KEY_NOTES, "[]") ?: "[]"
        val array = JSONArray(raw)
        val result = mutableListOf<SavedNote>()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            result.add(
                SavedNote(
                    id = obj.getString("id"),
                    title = obj.optString("title", "Catatan"),
                    content = obj.optString("content", ""),
                    updatedAt = obj.optLong("updatedAt", 0L)
                )
            )
        }
        return result
    }

    private fun persistNotes(notes: List<SavedNote>) {
        val array = JSONArray()
        notes.forEach { note ->
            val obj = JSONObject().apply {
                put("id", note.id)
                put("title", note.title)
                put("content", note.content)
                put("updatedAt", note.updatedAt)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_NOTES, array.toString()).apply()
    }

    companion object {
        private const val KEY_NOTES = "saved_notes_json"
    }
}

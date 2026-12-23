package com.levieby.orbital.data

import android.content.SharedPreferences
import com.levieby.orbital.domain.*

class Preferences(private val prefs: SharedPreferences, private val methods: MethodLookup) :
    LibraryStore {
    override fun read(): Library {
        val method = prefs.getString("method", null) ?: Library().methodId
        methods.resolve(method)
        return Library(
            EventJson.decode(requireNotNull(prefs.getString("events", "[]"))),
            method,
            Planet.selection(prefs.getStringSet("bodies", null)),
        )
    }

    override fun save(previous: Library, next: Library) {
        methods.resolve(next.methodId)
        val original = prefs.getString("events", null)
        val originalBodies = prefs.getStringSet("bodies", null)
        val editor = prefs.edit()
        if (previous.enabled != next.enabled)
            editor.putStringSet("bodies", next.enabled.map { it.name }.toSet())
        if (previous.events != next.events) {
            val encoded = EventJson.encode(next.events)
            check(EventJson.decode(encoded) == next.events)
            editor.putString("events", encoded)
        }
        if (!editor.putString("method", next.methodId).commit()) {
            // Android updates its in-memory map even when disk commit fails.
            prefs
                .edit()
                .putString("events", original)
                .putStringSet("bodies", originalBodies)
                .putString("method", previous.methodId)
                .apply()
            throw java.io.IOException("Preference write failed")
        }
    }
}

package com.levieby.orbital

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.*

object EventStore {
    private fun prefs(context: Context) = context.getSharedPreferences("orbital", Context.MODE_PRIVATE)
    fun method(context: Context): Orbit =
        Orbit.entries.firstOrNull { it.name == prefs(context).getString("method", null) } ?: Orbit.CALENDAR

    fun setMethod(context: Context, method: Orbit) {
        prefs(context).edit().putString("method", method.name).commit()
        Reminders.schedule(context)
    }

    fun load(context: Context): List<Event> = try {
        val arr = JSONArray(prefs(context).getString("events", "[]"))
        (0 until arr.length()).mapNotNull { i ->
            runCatching {
                val obj = arr.getJSONObject(i)
                val planets = obj.optJSONArray("reminders") ?: JSONArray()
                Event(obj.getString("id"), obj.getString("name"), LocalDate.parse(obj.getString("date")),
                    obj.optString("time").takeIf { it.isNotBlank() }?.let(LocalTime::parse),
                    ZoneId.of(obj.getString("zone")),
                    (0 until planets.length()).mapNotNull { j ->
                        runCatching { Planet.valueOf(planets.getString(j)) }.getOrNull()
                    }.toSet(), runCatching { EventKind.valueOf(obj.optString("kind")) }.getOrDefault(EventKind.EVENT))
            }.getOrNull()
        }
    } catch (_: Exception) { emptyList() }
    fun save(context: Context, events: List<Event>) {
        val arr = JSONArray()
        events.forEach { e ->
            arr.put(JSONObject().put("id", e.id).put("name", e.name)
                .put("date", e.date.toString()).put("time", e.time?.toString() ?: "")
                .put("zone", e.zone.id)
                .put("reminders", JSONArray(e.reminders.map { it.name })).put("kind", e.kind.name))
        }
        prefs(context).edit().putString("events", arr.toString()).commit()
    }
    fun alarmTime(context: Context) = prefs(context).getLong("alarm", 0)
    fun setAlarmTime(context: Context, time: Long) {
        prefs(context).edit().putLong("alarm", time).commit()
    }
}



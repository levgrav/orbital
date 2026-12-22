package com.levieby.orbital.data

import com.levieby.orbital.domain.*
import java.time.*
import org.json.JSONArray
import org.json.JSONObject

/** Read the entire 0.4 list or fail without writing. Only optional legacy fields default. */
object EventJson {
    fun decode(raw: String): List<Event> {
        val rows = JSONArray(raw)
        val ids = mutableSetOf<String>()
        return List(rows.length()) { index ->
            val row = rows.getJSONObject(index)
            val id = row.get("id") as String
            val name = row.get("name") as String
            require(id.isNotBlank() && ids.add(id) && name.isNotBlank())
            val planets = if (row.has("reminders")) row.getJSONArray("reminders") else JSONArray()
            val time =
                if (row.isNull("time")) null
                else (row.get("time") as String).takeIf { it.isNotBlank() }?.let(LocalTime::parse)
            Event(
                id,
                name,
                LocalDate.parse(row.getString("date")),
                time,
                ZoneId.of(row.getString("zone")),
                List(planets.length()) { Planet.valueOf(planets.getString(it)) }.toSet(),
                if (row.isNull("kind")) EventKind.EVENT
                else EventKind.valueOf(row.getString("kind")),
            )
        }
    }

    fun encode(events: List<Event>): String {
        val rows = JSONArray()
        events.forEach { e ->
            rows.put(
                JSONObject()
                    .put("id", e.id)
                    .put("name", e.name)
                    .put("date", e.date.toString())
                    .put("time", e.time?.toString() ?: "")
                    .put("zone", e.zone.id)
                    .put("reminders", JSONArray(e.reminders.map { it.name }))
                    .put("kind", e.kind.name)
            )
        }
        return rows.toString()
    }
}

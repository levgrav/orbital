package com.levieby.orbital.data

import com.levieby.orbital.domain.*
import java.time.*
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

/** Read the entire 0.4 list or fail without writing. Only optional legacy fields default. */
object EventJson {
    fun decode(raw: String): List<Event> {
        val input = JSONTokener(raw)
        val rows = input.nextValue() as JSONArray
        require(input.nextClean() == '\u0000')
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
                LocalDate.parse(row.get("date") as String).also { require(it.year in 1..9999) },
                time,
                ZoneId.of(row.get("zone") as String),
                List(planets.length()) { Planet.valueOf(planets.getString(it)) }.toSet(),
                // Earlier releases saved EVENT or omitted the type. Only the label changes.
                if (row.isNull("kind") || row.get("kind") == "EVENT") EventKind.ANNIVERSARY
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

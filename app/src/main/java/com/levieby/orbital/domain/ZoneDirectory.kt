package com.levieby.orbital.domain

import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

private val marks = Regex("\\p{M}")
private val separators = Regex("[^a-z0-9]+")
private val offsetQuery =
    Regex("""(?i)(?:(?:utc|gmt)\s*)?([+−-])\s*(\d{1,2})(?::?(\d\d)(?::(\d\d))?)?""")

private fun fold(value: String): String =
    Normalizer.normalize(value, Normalizer.Form.NFD)
        .replace(marks, "")
        .lowercase(Locale.ROOT)
        .replace(separators, " ")
        .trim()

internal data class ZonePlace(
    val zone: ZoneId,
    val label: String,
    val region: String = "",
    val keys: String = "",
) {
    val country = fold(label.substringAfterLast(", "))
    val area = fold(region)
}

internal fun zoneOffsetSeconds(
    zone: ZoneId,
    date: LocalDate?,
    time: LocalTime?,
    now: Instant,
): Int =
    if (date == null) zone.rules.getOffset(now).totalSeconds
    else date.atTime(time ?: LocalTime.MIDNIGHT).atZone(zone).offset.totalSeconds

internal fun utcLabel(seconds: Int): String {
    val total = kotlin.math.abs(seconds)
    fun pair(n: Int) = n.toString().padStart(2, '0')
    val sign = if (seconds < 0) "−" else "+"
    val suffix = if (total % 60 == 0) "" else ":" + pair(total % 60)
    return "UTC" + sign + pair(total / 3600) + ":" + pair((total / 60) % 60) + suffix
}

/** The table contains names only. ZoneId remains the authority for validity and rules. */
internal class ZoneDirectory(lines: Sequence<String>) {
    private val available = ZoneId.getAvailableZoneIds().associateBy { it.lowercase(Locale.ROOT) }
    private val byId = mutableMapOf<String, ZonePlace>()
    private val places = buildList {
        for (line in lines.filter(String::isNotBlank)) {
            val (id, label, region, terms, alt) = line.split('|')
            val ids = listOf(id) + alt.split(' ').filter(String::isNotBlank)
            val zone = ids.firstNotNullOfOrNull { resolve(it) } ?: continue
            val keys = fold(listOf(label, region, terms, id, alt).joinToString(" "))
            val place = ZonePlace(zone, label, region, keys)
            for (key in ids) byId[key] = place
            add(place)
        }
    }

    private fun resolve(raw: String): ZoneId? =
        runCatching { ZoneId.of(available[raw.lowercase(Locale.ROOT)] ?: raw) }.getOrNull()

    fun describe(zone: ZoneId): ZonePlace =
        byId[zone.id]?.copy(zone = zone) ?: ZonePlace(zone, zone.id)

    fun search(
        query: String,
        current: ZoneId,
        device: ZoneId,
        seconds: (ZoneId) -> Int,
    ): List<ZonePlace> {
        val raw = query.trim()
        if (raw.isEmpty())
            return (listOf(describe(device), describe(current)) + places).distinctBy { it.zone }
        if ('/' in raw || raw.equals("UTC", true) || raw.equals("GMT", true)) {
            resolve(raw.replace(' ', '_'))?.let {
                return listOf(describe(it))
            }
        }
        offsetQuery.matchEntire(raw)?.let {
            val (sign, h, m, s) = it.destructured
            val minutes = m.toIntOrNull() ?: 0
            val rest = s.toIntOrNull() ?: 0
            if (minutes >= 60 || rest >= 60) return emptyList()
            val target = (if (sign == "+") 1 else -1) * (h.toInt() * 3600 + minutes * 60 + rest)
            return places.filter { place -> seconds(place.zone) == target }
        }
        val phrase = fold(raw)
        if (phrase.isEmpty()) return emptyList()
        val words = phrase.split(' ')
        // Whole matches keep EST separate from CEST and India separate from Indiana.
        return places
            .filter { it.country == phrase }
            .ifEmpty { places.filter { it.area == phrase } }
            .ifEmpty { places.filter { " $phrase " in " ${it.keys} " } }
            .ifEmpty { places.filter { " $phrase" in " ${it.keys}" } }
            .ifEmpty { places.filter { place -> words.all { " $it" in " ${place.keys}" } } }
    }
}

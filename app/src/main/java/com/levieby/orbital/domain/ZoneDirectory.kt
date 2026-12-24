package com.levieby.orbital.domain

import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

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
    val canonical: String = zone.id,
    val point: ZonePoint? = null,
    val primary: Boolean = false,
    val nearby: Boolean = false,
) {
    val country = fold(label.substringAfterLast(", "))
    val area = fold(region)
}

/** IANA representative city in arcseconds, independent of the user's location. */
internal data class ZonePoint(val latitude: Int, val longitude: Int) {
    // The haversine is monotone with great-circle distance. No conversion to km is needed.
    fun distanceTo(other: ZonePoint?): Double {
        if (other == null) return 2.0
        val rad = kotlin.math.PI / (180 * 3600)
        val lat = sin((other.latitude - latitude) * rad / 2)
        val lon = sin((other.longitude - longitude) * rad / 2)
        return lat * lat + cos(latitude * rad) * cos(other.latitude * rad) * lon * lon
    }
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

/**
 * The table describes representative cities. ZoneId remains the authority for validity and rules.
 */
internal class ZoneDirectory(lines: Sequence<String>) {
    private val available = ZoneId.getAvailableZoneIds().associateBy { it.lowercase(Locale.ROOT) }
    private val byId = mutableMapOf<String, ZonePlace>()
    private val places = buildList {
        for (line in lines.filter(String::isNotBlank)) {
            val fields = line.split('|')
            val (id, label, region, terms, alt) = fields
            val ids = listOf(id) + alt.split(' ').filter(String::isNotBlank)
            val zone = ids.firstNotNullOfOrNull { resolve(it) } ?: continue
            val keys = fold(listOf(label, region, terms, id, alt).joinToString(" "))
            val point =
                if (fields[5].isEmpty()) null else ZonePoint(fields[5].toInt(), fields[6].toInt())
            val place = ZonePlace(zone, label, region, keys, id, point, fields[7] == "1")
            for (key in ids) byId[key] = place
            add(place)
        }
    }

    private fun resolve(raw: String): ZoneId? =
        runCatching { ZoneId.of(available[raw.lowercase(Locale.ROOT)] ?: raw) }.getOrNull()

    fun describe(zone: ZoneId): ZonePlace =
        byId[zone.id]?.copy(zone = zone) ?: ZonePlace(zone, zone.id)

    private data class Candidate(val place: ZonePlace, val offset: Int, val distance: Double)

    private fun browse(current: ZoneId, device: ZoneId, seconds: (ZoneId) -> Int): List<ZonePlace> {
        val home = describe(device)
        val saved = describe(current)
        // One row for equivalent aliases, retaining the spelling that belongs to the event.
        val pinned = if (home.canonical == saved.canonical) listOf(saved) else listOf(home, saved)
        val base = seconds(device)
        val usedOffsets = setOf(base, seconds(current))
        val choices =
            places
                .mapNotNull { place ->
                    val offset = seconds(place.zone)
                    if (offset in usedOffsets) null
                    else Candidate(place, offset, home.point?.distanceTo(place.point) ?: 2.0)
                }
                .sortedWith(
                    compareBy<Candidate>(
                        { abs(it.offset - base) },
                        { it.place.country != home.country },
                        { it.place.country == home.country && !it.place.primary },
                        { it.distance },
                        { it.place.region.isBlank() },
                    )
                )
                .distinctBy { it.offset }
                .take(3)
                .map { it.place.copy(nearby = true) }
        return (pinned + choices + places).distinctBy { it.canonical }
    }

    fun search(
        query: String,
        current: ZoneId,
        device: ZoneId,
        seconds: (ZoneId) -> Int,
    ): List<ZonePlace> {
        val raw = query.trim()
        if (raw.isEmpty()) return browse(current, device, seconds)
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

package com.levieby.orbital

import com.levieby.orbital.domain.*
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class ZoneDirectoryTest {
    private val path = "src/main/res/raw/orbital_zones.txt"
    private val file = listOf(File(path), File("app", path)).first { it.isFile }
    private val directory = file.bufferedReader().useLines { ZoneDirectory(it) }
    private val device = ZoneId.of("America/Chicago")
    private val original = ZoneId.of("US/Eastern")
    private val now = Instant.parse("2025-07-02T00:00:00Z")

    private fun search(query: String): List<String> =
        directory
            .search(query, original, device) { zone ->
                zoneOffsetSeconds(zone, LocalDate.of(2025, 7, 1), LocalTime.NOON, now)
            }
            .map { it.zone.id }

    @Test
    fun preserveSavedSpellingAndPinDeviceAboveAlphabeticalCities() {
        val all = search("")
        assertEquals(listOf(device.id, original.id), all.take(2))
        assertTrue(all.size > 380)
        assertEquals(all.distinct(), all)
        assertEquals(listOf(original.id), search("US/Eastern"))
        assertEquals("New York, NY, United States", directory.describe(original).label)
        assertEquals(listOf("Etc/GMT+5"), search("Etc/GMT+5"))
        assertTrue(all.indexOf("Australia/Adelaide") < all.indexOf("Europe/Zurich"))
        assertTrue(search("NoPlace/Neverland").isEmpty())
        assertTrue(search("UTC+05:66").isEmpty())
        assertEquals(listOf("UTC"), search("UTC"))
    }

    private fun browse(day: String, home: ZoneId = device, saved: ZoneId = home) =
        directory.search("", saved, home) {
            zoneOffsetSeconds(it, LocalDate.parse(day), LocalTime.NOON, now)
        }

    @Test
    fun nearbyOffsetsRespectSeasonsFractionalHoursAndCityOrder() {
        val july = browse("2025-07-02")
        val january = browse("2025-01-02")
        val east = "America/Indiana/Indianapolis"
        assertEquals(
            listOf(east, "America/Denver", "America/Phoenix"),
            july.filter { it.nearby }.map { it.zone.id },
        )
        assertEquals(
            listOf(east, "America/Denver", "America/Los_Angeles"),
            january.filter { it.nearby }.map { it.zone.id },
        )
        assertEquals("Africa/Abidjan", july[4].zone.id)
        val nepal = browse("2025-07-02", ZoneId.of("Asia/Kathmandu"))
        assertEquals(
            listOf("Asia/Thimphu", "Asia/Kolkata", "Asia/Yangon"),
            nepal.filter { it.nearby }.map { it.zone.id },
        )
        assertFalse(directory.search("India", device, device) { 0 }.any { it.nearby })
    }

    @Test
    fun pinnedAliasesAndOffsetsAreNotRepeated() {
        val same = browse("2025-07-02", device, ZoneId.of("US/Central"))
        assertEquals("US/Central", same.first().zone.id)
        assertEquals(1, same.count { it.canonical == device.id })
        val summer = browse("2025-07-02", device, original)
        assertEquals(listOf(device.id, original.id), summer.take(2).map { it.zone.id })
        assertEquals(3, summer.count { it.nearby })
        assertEquals(
            5,
            summer
                .take(5)
                .map { zoneOffsetSeconds(it.zone, LocalDate.of(2025, 7, 2), LocalTime.NOON, now) }
                .distinct()
                .size,
        )
        assertEquals(summer.size, summer.distinctBy { it.canonical }.size)
        assertEquals(3, browse("1776-07-04").count { it.nearby })
        assertFalse(directory.search("", device, device) { 0 }.any { it.nearby })
    }

    @Test
    fun searchPlacesRegionsOffsetsAndAbbreviations() {
        for ((query, id) in
            listOf(
                "central time" to "America/Chicago",
                "UTC+5:45" to "Asia/Kathmandu",
                "Nepal" to "Asia/Kathmandu",
                "San Francisco" to "America/Los_Angeles",
                "California" to "America/Los_Angeles",
                "Pacific Time" to "America/Los_Angeles",
                "PST" to "America/Los_Angeles",
                "IST" to "Asia/Kolkata",
                "GMT-04:00" to "America/New_York",
                "new york" to "America/New_York",
                "San J" to "America/Costa_Rica",
                "Sao Paulo" to "America/Sao_Paulo",
                "Australia" to "Australia/Eucla",
                "Europe/Berlin" to "Europe/Berlin",
                "CET" to "Europe/Berlin",
                "India" to "Asia/Kolkata",
            )) assertTrue(query, id in search(query))
        assertFalse("Europe/Berlin" in search("EST"))
        assertFalse("America/Indiana/Indianapolis" in search("India"))
    }

    @Test
    fun resolvedEventOffsetsIncludeGapsOverlapsAndFractionalHours() {
        fun label(id: String, day: String?, time: String? = null): String =
            utcLabel(
                zoneOffsetSeconds(
                    ZoneId.of(id),
                    day?.let { LocalDate.parse(it) },
                    time?.let { LocalTime.parse(it) },
                    now,
                )
            )
        val ny = "America/New_York"
        assertEquals("UTC−04:00", label(ny, null))
        assertEquals("UTC−05:00", label(ny, "2025-01-02"))
        assertEquals("UTC−04:00", label(ny, "2025-07-02"))
        assertEquals("UTC−04:00", label(ny, "2025-03-09", "02:30"))
        assertEquals("UTC−04:00", label(ny, "2025-11-02", "01:30"))
        assertEquals("UTC+10:30", label("Australia/Adelaide", "2025-01-12"))
        assertEquals("UTC+12:45", label("Pacific/Chatham", "2025-07-12"))
        assertEquals("UTC+05:45", label("Asia/Kathmandu", "2025-07-12"))
        assertEquals("UTC−05:00", label("Etc/GMT+5", "2025-07-12"))
        assertEquals("UTC+00:00", label("UTC", "0001-01-01"))
        assertEquals("UTC+00:00", label("UTC", "1776-07-04"))
        assertEquals("UTC−04:56:02", utcLabel(-17762))
    }
}

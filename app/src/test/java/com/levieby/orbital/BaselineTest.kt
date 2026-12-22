package com.levieby.orbital

import com.levieby.orbital.domain.*
import java.time.*
import org.junit.Assert.*
import org.junit.Test

class BaselineTest {
    @Test
    fun matchesRelease040() {
        val sample =
            Event(
                "nova",
                "Nova",
                LocalDate.of(2000, 2, 29),
                LocalTime.of(7, 15),
                ZoneId.of("America/Chicago"),
            )
        val now = Instant.parse("2026-12-22T19:00:00Z")
        val methods = mapOf("CALENDAR" to calendar, "JPL" to astronomy())
        val rows =
            javaClass.getResourceAsStream("/orbital040.csv")!!.bufferedReader().use {
                it.readLines()
            }
        assertEquals(16, rows.size)
        rows.forEach { row ->
            val values = row.split(",")
            val method = methods.getValue(values[0])
            val planet = Planet.valueOf(values[1])
            val progress = method.progress(sample, planet, now)
            val next = method.next(sample, planet, now)
            assertEquals(progress.next, next)
            assertEquals(values[2].toLong(), next.number)
            assertEquals(Instant.parse(values[3]), next.instant)
            assertEquals(Instant.parse(values[4]), progress.previous)
            assertEquals(values[5].toDouble(), progress.fraction, 1e-12)
        }
    }
}

package com.levieby.orbital

import com.levieby.orbital.domain.*
import java.time.*
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class JplTest {
    @Test
    fun matchesIndependentJplephem() {
        val jpl = astronomy()
        val rows =
            javaClass
                .getResourceAsStream("/de440_reference.csv")!!
                .bufferedReader()
                .readLines()
                .drop(1)
        assertEquals(8, rows.size)
        for (row in rows) {
            val c = row.split(',')
            val p = Planet.entries[c[0].toInt() - 1]
            val origin = Instant.parse(c[1])
            val check = Instant.parse(c[2])
            val expected = Instant.parse(c[5])
            val pos = kernel.position(p, check)!!
            assertEquals(p.title + " x", c[3].toDouble(), pos.x, .25)
            assertEquals(p.title + " y", c[4].toDouble(), pos.y, .25)
            val event =
                Event(
                    "reference",
                    "Reference",
                    LocalDate.of(2020, 1, 1),
                    LocalTime.NOON,
                    ZoneOffset.UTC,
                )
            assertEquals(origin, event.start)
            val a = jpl.at(event, p, 1)
            assertTrue(p.title, a.usesEphemeris)
            assertTrue(
                p.title + " return error " + Duration.between(expected, a.instant),
                abs(Duration.between(expected, a.instant).toMillis()) < 250,
            )
            val aligned = calendar.at(event, p, 1)
            assertTrue(aligned.aligned)
            assertNotEquals(a.instant, aligned.instant)
            assertEquals(a, jpl.at(event, p, 1))
            val residual = physical.fraction(p, event.start, a.instant)!!
            assertTrue(p.title, residual < 1e-7 || residual > 1 - 1e-7)
            assertEquals(1L, jpl.next(event, p, a.instant).number)
            assertEquals(2L, jpl.next(event, p, a.instant.plusMillis(1)).number)
        }
        assertNull(kernel.position(Planet.MARS, Instant.parse("1500-01-01T00:00:00Z")))
        val historic =
            Event("historic", "Historic", LocalDate.of(1776, 7, 4), LocalTime.NOON, ZoneOffset.UTC)
        for (p in Planet.defaults) {
            val a = jpl.next(historic, p, Instant.parse("2026-12-22T00:00:00Z"))
            assertTrue(p.title, a.usesEphemeris)
        }
    }
}

package com.levieby.orbital

import com.levieby.orbital.domain.*
import java.time.*
import org.junit.Assert.*
import org.junit.Test

class OrbitTest {
    private val mean = Recurrences(AstronomicalCalculator(unavailable))
    private val e =
        Event("1", "Birthday", LocalDate.of(2020, 2, 29), LocalTime.NOON, ZoneOffset.UTC)

    @Test
    fun marsFirst() {
        assertEquals(Instant.parse("2022-01-16T11:31:12Z"), mean.at(e, Planet.MARS, 1).instant)
    }

    @Test
    fun earthLeap() {
        assertEquals(Instant.parse("2021-02-28T12:00:00Z"), calendar.at(e, Planet.EARTH, 1).instant)
        assertEquals(Instant.parse("2024-02-29T12:00:00Z"), calendar.at(e, Planet.EARTH, 4).instant)
    }

    @Test
    fun exactBoundary() {
        val a = mean.at(e, Planet.MERCURY, 3)
        assertEquals(a, mean.next(e, Planet.MERCURY, a.instant))
        assertEquals(4L, mean.next(e, Planet.MERCURY, a.instant.plusMillis(1)).number)
        assertEquals(
            listOf(a),
            mean.between(listOf(e), setOf(Planet.MERCURY), a.instant, a.instant.plusMillis(1)),
        )
        assertTrue(
            mean
                .between(listOf(e), setOf(Planet.MERCURY), a.instant.minusMillis(1), a.instant)
                .isEmpty()
        )
    }

    @Test
    fun progressHalfway() {
        val midpoint = e.start.plusMillis(Planet.MARS.periodMillis / 2)
        val p = mean.progress(e, Planet.MARS, midpoint)
        assertEquals(0.5, p.fraction, 0.00001)
        assertEquals(1L, p.next.number)
        assertEquals(0.0, mean.progress(e, Planet.MARS, e.start.minusSeconds(1)).fraction, 0.0)
    }

    @Test
    fun frequencyAndAlignment() {
        val friend = e.copy(id = "2", name = "Friend")
        val a = mean.at(e, Planet.MERCURY, 1)
        assertEquals(
            2,
            mean
                .between(
                    listOf(e, friend),
                    setOf(Planet.MERCURY),
                    a.instant,
                    a.instant.plusMillis(1),
                )
                .size,
        )
        assertEquals(
            4,
            mean
                .between(
                    listOf(e),
                    setOf(Planet.MERCURY),
                    e.start,
                    e.start.plus(Duration.ofDays(365)),
                )
                .size,
        )
    }

    @Test
    fun sourceZone() {
        val ny =
            e.copy(
                date = LocalDate.of(2026, 7, 4),
                time = null,
                zone = ZoneId.of("America/New_York"),
            )
        assertEquals(Instant.parse("2026-07-04T04:00:00Z"), ny.start)
    }
}

package com.levieby.orbital

import com.levieby.orbital.domain.*
import java.time.*
import kotlin.math.roundToLong
import org.junit.Assert.*
import org.junit.Test

class CalendarTest {
    private val model = calendar
    private val event =
        Event(
            "test",
            "Nova",
            LocalDate.of(2020, 3, 10),
            LocalTime.of(7, 15),
            ZoneId.of("America/New_York"),
        )

    @Test
    fun sourceClockSurvivesDstChanges() {
        for (n in 1L..40) {
            val local = model.at(event, Planet.EARTH, n).instant.atZone(event.zone)
            assertEquals(event.date.plusYears(n), local.toLocalDate())
            assertEquals(event.time, local.toLocalTime())
        }
        val gap = event.copy(time = LocalTime.of(2, 30))
        assertEquals(
            LocalTime.of(3, 30),
            model.at(gap, Planet.EARTH, 4).instant.atZone(gap.zone).toLocalTime(),
        )
        assertEquals(
            LocalTime.of(2, 30),
            model.at(gap, Planet.EARTH, 5).instant.atZone(gap.zone).toLocalTime(),
        )
    }

    @Test
    fun mercuryUsesActualAnchorDuration() {
        val span = Duration.ofDays(365).plusHours(1).toMillis()
        val expected = event.start.plusMillis((span * 87.969 / 365.256).roundToLong())
        assertEquals(expected, model.at(event, Planet.MERCURY, 1).instant)
    }

    @Test
    fun ratiosAndBoundariesAcrossPlanets() {
        for (p in Planet.entries) {
            var prior = event.start
            for (n in 1L..12) {
                val a = model.at(event, p, n)
                val x = n * p.days / Planet.EARTH.days
                val base = event.copy(date = event.date.plusYears(x.toLong())).start
                val end = event.copy(date = event.date.plusYears(x.toLong() + 1)).start
                val expected =
                    base.plusMillis(
                        (Duration.between(base, end).toMillis() * (x % 1)).roundToLong()
                    )
                assertTrue(Duration.between(expected, a.instant).abs().toMillis() <= 1)
                assertTrue(prior < a.instant)
                assertEquals(a, model.next(event, p, a.instant))
                assertEquals(n + 1, model.next(event, p, a.instant.plusNanos(1)).number)
                assertEquals(
                    listOf(a),
                    model.between(
                        listOf(event),
                        setOf(p),
                        a.instant,
                        model.at(event, p, n + 1).instant,
                    ),
                )
                val midpoint = prior.plus(Duration.between(prior, a.instant).dividedBy(2))
                assertEquals(0.5, model.progress(event, p, midpoint).fraction, 1e-8)
                assertEquals(0.0, model.progress(event, p, a.instant).fraction, 0.0)
                prior = a.instant
            }
        }
    }
}

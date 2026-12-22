package com.levieby.orbital

import com.levieby.orbital.domain.*
import java.time.*
import org.junit.Assert.*
import org.junit.Test

class ContractTest {
    private val nova = Event("1", "Nova", LocalDate.of(2020, 1, 1), null, ZoneOffset.UTC)

    @Test
    fun strategiesObeyTheSameTraversalContract() {
        for (model in
            listOf(calendar, astronomy(), Recurrences(AstronomicalCalculator(unavailable)))) {
            for (planet in Planet.entries) {
                assertThrows(IllegalArgumentException::class.java) { model.at(nova, planet, 0) }
                val first = model.at(nova, planet, 1)
                val second = model.at(nova, planet, 2)
                assertTrue(nova.start < first.instant && first.instant < second.instant)
                assertEquals(first, model.next(nova, planet, nova.start.minusSeconds(1)))
                assertEquals(first, model.next(nova, planet, first.instant))
                assertEquals(second, model.next(nova, planet, first.instant.plusNanos(1)))
                assertEquals(
                    listOf(first),
                    model.between(listOf(nova), setOf(planet), first.instant, second.instant),
                )
                val progress = model.progress(nova, planet, first.instant)
                assertEquals(second, progress.next)
                assertEquals(first.instant, progress.previous)
                assertEquals(0.0, progress.fraction, 0.0)
                assertEquals(
                    0.0,
                    model.progress(nova, planet, nova.start.minusSeconds(1)).fraction,
                    0.0,
                )
            }
            assertThrows(IllegalArgumentException::class.java) {
                model.between(emptyList(), emptySet(), nova.start, nova.start.minusSeconds(1))
            }
        }
    }

    @Test
    fun cacheNeverLeaksBetweenPeopleOrSources() {
        var calls = 0
        val source =
            object : OrbitalReturns by unavailable {
                override fun returnAt(p: Planet, origin: Instant, n: Long): Instant {
                    calls++
                    return origin.plusSeconds(100)
                }
            }
        val cached = Recurrences(AstronomicalCalculator(source))
        val friend = nova.copy(id = "2", name = "Aster")
        val a = cached.at(nova, Planet.MARS, 1)
        val b = cached.at(friend, Planet.MARS, 1)
        assertEquals(1, calls)
        assertEquals(friend, b.event)
        assertEquals(a.instant, b.instant)
        val mean = Recurrences(AstronomicalCalculator(unavailable)).at(nova, Planet.MARS, 1)
        assertEquals(Basis.MEAN, mean.basis)
        assertNotEquals(a.instant, mean.instant)
    }

    @Test
    fun outOfRangeJplFallsBackWithoutInventingPositions() {
        val early = nova.copy(date = LocalDate.of(1500, 1, 1))
        val item = astronomy().at(early, Planet.EARTH, 1)
        assertEquals(Basis.MEAN, item.basis)
        assertEquals(early.start.plusMillis(Planet.EARTH.periodMillis), item.instant)
        assertTrue(
            SolarTracks(kernel).calculate(early, early.start).all {
                it.current == null && it.points.isEmpty()
            }
        )
    }
}

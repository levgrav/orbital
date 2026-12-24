package com.levieby.orbital

import com.levieby.orbital.data.*
import com.levieby.orbital.domain.*
import com.levieby.orbital.presentation.*
import java.io.File
import java.nio.ByteBuffer
import java.time.*
import kotlin.math.*
import org.junit.Assert.*
import org.junit.Test

class CatalogTest {
    @Test
    fun schematicRingsRankOnlyVisibleBodiesByOrbitSize() {
        val expected =
            listOf(
                Planet.MERCURY,
                Planet.VENUS,
                Planet.EARTH,
                Planet.MARS,
                Planet.ENCKE,
                Planet.CERES,
                Planet.TEMPEL,
                Planet.CHURYUMOV,
                Planet.JUPITER,
                Planet.SATURN,
                Planet.HALLEY,
                Planet.URANUS,
                Planet.SWIFT_TUTTLE,
                Planet.NEPTUNE,
                Planet.PLUTO,
                Planet.HAUMEA,
                Planet.MAKEMAKE,
                Planet.ERIS,
            )
        assertEquals(Planet.entries.toSet(), expected.toSet())
        for (visible in
            listOf(
                Planet.entries.toList(),
                Planet.entries.reversed(),
                Planet.defaults.toList(),
                listOf(Planet.JUPITER, Planet.MARS, Planet.CERES),
                listOf(Planet.HALLEY, Planet.ENCKE, Planet.NEPTUNE, Planet.PLUTO),
                listOf(Planet.CERES),
                emptyList(),
            )) {
            val rings = schematicRings(visible)
            val ranked = expected.filter { it in visible }
            assertEquals(ranked.size, rings.size)
            ranked.forEachIndexed { index, body -> assertEquals(index + 1, rings.getValue(body)) }
        }
    }

    private val table by lazy {
        val asset =
            listOf("src/main/assets", "app/src/main/assets")
                .map { File(it, "horizons.eph") }
                .first { it.isFile }
        Horizons(ByteBuffer.wrap(asset.readBytes()))
    }
    private val positions =
        object : Positions by kernel {
            override fun position(planet: Planet, instant: Instant) =
                if (planet.small) table.position(planet, instant)
                else kernel.position(planet, instant)
        }
    private val astronomical = Recurrences(AstronomicalCalculator(LongitudeReturns(positions)))
    private val event =
        Event("sample", "Nova", LocalDate.of(2000, 1, 1), LocalTime.NOON, ZoneOffset.UTC)
    private val now = Instant.parse("2026-12-01T16:00:00Z")

    @Test
    fun independentHorizonsChecks() {
        val rows =
            javaClass
                .getResourceAsStream("/horizons-reference.csv")!!
                .bufferedReader()
                .readLines()
                .drop(1)
        assertEquals(10, rows.size)
        for (row in rows) {
            val c = row.split(",")
            val p = Planet.valueOf(c[0])
            val e = event.copy(date = LocalDate.parse(c[1]))
            val pos = positions.position(p, e.start)!!
            val error = hypot(pos.x - c[2].toDouble(), pos.y - c[3].toDouble())
            assertTrue("$p position $error km", error < 100.0)
            assertEquals(p.title, c[4].toLong(), calendar.at(e, p, 1).instant.toEpochMilli())
            val a = astronomical.at(e, p, 1)
            assertEquals(Basis.JPL, a.basis)
            val diff = abs(a.instant.toEpochMilli() - c[5].toLong())
            assertTrue("$p return $diff ms", diff < 120000)
            assertEquals(1L, astronomical.next(e, p, a.instant).number)
            assertEquals(2L, astronomical.next(e, p, a.instant.plusMillis(1)).number)
            assertNull(positions.position(p, p.first.minusMillis(1)))
            assertNotNull(positions.position(p, p.first))
            assertNotNull(positions.position(p, p.last))
            assertNull(positions.position(p, p.last.plusMillis(1)))
            assertEquals(
                Basis.MEAN,
                astronomical.at(e.copy(date = LocalDate.of(1, 1, 1)), p, 1).basis,
            )
            val limit = astronomical.next(e, p, p.last.plusMillis(1))
            assertEquals(Basis.MEAN, limit.basis)
            assertTrue(astronomical.at(e, p, limit.number - 1).instant < limit.instant)
        }
    }

    @Test
    fun selectedBodiesDriveAllViewsAndCards() {
        val set = setOf(Planet.CERES, Planet.HALLEY, Planet.ENCKE)
        assertEquals(Planet.entries.take(8).toSet(), Planet.selection(null))
        assertEquals(set, Planet.selection(set.map { it.name }.toSet()))
        val base = Library(listOf(event))
        assertEquals(Planet.defaults, base.enabled)
        val enabled = base.copy(enabled = set)
        assertSame(base.events, enabled.events)
        val query =
            DashboardQuery(
                MethodLookup { calendar },
                listOf(MethodLabel("CALENDAR", "", "")),
                SolarTracks(positions),
            )
        fun view(tab: Tab) =
            query.run(enabled, Options(LocalDate.of(2026, 12, 1), tab), now, ZoneOffset.UTC)
        assertEquals(set, (view(Tab.ORBITS).content as Content.Orbits).progress.keys)
        val tracks = (view(Tab.SPACE).content as Content.Space).tracks
        assertEquals(set, tracks.map { it.planet }.toSet())
        for (track in tracks) {
            assertTrue(track.points.isNotEmpty())
            assertTrue(
                track.points.zipWithNext().all { (a, b) -> b.turns!! - a.turns!! in 0.0..0.010001 }
            )
        }
        assertTrue(
            (view(Tab.PEOPLE).content as Content.People).next.values.all { it.planet in set }
        )
        val primary = calendar.at(event, Planet.CERES, 1)
        val other = event.copy(id = "other", name = "Ari")
        val choices =
            cardFor(primary, listOf(event, other), event.zone, calendar, setOf(Planet.CERES))
                .choices
        assertEquals(listOf("Nova", "Ari"), choices.map { it.name })
        assertTrue(choices.all { it.planet == Planet.CERES })
        val future = event.copy(date = LocalDate.of(1960, 1, 1))
        for (p in listOf(Planet.SWIFT_TUTTLE, Planet.HALLEY)) {
            val progress = astronomical.progress(future, p, future.start.plusSeconds(86400))
            assertTrue(progress.fraction in 0.0..0.01)
        }
    }

    @Test
    fun disabledAlarmsPauseAndResumeWithoutEditingEvents() {
        var scheduled: Instant? = null
        val coordinator =
            ReminderCoordinator(
                MethodLookup { calendar },
                Clock.fixed(now, ZoneOffset.UTC),
                object : Alarm {
                    override val due: Instant?
                        get() = scheduled

                    override fun replace(instant: Instant?) {
                        scheduled = instant
                    }
                },
                CelebrationNotifier { fail("Hidden reminder fired") },
            )
        val e = event.copy(reminders = setOf(Planet.ENCKE))
        val disabled = Library(listOf(e))
        val enabled = disabled.copy(enabled = setOf(Planet.ENCKE))
        coordinator.schedule(enabled)
        assertEquals(calendar.next(e, Planet.ENCKE, now).instant, scheduled)
        coordinator.schedule(disabled)
        assertNull(scheduled)
        scheduled = now
        coordinator.restore(disabled)
        assertNull(scheduled)
        coordinator.restore(enabled)
        assertNotNull(scheduled)
        assertEquals(listOf(e), EventJson.decode(EventJson.encode(enabled.events)))
    }
}

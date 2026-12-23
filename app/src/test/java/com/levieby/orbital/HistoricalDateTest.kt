package com.levieby.orbital

import com.levieby.orbital.data.EventJson
import com.levieby.orbital.domain.*
import com.levieby.orbital.presentation.EventDateInput
import java.time.*
import org.junit.Assert.*
import org.junit.Test

class HistoricalDateTest {
    private val july =
        Event(
            "1776",
            "Independence Day",
            LocalDate.of(1776, 7, 4),
            null,
            ZoneId.of("America/New_York"),
            setOf(Planet.EARTH),
            EventKind.ANNIVERSARY,
        )
    private val now = Instant.parse("2026-06-01T00:00:00Z")
    private val jpl = astronomy()

    @Test
    fun acceptsTypedAndPastedDatesWithoutThePlatformPicker() {
        for (date in
            listOf(
                "0001-01-01",
                "0004-02-29",
                "1500-03-01",
                "1582-10-10",
                "1600-02-29",
                "1776-07-04",
                "1899-12-31",
                "1900-01-01",
                "2000-02-29",
                "9999-12-31",
            )) {
            val digits = date.replace("-", "")
            assertEquals(digits, EventDateInput.digits(date))
            assertEquals(digits, EventDateInput.digits(digits))
            assertEquals(LocalDate.parse(date), EventDateInput.parse(digits))
            assertEquals(digits, EventDateInput.format(LocalDate.parse(date)))
        }
        assertEquals("17760704", EventDateInput.digits("١٧٧٦٠٧٠٤"))
        assertNull(EventDateInput.digits("177607041"))
        assertNull(EventDateInput.digits("1776/7/4"))
    }

    @Test
    fun incompleteDatesAndInvalidLeapDaysCannotBeSaved() {
        for (v in
            listOf(
                "",
                "00000101",
                "177607",
                "1776074",
                "17760014",
                "17761301",
                "17760431",
                "15000229",
                "17000229",
                "18000229",
                "19000229",
                "21000229",
            )) {
            assertNull(v, EventDateInput.parse(v))
        }
    }

    @Test
    fun historicEditPreservesTimeZoneAndOtherEvents() {
        val dated = july.copy(date = LocalDate.of(1, 1, 1))
        val records = Library(listOf(dated, nova), "JPL")
        val edited = records.save(july.copy(time = LocalTime.of(14, 35)))
        for (library in listOf(records, edited, edited.save(july))) {
            assertEquals(library.events, EventJson.decode(EventJson.encode(library.events)))
            assertEquals(nova, library.events.last())
        }
        val earth = calendar.next(edited.events.first(), Planet.EARTH, now)
        assertEquals(
            LocalDateTime.of(2026, 7, 4, 14, 35),
            earth.instant.atZone(july.zone).toLocalDateTime(),
        )
        assertEquals(
            Instant.parse("2026-07-04T04:00:00Z"),
            calendar.next(july, Planet.EARTH, now).instant,
        )
        val leap = july.copy(date = LocalDate.of(1600, 2, 29))
        assertEquals(
            LocalDate.of(1900, 2, 28),
            calendar.at(leap, Planet.EARTH, 300).instant.atZone(leap.zone).toLocalDate(),
        )
        assertEquals(
            LocalDate.of(2000, 2, 29),
            calendar.at(leap, Planet.EARTH, 400).instant.atZone(leap.zone).toLocalDate(),
        )
    }

    @Test
    fun independenceDayReturnsAndSharingUseTheSelectedMethod() {
        for (method in listOf(calendar, jpl)) {
            val next = method.next(july, Planet.EARTH, now)
            assertEquals(250L, next.number)
            assertEquals(if (method == calendar) Basis.CALENDAR else Basis.JPL, next.basis)
            if (method == jpl) {
                val residual = physical.fraction(Planet.EARTH, july.start, next.instant)!!
                assertTrue(residual < 1e-7 || residual > 1 - 1e-7)
                assertNotEquals(calendar.at(july, Planet.EARTH, 250).instant, next.instant)
            }
            assertEquals(next, method.next(july, Planet.EARTH, next.instant))
            assertEquals(251L, method.next(july, Planet.EARTH, next.instant.plusMillis(1)).number)
            val card = cardFor(next, listOf(july), july.zone, method)
            assertEquals("250th Earth anniversary", card.content.entries.single().label)
            assertFalse(card.content.description.contains("1776"))
        }
    }

    @Test
    fun preCoverageUsesMeanPeriodsAndNoFictitiousOriginalPositions() {
        for (date in
            listOf(LocalDate.of(1, 1, 1), LocalDate.of(1492, 10, 12), LocalDate.of(1549, 12, 31))) {
            val event = july.copy(date = date, zone = ZoneOffset.UTC)
            assertEquals(
                2026L - date.year + (if (date.monthValue < 6) 1 else 0),
                calendar.next(event, Planet.EARTH, now).number,
            )
            for (p in Planet.entries) {
                val next = jpl.next(event, p, now)
                assertEquals(Basis.MEAN, next.basis)
                assertEquals(event.start.plusMillis(p.periodMillis * next.number), next.instant)
                assertEquals(next, jpl.progress(event, p, now).next)
                val previous =
                    if (next.number == 1L) event.start
                    else jpl.at(event, p, next.number - 1).instant
                assertTrue(previous < now)
            }
            val tracks = SolarTracks(kernel).calculate(event, now)
            assertTrue(
                tracks.all {
                    it.origin == null &&
                        it.current != null &&
                        it.traveled.isEmpty() &&
                        it.progress == null
                }
            )
        }
        val edge = july.copy(date = LocalDate.of(1550, 1, 1), zone = ZoneOffset.UTC)
        assertEquals(Basis.JPL, jpl.next(edge, Planet.EARTH, now).basis)
        assertEquals(
            Basis.MEAN,
            jpl.next(edge.copy(zone = ZoneOffset.ofHours(1)), Planet.EARTH, now).basis,
        )
    }

    @Test
    fun historicRemindersFollowEachMethodAndAdvanceAfterDelivery() {
        val alarm =
            object : Alarm {
                override var due: Instant? = null

                override fun replace(instant: Instant?) {
                    due = instant
                }
            }
        val posted = mutableListOf<Anniversary>()
        fun scheduler(at: Instant) =
            ReminderCoordinator(
                MethodLookup { if (it == "JPL") jpl else calendar },
                Clock.fixed(at, ZoneOffset.UTC),
                alarm,
                CelebrationNotifier { posted.add(it) },
            )
        for (event in listOf(july, july.copy(date = LocalDate.of(1, 1, 1)))) {
            for ((id, model) in listOf("CALENDAR" to calendar, "JPL" to jpl)) {
                val library = Library(listOf(event), id)
                val next = model.next(event, Planet.EARTH, now)
                scheduler(now).schedule(library)
                assertEquals(next.instant, alarm.due)
                scheduler(next.instant).restore(library)
                assertEquals(next, posted.last())
                assertTrue(alarm.due!! > next.instant)
            }
        }
        assertEquals(4, posted.size)
    }
}

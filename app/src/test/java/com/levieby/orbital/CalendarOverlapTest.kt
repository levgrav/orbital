package com.levieby.orbital

import com.levieby.orbital.domain.*
import com.levieby.orbital.presentation.*
import java.time.*
import org.junit.Assert.*
import org.junit.Test

class CalendarOverlapTest {
    private val first = nova.copy(id = "Aa", name = "Ari", time = LocalTime.NOON)
    private val second = first.copy(id = "BB", name = "Bea")
    private val third = first.copy(id = "BC", name = "Cora")

    private fun earth(e: Event) = calendar.at(e, Planet.EARTH, 3)

    @Test
    fun twoDifferentEventsWithTheSameColorHaveTwoMarkers() {
        assertEquals(personColor(first), personColor(second))
        val pair = DayMarkers(listOf(earth(first), earth(second)))
        assertEquals(listOf(personColor(first), personColor(first)), pair.colors)
        assertEquals(0, pair.overflow)
        assertNull(pair.overflowLabel)
        assertEquals("2 celebrations", pair.description)
        assertNotEquals(personColor(first), personColor(third))
        val mixed = DayMarkers(listOf(earth(first), earth(third), earth(second)))
        assertEquals(
            listOf(personColor(first), personColor(third), personColor(second)),
            mixed.colors,
        )
        assertEquals(0, mixed.overflow)
        assertNull(mixed.overflowLabel)
    }

    @Test
    fun samePersonOnTwoPlanetsStillCountsTwice() {
        val item = earth(first)
        val markers = DayMarkers(listOf(item, item.copy(planet = Planet.MARS)))
        assertEquals(2, markers.total)
        assertEquals(2, markers.colors.size)
        assertEquals(0, markers.overflow)
    }

    @Test
    fun overflowAndTotalCountEntriesIncludingDuplicates() {
        val items = List(124) { earth(first.copy(id = "id-$it")) }
        for (n in 0..items.size) {
            val markers = DayMarkers(items.take(n))
            assertEquals(n, markers.total)
            if (n <= 3) assertNull(markers.overflowLabel)
            else assertEquals("+${n-3}", markers.overflowLabel)
            assertEquals(minOf(n, 3), markers.colors.size)
            assertEquals(maxOf(0, n - 3), markers.overflow)
            assertEquals(n, markers.colors.size + markers.overflow)
        }
        assertEquals("No celebrations", DayMarkers(emptyList()).description)
        assertEquals("1 celebration", DayMarkers(items.take(1)).description)
        assertEquals("124 celebrations", DayMarkers(items).description)
    }

    @Test
    fun filtersDriveCountsAndDetailListsWhileSharingKeepsAllChoices() {
        val events =
            listOf(first, second, third) +
                List(12) { first.copy(id = "other-$it", name = "Other $it") }
        val methods = mapOf("CALENDAR" to calendar, "JPL" to astronomy())
        val query =
            DashboardQuery(
                MethodLookup { methods.getValue(it) },
                methods.keys.map { MethodLabel(it, it, it) },
                SolarTracks(kernel),
            )
        for ((id, model) in methods) {
            val day = model.at(first, Planet.EARTH, 3).instant.atZone(first.zone).toLocalDate()
            val options = Options(day, planets = setOf(Planet.EARTH))
            fun screen(filters: Options) =
                query.run(
                    Library(events, id),
                    filters,
                    day.atStartOfDay(first.zone).toInstant(),
                    first.zone,
                )
            fun matches(state: Dashboard) = (state.content as Content.Dates).days[day].orEmpty()
            val visible = matches(screen(options))
            assertEquals(events.map { it.id }.toSet(), visible.map { it.event.id }.toSet())
            assertEquals(15, visible.size)
            assertEquals(12, DayMarkers(visible).overflow)
            assertEquals(
                0,
                DayMarkers(matches(screen(options.copy(planets = setOf(Planet.MARS))))).total,
            )
            val filtered = screen(options.copy(person = second.id))
            val only = matches(filtered).single()
            assertEquals(second.id, only.event.id)
            assertEquals(1, DayMarkers(listOf(only)).total)
            val draft = query.card(only, filtered)
            assertEquals(15, draft.choices.size)
            assertEquals("Bea", draft.content.entries.single().name)
            assertEquals(2, draft.toggle(1).content.entries.size)
        }
    }
}

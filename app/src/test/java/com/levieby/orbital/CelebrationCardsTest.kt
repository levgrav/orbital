package com.levieby.orbital

import com.levieby.orbital.domain.*
import java.time.*
import org.junit.Assert.*
import org.junit.Test

class CelebrationCardsTest {
    private val chicago = ZoneId.of("America/Chicago")
    private val mira =
        Event(
            "private-id",
            "Mira",
            LocalDate.of(2006, 4, 25),
            LocalTime.NOON,
            chicago,
            kind = EventKind.BIRTHDAY,
        )
    private val mars = calendar.at(mira, Planet.MARS, 11)

    @Test
    fun accurateOrbitalLabels() {
        assertEquals(
            listOf("1st", "2nd", "3rd", "4th", "11th", "12th", "13th", "21st", "112th"),
            listOf(1L, 2L, 3L, 4L, 11L, 12L, 13L, 21L, 112L).map(::ordinal),
        )
        val single = cardFor(mars, listOf(mira), chicago, calendar)
        assertEquals("11th Mars birthday", single.choices.first().label)
        assertEquals(1, single.choices.size)
        assertFalse(single.content.joint)
        assertNull(single.shareText)
        assertThrows(IllegalArgumentException::class.java) { single.toggle(0) }
    }

    @Test
    fun sameDayIsLocalAndSelectableOutsideFilters() {
        assertEquals(LocalDate.of(2027, 1, 1), mars.instant.atZone(chicago).toLocalDate())
        val friend = nova.copy(kind = EventKind.ANNIVERSARY)
        val late = friend.copy(id = "2", name = "Eden", time = LocalTime.of(23, 55))
        val nextDay = friend.copy(id = "3", name = "Zed", date = friend.date.plusDays(1))
        val all = listOf(mira, friend, late, nextDay)
        val d = cardFor(mars, all, chicago, calendar)
        assertEquals(3, d.choices.size)
        // Mira and Eden are already on January 2 in UTC, which adds Zed and excludes Nova.
        assertEquals(LocalDate.of(2027, 1, 2), mars.instant.atZone(ZoneOffset.UTC).toLocalDate())
        assertEquals(
            listOf("Mira", "Eden", "Zed"),
            cardFor(mars, all, ZoneOffset.UTC, calendar).choices.map { it.name },
        )
        assertEquals("3rd Earth anniversary", d.choices[1].label)
        assertFalse(d.content.description.contains("Nova"))
        val both = d.toggle(2).toggle(1)
        assertEquals(listOf("Mira", "Nova", "Eden"), both.content.entries.map { it.name })
        assertFalse(both.toggle(1).toggle(2).content.joint)
    }

    @Test
    fun astronomicalDayUsesPhysicalReturns() {
        val method = astronomy()
        val first = method.at(nova, Planet.EARTH, 3)
        val people = listOf(nova, nova.copy(id = "other", name = "Sol"))
        assertEquals(LocalDate.of(2026, 12, 31), first.instant.atZone(chicago).toLocalDate())
        val draft = cardFor(first, people, chicago, method)
        assertEquals(listOf("Nova", "Sol"), draft.choices.map { it.name })
        assertEquals("3rd Earth birthday", draft.choices[1].label)
    }

    @Test
    fun privacyAndLongNames() {
        val d = cardFor(mars, listOf(mira), chicago, calendar)
        val name = "Zoë ⭐ 星 ".repeat(9).trim()
        val edited = d.rename(0, name).copy(message = "  With love!  ", includeLink = true)
        assertEquals(name, edited.content.entries.single().name)
        assertEquals("With love!", edited.content.message)
        assertEquals("Mira", mira.name)
        assertEquals(DOWNLOAD_URL, edited.shareText)
        for (privateField in listOf("Mira", "private-id", "America/Chicago", "2006", "12:00")) {
            assertFalse(edited.content.toString().contains(privateField))
        }
    }

    @Test
    fun rowsStayClearOfMessageAndEachOther() {
        assertEquals(1350, CardGeometry(1).height)
        assertTrue(CardGeometry(17).height <= CardGeometry.MAX_HEIGHT)
        assertTrue(CardGeometry(18).height > CardGeometry.MAX_HEIGHT)
        for (n in 2..17) {
            val frame = CardGeometry(n)
            val tops = (0 until n).map(frame::rowTop)
            assertTrue(tops.first() > 288)
            assertTrue(tops.zipWithNext().all { (a, b) -> b - a >= 326 })
            assertTrue(tops.last() + 326 < frame.messageTop)
            assertEquals(282, frame.height - frame.messageTop)
        }
    }
}

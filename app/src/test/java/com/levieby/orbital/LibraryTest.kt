package com.levieby.orbital

import com.levieby.orbital.data.EventJson
import com.levieby.orbital.domain.*
import java.time.*
import org.junit.Assert.*
import org.junit.Test

internal val nova =
    Event(
        "nova040",
        "Nova",
        LocalDate.of(2024, 1, 1),
        LocalTime.MIDNIGHT,
        ZoneId.of("America/Chicago"),
        setOf(Planet.EARTH),
        EventKind.BIRTHDAY,
    )

internal class MemoryStore(var value: Library = Library(listOf(nova))) : LibraryStore {
    var failRead = false
    var failWrite = false

    override fun read(): Library {
        check(!failRead)
        return value
    }

    override fun save(previous: Library, next: Library) {
        check(!failWrite && previous == value)
        value = next
    }
}

internal class FakeReminders : Reminders {
    val calls = mutableListOf<Library>()
    var fail = false

    override fun restore(library: Library) = schedule(library)

    override fun schedule(library: Library) {
        check(!fail)
        calls.add(library)
    }
}

class LibraryTest {
    private val store = MemoryStore()
    private val alarms = FakeReminders()
    private val library = ManageLibrary(store, alarms)

    @Test
    fun legacyRowsAndRoundTrip() {
        val old = """[{"id":"a","name":"Star","date":"2000-02-29","zone":"UTC"}]"""
        val event = EventJson.decode(old).single()
        assertEquals(EventKind.ANNIVERSARY, event.kind)
        assertNull(event.time)
        assertTrue(event.reminders.isEmpty())
        val events =
            listOf(event, nova.copy(name = "Nova & Sol ✨", reminders = Planet.entries.toSet()))
        assertEquals(events, EventJson.decode(EventJson.encode(events)))
    }

    @Test
    fun legacyOtherKeepsIdentityTimeAndAlarmsWhenEdited() {
        val expected =
            nova.copy(
                name = "Independence Day",
                date = LocalDate.of(1776, 7, 4),
                zone = ZoneId.of("America/New_York"),
                time = LocalTime.of(9, 15),
                kind = EventKind.ANNIVERSARY,
                reminders = setOf(Planet.EARTH, Planet.CERES),
            )
        val raw = EventJson.encode(listOf(expected)).replace("ANNIVERSARY", "EVENT")
        val row = EventJson.decode(raw).single()
        assertEquals(expected, row)
        val edited = row.copy(name = "Founding day")
        val encoded = EventJson.encode(listOf(edited))
        assertTrue(encoded.contains("ANNIVERSARY"))
        assertEquals(expected.copy(name = "Founding day"), EventJson.decode(encoded).single())
        assertThrows(Exception::class.java) { EventJson.decode(raw.replace("EVENT", "UNKNOWN")) }
    }

    @Test
    fun refusePartialAndAmbiguousReads() {
        val row = EventJson.encode(listOf(nova)).drop(1).dropLast(1)
        for (raw in
            listOf(
                "broken",
                "[$row] trailing",
                "[$row]".replace("2024-01-01", "0000-01-01"),
                "[$row]".replace("2024-01-01", "+10000-01-01"),
                "[$row,{}]",
                "[$row,$row]",
                "[$row]".replace("EARTH", "UNKNOWN"),
                "[$row]".replace("America/Chicago", "Bad/Zone"),
            )) {
            assertThrows(Exception::class.java) { EventJson.decode(raw) }
        }
    }

    @Test
    fun failedReadsAndWritesDoNotReplaceDataOrAlarms() {
        store.failRead = true
        assertThrows(IllegalStateException::class.java) { library.change { it.remove(nova.id) } }
        store.failRead = false
        store.failWrite = true
        assertThrows(IllegalStateException::class.java) { library.change { it.remove(nova.id) } }
        assertEquals(listOf(nova), store.read().events)
        assertTrue(alarms.calls.isEmpty())
    }

    @Test
    fun alarmFailureLeavesSuccessfulEditIntact() {
        alarms.fail = true
        assertTrue(library.change { it.save(nova.copy(name = "Sol")) }.alarmFailed)
        alarms.fail = false
        val reloaded = library.load()
        assertFalse(reloaded.alarmFailed)
        assertEquals("Sol", reloaded.library.events.single().name)
        assertEquals(reloaded.library, alarms.calls.single())
    }

    @Test
    fun methodSwitchDoesNotRewritePeople() {
        val updated = library.change { it.copy(methodId = "JPL") }
        assertEquals(listOf(nova), updated.library.events)
        assertEquals(updated.library, alarms.calls.single())
        assertEquals(updated, library.load())
    }
}

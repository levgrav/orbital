package com.levieby.orbital

import com.levieby.orbital.domain.*
import java.time.*
import org.junit.Assert.*
import org.junit.Test

class ReminderTest {
    private class TestAlarm(override var due: Instant? = null) : Alarm {
        override fun replace(instant: Instant?) {
            due = instant
        }
    }

    private val birthday = Instant.parse("2027-01-01T06:00:00Z")
    private val alarm = TestAlarm()
    private val posted = mutableListOf<Anniversary>()
    private val library = Library(listOf(nova))

    private fun scheduler(time: Instant) =
        ReminderCoordinator(
            MethodLookup { if (it == "JPL") astronomy() else calendar },
            Clock.fixed(time, ZoneOffset.UTC),
            alarm,
            CelebrationNotifier { posted.add(it) },
        )

    @Test
    fun methodAndPlanetChangesReplaceTheAlarm() {
        val now = Instant.parse("2026-12-22T20:00:00Z")
        val coordinator = scheduler(now)
        coordinator.schedule(library)
        assertEquals(birthday, alarm.due)
        coordinator.schedule(library.copy(methodId = "JPL"))
        assertEquals(Instant.parse("2027-01-01T00:27:52.600Z"), alarm.due)
        coordinator.schedule(library.save(nova.copy(reminders = setOf(Planet.MARS))))
        assertEquals(calendar.next(nova, Planet.MARS, now).instant, alarm.due)
        coordinator.schedule(library.remove(nova.id))
        assertNull(alarm.due)
    }

    @Test
    fun coincidingDueEventsDeliveredOnceThenAdvanced() {
        alarm.due = birthday
        val all =
            library.save(nova.copy(id = "2")).save(nova.copy(id = "3", reminders = emptySet()))
        val coordinator = scheduler(birthday)
        repeat(2) { coordinator.restore(all) }
        assertEquals(listOf(nova.id, "2"), posted.map { it.event.id })
        assertTrue(alarm.due!! > birthday)
    }

    @Test
    fun earlyRestoreAndStaleAlarmSkipDelivery() {
        alarm.due = birthday
        scheduler(birthday.minusMillis(1)).restore(library)
        assertEquals(birthday, alarm.due)
        scheduler(birthday.plusSeconds(86401)).restore(library)
        assertTrue(posted.isEmpty())
        assertTrue(alarm.due!! > birthday)
    }

    @Test
    fun lateAlarmIsRecoveredWithinOneDay() {
        alarm.due = birthday
        scheduler(birthday.plusSeconds(3600)).restore(library)
        assertEquals(birthday, posted.single().instant)
    }
}

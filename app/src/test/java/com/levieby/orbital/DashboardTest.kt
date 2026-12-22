package com.levieby.orbital

import com.levieby.orbital.domain.*
import com.levieby.orbital.presentation.*
import java.time.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardTest {
    private val clock = Clock.fixed(Instant.parse("2026-12-22T20:00:00Z"), nova.zone)
    private val options = Options(LocalDate.now(clock))
    private val library = Library(listOf(nova))
    private val methods = mapOf("CALENDAR" to calendar, "JPL" to astronomy())
    private val query =
        DashboardQuery(
            MethodLookup { methods.getValue(it) },
            methods.keys.map { MethodLabel(it, it, it) },
            SolarTracks(kernel),
        )

    private fun screen(tab: Tab, id: String, birth: Boolean = false) =
        query.run(
            library.copy(methodId = id),
            options.copy(tab = tab, atBirth = birth),
            clock.instant(),
            clock.zone,
        )

    @Test
    fun physicalTrackIsIndependentOfCelebrationMethod() {
        val now = screen(Tab.SPACE, "JPL").content as Content.Space
        assertEquals(now, screen(Tab.SPACE, "CALENDAR").content)
        assertTrue(now.tracks.all { it.traveled.isNotEmpty() && it.current != null })
        val birth = screen(Tab.SPACE, "CALENDAR", true).content as Content.Space
        assertEquals(nova.start, birth.time)
        assertTrue(birth.tracks.all { it.current == it.origin && it.progress == 0.0 })
    }

    @Test
    fun calendarUpcomingPeopleAndChartsAgree() {
        for (id in methods.keys) {
            val upcoming = (screen(Tab.UPCOMING, id).content as Content.Dates).days
            val next = upcoming.values.first().first()
            val people = screen(Tab.PEOPLE, id).content as Content.People
            val orbits = screen(Tab.ORBITS, id).content as Content.Orbits
            assertEquals(next, people.next.getValue(nova.id))
            assertEquals(next, orbits.progress.getValue(next.planet).next)
            assertEquals(next, orbits.marks.getValue(next.planet).first())
            val month = screen(Tab.CALENDAR, id).content as Content.Dates
            assertEquals(id == "JPL", month.days.values.flatten().contains(next))
        }
    }

    @Test
    fun viewModelSerializesEditsAndShowsLatestQuery() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val store = MemoryStore()
            val vm =
                OrbitalViewModel(
                    ManageLibrary(store, FakeReminders()),
                    query,
                    clock,
                    dispatcher,
                    dispatcher,
                )
            advanceUntilIdle()
            assertEquals("CALENDAR", vm.screen!!.method.id)
            vm.save(nova.copy(id = "other"))
            vm.choose("JPL")
            vm.update { it.copy(tab = Tab.PEOPLE) }
            vm.update {
                it.copy(
                    tab = Tab.UPCOMING,
                    planets = setOf(Planet.EARTH),
                    person = nova.id,
                    choosing = true,
                )
            }
            advanceUntilIdle()
            val state = vm.screen!!
            assertEquals("JPL", state.method.id)
            assertEquals(2, state.sorted.size)
            assertEquals(2, state.choices.size)
            assertEquals(Tab.UPCOMING, state.options.tab)
            assertEquals(1, (state.content as Content.Dates).days.values.flatten().size)
            store.failWrite = true
            vm.delete(nova.id)
            advanceUntilIdle()
            assertNotNull(vm.warning)
            assertEquals(2, vm.screen!!.sorted.size)
        } finally {
            Dispatchers.resetMain()
        }
    }
}

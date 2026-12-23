package com.levieby.orbital.domain

data class Library(
    val events: List<Event> = emptyList(),
    val methodId: String = "CALENDAR",
    val enabled: Set<Planet> = Planet.defaults,
) {
    init {
        require(enabled.isNotEmpty())
    }

    fun save(event: Event): Library {
        val updated =
            if (events.any { it.id == event.id })
                events.map { if (it.id == event.id) event else it }
            else events + event
        return copy(events = updated)
    }

    fun remove(id: String) = copy(events = events.filterNot { it.id == id })
}

interface LibraryStore {
    fun read(): Library

    fun save(previous: Library, next: Library)
}

fun interface MethodLookup {
    fun resolve(id: String): Recurrences
}

interface Reminders {
    fun restore(library: Library)

    fun schedule(library: Library)
}

data class LibraryResult(val library: Library, val alarmFailed: Boolean)

/**
 * One application-scoped lock serializes UI changes with boot, update and alarm broadcasts. All
 * callers dispatch these blocking operations to a worker.
 */
class ManageLibrary(private val store: LibraryStore, private val reminders: Reminders) {
    @Synchronized
    fun load(): LibraryResult {
        val library = store.read()
        return withAlarm(library) { reminders.restore(library) }
    }

    @Synchronized
    fun change(update: (Library) -> Library): LibraryResult {
        val previous = store.read()
        val next = update(previous)
        if (previous != next) store.save(previous, next)
        return withAlarm(next) { reminders.schedule(next) }
    }

    // A scheduling failure must not be mistaken for a failed event save.
    private inline fun withAlarm(library: Library, action: () -> Unit): LibraryResult {
        return try {
            action()
            LibraryResult(library, false)
        } catch (_: Exception) {
            LibraryResult(library, true)
        }
    }
}

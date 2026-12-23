package com.levieby.orbital.domain

import java.time.*

interface Alarm {
    val due: Instant?

    fun replace(instant: Instant?)
}

fun interface CelebrationNotifier {
    fun notify(anniversary: Anniversary)
}

class ReminderCoordinator(
    private val methods: MethodLookup,
    private val clock: Clock,
    private val alarm: Alarm,
    private val notifier: CelebrationNotifier,
) : Reminders {
    override fun schedule(library: Library) {
        replace(library, Instant.ofEpochMilli(clock.millis() + 1))
    }

    private fun replace(library: Library, from: Instant) {
        val method = methods.resolve(library.methodId)
        val next =
            library.events
                .asSequence()
                .flatMap { event ->
                    event.reminders
                        .asSequence()
                        .filter { it in library.enabled }
                        .map { method.next(event, it, from).instant }
                }
                .minOrNull()
        alarm.replace(next)
    }

    override fun restore(library: Library) {
        val now = Instant.ofEpochMilli(clock.millis())
        val due = alarm.due
        val until = now.plusMillis(1)
        val pending =
            if (due != null && due <= now && due >= now.minus(Duration.ofDays(1))) {
                val method = methods.resolve(library.methodId)
                library.events.flatMap {
                    method.between(listOf(it), it.reminders.intersect(library.enabled), due, until)
                }
            } else emptyList()
        // Advance before posting so repeated boot/activity callbacks do not double-deliver.
        replace(library, until)
        pending.forEach(notifier::notify)
    }
}

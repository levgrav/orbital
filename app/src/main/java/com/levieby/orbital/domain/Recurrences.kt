package com.levieby.orbital.domain

import java.time.*
import java.time.temporal.ChronoUnit

/** A positive ordinal has one timestamp, strictly increasing for a given event and planet. */
interface CalculationMethod {
    fun anniversary(event: Event, planet: Planet, number: Long): Anniversary

    /** The interval includes previous and excludes next. */
    fun fraction(previous: Instant, now: Instant, next: Anniversary): Double {
        val cycle = Duration.between(previous, next.instant).toMillis()
        return (Duration.between(previous, now).toMillis().toDouble() / cycle).coerceIn(0.0, 1.0)
    }
}

/** Inclusive next, half-open date ranges and strictly future countdowns for all strategies. */
class Recurrences(private val method: CalculationMethod) {
    fun at(event: Event, planet: Planet, number: Long): Anniversary {
        require(number >= 1)
        return method.anniversary(event, planet, number)
    }

    fun next(event: Event, planet: Planet, from: Instant): Anniversary {
        var n =
            (ChronoUnit.MILLIS.between(event.start, from) / planet.periodMillis).coerceAtLeast(1)
        var result = at(event, planet, n)
        while (result.instant < from) result = at(event, planet, ++n)
        while (n > 1) {
            val earlier = at(event, planet, n - 1)
            if (earlier.instant < from) break
            result = earlier
            n--
        }
        return result
    }

    fun progress(event: Event, planet: Planet, now: Instant): OrbitProgress {
        val next = next(event, planet, now.plusNanos(1))
        val previous =
            if (next.number == 1L) event.start else at(event, planet, next.number - 1).instant
        val fraction = if (now <= previous) 0.0 else method.fraction(previous, now, next)
        return OrbitProgress(next, fraction, previous)
    }

    fun between(
        events: List<Event>,
        planets: Set<Planet>,
        from: Instant,
        until: Instant,
    ): List<Anniversary> {
        require(until >= from)
        return buildList {
                for (event in events) for (planet in planets) {
                    var item = next(event, planet, from)
                    while (item.instant < until) {
                        add(item)
                        item = at(event, planet, item.number + 1)
                    }
                }
            }
            .sortedBy { it.instant }
    }
}

package com.levieby.orbital.domain

import java.time.Instant

interface OrbitalReturns {
    fun returnAt(p: Planet, origin: Instant, n: Long): Instant?

    fun lastCovered(p: Planet, origin: Instant): Long = 0

    fun fraction(planet: Planet, origin: Instant, time: Instant): Double?
}

class AstronomicalCalculator(private val source: OrbitalReturns) : CalculationMethod {
    private data class Key(val origin: Instant, val planet: Planet, val number: Long)

    // Instance-local cache, scoped to one source. Solve outside the monitor.
    private val cache =
        object : LinkedHashMap<Key, Instant>(128, .75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Key, Instant>?) =
                size > 4096
        }

    override fun anniversary(event: Event, planet: Planet, number: Long): Anniversary {
        val key = Key(event.start, planet, number)
        val instant =
            synchronized(cache) { cache[key] }
                ?: source.returnAt(planet, key.origin, number)?.also {
                    synchronized(cache) { cache[key] = it }
                }
        if (instant != null) return Anniversary(event, planet, number, instant, Basis.JPL)
        val covered =
            if (planet.small) source.lastCovered(planet, key.origin).coerceIn(0, number - 1) else 0
        val anchor = if (covered == 0L) key.origin else anniversary(event, planet, covered).instant
        val estimate = anchor.plusMillis(Math.multiplyExact(number - covered, planet.periodMillis))
        return Anniversary(event, planet, number, estimate, Basis.MEAN)
    }

    override fun fraction(previous: Instant, now: Instant, next: Anniversary): Double =
        source.fraction(next.planet, next.event.start, now) ?: super.fraction(previous, now, next)
}

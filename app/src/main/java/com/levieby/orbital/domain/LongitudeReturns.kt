package com.levieby.orbital.domain

import java.time.*
import kotlin.math.*

class LongitudeReturns(private val positions: Positions) : OrbitalReturns {
    override fun fraction(planet: Planet, origin: Instant, time: Instant): Double? {
        val start = positions.position(planet, origin) ?: return null
        val current = positions.position(planet, time) ?: return null
        if (start.turns != null && current.turns != null) {
            val distance = current.turns - start.turns
            return distance - floor(distance)
        }
        return modAngle(current.longitude - start.longitude) / (2 * PI)
    }

    override fun lastCovered(p: Planet, origin: Instant): Long {
        val start = positions.position(p, origin)?.turns ?: return 0
        val end = positions.position(p, p.last)?.turns ?: return 0
        return floor(end - start).toLong()
    }

    private fun turns(p: Planet, origin: Instant, time: Instant, originLongitude: Double): Double? {
        val pos = positions.position(p, time) ?: return null
        val f = modAngle(pos.longitude - originLongitude) / (2 * PI)
        val mean = Duration.between(origin, time).toMillis().toDouble() / p.periodMillis
        return f + round(mean - f)
    }

    /**
     * Find the next crossing of the original longitude at an integer unwrapped turn. Mean periods
     * are used only to identify and bracket each turn, never to timestamp it.
     */
    override fun returnAt(p: Planet, origin: Instant, n: Long): Instant? {
        val first = positions.position(p, origin) ?: return null
        if (p.small) {
            val target = (first.turns ?: return null) + n
            if ((positions.position(p, p.last)?.turns ?: return null) < target) return null
            var low = origin.toEpochMilli()
            var high = p.last.toEpochMilli()
            while (high - low > 1) {
                val mid = low + (high - low) / 2
                val phase = positions.position(p, Instant.ofEpochMilli(mid))?.turns ?: return null
                if (phase < target) low = mid else high = mid
            }
            return Instant.ofEpochMilli(high)
        }
        val estimate = origin.plusMillis(Math.multiplyExact(p.periodMillis, n))
        val margin = (p.periodMillis * .46).roundToLong()
        var lo = maxOf(estimate.minusMillis(margin), positions.minimum, origin).toEpochMilli()
        var hi = minOf(estimate.plusMillis(margin), positions.maximum).toEpochMilli()
        if (lo >= hi) return null
        val fn: (Long) -> Double? = { t ->
            turns(p, origin, Instant.ofEpochMilli(t), first.longitude)?.minus(n)
        }
        val low = fn(lo) ?: return null
        val high = fn(hi) ?: return null
        if (low > 0 || high < 0) return null
        while (hi - lo > 1) {
            val mid = lo + (hi - lo) / 2
            if ((fn(mid) ?: return null) < 0) lo = mid else hi = mid
        }
        return Instant.ofEpochMilli(hi)
    }
}

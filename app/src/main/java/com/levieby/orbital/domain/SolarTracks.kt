package com.levieby.orbital.domain

import java.time.*

data class Track(
    val planet: Planet,
    val points: List<Position>,
    val traveled: List<Position>,
    val current: Position?,
    val origin: Position?,
    val progress: Double? = null,
)

/** Always derive the displayed arcs and angular progress from the same physical source. */
class SolarTracks(private val positions: Positions) {
    private val physical = Recurrences(AstronomicalCalculator(LongitudeReturns(positions)))

    fun calculate(focus: Event?, time: Instant, enabled: Set<Planet> = Planet.defaults) =
        enabled.map { track(it, focus, time) }

    private fun sample(p: Planet, from: Instant, to: Instant, n: Int): List<Position> {
        if (to <= from) return listOfNotNull(positions.position(p, from))
        val start = from.toEpochMilli()
        val span = Duration.between(from, to).toMillis()
        // A fast perihelion passage may span most of the angular orbit in just a few days.
        if (p.small) {
            fun MutableList<Position>.append(a: Long, b: Long, right: Position) {
                if (b - a > 1 && right.turns!! - last().turns!! > 0.01) {
                    val mid = (a + b) shr 1
                    append(a, mid, requireNotNull(positions.position(p, Instant.ofEpochMilli(mid))))
                    append(mid, b, right)
                } else add(right)
            }
            val points = mutableListOf(requireNotNull(positions.position(p, from)))
            for (j in 1..n) {
                val b = start + span * j / n
                points.append(
                    start + span * (j - 1) / n,
                    b,
                    requireNotNull(positions.position(p, Instant.ofEpochMilli(b))),
                )
            }
            return points
        }
        return (0..n).mapNotNull { j ->
            positions.position(p, Instant.ofEpochMilli(start + span * j / n))
        }
    }

    private fun track(p: Planet, focus: Event?, time: Instant): Track {
        val origin = focus?.let { positions.position(p, it.start) }
        val current = positions.position(p, time)
        if (current == null) return Track(p, emptyList(), emptyList(), null, origin)
        val progress =
            focus
                ?.takeIf { time >= it.start && origin != null }
                ?.let { physical.progress(it, p, time) }
        val start =
            maxOf(
                progress?.previous ?: time.minusMillis(p.periodMillis / 2),
                if (p.small) p.first else positions.minimum,
            )
        val end =
            minOf(
                progress?.next?.instant ?: time.plusMillis(p.periodMillis / 2),
                if (p.small) p.last else positions.maximum,
            )
        val points = sample(p, start, end, 160)
        val traveled = if (progress != null) sample(p, start, time, 100) else emptyList()
        return Track(p, points, traveled, current, origin, progress?.fraction)
    }
}

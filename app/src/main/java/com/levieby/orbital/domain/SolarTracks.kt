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

    fun calculate(focus: Event?, time: Instant) = Planet.entries.map { track(it, focus, time) }

    private fun sample(p: Planet, from: Instant, to: Instant, n: Int): List<Position> {
        if (to <= from) return listOfNotNull(positions.position(p, from))
        val start = from.toEpochMilli()
        val span = Duration.between(from, to).toMillis()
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
            maxOf(progress?.previous ?: time.minusMillis(p.periodMillis / 2), positions.minimum)
        val end =
            minOf(progress?.next?.instant ?: time.plusMillis(p.periodMillis / 2), positions.maximum)
        val points = sample(p, start, end, 160)
        val traveled = if (progress != null) sample(p, start, time, 100) else emptyList()
        return Track(p, points, traveled, current, origin, progress?.fraction)
    }
}

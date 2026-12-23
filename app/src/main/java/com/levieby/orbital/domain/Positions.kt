package com.levieby.orbital.domain

import java.time.Instant
import kotlin.math.*

// Continuous directed turns are supplied by the Horizons table for eccentric and retrograde orbits.
data class Position(val x: Double, val y: Double, val turns: Double? = null) {
    val longitude: Double
        get() = atan2(y, x)

    operator fun plus(other: Position) = Position(x + other.x, y + other.y)

    operator fun minus(other: Position) = Position(x - other.x, y - other.y)
}

interface Positions {
    val minimum: Instant
    val maximum: Instant

    fun position(planet: Planet, instant: Instant): Position?
}

fun modAngle(angle: Double): Double = ((angle % (2 * PI)) + 2 * PI) % (2 * PI)

package com.levieby.orbital.domain

/**
 * Representative spin obliquity from the orbit normal, in degrees. See README for sources.
 * Illustrations only. An upright fallback does not mean a zero measurement.
 */
val Planet.obliquity: Double?
    get() =
        when (this) {
            Planet.MERCURY -> 0.034
            Planet.VENUS -> 177.4
            Planet.EARTH -> 23.4
            Planet.MARS -> 25.2
            Planet.JUPITER -> 3.1
            Planet.SATURN -> 26.7
            Planet.URANUS -> 97.8
            Planet.NEPTUNE -> 28.3
            Planet.CERES -> 4.0
            Planet.PLUTO -> 119.5
            Planet.HAUMEA -> null
            Planet.MAKEMAKE -> null
            Planet.ERIS -> null
            Planet.HALLEY -> null
            Planet.ENCKE -> null
            Planet.CHURYUMOV -> 52.0
            Planet.TEMPEL -> 16.0
            Planet.SWIFT_TUTTLE -> null
        }

// A portrait has no fixed observer. Only the direction on the page varies.
val Planet.portraitRotation: Float
    get() {
        val magnitude = obliquity?.toFloat() ?: return 0f
        return when (this) {
            Planet.VENUS,
            Planet.MARS,
            Planet.JUPITER,
            Planet.URANUS,
            Planet.PLUTO,
            Planet.TEMPEL -> magnitude
            else -> -magnitude
        }
    }

/**
 * Matched to portrait.mjs. Only stable ASCII body IDs determine the stars, never event data. All
 * intermediate values fit a signed Int so JS and Kotlin produce the same coordinates.
 */
class PortraitStars(bodies: List<Planet>) {
    constructor(body: Planet) : this(listOf(body))

    private var state = 1

    init {
        for (body in bodies) {
            for (c in body.name) state = (state * 31 + c.code) % 65521
            state = (state * 31) % 65521
        }
    }

    fun next(bound: Int): Int {
        state = (25173 * state + 13849) % 65521
        return state % bound
    }
}

data class StarPoint(val x: Int, val y: Int)

// Place three stars around the silhouette. Keep the comet tail's upper right corner clear.
val Planet.portraitStars: List<StarPoint>
    get() = portraitPatterns.getValue(this)

private val portraitPatterns =
    Planet.entries.associateWith { body ->
        val stars = PortraitStars(body)
        val start = if (body.family == Family.COMET) 2 else stars.next(4)
        List(3) { index ->
            val corner = (start + index) % 4
            val dx = 7 + stars.next(17)
            val dy = 7 + stars.next(26 - dx)
            StarPoint(
                if (corner == 0 || corner == 3) dx else 100 - dx,
                if (corner < 2) dy else 100 - dy,
            )
        }
    }

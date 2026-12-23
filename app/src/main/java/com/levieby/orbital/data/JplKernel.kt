package com.levieby.orbital.data

import com.levieby.orbital.domain.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.time.*
import kotlin.math.*

/**
 * All Chebyshev coefficients projected to the fixed J2000 ecliptic plane. Source: NASA/JPL DE440
 * (not a Keplerian approximation).
 */
class JplKernel
private constructor(
    private val data: ByteBuffer,
    private val segments: Map<Pair<Int, Int>, Segment>,
) : Positions {
    private data class Segment(
        val jd: Double,
        val step: Double,
        val records: Int,
        val degreeCount: Int,
        val offset: Int,
    )

    override val minimum = Instant.parse("1550-01-01T00:00:00Z")
    override val maximum = Instant.parse("2650-01-20T00:00:00Z")

    companion object {
        fun parse(buffer: ByteBuffer): JplKernel {
            val b = buffer.asReadOnlyBuffer().order(ByteOrder.LITTLE_ENDIAN)
            val magic = ByteArray(8)
            b.get(magic)
            require(String(magic, Charsets.US_ASCII) == "ORBE0001")
            val count = b.int
            require(count == 10)
            val segments = mutableMapOf<Pair<Int, Int>, Segment>()
            repeat(count) {
                val center = b.int
                val target = b.int
                val start = b.double
                val step = b.double
                val records = b.int
                val degree = b.int
                require(records > 0 && degree in 2..64 && step > 0)
                val offset = b.position()
                val bytes = Math.multiplyExact(Math.multiplyExact(records, degree), 16)
                require(bytes <= b.remaining())
                segments[center to target] = Segment(start, step, records, degree, offset)
                b.position(offset + bytes)
            }
            require(!b.hasRemaining())
            return JplKernel(b, segments)
        }
    }

    private fun barycenter(center: Int, target: Int, jd: Double): Position {
        val s = segments.getValue(center to target)
        val record = floor((jd - s.jd) / s.step).toInt()
        require(record in 0 until s.records)
        val t = 2.0 * ((jd - s.jd - record * s.step) / s.step) - 1.0
        val offset = s.offset + record * 2 * s.degreeCount * 8
        fun component(start: Int): Double {
            var b1 = 0.0
            var b2 = 0.0
            for (j in s.degreeCount - 1 downTo 1) {
                val b0 = data.getDouble(start + j * 8) + 2 * t * b1 - b2
                b2 = b1
                b1 = b0
            }
            return data.getDouble(start) + t * b1 - b2
        }
        return Position(component(offset), component(offset + s.degreeCount * 8))
    }

    override fun position(planet: Planet, instant: Instant): Position? {
        if (planet.small || instant < minimum || instant > maximum) return null
        val jd = EphemerisClock.julianTdb(instant)
        val body = barycenter(0, planet.ordinal + 1, jd)
        val sun = barycenter(0, 10, jd)
        return if (planet == Planet.EARTH) body + barycenter(3, 399, jd) - sun else body - sun
    }
}

/**
 * Civil times cannot be converted to dynamical time exactly for unknown future leap seconds.
 * Post-1972 uses the published leap-second table. Pre-1972 uses approximate UT1/Delta-T (NASA
 * Espenak/Meeus), and the short-period TT->TDB correction from NAIF.
 */
object EphemerisClock {
    private val leapDates =
        listOf(
                "1972-07-01",
                "1973-01-01",
                "1974-01-01",
                "1975-01-01",
                "1976-01-01",
                "1977-01-01",
                "1978-01-01",
                "1979-01-01",
                "1980-01-01",
                "1981-07-01",
                "1982-07-01",
                "1983-07-01",
                "1985-07-01",
                "1988-01-01",
                "1990-01-01",
                "1991-01-01",
                "1992-07-01",
                "1993-07-01",
                "1994-07-01",
                "1996-01-01",
                "1997-07-01",
                "1999-01-01",
                "2006-01-01",
                "2009-01-01",
                "2012-07-01",
                "2015-07-01",
                "2017-01-01",
            )
            .map { LocalDate.parse(it).atStartOfDay(ZoneOffset.UTC).toInstant() }
    private val utcStart = Instant.parse("1972-01-01T00:00:00Z")

    private fun poly(x: Double, vararg c: Double) = c.reversed().fold(0.0) { a, b -> a * x + b }

    private fun deltaT(y: Double): Double =
        when {
            y < 1600 ->
                poly(
                    (y - 1000) / 100,
                    1574.2,
                    -556.01,
                    71.23472,
                    0.319781,
                    -0.8503463,
                    -0.005050998,
                    0.0083572073,
                )
            y < 1700 -> poly(y - 1600, 120.0, -0.9808, -0.01532, 1.0 / 7129)
            y < 1800 -> poly(y - 1700, 8.83, 0.1603, -0.0059285, 0.00013336, -1.0 / 1174000)
            y < 1860 ->
                poly(
                    y - 1800,
                    13.72,
                    -0.332447,
                    0.0068612,
                    0.0041116,
                    -0.00037436,
                    0.0000121272,
                    -0.0000001699,
                    0.000000000875,
                )
            y < 1900 ->
                poly(y - 1860, 7.62, 0.5737, -0.251754, 0.01680668, -0.0004473624, 1.0 / 233174)
            y < 1920 -> poly(y - 1900, -2.79, 1.494119, -0.0598939, 0.0061966, -0.000197)
            y < 1941 -> poly(y - 1920, 21.20, 0.84493, -0.076100, 0.0020936)
            y < 1961 -> poly(y - 1950, 29.07, 0.407, -1.0 / 233, 1.0 / 2547)
            else -> poly(y - 1975, 45.45, 1.067, -1.0 / 260, -1.0 / 718)
        }

    fun julianTdb(i: Instant): Double {
        val utc = i.epochSecond + i.nano / 1_000_000_000.0
        val ttShift =
            if (i >= utcStart) 42.184 + leapDates.count { it <= i }
            else {
                val date = i.atZone(ZoneOffset.UTC)
                deltaT(date.year + (date.monthValue - .5) / 12.0)
            }
        val tt = 2440587.5 + (utc + ttShift) / 86400.0
        val g = Math.toRadians(357.53 + 0.9856003 * (tt - 2451545.0))
        return tt + (0.001657 * sin(g) + 0.000022 * sin(2 * g)) / 86400.0
    }
}

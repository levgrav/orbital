package com.levieby.orbital.data

import com.levieby.orbital.domain.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.time.Instant
import kotlin.math.*

/** Geometric heliocentric J2000 ecliptic x/y and step-scaled velocity from JPL Horizons. */
class Horizons(buffer: ByteBuffer) {
    private val data = buffer.asReadOnlyBuffer().order(ByteOrder.LITTLE_ENDIAN)

    private data class Table(
        val offset: Int,
        val direction: Int,
        val step: Int,
        val count: Int,
        val start: Double,
    )

    private val tables: Map<Planet, Table>

    init {
        val magic = ByteArray(8)
        data.get(magic)
        require(String(magic, Charsets.US_ASCII) == "ORBH0001")
        tables =
            Planet.entries
                .filter { it.small }
                .associateWith { p ->
                    require(data.int == p.ordinal)
                    val dir = data.int
                    val step = data.int
                    val count = data.int
                    val start = data.double
                    val offset = data.position()
                    require(abs(dir) == 1 && step > 0 && count > 1)
                    data.position(offset + count * 40)
                    Table(offset, dir, step, count, start)
                }
        require(!data.hasRemaining())
    }

    fun position(p: Planet, instant: Instant): Position? {
        if (instant < p.first || instant > p.last) return null
        val table = tables.getValue(p)
        val index = (EphemerisClock.julianTdb(instant) - table.start) / table.step
        val i = floor(index).toInt()
        require(i >= 0 && i + 1 < table.count)
        val u = index - i
        val offset = table.offset + i * 40
        fun read(bytes: Int) = data.getDouble(offset + bytes)
        fun axis(a: Int): Double {
            val diff = read(a + 40) - read(a)
            val left = read(a + 16)
            val right = read(a + 56)
            return read(a) +
                u * (left + u * (3 * diff - 2 * left - right + u * (left + right - 2 * diff)))
        }
        val x = axis(0)
        val y = axis(8)
        val raw = table.direction * atan2(y, x) / (2 * PI)
        // The packer verifies adjacent samples differ by less than one tenth of a turn.
        return Position(x, y, raw + round(read(32) - raw))
    }
}

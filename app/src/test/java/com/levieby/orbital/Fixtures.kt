package com.levieby.orbital

import com.levieby.orbital.data.JplKernel
import com.levieby.orbital.domain.*
import java.io.File
import java.nio.channels.FileChannel
import java.time.Instant

internal val calendar = Recurrences(CalendarAlignedCalculator())
internal val kernel by lazy {
    val asset =
        listOf(File("src/main/assets/de440xy.eph"), File("app/src/main/assets/de440xy.eph")).first {
            it.isFile
        }
    asset.inputStream().channel.use {
        JplKernel.parse(it.map(FileChannel.MapMode.READ_ONLY, 0, it.size()))
    }
}
internal val physical by lazy { LongitudeReturns(kernel) }

internal fun astronomy() = Recurrences(AstronomicalCalculator(physical))

internal val unavailable =
    object : OrbitalReturns {
        override fun fraction(planet: Planet, origin: Instant, time: Instant): Double? = null

        override fun returnAt(p: Planet, origin: Instant, n: Long): Instant? = null
    }

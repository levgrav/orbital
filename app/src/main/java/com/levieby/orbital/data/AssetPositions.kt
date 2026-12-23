package com.levieby.orbital.data

import android.content.Context
import com.levieby.orbital.domain.*
import java.io.FileInputStream
import java.nio.channels.FileChannel
import java.time.Instant

/** Map once, on the thread performing the first physical query. */
class AssetPositions(context: Context) : Positions {
    private val kernel by lazy {
        context.assets.openFd("de440xy.eph").use { afd ->
            FileInputStream(afd.fileDescriptor).channel.use { channel ->
                JplKernel.parse(
                    channel.map(FileChannel.MapMode.READ_ONLY, afd.startOffset, afd.length)
                )
            }
        }
    }
    private val smallBodies by lazy {
        context.assets.openFd("horizons.eph").use { afd ->
            FileInputStream(afd.fileDescriptor).channel.use { channel ->
                Horizons(channel.map(FileChannel.MapMode.READ_ONLY, afd.startOffset, afd.length))
            }
        }
    }

    override val minimum
        get() = kernel.minimum

    override val maximum
        get() = kernel.maximum

    override fun position(planet: Planet, instant: Instant) =
        if (planet.small) smallBodies.position(planet, instant)
        else kernel.position(planet, instant)
}

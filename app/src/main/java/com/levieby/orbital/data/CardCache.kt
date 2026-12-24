package com.levieby.orbital.data

import java.io.File
import java.io.OutputStream
import java.time.Clock
import java.time.Duration

/** Only completed previews get handed off. Android may evict cache files sooner. */
internal class CardCache(cacheDir: File, private val clock: Clock = Clock.systemUTC()) {
    private val directory = File(cacheDir, "shared_cards")

    fun removeExpired() {
        val cutoff = clock.millis() - Duration.ofDays(1).toMillis()
        directory.listFiles()?.forEach { file ->
            if (
                file.isFile &&
                    file.name.startsWith("orbital-") &&
                    file.extension == "png" &&
                    file.lastModified() <= cutoff
            )
                file.delete()
        }
    }

    fun <T> create(encode: (OutputStream) -> Unit, ready: (File) -> T): T {
        check(directory.isDirectory || directory.mkdirs() || directory.isDirectory)
        removeExpired()
        val file = File.createTempFile("orbital-", ".png", directory)
        try {
            file.outputStream().buffered().use(encode)
            return ready(file)
        } catch (e: Exception) {
            file.delete()
            throw e
        }
    }
}

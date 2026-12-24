package com.levieby.orbital

import com.levieby.orbital.data.CardCache
import java.io.IOException
import java.time.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CardCacheTest {
    @get:Rule val temp = TemporaryFolder()

    @Test
    fun scopeAndExpiry() {
        val start = Clock.fixed(Instant.parse("2026-01-02T00:00:00Z"), ZoneOffset.UTC)
        val cache = CardCache(temp.root, start)
        val old = cache.create({ it.write(1) }, { it })
        val current = cache.create({ it.write(2) }, { it })
        val other = requireNotNull(old.parentFile).resolve("other.png").apply { writeText("keep") }
        val outside = temp.newFile("orbital-outside.png")
        listOf(old, other, outside).forEach { assertTrue(it.setLastModified(start.millis())) }
        assertTrue(current.setLastModified(start.millis() + 60000))
        CardCache(temp.root, Clock.offset(start, Duration.ofDays(1))).removeExpired()
        assertFalse(old.exists())
        assertTrue(other.exists() && outside.exists())
        assertEquals(2, current.readBytes().single().toInt())
    }

    @Test
    fun failuresLeaveNoPartialCard() {
        val cache = CardCache(temp.root)
        assertThrows(IOException::class.java) {
            cache.create<Unit>({ throw IOException() }, { fail("Unexpected handoff") })
        }
        assertThrows(IOException::class.java) {
            cache.create<Unit>({ it.write(1) }, { throw IOException() })
        }
        assertTrue(temp.root.resolve("shared_cards").listFiles()!!.isEmpty())
    }
}

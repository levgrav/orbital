package com.levieby.orbital

import com.levieby.orbital.domain.*
import org.junit.Assert.*
import org.junit.Test

class BodyPortraitTest {
    @Test
    fun representativeAnglesPreserveRetrogradeAndUnspecifiedPoles() {
        assertEquals(
            listOf(
                0.034,
                177.4,
                23.4,
                25.2,
                3.1,
                26.7,
                97.8,
                28.3,
                4.0,
                119.5,
                null,
                null,
                null,
                null,
                null,
                52.0,
                16.0,
                null,
            ),
            Planet.entries.map { it.obliquity },
        )
        val signs = listOf(-1, 1, -1, 1, 1, -1, 1, -1, -1, 1, 0, 0, 0, 0, 0, -1, 1, 0)
        Planet.entries.forEachIndexed { index, p ->
            val magnitude = (p.obliquity ?: 0.0).toFloat()
            assertEquals(magnitude, kotlin.math.abs(p.portraitRotation), 0f)
            assertEquals(magnitude * signs[index], p.portraitRotation, 0f)
        }
    }

    @Test
    fun matchingWebStarsForEveryBody() {
        // x,y of the three SVG stars and first candidate on a single card.
        val expected =
            listOf(
                "7,12,90,11,82,91,836,1249",
                "81,92,9,80,21,7,582,544",
                "8,7,78,7,82,92,808,11",
                "18,90,18,11,88,15,859,160",
                "90,82,12,89,21,11,494,167",
                "12,11,77,7,82,89,896,1025",
                "92,84,21,91,18,12,1006,1115",
                "18,88,21,8,86,15,631,180",
                "79,93,23,91,15,10,974,339",
                "80,88,22,93,23,9,126,373",
                "88,83,11,91,12,20,394,1036",
                "86,91,12,80,11,10,854,999",
                "14,82,14,12,92,14,591,667",
                "88,81,15,88,13,15,236,1150",
                "87,93,11,80,12,9,462,1217",
                "79,89,10,91,8,14,456,754",
                "86,89,15,84,13,15,811,1246",
                "88,90,13,84,9,23,472,1217",
            )
        assertEquals(
            expected,
            Planet.entries.map { p ->
                val stars = PortraitStars(p)
                (p.portraitStars.flatMap { listOf(it.x, it.y) } +
                        listOf(stars.next(1080), stars.next(1350)))
                    .joinToString(",")
            },
        )
        assertEquals(
            Planet.entries.size,
            Planet.entries.map { it.portraitStars.first() }.distinct().size,
        )
    }

    @Test
    fun aJointCardUsesTheWholeListAndNoPersonalInformation() {
        fun field(last: Planet): List<Int> {
            val stars = PortraitStars(listOf(Planet.EARTH, last))
            return List(125) { stars.next(1080) }
        }
        assertEquals(field(Planet.MARS), field(Planet.MARS))
        assertNotEquals(field(Planet.MARS), field(Planet.VENUS))
    }
}

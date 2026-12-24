package com.levieby.orbital.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.levieby.orbital.domain.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val night = Color(0xFF15132A)
internal val card = Color(0xFF24213E)
internal val cream = Color(0xFFFFF5DD)
internal val peach = Color(0xFFFFC0A8)
internal val lavender = Color(0xFFC3B5FF)
internal val soft = Color(0xFFBAB6D2)
internal val aqua = Color(0xFF9CE8D8)
private val peopleColors =
    listOf(
        Color(0xFFFFB4A2),
        Color(0xFFB8ABFF),
        Color(0xFF9BE8D9),
        Color(0xFFFFDF92),
        Color(0xFFF3A5CF),
        Color(0xFF9EC8FF),
    )

internal fun personColor(e: Event) = peopleColors[Math.floorMod(e.id.hashCode(), peopleColors.size)]

internal val displayDate = DateTimeFormatter.ofPattern("EEE, MMM d, uuuu")
internal val displayTime = DateTimeFormatter.ofPattern("h:mm:ss a z")

@Composable
internal fun PartyPlanet(planet: Planet, modifier: Modifier = Modifier, party: Boolean = true) {
    Canvas(modifier.size(56.dp)) {
        val u = size.minDimension / 100f
        fun p(x: Float, y: Float) = Offset(x * u, y * u)
        val c = Color(planet.color)
        val shade = Color(0xFF141127)
        val globe = p(50f, 59f)
        val radius = 29f * u
        if (planet.family == Family.COMET) {
            drawLine(c.copy(alpha = .40f), p(95f, 22f), p(56f, 58f), 17 * u)
            drawLine(cream.copy(alpha = .85f), p(96f, 33f), p(52f, 60f), 5 * u)
            drawLine(c, p(84f, 18f), p(60f, 49f), 4 * u)
            drawCircle(cream, 2 * u, p(94f, 48f))
        }

        // Center the entire silhouette, including the hat, when it turns upside down.
        rotate(-(planet.obliquity ?: 0.0).toFloat(), if (party) p(50f, 50f) else globe) {
            if (planet == Planet.SATURN || planet == Planet.URANUS) {
                drawOval(
                    c.copy(alpha = .7f),
                    topLeft = p(5f, 44f),
                    size = Size(90 * u, 30 * u),
                    style = Stroke(5 * u),
                )
            }
            drawCircle(c, radius, globe)
            val clip =
                Path().apply {
                    addOval(
                        androidx.compose.ui.geometry.Rect(
                            globe.x - radius,
                            globe.y - radius,
                            globe.x + radius,
                            globe.y + radius,
                        )
                    )
                }
            clipPath(clip) {
                when (planet) {
                    Planet.PLUTO -> {
                        drawCircle(cream, 8 * u, p(49f, 43f))
                        drawCircle(cream, 8 * u, p(60f, 43f))
                        drawOval(cream, p(47f, 42f), Size(15 * u, 13 * u))
                    }
                    Planet.CERES,
                    Planet.ERIS -> {
                        drawCircle(shade.copy(alpha = .2f), 8 * u, p(34f, 48f))
                        drawCircle(cream, 4 * u, p(35f, 48f))
                        drawCircle(cream, 3 * u, p(59f, 78f))
                    }
                    Planet.HAUMEA,
                    Planet.MAKEMAKE -> {
                        drawLine(cream.copy(alpha = .65f), p(20f, 52f), p(80f, 41f), 8 * u)
                        drawLine(shade.copy(alpha = .2f), p(25f, 83f), p(86f, 73f), 6 * u)
                    }
                    Planet.EARTH -> {
                        drawOval(Color(0xFF548E72), p(27f, 32f), Size(20 * u, 28 * u))
                        drawOval(Color(0xFF548E72), p(51f, 58f), Size(23 * u, 19 * u))
                        drawOval(Color(0xFF548E72), p(26f, 74f), Size(14 * u, 16 * u))
                    }
                    Planet.JUPITER,
                    Planet.SATURN -> {
                        drawLine(
                            shade.copy(alpha = .18f),
                            p(17f, 42f),
                            p(83f, 42f),
                            strokeWidth = 7 * u,
                        )
                        drawLine(
                            shade.copy(alpha = .2f),
                            p(20f, 77f),
                            p(80f, 77f),
                            strokeWidth = 5 * u,
                        )
                        drawOval(
                            Color(0xFFB56863).copy(alpha = .65f),
                            p(57f, 73f),
                            Size(14 * u, 7 * u),
                        )
                    }
                    Planet.MERCURY,
                    Planet.MARS -> {
                        drawCircle(shade.copy(alpha = .15f), 7 * u, p(33f, 44f))
                        drawCircle(shade.copy(alpha = .12f), 4 * u, p(67f, 76f))
                        drawCircle(shade.copy(alpha = .14f), 3 * u, p(28f, 70f))
                    }
                    else -> {
                        drawOval(Color.White.copy(alpha = .19f), p(17f, 38f), Size(63 * u, 12 * u))
                        drawOval(shade.copy(alpha = .13f), p(23f, 72f), Size(70 * u, 17 * u))
                    }
                }
                drawCircle(Color.White.copy(alpha = .20f), 14 * u, p(38f, 39f))
            }
            if (planet == Planet.SATURN || planet == Planet.URANUS) {
                drawArc(
                    cream.copy(alpha = .8f),
                    0f,
                    180f,
                    false,
                    p(5f, 44f),
                    Size(90 * u, 30 * u),
                    style = Stroke(4 * u),
                )
            }
            drawCircle(shade, 3.3f * u, p(41f, 61f))
            drawCircle(shade, 3.3f * u, p(59f, 61f))
            drawArc(
                shade,
                10f,
                160f,
                false,
                p(45f, 63f),
                Size(10 * u, 8 * u),
                style = Stroke(2 * u),
            )
            drawCircle(Color(0xFFF38598).copy(alpha = .6f), 4 * u, p(33f, 67f))
            drawCircle(Color(0xFFF38598).copy(alpha = .6f), 4 * u, p(67f, 67f))
            if (party) {
                val hat =
                    Path().apply {
                        moveTo(34 * u, 36 * u)
                        lineTo(55 * u, 6 * u)
                        lineTo(69 * u, 37 * u)
                        close()
                    }
                drawPath(hat, lavender)
                clipPath(hat) {
                    drawLine(peach, p(34f, 20f), p(70f, 29f), 6 * u)
                    drawLine(cream, p(36f, 32f), p(70f, 40f), 4 * u)
                }
                drawCircle(peach, 5 * u, p(55f, 6f))
            }
        }
        if (party) {
            val (star, mint, pink) = planet.portraitStars
            val x = star.x.toFloat()
            val y = star.y.toFloat()
            drawLine(cream, p(x - 3, y), p(x + 3, y), 1.8f * u)
            drawLine(cream, p(x, y - 4), p(x, y + 4), 1.8f * u)
            drawCircle(aqua, 2.2f * u, p(mint.x.toFloat(), mint.y.toFloat()))
            drawCircle(peach, 2f * u, p(pink.x.toFloat(), pink.y.toFloat()))
        }
    }
}

@Composable
internal fun PersonDot(event: Event, modifier: Modifier = Modifier) {
    Box(modifier.size(10.dp).background(personColor(event), CircleShape))
}

internal fun countdown(from: Instant, until: Instant): String {
    val seconds = Duration.between(from, until).seconds.coerceAtLeast(0)
    val days = seconds / 86400
    return when {
        days >= 365 -> "${days/365}y ${days%365}d"
        days >= 1 -> "${days}d ${(seconds%86400)/3600}h"
        seconds >= 3600 -> "${seconds/3600}h ${(seconds%3600)/60}m"
        seconds >= 60 -> "${seconds/60} min"
        else -> "${seconds}s"
    }
}

internal fun cadence(planet: Planet): String {
    return when {
        planet == Planet.EARTH -> "Once a year"
        planet.days < 365.256 ->
            String.format(Locale.US, "~%.1f birthdays / Earth year", 365.256 / planet.days)
        else -> String.format(Locale.US, "Every %.1f Earth years", planet.days / 365.256)
    }
}

internal fun precisionNote(a: Anniversary): String =
    when {
        a.aligned && a.event.time == null -> " (calendar, midnight assumed)"
        a.aligned -> " (calendar)"
        !a.usesEphemeris && a.event.time == null -> " (mean estimate; midnight)"
        !a.usesEphemeris -> " (mean estimate)"
        a.planet.small && a.event.time == null -> " (Horizons estimate, midnight)"
        a.planet.small -> " (Horizons estimate)"
        a.event.time == null -> " (JPL prediction, midnight assumed)"
        else -> " (JPL prediction)"
    }

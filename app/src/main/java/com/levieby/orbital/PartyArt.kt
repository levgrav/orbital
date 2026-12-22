package com.levieby.orbital

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
private val peopleColors = listOf(
    Color(0xFFFFB4A2), Color(0xFFB8ABFF), Color(0xFF9BE8D9),
    Color(0xFFFFDF92), Color(0xFFF3A5CF), Color(0xFF9EC8FF)
)
internal fun personColor(e: Event) = peopleColors[Math.floorMod(e.id.hashCode(), peopleColors.size)]
internal val displayDate = DateTimeFormatter.ofPattern("EEE, MMM d, uuuu")
internal val displayTime = DateTimeFormatter.ofPattern("h:mm:ss a z")

@Composable
internal fun PartyPlanet(planet: Planet, modifier: Modifier = Modifier.size(56.dp), party: Boolean = true) {
    Canvas(modifier) {
        val u = size.minDimension / 100f
        fun p(x: Float, y: Float) = Offset(x * u, y * u)
        val c = Color(planet.color)
        val shade = Color(0xFF141127)
        val globe = p(50f, 59f)
        val radius = 29f * u
        if (planet == Planet.SATURN || planet == Planet.URANUS) {
            rotate(-16f, globe) {
                drawOval(c.copy(alpha = .7f), topLeft = p(5f, 46f), size = Size(90*u, 26*u), style = Stroke(5*u))
            }
        }
        drawCircle(c, radius, globe)
        val clip = Path().apply { addOval(androidx.compose.ui.geometry.Rect(globe.x-radius, globe.y-radius, globe.x+radius, globe.y+radius)) }
        clipPath(clip) {
            when (planet) {
                Planet.EARTH -> {
                    drawOval(Color(0xFF548E72), p(27f, 32f), Size(20*u, 28*u))
                    drawOval(Color(0xFF548E72), p(51f, 58f), Size(23*u, 19*u))
                    drawOval(Color(0xFF548E72), p(26f, 74f), Size(14*u, 16*u))
                }
                Planet.JUPITER, Planet.SATURN -> {
                    drawLine(shade.copy(alpha=.18f), p(17f, 42f), p(83f, 42f), strokeWidth=7*u)
                    drawLine(shade.copy(alpha=.2f), p(20f, 77f), p(80f, 77f), strokeWidth=5*u)
                    drawOval(Color(0xFFB56863).copy(alpha=.65f), p(57f, 73f), Size(14*u, 7*u))
                }
                Planet.MERCURY, Planet.MARS -> {
                    drawCircle(shade.copy(alpha=.15f), 7*u, p(33f, 44f))
                    drawCircle(shade.copy(alpha=.12f), 4*u, p(67f, 76f))
                    drawCircle(shade.copy(alpha=.14f), 3*u, p(28f, 70f))
                }
                else -> {
                    drawOval(Color.White.copy(alpha=.19f), p(17f, 38f), Size(63*u, 12*u))
                    drawOval(shade.copy(alpha=.13f), p(23f, 72f), Size(70*u, 17*u))
                }
            }
            drawCircle(Color.White.copy(alpha=.20f), 14*u, p(38f, 39f))
        }
        if (planet == Planet.SATURN || planet == Planet.URANUS) {
            rotate(-16f, globe) {
                drawArc(cream.copy(alpha=.8f), 0f, 180f, false, p(5f,46f), Size(90*u,26*u), style=Stroke(4*u))
            }
        }
        drawCircle(shade, 3.3f*u, p(41f, 61f))
        drawCircle(shade, 3.3f*u, p(59f, 61f))
        drawArc(shade, 10f, 160f, false, p(45f, 63f), Size(10*u, 8*u), style=Stroke(2*u))
        drawCircle(Color(0xFFF38598).copy(alpha=.6f), 4*u, p(33f, 67f))
        drawCircle(Color(0xFFF38598).copy(alpha=.6f), 4*u, p(67f, 67f))
        if (party) {
            val hat = Path().apply {
                moveTo(34*u, 36*u); lineTo(55*u, 6*u); lineTo(69*u, 37*u); close()
            }
            drawPath(hat, lavender)
            clipPath(hat) {
                drawLine(peach, p(34f, 20f), p(70f, 29f), 6*u)
                drawLine(cream, p(36f, 32f), p(70f, 40f), 4*u)
            }
            drawCircle(peach, 5*u, p(55f, 6f))
            drawLine(cream, p(81f, 18f), p(85f, 18f), 1.6f*u)
            drawLine(cream, p(83f, 15f), p(83f, 21f), 1.6f*u)
            drawCircle(aqua, 1.9f*u, p(18f, 24f))
            drawCircle(peach, 1.7f*u, p(89f, 62f))
        }
    }
}

@Composable
internal fun PersonDot(event: Event, modifier: Modifier = Modifier.size(10.dp)) {
    Box(modifier.background(personColor(event), CircleShape))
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
        planet.days < 365.256 -> String.format(Locale.US, "~%.1f birthdays / Earth year", 365.256/planet.days)
        else -> String.format(Locale.US, "Every %.1f Earth years", planet.days / 365.256)
    }
}

@Composable
internal fun OrbitCard(method: Orbit, event: Event, planet: Planet, now: Instant, zone: ZoneId, through: Instant) {
    val op = method.progress(event, planet, now)
    val a = op.next
    val next = a.instant.atZone(zone)
    val c = Color(planet.color)
    val marks = method.between(listOf(event), setOf(planet), now, through)
    val span = Duration.between(now, through).toMillis().toDouble()
    Card(colors = CardDefaults.cardColors(containerColor = card), modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PartyPlanet(planet, Modifier.size(68.dp))
                Column(Modifier.weight(1f)) {
                    Text(planet.title, color = cream, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                    Text(if (event.kind==EventKind.BIRTHDAY) cadence(planet) else cadence(planet).replace("birthdays","anniversaries"), color = soft, fontSize = 12.sp)
                    Text(if (event.kind == EventKind.BIRTHDAY) "Birthday #${a.number}" else "Anniversary #${a.number}", color = c, fontSize = 13.sp)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(countdown(now, a.instant), color = peach, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("to go", color = soft, fontSize = 12.sp)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (a.aligned) "Time elapsed" else "Orbit angle progress", color = soft, fontSize = 12.sp)
                Text("${(op.fraction * 100).toInt()}%", color = c, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            }
            Box(Modifier.fillMaxWidth().height(10.dp).background(night, RoundedCornerShape(9.dp))) {
                if (op.fraction > 0.0) Box(Modifier.fillMaxHeight().fillMaxWidth(op.fraction.toFloat())
                    .background(Brush.horizontalGradient(listOf(c.copy(alpha=.62f), c)), RoundedCornerShape(9.dp)))
            }
            Text("Next: ${next.format(displayDate)}", color = cream, fontSize = 13.sp)
            Text(next.format(displayTime) + precisionNote(a), color = soft, fontSize = 12.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Next 12 months", color = soft, fontSize = 12.sp)
                Text("${marks.size} celebration${if (marks.size == 1) "" else "s"}", color = c, fontSize = 12.sp)
            }
            Canvas(Modifier.fillMaxWidth().height(24.dp)) {
                val margin = 7.dp.toPx()
                val start = margin
                val end = (size.width - margin).coerceAtLeast(start)
                val y = size.height / 2
                drawLine(soft.copy(alpha=.28f), Offset(start,y), Offset(end,y), strokeWidth=2.dp.toPx())
                repeat(13) { n ->
                    val x = start + (end-start)*n/12f
                    drawLine(soft.copy(alpha=.32f), Offset(x,y-3.dp.toPx()), Offset(x,y+3.dp.toPx()), 1.dp.toPx())
                }
                marks.forEach { milestone ->
                    val fraction = (Duration.between(now,milestone.instant).toMillis()/span).toFloat().coerceIn(0f,1f)
                    val x = start + (end-start)*fraction
                    drawCircle(c, 5.dp.toPx(), Offset(x,y))
                    drawCircle(cream, 2.dp.toPx(), Offset(x,y))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Today", color = soft, fontSize = 10.sp)
                Text("+1 year", color = soft, fontSize = 10.sp)
            }
        }
    }
}


@Composable
internal fun FrequencyOverview(method: Orbit, event: Event, now: Instant, through: Instant) {
    val span = Duration.between(now, through).toMillis().toDouble()
    Card(colors = CardDefaults.cardColors(containerColor = card), modifier=Modifier.fillMaxWidth(),
        shape=RoundedCornerShape(22.dp)) {
        Column(Modifier.padding(13.dp), verticalArrangement=Arrangement.spacedBy(4.dp)) {
            Text("A year of celebrations", color=cream, fontWeight=FontWeight.Bold, fontSize=17.sp)
            Text("Compare all eight planets on the same timeline.", color=soft, fontSize=12.sp)
            Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
                Spacer(Modifier.width(84.dp))
                Text("Today", color=soft, fontSize=10.sp, modifier=Modifier.weight(1f))
                Text("+1 year", color=soft, fontSize=10.sp)
                Spacer(Modifier.width(25.dp))
            }
            Planet.entries.forEach { p ->
                val marks = method.between(listOf(event), setOf(p), now, through)
                val c = Color(p.color)
                Row(Modifier.fillMaxWidth().height(27.dp), verticalAlignment=Alignment.CenterVertically,
                    horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.size(9.dp).background(c, CircleShape))
                    Text(p.title, color=cream, fontSize=12.sp, modifier=Modifier.width(65.dp))
                    Canvas(Modifier.weight(1f).height(21.dp)) {
                        val margin=5.dp.toPx()
                        val start=margin
                        val end=(size.width-margin).coerceAtLeast(start)
                        val y=size.height/2
                        drawLine(soft.copy(alpha=.3f), Offset(start,y), Offset(end,y), 1.5.dp.toPx())
                        repeat(5) { i ->
                            val x=start+(end-start)*i/4
                            drawLine(soft.copy(alpha=.4f), Offset(x,y-2.dp.toPx()),Offset(x,y+2.dp.toPx()), 1.dp.toPx())
                        }
                        marks.forEach {
                            val f=(Duration.between(now,it.instant).toMillis()/span).toFloat().coerceIn(0f,1f)
                            drawCircle(c, 4.5.dp.toPx(), Offset(start+(end-start)*f,y))
                        }
                    }
                    Text(marks.size.toString(),color=c, fontWeight=FontWeight.Bold,fontSize=13.sp,modifier=Modifier.width(21.dp))
                }
            }
            Text("Scroll down for countdowns and year progress.", color=soft,fontSize=11.sp)
        }
    }
}




internal fun precisionNote(a: Anniversary): String = when {
    a.aligned && a.event.time == null -> " (calendar, midnight assumed)"
    a.aligned -> " (calendar)"
    !a.usesEphemeris && a.event.time==null -> " (mean estimate; midnight)"
    !a.usesEphemeris -> " (mean estimate)"
    a.event.time==null -> " (midnight assumed)"
    else -> " (JPL prediction)"
}

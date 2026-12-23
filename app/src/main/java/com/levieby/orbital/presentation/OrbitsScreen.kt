package com.levieby.orbital.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.levieby.orbital.domain.*
import java.time.*

internal fun LazyListScope.orbitsScreen(
    state: Dashboard,
    content: Content.Orbits,
    share: (Anniversary) -> Unit,
    select: (String?) -> Unit,
) {
    val focus = state.focus
    val sorted = state.sorted
    val now = state.now
    val zone = state.zone
    val yearEnd = now.atZone(zone).plusYears(1).toInstant()
    item {
        Text(
            "Orbit tracker",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Text(
            "How far through each orbit? Every dot is a birthday or anniversary in the next 12 months.",
            color = soft,
            fontSize = 13.sp,
        )
    }
    if (focus == null)
        item { Empty("Add a person or anniversary to see their journeys around the Sun.") }
    else {
        item { SelectionRow(sorted, focus.id, all = false, onSelect = select) }
        item { FrequencyOverview(content, now, yearEnd) }
        items(content.progress.keys.toList()) { planet ->
            OrbitCard(content, focus, planet, now, zone, yearEnd, share)
        }
    }
}

@Composable
internal fun OrbitCard(
    content: Content.Orbits,
    event: Event,
    planet: Planet,
    now: Instant,
    zone: ZoneId,
    through: Instant,
    share: (Anniversary) -> Unit,
) {
    val op = content.progress.getValue(planet)
    val a = op.next
    val next = a.instant.atZone(zone)
    val c = Color(planet.color)
    val marks = content.marks[planet].orEmpty()
    val span = Duration.between(now, through).toMillis().toDouble()
    Card(
        colors = CardDefaults.cardColors(containerColor = card),
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PartyPlanet(planet, Modifier.size(68.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        planet.title,
                        color = cream,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                    )
                    Text(
                        if (event.kind == EventKind.BIRTHDAY) cadence(planet)
                        else cadence(planet).replace("birthdays", "anniversaries"),
                        color = soft,
                        fontSize = 12.sp,
                    )
                    Text(
                        if (event.kind == EventKind.BIRTHDAY) "Birthday #${a.number}"
                        else "Anniversary #${a.number}",
                        color = c,
                        fontSize = 13.sp,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        countdown(now, a.instant),
                        color = peach,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                    Text("to go", color = soft, fontSize = 12.sp)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    if (!a.usesEphemeris) "Time elapsed" else "Orbit angle progress",
                    color = soft,
                    fontSize = 12.sp,
                )
                Text(
                    "${(op.fraction * 100).toInt()}%",
                    color = c,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                )
            }
            Box(Modifier.fillMaxWidth().height(10.dp).background(night, RoundedCornerShape(9.dp))) {
                if (op.fraction > 0.0)
                    Box(
                        Modifier.fillMaxHeight()
                            .fillMaxWidth(op.fraction.toFloat())
                            .background(
                                Brush.horizontalGradient(listOf(c.copy(alpha = .62f), c)),
                                RoundedCornerShape(9.dp),
                            )
                    )
            }
            Text("Next: ${next.format(displayDate)}", color = cream, fontSize = 13.sp)
            Text(next.format(displayTime) + precisionNote(a), color = soft, fontSize = 12.sp)
            ShareCardButton { share(a) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Next 12 months", color = soft, fontSize = 12.sp)
                Text(
                    "${marks.size} celebration${if (marks.size == 1) "" else "s"}",
                    color = c,
                    fontSize = 12.sp,
                )
            }
            Canvas(Modifier.fillMaxWidth().height(24.dp)) {
                val margin = 7.dp.toPx()
                val start = margin
                val end = (size.width - margin).coerceAtLeast(start)
                val y = size.height / 2
                drawLine(
                    soft.copy(alpha = .28f),
                    Offset(start, y),
                    Offset(end, y),
                    strokeWidth = 2.dp.toPx(),
                )
                repeat(13) { n ->
                    val x = start + (end - start) * n / 12f
                    drawLine(
                        soft.copy(alpha = .32f),
                        Offset(x, y - 3.dp.toPx()),
                        Offset(x, y + 3.dp.toPx()),
                        1.dp.toPx(),
                    )
                }
                marks.forEach { milestone ->
                    val fraction =
                        (Duration.between(now, milestone.instant).toMillis() / span)
                            .toFloat()
                            .coerceIn(0f, 1f)
                    val x = start + (end - start) * fraction
                    drawCircle(c, 5.dp.toPx(), Offset(x, y))
                    drawCircle(cream, 2.dp.toPx(), Offset(x, y))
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
internal fun FrequencyOverview(content: Content.Orbits, now: Instant, through: Instant) {
    val span = Duration.between(now, through).toMillis().toDouble()
    Card(
        colors = CardDefaults.cardColors(containerColor = card),
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
    ) {
        Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "A year of celebrations",
                color = cream,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
            )
            Text("Compare your selected bodies on one timeline.", color = soft, fontSize = 12.sp)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(103.dp))
                Text("Today", color = soft, fontSize = 10.sp, modifier = Modifier.weight(1f))
                Text("+1 year", color = soft, fontSize = 10.sp)
                Spacer(Modifier.width(25.dp))
            }
            content.progress.keys.forEach { p ->
                val marks = content.marks[p].orEmpty()
                val c = Color(p.color)
                Row(
                    Modifier.fillMaxWidth().height(27.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(Modifier.size(9.dp).background(c, CircleShape))
                    Text(p.title, color = cream, fontSize = 12.sp, modifier = Modifier.width(84.dp))
                    Canvas(Modifier.weight(1f).height(21.dp)) {
                        val margin = 5.dp.toPx()
                        val start = margin
                        val end = (size.width - margin).coerceAtLeast(start)
                        val y = size.height / 2
                        drawLine(
                            soft.copy(alpha = .3f),
                            Offset(start, y),
                            Offset(end, y),
                            1.5.dp.toPx(),
                        )
                        repeat(5) { i ->
                            val x = start + (end - start) * i / 4
                            drawLine(
                                soft.copy(alpha = .4f),
                                Offset(x, y - 2.dp.toPx()),
                                Offset(x, y + 2.dp.toPx()),
                                1.dp.toPx(),
                            )
                        }
                        marks.forEach {
                            val f =
                                (Duration.between(now, it.instant).toMillis() / span)
                                    .toFloat()
                                    .coerceIn(0f, 1f)
                            drawCircle(c, 4.5.dp.toPx(), Offset(start + (end - start) * f, y))
                        }
                    }
                    Text(
                        marks.size.toString(),
                        color = c,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.width(21.dp),
                    )
                }
            }
            Text("Scroll down for countdowns and year progress.", color = soft, fontSize = 11.sp)
        }
    }
}

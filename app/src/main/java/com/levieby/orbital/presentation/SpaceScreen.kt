package com.levieby.orbital.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.levieby.orbital.domain.*
import java.time.*
import java.util.Locale
import kotlin.math.*

private const val AU = 149597870.7

// Kepler's third law gives the same ordering for reference period and semi-major axis.
// Rank only visible bodies. Keep catalog, selector and drawing order intact.
internal fun schematicRings(visible: List<Planet>): Map<Planet, Int> =
    visible
        .sortedWith(compareBy(Planet::days, Planet::name))
        .mapIndexed { index, body -> body to index + 1 }
        .toMap()

internal fun LazyListScope.spaceScreen(
    state: Dashboard,
    content: Content.Space,
    update: ((Options) -> Options) -> Unit,
) {
    item {
        Text(
            "The solar system",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Text(
            "Space always uses JPL positions and arcs. Calendar celebrations can fall before or after a physical return.",
            color = soft,
            fontSize = 13.sp,
        )
    }

    item {
        SolarView(
            state.sorted,
            state.focus,
            { id -> update { it.copy(focus = id) } },
            state.zone,
            content,
            state.options.atBirth && state.focus != null,
            { birth -> update { it.copy(atBirth = birth) } },
        )
    }
}

@Composable
internal fun SolarView(
    events: List<Event>,
    focus: Event?,
    onSelect: (String) -> Unit,
    zone: ZoneId,
    content: Content.Space,
    atBirth: Boolean,
    selectTime: (Boolean) -> Unit,
) {

    var toScale by remember { mutableStateOf(false) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var preferred by remember { mutableStateOf(Planet.EARTH) }
    val time = content.time
    val tracks = content.tracks.filter { it.current != null }
    val visible = tracks.map { it.planet }
    val hidden = content.tracks.filter { it.current == null }.map { it.planet.title }
    val selectedPlanet = preferred.takeIf { it in visible } ?: visible.firstOrNull() ?: preferred
    val rings = remember(visible) { schematicRings(visible) }
    fun ring(p: Planet) = rings.getValue(p).toFloat() / rings.size
    val maxAU =
        remember(tracks) {
            tracks.flatMap { it.points }.maxOfOrNull { hypot(it.x, it.y) / AU }?.coerceAtLeast(31.0)
                ?: 31.0
        }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (events.isEmpty())
            Text(
                "Add a birthday to compare the starting positions to today.",
                color = soft,
                fontSize = 13.sp,
            )
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            events.forEach { e ->
                FilterChip(
                    selected = e.id == focus?.id,
                    onClick = { onSelect(e.id) },
                    label = { Text(e.name) },
                    leadingIcon = { PersonDot(e) },
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            FilterChip(
                selected = !atBirth,
                onClick = { selectTime(false) },
                label = { Text("Today") },
            )
            FilterChip(
                selected = atBirth,
                onClick = { if (focus != null) selectTime(true) },
                enabled = focus != null,
                label = { Text("At birth / event") },
            )
        }
        Text(
            time.atZone(zone).format(displayDate) + "  " + time.atZone(zone).format(displayTime),
            color = cream,
            fontSize = 13.sp,
        )
        if (hidden.isNotEmpty())
            Text("Outside coverage: " + hidden.joinToString(), color = peach, fontSize = 12.sp)
        if (tracks.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = card),
                shape = RoundedCornerShape(20.dp),
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Positions unavailable", color = peach, fontWeight = FontWeight.Bold)
                    Text(
                        "No positions are bundled for these bodies on this date. Mean estimates cannot supply a position.",
                        color = cream,
                    )
                    if (atBirth)
                        Text("Select Today to see the current positions.", color = lavender)
                }
            }
            return@Column
        }
        val selected = tracks.first { it.planet == selectedPlanet }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = !toScale,
                onClick = {
                    toScale = false
                    zoom = 1f
                    pan = Offset.Zero
                },
                label = { Text("Schematic") },
            )
            FilterChip(
                selected = toScale,
                onClick = {
                    toScale = true
                    zoom = 1f
                    pan = Offset.Zero
                },
                label = { Text("To scale") },
            )
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF18152D)),
            shape = RoundedCornerShape(22.dp),
        ) {
            Column(Modifier.padding(6.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(onClick = { zoom = (zoom / 1.65f).coerceIn(.7f, 140f) }) {
                        Text("\u2212", fontSize = 24.sp)
                    }
                    Text(String.format(Locale.US, "%.1fx", zoom), color = soft, fontSize = 12.sp)
                    TextButton(
                        onClick = {
                            zoom = 1f
                            pan = Offset.Zero
                        }
                    ) {
                        Text("Reset")
                    }
                    TextButton(onClick = { zoom = (zoom * 1.65f).coerceIn(.7f, 140f) }) {
                        Text("+", fontSize = 24.sp)
                    }
                }
                Canvas(
                    Modifier.fillMaxWidth().aspectRatio(1f).pointerInput(toScale) {
                        detectTransformGestures { centroid, drag, scale, _ ->
                            val old = zoom
                            val z = (old * scale).coerceIn(.7f, 140f)
                            val factor = z / old
                            val center = Offset(size.width / 2f, size.height / 2f)
                            pan = centroid - center - (centroid - center - pan) * factor + drag
                            zoom = z
                        }
                    }
                ) {
                    val center = Offset(size.width / 2, size.height / 2) + pan
                    val radius = size.minDimension * .445f
                    val scale = radius * zoom
                    fun project(p: Planet, xy: Position): Offset {
                        return if (toScale) {
                            center +
                                Offset(
                                    (xy.x / AU / maxAU * scale).toFloat(),
                                    (-xy.y / AU / maxAU * scale).toFloat(),
                                )
                        } else {
                            val r = ring(p) * scale
                            center +
                                Offset(
                                    (cos(xy.longitude) * r).toFloat(),
                                    (-sin(xy.longitude) * r).toFloat(),
                                )
                        }
                    }
                    fun path(track: Track, pts: List<Position>): Path =
                        Path().apply {
                            pts.forEachIndexed { i, xy ->
                                val at = project(track.planet, xy)
                                if (i == 0) moveTo(at.x, at.y) else lineTo(at.x, at.y)
                            }
                        }
                    clipRect {
                        // Subtle reference grid and a glowing Sun; markers are enlarged for
                        // legibility.
                        drawLine(
                            soft.copy(alpha = .08f),
                            Offset(0f, center.y),
                            Offset(size.width, center.y),
                            1.dp.toPx(),
                        )
                        drawLine(
                            soft.copy(alpha = .08f),
                            Offset(center.x, 0f),
                            Offset(center.x, size.height),
                            1.dp.toPx(),
                        )
                        tracks.reversed().forEach { t ->
                            val c = Color(t.planet.color)
                            if (toScale) {
                                if (t.points.size > 1)
                                    drawPath(
                                        path(t, t.points),
                                        c.copy(alpha = .31f),
                                        style = Stroke(1.3.dp.toPx()),
                                    )
                            } else
                                drawCircle(
                                    c.copy(alpha = .28f),
                                    ring(t.planet) * scale,
                                    center,
                                    style = Stroke(1.1.dp.toPx()),
                                )
                            if (t.traveled.size > 1)
                                drawPath(
                                    path(t, t.traveled),
                                    c.copy(alpha = .85f),
                                    style =
                                        Stroke(
                                            if (t.planet == selectedPlanet) 3.5.dp.toPx()
                                            else 2.2.dp.toPx()
                                        ),
                                )
                            if (!atBirth)
                                t.origin?.let {
                                    val at = project(t.planet, it)
                                    drawCircle(c, 5.5.dp.toPx(), at, style = Stroke(1.5.dp.toPx()))
                                }
                        }
                        drawCircle(Color(0xFFFFD27A).copy(alpha = .12f), 15.dp.toPx(), center)
                        drawCircle(Color(0xFFFFD27A), 7.dp.toPx(), center)
                        tracks.reversed().forEach { t ->
                            t.current?.let {
                                val at = project(t.planet, it)
                                if (t.planet == selectedPlanet)
                                    drawCircle(
                                        cream.copy(alpha = .55f),
                                        8.dp.toPx(),
                                        at,
                                        style = Stroke(1.4.dp.toPx()),
                                    )
                                drawCircle(Color(t.planet.color), 4.5.dp.toPx(), at)
                                drawCircle(
                                    Color.White.copy(alpha = .7f),
                                    1.5.dp.toPx(),
                                    at - Offset(1.dp.toPx(), 1.dp.toPx()),
                                )
                            }
                        }
                    }
                }
                Text(
                    if (toScale) "Distance scale (AU). Marker sizes are exaggerated."
                    else
                        "${selectedPlanet.title} · Ring ${rings.getValue(selectedPlanet)} of ${rings.size} from the Sun. Rings are evenly spaced by orbital period, shortest first. Distances are not to scale.",
                    color = soft,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(8.dp),
                )
                Text(
                    if (focus != null && selected.origin == null)
                        "The original date is outside coverage for this body. Its original position and trail are unavailable."
                    else
                        "Filled = selected date; hollow = original position; bright trail = completed part of orbit. Pinch to zoom, drag to pan.",
                    color = soft,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(8.dp),
                )
            }
        }
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            visible.forEach { p ->
                FilterChip(
                    selected = p == selectedPlanet,
                    onClick = { preferred = p },
                    label = { Text(p.title) },
                    leadingIcon = {
                        Box(Modifier.size(9.dp).background(Color(p.color), CircleShape))
                    },
                )
            }
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = card),
            shape = RoundedCornerShape(20.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PartyPlanet(selectedPlanet, Modifier.size(65.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        selectedPlanet.title,
                        color = cream,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                    )
                    selected.current?.let {
                        Text(
                            String.format(
                                Locale.US,
                                "Longitude %.3f\u00B0",
                                Math.toDegrees(modAngle(it.longitude)),
                            ),
                            color = soft,
                            fontSize = 12.sp,
                        )
                        Text(
                            String.format(
                                Locale.US,
                                "Projected distance %.4f AU",
                                hypot(it.x, it.y) / AU,
                            ),
                            color = soft,
                            fontSize = 12.sp,
                        )
                    }
                    focus?.let { e ->
                        if (time >= e.start && selected.origin != null) {
                            val progress = selected.progress ?: 0.0
                            Text(
                                String.format(
                                    Locale.US,
                                    "%.2f%% of orbit completed",
                                    progress * 100,
                                ),
                                color = peach,
                                fontSize = 13.sp,
                            )
                        }
                    }
                }
            }
        }
        Text(
            "J2000 ecliptic projection · DE440 planets and sampled Horizons estimates for small bodies. Only covered arcs are shown. Comet orbits can change.",
            color = soft,
            fontSize = 11.sp,
        )
    }
}

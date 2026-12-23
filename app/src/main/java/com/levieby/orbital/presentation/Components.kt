package com.levieby.orbital.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.levieby.orbital.domain.*
import java.time.*

@Composable
internal fun Hero(tab: Int, method: MethodLabel, choose: () -> Unit, onAbout: () -> Unit) {
    val title =
        listOf(
            "The universe is celebrating!",
            "Coming around again",
            "The birthday race",
            "Your cosmic guest list",
            "Your solar system",
        )[tab]
    val subtitle =
        listOf(
            "One birthday. Eight planets. Endless reasons for cake.",
            "Every orbit is another reason to celebrate.",
            "Mercury is already on its way to another party.",
            "A little party for every person and occasion.",
            "Where was every planet when you arrived?",
        )[tab]
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "O R B I T A L",
                color = lavender,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = choose) {
                Text(method.title + " \u25BE", color = peach, fontSize = 13.sp)
            }
            TextButton(onClick = onAbout) { Text("About", color = soft, fontSize = 12.sp) }
        }
        if (tab != 4)
            Row(
                Modifier.fillMaxWidth()
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF41325F), Color(0xFF29243F))),
                        RoundedCornerShape(25.dp),
                    )
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        color = cream,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 27.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(subtitle, color = soft, fontSize = 13.sp, lineHeight = 18.sp)
                }
                PartyPlanet(
                    listOf(
                        Planet.SATURN,
                        Planet.MARS,
                        Planet.MERCURY,
                        Planet.EARTH,
                        Planet.NEPTUNE,
                    )[tab],
                    Modifier.size(94.dp),
                )
            }
    }
}

@Composable
internal fun SelectionRow(
    events: List<Event>,
    selected: String?,
    all: Boolean,
    onSelect: (String?) -> Unit,
) {
    if (events.isEmpty()) return
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        if (all)
            FilterChip(
                selected = selected == null,
                onClick = { onSelect(null) },
                label = { Text("Everyone") },
            )
        events.forEach { event ->
            FilterChip(
                selected = event.id == selected,
                onClick = { onSelect(event.id) },
                label = {
                    Text(
                        event.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 132.dp),
                    )
                },
                leadingIcon = { PersonDot(event) },
            )
        }
    }
}

@Composable
internal fun Empty(message: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = card),
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
    ) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PartyPlanet(Planet.NEPTUNE, Modifier.size(54.dp))
            Text(message, color = soft, fontSize = 14.sp, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
internal fun CelebrationCard(a: Anniversary, zone: ZoneId, share: (Anniversary) -> Unit) {
    val dt = a.instant.atZone(zone)
    val birthday = a.event.kind == EventKind.BIRTHDAY
    Card(
        colors = CardDefaults.cardColors(containerColor = card),
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
    ) {
        Row(
            Modifier.padding(13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            PartyPlanet(a.planet, Modifier.size(65.dp), birthday)
            Column(Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    PersonDot(a.event, Modifier.size(8.dp))
                    Text(
                        a.event.name,
                        color = personColor(a.event),
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                    )
                }
                Text(
                    "${a.planet.title} ${if (birthday) "birthday" else "anniversary"}",
                    color = cream,
                    fontSize = 14.sp,
                )
                Text(dt.format(displayTime) + precisionNote(a), color = soft, fontSize = 12.sp)
                ShareCardButton { share(a) }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "#${a.number}",
                    color = Color(a.planet.color),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text("orbit", color = soft, fontSize = 10.sp)
            }
        }
    }
}

package com.levieby.orbital.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.levieby.orbital.domain.*
import java.time.*

private val orbitalColors =
    darkColorScheme(
        primary = peach,
        onPrimary = night,
        background = night,
        surface = card,
        onSurface = cream,
        surfaceVariant = Color(0xFF353153),
        onSurfaceVariant = soft,
        secondary = lavender,
        secondaryContainer = Color(0xFF4C426F),
        onSecondaryContainer = cream,
    )

@Composable
internal fun OrbitalRoot(model: OrbitalViewModel, requestPermission: () -> Unit) {
    MaterialTheme(colorScheme = orbitalColors) {
        Surface(Modifier.fillMaxSize(), color = night) {
            val state = model.screen
            if (state == null)
                Box(contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            else OrbitalScreen(state, model, requestPermission)
            model.warning?.let { message ->
                AlertDialog(
                    onDismissRequest = { if (state != null) model.dismissWarning() },
                    text = { Text(message) },
                    confirmButton = { TextButton(onClick = model::reload) { Text("Retry") } },
                    dismissButton = {
                        if (state != null)
                            TextButton(onClick = model::dismissWarning) { Text("Close") }
                    },
                )
            }
        }
    }
}

@Composable
private fun OrbitalScreen(
    state: Dashboard,
    model: OrbitalViewModel,
    requestPermission: () -> Unit,
) {
    val tab = state.options.tab.ordinal
    val sorted = state.sorted
    val method = state.method
    val planets = state.options.planets
    val personFilter = state.options.person
    var editing by remember { mutableStateOf<Event?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf(false) }
    var delete by remember { mutableStateOf<Event?>(null) }
    fun filter(selected: Set<Planet>) = model.update { it.copy(planets = selected) }

    Scaffold(
        containerColor = night,
        floatingActionButton = {
            if (tab != 4)
                ExtendedFloatingActionButton(
                    onClick = {
                        editing = null
                        showEditor = true
                    },
                    containerColor = peach,
                    contentColor = night,
                    icon = { Text("+", fontSize = 21.sp, fontWeight = FontWeight.Bold) },
                    text = { Text("Add birthday", fontWeight = FontWeight.Bold) },
                )
        },
        bottomBar = {
            NavigationBar(containerColor = card) {
                listOf(
                        "Calendar" to "\u25A6",
                        "Upcoming" to "\u2726",
                        "Orbits" to "\u25CE",
                        "People" to "\u2665",
                        "Space" to "\u2609",
                    )
                    .forEachIndexed { index, pair ->
                        NavigationBarItem(
                            selected = tab == index,
                            onClick = { model.update { it.copy(tab = Tab.entries[index]) } },
                            icon = { Text(pair.second, fontSize = 22.sp) },
                            label = { Text(pair.first, fontSize = 11.sp) },
                        )
                    }
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Hero(
                    tab,
                    method,
                    { model.update { it.copy(choosing = true) } },
                    onAbout = { info = true },
                )
            }
            if (tab == 0 || tab == 1) {
                item {
                    SelectionRow(
                        sorted,
                        selected = personFilter,
                        all = true,
                        onSelect = { id -> model.update { it.copy(person = id) } },
                    )
                }
                item {
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = planets.size == Planet.entries.size,
                            onClick = {
                                filter(
                                    if (planets.size == Planet.entries.size) emptySet()
                                    else Planet.entries.toSet()
                                )
                            },
                            label = { Text("All planets") },
                        )
                        Planet.entries.forEach { planet ->
                            FilterChip(
                                selected = planet in planets,
                                onClick = {
                                    filter(
                                        if (planet in planets) planets - planet
                                        else planets + planet
                                    )
                                },
                                label = { Text(planet.title) },
                                leadingIcon = {
                                    Box(
                                        Modifier.size(9.dp)
                                            .background(Color(planet.color), CircleShape)
                                    )
                                },
                            )
                        }
                    }
                }
            }

            when (val content = state.content) {
                is Content.Dates ->
                    if (state.options.tab == Tab.CALENDAR)
                        calendarScreen(state, content.days, model::openCard) { day ->
                            model.update { it.copy(day = day) }
                        }
                    else upcomingScreen(content.days, state.zone, model::openCard)
                is Content.Orbits ->
                    orbitsScreen(state, content, model::openCard) { id ->
                        model.update { it.copy(focus = id) }
                    }
                is Content.Space -> spaceScreen(state, content, model::update)
                is Content.People ->
                    peopleScreen(
                        state,
                        content,
                        { id -> model.update { it.copy(tab = Tab.ORBITS, focus = id) } },
                        {
                            editing = it
                            showEditor = true
                        },
                        { delete = it },
                    )
            }
        }
    }
    model.draft?.let { CardEditor(it, model::updateCard) }
    if (showEditor)
        EventEditor(editing, onDismiss = { showEditor = false }) { event ->
            model.save(event)
            if (event.reminders.isNotEmpty()) requestPermission()
            showEditor = false
        }
    if (delete != null)
        AlertDialog(
            onDismissRequest = { delete = null },
            title = { Text("Delete occasion?") },
            text = { Text("Delete ${delete?.name} and its reminders from this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        delete?.let { model.delete(it.id) }
                        delete = null
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = { TextButton(onClick = { delete = null }) { Text("Cancel") } },
        )
    if (state.options.choosing) {
        MethodDialog(
            method,
            state.choices,
            dismiss = { model.update { it.copy(choosing = false) } },
            select = model::choose,
        )
    }
    if (info)
        AlertDialog(
            onDismissRequest = { info = false },
            title = { Text("How Orbital works") },
            text = {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        "In Astronomical mode, a birthday is a return to the original heliocentric J2000 ecliptic longitude. The bundled NASA/JPL DE440 ephemeris determines positions and the app numerically solves each return. Orbital paths shift, so a planet need not be at exactly the same 3D point."
                    )
                    Text(
                        "In that mode Earth also uses its actual orbital return, which can differ from a conventional calendar birthday. Outer planets use system barycenters. Predictions depend on the ephemeris, input time, and future leap seconds; historical civil-time conversions are approximate."
                    )
                    Text(
                        "Times are shown in your phone's time zone. When the original time is unknown, calculations assume midnight in the source zone."
                    )
                    Text(
                        "Notifications are best effort and may arrive late due to Android battery policies."
                    )
                    Text(
                        "DE440 data span 1550-2650. Beyond it, astronomical dates are explicitly marked mean estimates and spatial positions are unavailable. Events and the ephemeris stay on this device."
                    )
                }
            },
            confirmButton = { TextButton(onClick = { info = false }) { Text("Close") } },
        )
}

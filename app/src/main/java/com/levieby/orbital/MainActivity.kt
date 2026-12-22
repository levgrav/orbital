package com.levieby.orbital

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.UUID

private val orbitalColors = darkColorScheme(primary = peach, onPrimary = night,
    background = night, surface = card, onSurface = cream,
    surfaceVariant = Color(0xFF353153), onSurfaceVariant = soft,
    secondary = lavender, secondaryContainer = Color(0xFF4C426F), onSecondaryContainer = cream)
private val monthFormat = DateTimeFormatter.ofPattern("MMMM uuuu")

class MainActivity : ComponentActivity() {
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        Reminders.schedule(this)
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Reminders.restore(this)
        setContent {
            MaterialTheme(colorScheme = orbitalColors) {
                var events by remember { mutableStateOf(EventStore.load(this)) }
                OrbitalScreen(events, onChange = { updated ->
                    events = updated
                    EventStore.save(this, events)
                    if (events.any { it.reminders.isNotEmpty() } &&
                        Build.VERSION.SDK_INT >= 33 &&
                        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                        permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    Reminders.schedule(this)
                })
            }
        }
    }
}

@Composable
private fun OrbitalScreen(events: List<Event>, onChange: (List<Event>) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var method by remember { mutableStateOf(EventStore.method(context)) }
    var choosing by remember { mutableStateOf(false) }
    val zone = ZoneId.systemDefault()
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) { while (true) { delay(30000); now = Instant.now() } }
    val today = now.atZone(zone).toLocalDate()
    var month by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedDay by remember { mutableStateOf(today) }
    var tab by remember { mutableIntStateOf(0) }
    var planets by remember { mutableStateOf(Planet.entries.toSet()) }
    var personFilter by remember { mutableStateOf<String?>(null) }
    var orbitPerson by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<Event?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf(false) }
    var delete by remember { mutableStateOf<Event?>(null) }
    val sorted = remember(events) { events.sortedWith(compareBy<Event> { it.kind != EventKind.BIRTHDAY }.thenBy { it.name.lowercase() }) }
    val visible = if (personFilter == null || sorted.none { it.id == personFilter }) sorted else sorted.filter { it.id == personFilter }
    val focus = sorted.firstOrNull { it.id == orbitPerson } ?: sorted.firstOrNull()
    val days = remember(method, visible, planets, month, zone) {
        method.between(visible, planets, month.atDay(1).atStartOfDay(zone).toInstant(),
            month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant())
            .groupBy { it.instant.atZone(zone).toLocalDate() }
    }
    val yearEnd = now.atZone(zone).plusYears(1).toInstant()
    val upcoming = remember(method, visible, planets, zone, now) {
        method.between(visible, planets, now, yearEnd)
            .groupBy { it.instant.atZone(zone).toLocalDate() }
    }
    val selectedEvents = days[selectedDay].orEmpty()
    fun moveMonth(delta: Long) {
        month = month.plusMonths(delta)
        selectedDay = if (month == YearMonth.from(today)) today else month.atDay(1)
    }

    Scaffold(containerColor = night,
        floatingActionButton = {
            if (tab != 4) ExtendedFloatingActionButton(onClick = { editing = null; showEditor = true },
                containerColor = peach, contentColor = night,
                icon = { Text("+", fontSize = 21.sp, fontWeight = FontWeight.Bold) },
                text = { Text("Add birthday", fontWeight = FontWeight.Bold) })
        },
        bottomBar = {
            NavigationBar(containerColor = card) {
                listOf("Calendar" to "\u25A6", "Upcoming" to "\u2726", "Orbits" to "\u25CE", "People" to "\u2665", "Space" to "\u2609").forEachIndexed { index, pair ->
                    NavigationBarItem(selected = tab == index, onClick = { tab = index },
                        icon = { Text(pair.second, fontSize = 22.sp) }, label = { Text(pair.first, fontSize=11.sp) })
                }
            }
        }) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Hero(tab, method, { choosing = true }, onAbout = { info = true })
            }
            if (tab == 0 || tab == 1) {
                item {
                    SelectionRow(sorted, selected = if (visible.size == sorted.size && personFilter != sorted.singleOrNull()?.id) null else personFilter,
                        all = true, onSelect = { personFilter = it })
                }
                item {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = planets.size == Planet.entries.size,
                            onClick = { planets = if (planets.size == Planet.entries.size) emptySet() else Planet.entries.toSet() },
                            label = { Text("All planets") })
                        Planet.entries.forEach { planet ->
                            FilterChip(selected = planet in planets,
                                onClick = { planets = if (planet in planets) planets - planet else planets + planet },
                                label = { Text(planet.title) }, leadingIcon = {
                                    Box(Modifier.size(9.dp).background(Color(planet.color), CircleShape))
                                })
                        }
                    }
                }
            }
            when (tab) {
                0 -> {
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = card), shape = RoundedCornerShape(25.dp)) {
                            Column(Modifier.padding(10.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(onClick = { moveMonth(-1) }) { Text("\u2039", fontSize = 28.sp) }
                                    Text(month.format(monthFormat), Modifier.weight(1f), textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    TextButton(onClick = { moveMonth(1) }) { Text("\u203A", fontSize = 28.sp) }
                                }
                                Row(Modifier.fillMaxWidth()) {
                                    listOf("S","M","T","W","T","F","S").forEach {
                                        Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, color = soft, fontSize = 12.sp)
                                    }
                                }
                                val offset = month.atDay(1).dayOfWeek.value % 7
                                repeat((offset + month.lengthOfMonth() + 6) / 7) { week ->
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                                        repeat(7) { d ->
                                            val n = week * 7 + d - offset + 1
                                            if (n !in 1..month.lengthOfMonth()) Spacer(Modifier.weight(1f).height(52.dp))
                                            else {
                                                val day = month.atDay(n)
                                                val entries = days[day].orEmpty()
                                                val chosen = selectedDay == day
                                                val shape = RoundedCornerShape(13.dp)
                                                val colors = entries.map { personColor(it.event) }.distinct()
                                                Column(Modifier.weight(1f).padding(2.dp).height(49.dp)
                                                    .background(if (chosen) peach.copy(alpha = .18f) else if (entries.isNotEmpty()) Color(0xFF353153) else Color.Transparent, shape)
                                                    .then(if (day == today || chosen) Modifier.border(1.dp, peach, shape) else Modifier)
                                                    .clickable { selectedDay = day }.padding(top = 5.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(n.toString(), fontSize = 14.sp, color = if (chosen || day == today) peach else cream)
                                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        colors.take(3).forEach { Box(Modifier.size(6.dp).background(it, CircleShape)) }
                                                    }
                                                    if (entries.size > 1) Text("${entries.size}", fontSize = 10.sp, color = soft)
                                                }
                                            }
                                        }
                                    }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                                    TextButton(onClick = { month = YearMonth.from(today); selectedDay = today }) { Text("Jump to today") }
                                }
                            }
                        }
                    }
                    item {
                        if (selectedEvents.size > 1) {
                            Text("A cosmic group party!", color=peach, fontWeight = FontWeight.Bold, fontSize=15.sp)
                        }
                        Text(selectedDay.format(displayDate), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${selectedEvents.size} celebration${if (selectedEvents.size == 1) "" else "s"}  |  ${zone.id}", color = soft, fontSize=12.sp)
                    }
                    if (selectedEvents.isEmpty()) item {
                        Empty(if (events.isEmpty()) "Add a birthday to start the party." else "No celebrations on this day. The planets are still on their way!")
                    }
                    items(selectedEvents) { CelebrationCard(it, zone) }
                }
                1 -> {
                    item {
                        Text("The next 12 months", style = MaterialTheme.typography.titleLarge, fontWeight=FontWeight.Bold)
                        Text("Line up birthdays across your whole constellation of people.", color = soft, fontSize=13.sp)
                    }
                    if (upcoming.isEmpty()) item { Empty("Nothing coming up with these filters.") }
                    upcoming.forEach { (date, entries) ->
                        item {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(date.format(displayDate), color = cream, fontWeight = FontWeight.SemiBold, modifier=Modifier.weight(1f))
                                if (entries.size > 1) Text("${entries.size} celebrations!", color = peach, fontSize=12.sp)
                            }
                        }
                        items(entries) { CelebrationCard(it, zone) }
                    }
                }
                2 -> {
                    item {
                        Text("Orbit tracker", style=MaterialTheme.typography.titleLarge, fontWeight=FontWeight.Bold)
                        Text("How far through each planetary year? Every dot is a birthday or anniversary in the next 12 months.",
                            color=soft, fontSize=13.sp)
                    }
                    if (focus == null) item { Empty("Add a person or anniversary to see their journeys around the Sun.") }
                    else {
                        item { SelectionRow(sorted, focus.id, all = false, onSelect = { orbitPerson = it }) }
                        item { FrequencyOverview(method, focus, now, yearEnd) }
                        items(Planet.entries) { planet -> OrbitCard(method, focus, planet, now, zone, yearEnd) }
                    }
                }
                4 -> {
                    item {
                        Text("The solar system", style=MaterialTheme.typography.titleLarge, fontWeight=FontWeight.Bold)
                        Text("Space always uses JPL positions and arcs. Calendar celebrations can fall before or after a physical return.",color=soft,fontSize=13.sp)
                    }
                    item { SolarView(sorted,focus,onSelect={orbitPerson=it},now=now,zone=zone) }
                }
                3 -> {
                    item {
                        Text("Your constellation", style = MaterialTheme.typography.titleLarge, fontWeight=FontWeight.Bold)
                        Text("${sorted.count { it.kind == EventKind.BIRTHDAY }} birthdays  |  ${sorted.count { it.kind != EventKind.BIRTHDAY }} other occasions", color=soft, fontSize=13.sp)
                    }
                    if (events.isEmpty()) item { Empty("Add your friends, family, and favourite moments in history.") }
                    items(sorted, key = { it.id }) { event ->
                        val next = Planet.entries.map { method.next(event, it, now) }.minByOrNull { it.instant }!!
                        Card(colors = CardDefaults.cardColors(containerColor = card), shape=RoundedCornerShape(22.dp)) {
                            Column(Modifier.padding(14.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(Modifier.size(48.dp).background(personColor(event).copy(alpha=.20f), CircleShape), contentAlignment=Alignment.Center) {
                                        Text(event.name.take(1).uppercase(), color=personColor(event), fontWeight=FontWeight.Bold, fontSize=24.sp)
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(event.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color=cream)
                                        Text("${event.kind.title}  |  ${event.date}", color = soft, fontSize=12.sp)
                                        Text(if (event.reminders.isEmpty()) "Reminders off" else "Reminders for ${event.reminders.size} planets", color = aqua, fontSize = 12.sp)
                                    }
                                    PartyPlanet(next.planet, Modifier.size(58.dp), event.kind==EventKind.BIRTHDAY)
                                }
                                Spacer(Modifier.height(7.dp))
                                Text("Next: ${next.planet.title} in ${countdown(now,next.instant)}", color=peach, fontSize=13.sp)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween) {
                                    TextButton(onClick = { orbitPerson=event.id; tab=2 }) { Text("View orbits") }
                                    TextButton(onClick = { editing = event; showEditor = true }) { Text("Edit") }
                                    TextButton(onClick = { delete = event }) { Text("Delete") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showEditor) EventEditor(editing, onDismiss = { showEditor = false }) { event ->
        onChange(if (events.any { it.id==event.id }) events.map { if (it.id==event.id) event else it } else events+event)
        showEditor = false
    }
    if (delete != null) AlertDialog(onDismissRequest = { delete = null },
        title = { Text("Delete occasion?") }, text = { Text("Delete ${delete?.name} and its reminders from this device.") },
        confirmButton = { TextButton(onClick = { onChange(events.filter { it.id != delete?.id }); delete = null }) { Text("Delete") } },
        dismissButton = { TextButton(onClick = { delete = null }) { Text("Cancel") } })
    if (choosing) MethodDialog(method, if (tab in 2..4) focus else visible.firstOrNull(), now,
        dismiss = { choosing = false }, select = {
            if (method != it) {
                EventStore.setMethod(context, it)
                method = it
                now = Instant.now()
            }
        })
    if (info) AlertDialog(onDismissRequest = { info = false },
        title = { Text("How Orbital works") },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("In Astronomical mode, a birthday is a return to the original heliocentric J2000 ecliptic longitude. The bundled NASA/JPL DE440 ephemeris determines positions and the app numerically solves each return. Orbital paths shift, so a planet need not be at exactly the same 3D point.")
            Text("In that mode Earth also uses its actual orbital return, which can differ from a conventional calendar birthday. Outer planets use system barycenters. Predictions depend on the ephemeris, input time, and future leap seconds; historical civil-time conversions are approximate.")
            Text("Times are shown in your phone's time zone. When the original time is unknown, calculations assume midnight in the source zone.")
            Text("Notifications are best effort and may arrive late due to Android battery policies.")
            Text("DE440 data span 1550-2650. Beyond it, astronomical dates are explicitly marked mean estimates and spatial positions are unavailable. Events and the ephemeris stay on this device.")
        } },
        confirmButton = { TextButton(onClick = { info = false }) { Text("Close") } })
}

@Composable
private fun Hero(tab: Int, method: Orbit, choose: () -> Unit, onAbout: () -> Unit) {
    val title = listOf("The universe is celebrating!", "Coming around again", "The birthday race", "Your cosmic guest list", "Your solar system")[tab]
    val subtitle = listOf("One birthday. Eight planets. Endless reasons for cake.",
        "Every orbit is another reason to celebrate.",
        "Mercury is already on its way to another party.",
        "A little party for every person and occasion.", "Where was every planet when you arrived?")[tab]
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("O R B I T A L", color = lavender, fontSize=14.sp, fontWeight=FontWeight.Bold, modifier=Modifier.weight(1f))
            TextButton(onClick=choose) { Text(method.title + " \u25BE", color=peach, fontSize=13.sp) }
            TextButton(onClick=onAbout) { Text("About", color=soft, fontSize=12.sp) }
        }
        if (tab != 4) Row(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF41325F),Color(0xFF29243F))), RoundedCornerShape(25.dp)).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f)) {
                Text(title, color=cream, fontSize=23.sp, fontWeight=FontWeight.Bold, lineHeight=27.sp)
                Spacer(Modifier.height(6.dp))
                Text(subtitle, color=soft, fontSize=13.sp, lineHeight=18.sp)
            }
            PartyPlanet(listOf(Planet.SATURN,Planet.MARS,Planet.MERCURY,Planet.EARTH,Planet.NEPTUNE)[tab], Modifier.size(94.dp))
        }
    }
}

@Composable
private fun SelectionRow(events: List<Event>, selected: String?, all: Boolean, onSelect:(String?)->Unit) {
    if (events.isEmpty()) return
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement=Arrangement.spacedBy(7.dp)) {
        if (all) FilterChip(selected=selected==null, onClick={onSelect(null)}, label={Text("Everyone")})
        events.forEach { event ->
            FilterChip(selected=event.id==selected, onClick={onSelect(event.id)}, label={
                Text(event.name, maxLines=1, overflow=TextOverflow.Ellipsis, modifier=Modifier.widthIn(max=132.dp))
            }, leadingIcon={PersonDot(event)})
        }
    }
}

@Composable
private fun Empty(message: String) {
    Card(colors = CardDefaults.cardColors(containerColor = card), modifier = Modifier.fillMaxWidth(),
        shape=RoundedCornerShape(22.dp)) {
        Row(Modifier.padding(16.dp), verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            PartyPlanet(Planet.NEPTUNE, Modifier.size(54.dp))
            Text(message, color = soft, fontSize=14.sp, modifier=Modifier.weight(1f))
        }
    }
}

@Composable
private fun CelebrationCard(a: Anniversary, zone: ZoneId) {
    val dt = a.instant.atZone(zone)
    val birthday = a.event.kind==EventKind.BIRTHDAY
    Card(colors = CardDefaults.cardColors(containerColor = card), modifier = Modifier.fillMaxWidth(), shape=RoundedCornerShape(20.dp)) {
        Row(Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            PartyPlanet(a.planet, Modifier.size(65.dp), birthday)
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                    PersonDot(a.event, Modifier.size(8.dp))
                    Text(a.event.name, color=personColor(a.event), fontWeight=FontWeight.Bold, maxLines=2)
                }
                Text("${a.planet.title} ${if (birthday) "birthday" else "anniversary"}", color=cream, fontSize=14.sp)
                Text(dt.format(displayTime) + precisionNote(a), color=soft, fontSize=12.sp)
            }
            Column(horizontalAlignment=Alignment.CenterHorizontally) {
                Text("#${a.number}", color=Color(a.planet.color), fontSize=20.sp, fontWeight=FontWeight.Bold)
                Text("orbit", color=soft, fontSize=10.sp)
            }
        }
    }
}

@Composable
private fun EventEditor(existing: Event?, onDismiss: () -> Unit, onSave: (Event) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var kind by remember { mutableStateOf(existing?.kind ?: EventKind.BIRTHDAY) }
    var date by remember { mutableStateOf(existing?.date ?: LocalDate.now()) }
    var time by remember { mutableStateOf(existing?.time) }
    var zoneText by remember { mutableStateOf(existing?.zone?.id ?: ZoneId.systemDefault().id) }
    var reminders by remember { mutableStateOf(existing?.reminders ?: emptySet()) }
    val zone = runCatching { ZoneId.of(zoneText.trim()) }.getOrNull()
    AlertDialog(onDismissRequest = onDismiss, title = {
        Row(verticalAlignment=Alignment.CenterVertically) {
            PartyPlanet(Planet.EARTH, Modifier.size(54.dp))
            Text(if (existing == null) "New celebration" else "Edit celebration")
        }
    },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected=kind==EventKind.BIRTHDAY,onClick={kind=EventKind.BIRTHDAY}, label={Text("Birthday")})
                    FilterChip(selected=kind==EventKind.ANNIVERSARY,onClick={kind=EventKind.ANNIVERSARY}, label={Text("Anniversary")})
                }
                if (kind==EventKind.EVENT) Text("Existing event: choose a type above, or keep it as is.", color=soft,fontSize=12.sp)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(if(kind==EventKind.BIRTHDAY) "Person's name" else "Occasion name") }, singleLine = true)
                OutlinedButton(onClick = {
                    DatePickerDialog(context, { _, y, m, d -> date = LocalDate.of(y, m + 1, d) },
                        date.year, date.monthValue - 1, date.dayOfMonth).show()
                }, modifier = Modifier.fillMaxWidth()) { Text(date.format(displayDate)) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = {
                        val initial = time ?: LocalTime.NOON
                        TimePickerDialog(context, { _, h, m -> time = LocalTime.of(h, m) },
                            initial.hour, initial.minute, false).show()
                    }) { Text(time?.format(DateTimeFormatter.ofPattern("h:mm a")) ?: "Add time (optional)") }
                    if (time != null) TextButton(onClick = { time = null }) { Text("Clear") }
                }
                if (time == null) Text("No time supplied: midnight is assumed.", color = soft, fontSize = 12.sp)
                OutlinedTextField(value = zoneText, onValueChange = { zoneText = it },
                    label = { Text("Original time zone") }, supportingText = {
                        Text(if (zone == null) "Enter a valid zone (e.g. America/Chicago)" else "Use the zone where the event occurred.")
                    }, isError = zone == null, singleLine = true)
                HorizontalDivider()
                Text("Party reminders", style = MaterialTheme.typography.titleMedium)
                Text("Choose the planets to remind you about.", color = soft, fontSize = 12.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = reminders.size == Planet.entries.size,
                        onCheckedChange = { reminders = if (it) Planet.entries.toSet() else emptySet() })
                    Text("All planets")
                }
                Planet.entries.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth()) {
                        pair.forEach { p ->
                            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = p in reminders,
                                    onCheckedChange = { checked -> reminders = if (checked) reminders + p else reminders - p })
                                Text(p.title, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { Button(enabled = name.isNotBlank() && zone != null, onClick = {
            onSave(Event(existing?.id ?: UUID.randomUUID().toString(), name.trim(), date, time, zone!!, reminders, kind))
        }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}





@Composable
private fun MethodDialog(method: Orbit, event: Event?, now: Instant, dismiss: () -> Unit, select: (Orbit) -> Unit) {
    AlertDialog(onDismissRequest = dismiss,
        title = { Text("Celebration dates", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Changes all eight planets and reminders immediately.", color = soft)
                val number = event?.let { Orbit.CALENDAR.next(it, Planet.EARTH, now).number }
                if (event != null) {
                    Text("${event.name}  /  Earth #$number", color = lavender, fontWeight = FontWeight.Bold)
                }
                Orbit.entries.forEach { option ->
                    val active = option == method
                    Column(Modifier.fillMaxWidth()
                        .background(if (active) Color(0xFF44365F) else night, RoundedCornerShape(18.dp))
                        .clickable { select(option) }.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = active, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Text(option.title, fontWeight = FontWeight.Bold, color = cream)
                        }
                        Text(if (option == Orbit.CALENDAR)
                            "Keeps Earth birthdays in the original time zone. All planets scale their average years to calendar years. Feb 29 uses Feb 28 in common years."
                            else "Predicts returns to the original angle around the Sun. Even Earth can land on a different date.",
                            fontSize = 13.sp, lineHeight = 18.sp, color = soft)
                        if (event != null && number != null) {
                            val a = option.at(event, Planet.EARTH, number)
                            val local = a.instant.atZone(event.zone)
                            Text(local.format(displayDate), color = peach, fontWeight = FontWeight.Bold)
                            Text(local.format(displayTime) + if (!a.aligned && !a.usesEphemeris) " (mean estimate)" else "",
                                color = cream, fontSize = 12.sp)
                        }
                    }
                }
                Text("Calendar dates are a convention. Space always shows JPL positions. Missing times assume midnight. Future clocks are uncertain. Other screens use phone time.",
                    color = soft, fontSize = 12.sp, lineHeight = 17.sp)
            }
        },
        confirmButton = { TextButton(onClick = dismiss) { Text("Done") } })
}

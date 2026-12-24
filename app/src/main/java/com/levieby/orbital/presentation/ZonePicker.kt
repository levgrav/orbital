package com.levieby.orbital.presentation

import android.content.res.Resources
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.levieby.orbital.R
import com.levieby.orbital.domain.*
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object PlaceNames {
    @Volatile private var cached: ZoneDirectory? = null

    suspend fun load(resources: Resources): ZoneDirectory =
        cached
            ?: withContext(Dispatchers.IO) {
                resources
                    .openRawResource(R.raw.orbital_zones)
                    .bufferedReader()
                    .useLines { ZoneDirectory(it) }
                    .also { cached = it }
            }
}

private fun whenLabel(date: LocalDate?, time: LocalTime?): String =
    if (date == null) "Current offsets until you enter a date"
    else
        "Offsets on $date at ${time ?: "midnight"}" +
            if (date.year < 1970) " · Approximate historical rules" else ""

@Composable
internal fun OriginalZoneField(
    selected: ZoneId,
    date: LocalDate?,
    time: LocalTime?,
    choose: (ZoneId) -> Unit,
) {
    val resources = LocalResources.current
    val focus = LocalFocusManager.current
    val directory by
        produceState<ZoneDirectory?>(initialValue = null) { value = PlaceNames.load(resources) }
    var open by remember { mutableStateOf(false) }
    val device = ZoneId.systemDefault()
    val place = directory?.describe(selected) ?: ZonePlace(selected, selected.id)
    val seconds = zoneOffsetSeconds(selected, date, time, Instant.now())
    OutlinedButton(
        onClick = {
            // Otherwise dismissing the picker can reopen the date keyboard over Save.
            focus.clearFocus()
            open = true
        },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Text("Original time zone · Change ▾", color = peach)
            ZoneLabel(place, seconds, selected == device, false)
            Text(whenLabel(date, time), style = MaterialTheme.typography.bodySmall, color = soft)
        }
    }
    if (open) {
        ZonePicker(directory, selected, device, date, time, onClose = { open = false }) {
            choose(it)
            open = false
        }
    }
}

@Composable
private fun ZoneLabel(place: ZonePlace, seconds: Int, detected: Boolean, chosen: Boolean) {
    Text(
        place.label,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
    )
    val details =
        listOf(utcLabel(seconds), place.region, place.zone.id.takeUnless { it == place.label })
    Text(
        details.filterNotNull().filter(String::isNotBlank).joinToString(" · "),
        style = MaterialTheme.typography.bodySmall,
        color = soft,
    )
    val tags = listOfNotNull("Device zone".takeIf { detected }, "Selected".takeIf { chosen })
    if (tags.isNotEmpty())
        Text(
            tags.joinToString(" · "),
            color = lavender,
            style = MaterialTheme.typography.labelMedium,
        )
}

@Composable
private fun ZonePicker(
    directory: ZoneDirectory?,
    selected: ZoneId,
    device: ZoneId,
    date: LocalDate?,
    time: LocalTime?,
    onClose: () -> Unit,
    choose: (ZoneId) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val now = remember { Instant.now() }
    val offsets = remember(date, time) { mutableMapOf<ZoneId, Int>() }
    fun seconds(zone: ZoneId) = offsets.getOrPut(zone) { zoneOffsetSeconds(zone, date, time, now) }
    val results =
        remember(directory, selected, device, query, date, time) {
            directory?.search(query, selected, device, ::seconds).orEmpty()
        }
    val deviceKey = remember(directory, device) { directory?.describe(device)?.canonical }
    val scroll = rememberLazyListState()
    LaunchedEffect(query) { scroll.scrollToItem(0) }
    Dialog(
        onDismissRequest = onClose,
        properties =
            DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val keyboard = LocalSoftwareKeyboardController.current
        BoxWithConstraints(
            Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(10.dp),
            contentAlignment = Alignment.Center,
        ) {
            val compact = maxHeight < 360.dp
            Surface(
                modifier =
                    Modifier.widthIn(max = 540.dp).fillMaxWidth().heightIn(max = 680.dp).semantics {
                        paneTitle = "Original time zone"
                    },
                shape = RoundedCornerShape(22.dp),
                tonalElevation = 6.dp,
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    if (!compact) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Original time zone",
                                Modifier.weight(1f),
                                style = MaterialTheme.typography.titleLarge,
                            )
                            TextButton(onClick = onClose) { Text("Cancel") }
                        }
                    }
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Search time zones") },
                        placeholder = { Text("City, country, PST or UTC+5:30") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions =
                            KeyboardActions(
                                onSearch = {
                                    results.singleOrNull()?.let { choose(it.zone) }
                                        ?: keyboard?.hide()
                                }
                            ),
                        trailingIcon = {
                            if (query.isNotEmpty())
                                TextButton(onClick = { query = "" }) { Text("Clear") }
                            else if (compact) TextButton(onClick = onClose) { Text("Cancel") }
                        },
                    )
                    if (!compact)
                        Text(
                            whenLabel(date, time),
                            color = soft,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    Text(
                        when {
                            directory == null -> "Loading cities…"
                            results.isEmpty() -> "No matches. Try a city, country or full zone ID."
                            results.size == 1 -> "1 result"
                            else -> "${results.size} results"
                        },
                        modifier =
                            Modifier.padding(vertical = 4.dp).semantics {
                                liveRegion = LiveRegionMode.Polite
                            },
                        color = lavender,
                        style = MaterialTheme.typography.labelMedium,
                    )
                    LazyColumn(
                        state = scroll,
                        modifier = Modifier.fillMaxWidth().weight(1f).selectableGroup(),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        itemsIndexed(results, key = { _, place -> place.zone.id }) { index, place ->
                            val previous = results.getOrNull(index - 1)
                            if (previous != null && previous.nearby != place.nearby) {
                                Text(
                                    if (place.nearby) "Nearby offsets" else "More cities · A–Z",
                                    color = lavender,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier =
                                        Modifier.padding(start = 8.dp, top = 10.dp, bottom = 4.dp)
                                            .semantics { heading() },
                                )
                            }
                            val chosen = place.zone == selected
                            val detected = place.canonical == deviceKey
                            val tint =
                                when {
                                    detected -> peach.copy(alpha = 0.12f)
                                    chosen -> lavender.copy(alpha = 0.12f)
                                    else -> Color.Transparent
                                }
                            Column(
                                Modifier.fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(tint)
                                    .selectable(
                                        selected = chosen,
                                        role = Role.RadioButton,
                                        onClick = { choose(place.zone) },
                                    )
                                    .padding(12.dp)
                            ) {
                                ZoneLabel(place, seconds(place.zone), detected, chosen)
                            }
                        }
                    }
                }
            }
        }
    }
}

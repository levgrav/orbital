package com.levieby.orbital.presentation

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.levieby.orbital.domain.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.UUID

@Composable
internal fun EventEditor(existing: Event?, onDismiss: () -> Unit, onSave: (Event) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var kind by remember { mutableStateOf(existing?.kind ?: EventKind.BIRTHDAY) }
    var date by remember { mutableStateOf(existing?.date ?: LocalDate.now()) }
    var time by remember { mutableStateOf(existing?.time) }
    var zoneText by remember { mutableStateOf(existing?.zone?.id ?: ZoneId.systemDefault().id) }
    var reminders by remember { mutableStateOf(existing?.reminders ?: emptySet()) }
    val zone = runCatching { ZoneId.of(zoneText.trim()) }.getOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PartyPlanet(Planet.EARTH, Modifier.size(54.dp))
                Text(if (existing == null) "New celebration" else "Edit celebration")
            }
        },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = kind == EventKind.BIRTHDAY,
                        onClick = { kind = EventKind.BIRTHDAY },
                        label = { Text("Birthday") },
                    )
                    FilterChip(
                        selected = kind == EventKind.ANNIVERSARY,
                        onClick = { kind = EventKind.ANNIVERSARY },
                        label = { Text("Anniversary") },
                    )
                }
                if (kind == EventKind.EVENT)
                    Text(
                        "Existing event: choose a type above, or keep it as is.",
                        color = soft,
                        fontSize = 12.sp,
                    )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = {
                        Text(if (kind == EventKind.BIRTHDAY) "Person's name" else "Occasion name")
                    },
                    singleLine = true,
                )
                OutlinedButton(
                    onClick = {
                        DatePickerDialog(
                                context,
                                { _, y, m, d -> date = LocalDate.of(y, m + 1, d) },
                                date.year,
                                date.monthValue - 1,
                                date.dayOfMonth,
                            )
                            .show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(date.format(displayDate))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = {
                            val initial = time ?: LocalTime.NOON
                            TimePickerDialog(
                                    context,
                                    { _, h, m -> time = LocalTime.of(h, m) },
                                    initial.hour,
                                    initial.minute,
                                    false,
                                )
                                .show()
                        }
                    ) {
                        Text(
                            time?.format(DateTimeFormatter.ofPattern("h:mm a"))
                                ?: "Add time (optional)"
                        )
                    }
                    if (time != null) TextButton(onClick = { time = null }) { Text("Clear") }
                }
                if (time == null)
                    Text("No time supplied: midnight is assumed.", color = soft, fontSize = 12.sp)
                OutlinedTextField(
                    value = zoneText,
                    onValueChange = { zoneText = it },
                    label = { Text("Original time zone") },
                    supportingText = {
                        Text(
                            if (zone == null) "Enter a valid zone (e.g. America/Chicago)"
                            else "Use the zone where the event occurred."
                        )
                    },
                    isError = zone == null,
                    singleLine = true,
                )
                HorizontalDivider()
                Text("Party reminders", style = MaterialTheme.typography.titleMedium)
                Text("Choose the planets to remind you about.", color = soft, fontSize = 12.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = reminders.size == Planet.entries.size,
                        onCheckedChange = {
                            reminders = if (it) Planet.entries.toSet() else emptySet()
                        },
                    )
                    Text("All planets")
                }
                Planet.entries.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth()) {
                        pair.forEach { p ->
                            Row(
                                Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = p in reminders,
                                    onCheckedChange = { checked ->
                                        reminders = if (checked) reminders + p else reminders - p
                                    },
                                )
                                Text(p.title, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && zone != null,
                onClick = {
                    onSave(
                        Event(
                            existing?.id ?: UUID.randomUUID().toString(),
                            name.trim(),
                            date,
                            time,
                            zone!!,
                            reminders,
                            kind,
                        )
                    )
                },
            ) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

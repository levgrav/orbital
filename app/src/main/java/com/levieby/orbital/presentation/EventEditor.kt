package com.levieby.orbital.presentation

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.levieby.orbital.domain.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.UUID

@Composable
internal fun EventEditor(
    existing: Event?,
    enabledBodies: Set<Planet>,
    onDismiss: () -> Unit,
    onSave: (Event) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var kind by remember { mutableStateOf(existing?.kind ?: EventKind.BIRTHDAY) }
    val dateInput = rememberTextFieldState(existing?.date?.let(EventDateInput::format).orEmpty())
    val date = EventDateInput.parse(dateInput.text.toString())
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
                EventDateField(dateInput, date)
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
                Text(
                    "Select reminders. Hidden bodies keep their settings while paused.",
                    color = soft,
                    fontSize = 12.sp,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = reminders.containsAll(enabledBodies),
                        onCheckedChange = {
                            reminders =
                                if (it) reminders + enabledBodies else reminders - enabledBodies
                        },
                    )
                    Text("All selected bodies")
                }
                enabledBodies.chunked(2).forEach { pair ->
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
                enabled = name.isNotBlank() && zone != null && date != null,
                onClick = {
                    onSave(
                        Event(
                            existing?.id ?: UUID.randomUUID().toString(),
                            name.trim(),
                            requireNotNull(date),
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

@Composable
private fun EventDateField(input: TextFieldState, date: LocalDate?) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val invalid = input.text.length == 8 && date == null
    OutlinedTextField(
        state = input,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Date (YYYY-MM-DD)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        lineLimits = TextFieldLineLimits.SingleLine,
        inputTransformation =
            InputTransformation {
                val raw = asCharSequence().toString()
                val digits = EventDateInput.digits(raw)
                if (digits == null) revertAllChanges()
                else if (digits != raw) replace(0, length, digits)
            },
        outputTransformation =
            OutputTransformation {
                if (length > 6) insert(6, "-")
                if (length > 4) insert(4, "-")
            },
        isError = invalid,
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (input.text.isNotEmpty())
                    TextButton(onClick = { input.clearText() }) { Text("Clear") }
                // Avoid passing an early date to Android's 1900-based picker, which clamps it.
                if (input.text.isEmpty() || (date != null && date.year in 1900..2100))
                    TextButton(
                        onClick = {
                            val initial = date ?: LocalDate.now()
                            DatePickerDialog(
                                    context,
                                    { _, year, month, day ->
                                        val picked = LocalDate.of(year, month + 1, day)
                                        input.setTextAndPlaceCursorAtEnd(
                                            EventDateInput.format(picked)
                                        )
                                    },
                                    initial.year,
                                    initial.monthValue - 1,
                                    initial.dayOfMonth,
                                )
                                .show()
                        }
                    ) {
                        Text("Pick")
                    }
            }
        },
        supportingText = {
            Text(
                when {
                    invalid -> "Enter a valid Gregorian date with a year from 0001 to 9999."
                    date == null -> "Type 8 digits, for example 17760704 for July 4, 1776."
                    else -> date.format(displayDate)
                }
            )
        },
    )
    if (date != null && date.year < 1900)
        Text(
            "Gregorian date. Historical time zones are approximate.",
            color = soft,
            fontSize = 12.sp,
        )
    if (date != null && (date.year <= 1550 || date.year >= 2650))
        Text(
            "Astronomical uses mean estimates outside the selected body’s coverage.",
            color = peach,
            fontSize = 12.sp,
        )
}

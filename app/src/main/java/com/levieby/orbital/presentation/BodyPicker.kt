package com.levieby.orbital.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.levieby.orbital.domain.*

@Composable
internal fun BodyPicker(initial: Set<Planet>, dismiss: () -> Unit, apply: (Set<Planet>) -> Unit) {
    var chosen by remember { mutableStateOf(initial) }
    var expanded by remember { mutableStateOf<Family?>(null) }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Choose bodies") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Applies across Orbital. Hidden reminders pause until you re-enable the body.",
                    color = soft,
                    fontSize = 13.sp,
                )
                Family.entries.forEach { family ->
                    val group = Planet.entries.filter { it.family == family }
                    val count = group.count { it in chosen }
                    val open = family == expanded
                    HorizontalDivider(Modifier.padding(top = 10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TriStateCheckbox(
                            state =
                                when (count) {
                                    0 -> androidx.compose.ui.state.ToggleableState.Off
                                    group.size -> androidx.compose.ui.state.ToggleableState.On
                                    else -> androidx.compose.ui.state.ToggleableState.Indeterminate
                                },
                            onClick = {
                                chosen =
                                    if (count == group.size) chosen - group.toSet()
                                    else chosen + group
                            },
                            modifier =
                                Modifier.semantics {
                                    contentDescription = "All " + family.title.lowercase()
                                },
                        )
                        Column(Modifier.weight(1f)) {
                            Text(family.title, color = cream, fontSize = 15.sp)
                            Text("$count of ${group.size}", fontSize = 12.sp, color = soft)
                        }
                        TextButton(onClick = { expanded = if (open) null else family }) {
                            Text(if (open) "Hide" else "Choose")
                        }
                    }
                    if (open)
                        group.forEach { body ->
                            Row(
                                Modifier.fillMaxWidth()
                                    .toggleable(body in chosen, role = Role.Checkbox) {
                                        chosen = if (it) chosen + body else chosen - body
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PartyPlanet(body, Modifier.size(42.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        if (family == Family.COMET) body.designation
                                        else body.title,
                                        color = cream,
                                    )
                                    Text(cadence(body), color = soft, fontSize = 12.sp)
                                    Text(body.tiltLabel, color = soft, fontSize = 12.sp)
                                }
                                Checkbox(body in chosen, null)
                            }
                        }
                }
                Text(
                    "Horizons estimates · Dwarfs 1601–2499. Halley and Swift–Tuttle 1900–2150. Other comets 1960–2100. Mean estimates beyond these years.",
                    color = soft,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
                TextButton(onClick = { chosen = Planet.defaults }) { Text("Planets only") }
                if (chosen.isEmpty()) Text("Select at least one body.", color = peach)
            }
        },
        confirmButton = {
            Button(onClick = { apply(chosen) }, enabled = chosen.isNotEmpty()) {
                Text("Apply (${chosen.size})")
            }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } },
    )
}

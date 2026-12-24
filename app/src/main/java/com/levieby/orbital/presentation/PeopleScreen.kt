package com.levieby.orbital.presentation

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.levieby.orbital.domain.*
import java.time.*

internal fun LazyListScope.peopleScreen(
    state: Dashboard,
    content: Content.People,
    viewOrbits: (String) -> Unit,
    edit: (Event) -> Unit,
    remove: (Event) -> Unit,
) {
    val sorted = state.sorted
    val now = state.now
    item {
        Text(
            "Your constellation",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        val birthdays = sorted.count { it.kind == EventKind.BIRTHDAY }
        val anniversaries = sorted.size - birthdays
        val birthdayLabel = if (birthdays == 1) "birthday" else "birthdays"
        val anniversaryLabel = if (anniversaries == 1) "anniversary" else "anniversaries"
        Text(
            "$birthdays $birthdayLabel  |  $anniversaries $anniversaryLabel",
            color = soft,
            fontSize = 13.sp,
        )
    }
    if (sorted.isEmpty())
        item { Empty("Add your friends, family, and favourite moments in history.") }
    items(sorted, key = { it.id }) { event ->
        val active = event.reminders.intersect(state.enabled)
        val next = content.next.getValue(event.id)
        Card(
            colors = CardDefaults.cardColors(containerColor = card),
            shape = RoundedCornerShape(22.dp),
        ) {
            Column(Modifier.padding(14.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        Modifier.size(48.dp)
                            .background(personColor(event).copy(alpha = .20f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            event.name.take(1).uppercase(),
                            color = personColor(event),
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            event.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = cream,
                        )
                        Text(
                            "${event.kind.title}  |  ${event.date}",
                            color = soft,
                            fontSize = 12.sp,
                        )
                        Text(
                            if (event.reminders.isEmpty()) "Reminders off"
                            else if (active.isEmpty()) "Reminders paused"
                            else if (active.size == 1) "Reminders for ${active.single().title}"
                            else "Reminders for ${active.size} bodies",
                            color = aqua,
                            fontSize = 12.sp,
                        )
                    }
                    PartyPlanet(next.planet, Modifier.size(58.dp), event.kind == EventKind.BIRTHDAY)
                }
                Spacer(Modifier.height(7.dp))
                Text(
                    "Next: ${next.planet.title} in ${countdown(now,next.instant)}" +
                        (if (next.planet.small || next.basis == Basis.MEAN) precisionNote(next)
                        else ""),
                    color = peach,
                    fontSize = 13.sp,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { viewOrbits(event.id) }) { Text("View orbits") }
                    TextButton(onClick = { edit(event) }) { Text("Edit") }
                    TextButton(onClick = { remove(event) }) { Text("Delete") }
                }
            }
        }
    }
}

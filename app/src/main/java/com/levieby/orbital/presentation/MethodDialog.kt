package com.levieby.orbital.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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

@Composable
internal fun MethodDialog(
    method: MethodLabel,
    choices: List<Choice>,
    dismiss: () -> Unit,
    select: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Celebration dates", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    "Applies to all selected bodies and their reminders immediately.",
                    color = soft,
                )
                val example = choices.first().example
                val event = example?.event
                val number = example?.number
                if (event != null) {
                    Text(
                        "${event.name}  /  Earth #$number",
                        color = lavender,
                        fontWeight = FontWeight.Bold,
                    )
                }
                choices.forEach { (option, result) ->
                    val active = option == method
                    Column(
                        Modifier.fillMaxWidth()
                            .background(
                                if (active) Color(0xFF44365F) else night,
                                RoundedCornerShape(18.dp),
                            )
                            .clickable { select(option.id) }
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = active, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Text(option.title, fontWeight = FontWeight.Bold, color = cream)
                        }
                        Text(option.description, fontSize = 13.sp, lineHeight = 18.sp, color = soft)
                        if (event != null && result != null) {
                            val a = result
                            val local = a.instant.atZone(event.zone)
                            Text(
                                local.format(displayDate),
                                color = peach,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                local.format(displayTime) +
                                    if (!a.aligned && !a.usesEphemeris) " (mean estimate)" else "",
                                color = cream,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
                Text(
                    "Calendar dates are a convention. Space always shows JPL positions. Missing times assume midnight. Future clocks are uncertain. Other screens use phone time.",
                    color = soft,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
            }
        },
        confirmButton = { TextButton(onClick = dismiss) { Text("Done") } },
    )
}

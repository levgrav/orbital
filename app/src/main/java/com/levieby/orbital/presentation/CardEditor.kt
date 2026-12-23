package com.levieby.orbital.presentation

import android.graphics.Bitmap
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.levieby.orbital.domain.*
import kotlinx.coroutines.*

@Composable
internal fun ShareCardButton(onClick: () -> Unit) {
    FilledTonalButton(
        onClick,
        contentPadding = PaddingValues(horizontal = 15.dp, vertical = 5.dp),
    ) {
        Text("\u2726  Share Card", color = peach, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
internal fun CardEditor(draft: CardDraft, update: (CardDraft?) -> Unit) {
    val content = draft.content
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exporting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    // Never enable sharing a stale frame after an edit.
    var bitmap by remember(content) { mutableStateOf<Bitmap?>(null) }
    var problem by remember(content) { mutableStateOf<String?>(null) }
    LaunchedEffect(content) {
        delay(120)
        try {
            bitmap = withContext(Dispatchers.Default) { CardArtwork(content).draw() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IllegalArgumentException) {
            problem = "Shorten the text or select fewer celebrations to fit this card."
        } catch (_: Exception) {
            problem = "Could not draw this card. Edit the text to retry."
        }
    }
    val ready = bitmap
    val filled = content.entries.all { it.name.isNotBlank() }
    Dialog(
        onDismissRequest = { if (!exporting) update(null) },
        properties =
            DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(Modifier.fillMaxSize(), color = night) {
            Column(
                Modifier.safeDrawingPadding().imePadding().fillMaxSize().padding(horizontal = 18.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { update(null) }, enabled = !exporting) {
                        Text("Close", color = soft)
                    }
                    Text(
                        "Share Card",
                        Modifier.weight(1f),
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    Button(
                        enabled = filled && ready != null && !exporting,
                        onClick = {
                            if (ready != null) {
                                val link = draft.shareText
                                exporting = true
                                error = null
                                scope.launch {
                                    try {
                                        sharePng(context, ready, link)
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (_: Exception) {
                                        error = "Could not open the share sheet. Please try again."
                                    } finally {
                                        exporting = false
                                    }
                                }
                            }
                        },
                    ) {
                        Text(if (exporting) "Saving…" else "Share", fontWeight = FontWeight.Bold)
                    }
                }
                (error ?: problem ?: if (!filled) "Add a name for each celebration." else null)
                    ?.let { Text(it, color = peach, fontSize = 14.sp) }
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val frame = CardGeometry(content.entries.size)
                    Box(
                        Modifier.widthIn(max = 330.dp)
                            .fillMaxWidth(.87f)
                            .aspectRatio(
                                frame.width.toFloat() /
                                    frame.height.coerceAtMost(CardGeometry.MAX_HEIGHT)
                            )
                            .clip(RoundedCornerShape(18.dp))
                            .background(card),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (ready != null)
                            Image(
                                ready.asImageBitmap(),
                                content.description,
                                Modifier.fillMaxSize(),
                            )
                        else if (problem == null) CircularProgressIndicator()
                        else Text("Preview unavailable", color = soft)
                    }
                    if (draft.choices.size > 1) {
                        Column(
                            Modifier.fillMaxWidth()
                                .background(card, RoundedCornerShape(18.dp))
                                .padding(13.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Celebrating the same day",
                                    Modifier.weight(1f),
                                    color = lavender,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (content.joint)
                                    TextButton(
                                        onClick = { update(draft.copy(extras = emptySet())) }
                                    ) {
                                        Text("Just one")
                                    }
                            }
                            draft.choices.drop(1).forEachIndexed { i, entry ->
                                val index = i + 1
                                val selected = index in draft.extras
                                Row(
                                    Modifier.fillMaxWidth()
                                        .toggleable(selected, role = Role.Checkbox) {
                                            update(draft.toggle(index))
                                        }
                                        .padding(vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    PartyPlanet(entry.planet, Modifier.size(42.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            entry.name.ifBlank { "Add a name" },
                                            color = cream,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(entry.label, color = soft, fontSize = 13.sp)
                                    }
                                    Checkbox(selected, null)
                                }
                            }
                        }
                    }
                    draft.choices.forEachIndexed { index, entry ->
                        if (index == 0 || index in draft.extras) {
                            OutlinedTextField(
                                entry.name,
                                { update(draft.rename(index, it)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Name · " + entry.label) },
                                isError = entry.name.isBlank(),
                                shape = RoundedCornerShape(16.dp),
                            )
                        }
                    }
                    OutlinedTextField(
                        draft.message,
                        { update(draft.copy(message = it)) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Message on the card") },
                        minLines = 2,
                        maxLines = 5,
                        shape = RoundedCornerShape(16.dp),
                    )
                    Row(
                        Modifier.fillMaxWidth().toggleable(draft.includeLink, role = Role.Switch) {
                            update(draft.copy(includeLink = it))
                        },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Include Orbital download link",
                            Modifier.weight(1f),
                            fontWeight = FontWeight.Medium,
                        )
                        Switch(draft.includeLink, null)
                    }
                    Text(
                        draft.shareText?.let { "Text sent with your PNG\n$it" }
                            ?: "Only the pictured PNG will be shared.",
                        color = if (draft.includeLink) aqua else soft,
                        fontSize = 13.sp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        "Edits apply only to this card. Choose an app and recipient after tapping Share.",
                        color = soft,
                        fontSize = 13.sp,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 28.dp),
                    )
                }
            }
        }
    }
}

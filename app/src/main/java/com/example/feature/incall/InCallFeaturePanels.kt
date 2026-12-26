package com.example.feature.incall

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.util.Locale

fun formatElapsed(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return String.format(Locale.US, "%02d:%02d", m, s)
}

@Composable
fun CallDetailsModal(
    callerName: String,
    phoneNumber: String,
    statusLabel: String,
    elapsedSeconds: Int,
    isSpeakerOn: Boolean,
    isMuted: Boolean,
    recordings: List<SavedRecording>,
    playingPath: String?,
    onTogglePlay: (File) -> Unit,
    onDeleteRecording: (File) -> Unit,
    onDismiss: () -> Unit
) {
    GlassCallModalBackdrop(onDismiss = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Call Details",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF0A0A0D)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color(0xFF222228))
                }
            }

            DetailInfoRow("Caller", callerName)
            DetailInfoRow("Number", phoneNumber.ifBlank { "Private / Demo" })
            DetailInfoRow("Status", "$statusLabel · ${formatElapsed(elapsedSeconds)}")
            DetailInfoRow("Audio Route", if (isSpeakerOn) "Speakerphone" else "Earpiece / Default")
            DetailInfoRow("Microphone", if (isMuted) "Muted" else "Live")

            HorizontalDivider(color = Color.Black.copy(alpha = 0.12f))

            Text(
                text = "Saved Recordings (${recordings.size})",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF333640)
            )

            if (recordings.isEmpty()) {
                Text(
                    text = "No saved audio clips.",
                    fontSize = 13.sp,
                    color = Color(0xFF5D606B)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 180.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(recordings, key = { it.file.absolutePath }) { rec ->
                        val isPlaying = playingPath == rec.file.absolutePath
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFFB5BAC4).copy(alpha = 0.45f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onTogglePlay(rec.file) },
                                modifier = Modifier.testTag("play_recording_${rec.name}")
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Stop playback" else "Play recording",
                                    tint = Color(0xFF0A84FF)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rec.name,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF0A0A0D),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${(rec.sizeBytes / 1024).coerceAtLeast(1)} KB · .m4a",
                                    fontSize = 11.sp,
                                    color = Color(0xFF4C505A)
                                )
                            }
                            IconButton(onClick = { onDeleteRecording(rec.file) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete recording",
                                    tint = Color(0xFFE54237)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LiveTranslationModal(
    selectedLanguage: TranslationLanguage,
    entries: List<TranslationEntry>,
    onSelectLanguage: (TranslationLanguage) -> Unit,
    onTranslateText: (String) -> Unit,
    onSpeakText: (String, TranslationLanguage) -> Unit,
    onVoiceInputClick: () -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember { mutableStateOf("") }

    GlassCallModalBackdrop(onDismiss = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Live Translation",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF0A0A0D)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color(0xFF222228))
                }
            }

            // Target language chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TranslationLanguage.entries.forEach { lang ->
                    val selected = lang == selectedLanguage
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(if (selected) Color(0xFF0A84FF) else Color(0xFFB5BAC4).copy(alpha = 0.55f))
                            .clickable { onSelectLanguage(lang) }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = lang.displayName,
                            fontSize = 12.sp,
                            color = if (selected) Color.White else Color(0xFF14151A),
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }

            // Transcript history
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 90.dp, max = 180.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.55f))
                    .padding(10.dp)
            ) {
                if (entries.isEmpty()) {
                    Text(
                        text = "Speak or tap a phrase below to translate and read aloud.",
                        fontSize = 13.sp,
                        color = Color(0xFF5A5D68),
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(entries, key = { it.id }) { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.original, fontSize = 12.sp, color = Color(0xFF545864))
                                    Text(
                                        item.translated,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF0A0A0D)
                                    )
                                }
                                IconButton(
                                    onClick = { onSpeakText(item.translated, item.targetLang) }
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = "Speak translation",
                                        tint = Color(0xFF0A84FF)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick phrase chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OnDevicePhraseTranslator.quickPhrases.forEach { phrase ->
                    Box(
                        modifier = Modifier
                            .height(32.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFB5BAC4).copy(alpha = 0.45f))
                            .clickable { onTranslateText(phrase) }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(phrase, fontSize = 12.sp, color = Color(0xFF14151A))
                    }
                }
            }

            // Input bar with Mic + Send
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White.copy(alpha = 0.78f))
                    .padding(start = 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (draft.isEmpty()) {
                        Text("Type phrase to translate...", fontSize = 14.sp, color = Color(0xFF6B6F7A))
                    }
                    BasicTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 14.sp, color = Color(0xFF0A0A0D)),
                        cursorBrush = SolidColor(Color(0xFF0A84FF)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("live_translation_input")
                    )
                }
                IconButton(onClick = onVoiceInputClick) {
                    Icon(Icons.Rounded.Mic, contentDescription = "Speak phrase", tint = Color(0xFF0A84FF))
                }
                IconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onTranslateText(draft)
                            draft = ""
                        }
                    }
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Translate", tint = Color(0xFF0A84FF))
                }
            }
        }
    }
}

@Composable
fun HoldAssistBanner(
    elapsedSeconds: Int,
    agentAlertTriggered: Boolean,
    onTriggerAlert: () -> Unit,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (agentAlertTriggered) Color(0xFF2DC653).copy(alpha = 0.90f)
                else Color.White.copy(alpha = 0.16f)
            )
            .border(
                BorderStroke(
                    1.dp,
                    if (agentAlertTriggered) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.28f)
                ),
                RoundedCornerShape(20.dp)
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (agentAlertTriggered) Icons.Rounded.NotificationsActive else Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = if (agentAlertTriggered) "Representative ready!" else "Hold Assist · ${formatElapsed(elapsedSeconds)}",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (agentAlertTriggered) "Alert chime played · Tap Stop to return" else "Waiting quietly for agent...",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 11.sp
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!agentAlertTriggered) {
                Text(
                    text = "Alert",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.22f))
                        .clickable(onClick = onTriggerAlert)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = "Stop",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.24f))
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun DetailInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 14.sp, color = Color(0xFF565965))
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF0A0A0D),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun GlassCallModalBackdrop(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.24f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        val shape = RoundedCornerShape(32.dp)
        Box(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xF2EAECEF), Color(0xEAE2E6EC))
                    )
                )
                .border(BorderStroke(1.2.dp, Color.White.copy(alpha = 0.78f)), shape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(20.dp)
        ) {
            content()
        }
    }
}

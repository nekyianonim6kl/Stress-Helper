package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.MoodEntryEntity
import com.example.data.model.MoodType
import com.example.data.model.RecommendationAction
import com.example.data.model.UserPreferences
import com.example.i18n.UiStrings
import com.example.ui.RecommendationUiState
import com.example.ui.theme.LightTurquoiseSoft
import com.example.ui.theme.PastelYellowSoft
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.VeryLightLavender
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoodTrackerScreen(
    strings: UiStrings,
    prefs: UserPreferences,
    entries: List<MoodEntryEntity>,
    smartRec: RecommendationUiState,
    onSaveMood: (MoodType, String) -> Unit,
    onTalkWithMood: (String) -> Unit,
    onRefreshRecommendation: () -> Unit,
    onRecommendationAction: (RecommendationAction) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedMood by remember { mutableStateOf<MoodType?>(null) }
    var note by remember { mutableStateOf("") }
    var rangeTab by remember { mutableStateOf(0) } // 0=Today, 1=Week, 2=Month

    val now = System.currentTimeMillis()
    val filteredEntries = remember(entries, rangeTab) {
        val cutoffDays = when (rangeTab) {
            0 -> 1L
            1 -> 7L
            else -> 30L
        }
        val cutoffMillis = now - cutoffDays * 24L * 60L * 60L * 1000L
        if (rangeTab == 0) {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            entries.filter { it.dayKey == today }
        } else {
            entries.filter { it.createdMillis >= cutoffMillis }
        }
    }

    val positiveDaysCount = remember(entries) {
        entries.filter { MoodType.fromName(it.moodKey).isPositive }
            .map { it.dayKey }
            .distinct()
            .size
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(strings.moodDiaryTitle, style = MaterialTheme.typography.headlineMedium)
            }

            // 8-Mood Selection Card
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = if (prefs.darkTheme) MaterialTheme.colorScheme.surface else SkyBlueSoft
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(strings.howAreYouToday, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MoodType.entries.forEach { mood ->
                                val isSel = selectedMood == mood
                                val scale by animateFloatAsState(
                                    targetValue = if (isSel) 1.06f else 1f,
                                    animationSpec = spring(),
                                    label = "mood_scale"
                                )
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    tonalElevation = 1.dp,
                                    modifier = Modifier
                                        .scale(scale)
                                        .clickable { selectedMood = mood }
                                        .testTag("mood_option_${mood.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(mood.emoji, fontSize = 18.sp)
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = strings.moodLabels[mood] ?: mood.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(visible = selectedMood != null) {
                            Column(modifier = Modifier.padding(top = 14.dp)) {
                                Text(strings.moodQuestion, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = note,
                                    onValueChange = { note = it },
                                    placeholder = { Text(strings.moodNoteHint) },
                                    shape = RoundedCornerShape(16.dp),
                                    maxLines = 3,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("mood_note_input")
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = {
                                            selectedMood?.let { m ->
                                                onSaveMood(m, note)
                                                selectedMood = null
                                                note = ""
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("save_mood_button")
                                    ) {
                                        Text(strings.saveMoodBtn)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val m = selectedMood ?: MoodType.OKAY
                                            val label = strings.moodLabels[m] ?: m.name
                                            val msg = if (note.isBlank()) label else "$label: $note"
                                            onSaveMood(m, note)
                                            selectedMood = null
                                            note = ""
                                            onTalkWithMood(msg)
                                        },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text(strings.talkToAi)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Smart AI Recommendation Card
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = if (prefs.darkTheme) MaterialTheme.colorScheme.surface else VeryLightLavender
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                Spacer(Modifier.width(8.dp))
                                Text(strings.smartRecommendationTitle, style = MaterialTheme.typography.titleMedium)
                            }
                            IconButton(onClick = onRefreshRecommendation) {
                                Icon(Icons.Filled.Refresh, contentDescription = strings.refreshAiBtn)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        when (smartRec) {
                            RecommendationUiState.Idle -> {
                                OutlinedButton(onClick = onRefreshRecommendation) {
                                    Text(strings.smartRecommendationTitle)
                                }
                            }
                            RecommendationUiState.Loading -> {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            }
                            is RecommendationUiState.Error -> {
                                Text(smartRec.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                            }
                            is RecommendationUiState.Success -> {
                                Text(smartRec.recommendation.title, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(4.dp))
                                Text(smartRec.recommendation.description, style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.height(10.dp))
                                Button(onClick = { onRecommendationAction(smartRec.recommendation.actionType) }) {
                                    Text(strings.startBtn)
                                }
                            }
                        }
                    }
                }
            }

            // Mood Calendar & Trend Overview
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = if (prefs.darkTheme) MaterialTheme.colorScheme.surface else LightTurquoiseSoft
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${strings.goodDaysLabel}: $positiveDaysCount", style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(strings.todayLabel, strings.weekLabel, strings.monthLabel).forEachIndexed { idx, label ->
                                FilterChip(
                                    selected = rangeTab == idx,
                                    onClick = { rangeTab = idx },
                                    label = { Text(label) }
                                )
                            }
                        }

                        if (filteredEntries.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            val points = filteredEntries.take(12).reversed().map {
                                MoodType.fromName(it.moodKey).score.toFloat()
                            }
                            val lineColor = MaterialTheme.colorScheme.primary
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(86.dp)
                            ) {
                                if (points.size == 1) {
                                    drawCircle(lineColor, 8.dp.toPx(), Offset(size.width / 2f, size.height / 2f))
                                } else {
                                    val path = Path()
                                    points.forEachIndexed { i, score ->
                                        val x = (i.toFloat() / (points.size - 1)) * (size.width - 24f) + 12f
                                        val y = size.height - ((score - 1f) / 4f) * (size.height - 24f) - 12f
                                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                        drawCircle(lineColor, 5.dp.toPx(), Offset(x, y))
                                    }
                                    drawPath(path, lineColor, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                                }
                            }
                        }
                    }
                }
            }

            // Recent entries list (non-judgmental)
            items(filteredEntries, key = { it.id }) { entry ->
                val mood = MoodType.fromName(entry.moodKey)
                val timeStr = remember(entry.createdMillis) {
                    SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(entry.createdMillis))
                }
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (prefs.darkTheme) MaterialTheme.colorScheme.surface else PastelYellowSoft.copy(alpha = 0.65f),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(mood.emoji, fontSize = 26.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.moodLabels[mood] ?: mood.name, style = MaterialTheme.typography.titleMedium)
                            if (entry.note.isNotBlank()) {
                                Text(entry.note, style = MaterialTheme.typography.bodyMedium)
                            }
                            Text(timeStr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

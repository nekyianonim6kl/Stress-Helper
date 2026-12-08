package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FaceRetouchingNatural
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.MoodEntryEntity
import com.example.data.model.BotExpression
import com.example.data.model.BotPersona
import com.example.data.model.MoodType
import com.example.data.model.UserPreferences
import com.example.i18n.UiStrings
import com.example.ui.DailyMotivationState
import com.example.ui.components.FeelBetterBotCharacter
import com.example.ui.theme.GentleSupportAccent
import com.example.ui.theme.LightTurquoiseSoft
import com.example.ui.theme.PastelYellowSoft
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.VeryLightLavender
import java.util.Calendar

@Composable
fun HomeScreen(
    strings: UiStrings,
    prefs: UserPreferences,
    botExpression: BotExpression,
    dailyMotivation: DailyMotivationState,
    recentMoods: List<MoodEntryEntity>,
    onSelectPersona: (BotPersona) -> Unit,
    onBotTap: () -> Unit,
    onTalkToAi: () -> Unit,
    onOpenFaceScan: () -> Unit,
    onQuickMood: (MoodType) -> Unit,
    onOpenMoodDiary: () -> Unit,
    onOpenRelax: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenHelpNow: () -> Unit,
    onRefreshMotivation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val baseGreeting = when {
        hour < 12 -> strings.greetingMorning
        hour < 18 -> strings.greetingAfternoon
        else -> strings.greetingEvening
    }
    val greeting = if (prefs.nickname.isNotBlank()) "$baseGreeting, ${prefs.nickname}" else baseGreeting

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
                    )
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top bar: Logo + Greeting + Profile Icon
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = strings.appTitle,
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = strings.appTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = greeting,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenProfile,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_profile_button")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = strings.navProfile,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Center Hero Card with Animated Boy/Girl FeelBetter AI Companion
            item {
                ElevatedCard(
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                    ),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_calm_sky),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alpha = if (prefs.darkTheme) 0.16f else 0.28f,
                            modifier = Modifier
                                .matchParentSize()
                                .clip(MaterialTheme.shapes.extraLarge)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Boy / Girl AI companion switcher
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = prefs.botPersona == BotPersona.BOY,
                                    onClick = { onSelectPersona(BotPersona.BOY) },
                                    label = { Text(strings.boyBotName) },
                                    modifier = Modifier.testTag("persona_boy_chip")
                                )
                                FilterChip(
                                    selected = prefs.botPersona == BotPersona.GIRL,
                                    onClick = { onSelectPersona(BotPersona.GIRL) },
                                    label = { Text(strings.girlBotName) },
                                    modifier = Modifier.testTag("persona_girl_chip")
                                )
                            }

                            Spacer(Modifier.height(6.dp))

                            FeelBetterBotCharacter(
                                persona = prefs.botPersona,
                                expression = botExpression,
                                size = 164.dp,
                                onTap = onBotTap,
                                modifier = Modifier.testTag("home_bot_character")
                            )

                            Text(
                                text = strings.howAreYouToday,
                                style = MaterialTheme.typography.headlineSmall,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = strings.philosophyTagline,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(16.dp))

                            Button(
                                onClick = onTalkToAi,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("home_talk_to_ai_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(strings.talkToAi, style = MaterialTheme.typography.labelLarge)
                            }

                            Spacer(Modifier.height(10.dp))

                            OutlinedButton(
                                onClick = onOpenFaceScan,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("home_face_scan_button")
                            ) {
                                Icon(Icons.Filled.FaceRetouchingNatural, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(strings.faceAnalysisBtn)
                            }
                        }
                    }
                }
            }

            // Quick Mood Strip
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = if (prefs.darkTheme) MaterialTheme.colorScheme.surface else SkyBlueSoft
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.moodCardTitle,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = strings.moodDiaryTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clickable { onOpenMoodDiary() }
                                    .padding(4.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(MoodType.entries) { mood ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 1.dp,
                                    modifier = Modifier
                                        .clickable { onQuickMood(mood) }
                                        .testTag("quick_mood_${mood.name.lowercase()}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(mood.emoji, fontSize = 22.sp)
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = strings.moodLabels[mood] ?: mood.name,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                        }
                        recentMoods.firstOrNull()?.let { latest ->
                            Spacer(Modifier.height(10.dp))
                            val m = MoodType.fromName(latest.moodKey)
                            Text(
                                text = "${strings.todayLabel}: ${m.emoji} ${strings.moodLabels[m] ?: m.name}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Daily Motivation Card (Powered by Gemini)
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = if (prefs.darkTheme) MaterialTheme.colorScheme.surface else PastelYellowSoft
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
                                Image(
                                    painter = painterResource(id = R.drawable.img_motivation_spark),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = strings.motivationTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(onClick = onRefreshMotivation) {
                                Icon(Icons.Filled.Refresh, contentDescription = strings.refreshAiBtn)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        when (dailyMotivation) {
                            DailyMotivationState.Loading -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Text(strings.fallbackThoughts.first(), style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            is DailyMotivationState.Error -> {
                                Text(
                                    text = dailyMotivation.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            is DailyMotivationState.Success -> {
                                val c = dailyMotivation.content
                                Text(c.morningGreeting, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(4.dp))
                                Text("“${c.positiveThought}”", style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("🎯 ${c.dailyGoal}", style = MaterialTheme.typography.bodyMedium)
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            "🌱 ${c.achievementReminder}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Access Row: Anti-Stress Center & Mood Diary
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = if (prefs.darkTheme) MaterialTheme.colorScheme.surface else LightTurquoiseSoft
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenRelax() }
                            .testTag("home_relax_card")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Image(
                                painter = painterResource(id = R.drawable.img_relax_ambient),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(74.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Spa, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.antiStressTitle, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }

                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = if (prefs.darkTheme) MaterialTheme.colorScheme.surface else VeryLightLavender
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenMoodDiary() }
                            .testTag("home_mood_diary_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(14.dp)
                                .height(114.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SelfImprovement,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(34.dp)
                            )
                            Column {
                                Text(strings.moodDiaryTitle, style = MaterialTheme.typography.titleMedium)
                                val positiveCount = recentMoods.count { MoodType.fromName(it.moodKey).isPositive }
                                Text(
                                    text = "${strings.goodDaysLabel}: $positiveCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Emergency Support Button ("I need help now")
            item {
                OutlinedButton(
                    onClick = onOpenHelpNow,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GentleSupportAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("home_help_now_button")
                ) {
                    Icon(Icons.Filled.Favorite, contentDescription = null, tint = GentleSupportAccent)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.helpNowBtn, style = MaterialTheme.typography.labelLarge)
                }
            }

            item { Spacer(Modifier.height(10.dp)) }
        }
    }
}

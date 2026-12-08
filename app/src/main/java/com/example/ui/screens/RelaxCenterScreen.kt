package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AmbientSoundType
import com.example.data.model.UserPreferences
import com.example.i18n.UiStrings
import com.example.ui.theme.LightTurquoise
import com.example.ui.theme.LightTurquoiseSoft
import com.example.ui.theme.PastelYellowSoft
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.VeryLightLavender
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RelaxCenterScreen(
    strings: UiStrings,
    prefs: UserPreferences,
    activeSound: AmbientSoundType?,
    soundVolume: Float,
    positiveThought: String,
    onToggleSound: (AmbientSoundType) -> Unit,
    onStartSound: (AmbientSoundType) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onMeditationCompleted: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    // Breathing state: 0=Inhale(4s), 1=Hold(3s), 2=Exhale(5s)
    var breathingActive by remember { mutableStateOf(false) }
    var breathPhase by remember { mutableIntStateOf(0) }
    var breathSecondsLeft by remember { mutableIntStateOf(4) }

    LaunchedEffect(breathingActive) {
        if (!breathingActive) {
            breathPhase = 0
            breathSecondsLeft = 4
            return@LaunchedEffect
        }
        val durations = listOf(4, 3, 5)
        while (breathingActive) {
            val dur = durations[breathPhase]
            for (s in dur downTo 1) {
                if (!breathingActive) break
                breathSecondsLeft = s
                delay(1000L)
            }
            if (breathingActive) {
                breathPhase = (breathPhase + 1) % 3
            }
        }
    }

    val breathScale by animateFloatAsState(
        targetValue = when {
            !breathingActive -> 0.65f
            breathPhase == 0 -> 1.0f
            breathPhase == 1 -> 1.0f
            else -> 0.56f
        },
        animationSpec = tween(
            durationMillis = when (breathPhase) {
                0 -> 3800
                1 -> 400
                else -> 4800
            },
            easing = FastOutSlowInEasing
        ),
        label = "breath_circle_scale"
    )

    // Mini-meditation / Stress break timer
    var timerTotalSec by remember { mutableIntStateOf(0) }
    var timerSecLeft by remember { mutableIntStateOf(0) }
    var timerRunning by remember { mutableStateOf(false) }
    var isStressBreakMode by remember { mutableStateOf(false) }

    LaunchedEffect(timerRunning) {
        while (timerRunning && timerSecLeft > 0) {
            delay(1000L)
            timerSecLeft -= 1
        }
        if (timerRunning && timerSecLeft == 0 && timerTotalSec > 0) {
            timerRunning = false
            onMeditationCompleted((timerTotalSec / 60).coerceAtLeast(1))
        }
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
                Text(strings.antiStressTitle, style = MaterialTheme.typography.headlineMedium)
            }

            // Stress Break 60s Banner
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = if (prefs.darkTheme) MaterialTheme.colorScheme.surface else VeryLightLavender
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_relax_ambient),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(18.dp))
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.stressBreakTitle, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(strings.stressBreakDesc, style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    isStressBreakMode = true
                                    breathingActive = true
                                    timerTotalSec = 60
                                    timerSecLeft = 60
                                    timerRunning = true
                                    if (activeSound == null) onStartSound(AmbientSoundType.OCEAN)
                                },
                                modifier = Modifier.testTag("stress_break_button")
                            ) {
                                Icon(Icons.Filled.Spa, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.startBtn)
                            }
                        }
                    }
                }
            }

            // Guided Breathing Circle
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = if (prefs.darkTheme) MaterialTheme.colorScheme.surface else SkyBlueSoft
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Air, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.breathingTitle, style = MaterialTheme.typography.titleLarge)
                        }
                        Spacer(Modifier.height(18.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(190.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val r = (size.minDimension / 2f) * breathScale
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            LightTurquoise.copy(alpha = 0.72f),
                                            SkyBlue.copy(alpha = 0.45f)
                                        )
                                    ),
                                    radius = r
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                val phaseLabel = when (breathPhase) {
                                    0 -> strings.inhale
                                    1 -> strings.hold
                                    else -> strings.exhale
                                }
                                Text(
                                    text = phaseLabel,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                if (breathingActive) {
                                    Text(
                                        text = "${breathSecondsLeft}s",
                                        style = MaterialTheme.typography.headlineSmall
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { breathingActive = !breathingActive },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("breathing_toggle_button")
                        ) {
                            Icon(if (breathingActive) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (breathingActive) strings.pauseBtn else strings.startBtn)
                        }
                    }
                }
            }

            // Procedural Relaxing Soundscapes
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = if (prefs.darkTheme) MaterialTheme.colorScheme.surface else LightTurquoiseSoft
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.soundsTitle, style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AmbientSoundType.entries.forEach { sound ->
                                val playing = activeSound == sound
                                FilterChip(
                                    selected = playing,
                                    onClick = { onToggleSound(sound) },
                                    label = { Text(strings.soundLabels[sound] ?: sound.name) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    modifier = Modifier.testTag("sound_chip_${sound.id}")
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Slider(
                            value = soundVolume,
                            onValueChange = onVolumeChange,
                            valueRange = 0f..1f
                        )
                    }
                }
            }

            // Mini-Meditations (1, 3, 5, 10 min)
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.SelfImprovement, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.miniMeditationsTitle, style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(1, 3, 5, 10).forEach { mins ->
                                val selected = timerTotalSec == mins * 60 && timerSecLeft > 0
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            isStressBreakMode = false
                                            timerTotalSec = mins * 60
                                            timerSecLeft = mins * 60
                                            timerRunning = true
                                        }
                                        .testTag("meditation_${mins}m_btn")
                                ) {
                                    Text(
                                        text = "${mins}m",
                                        style = MaterialTheme.typography.titleMedium,
                                        textAlign = TextAlign.Center,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(vertical = 12.dp)
                                    )
                                }
                            }
                        }
                        if (timerTotalSec > 0) {
                            Spacer(Modifier.height(12.dp))
                            val m = timerSecLeft / 60
                            val s = timerSecLeft % 60
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = String.format("%02d:%02d", m, s),
                                    style = MaterialTheme.typography.headlineMedium
                                )
                                OutlinedButton(onClick = { timerRunning = !timerRunning }) {
                                    Text(if (timerRunning) strings.pauseBtn else strings.startBtn)
                                }
                            }
                        }
                    }
                }
            }

            // Positive Thought of the Day
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = if (prefs.darkTheme) MaterialTheme.colorScheme.surface else PastelYellowSoft
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(strings.positiveThoughtTitle, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text("“$positiveThought”", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}

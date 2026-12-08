package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.speech.tts.Voice
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.AppLanguage
import com.example.data.model.BotPersona
import com.example.data.model.UserPreferences
import com.example.i18n.UiStrings
import com.example.ui.theme.GentleSupportAccent

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    strings: UiStrings,
    prefs: UserPreferences,
    availableVoices: List<Voice>,
    cloudUserEmail: String?,
    authBusy: Boolean,
    authError: String?,
    onNicknameChange: (String) -> Unit,
    onSelectPersona: (BotPersona) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onVoiceRateChange: (Float) -> Unit,
    onVoiceProfileChange: (String) -> Unit,
    onDarkThemeChange: (Boolean) -> Unit,
    onCameraEnabledChange: (Boolean) -> Unit,
    onMicEnabledChange: (Boolean) -> Unit,
    onSaveHistoryChange: (Boolean) -> Unit,
    onNotificationsChange: (Boolean, Boolean, Boolean) -> Unit,
    onClearChat: () -> Unit,
    onDeleteAllData: () -> Unit,
    onSignInGoogle: (Activity) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var nicknameDraft by remember(prefs.nickname) { mutableStateOf(prefs.nickname) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    fun ensureNotifPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(strings.deleteAllDataBtn) },
            text = { Text(strings.deleteConfirmMsg) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteAllData()
                    }
                ) {
                    Text(strings.confirmBtn, color = GentleSupportAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(strings.cancelBtn)
                }
            }
        )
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(strings.profileTitle, style = MaterialTheme.typography.headlineMedium)
            }

            // Nickname + Bot Persona (For Boys / For Girls)
            item {
                Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = nicknameDraft,
                            onValueChange = {
                                nicknameDraft = it
                                onNicknameChange(it)
                            },
                            label = { Text(strings.nicknameLabel) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_nickname_input")
                        )

                        Text(strings.companionForLabel, style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = prefs.botPersona == BotPersona.BOY,
                                onClick = { onSelectPersona(BotPersona.BOY) },
                                label = { Text(strings.boyBotName) }
                            )
                            FilterChip(
                                selected = prefs.botPersona == BotPersona.GIRL,
                                onClick = { onSelectPersona(BotPersona.GIRL) },
                                label = { Text(strings.girlBotName) }
                            )
                        }
                    }
                }
            }

            // 8-Language Selector + Auto
            item {
                Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = prefs.languageSetting == "auto",
                                onClick = { onSelectLanguage("auto") },
                                label = { Text(strings.autoLanguage) }
                            )
                            AppLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = prefs.languageSetting == lang.code,
                                    onClick = { onSelectLanguage(lang.code) },
                                    label = { Text(lang.nativeName) }
                                )
                            }
                        }
                    }
                }
            }

            // Voice AI Settings (Voice Profile & Speech Rate)
            item {
                Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(strings.voiceSettingsTitle, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Text("${strings.speechRateLabel}: ${String.format("%.1fx", prefs.voiceRate)}", style = MaterialTheme.typography.bodyMedium)
                        Slider(
                            value = prefs.voiceRate,
                            onValueChange = onVoiceRateChange,
                            valueRange = 0.7f..1.5f
                        )
                        val matchingVoices = remember(availableVoices, prefs.activeLanguage) {
                            availableVoices.filter {
                                it.locale.language.equals(prefs.activeLanguage.code, ignoreCase = true)
                            }.take(4)
                        }
                        if (matchingVoices.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = prefs.voiceProfile == "default",
                                    onClick = { onVoiceProfileChange("default") },
                                    label = { Text("Auto") }
                                )
                                matchingVoices.forEachIndexed { idx, voice ->
                                    FilterChip(
                                        selected = prefs.voiceProfile == voice.name,
                                        onClick = { onVoiceProfileChange(voice.name) },
                                        label = { Text("Voice ${idx + 1}") }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Theme, Camera, Mic, Privacy Toggles
            item {
                Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SettingSwitchRow(strings.themeDarkLabel, prefs.darkTheme, onDarkThemeChange)
                        SettingSwitchRow(strings.cameraPermissionToggle, prefs.cameraEnabled, onCameraEnabledChange)
                        SettingSwitchRow(strings.micPermissionToggle, prefs.micEnabled, onMicEnabledChange)
                        SettingSwitchRow(strings.saveHistoryToggle, prefs.saveChatHistory, onSaveHistoryChange)
                    }
                }
            }

            // Friendly Notifications
            item {
                Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.notificationsTitle, style = MaterialTheme.typography.titleMedium)
                        SettingSwitchRow(strings.notifyMorning, prefs.notifyMorning) { enabled ->
                            if (enabled) ensureNotifPermission()
                            onNotificationsChange(enabled, prefs.notifyAfternoon, prefs.notifyEvening)
                        }
                        SettingSwitchRow(strings.notifyAfternoon, prefs.notifyAfternoon) { enabled ->
                            if (enabled) ensureNotifPermission()
                            onNotificationsChange(prefs.notifyMorning, enabled, prefs.notifyEvening)
                        }
                        SettingSwitchRow(strings.notifyEvening, prefs.notifyEvening) { enabled ->
                            if (enabled) ensureNotifPermission()
                            onNotificationsChange(prefs.notifyMorning, prefs.notifyAfternoon, enabled)
                        }
                    }
                }
            }

            // Optional Google Sign-In Cloud Sync
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(strings.cloudSyncTitle, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(strings.cloudSyncDesc, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(10.dp))
                        if (cloudUserEmail != null) {
                            Text("✓ $cloudUserEmail", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = onSignOut,
                                enabled = !authBusy
                            ) {
                                Text(strings.signOutBtn)
                            }
                        } else {
                            Button(
                                onClick = { (context as? Activity)?.let(onSignInGoogle) },
                                enabled = !authBusy,
                                modifier = Modifier.testTag("google_sync_button")
                            ) {
                                if (authBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text(strings.signInGoogleBtn)
                                }
                            }
                        }
                        authError?.let {
                            Spacer(Modifier.height(6.dp))
                            Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            // History & Data Deletion Controls
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onClearChat,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(strings.clearHistory)
                    }
                    Button(
                        onClick = { showDeleteDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = GentleSupportAccent),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("delete_all_data_button")
                    ) {
                        Text(strings.deleteAllDataBtn, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

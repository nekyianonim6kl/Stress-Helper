package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.BotExpression
import com.example.data.model.RecommendationAction
import com.example.i18n.stringsFor
import com.example.ui.screens.AiChatScreen
import com.example.ui.screens.EmergencyHelpScreen
import com.example.ui.screens.FaceMoodScanScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MoodTrackerScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RelaxCenterScreen
import com.example.ui.theme.FeelBetterTheme

object Routes {
    const val HOME = "home"
    const val CHAT = "chat"
    const val MOOD = "mood"
    const val RELAX = "relax"
    const val PROFILE = "profile"
    const val FACE_SCAN = "face_scan"
    const val EMERGENCY = "emergency"
}

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun FeelBetterApp(viewModel: MainViewModel) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val moodEntries by viewModel.moodEntries.collectAsStateWithLifecycle()
    val savedChat by viewModel.chatMessages.collectAsStateWithLifecycle()
    val transientChat by viewModel.transientChat.collectAsStateWithLifecycle()
    val chatState by viewModel.chatState.collectAsStateWithLifecycle()
    val crisisBanner by viewModel.crisisBannerVisible.collectAsStateWithLifecycle()
    val dailyMotivation by viewModel.dailyMotivation.collectAsStateWithLifecycle()
    val smartRec by viewModel.smartRec.collectAsStateWithLifecycle()
    val botExpression by viewModel.botExpression.collectAsStateWithLifecycle()
    val cloudUserEmail by viewModel.cloudUserEmail.collectAsStateWithLifecycle()
    val authBusy by viewModel.authBusy.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val facePromptLoading by viewModel.facePromptLoading.collectAsStateWithLifecycle()

    val activeSound by viewModel.soundEngine.activeSound.collectAsStateWithLifecycle()
    val soundVolume by viewModel.soundEngine.volume.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceManager.isSpeaking.collectAsStateWithLifecycle()
    val isListening by viewModel.voiceManager.isListening.collectAsStateWithLifecycle()
    val availableVoices by viewModel.voiceManager.availableVoices.collectAsStateWithLifecycle()

    val activeLang = prefs.activeLanguage
    val strings = stringsFor(activeLang)
    val messages = if (prefs.saveChatHistory) savedChat else transientChat

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME

    val tabs = listOf(
        NavTab(Routes.HOME, strings.navHome, Icons.Filled.Home, Icons.Outlined.Home),
        NavTab(Routes.CHAT, strings.navChat, Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat),
        NavTab(Routes.MOOD, strings.navMood, Icons.Filled.Mood, Icons.Outlined.Mood),
        NavTab(Routes.RELAX, strings.navRelax, Icons.Filled.Spa, Icons.Outlined.Spa),
        NavTab(Routes.PROFILE, strings.navProfile, Icons.Filled.Person, Icons.Outlined.Person)
    )

    val showMainNav = currentRoute in tabs.map { it.route }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val layoutDirection = if (activeLang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        FeelBetterTheme(darkTheme = prefs.darkTheme) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        if (showMainNav && !useRail) {
                            NavigationBar {
                                tabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label, maxLines = 1) },
                                        modifier = Modifier.testTag("nav_${tab.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (showMainNav && useRail) {
                            NavigationRail {
                                tabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label, maxLines = 1) },
                                        modifier = Modifier.testTag("rail_${tab.route}")
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = Routes.HOME,
                            modifier = Modifier.weight(1f)
                        ) {
                            composable(Routes.HOME) {
                                HomeScreen(
                                    strings = strings,
                                    prefs = prefs,
                                    botExpression = botExpression,
                                    dailyMotivation = dailyMotivation,
                                    recentMoods = moodEntries,
                                    onSelectPersona = viewModel::setBotPersona,
                                    onBotTap = {
                                        val next = when (botExpression) {
                                            BotExpression.CALM -> BotExpression.JOYFUL
                                            BotExpression.JOYFUL -> BotExpression.ATTENTIVE
                                            else -> BotExpression.CALM
                                        }
                                        viewModel.setBotExpression(next)
                                    },
                                    onTalkToAi = { navigateToTab(Routes.CHAT) },
                                    onOpenFaceScan = { navController.navigate(Routes.FACE_SCAN) },
                                    onQuickMood = { mood ->
                                        viewModel.logMood(mood, "")
                                        navigateToTab(Routes.MOOD)
                                    },
                                    onOpenMoodDiary = { navigateToTab(Routes.MOOD) },
                                    onOpenRelax = { navigateToTab(Routes.RELAX) },
                                    onOpenProfile = { navigateToTab(Routes.PROFILE) },
                                    onOpenHelpNow = { navController.navigate(Routes.EMERGENCY) },
                                    onRefreshMotivation = viewModel::refreshDailyMotivation
                                )
                            }

                            composable(Routes.CHAT) {
                                AiChatScreen(
                                    strings = strings,
                                    prefs = prefs,
                                    messages = messages,
                                    chatState = chatState,
                                    botExpression = botExpression,
                                    crisisBannerVisible = crisisBanner,
                                    isSpeaking = isSpeaking,
                                    isListening = isListening,
                                    onSendMessage = viewModel::sendMessage,
                                    onSpeakMessage = { text ->
                                        viewModel.voiceManager.speak(
                                            text = text,
                                            language = activeLang,
                                            persona = prefs.botPersona,
                                            rate = prefs.voiceRate,
                                            preferredVoiceName = prefs.voiceProfile
                                        )
                                    },
                                    onStopSpeaking = viewModel.voiceManager::stopSpeaking,
                                    onStartVoiceInput = { onResult ->
                                        viewModel.voiceManager.startListening(
                                            language = activeLang,
                                            onResult = onResult,
                                            onError = {}
                                        )
                                    },
                                    onStopVoiceInput = viewModel.voiceManager::stopListening,
                                    onClearHistory = viewModel::clearChatHistory,
                                    onOpenHelpNow = { navController.navigate(Routes.EMERGENCY) }
                                )
                            }

                            composable(Routes.MOOD) {
                                MoodTrackerScreen(
                                    strings = strings,
                                    prefs = prefs,
                                    entries = moodEntries,
                                    smartRec = smartRec,
                                    onSaveMood = { mood, note -> viewModel.logMood(mood, note) },
                                    onTalkWithMood = { prompt ->
                                        navigateToTab(Routes.CHAT)
                                        viewModel.sendMessage(prompt, false)
                                    },
                                    onRefreshRecommendation = viewModel::refreshSmartRecommendation,
                                    onRecommendationAction = { action ->
                                        when (action) {
                                            RecommendationAction.BREATHING,
                                            RecommendationAction.AMBIENT_SOUND,
                                            RecommendationAction.STRESS_BREAK -> navigateToTab(Routes.RELAX)
                                            RecommendationAction.TALK_TO_AI -> navigateToTab(Routes.CHAT)
                                            RecommendationAction.DAILY_GOAL -> navigateToTab(Routes.HOME)
                                        }
                                    }
                                )
                            }

                            composable(Routes.RELAX) {
                                val thought = when (val dm = dailyMotivation) {
                                    is com.example.ui.DailyMotivationState.Success -> dm.content.positiveThought
                                    else -> strings.fallbackThoughts.first()
                                }
                                RelaxCenterScreen(
                                    strings = strings,
                                    prefs = prefs,
                                    activeSound = activeSound,
                                    soundVolume = soundVolume,
                                    positiveThought = thought,
                                    onToggleSound = viewModel::toggleAmbientSound,
                                    onStartSound = viewModel.soundEngine::start,
                                    onVolumeChange = viewModel.soundEngine::setVolume,
                                    onMeditationCompleted = viewModel::addRelaxedMinutes
                                )
                            }

                            composable(Routes.PROFILE) {
                                ProfileScreen(
                                    strings = strings,
                                    prefs = prefs,
                                    availableVoices = availableVoices,
                                    cloudUserEmail = cloudUserEmail,
                                    authBusy = authBusy,
                                    authError = authError,
                                    onNicknameChange = viewModel::setNickname,
                                    onSelectPersona = viewModel::setBotPersona,
                                    onSelectLanguage = viewModel::setLanguage,
                                    onVoiceRateChange = viewModel::setVoiceRate,
                                    onVoiceProfileChange = viewModel::setVoiceProfile,
                                    onDarkThemeChange = viewModel::setDarkTheme,
                                    onCameraEnabledChange = viewModel::setCameraEnabled,
                                    onMicEnabledChange = viewModel::setMicEnabled,
                                    onSaveHistoryChange = viewModel::setSaveChatHistory,
                                    onNotificationsChange = viewModel::updateNotifications,
                                    onClearChat = viewModel::clearChatHistory,
                                    onDeleteAllData = viewModel::deleteAllData,
                                    onSignInGoogle = viewModel::signInWithGoogle,
                                    onSignOut = viewModel::signOut
                                )
                            }

                            composable(Routes.FACE_SCAN) {
                                FaceMoodScanScreen(
                                    strings = strings,
                                    prefs = prefs,
                                    isLoadingPrompt = facePromptLoading,
                                    onTalkAboutCue = { cue ->
                                        viewModel.startChatWithFacialCue(cue) {
                                            navController.popBackStack()
                                            navigateToTab(Routes.CHAT)
                                        }
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(Routes.EMERGENCY) {
                                EmergencyHelpScreen(
                                    strings = strings,
                                    persona = prefs.botPersona,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

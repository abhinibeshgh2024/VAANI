package com.vaani.translate.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.theme.VaaniTheme
import com.vaani.translate.AppContainer
import com.vaani.translate.domain.model.ThemeMode
import com.vaani.translate.ui.navigation.VaaniRoutes
import com.vaani.translate.ui.screens.AboutScreen
import com.vaani.translate.ui.screens.CameraTranslationScreen
import com.vaani.translate.ui.screens.ConversationScreen
import com.vaani.translate.ui.screens.HistoryScreen
import com.vaani.translate.ui.screens.HomeDashboardScreen
import com.vaani.translate.ui.screens.ImageTranslationScreen
import com.vaani.translate.ui.screens.InterpreterScreen
import com.vaani.translate.ui.screens.LanguagePacksScreen
import com.vaani.translate.ui.screens.LanguageSelectionScreen
import com.vaani.translate.ui.screens.OnboardingScreen
import com.vaani.translate.ui.screens.OneWayTranslatorScreen
import com.vaani.translate.ui.screens.SettingsScreen
import com.vaani.translate.ui.screens.SplashScreen
import com.vaani.translate.ui.viewmodel.MainAppViewModel
import com.vaani.translate.ui.viewmodel.TranslatorViewModel

@Composable
fun VaaniAppRoot(container: AppContainer) {
    val mainVm: MainAppViewModel = viewModel(factory = MainAppViewModel.Factory(container))
    val translatorVm: TranslatorViewModel = viewModel(factory = TranslatorViewModel.Factory(container))

    val settings by mainVm.settings.collectAsStateWithLifecycle()
    val allPacks by mainVm.allPacks.collectAsStateWithLifecycle()
    val storageUsed by mainVm.totalStorageUsedBytes.collectAsStateWithLifecycle()
    val storageFree by mainVm.availableStorageBytes.collectAsStateWithLifecycle()
    val modelBanner by mainVm.modelBanner.collectAsStateWithLifecycle()
    val offlineVoices by mainVm.availableOfflineVoices.collectAsStateWithLifecycle()
    val recentHistory by mainVm.recentHistory.collectAsStateWithLifecycle()
    val historyRecords by mainVm.filteredHistory.collectAsStateWithLifecycle()
    val historyQuery by mainVm.historySearchQuery.collectAsStateWithLifecycle()
    val favourites by mainVm.favourites.collectAsStateWithLifecycle()

    val srcLang by translatorVm.sourceLangCode.collectAsStateWithLifecycle()
    val tgtLang by translatorVm.targetLangCode.collectAsStateWithLifecycle()
    val pairReadiness by translatorVm.pairReadiness.collectAsStateWithLifecycle()
    val inputText by translatorVm.inputText.collectAsStateWithLifecycle()
    val partialText by translatorVm.partialTranscript.collectAsStateWithLifecycle()
    val translatedText by translatorVm.translatedText.collectAsStateWithLifecycle()
    val detectedLang by translatorVm.detectedLangCode.collectAsStateWithLifecycle()
    val isTranslating by translatorVm.isTranslating.collectAsStateWithLifecycle()
    val isListening by translatorVm.isListening.collectAsStateWithLifecycle()
    val micAmplitude by translatorVm.micAmplitude.collectAsStateWithLifecycle()
    val isSpeaking by translatorVm.isSpeaking.collectAsStateWithLifecycle()
    val translatorError by translatorVm.errorMessage.collectAsStateWithLifecycle()
    val lastSavedId by translatorVm.lastSavedId.collectAsStateWithLifecycle()
    val lastSavedFav by translatorVm.lastSavedFavourite.collectAsStateWithLifecycle()

    val activeSpeaker by translatorVm.activeSpeaker.collectAsStateWithLifecycle()
    val conversationMessages by translatorVm.conversationMessages.collectAsStateWithLifecycle()
    val interpreterPhase by translatorVm.interpreterPhase.collectAsStateWithLifecycle()
    val interpreterTurn by translatorVm.interpreterTurn.collectAsStateWithLifecycle()
    val interpreterTranscript by translatorVm.interpreterTranscript.collectAsStateWithLifecycle()

    val ocrExtracted by translatorVm.ocrExtractedText.collectAsStateWithLifecycle()
    val ocrTranslated by translatorVm.ocrTranslatedText.collectAsStateWithLifecycle()
    val ocrProcessing by translatorVm.ocrProcessing.collectAsStateWithLifecycle()

    val darkTheme = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    VaaniTheme(darkTheme = darkTheme, dynamicColor = settings.dynamicColor) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route

        val showBottomBar = currentRoute in setOf(
            VaaniRoutes.HOME,
            VaaniRoutes.LANGUAGE_PACKS,
            VaaniRoutes.HISTORY,
            VaaniRoutes.SETTINGS
        )

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        NavigationBarItem(
                            selected = currentRoute == VaaniRoutes.HOME,
                            onClick = {
                                navController.navigate(VaaniRoutes.HOME) {
                                    popUpTo(VaaniRoutes.HOME) { inclusive = false }
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == VaaniRoutes.HOME) Icons.Rounded.Home else Icons.Outlined.Home,
                                    contentDescription = "Home"
                                )
                            },
                            label = { Text("Home") },
                            modifier = Modifier.testTag("nav_home")
                        )
                        NavigationBarItem(
                            selected = currentRoute == VaaniRoutes.LANGUAGE_PACKS,
                            onClick = {
                                navController.navigate(VaaniRoutes.LANGUAGE_PACKS) {
                                    popUpTo(VaaniRoutes.HOME) { inclusive = false }
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == VaaniRoutes.LANGUAGE_PACKS) Icons.Rounded.Download else Icons.Outlined.Download,
                                    contentDescription = "Language Packs"
                                )
                            },
                            label = { Text("Packs") },
                            modifier = Modifier.testTag("nav_packs")
                        )
                        NavigationBarItem(
                            selected = currentRoute == VaaniRoutes.HISTORY,
                            onClick = {
                                navController.navigate(VaaniRoutes.HISTORY) {
                                    popUpTo(VaaniRoutes.HOME) { inclusive = false }
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == VaaniRoutes.HISTORY) Icons.Rounded.History else Icons.Outlined.History,
                                    contentDescription = "History"
                                )
                            },
                            label = { Text("History") },
                            modifier = Modifier.testTag("nav_history")
                        )
                        NavigationBarItem(
                            selected = currentRoute == VaaniRoutes.SETTINGS,
                            onClick = {
                                navController.navigate(VaaniRoutes.SETTINGS) {
                                    popUpTo(VaaniRoutes.HOME) { inclusive = false }
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == VaaniRoutes.SETTINGS) Icons.Rounded.Settings else Icons.Outlined.Settings,
                                    contentDescription = "Settings"
                                )
                            },
                            label = { Text("Settings") },
                            modifier = Modifier.testTag("nav_settings")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = VaaniRoutes.SPLASH,
                    enterTransition = { fadeIn() },
                    exitTransition = { fadeOut() }
                ) {
                    composable(VaaniRoutes.SPLASH) {
                        SplashScreen(
                            onFinished = {
                                val next = if (settings.onboardingCompleted) {
                                    VaaniRoutes.HOME
                                } else {
                                    VaaniRoutes.ONBOARDING
                                }
                                navController.navigate(next) {
                                    popUpTo(VaaniRoutes.SPLASH) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(VaaniRoutes.ONBOARDING) {
                        OnboardingScreen(
                            onGetStarted = {
                                mainVm.completeOnboarding()
                                navController.navigate(VaaniRoutes.HOME) {
                                    popUpTo(VaaniRoutes.ONBOARDING) { inclusive = true }
                                }
                            },
                            onSetupPacks = {
                                mainVm.completeOnboarding()
                                navController.navigate(VaaniRoutes.HOME) {
                                    popUpTo(VaaniRoutes.ONBOARDING) { inclusive = true }
                                }
                                navController.navigate(VaaniRoutes.LANGUAGE_PACKS)
                            }
                        )
                    }

                    composable(VaaniRoutes.HOME) {
                        HomeDashboardScreen(
                            settings = settings,
                            readiness = pairReadiness,
                            recentHistory = recentHistory,
                            onSelectSource = { navController.navigate(VaaniRoutes.languageSelection(VaaniRoutes.ROLE_SOURCE)) },
                            onSelectTarget = { navController.navigate(VaaniRoutes.languageSelection(VaaniRoutes.ROLE_TARGET)) },
                            onSwapLanguages = { translatorVm.swapLanguages() },
                            onOpenConversation = { navController.navigate(VaaniRoutes.CONVERSATION) },
                            onOpenOneWay = { navController.navigate(VaaniRoutes.ONE_WAY) },
                            onOpenInterpreter = { navController.navigate(VaaniRoutes.INTERPRETER) },
                            onOpenCamera = {
                                translatorVm.clearOcr()
                                navController.navigate(VaaniRoutes.CAMERA)
                            },
                            onOpenImage = {
                                translatorVm.clearOcr()
                                navController.navigate(VaaniRoutes.IMAGE)
                            },
                            onOpenPacks = { navController.navigate(VaaniRoutes.LANGUAGE_PACKS) },
                            onOpenHistory = { navController.navigate(VaaniRoutes.HISTORY) },
                            onOpenFavourites = { navController.navigate(VaaniRoutes.FAVOURITES) },
                            onOpenSettings = { navController.navigate(VaaniRoutes.SETTINGS) },
                            onPickFavouriteLang = { code ->
                                if (code != srcLang) translatorVm.setTargetLanguage(code)
                            }
                        )
                    }

                    composable(VaaniRoutes.CONVERSATION) {
                        ConversationScreen(
                            sourceLangCode = srcLang,
                            targetLangCode = tgtLang,
                            readiness = pairReadiness,
                            activeSpeaker = activeSpeaker,
                            isListening = isListening,
                            micAmplitude = micAmplitude,
                            partialTranscript = partialText,
                            messages = conversationMessages,
                            errorMessage = translatorError,
                            onBack = {
                                translatorVm.stopAllAudio()
                                navController.popBackStack()
                            },
                            onSelectPersonA = { navController.navigate(VaaniRoutes.languageSelection(VaaniRoutes.ROLE_SOURCE)) },
                            onSelectPersonB = { navController.navigate(VaaniRoutes.languageSelection(VaaniRoutes.ROLE_TARGET)) },
                            onSwapLanguages = { translatorVm.swapLanguages() },
                            onMicPress = { speaker -> translatorVm.toggleConversationTurn(speaker) },
                            onSendText = { speaker, text -> translatorVm.submitConversationText(speaker, text) },
                            onSpeak = { text, code -> translatorVm.speakText(text, code) },
                            onClear = { translatorVm.clearConversation() },
                            onOpenPacks = { navController.navigate(VaaniRoutes.LANGUAGE_PACKS) }
                        )
                    }

                    composable(VaaniRoutes.ONE_WAY) {
                        OneWayTranslatorScreen(
                            inputText = inputText,
                            partialTranscript = partialText,
                            translatedText = translatedText,
                            detectedLangCode = detectedLang,
                            readiness = pairReadiness,
                            offlineOnlyMode = settings.offlineOnlyMode,
                            isListening = isListening,
                            micAmplitude = micAmplitude,
                            isTranslating = isTranslating,
                            isSpeaking = isSpeaking,
                            isFavourite = lastSavedFav,
                            canFavourite = lastSavedId != null,
                            errorMessage = translatorError,
                            onBack = {
                                translatorVm.stopAllAudio()
                                navController.popBackStack()
                            },
                            onSelectSource = { navController.navigate(VaaniRoutes.languageSelection(VaaniRoutes.ROLE_SOURCE)) },
                            onSelectTarget = { navController.navigate(VaaniRoutes.languageSelection(VaaniRoutes.ROLE_TARGET)) },
                            onSwapLanguages = { translatorVm.swapLanguages() },
                            onInputChange = { translatorVm.updateInputText(it) },
                            onTranslate = { translatorVm.translateOneWay() },
                            onMicToggle = { translatorVm.toggleOneWayListening() },
                            onSpeak = { text, code -> translatorVm.speakText(text, code) },
                            onStopAudio = { translatorVm.stopAllAudio() },
                            onToggleFavourite = { translatorVm.toggleLastSavedFavourite() },
                            onClear = { translatorVm.clearOneWay() },
                            onOpenPacks = { navController.navigate(VaaniRoutes.LANGUAGE_PACKS) }
                        )
                    }

                    composable(VaaniRoutes.INTERPRETER) {
                        InterpreterScreen(
                            readiness = pairReadiness,
                            phase = interpreterPhase,
                            currentTurn = interpreterTurn,
                            partialTranscript = partialText,
                            micAmplitude = micAmplitude,
                            transcript = interpreterTranscript,
                            errorMessage = translatorError,
                            onBack = {
                                translatorVm.stopInterpreter()
                                navController.popBackStack()
                            },
                            onSelectSource = { navController.navigate(VaaniRoutes.languageSelection(VaaniRoutes.ROLE_SOURCE)) },
                            onSelectTarget = { navController.navigate(VaaniRoutes.languageSelection(VaaniRoutes.ROLE_TARGET)) },
                            onSwapLanguages = { translatorVm.swapLanguages() },
                            onStart = { translatorVm.startInterpreter() },
                            onPause = { translatorVm.pauseInterpreter() },
                            onResume = { translatorVm.resumeInterpreter() },
                            onStop = { translatorVm.stopInterpreter() },
                            onSwitchTurn = { translatorVm.switchInterpreterTurn() },
                            onSpeak = { text, code -> translatorVm.speakText(text, code) },
                            onOpenPacks = { navController.navigate(VaaniRoutes.LANGUAGE_PACKS) }
                        )
                    }

                    composable(
                        route = VaaniRoutes.LANGUAGE_SELECTION,
                        arguments = listOf(navArgument("targetRole") { type = NavType.StringType })
                    ) { entry ->
                        val role = entry.arguments?.getString("targetRole") ?: VaaniRoutes.ROLE_TARGET
                        val title = when (role) {
                            VaaniRoutes.ROLE_SOURCE -> "Source Language"
                            VaaniRoutes.ROLE_TARGET -> "Target Language"
                            VaaniRoutes.ROLE_DEFAULT_SOURCE -> "Default Source"
                            else -> "Default Target"
                        }
                        val selectedCode = when (role) {
                            VaaniRoutes.ROLE_SOURCE -> srcLang
                            VaaniRoutes.ROLE_TARGET -> tgtLang
                            VaaniRoutes.ROLE_DEFAULT_SOURCE -> settings.defaultSourceLang
                            else -> settings.defaultTargetLang
                        }
                        LanguageSelectionScreen(
                            title = title,
                            selectedCode = selectedCode,
                            favouriteCodes = settings.favouriteLanguageCodes,
                            allPacks = allPacks,
                            onBack = { navController.popBackStack() },
                            onSelect = { code ->
                                when (role) {
                                    VaaniRoutes.ROLE_SOURCE -> translatorVm.setSourceLanguage(code)
                                    VaaniRoutes.ROLE_TARGET -> translatorVm.setTargetLanguage(code)
                                    VaaniRoutes.ROLE_DEFAULT_SOURCE -> {
                                        mainVm.setDefaultSource(code)
                                        translatorVm.setSourceLanguage(code)
                                    }
                                    else -> {
                                        mainVm.setDefaultTarget(code)
                                        translatorVm.setTargetLanguage(code)
                                    }
                                }
                                navController.popBackStack()
                            },
                            onToggleFavourite = { mainVm.toggleFavouriteLanguage(it) }
                        )
                    }

                    composable(VaaniRoutes.LANGUAGE_PACKS) {
                        LanguagePacksScreen(
                            settings = settings,
                            allPacks = allPacks,
                            storageUsedBytes = storageUsed,
                            storageFreeBytes = storageFree,
                            bannerMessage = modelBanner,
                            onBack = { navController.popBackStack() },
                            onRefresh = { mainVm.refreshModels() },
                            onDownloadTranslation = { mainVm.downloadTranslationModel(it) },
                            onDownloadSpeech = { mainVm.downloadSpeechModel(it) },
                            onCancelSpeech = { mainVm.cancelSpeechDownload(it) },
                            onDeletePack = { mainVm.deletePack(it) },
                            onVerifyPack = { mainVm.verifyPack(it) },
                            onDownloadRecommended = { mainVm.downloadRecommendedPacks() },
                            onDismissBanner = { mainVm.clearModelBanner() }
                        )
                    }

                    composable(VaaniRoutes.HISTORY) {
                        HistoryScreen(
                            title = "Translation History",
                            records = historyRecords,
                            searchQuery = historyQuery,
                            historyEnabled = settings.saveHistory,
                            onSearchChange = { mainVm.historySearchQuery.value = it },
                            onBack = { navController.popBackStack() },
                            onToggleFavourite = { mainVm.toggleRecordFavourite(it) },
                            onDeleteItem = { mainVm.deleteHistoryItem(it) },
                            onClearAll = { mainVm.clearAllHistory() },
                            onReplayAudio = { text, code -> mainVm.replayAudio(text, code) }
                        )
                    }

                    composable(VaaniRoutes.FAVOURITES) {
                        HistoryScreen(
                            title = "Favourite Translations",
                            records = favourites,
                            searchQuery = null,
                            historyEnabled = settings.saveHistory,
                            isFavouritesView = true,
                            onBack = { navController.popBackStack() },
                            onToggleFavourite = { mainVm.toggleRecordFavourite(it) },
                            onDeleteItem = { mainVm.deleteHistoryItem(it) },
                            onReplayAudio = { text, code -> mainVm.replayAudio(text, code) }
                        )
                    }

                    composable(VaaniRoutes.CAMERA) {
                        CameraTranslationScreen(
                            readiness = pairReadiness,
                            extractedText = ocrExtracted,
                            translatedText = ocrTranslated,
                            isProcessing = ocrProcessing,
                            errorMessage = translatorError,
                            onBack = { navController.popBackStack() },
                            onSelectSource = { navController.navigate(VaaniRoutes.languageSelection(VaaniRoutes.ROLE_SOURCE)) },
                            onSelectTarget = { navController.navigate(VaaniRoutes.languageSelection(VaaniRoutes.ROLE_TARGET)) },
                            onSwapLanguages = { translatorVm.swapLanguages() },
                            onProcessImage = { uri, mode -> translatorVm.processImageForOcr(uri, mode) },
                            onSpeak = { text, code -> translatorVm.speakText(text, code) }
                        )
                    }

                    composable(VaaniRoutes.IMAGE) {
                        ImageTranslationScreen(
                            readiness = pairReadiness,
                            extractedText = ocrExtracted,
                            translatedText = ocrTranslated,
                            isProcessing = ocrProcessing,
                            errorMessage = translatorError,
                            onBack = { navController.popBackStack() },
                            onSelectSource = { navController.navigate(VaaniRoutes.languageSelection(VaaniRoutes.ROLE_SOURCE)) },
                            onSelectTarget = { navController.navigate(VaaniRoutes.languageSelection(VaaniRoutes.ROLE_TARGET)) },
                            onSwapLanguages = { translatorVm.swapLanguages() },
                            onProcessImage = { uri, mode -> translatorVm.processImageForOcr(uri, mode) },
                            onSpeak = { text, code -> translatorVm.speakText(text, code) }
                        )
                    }

                    composable(VaaniRoutes.SETTINGS) {
                        SettingsScreen(
                            settings = settings,
                            offlineVoices = offlineVoices,
                            storageUsedBytes = storageUsed,
                            onBack = { navController.popBackStack() },
                            onPickDefaultSource = { navController.navigate(VaaniRoutes.languageSelection(VaaniRoutes.ROLE_DEFAULT_SOURCE)) },
                            onPickDefaultTarget = { navController.navigate(VaaniRoutes.languageSelection(VaaniRoutes.ROLE_DEFAULT_TARGET)) },
                            onToggleAutoDetect = { mainVm.setAutoDetect(it) },
                            onToggleAutoSpeak = { mainVm.setAutoSpeak(it) },
                            onToggleAllowInterrupt = { mainVm.setAllowInterruptTts(it) },
                            onSpeechRateChange = { mainVm.setSpeechRate(it) },
                            onSpeechPitchChange = { mainVm.setSpeechPitch(it) },
                            onSelectVoice = { code, name -> mainVm.selectVoiceForLanguage(code, name) },
                            onThemeModeChange = { mainVm.setThemeMode(it) },
                            onDynamicColorChange = { mainVm.setDynamicColor(it) },
                            onWifiOnlyChange = { mainVm.setWifiOnly(it) },
                            onOfflineOnlyChange = { mainVm.setOfflineOnlyMode(it) },
                            onSaveHistoryChange = { mainVm.setSaveHistory(it) },
                            onAutoDeleteDaysChange = { mainVm.setAutoDeleteDays(it) },
                            onClearCache = { mainVm.clearCache() },
                            onOpenPacks = { navController.navigate(VaaniRoutes.LANGUAGE_PACKS) },
                            onOpenAbout = { navController.navigate(VaaniRoutes.ABOUT) }
                        )
                    }

                    composable(VaaniRoutes.ABOUT) {
                        AboutScreen(onBack = { navController.popBackStack() })
                    }
                }
            }
        }
    }
}

package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.commands.FixAction
import com.example.ui.components.MainTab
import com.example.ui.components.SajiBottomNavBar
import com.example.ui.components.StarsAndWavesBackground
import com.example.ui.screens.ApiBoxScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.SajiVoiceTheme
import com.example.viewmodel.AppStage
import com.example.viewmodel.AssistantViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: AssistantViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            SajiVoiceApp(viewModel = viewModel)
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (viewModel.uiState.value.isLearningTvKey && event.action == KeyEvent.ACTION_DOWN) {
            if (event.keyCode != KeyEvent.KEYCODE_BACK) {
                viewModel.onCapturedTvKey(event.keyCode, KeyEvent.keyCodeToString(event.keyCode))
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }
}

@Composable
private fun SajiVoiceApp(viewModel: AssistantViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val animationsEnabled = remember {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) > 0f
        }.getOrDefault(true)
    }

    // Refresh permissions every time user returns from Android system settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
                viewModel.checkAutoAdvanceFromPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Runtime permission launchers
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onMicPermissionResult(granted)
    }
    val contactsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
    }
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
    }

    val openAccessibility = {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }

    val handleFixAction: (FixAction) -> Unit = { action ->
        when (action) {
            FixAction.MIC -> micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            FixAction.ACCESSIBILITY -> { openAccessibility() }
            FixAction.CONTACTS -> contactsLauncher.launch(Manifest.permission.READ_CONTACTS)
            FixAction.NOTIFICATIONS -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            FixAction.WRITE_SETTINGS -> {
                runCatching {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_WRITE_SETTINGS,
                            Uri.parse("package:${context.packageName}")
                        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                    )
                }
            }
            FixAction.DND -> {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    )
                }
            }
            FixAction.API_KEYS -> viewModel.goToStage(AppStage.API)
        }
    }

    // Back handling inside secondary tabs and API box
    BackHandler(enabled = state.stage == AppStage.API) {
        viewModel.goToStage(AppStage.MAIN)
    }
    BackHandler(enabled = state.stage == AppStage.MAIN && state.selectedTab != MainTab.HOME) {
        viewModel.selectTab(MainTab.HOME)
    }

    SajiVoiceTheme(themeId = state.settings.themeId) {
        Box(modifier = Modifier.fillMaxSize()) {
            StarsAndWavesBackground(
                onboardingMode = state.stage == AppStage.PERM,
                animationsEnabled = animationsEnabled
            )

            AnimatedContent(
                targetState = state.stage,
                transitionSpec = {
                    val d = if (animationsEnabled) 220 else 0
                    (fadeIn(tween(d)) + slideInVertically(tween(d)) { it / 16 })
                        .togetherWith(fadeOut(tween(d)) + slideOutVertically(tween(d)) { -it / 24 })
                },
                label = "stage_transition"
            ) { stage ->
                when (stage) {
                    AppStage.PERM -> {
                        OnboardingScreen(
                            permissions = state.permissions,
                            micDeniedMessage = state.micDeniedMessage,
                            onRequestMic = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                            onOpenAccessibility = { openAccessibility() },
                            onContinueToApi = { viewModel.continueFromPermissionsToApi() }
                        )
                    }

                    AppStage.API -> {
                        ApiBoxScreen(
                            settings = state.settings,
                            isTestingGemini = state.isTestingGemini,
                            geminiTestResult = state.geminiTestResult,
                            isTestingGroq = state.isTestingGroq,
                            groqTestResult = state.groqTestResult,
                            onTestGemini = viewModel::testGeminiKey,
                            onTestGroq = viewModel::testGroqKey,
                            onSave = { gk, qk, gm, lm, qm ->
                                viewModel.saveApiConfig(gk, qk, gm, lm, qm, enterMain = true)
                            },
                            onSkip = viewModel::skipApiBox
                        )
                    }

                    AppStage.MAIN -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(WindowInsets.statusBars)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                AnimatedContent(
                                    targetState = state.selectedTab,
                                    transitionSpec = {
                                        val d = if (animationsEnabled) 220 else 0
                                        val forward = targetState.ordinal >= initialState.ordinal
                                        (fadeIn(tween(d)) + slideInHorizontally(tween(d)) {
                                            if (forward) it / 12 else -it / 12
                                        }).togetherWith(
                                            fadeOut(tween(d)) + slideOutHorizontally(tween(d)) {
                                                if (forward) -it / 12 else it / 12
                                            }
                                        )
                                    },
                                    label = "tab_transition"
                                ) { tab ->
                                    when (tab) {
                                        MainTab.HOME -> {
                                            HomeScreen(
                                                state = state,
                                                onMicTap = {
                                                    viewModel.onMicTap {
                                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                    }
                                                },
                                                onRobotTap = viewModel::triggerRobotHop,
                                                onSetPower = viewModel::setPowerEnabled,
                                                onChipClick = handleFixAction,
                                                onSendCommand = viewModel::runCommand,
                                                onOpenLiveSettings = {
                                                    viewModel.selectTab(MainTab.SETTINGS, "voice")
                                                }
                                            )
                                        }

                                        MainTab.SETTINGS -> {
                                            SettingsScreen(
                                                state = state,
                                                onTogglePref = viewModel::setBooleanPref,
                                                onSetPower = viewModel::setPowerEnabled,
                                                onSetTheme = viewModel::setTheme,
                                                onSetRobotStyle = viewModel::setRobotStyle,
                                                onSetOrbSize = viewModel::setOrbSize,
                                                onSetOrbAlpha = viewModel::setOrbAlpha,
                                                onSaveKeys = { gk, qk, gm, lm, qm ->
                                                    viewModel.saveApiConfig(gk, qk, gm, lm, qm, enterMain = false)
                                                },
                                                onTestGemini = viewModel::testGeminiKey,
                                                onTestGroq = viewModel::testGroqKey,
                                                onSetModel = viewModel::setModel,
                                                onFixPermission = handleFixAction,
                                                onResetSetup = viewModel::resetSetupFlow,
                                                onStartTvLearn = { viewModel.startTvKeyLearn("mic_tap") },
                                                onStopTvLearn = viewModel::stopTvKeyLearn,
                                                onClearTvKeys = viewModel::clearLearnedTvKeys
                                            )
                                        }

                                        MainTab.PROFILE -> {
                                            ProfileScreen(
                                                state = state,
                                                onUpdateUserName = viewModel::updateUserName,
                                                onRunCommand = viewModel::runCommand,
                                                onDeleteHistory = viewModel::deleteHistoryEntry,
                                                onClearHistory = viewModel::clearAllHistory,
                                                onSaveNote = viewModel::saveNote,
                                                onDeleteNote = viewModel::deleteNote,
                                                onExportBackup = viewModel::exportBackupJson,
                                                onImportBackup = viewModel::importBackupJson,
                                                deviceInfo = viewModel.deviceInfoReport(),
                                                onResetSetup = viewModel::resetSetupFlow
                                            )
                                        }
                                    }
                                }
                            }

                            SajiBottomNavBar(
                                selectedTab = state.selectedTab,
                                onSelectTab = { viewModel.selectTab(it) }
                            )
                        }
                    }
                }
            }
        }
    }
}

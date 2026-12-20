package com.example.viewmodel

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiRestClient
import com.example.ai.AiTestResult
import com.example.commands.CommandEngine
import com.example.commands.FixAction
import com.example.data.AppSettings
import com.example.data.HistoryEntry
import com.example.data.LearnedKey
import com.example.data.NoteItem
import com.example.data.PrefKeys
import com.example.data.PrefsStore
import com.example.service.ControlService
import com.example.ui.components.MainTab
import com.example.ui.components.RobotState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class AppStage {
    PERM, API, MAIN
}

data class PermissionSnapshot(
    val micGranted: Boolean = false,
    val accessibilityEnabled: Boolean = false,
    val notificationsGranted: Boolean = true,
    val contactsGranted: Boolean = false,
    val writeSettingsGranted: Boolean = false,
    val dndGranted: Boolean = false,
    val autoAccessGranted: Boolean = false
)

data class ToastMessage(
    val text: String,
    val isSuccess: Boolean,
    val fixAction: FixAction? = null
)

data class ProfileStats(
    val totalCommands: Int = 0,
    val successCount: Int = 0,
    val failedCount: Int = 0,
    val daysUsed: Int = 0,
    val mostUsedCommand: String = "Abhi koi nahi"
)

data class AssistantUiState(
    val stage: AppStage = AppStage.PERM,
    val selectedTab: MainTab = MainTab.HOME,
    val settings: AppSettings = AppSettings(),
    val permissions: PermissionSnapshot = PermissionSnapshot(),
    val robotState: RobotState = RobotState.IDLE,
    val audioLevel: Float = 0f,
    val hopTrigger: Int = 0,
    val liveStatusLabel: String = "Off",
    val lastToast: ToastMessage? = null,
    val isTestingGemini: Boolean = false,
    val geminiTestResult: AiTestResult? = null,
    val isTestingGroq: Boolean = false,
    val groqTestResult: AiTestResult? = null,
    val micDeniedMessage: String? = null,
    val isLearningTvKey: Boolean = false,
    val lastLearnedKeyText: String? = null,
    val focusSettingsSection: String? = null
) {
    val hasAnyAiKey: Boolean
        get() = settings.geminiKey.isNotBlank() || settings.groqKey.isNotBlank()

    fun computeStats(): ProfileStats {
        val h = settings.history
        if (h.isEmpty()) return ProfileStats()
        val ok = h.count { it.isSuccess }
        val fail = h.size - ok
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val days = h.map { sdf.format(Date(it.timestampMs)) }.toSet().size
        val top = h.groupingBy { it.command.trim().lowercase() }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key
            ?.replaceFirstChar { it.uppercase() }
            ?: "Abhi koi nahi"
        return ProfileStats(
            totalCommands = h.size,
            successCount = ok,
            failedCount = fail,
            daysUsed = days.coerceAtLeast(1),
            mostUsedCommand = top
        )
    }
}

class AssistantViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext: Context = application.applicationContext
    private val store = PrefsStore(appContext)
    private val engine = CommandEngine(appContext)
    private val aiClient = AiRestClient()

    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var talkingPulseJob: Job? = null
    private var resetStateJob: Job? = null
    private var activeCommandJob: Job? = null
    private var liveSession: com.example.ai.LiveSession? = null

    private val _uiState = MutableStateFlow(AssistantUiState())
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    init {
        val loaded = store.load()
        val perms = readPermissions()
        val startStage = when {
            loaded.setupDone && loaded.apiDone -> AppStage.MAIN
            loaded.setupDone -> AppStage.API
            else -> AppStage.PERM
        }
        val initialRobot = if (loaded.enabled) RobotState.IDLE else RobotState.SLEEP
        _uiState.value = AssistantUiState(
            stage = startStage,
            selectedTab = MainTab.HOME,
            settings = loaded,
            permissions = perms,
            robotState = initialRobot,
            liveStatusLabel = computeLiveStatus(loaded)
        )
        initTts()
    }

    private fun initTts() {
        runCatching {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale("ur", "PK")
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            startTalkingPulse()
                        }

                        override fun onDone(utteranceId: String?) {
                            stopTalkingPulse()
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            stopTalkingPulse()
                        }
                    })
                }
            }
        }
    }

    fun refreshPermissions() {
        val perms = readPermissions()
        _uiState.update { state ->
            state.copy(
                permissions = perms,
                micDeniedMessage = if (perms.micGranted) null else state.micDeniedMessage
            )
        }
    }

    private fun readPermissions(): PermissionSnapshot {
        val mic = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val notif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val contacts = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val dnd = nm?.isNotificationPolicyAccessGranted ?: false
        val autoAccess = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.WRITE_SECURE_SETTINGS
        ) == PackageManager.PERMISSION_GRANTED

        return PermissionSnapshot(
            micGranted = mic,
            accessibilityEnabled = ControlService.isAccessibilityEnabled(appContext),
            notificationsGranted = notif,
            contactsGranted = contacts,
            writeSettingsGranted = Settings.System.canWrite(appContext),
            dndGranted = dnd,
            autoAccessGranted = autoAccess
        )
    }

    fun onMicPermissionResult(granted: Boolean) {
        refreshPermissions()
        if (!granted) {
            _uiState.update {
                it.copy(micDeniedMessage = "Voice sunnay ke liye Microphone zaroori hai.")
            }
        } else {
            _uiState.update { it.copy(micDeniedMessage = null) }
            checkAutoAdvanceFromPermissions()
        }
    }

    fun checkAutoAdvanceFromPermissions() {
        val p = readPermissions()
        if (p.micGranted && p.accessibilityEnabled && _uiState.value.stage == AppStage.PERM) {
            store.saveBoolean(PrefKeys.SETUP_DONE, true)
            _uiState.update {
                it.copy(
                    permissions = p,
                    settings = it.settings.copy(setupDone = true),
                    stage = AppStage.API
                )
            }
        }
    }

    fun continueFromPermissionsToApi() {
        store.saveBoolean(PrefKeys.SETUP_DONE, true)
        _uiState.update {
            it.copy(
                settings = it.settings.copy(setupDone = true),
                stage = AppStage.API
            )
        }
    }

    fun goToStage(stage: AppStage) {
        _uiState.update { it.copy(stage = stage) }
    }

    fun resetSetupFlow() {
        store.saveBoolean(PrefKeys.SETUP_DONE, false)
        store.saveBoolean(PrefKeys.API_DONE, false)
        _uiState.update {
            it.copy(
                settings = it.settings.copy(setupDone = false, apiDone = false),
                stage = AppStage.PERM
            )
        }
    }

    fun selectTab(tab: MainTab, focusSection: String? = null) {
        _uiState.update { it.copy(selectedTab = tab, focusSettingsSection = focusSection) }
    }

    fun clearFocusSection() {
        _uiState.update { it.copy(focusSettingsSection = null) }
    }

    fun saveApiConfig(
        geminiKey: String,
        groqKey: String,
        geminiModel: String,
        liveModel: String,
        groqModel: String,
        enterMain: Boolean = true
    ) {
        val gk = geminiKey.trim()
        val qk = groqKey.trim()
        store.saveString(PrefKeys.KEY, gk)
        store.saveString(PrefKeys.GROQ, qk)
        store.saveString(PrefKeys.GEMINI_MODEL, geminiModel)
        store.saveString(PrefKeys.LIVE_MODEL, liveModel)
        store.saveString(PrefKeys.GROQ_MODEL, groqModel)
        store.saveBoolean(PrefKeys.API_DONE, true)
        _uiState.update { s ->
            val updated = s.settings.copy(
                geminiKey = gk,
                groqKey = qk,
                geminiModel = geminiModel,
                liveModel = liveModel,
                groqModel = groqModel,
                apiDone = true
            )
            s.copy(
                settings = updated,
                liveStatusLabel = computeLiveStatus(updated),
                stage = if (enterMain) AppStage.MAIN else s.stage,
                lastToast = ToastMessage("ok. AI keys save ho gayi.", true)
            )
        }
    }

    fun skipApiBox() {
        store.saveBoolean(PrefKeys.API_DONE, true)
        _uiState.update {
            it.copy(
                settings = it.settings.copy(apiDone = true),
                stage = AppStage.MAIN
            )
        }
    }

    fun testGeminiKey(key: String, model: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingGemini = true, geminiTestResult = null) }
            val result = aiClient.testGeminiKey(key, model)
            _uiState.update { it.copy(isTestingGemini = false, geminiTestResult = result) }
        }
    }

    fun testGroqKey(key: String, model: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingGroq = true, groqTestResult = null) }
            val result = aiClient.testGroqKey(key, model)
            _uiState.update { it.copy(isTestingGroq = false, groqTestResult = result) }
        }
    }

    fun setPowerEnabled(enabled: Boolean) {
        store.saveBoolean(PrefKeys.ENABLED, enabled)
        if (!enabled) {
            stopListening()
            stopLive("SAJI band kiya.")
            activeCommandJob?.cancel()
        }
        _uiState.update { s ->
            val updated = s.settings.copy(enabled = enabled)
            s.copy(
                settings = updated,
                robotState = if (enabled) RobotState.IDLE else RobotState.SLEEP,
                liveStatusLabel = computeLiveStatus(updated),
                lastToast = ToastMessage(
                    if (enabled) "ok. Assistant chal raha hai." else "ok. Assistant band kar diya.",
                    true
                )
            )
        }
    }

    fun setBooleanPref(key: String, value: Boolean) {
        store.saveBoolean(key, value)
        _uiState.update { s ->
            val old = s.settings
            val updated = when (key) {
                PrefKeys.LIVE -> old.copy(liveEnabled = value)
                PrefKeys.AA -> old.copy(aaOrb = value)
                PrefKeys.TV_ORB -> old.copy(tvOrb = value)
                PrefKeys.SPEAK -> old.copy(speakReplies = value)
                PrefKeys.SYSTEM_SCREEN -> old.copy(systemScreen = value)
                PrefKeys.ROBOT_3D_STYLE -> old.copy(robot3dStyle = value)
                else -> old
            }
            s.copy(settings = updated, liveStatusLabel = computeLiveStatus(updated))
        }
        if (key == PrefKeys.LIVE && !value) stopLive("Live OFF kar diya.")
    }

    fun setTheme(themeId: String) {
        store.saveString(PrefKeys.THEME, themeId)
        _uiState.update { it.copy(settings = it.settings.copy(themeId = themeId)) }
    }

    fun setRobotStyle(styleId: String) {
        store.saveString(PrefKeys.ROBOT_STYLE, styleId)
        _uiState.update { it.copy(settings = it.settings.copy(robotStyle = styleId)) }
    }

    fun setOrbSize(dp: Int) {
        val clamped = dp.coerceIn(56, 110)
        store.saveInt(PrefKeys.SIZE, clamped)
        _uiState.update { it.copy(settings = it.settings.copy(orbSizeDp = clamped)) }
    }

    fun setOrbAlpha(percent: Int) {
        val clamped = percent.coerceIn(30, 100)
        store.saveInt(PrefKeys.ALPHA, clamped)
        _uiState.update { it.copy(settings = it.settings.copy(orbAlphaPercent = clamped)) }
    }

    fun setModel(prefKey: String, model: String) {
        store.saveString(prefKey, model)
        _uiState.update { s ->
            val old = s.settings
            val updated = when (prefKey) {
                PrefKeys.GEMINI_MODEL -> old.copy(geminiModel = model)
                PrefKeys.LIVE_MODEL -> old.copy(liveModel = model)
                PrefKeys.GROQ_MODEL -> old.copy(groqModel = model)
                else -> old
            }
            s.copy(settings = updated, liveStatusLabel = computeLiveStatus(updated))
        }
    }

    fun updateUserName(name: String) {
        val clean = name.trim().ifBlank { "Dost" }
        store.saveString(PrefKeys.USER_NAME, clean)
        _uiState.update { it.copy(settings = it.settings.copy(userName = clean)) }
    }

    fun triggerRobotHop() {
        _uiState.update { it.copy(hopTrigger = it.hopTrigger + 1) }
    }

    fun onMicTap(requestMicPermission: () -> Unit) {
        if (_uiState.value.settings.liveEnabled) {
            toggleLive(requestMicPermission)
            return
        }
        val state = _uiState.value
        if (!state.settings.enabled) {
            setPowerEnabled(true)
        }
        when (state.robotState) {
            RobotState.LISTENING -> {
                stopListening()
                return
            }
            RobotState.THINKING -> {
                activeCommandJob?.cancel()
                setIdleDelayed(0)
                return
            }
            else -> Unit
        }
        if (!readPermissions().micGranted) {
            _uiState.update {
                it.copy(
                    lastToast = ToastMessage(
                        "failed. Microphone permission chahiye.",
                        false,
                        FixAction.MIC
                    )
                )
            }
            requestMicPermission()
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            _uiState.update {
                it.copy(
                    lastToast = ToastMessage(
                        "failed. Voice recognizer available nahi. Command box mein likho.",
                        false
                    )
                )
            }
            return
        }
        startListening()
    }

    private fun toggleLive(requestMicPermission: () -> Unit) {
        val existing = liveSession
        if (existing != null) {
            liveSession = null
            existing.stop("Live band kiya.")
            _uiState.update {
                it.copy(
                    robotState = if (it.settings.enabled) RobotState.IDLE else RobotState.SLEEP,
                    liveStatusLabel = computeLiveStatus(it.settings),
                    lastToast = ToastMessage("Live band kar diya.", true)
                )
            }
            return
        }

        if (!_uiState.value.settings.enabled) setPowerEnabled(true)
        val current = _uiState.value.settings
        if (current.geminiKey.isBlank()) {
            _uiState.update {
                it.copy(
                    liveStatusLabel = "Key missing",
                    lastToast = ToastMessage("Gemini API key add karo, phir Live chalao.", false, FixAction.API_KEYS)
                )
            }
            return
        }
        if (!readPermissions().micGranted) {
            _uiState.update {
                it.copy(
                    liveStatusLabel = "Microphone permission missing",
                    lastToast = ToastMessage("Live ke liye Microphone permission chahiye.", false, FixAction.MIC)
                )
            }
            requestMicPermission()
            return
        }

        lateinit var created: com.example.ai.LiveSession
        created = com.example.ai.LiveSession(
            appContext,
            current.geminiKey,
            current.liveModel,
            object : com.example.ai.LiveSession.Host {
                override fun onStatus(message: String) {
                    _uiState.update {
                        it.copy(
                            robotState = if (it.settings.enabled) RobotState.LISTENING else RobotState.SLEEP,
                            liveStatusLabel = message
                        )
                    }
                }

                override fun onToolCommand(command: String, reply: (String) -> Unit) {
                    _uiState.update { it.copy(robotState = RobotState.THINKING, liveStatusLabel = "Command: " + command.take(70)) }
                    runLiveDeviceCommand(command) { result ->
                        reply(result)
                        _uiState.update {
                            if (liveSession != null) it.copy(robotState = RobotState.LISTENING)
                            else it
                        }
                    }
                }

                override fun onEnded(reason: String) {
                    if (liveSession === created) {
                        liveSession = null
                        _uiState.update {
                            it.copy(
                                robotState = if (it.settings.enabled) RobotState.IDLE else RobotState.SLEEP,
                                liveStatusLabel = computeLiveStatus(it.settings),
                                lastToast = ToastMessage(reason, !reason.startsWith("failed."))
                            )
                        }
                    }
                }
            }
        )
        liveSession = created
        _uiState.update {
            it.copy(
                robotState = RobotState.LISTENING,
                liveStatusLabel = "Gemini Live connect ho raha hai...",
                lastToast = ToastMessage("Live start ho raha hai. Mic active rahega.", true)
            )
        }
        created.start()
    }

    private fun stopLive(reason: String) {
        val current = liveSession ?: return
        liveSession = null
        current.stop(reason)
    }

    private fun startListening() {
        runCatching {
            speechRecognizer?.destroy()
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _uiState.update {
                            it.copy(
                                robotState = RobotState.LISTENING,
                                audioLevel = 0.2f,
                                lastToast = ToastMessage("Sun raha hoon... bolo", true)
                            )
                        }
                    }

                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {
                        val norm = ((rmsdB + 2f) / 12f).coerceIn(0.05f, 1f)
                        _uiState.update { it.copy(audioLevel = norm) }
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {
                        _uiState.update { it.copy(robotState = RobotState.THINKING, audioLevel = 0f) }
                    }

                    override fun onError(error: Int) {
                        val msg = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH -> "failed. Awaz samajh nahi aayi. Dobara bolo."
                            SpeechRecognizer.ERROR_NETWORK -> "failed. Voice ke liye internet check karo."
                            else -> "failed. Mic error ($error)."
                        }
                        _uiState.update {
                            it.copy(
                                robotState = RobotState.ERROR,
                                audioLevel = 0f,
                                lastToast = ToastMessage(msg, false)
                            )
                        }
                        setIdleDelayed(1300)
                    }

                    override fun onResults(results: Bundle?) {
                        val spoken = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                        if (spoken.isNotBlank()) {
                            runCommand(spoken)
                        } else {
                            setIdleDelayed(200)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {}
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            speechRecognizer?.startListening(intent)
        }.onFailure {
            _uiState.update {
                it.copy(
                    robotState = RobotState.ERROR,
                    lastToast = ToastMessage("failed. Mic start nahi ho saka.", false)
                )
            }
            setIdleDelayed(1200)
        }
    }

    private fun stopListening() {
        runCatching { speechRecognizer?.stopListening() }
        setIdleDelayed(100)
    }

    fun runCommand(rawCommand: String, onComplete: ((String) -> Unit)? = null) {
        val clean = rawCommand.trim()
        if (clean.isEmpty()) return

        activeCommandJob?.cancel()
        activeCommandJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    robotState = RobotState.THINKING,
                    selectedTab = MainTab.HOME,
                    lastToast = ToastMessage("Samajh raha hoon: $clean", true)
                )
            }
            delay(140)
            val local = engine.executeLocal(clean)
            if (local.handledLocally) {
                recordResult(
                    command = clean,
                    resultMessage = local.message,
                    isOk = local.ok,
                    fixAction = local.fixAction,
                    speak = liveSession == null
                )
                onComplete?.invoke(local.message)
                return@launch
            }

            val s = _uiState.value.settings
            val aiResult = aiClient.askAssistant(
                prompt = clean,
                geminiKey = s.geminiKey,
                geminiModel = s.geminiModel,
                groqKey = s.groqKey,
                groqModel = s.groqModel,
                userName = s.userName,
                notes = s.notes
            )
            val formatted = if (aiResult.ok) "ok. " + aiResult.message else "failed. " + aiResult.message
            recordResult(
                command = clean,
                resultMessage = formatted,
                isOk = aiResult.ok,
                fixAction = if (!aiResult.ok && !_uiState.value.hasAnyAiKey) FixAction.API_KEYS else null,
                speak = liveSession == null
            )
            onComplete?.invoke(formatted)
        }
    }

    private fun runLiveDeviceCommand(rawCommand: String, onComplete: (String) -> Unit) {
        val clean = rawCommand.trim()
        if (clean.isEmpty()) {
            onComplete("failed. Command khali hai.")
            return
        }
        activeCommandJob?.cancel()
        activeCommandJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    robotState = RobotState.THINKING,
                    selectedTab = MainTab.HOME,
                    lastToast = ToastMessage("Device command chal raha hai: $clean", true)
                )
            }
            val local = engine.executeLocal(clean)
            val result = if (local.handledLocally) {
                local.message
            } else {
                "failed. Is command ke liye abhi direct device action available nahi hai."
            }
            recordResult(
                command = clean,
                resultMessage = result,
                isOk = local.handledLocally && local.ok,
                fixAction = local.fixAction,
                speak = false
            )
            onComplete(result)
        }
    }
    private fun recordResult(
        command: String,
        resultMessage: String,
        isOk: Boolean,
        fixAction: FixAction?,
        speak: Boolean = true
    ) {
        val entry = HistoryEntry(
            command = command,
            result = resultMessage,
            isSuccess = isOk
        )
        val newHistory = (listOf(entry) + _uiState.value.settings.history).take(150)
        store.saveHistory(newHistory)

        _uiState.update {
            it.copy(
                settings = it.settings.copy(history = newHistory),
                robotState = if (liveSession != null) RobotState.LISTENING else if (isOk) RobotState.HAPPY else RobotState.ERROR,
                lastToast = ToastMessage(resultMessage, isOk, fixAction)
            )
        }

        if (speak && _uiState.value.settings.speakReplies) {
            val spoken = resultMessage.removePrefix("ok.").removePrefix("failed.").trim()
            speakText(spoken)
        }
        if (liveSession == null) setIdleDelayed(1500)
    }

    private fun speakText(text: String) {
        if (text.isBlank()) return
        runCatching {
            val params = Bundle()
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, UUID.randomUUID().toString())
        }
    }

    private fun startTalkingPulse() {
        talkingPulseJob?.cancel()
        talkingPulseJob = viewModelScope.launch {
            _uiState.update { it.copy(robotState = RobotState.TALKING) }
            var tick = 0
            while (true) {
                // Synthetic visual rhythm clearly driven by TTS playback active window
                val level = 0.25f + 0.65f * kotlin.math.abs(kotlin.math.sin(tick * 0.7f))
                _uiState.update { it.copy(audioLevel = level) }
                tick++
                delay(90)
            }
        }
    }

    private fun stopTalkingPulse() {
        talkingPulseJob?.cancel()
        _uiState.update { it.copy(audioLevel = 0f) }
        setIdleDelayed(300)
    }

    private fun setIdleDelayed(delayMs: Long) {
        resetStateJob?.cancel()
        resetStateJob = viewModelScope.launch {
            if (delayMs > 0) delay(delayMs)
            _uiState.update { s ->
                s.copy(
                    robotState = if (s.settings.enabled) RobotState.IDLE else RobotState.SLEEP,
                    audioLevel = 0f
                )
            }
        }
    }

    fun deleteHistoryEntry(id: String) {
        val next = _uiState.value.settings.history.filterNot { it.id == id }
        store.saveHistory(next)
        _uiState.update { it.copy(settings = it.settings.copy(history = next)) }
    }

    fun clearAllHistory() {
        store.saveHistory(emptyList())
        _uiState.update { it.copy(settings = it.settings.copy(history = emptyList())) }
    }

    fun saveNote(title: String, content: String, existingId: String? = null) {
        val cleanTitle = title.trim().ifBlank { "Note" }
        val cleanContent = content.trim()
        if (cleanContent.isEmpty()) return
        val current = _uiState.value.settings.notes
        val next = if (existingId != null) {
            current.map {
                if (it.id == existingId) it.copy(
                    title = cleanTitle,
                    content = cleanContent,
                    updatedAtMs = System.currentTimeMillis()
                ) else it
            }
        } else {
            listOf(NoteItem(title = cleanTitle, content = cleanContent)) + current
        }
        store.saveNotes(next)
        _uiState.update { it.copy(settings = it.settings.copy(notes = next)) }
    }

    fun deleteNote(id: String) {
        val next = _uiState.value.settings.notes.filterNot { it.id == id }
        store.saveNotes(next)
        _uiState.update { it.copy(settings = it.settings.copy(notes = next)) }
    }

    fun startTvKeyLearn(action: String = "mic_tap") {
        _uiState.update { it.copy(isLearningTvKey = true, lastLearnedKeyText = null) }
        ControlService.keyLearnListener = { code, name ->
            onCapturedTvKey(code, name, action)
        }
    }

    fun stopTvKeyLearn() {
        ControlService.keyLearnListener = null
        _uiState.update { it.copy(isLearningTvKey = false) }
    }

    fun onCapturedTvKey(keyCode: Int, keyName: String, action: String = "mic_tap") {
        val filtered = _uiState.value.settings.learnedKeys.filterNot { it.keyCode == keyCode }
        val next = listOf(LearnedKey(keyCode, keyName, action)) + filtered
        store.saveLearnedKeys(next)
        _uiState.update {
            it.copy(
                settings = it.settings.copy(learnedKeys = next),
                lastLearnedKeyText = "Saved: $keyName → $action",
                isLearningTvKey = false
            )
        }
        ControlService.keyLearnListener = null
    }

    fun clearLearnedTvKeys() {
        store.saveLearnedKeys(emptyList())
        _uiState.update { it.copy(settings = it.settings.copy(learnedKeys = emptyList())) }
    }

    fun exportBackupJson(): String = store.exportBackupJson(includeKeys = false)

    fun importBackupJson(raw: String): Result<Unit> {
        return store.importBackupJson(raw).map { updated ->
            _uiState.update {
                it.copy(
                    settings = updated,
                    liveStatusLabel = computeLiveStatus(updated),
                    lastToast = ToastMessage("ok. Backup restore ho gaya.", true)
                )
            }
        }
    }

    fun deviceInfoReport(): String = engine.deviceInfoSummary()

    private fun computeLiveStatus(s: AppSettings): String = when {
        !s.enabled -> "Off"
        s.liveEnabled && (s.geminiKey.isNotBlank()) -> "Live Ready (${s.liveModel.substringAfter('-')})"
        s.liveEnabled -> "Key missing"
        else -> "Off"
    }

    override fun onCleared() {
        ControlService.keyLearnListener = null
        stopLive("App band ho raha hai.")
        runCatching { speechRecognizer?.destroy() }
        runCatching { tts?.stop(); tts?.shutdown() }
        super.onCleared()
    }
}

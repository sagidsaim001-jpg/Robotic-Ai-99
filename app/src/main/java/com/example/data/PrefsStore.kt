package com.example.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

object PrefKeys {
    const val KEY = "key"
    const val GROQ = "groq"
    const val LIVE = "live"
    const val AA = "aa"
    const val TV_ORB = "tvOrb"
    const val SPEAK = "speak"
    const val SYSTEM_SCREEN = "systemScreen"
    const val THEME = "theme"
    const val SIZE = "size"
    const val ALPHA = "alpha"
    const val LEARN = "learn"
    const val HISTORY = "history"
    const val NOTES = "notes"
    const val CHAT = "chat"
    const val ENABLED = "enabled"
    const val SETUP_DONE = "setupDone"
    const val API_DONE = "apiDone"
    const val USER_NAME = "userName"
    const val GEMINI_MODEL = "geminiModel"
    const val LIVE_MODEL = "liveModel"
    const val GROQ_MODEL = "groqModel"
    // Extra non-breaking prefs for animated hero customization
    const val ROBOT_3D_STYLE = "robot3dStyle"
    const val ROBOT_STYLE = "robotStyle"
}

object AiModels {
    val GEMINI_MODELS = listOf(
        "gemini-3.5-flash-lite",
        "gemini-3.8-flash",
        "gemini-3.1-flash-lite"
    )
    val LIVE_MODELS = listOf(
        "gemini-4-live",
        "gemini-3.1-flash-live-preview"
    )
    val GROQ_MODELS = listOf(
        "openai/gpt-oss-120b",
        "openai/gpt-oss-20b",
        "qwen/qwen3.8-27b"
    )

    fun ordered(all: List<String>, selected: String): List<String> {
        if (all.isEmpty()) return emptyList()
        val clean = selected.takeIf { it in all } ?: all.first()
        return listOf(clean) + all.filterNot { it == clean }
    }
}

data class HistoryEntry(
    val id: String = UUID.randomUUID().toString(),
    val command: String,
    val result: String,
    val isSuccess: Boolean,
    val timestampMs: Long = System.currentTimeMillis()
)

data class NoteItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val content: String,
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class LearnedKey(
    val keyCode: Int,
    val keyName: String,
    val action: String
)

data class AppSettings(
    val geminiKey: String = "",
    val groqKey: String = "",
    val liveEnabled: Boolean = false,
    val aaOrb: Boolean = true,
    val tvOrb: Boolean = true,
    val speakReplies: Boolean = true,
    val systemScreen: Boolean = false,
    val themeId: String = "neon",
    val orbSizeDp: Int = 74,
    val orbAlphaPercent: Int = 92,
    val robot3dStyle: Boolean = true,
    val robotStyle: String = "headphone",
    val enabled: Boolean = true,
    val setupDone: Boolean = false,
    val apiDone: Boolean = false,
    val userName: String = "Dost",
    val geminiModel: String = AiModels.GEMINI_MODELS.first(),
    val liveModel: String = AiModels.LIVE_MODELS.first(),
    val groqModel: String = AiModels.GROQ_MODELS.first(),
    val history: List<HistoryEntry> = emptyList(),
    val notes: List<NoteItem> = emptyList(),
    val learnedKeys: List<LearnedKey> = emptyList()
)

class PrefsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("saji_voice_prefs", Context.MODE_PRIVATE)

    fun load(): AppSettings = AppSettings(
        geminiKey = prefs.getString(PrefKeys.KEY, "") ?: "",
        groqKey = prefs.getString(PrefKeys.GROQ, "") ?: "",
        liveEnabled = prefs.getBoolean(PrefKeys.LIVE, false),
        aaOrb = prefs.getBoolean(PrefKeys.AA, true),
        tvOrb = prefs.getBoolean(PrefKeys.TV_ORB, true),
        speakReplies = prefs.getBoolean(PrefKeys.SPEAK, true),
        systemScreen = prefs.getBoolean(PrefKeys.SYSTEM_SCREEN, false),
        themeId = prefs.getString(PrefKeys.THEME, "neon") ?: "neon",
        orbSizeDp = prefs.getInt(PrefKeys.SIZE, 74).coerceIn(56, 110),
        orbAlphaPercent = prefs.getInt(PrefKeys.ALPHA, 92).coerceIn(30, 100),
        robot3dStyle = prefs.getBoolean(PrefKeys.ROBOT_3D_STYLE, true),
        robotStyle = prefs.getString(PrefKeys.ROBOT_STYLE, "headphone") ?: "headphone",
        enabled = prefs.getBoolean(PrefKeys.ENABLED, true),
        setupDone = prefs.getBoolean(PrefKeys.SETUP_DONE, false),
        apiDone = prefs.getBoolean(PrefKeys.API_DONE, false),
        userName = prefs.getString(PrefKeys.USER_NAME, "Dost")?.ifBlank { "Dost" } ?: "Dost",
        geminiModel = (prefs.getString(PrefKeys.GEMINI_MODEL, AiModels.GEMINI_MODELS.first())
            ?: AiModels.GEMINI_MODELS.first()).takeIf { it in AiModels.GEMINI_MODELS } ?: AiModels.GEMINI_MODELS.first(),
        liveModel = (prefs.getString(PrefKeys.LIVE_MODEL, AiModels.LIVE_MODELS.first())
            ?: AiModels.LIVE_MODELS.first()).takeIf { it in AiModels.LIVE_MODELS } ?: AiModels.LIVE_MODELS.first(),
        groqModel = (prefs.getString(PrefKeys.GROQ_MODEL, AiModels.GROQ_MODELS.first())
            ?: AiModels.GROQ_MODELS.first()).takeIf { it in AiModels.GROQ_MODELS } ?: AiModels.GROQ_MODELS.first(),
        history = decodeHistory(prefs.getString(PrefKeys.HISTORY, "[]")),
        notes = decodeNotes(prefs.getString(PrefKeys.NOTES, "[]")),
        learnedKeys = decodeLearnedKeys(prefs.getString(PrefKeys.LEARN, "[]"))
    )

    fun saveString(key: String, value: String) = prefs.edit().putString(key, value).apply()
    fun saveBoolean(key: String, value: Boolean) = prefs.edit().putBoolean(key, value).apply()
    fun saveInt(key: String, value: Int) = prefs.edit().putInt(key, value).apply()

    fun saveHistory(list: List<HistoryEntry>) {
        val arr = JSONArray()
        list.take(150).forEach { entry ->
            arr.put(
                JSONObject()
                    .put("id", entry.id)
                    .put("command", entry.command)
                    .put("result", entry.result)
                    .put("isSuccess", entry.isSuccess)
                    .put("timestampMs", entry.timestampMs)
            )
        }
        prefs.edit().putString(PrefKeys.HISTORY, arr.toString()).apply()
    }

    fun saveNotes(list: List<NoteItem>) {
        val arr = JSONArray()
        list.forEach { n ->
            arr.put(
                JSONObject()
                    .put("id", n.id)
                    .put("title", n.title)
                    .put("content", n.content)
                    .put("updatedAtMs", n.updatedAtMs)
            )
        }
        prefs.edit().putString(PrefKeys.NOTES, arr.toString()).apply()
    }

    fun saveLearnedKeys(list: List<LearnedKey>) {
        val arr = JSONArray()
        list.forEach { k ->
            arr.put(
                JSONObject()
                    .put("keyCode", k.keyCode)
                    .put("keyName", k.keyName)
                    .put("action", k.action)
            )
        }
        prefs.edit().putString(PrefKeys.LEARN, arr.toString()).apply()
    }

    fun exportBackupJson(includeKeys: Boolean = false): String {
        val s = load()
        return JSONObject()
            .put(PrefKeys.USER_NAME, s.userName)
            .put(PrefKeys.THEME, s.themeId)
            .put(PrefKeys.LIVE, s.liveEnabled)
            .put(PrefKeys.SPEAK, s.speakReplies)
            .put(PrefKeys.SYSTEM_SCREEN, s.systemScreen)
            .put(PrefKeys.AA, s.aaOrb)
            .put(PrefKeys.TV_ORB, s.tvOrb)
            .put(PrefKeys.SIZE, s.orbSizeDp)
            .put(PrefKeys.ALPHA, s.orbAlphaPercent)
            .put(PrefKeys.GEMINI_MODEL, s.geminiModel)
            .put(PrefKeys.LIVE_MODEL, s.liveModel)
            .put(PrefKeys.GROQ_MODEL, s.groqModel)
            .put(PrefKeys.ENABLED, s.enabled)
            .put(PrefKeys.NOTES, JSONArray(prefs.getString(PrefKeys.NOTES, "[]")))
            .put(PrefKeys.LEARN, JSONArray(prefs.getString(PrefKeys.LEARN, "[]")))
            .apply {
                if (includeKeys) {
                    put(PrefKeys.KEY, s.geminiKey)
                    put(PrefKeys.GROQ, s.groqKey)
                }
            }
            .toString(2)
    }

    fun importBackupJson(raw: String): Result<AppSettings> = runCatching {
        val obj = JSONObject(raw.trim())
        val ed = prefs.edit()
        if (obj.has(PrefKeys.USER_NAME)) ed.putString(PrefKeys.USER_NAME, obj.getString(PrefKeys.USER_NAME))
        if (obj.has(PrefKeys.THEME)) ed.putString(PrefKeys.THEME, obj.getString(PrefKeys.THEME))
        if (obj.has(PrefKeys.LIVE)) ed.putBoolean(PrefKeys.LIVE, obj.getBoolean(PrefKeys.LIVE))
        if (obj.has(PrefKeys.SPEAK)) ed.putBoolean(PrefKeys.SPEAK, obj.getBoolean(PrefKeys.SPEAK))
        if (obj.has(PrefKeys.SYSTEM_SCREEN)) ed.putBoolean(PrefKeys.SYSTEM_SCREEN, obj.getBoolean(PrefKeys.SYSTEM_SCREEN))
        if (obj.has(PrefKeys.AA)) ed.putBoolean(PrefKeys.AA, obj.getBoolean(PrefKeys.AA))
        if (obj.has(PrefKeys.TV_ORB)) ed.putBoolean(PrefKeys.TV_ORB, obj.getBoolean(PrefKeys.TV_ORB))
        if (obj.has(PrefKeys.SIZE)) ed.putInt(PrefKeys.SIZE, obj.getInt(PrefKeys.SIZE).coerceIn(56, 110))
        if (obj.has(PrefKeys.ALPHA)) ed.putInt(PrefKeys.ALPHA, obj.getInt(PrefKeys.ALPHA).coerceIn(30, 100))
        if (obj.has(PrefKeys.GEMINI_MODEL)) ed.putString(PrefKeys.GEMINI_MODEL, obj.getString(PrefKeys.GEMINI_MODEL))
        if (obj.has(PrefKeys.LIVE_MODEL)) ed.putString(PrefKeys.LIVE_MODEL, obj.getString(PrefKeys.LIVE_MODEL))
        if (obj.has(PrefKeys.GROQ_MODEL)) ed.putString(PrefKeys.GROQ_MODEL, obj.getString(PrefKeys.GROQ_MODEL))
        if (obj.has(PrefKeys.ENABLED)) ed.putBoolean(PrefKeys.ENABLED, obj.getBoolean(PrefKeys.ENABLED))
        if (obj.has(PrefKeys.KEY)) ed.putString(PrefKeys.KEY, obj.getString(PrefKeys.KEY))
        if (obj.has(PrefKeys.GROQ)) ed.putString(PrefKeys.GROQ, obj.getString(PrefKeys.GROQ))
        if (obj.has(PrefKeys.NOTES)) ed.putString(PrefKeys.NOTES, obj.getJSONArray(PrefKeys.NOTES).toString())
        if (obj.has(PrefKeys.LEARN)) ed.putString(PrefKeys.LEARN, obj.getJSONArray(PrefKeys.LEARN).toString())
        ed.apply()
        load()
    }

    private fun decodeHistory(raw: String?): List<HistoryEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                HistoryEntry(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    command = o.optString("command", ""),
                    result = o.optString("result", ""),
                    isSuccess = o.optBoolean("isSuccess", true),
                    timestampMs = o.optLong("timestampMs", System.currentTimeMillis())
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun decodeNotes(raw: String?): List<NoteItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                NoteItem(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    title = o.optString("title", "Note"),
                    content = o.optString("content", ""),
                    updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis())
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun decodeLearnedKeys(raw: String?): List<LearnedKey> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                LearnedKey(
                    keyCode = o.optInt("keyCode", 0),
                    keyName = o.optString("keyName", "KEY"),
                    action = o.optString("action", "mic_tap")
                )
            }
        }.getOrDefault(emptyList())
    }
}

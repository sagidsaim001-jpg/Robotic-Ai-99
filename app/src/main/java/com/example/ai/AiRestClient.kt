package com.example.ai

import com.example.data.NoteItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AiTestResult(
    val ok: Boolean,
    val message: String
)

class AiRestClient {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun testGeminiKey(apiKey: String, model: String): AiTestResult =
        withContext(Dispatchers.IO) {
            val cleanKey = apiKey.trim()
            if (cleanKey.isEmpty()) {
                return@withContext AiTestResult(false, "Gemini key khali hai")
            }
            val url =
                "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$cleanKey"
            val payload = JSONObject()
                .put(
                    "contents",
                    JSONArray().put(
                        JSONObject().put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", "Reply only: OK"))
                        )
                    )
                )
                .put(
                    "generationConfig",
                    JSONObject().put("maxOutputTokens", 8)
                )

            runCatching {
                val request = Request.Builder()
                    .url(url)
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(request).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (resp.isSuccessful) {
                        AiTestResult(true, "Key sahi hai ($model)")
                    } else {
                        val err = extractError(body, "HTTP ${resp.code}")
                        AiTestResult(false, err)
                    }
                }
            }.getOrElse { e ->
                AiTestResult(false, "Network masla: ${e.localizedMessage ?: "Internet check karo"}")
            }
        }

    suspend fun testGroqKey(apiKey: String, model: String): AiTestResult =
        withContext(Dispatchers.IO) {
            val cleanKey = apiKey.trim()
            if (cleanKey.isEmpty()) {
                return@withContext AiTestResult(false, "Groq key khali hai")
            }
            val payload = JSONObject()
                .put("model", model)
                .put("max_tokens", 8)
                .put(
                    "messages",
                    JSONArray().put(
                        JSONObject()
                            .put("role", "user")
                            .put("content", "Reply only: OK")
                    )
                )

            runCatching {
                val request = Request.Builder()
                    .url("https://api.groq.com/openai/v1/chat/completions")
                    .header("Authorization", "Bearer $cleanKey")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(request).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (resp.isSuccessful) {
                        AiTestResult(true, "Key sahi hai ($model)")
                    } else {
                        val err = extractError(body, "HTTP ${resp.code}")
                        AiTestResult(false, err)
                    }
                }
            }.getOrElse { e ->
                AiTestResult(false, "Network masla: ${e.localizedMessage ?: "Internet check karo"}")
            }
        }

    suspend fun askAssistant(
        prompt: String,
        geminiKey: String,
        geminiModel: String,
        groqKey: String,
        groqModel: String,
        userName: String,
        notes: List<NoteItem>
    ): AiTestResult = withContext(Dispatchers.IO) {
        val notesContext = if (notes.isEmpty()) "" else {
            "\nUser ki Yaad-dasht notes:\n" + notes.take(8)
                .joinToString("\n") { "- ${it.title}: ${it.content}" }
        }
        val systemText =
            "Tum SAJI Voice ho, ek friendly Android voice assistant. " +
                "User ka naam $userName hai. Hamesha short, clear aur helpful Roman Urdu (Hinglish) " +
                "mein 1-3 lines mein jawab do.$notesContext"

        if (geminiKey.isNotBlank()) {
            val res = callGemini(prompt, systemText, geminiKey.trim(), geminiModel)
            if (res.ok || groqKey.isBlank()) return@withContext res
        }
        if (groqKey.isNotBlank()) {
            return@withContext callGroq(prompt, systemText, groqKey.trim(), groqModel)
        }
        AiTestResult(false, "AI key lagayi nahi gayi. API box ya Settings mein key daalo.")
    }

    private fun callGemini(prompt: String, system: String, key: String, model: String): AiTestResult {
        val url =
            "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$key"
        val payload = JSONObject()
            .put(
                "system_instruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system)))
            )
            .put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", prompt))
                    )
                )
            )
            .put("generationConfig", JSONObject().put("maxOutputTokens", 220))

        return runCatching {
            val req = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return AiTestResult(false, extractError(body, "Gemini error ${resp.code}"))
                }
                val text = JSONObject(body)
                    .optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text")
                    ?.trim()
                    .orEmpty()
                if (text.isBlank()) AiTestResult(false, "AI ne khali jawab diya")
                else AiTestResult(true, text)
            }
        }.getOrElse { e ->
            AiTestResult(false, "Gemini connection error: ${e.localizedMessage ?: "offline"}")
        }
    }

    private fun callGroq(prompt: String, system: String, key: String, model: String): AiTestResult {
        val payload = JSONObject()
            .put("model", model)
            .put("max_tokens", 220)
            .put(
                "messages",
                JSONArray()
                    .put(JSONObject().put("role", "system").put("content", system))
                    .put(JSONObject().put("role", "user").put("content", prompt))
            )

        return runCatching {
            val req = Request.Builder()
                .url("https://api.groq.com/openai/v1/chat/completions")
                .header("Authorization", "Bearer $key")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return AiTestResult(false, extractError(body, "Groq error ${resp.code}"))
                }
                val text = JSONObject(body)
                    .optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content")
                    ?.trim()
                    .orEmpty()
                if (text.isBlank()) AiTestResult(false, "Groq ne khali jawab diya")
                else AiTestResult(true, text)
            }
        }.getOrElse { e ->
            AiTestResult(false, "Groq connection error: ${e.localizedMessage ?: "offline"}")
        }
    }

    private fun extractError(body: String, fallback: String): String {
        return runCatching {
            val msg = JSONObject(body).optJSONObject("error")?.optString("message")
            if (!msg.isNullOrBlank()) msg.take(120) else fallback
        }.getOrDefault(fallback)
    }
}

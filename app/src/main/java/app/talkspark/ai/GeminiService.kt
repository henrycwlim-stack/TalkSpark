package app.talkspark.ai

import app.talkspark.data.AppJson
import app.talkspark.data.LiveContext
import app.talkspark.data.SessionInput
import app.talkspark.data.Situation
import app.talkspark.data.SuggestionResult
import app.talkspark.net.Http
import app.talkspark.net.arr
import app.talkspark.net.obj
import app.talkspark.net.str
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Gemini API (models.generateContent), optionally grounded with Google Search.
 * [complete] is the generic text/chat call; [generate] builds small-talk suggestions on top of it.
 */
class GeminiService {

    private val client = Http.client.newBuilder()
        .readTimeout(150, TimeUnit.SECONDS)
        .callTimeout(200, TimeUnit.SECONDS)
        .build()

    suspend fun complete(
        apiKey: String,
        model: String,
        system: String,
        turns: List<Turn>,
        search: Boolean = false,
        maxTokens: Int = 8192
    ): AiText = withContext(Dispatchers.IO) {
        val modelId = model.trim().removePrefix("models/").ifBlank { DEFAULT_MODEL }
        val body = buildJsonObject {
            putJsonObject("system_instruction") {
                putJsonArray("parts") { addJsonObject { put("text", system) } }
            }
            putJsonArray("contents") {
                turns.forEach { t ->
                    addJsonObject {
                        put("role", if (t.role == Turn.USER) "user" else "model")
                        putJsonArray("parts") { addJsonObject { put("text", t.text) } }
                    }
                }
            }
            // Google Search grounding. JSON is requested in the prompt; grounding + strict JSON mode don't mix.
            if (search) putJsonArray("tools") { addJsonObject { putJsonObject("google_search") {} } }
            putJsonObject("generationConfig") {
                put("temperature", 0.8)
                put("maxOutputTokens", maxTokens)
            }
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/" +
            URLEncoder.encode(modelId, "UTF-8") + ":generateContent"
        val req = Request.Builder()
            .url(url)
            .header("x-goog-api-key", apiKey.trim())
            .header("content-type", "application/json")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()

        val raw = client.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val msg = runCatching {
                    AppJson.parseToJsonElement(text).obj()?.get("error").obj()?.get("message").str()
                }.getOrNull()
                throw IOException("Gemini API ${resp.code}: ${msg ?: text.take(160)}")
            }
            text
        }

        val root = AppJson.parseToJsonElement(raw).obj() ?: throw IOException("Bad Gemini response")
        val candidate = root["candidates"].arr()?.firstOrNull().obj()
        if (candidate == null) {
            val reason = root["promptFeedback"].obj()?.get("blockReason").str()
            throw IOException("Gemini returned no answer${reason?.let { " ($it)" } ?: ""}")
        }
        // Skip "thought" parts from thinking models; keep the visible answer text.
        val text = candidate["content"].obj()?.get("parts").arr().orEmpty().joinToString("") { p ->
            val o = p.obj()
            val isThought = (o?.get("thought") as? JsonPrimitive)?.content == "true"
            if (isThought) "" else o?.get("text").str().orEmpty()
        }
        val sources = candidate["groundingMetadata"].obj()?.get("groundingChunks").arr().orEmpty().mapNotNull { ch ->
            val web = ch.obj()?.get("web").obj() ?: return@mapNotNull null
            val uri = web["uri"].str() ?: return@mapNotNull null
            uri to (web["title"].str() ?: uri)
        }
        if (text.isBlank()) throw IOException("Gemini returned an empty answer (finish: ${candidate["finishReason"].str() ?: "?"})")
        AiText(text.trim(), sources.distinctBy { it.first })
    }

    suspend fun generate(
        apiKey: String,
        model: String,
        input: SessionInput,
        situation: Situation,
        ctx: LiveContext,
        language: String = "English"
    ): SuggestionResult {
        val out = complete(
            apiKey, model, PromptBuilder.SYSTEM,
            listOf(Turn(Turn.USER, PromptBuilder.userPrompt(input, situation, ctx, language))),
            search = true
        )
        val payload = AiParsing.parse(out.text) ?: throw IOException("Gemini replied without usable JSON")
        return AiParsing.toResult(payload, situation, ctx, out.sources, "Gemini + Google Search")
    }

    companion object {
        const val DEFAULT_MODEL = "gemini-3.8-flash"
    }
}

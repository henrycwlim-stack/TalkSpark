package app.talkspark.ai

import app.talkspark.data.AppJson
import app.talkspark.net.Http
import app.talkspark.net.arr
import app.talkspark.net.obj
import app.talkspark.net.str
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * One client for every OpenAI-compatible Chat Completions API:
 * Grok (xAI), ChatGPT (OpenAI), DeepSeek, Mistral, OpenRouter and custom endpoints.
 */
class OpenAiCompatService {

    private val client = Http.client.newBuilder()
        .readTimeout(150, TimeUnit.SECONDS)
        .callTimeout(200, TimeUnit.SECONDS)
        .build()

    suspend fun complete(
        baseUrl: String,
        apiKey: String,
        model: String,
        system: String,
        turns: List<Turn>,
        maxTokens: Int = 4096,
        useMaxCompletionTokens: Boolean = false,
        extraHeaders: Map<String, String> = emptyMap()
    ): AiText = withContext(Dispatchers.IO) {
        if (!baseUrl.startsWith("http")) throw IOException("Set a base URL for this provider")
        val body = buildJsonObject {
            put("model", model)
            putJsonArray("messages") {
                if (system.isNotBlank()) addJsonObject { put("role", "system"); put("content", system) }
                turns.forEach { t ->
                    addJsonObject {
                        put("role", if (t.role == Turn.USER) "user" else "assistant")
                        put("content", t.text)
                    }
                }
            }
            // OpenAI deprecated max_tokens in favour of max_completion_tokens; others still use max_tokens.
            put(if (useMaxCompletionTokens) "max_completion_tokens" else "max_tokens", maxTokens)
        }
        val url = baseUrl.trimEnd('/') + "/chat/completions"
        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer ${apiKey.trim()}")
            .header("content-type", "application/json")
            .apply { extraHeaders.forEach { (k, v) -> header(k, v) } }
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()

        val raw = client.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val msg = runCatching {
                    val err = AppJson.parseToJsonElement(text).obj()?.get("error")
                    err.obj()?.get("message").str() ?: err.str()
                }.getOrNull()
                throw IOException("HTTP ${resp.code}: ${msg ?: text.take(160)}")
            }
            text
        }
        val root = AppJson.parseToJsonElement(raw).obj() ?: throw IOException("Bad response")
        val choice = root["choices"].arr()?.firstOrNull().obj() ?: throw IOException("No answer returned")
        val message = choice["message"].obj()
        val content = message?.get("content")
        // content is usually a string; some providers return a list of parts.
        val text = content.str() ?: content.arr()?.joinToString("") { it.obj()?.get("text").str().orEmpty() }.orEmpty()
        if (text.isBlank()) throw IOException("Empty answer (finish: ${choice["finish_reason"].str() ?: "?"})")
        AiText(text.trim())
    }
}

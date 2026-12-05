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
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Claude Messages API. [complete] is the generic text/chat call (optionally with the server-side
 * web_search tool); [generate] builds small-talk suggestions on top of it.
 */
class ClaudeService {

    private val client = Http.client.newBuilder()
        .readTimeout(150, TimeUnit.SECONDS)
        .callTimeout(200, TimeUnit.SECONDS)
        .build()

    suspend fun complete(
        apiKey: String,
        model: String,
        system: String,
        turns: List<Turn>,
        maxSearches: Int = 0,
        location: AiLocation? = null,
        maxTokens: Int = 4096
    ): AiText = withContext(Dispatchers.IO) {
        val messages = turns.map { t ->
            buildJsonObject {
                put("role", if (t.role == Turn.USER) "user" else "assistant")
                put("content", t.text)
            } as JsonElement
        }.toMutableList()
        val sources = mutableListOf<Pair<String, String>>()
        var text = ""

        // Loop handles stop_reason == "pause_turn" (long-running server tool turns).
        for (attempt in 0 until 4) {
            val body = buildJsonObject {
                put("model", model.ifBlank { DEFAULT_MODEL })
                put("max_tokens", maxTokens)
                put("system", system)
                put("messages", JsonArray(messages))
                if (maxSearches > 0) {
                    putJsonArray("tools") {
                        addJsonObject {
                            put("type", "web_search_20250305")
                            put("name", "web_search")
                            put("max_uses", maxSearches.coerceIn(1, 8))
                            if (location != null) {
                                putJsonObject("user_location") {
                                    put("type", "approximate")
                                    if (location.city.isNotBlank()) put("city", location.city)
                                    if (location.countryCode.length == 2) put("country", location.countryCode)
                                    if (location.timeZone.isNotBlank()) put("timezone", location.timeZone)
                                }
                            }
                        }
                    }
                }
            }
            val req = Request.Builder()
                .url("https://api.anthropic.com/v1/messages")
                .header("x-api-key", apiKey.trim())
                .header("anthropic-version", "2023-06-01")
                .header("content-type", "application/json")
                .post(body.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val raw = client.newCall(req).execute().use { resp ->
                val t = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val msg = runCatching {
                        AppJson.parseToJsonElement(t).obj()?.get("error").obj()?.get("message").str()
                    }.getOrNull()
                    throw IOException("Claude API ${resp.code}: ${msg ?: t.take(160)}")
                }
                t
            }
            val root = AppJson.parseToJsonElement(raw).obj() ?: throw IOException("Bad response")
            val content = root["content"].arr() ?: JsonArray(emptyList())
            content.forEach { block ->
                val b = block.obj() ?: return@forEach
                when (b["type"].str()) {
                    "text" -> text += b["text"].str().orEmpty()
                    "web_search_tool_result" -> b["content"].arr()?.forEach { r ->
                        val o = r.obj()
                        val url = o?.get("url").str()
                        if (url != null) sources += url to (o?.get("title").str() ?: url)
                    }
                }
            }
            if (root["stop_reason"].str() == "pause_turn") {
                messages += buildJsonObject {
                    put("role", "assistant")
                    put("content", content)
                }
                continue
            }
            break
        }
        AiText(text.trim(), sources.distinctBy { it.first })
    }

    suspend fun generate(
        apiKey: String,
        model: String,
        maxSearches: Int,
        input: SessionInput,
        situation: Situation,
        ctx: LiveContext,
        language: String = "English"
    ): SuggestionResult {
        val out = complete(
            apiKey, model, PromptBuilder.SYSTEM,
            listOf(Turn(Turn.USER, PromptBuilder.userPrompt(input, situation, ctx, language))),
            maxSearches = maxSearches,
            location = AiLocation(ctx.city, ctx.countryCode, ctx.timeZone)
        )
        val payload = AiParsing.parse(out.text) ?: throw IOException("Claude replied without usable JSON")
        return AiParsing.toResult(payload, situation, ctx, out.sources, "Claude + live web search")
    }

    companion object {
        const val DEFAULT_MODEL = "claude-sonnet-5-5"
    }
}

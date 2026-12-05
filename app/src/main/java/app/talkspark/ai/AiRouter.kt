package app.talkspark.ai

import app.talkspark.data.AiProvider
import app.talkspark.data.ApiKind
import app.talkspark.data.AppSettings
import java.io.IOException

data class Turn(val role: String, val text: String) {
    companion object {
        const val USER = "user"
        const val ASSISTANT = "assistant"
    }
}

data class AiLocation(val city: String = "", val countryCode: String = "", val timeZone: String = "")

/** Model output text plus (url, title) pairs of any web pages the provider searched. */
data class AiText(val text: String, val sources: List<Pair<String, String>> = emptyList(), val provider: String = "")

class NoAiKeyException : IOException("No AI key set — add one in Profile → AI providers")

data class ProviderTestResult(val ok: Boolean, val message: String, val millis: Long)

/**
 * Routes every AI feature (Spark, Learn, Grow, Script Studio, coaches) to the user's preferred provider,
 * falling back to other providers that have keys.
 */
object AiRouter {
    private val claude = ClaudeService()
    private val gemini = GeminiService()
    private val openAi = OpenAiCompatService()

    fun available(s: AppSettings): Boolean = s.aiOrder().isNotEmpty()

    /** Calls one specific provider. */
    suspend fun completeWith(
        p: AiProvider,
        s: AppSettings,
        system: String,
        turns: List<Turn>,
        search: Boolean,
        maxSearches: Int = 3,
        location: AiLocation? = null,
        maxTokens: Int = 6000
    ): AiText {
        val cfg = s.config(p)
        if (cfg.apiKey.isBlank()) throw IOException("No ${p.label} key")
        val out = when (p.kind) {
            ApiKind.ANTHROPIC -> claude.complete(
                cfg.apiKey, cfg.model, system, turns,
                maxSearches = if (search) maxSearches else 0, location = location, maxTokens = maxTokens
            )
            ApiKind.GEMINI -> gemini.complete(cfg.apiKey, cfg.model, system, turns, search = search, maxTokens = maxOf(maxTokens, 8192))
            ApiKind.OPENAI_COMPATIBLE -> {
                // These endpoints have no live web search here: tell the model to rely on supplied facts.
                val sys = if (search) system + NO_SEARCH_NOTE else system
                openAi.complete(
                    baseUrl = cfg.baseUrl, apiKey = cfg.apiKey, model = cfg.model, system = sys, turns = turns,
                    maxTokens = maxTokens,
                    useMaxCompletionTokens = p == AiProvider.OPENAI,
                    extraHeaders = if (p == AiProvider.OPENROUTER) mapOf("X-Title" to "TalkSpark") else emptyMap()
                )
            }
        }
        return out.copy(provider = p.label)
    }

    /** Calls the preferred provider, then any other ready provider if it fails. */
    suspend fun complete(
        s: AppSettings,
        system: String,
        turns: List<Turn>,
        search: Boolean,
        maxSearches: Int = 3,
        location: AiLocation? = null,
        maxTokens: Int = 6000
    ): AiText {
        val order = s.aiOrder()
        if (order.isEmpty()) throw NoAiKeyException()
        val errors = mutableListOf<String>()
        for (p in order) {
            try {
                return completeWith(p, s, system, turns, search, maxSearches, location, maxTokens)
            } catch (e: Exception) {
                errors += "${p.label}: ${e.message?.take(120)}"
            }
        }
        throw IOException(errors.joinToString(" · "))
    }

    /** Verifies a key by asking for a real (tiny) generation, not just listing models. */
    suspend fun test(p: AiProvider, s: AppSettings): ProviderTestResult {
        val start = System.currentTimeMillis()
        return try {
            val out = completeWith(
                p, s.copy(useAi = true),
                "You are a connection test. Reply with exactly: OK",
                listOf(Turn(Turn.USER, "Reply with exactly: OK")),
                search = false, maxTokens = 400
            )
            val ms = System.currentTimeMillis() - start
            ProviderTestResult(true, "Connected · ${s.modelFor(p)} replied “${out.text.take(40)}”", ms)
        } catch (e: Exception) {
            ProviderTestResult(false, e.message?.take(160) ?: "Failed", System.currentTimeMillis() - start)
        }
    }

    private const val NO_SEARCH_NOTE = "\n\nNote: in this request you do not have live web access. Use the headlines and facts " +
        "provided plus your own knowledge, say when something may be out of date, and leave any \"url\" fields empty " +
        "unless the URL was given to you — never invent links."
}

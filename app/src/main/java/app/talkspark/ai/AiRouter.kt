package app.talkspark.ai

import app.talkspark.data.AiProvider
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

class NoAiKeyException : IOException("No AI key set — add a Claude or Gemini key in Settings")

/** Calls the preferred provider, falling back to the other one if it has a key. */
object AiRouter {
    private val claude = ClaudeService()
    private val gemini = GeminiService()

    fun available(s: AppSettings): Boolean = s.aiOrder().isNotEmpty()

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
                val out = when (p) {
                    AiProvider.CLAUDE -> claude.complete(
                        s.apiKey, s.model, system, turns,
                        maxSearches = if (search) maxSearches else 0, location = location, maxTokens = maxTokens
                    )
                    AiProvider.GEMINI -> gemini.complete(
                        s.geminiApiKey, s.geminiModel, system, turns, search = search, maxTokens = maxOf(maxTokens, 8192)
                    )
                }
                return out.copy(provider = p.label)
            } catch (e: Exception) {
                errors += "${p.label}: ${e.message?.take(120)}"
            }
        }
        throw IOException(errors.joinToString(" · "))
    }
}

package app.talkspark.ai

import app.talkspark.data.AppJson
import app.talkspark.data.HotTopic
import app.talkspark.data.LiveContext
import app.talkspark.data.Safety
import app.talkspark.data.Situation
import app.talkspark.data.Suggestion
import app.talkspark.data.SuggestionResult
import app.talkspark.engine.SafetyFilter
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString

/** JSON shape both Claude and Gemini are asked to return (see [PromptBuilder.SYSTEM]). */
@Serializable
internal data class AiLine(val text: String = "", val why: String? = null)

@Serializable
internal data class AiTopic(
    val title: String = "",
    val summary: String = "",
    val hook: String = "",
    val source: String = "",
    val url: String = "",
    val safety: String = "SAFE"
)

@Serializable
internal data class AiPayload(
    val openers: List<AiLine> = emptyList(),
    val followUps: List<AiLine> = emptyList(),
    val hotTopics: List<AiTopic> = emptyList(),
    val avoid: List<String> = emptyList(),
    val exits: List<AiLine> = emptyList(),
    val tips: List<String> = emptyList()
)

internal object AiParsing {

    fun parse(text: String): AiPayload? {
        val fenced = Regex("```(?:json)?\\s*(\\{[\\s\\S]*?\\})\\s*```").find(text)?.groupValues?.get(1)
        val candidate = fenced ?: run {
            val start = text.indexOf('{')
            val end = text.lastIndexOf('}')
            if (start >= 0 && end > start) text.substring(start, end + 1) else null
        } ?: return null
        return runCatching { AppJson.decodeFromString<AiPayload>(candidate) }.getOrNull()
    }

    /**
     * @param searched (url, title) pairs the provider's search tool actually returned —
     *                 used to fill in a missing source link for a topic.
     */
    fun toResult(
        payload: AiPayload,
        situation: Situation,
        ctx: LiveContext,
        searched: List<Pair<String, String>>,
        engine: String
    ): SuggestionResult {
        val topics = payload.hotTopics.filter { it.title.isNotBlank() }.map { t ->
            val fallback = searched.firstOrNull { (_, title) -> title.contains(t.title.take(20), ignoreCase = true) }
                ?: searched.firstOrNull { (_, title) -> t.source.isNotBlank() && title.contains(t.source, ignoreCase = true) }
            HotTopic(
                title = t.title,
                summary = t.summary,
                hook = t.hook,
                source = t.source.ifBlank { fallback?.second.orEmpty() },
                url = t.url.takeIf { it.startsWith("http") } ?: fallback?.first.orEmpty(),
                safety = stricter(SafetyFilter.parse(t.safety), SafetyFilter.classify(t.title)),
                category = "RESEARCHED"
            )
        }
        return SuggestionResult(
            situation = situation,
            openers = payload.openers.toSuggestions(),
            followUps = payload.followUps.toSuggestions(),
            hotTopics = topics,
            avoid = payload.avoid.filter { it.isNotBlank() },
            exits = payload.exits.toSuggestions(),
            tips = payload.tips.filter { it.isNotBlank() },
            contextChips = ctx.chips(),
            engine = engine
        )
    }

    private fun List<AiLine>.toSuggestions() =
        filter { it.text.isNotBlank() }.map { Suggestion(it.text.trim(), it.why?.trim()?.ifBlank { null }) }

    /** SAFE < CAUTION < AVOID — keep the stricter rating. */
    private fun stricter(a: Safety, b: Safety): Safety = if (a.ordinal >= b.ordinal) a else b
}

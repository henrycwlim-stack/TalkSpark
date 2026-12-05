package app.talkspark.learn

import app.talkspark.data.AppJson
import app.talkspark.net.Http
import app.talkspark.net.arr
import app.talkspark.net.obj
import app.talkspark.net.str
import java.io.IOException
import java.net.URLEncoder
import kotlin.random.Random

/**
 * Key-free fallback: builds a basic micro-course from Wikipedia's plain-text extract and
 * auto-generates recall challenges (blanks, fix-the-mistake, true/false, matching).
 */
object WikiCourseBuilder {

    private val SKIP = setOf("see also", "references", "external links", "notes", "further reading", "bibliography",
        "sources", "citations", "footnotes", "gallery", "works cited", "explanatory notes")

    suspend fun build(topic: String, depth: Depth): Course {
        val q = URLEncoder.encode(topic.trim(), "UTF-8")
        // 1) Resolve the best-matching article title.
        val searchBody = Http.getText(
            "https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch=$q&srlimit=1&format=json&formatversion=2"
        )
        val title = AppJson.parseToJsonElement(searchBody).obj()?.get("query").obj()?.get("search").arr()
            ?.firstOrNull().obj()?.get("title").str() ?: throw IOException("No Wikipedia article found for “$topic”")
        // 2) Plain-text extract with section headings.
        val t = URLEncoder.encode(title, "UTF-8")
        val body = Http.getText(
            "https://en.wikipedia.org/w/api.php?action=query&prop=extracts&explaintext=1&exsectionformat=wiki" +
                "&redirects=1&titles=$t&format=json&formatversion=2"
        )
        val extract = AppJson.parseToJsonElement(body).obj()?.get("query").obj()?.get("pages").arr()
            ?.firstOrNull().obj()?.get("extract").str().orEmpty()
        if (extract.isBlank()) throw IOException("Wikipedia article was empty")
        return fromExtract(topic, title, extract, depth)
    }

    /** Pure function (testable): turns a wiki-format plain-text extract into a course. */
    fun fromExtract(topic: String, title: String, extract: String, depth: Depth, rnd: Random = Random(title.hashCode())): Course {
        val sections = splitSections(extract)
        val intro = sections.firstOrNull()?.second.orEmpty()
        val rest = sections.drop(1).filter { (h, b) -> h.lowercase() !in SKIP && b.length > 200 }
        // Deeper levels skip further into the article.
        val skip = when (depth) { Depth.NOVICE, Depth.CURIOUS -> 0; Depth.INTERMEDIATE -> 0; Depth.ADVANCED -> 1; Depth.EXPERT -> 2 }
        val picked = rest.drop(skip.coerceAtMost((rest.size - 3).coerceAtLeast(0))).take(4)

        val raw = buildList {
            add("The big picture" to intro)
            picked.forEach { add(it) }
        }.filter { it.second.isNotBlank() }

        val lessonBodies = raw.map { (h, b) -> h to trimToWords(b, if (depth.ordinal <= 1) 130 else 165) }
        val terms = lessonBodies.flatMap { candidateTerms(it.second) }.distinct()

        val types = listOf(ChallengeType.FILL_BLANK, ChallengeType.FIX_MISTAKE, ChallengeType.QUIZ, ChallengeType.FILL_BLANK, ChallengeType.MATCH)
        val lessons = lessonBodies.mapIndexed { i, (h, b) ->
            val ch = when (types[i % types.size]) {
                ChallengeType.MATCH -> matchFrom(lessonBodies, rnd) ?: blankFrom(b, terms, rnd)
                ChallengeType.FIX_MISTAKE -> mistakeFrom(b, terms, rnd) ?: blankFrom(b, terms, rnd)
                ChallengeType.QUIZ -> trueFalseFrom(b, terms, rnd) ?: blankFrom(b, terms, rnd)
                else -> blankFrom(b, terms, rnd)
            }
            Lesson(h, b, ch)
        }

        val firstSentences = lessonBodies.mapNotNull { sentences(it.second).firstOrNull() }
        val numeric = lessonBodies.flatMap { sentences(it.second) }.filter { Regex("\\d").containsMatchIn(it) && it.length < 220 }
        return Course(
            topic = topic,
            title = title,
            emoji = "📖",
            tagline = sentences(intro).firstOrNull()?.take(140).orEmpty(),
            depth = depth,
            lessons = lessons,
            summary = CourseSummary(
                keyPoints = firstSentences.take(4).map { it.take(160) },
                talkingPoints = numeric.take(3).map { "I was reading that ${it.replaceFirstChar { c -> c.lowercase() }.take(180)}" },
                questionsToAsk = listOf(
                    "Have you ever come across $title?",
                    "What do you think most people get wrong about $title?",
                    "If you could ask an expert one thing about $title, what would it be?"
                ),
                funFact = numeric.getOrNull(3)?.take(180) ?: firstSentences.lastOrNull().orEmpty()
            ),
            sources = listOf(Source("Wikipedia: $title", "https://en.wikipedia.org/wiki/" + URLEncoder.encode(title.replace(' ', '_'), "UTF-8"))),
            engine = "Wikipedia (add an AI key for researched courses)"
        )
    }

    // ------------------------------------------------------------------ text helpers

    fun splitSections(extract: String): List<Pair<String, String>> {
        val out = mutableListOf<Pair<String, String>>()
        var heading = "Introduction"
        val buf = StringBuilder()
        extract.lines().forEach { line ->
            val m = Regex("^(={2,})\\s*(.+?)\\s*\\1\\s*$").find(line.trim())
            if (m != null) {
                // Only top-level (==) sections start a new lesson; subsections merge into their parent.
                if (m.groupValues[1].length == 2) {
                    out += heading to buf.toString().trim(); buf.clear(); heading = m.groupValues[2]
                }
            } else if (line.isNotBlank()) buf.append(line.trim()).append(' ')
        }
        out += heading to buf.toString().trim()
        return out.filter { it.second.isNotBlank() || it.first == "Introduction" }
    }

    fun sentences(text: String): List<String> =
        text.split(Regex("(?<=[.!?])\\s+(?=[A-Z0-9“\"(])")).map { it.trim() }.filter { it.length > 25 }

    fun trimToWords(text: String, maxWords: Int): String {
        val out = StringBuilder()
        var words = 0
        for (s in sentences(text)) {
            val w = s.split(Regex("\\s+")).size
            if (words > 0 && words + w > maxWords) break
            if (out.isNotEmpty()) out.append(if (words > maxWords / 2 && out.indexOf("\n\n") < 0) "\n\n" else " ")
            out.append(s); words += w
        }
        return out.toString().ifBlank { text.take(900) }
    }

    /** Years, numbers with units, and Capitalised Multi-Word names (not at sentence start). */
    fun candidateTerms(text: String): List<String> {
        val years = Regex("\\b(1[0-9]{3}|20[0-9]{2})\\b").findAll(text).map { it.value }
        val names = Regex("(?<=[a-z,;] )([A-Z][a-z]+(?: [A-Z][a-z]+){0,2})").findAll(text).map { it.value }
            .filter { it.length > 3 && it !in COMMON_CAPS }
        return (years + names).toList().distinct()
    }

    private val COMMON_CAPS = setOf("The", "This", "These", "However", "In", "It", "He", "She", "They", "As", "On", "At", "For")

    private fun blankFrom(body: String, terms: List<String>, rnd: Random): Challenge? {
        val sents = sentences(body).shuffled(rnd)
        for (s in sents) {
            val term = candidateTerms(s).firstOrNull() ?: continue
            val distractors = sameKind(term, terms).filter { it != term && it !in s }.shuffled(rnd).take(3)
            if (distractors.size < 2) continue
            val opts = (distractors + term).shuffled(rnd)
            return Challenge(
                type = ChallengeType.FILL_BLANK,
                prompt = s.replaceFirst(term, "____"),
                options = opts, answerIndex = opts.indexOf(term),
                explanation = "From the lesson: “${s.take(200)}”"
            )
        }
        return null
    }

    private fun mistakeFrom(body: String, terms: List<String>, rnd: Random): Challenge? {
        for (s in sentences(body).shuffled(rnd)) {
            val term = candidateTerms(s).firstOrNull() ?: continue
            val wrong = sameKind(term, terms).filter { it != term && it !in s }.shuffled(rnd)
            if (wrong.size < 2) continue
            val bad = wrong.first()
            val opts = (wrong.drop(1).take(2) + term).shuffled(rnd)
            return Challenge(
                type = ChallengeType.FIX_MISTAKE,
                prompt = "Fix the mistake: “${s.replaceFirst(term, bad).take(220)}” — what should replace “$bad”?",
                options = opts, answerIndex = opts.indexOf(term),
                explanation = "The lesson says: “${s.take(200)}”"
            )
        }
        return null
    }

    private fun trueFalseFrom(body: String, terms: List<String>, rnd: Random): Challenge? {
        for (s in sentences(body).shuffled(rnd)) {
            val term = candidateTerms(s).firstOrNull() ?: continue
            val swap = sameKind(term, terms).filter { it != term && it !in s }.randomOrNull(rnd) ?: continue
            val makeFalse = rnd.nextBoolean()
            val statement = if (makeFalse) s.replaceFirst(term, swap) else s
            return Challenge(
                type = ChallengeType.QUIZ,
                prompt = "True or false? “${statement.take(220)}”",
                options = listOf("True", "False"), answerIndex = if (makeFalse) 1 else 0,
                explanation = if (makeFalse) "False — it's $term, not $swap." else "True, straight from the lesson."
            )
        }
        return null
    }

    private fun matchFrom(lessons: List<Pair<String, String>>, rnd: Random): Challenge? {
        val pairs = lessons.drop(1).mapNotNull { (h, b) ->
            candidateTerms(b).firstOrNull()?.let { MatchPair(h, it) }
        }.distinctBy { it.right }.shuffled(rnd).take(4)
        if (pairs.size < 3) return null
        return Challenge(
            type = ChallengeType.MATCH,
            prompt = "Match each lesson to a detail it mentioned",
            pairs = pairs,
            explanation = pairs.joinToString("; ") { "${it.left} → ${it.right}" }
        )
    }

    private fun sameKind(term: String, terms: List<String>): List<String> {
        val isYear = Regex("^\\d{4}$").matches(term)
        return terms.filter { Regex("^\\d{4}$").matches(it) == isYear }
    }
}

package app.talkspark.net

import android.util.Xml
import app.talkspark.data.NewsItem
import app.talkspark.data.SessionInput
import app.talkspark.data.Situation
import app.talkspark.data.SituationGroup
import app.talkspark.engine.SafetyFilter
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.URLEncoder
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

data class NewsQuery(val url: String, val category: String, val label: String = "", val take: Int = 6)

/**
 * Live "what's hot right now" research via Google News RSS (no key needed).
 * Builds a query plan from the situation, place and the recipients' interests/roles,
 * fetches in parallel, de-duplicates and tags each headline with a small-talk safety level.
 */
object NewsService {

    fun plan(input: SessionInput, situation: Situation, countryCode: String, city: String): List<NewsQuery> {
        val cc = countryCode.ifBlank { "US" }.uppercase()
        val locale = "hl=en-$cc&gl=$cc&ceid=$cc:en"
        val base = "https://news.google.com/rss"
        fun section(topic: String) = NewsQuery("$base/headlines/section/topic/$topic?$locale", topic)
        fun search(q: String, cat: String, label: String, take: Int = 5) = NewsQuery(
            "$base/search?q=${URLEncoder.encode("$q when:7d", "UTF-8")}&$locale", cat, label, take
        )

        val queries = mutableListOf(NewsQuery("$base?$locale", "TOP", "Top stories", 8))
        when (situation.group) {
            SituationGroup.WORK -> {
                queries += section("BUSINESS"); queries += section("TECHNOLOGY"); queries += section("SPORTS")
            }
            SituationGroup.ROMANTIC, SituationGroup.SOCIAL -> {
                queries += section("ENTERTAINMENT"); queries += section("SPORTS"); queries += section("SCIENCE")
            }
            SituationGroup.FAMILY -> {
                queries += section("ENTERTAINMENT"); queries += section("HEALTH"); queries += section("SPORTS")
            }
            else -> {
                queries += section("ENTERTAINMENT"); queries += section("SPORTS"); queries += section("TECHNOLOGY")
            }
        }
        if (city.isNotBlank()) {
            queries += search("$city events this week", "CITY", city)
            queries += search("$city new food opening", "CITY", city, 4)
        }
        input.recipients.flatMap { it.interests }.map { it.trim() }.filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }.take(4)
            .forEach { queries += search(it, "INTEREST", it) }
        input.recipients.map { it.role.trim() }.filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }.take(2)
            .forEach { queries += search(it.take(40), "INDUSTRY", it.take(40), 4) }
        if (input.venue.isNotBlank() && input.venue.length > 3) {
            queries += search(input.venue.take(50), "VENUE", input.venue.take(50), 3)
        }
        return queries
    }

    suspend fun fetch(queries: List<NewsQuery>): List<NewsItem> = coroutineScope {
        val all = queries.map { q ->
            async { runCatching { parse(Http.getText(q.url), q) }.getOrDefault(emptyList()) }
        }.awaitAll().flatten()
        val seen = HashSet<String>()
        all.filter { seen.add(normalise(it.title)) }
    }

    private fun normalise(title: String) =
        title.lowercase().filter { it.isLetterOrDigit() }.take(60)

    fun parse(xml: String, q: NewsQuery): List<NewsItem> {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xml))

        val out = mutableListOf<NewsItem>()
        var inItem = false
        var tag: String? = null
        var title = StringBuilder()
        var link = StringBuilder()
        var pub = StringBuilder()
        var source = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT && out.size < q.take) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    tag = parser.name
                    if (tag == "item") {
                        inItem = true
                        title = StringBuilder(); link = StringBuilder(); pub = StringBuilder(); source = StringBuilder()
                    }
                }
                XmlPullParser.TEXT -> if (inItem) {
                    when (tag) {
                        "title" -> title.append(parser.text)
                        "link" -> link.append(parser.text)
                        "pubDate" -> pub.append(parser.text)
                        "source" -> source.append(parser.text)
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "item" && inItem) {
                        inItem = false
                        val src = source.toString().trim()
                        var t = title.toString().trim()
                        if (src.isNotEmpty() && t.endsWith(" - $src")) t = t.removeSuffix(" - $src").trim()
                        if (t.isNotEmpty()) {
                            out += NewsItem(
                                title = t,
                                source = src,
                                url = link.toString().trim(),
                                publishedAt = parseDate(pub.toString().trim()),
                                category = q.category,
                                label = q.label,
                                safety = SafetyFilter.classify(t)
                            )
                        }
                    }
                    tag = null
                }
            }
            event = parser.next()
        }
        return out
    }

    private fun parseDate(s: String): Long? =
        runCatching { ZonedDateTime.parse(s, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli() }.getOrNull()
}

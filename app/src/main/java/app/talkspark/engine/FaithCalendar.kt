package app.talkspark.engine

import app.talkspark.data.Holiday
import app.talkspark.data.Recipient
import app.talkspark.data.Religion

/**
 * Links festivals to the religions / cultural backgrounds that typically celebrate them.
 * Used only to (a) offer a warm, *asked-not-assumed* festival opener and the right greeting,
 * (b) phrase other faiths' holidays neutrally ("the public holiday"), and (c) flag etiquette
 * such as fasting periods. Never used to guess interests.
 */
object FaithCalendar {

    private data class Rule(
        val keys: List<String>,
        val religions: Set<Religion>,
        val cultures: List<String> = emptyList()
    )

    private val rules = listOf(
        Rule(
            listOf("chinese new year", "lunar new year", "spring festival", "mid-autumn", "mooncake", "qingming", "dragon boat", "hungry ghost"),
            setOf(Religion.TAOIST),
            listOf("chinese", "peranakan", "hokkien", "teochew", "cantonese", "hakka", "hainanese", "vietnamese", "korean", "taiwanese")
        ),
        Rule(
            listOf("hari raya", "eid", "ramadan", "muharram", "islamic new year", "prophet muhammad", "maulidur", "isra"),
            setOf(Religion.MUSLIM),
            listOf("malay")
        ),
        Rule(
            listOf("deepavali", "diwali", "thaipusam", "pongal", "holi", "navaratri", "janmashtami", "ganesh"),
            setOf(Religion.HINDU, Religion.SIKH),
            listOf("indian", "tamil")
        ),
        Rule(listOf("vesak", "buddha"), setOf(Religion.BUDDHIST)),
        Rule(listOf("christmas", "good friday", "easter", "ascension", "whit"), setOf(Religion.CHRISTIAN), listOf("eurasian")),
        Rule(listOf("hanukkah", "chanukah", "rosh hashanah", "yom kippur", "passover", "pesach", "sukkot", "purim"), setOf(Religion.JEWISH)),
        Rule(listOf("vaisakhi", "baisakhi", "gurpurab", "guru nanak"), setOf(Religion.SIKH), listOf("punjabi"))
    )

    private fun ruleFor(holidayName: String): Rule? {
        val n = holidayName.lowercase()
        return rules.firstOrNull { r -> r.keys.any { n.contains(it) } }
    }

    /** Is this a religious / cultural festival (vs. a civic one like National Day)? */
    fun isFaithOrCultural(holidayName: String): Boolean = ruleFor(holidayName) != null

    private val solemn = listOf("good friday", "yom kippur", "qingming", "hungry ghost", "ashura", "tisha")

    /** Days of remembrance / mourning: never "celebrate" or "Happy …". */
    fun isSolemn(holidayName: String): Boolean = solemn.any { holidayName.lowercase().contains(it) }

    /** Might this person celebrate it? Based on stated religion or cultural background only. */
    fun mayCelebrate(holidayName: String, r: Recipient): Boolean {
        if (isSolemn(holidayName)) return false
        val rule = ruleFor(holidayName) ?: return false
        if (r.religion in rule.religions) return true
        val bg = (r.ethnicity + " " + r.culture).lowercase()
        // A stated different religion overrides a cultural guess (e.g. a Malay Christian).
        val statedOther = r.religion != Religion.UNKNOWN && r.religion != Religion.NONE && r.religion !in rule.religions
        return !statedOther && rule.cultures.any { bg.contains(it) }
    }

    /** True if we have *some* background for everyone and nobody is likely to celebrate it. */
    fun likelyNotTheirs(holiday: Holiday, people: List<Recipient>): Boolean =
        isSolemn(holiday.name) || (isFaithOrCultural(holiday.name) && people.isNotEmpty() &&
            people.all { it.hasBackground } && people.none { mayCelebrate(holiday.name, it) })

    fun greeting(holidayName: String): String {
        val n = holidayName.lowercase()
        return when {
            "hari raya haji" in n || "eid al-adha" in n || "eid ul-adha" in n -> "Selamat Hari Raya Haji"
            "hari raya" in n -> "Selamat Hari Raya"
            "eid" in n -> "Eid Mubarak"
            "chinese new year" in n || "lunar new year" in n || "spring festival" in n -> "Gong xi fa cai"
            "christmas" in n -> "Merry Christmas"
            "vesak" in n -> "Happy Vesak Day"
            "hanukkah" in n || "chanukah" in n -> "Happy Hanukkah"
            "rosh hashanah" in n -> "Shanah tovah"
            "deepavali" in n || "diwali" in n -> "Happy Deepavali"
            else -> "Happy $holidayName"
        }
    }

    /** Eid al-Fitr / Hari Raya Puasa within ~30 days ⇒ Ramadan is probably under way. */
    fun ramadanLikely(holidays: List<Holiday>): Boolean = holidays.any { h ->
        val n = h.name.lowercase()
        ("hari raya puasa" in n || "fitr" in n) && h.daysAway in 0..30
    }
}

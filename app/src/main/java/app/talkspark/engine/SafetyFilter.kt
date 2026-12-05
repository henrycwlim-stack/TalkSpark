package app.talkspark.engine

import app.talkspark.data.Safety

/**
 * Classifies a headline for small-talk suitability.
 * AVOID   – tragedy, violence, crime, hard politics: never an opener.
 * CAUTION – economy, health, disasters, labour: only if the other person raises it.
 * SAFE    – everything else (entertainment, sport, food, tech, culture, local events…).
 */
object SafetyFilter {

    private val avoidTerms = listOf(
        "killed", "kills", "dead", "death", "deaths", "dies", "died", "murder", "shooting", "gunman",
        "stabbing", "stabbed", "war", "missile", "airstrike", "air strike", "attack", "terror",
        "terrorist", "bomb", "bombing", "explosion", "hostage", "rape", "sexual", "assault", "abuse",
        "suicide", "massacre", "genocide", "fatal", "victim", "victims", "funeral", "overdose",
        "kidnap", "kidnapped", "arrested", "charged", "jailed", "sentenced", "prison", "manslaughter",
        "scandal", "election", "elections", "ballot", "vote", "voters", "polls", "referendum",
        "protest", "protesters", "riot", "coup", "sanctions", "abortion", "immigration", "refugee",
        "refugees", "racist", "racism", "extremist", "militant", "troops", "invasion", "ceasefire",
        "drowned", "corpse", "body found", "crash kills"
    )

    private val cautionTerms = listOf(
        "layoff", "layoffs", "laid off", "retrench", "retrenchment", "job cuts", "bankrupt",
        "bankruptcy", "recession", "inflation", "tariff", "tariffs", "lawsuit", "sued", "court",
        "trial", "verdict", "minister", "president", "parliament", "senate", "congress", "government",
        "policy", "tax", "outbreak", "pandemic", "virus", "cancer", "disease", "hospital",
        "hospitalised", "hospitalized", "injured", "injury", "earthquake", "typhoon", "hurricane",
        "flood", "floods", "wildfire", "strike", "crash", "accident", "religion", "religious",
        "stocks plunge", "market crash", "crypto crash", "scam", "fraud", "hack", "breach"
    )

    private val avoidRegex = buildRegex(avoidTerms)
    private val cautionRegex = buildRegex(cautionTerms)

    private fun buildRegex(terms: List<String>): Regex =
        Regex("\\b(" + terms.joinToString("|") { Regex.escape(it) } + ")\\b", RegexOption.IGNORE_CASE)

    fun classify(text: String): Safety = when {
        avoidRegex.containsMatchIn(text) -> Safety.AVOID
        cautionRegex.containsMatchIn(text) -> Safety.CAUTION
        else -> Safety.SAFE
    }

    fun parse(value: String?): Safety = when (value?.trim()?.uppercase()) {
        "AVOID" -> Safety.AVOID
        "CAUTION" -> Safety.CAUTION
        else -> Safety.SAFE
    }
}

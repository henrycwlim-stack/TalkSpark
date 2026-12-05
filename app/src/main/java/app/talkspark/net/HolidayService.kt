package app.talkspark.net

import app.talkspark.data.AppJson
import app.talkspark.data.Holiday
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Upcoming public holidays from Nager.Date (free, no key) merged with a small built-in list of
 * widely observed dates, so there is always something timely even offline.
 */
object HolidayService {

    private const val WINDOW_DAYS = 45

    suspend fun upcoming(countryCode: String, today: LocalDate): List<Holiday> {
        val fromApi = runCatching {
            val body = Http.getText("https://date.nager.at/api/v3/NextPublicHolidays/$countryCode")
            AppJson.parseToJsonElement(body).arr().orEmpty().mapNotNull { el ->
                val o = el.obj() ?: return@mapNotNull null
                val date = runCatching { LocalDate.parse(o["date"].str()) }.getOrNull() ?: return@mapNotNull null
                val name = o["name"].str() ?: o["localName"].str() ?: return@mapNotNull null
                Holiday(name, date.toString(), ChronoUnit.DAYS.between(today, date).toInt(), true)
            }
        }.getOrDefault(emptyList())
        return merge(fromApi, builtIn(today))
    }

    fun builtIn(today: LocalDate): List<Holiday> {
        val fixed = listOf(
            1 to 1 to "New Year's Day",
            2 to 14 to "Valentine's Day",
            3 to 8 to "International Women's Day",
            4 to 22 to "Earth Day",
            10 to 31 to "Halloween",
            11 to 11 to "11.11 sales",
            12 to 25 to "Christmas",
            12 to 31 to "New Year's Eve"
        )
        return fixed.map { (md, name) ->
            val (m, d) = md
            var date = LocalDate.of(today.year, m, d)
            if (date.isBefore(today)) date = date.plusYears(1)
            Holiday(name, date.toString(), ChronoUnit.DAYS.between(today, date).toInt(), false)
        }.filter { it.daysAway in 0..WINDOW_DAYS }
    }

    private fun merge(api: List<Holiday>, local: List<Holiday>): List<Holiday> {
        val seen = mutableSetOf<String>()
        return (api + local)
            .filter { it.daysAway in 0..WINDOW_DAYS }
            .sortedBy { it.daysAway }
            .filter { h ->
                val key = h.name.lowercase().replace("day", "").filter { it.isLetter() }.take(8)
                seen.add(key) && seen.add(h.date + key)
            }
            .take(4)
    }
}

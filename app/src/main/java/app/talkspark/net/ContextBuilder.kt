package app.talkspark.net

import app.talkspark.data.AppSettings
import app.talkspark.data.DayPart
import app.talkspark.data.GeoPoint
import app.talkspark.data.LiveContext
import app.talkspark.data.SessionInput
import app.talkspark.engine.RuleEngine
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeout
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs

/** Assembles timing + environment + live research into one [LiveContext]. Every source fails soft. */
object ContextBuilder {

    suspend fun build(
        input: SessionInput,
        settings: AppSettings,
        progress: (String) -> Unit = {}
    ): LiveContext = coroutineScope {
        val now = ZonedDateTime.now()
        val warnings = mutableListOf<String>()
        val city = input.city.ifBlank { settings.defaultCity }.trim()

        progress("Locating ${city.ifBlank { "you" }}…")
        val geo: GeoPoint? = input.geo ?: if (city.isNotBlank()) {
            runCatching { withTimeout(8_000) { WeatherService.geocode(city) } }
                .onFailure { warnings += "Couldn't look up \"$city\" (offline?)" }
                .getOrNull()
        } else null

        val cc = settings.countryCode.trim().uppercase(Locale.ROOT)
            .ifBlank { geo?.countryCode.orEmpty() }
            .ifBlank { Locale.getDefault().country.uppercase(Locale.ROOT) }
            .ifBlank { "US" }

        progress("Checking weather, holidays and today's headlines…")
        val weatherJob = async {
            geo?.let { g -> runCatching { withTimeout(10_000) { WeatherService.forecast(g) } }.getOrNull() }
        }
        val holidayJob = async {
            runCatching { withTimeout(10_000) { HolidayService.upcoming(cc, now.toLocalDate()) } }
                .getOrElse { HolidayService.builtIn(now.toLocalDate()) }
        }
        val newsJob = async {
            if (!settings.liveNews) emptyList()
            else runCatching {
                withTimeout(15_000) {
                    val situation = RuleEngine.effectiveSituation(input)
                    NewsService.fetch(NewsService.plan(input, situation, cc, city.ifBlank { geo?.name.orEmpty() }))
                }
            }.getOrElse { warnings += "Live headlines unavailable"; emptyList() }
        }

        val weather = weatherJob.await()
        if (geo != null && weather == null) warnings += "Weather unavailable"
        val holidays = holidayJob.await()
        val news = newsJob.await()

        LiveContext(
            dateLabel = now.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)),
            dayPart = dayPart(now.hour),
            weekday = now.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH),
            isWeekend = now.dayOfWeek.value >= 6,
            dayOfWeek = now.dayOfWeek.value,
            month = now.monthValue,
            dayOfMonth = now.dayOfMonth,
            hour = now.hour,
            timeZone = now.zone.id,
            countryCode = cc,
            city = city.ifBlank { geo?.name.orEmpty() },
            season = season(now.monthValue, geo?.lat),
            geo = geo,
            weather = weather,
            holidays = holidays,
            news = news,
            warnings = warnings
        )
    }

    fun dayPart(hour: Int): DayPart = when (hour) {
        in 5..7 -> DayPart.EARLY_MORNING
        in 8..11 -> DayPart.MORNING
        in 12..13 -> DayPart.LUNCH
        in 14..16 -> DayPart.AFTERNOON
        in 17..21 -> DayPart.EVENING
        else -> DayPart.NIGHT
    }

    /** Null in the tropics, where "seasons" make poor small talk; the weather does the work instead. */
    fun season(month: Int, lat: Double?): String? {
        if (lat == null || abs(lat) < 23.5) return null
        val north = lat > 0
        val s = when (month) {
            12, 1, 2 -> if (north) "winter" else "summer"
            3, 4, 5 -> if (north) "spring" else "autumn"
            6, 7, 8 -> if (north) "summer" else "winter"
            else -> if (north) "autumn" else "spring"
        }
        return s
    }
}

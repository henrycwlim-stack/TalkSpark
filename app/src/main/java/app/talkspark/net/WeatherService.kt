package app.talkspark.net

import app.talkspark.data.AppJson
import app.talkspark.data.GeoPoint
import app.talkspark.data.WeatherInfo
import java.net.URLEncoder
import java.util.Locale

/** Open-Meteo (free, no API key): geocoding + current/tomorrow forecast. */
object WeatherService {

    suspend fun geocode(city: String): GeoPoint? {
        val q = URLEncoder.encode(city.trim(), "UTF-8")
        val body = Http.getText("https://geocoding-api.open-meteo.com/v1/search?name=$q&count=1&language=en&format=json")
        val first = AppJson.parseToJsonElement(body).obj()?.get("results").arr()?.firstOrNull().obj() ?: return null
        val lat = first["latitude"].dbl() ?: return null
        val lon = first["longitude"].dbl() ?: return null
        return GeoPoint(
            lat = lat,
            lon = lon,
            name = first["name"].str() ?: city,
            countryCode = first["country_code"].str().orEmpty().uppercase(Locale.ROOT)
        )
    }

    suspend fun forecast(geo: GeoPoint): WeatherInfo? {
        val url = "https://api.open-meteo.com/v1/forecast?latitude=${geo.lat}&longitude=${geo.lon}" +
            "&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m" +
            "&daily=weather_code,temperature_2m_max,precipitation_probability_max" +
            "&timezone=auto&forecast_days=2"
        val root = AppJson.parseToJsonElement(Http.getText(url)).obj() ?: return null
        val cur = root["current"].obj() ?: return null
        val code = cur["weather_code"].int() ?: 0
        val daily = root["daily"].obj()
        val tCode = daily?.get("weather_code").arr()?.getOrNull(1).int()
        return WeatherInfo(
            tempC = cur["temperature_2m"].dbl() ?: return null,
            code = code,
            description = describe(code),
            humidity = cur["relative_humidity_2m"].int(),
            windKmh = cur["wind_speed_10m"].dbl(),
            tomorrowDescription = tCode?.let { describe(it).lowercase(Locale.ROOT) }.orEmpty(),
            tomorrowMaxC = daily?.get("temperature_2m_max").arr()?.getOrNull(1).dbl(),
            tomorrowRainPct = daily?.get("precipitation_probability_max").arr()?.getOrNull(1).int()
        )
    }

    /** WMO weather interpretation codes. */
    fun describe(code: Int): String = when (code) {
        0 -> "Clear"
        1 -> "Mostly clear"
        2 -> "Partly cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy"
        in 51..57 -> "Drizzle"
        in 61..67 -> "Rain"
        in 71..77 -> "Snow"
        in 80..82 -> "Showers"
        85, 86 -> "Snow showers"
        in 95..99 -> "Thunderstorm"
        else -> "Mixed"
    }
}

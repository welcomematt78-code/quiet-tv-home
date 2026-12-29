package app.quiettvhome

import android.content.Context
import android.content.Intent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import kotlin.math.roundToInt

data class TvApp(val app: StreamingApp, val launch: Intent)

/** Looks up the configured apps on this TV. Nothing is recorded about which ones get opened. */
fun loadApps(ctx: Context): List<TvApp> {
    val pm = ctx.packageManager
    return Config.APPS.mapNotNull { app ->
        val launch = pm.getLeanbackLaunchIntentForPackage(app.pkg)
            ?: pm.getLaunchIntentForPackage(app.pkg)
            ?: return@mapNotNull null
        TvApp(app, launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

data class Weather(val temp: Int, val unit: String, val place: String, val code: Int, val isDay: Boolean) {
    val summary: String
        get() = when (code) {
            0 -> if (isDay) "Sunny" else "Clear"
            1 -> "Mostly clear"
            2 -> "Partly cloudy"
            3 -> "Overcast"
            45, 48 -> "Fog"
            in 51..57 -> "Drizzle"
            in 61..67 -> "Rain"
            in 71..77 -> "Snow"
            in 80..82 -> "Showers"
            85, 86 -> "Snow showers"
            in 95..99 -> "Thunderstorms"
            else -> ""
        }
}

/**
 * Current conditions from Open-Meteo (no account, no API key). The request carries only the
 * coordinates in [Config.WEATHER]; no device ID, account or usage data is sent.
 */
suspend fun fetchWeather(place: WeatherPlace): Weather? = withContext(Dispatchers.IO) {
    runCatching {
        val unit = if (Config.FAHRENHEIT) "fahrenheit" else "celsius"
        val url = URL(
            "https://api.open-meteo.com/v1/forecast?latitude=${place.lat}" +
                "&longitude=${place.lon}&current=temperature_2m,weather_code,is_day" +
                "&temperature_unit=$unit&timezone=auto"
        )
        val conn = url.openConnection() as HttpsURLConnection
        conn.connectTimeout = 10_000
        conn.readTimeout = 10_000
        try {
            val cur = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                .getJSONObject("current")
            Weather(
                temp = cur.getDouble("temperature_2m").roundToInt(),
                unit = if (Config.FAHRENHEIT) "F" else "C",
                place = place.name,
                code = cur.getInt("weather_code"),
                isDay = cur.optInt("is_day", 1) == 1,
            )
        } finally {
            conn.disconnect()
        }
    }.onFailure { android.util.Log.w("QuietTvHome", "Weather unavailable", it) }.getOrNull()
}

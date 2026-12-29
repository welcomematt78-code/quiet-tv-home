package app.quiettvhome.recs

import app.quiettvhome.BuildConfig
import app.quiettvhome.Config
import app.quiettvhome.StreamingApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate
import javax.net.ssl.HttpsURLConnection

/**
 * New-release info from TMDB (themoviedb.org).
 *
 * Privacy: requests carry only the fixed list of services, the region, dates, filters, and the show IDs
 * being looked up. Nothing about the viewer, the profile, or what was watched is sent. Nothing is logged.
 */
object Tmdb {
    private const val API = "https://api.themoviedb.org/3"
    private const val IMAGES = "https://image.tmdb.org/t/p/"
    private const val EXCLUDED_GENRES = "10767|10763|10766|10764" // Talk, News, Soap, Reality
    private const val MAX_PAGES = 3
    private const val POPULAR_PER_SERVICE = 5
    private const val DIGITAL_MOVIES = 6

    fun enabled(token: String = BuildConfig.TMDB_TOKEN): Boolean = token.isNotBlank()

    fun imageUrl(path: String?, size: String): String? =
        if (path.isNullOrBlank()) null else "$IMAGES$size$path"

    /**
     * Every new release on the subscribed services, plus any [waiting] show with a new season, unordered
     * (each person's row is ordered with [ReleaseRules.byService]). Null if TMDB couldn't be fully reached, or no key is set.
     */
    suspend fun fetchCandidates(waiting: Set<Int>, today: LocalDate = LocalDate.now()): List<ShowRelease>? =
        withContext(Dispatchers.IO) {
            if (!enabled()) return@withContext null
            try {
                val ids = LinkedHashSet<Int>()
                ids += discover(today)
                ids += waiting
                val lookups = mutableListOf<ShowFacts?>()
                for (id in ids) {
                    ensureActive() // stop promptly if the screen goes away
                    try {
                        lookups += details(id)
                    } catch (e: NotFound) {
                        // TMDB removed or merged this show: skip it rather than failing every refresh.
                    } catch (e: Exception) {
                        lookups += null // any other failure fails the refresh; the last good row is kept
                    }
                }
                val new = Releases.candidates(lookups, today) ?: return@withContext null
                val popular = Releases.servicesWithoutNew(new).flatMap { label -> ensureActive(); popular(label, today) }
                new + popular + newOnDigital(today)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
        }

    private fun discover(today: LocalDate): List<Int> {
        if (Releases.PROVIDER_IDS.isEmpty()) return emptyList()
        val ids = mutableListOf<Int>()
        var page = 1
        while (page <= MAX_PAGES) {
            val json = get(
                "/discover/tv",
                "watch_region" to Config.REGION,
                "with_watch_providers" to Releases.PROVIDER_IDS.joinToString("|"),
                "with_watch_monetization_types" to "flatrate",
                "air_date.gte" to today.minusDays(Releases.WINDOW_DAYS).toString(),
                "air_date.lte" to today.toString(),
                "with_original_language" to Config.SHOW_LANGUAGE,
                "without_genres" to EXCLUDED_GENRES,
                "sort_by" to "popularity.desc",
                "page" to page.toString(),
            )
            val results = json.getJSONArray("results")
            for (i in 0 until results.length()) ids += results.getJSONObject(i).getInt("id")
            if (page >= json.optInt("total_pages", 1)) break
            page++
        }
        return ids
    }

    /** For a service with nothing new: its most popular series right now, as [ReleaseKind.POPULAR]. */
    private fun popular(label: String, today: LocalDate): List<ShowRelease> {
        val json = get(
            "/discover/tv",
            "watch_region" to Config.REGION,
            "with_watch_providers" to Releases.providersFor(label).joinToString("|"),
            "with_watch_monetization_types" to "flatrate",
            "with_original_language" to Config.SHOW_LANGUAGE,
            "without_genres" to EXCLUDED_GENRES,
            "vote_count.gte" to "50",
            "sort_by" to "popularity.desc",
        )
        return results(json, "name").take(POPULAR_PER_SERVICE)
            .map { ShowRelease(it.id, it.title, it.overview, it.poster, it.backdrop, ReleaseKind.POPULAR, today, label) }
    }

    /** Movies released to buy digitally in the last 21 days, for the app marked [StreamingApp.newDigitalMovies]. */
    private fun newOnDigital(today: LocalDate): List<ShowRelease> {
        val label = Config.APPS.firstOrNull { it.newDigitalMovies }?.label ?: return emptyList()
        val json = get(
            "/discover/movie",
            "region" to Config.REGION,
            "with_release_type" to "4",
            "release_date.gte" to today.minusDays(Releases.WINDOW_DAYS).toString(),
            "release_date.lte" to today.toString(),
            "with_original_language" to Config.SHOW_LANGUAGE,
            "sort_by" to "popularity.desc",
        )
        return results(json, "title").take(DIGITAL_MOVIES)
            .map { ShowRelease(it.id, it.title, it.overview, it.poster, it.backdrop, ReleaseKind.NEW_ON_DIGITAL, today, label) }
    }

    private class Listing(val id: Int, val title: String, val overview: String, val poster: String?, val backdrop: String?)

    /** A discover page's results that have artwork (they'd be blank tiles otherwise). */
    private fun results(json: JSONObject, titleKey: String): List<Listing> {
        val arr = json.getJSONArray("results")
        return (0 until arr.length()).map { arr.getJSONObject(it) }
            .map { Listing(it.getInt("id"), it.optString(titleKey), it.optString("overview"), it.str("poster_path"), it.str("backdrop_path")) }
            .filter { it.backdrop != null }
    }

    private class NotFound : Exception()

    private fun details(id: Int): ShowFacts {
        val t = get("/tv/$id", "append_to_response" to "watch/providers")
        val seasons = t.optJSONArray("seasons")
        val here = t.optJSONObject("watch/providers")?.optJSONObject("results")?.optJSONObject(Config.REGION)
        val flatrate = here?.optJSONArray("flatrate")
        return ShowFacts(
            id = id,
            title = t.optString("name"),
            overview = t.optString("overview"),
            posterPath = t.str("poster_path"),
            backdropPath = t.str("backdrop_path"),
            firstAirDate = t.date("first_air_date"),
            seasons = (0 until (seasons?.length() ?: 0)).map {
                val s = seasons!!.getJSONObject(it)
                SeasonFacts(s.optInt("season_number"), s.date("air_date"))
            },
            providerIds = (0 until (flatrate?.length() ?: 0)).map { flatrate!!.getJSONObject(it).getInt("provider_id") },
        )
    }

    private fun JSONObject.str(key: String): String? =
        if (isNull(key)) null else optString(key).takeIf { it.isNotBlank() }

    private fun JSONObject.date(key: String): LocalDate? =
        str(key)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    private fun get(path: String, vararg params: Pair<String, String>): JSONObject {
        val query = params.joinToString("&") { (k, v) -> "$k=${URLEncoder.encode(v, "UTF-8")}" }
        val conn = URL("$API$path?$query").openConnection() as HttpsURLConnection
        conn.connectTimeout = 10_000
        conn.readTimeout = 10_000
        conn.setRequestProperty("Authorization", "Bearer ${BuildConfig.TMDB_TOKEN}")
        conn.setRequestProperty("Accept", "application/json")
        try {
            if (conn.responseCode == 404) throw NotFound()
            if (conn.responseCode != 200) error("TMDB ${conn.responseCode}")
            return JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        } finally {
            conn.disconnect()
        }
    }
}

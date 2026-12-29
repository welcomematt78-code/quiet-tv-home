package app.quiettvhome.recs

import app.quiettvhome.Config
import app.quiettvhome.StreamingApp
import java.time.LocalDate

enum class ReleaseKind(val label: String, val isNew: Boolean, val canWait: Boolean) {
    NEW_SERIES("New series", isNew = true, canWait = true),
    NEW_SEASON("New season", isNew = true, canWait = true),
    /** Fallback for a service with nothing new: what's popular on it now. Never shown as new. */
    POPULAR("Popular", isNew = false, canWait = true),
    /** Movies newly available to buy digitally. Not series, so they can't be "Waiting for". */
    NEW_ON_DIGITAL("New on digital", isNew = true, canWait = false);

    /** Heading for the hero's list of the tile's other shows. */
    fun alsoLabel(service: String): String = when (this) {
        POPULAR -> "Also popular on $service"
        NEW_ON_DIGITAL -> "Also new on digital"
        else -> "Also new on $service"
    }
}

data class SeasonFacts(val number: Int, val airDate: LocalDate?)

/** What TMDB says about one show: public catalogue info only. */
data class ShowFacts(
    val id: Int,
    val title: String,
    val overview: String,
    val posterPath: String?,
    val backdropPath: String?,
    val firstAirDate: LocalDate?,
    val seasons: List<SeasonFacts>,
    /** TMDB providers streaming it by subscription in [Config.REGION]. */
    val providerIds: List<Int>,
)

/** One poster in "New on your services". */
data class ShowRelease(
    val id: Int,
    val title: String,
    val overview: String,
    val posterPath: String?,
    val backdropPath: String?,
    val kind: ReleaseKind,
    val date: LocalDate,
    /** Matches a StreamingApp.label, so the right app can be opened. */
    val service: String,
)

/** The rules for the apps in [Config]. */
val Releases = ReleaseRules(Config.APPS)

/** Which shows count as new, which service they're shown under, and the row order. Pure, so it unit-tests. */
class ReleaseRules(apps: List<StreamingApp>) {
    val WINDOW_DAYS = 21L
    val MAX_ROW = 20

    /** TMDB provider ID to Library label, in Library order. */
    private val SERVICES: List<Pair<Int, String>> = apps.flatMap { app -> app.providerIds.map { it to app.label } }

    val PROVIDER_IDS: List<Int> = SERVICES.map { it.first }

    /** The first subscribed service in Library order that streams it, or null. */
    fun serviceFor(providerIds: List<Int>): String? =
        SERVICES.firstOrNull { it.first in providerIds }?.second

    /** Library labels in tile order, each once. */
    private val LABELS = SERVICES.map { it.second }.distinct()

    /** TMDB provider IDs behind one Library label (Paramount+ has two tiers). */
    fun providersFor(label: String): List<Int> = SERVICES.filter { it.second == label }.map { it.first }

    /** Subscribed TV services with nothing new in [candidates], in Library order: these get the "Popular" fallback. */
    fun servicesWithoutNew(candidates: List<ShowRelease>): List<String> {
        val withNew = candidates.filter { it.kind.isNew }.map { it.service }.toSet()
        return LABELS.filter { it !in withNew }
    }

    /** One release per subscribed service the show streams on, so a shared show is on each of those tiles. */
    fun toReleases(f: ShowFacts, today: LocalDate): List<ShowRelease> {
        val first = toRelease(f, today) ?: return emptyList()
        return LABELS.filter { label -> providersFor(label).any { it in f.providerIds } }.map { first.copy(service = it) }
    }

    /** A new series or new season from the last [WINDOW_DAYS] days, under its first subscribed service; else null. */
    fun toRelease(f: ShowFacts, today: LocalDate): ShowRelease? {
        val service = serviceFor(f.providerIds) ?: return null
        val from = today.minusDays(WINDOW_DAYS)
        fun inWindow(d: LocalDate?) = d != null && !d.isBefore(from) && !d.isAfter(today)

        val (kind, date) = when {
            inWindow(f.firstAirDate) -> ReleaseKind.NEW_SERIES to f.firstAirDate!!
            else -> {
                val latest = f.seasons
                    .filter { it.number > 0 && it.airDate != null && !it.airDate.isAfter(today) }
                    .maxByOrNull { it.number } ?: return null
                if (latest.number > 1 && inWindow(latest.airDate)) ReleaseKind.NEW_SEASON to latest.airDate!! else return null
            }
        }
        return ShowRelease(f.id, f.title, f.overview, f.posterPath, f.backdropPath, kind, date, service)
    }

    /**
     * Turns one refresh's lookups into new releases. Null if any lookup failed (null entry): a half-finished
     * refresh would replace a good row with a shorter one, so the caller keeps the old row and retries soon.
     */
    fun candidates(lookups: List<ShowFacts?>, today: LocalDate): List<ShowRelease>? =
        if (lookups.any { it == null }) null else lookups.flatMap { toReleases(it!!, today) }

    /** "Waiting for" shows first, then newest; no repeats; at most [MAX_ROW]. */
    fun row(candidates: List<ShowRelease>, waiting: Set<Int>): List<ShowRelease> = ordered(candidates, waiting).take(MAX_ROW)

    /** Each service's new shows for its Library tile, in [row] order: the first is the tile's artwork. */
    fun byService(candidates: List<ShowRelease>, waiting: Set<Int>): Map<String, List<ShowRelease>> =
        ordered(candidates, waiting).groupBy { it.service }

    val ROTATE_SECONDS = 6L

    /**
     * Which of a tile's [count] shows to show at second [tick]. Changes every [ROTATE_SECONDS] seconds, with
     * each tile one second ahead of the one to its left so they don't all change at once.
     */
    fun rotationIndex(tick: Long, tile: Int, count: Int): Int =
        if (count <= 1) 0 else (((tick + tile) / ROTATE_SECONDS) % count).toInt()

    private fun ordered(candidates: List<ShowRelease>, waiting: Set<Int>) =
        candidates.distinctBy { it.id to it.service }
            .sortedWith(compareBy<ShowRelease>({ it.id !in waiting }).thenByDescending { it.date }.thenBy { it.title })

    /**
     * The hero's one-line summary: the overview's first sentence, at most [max] characters.
     * Sentence ends closer than 12 characters in are skipped, so "Dr. Who…" isn't cut at "Dr."
     */
    fun blurb(overview: String, max: Int = 120): String {
        val text = overview.trim()
        val end = Regex("[.!?](\\s|$)").findAll(text).map { it.range.first }.firstOrNull { it >= 12 }
        val sentence = if (end != null) text.substring(0, end + 1) else text
        return if (sentence.length <= max) sentence else sentence.take(max - 1).trimEnd() + "…"
    }
}

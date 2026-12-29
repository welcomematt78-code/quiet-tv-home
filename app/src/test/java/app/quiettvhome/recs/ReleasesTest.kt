package app.quiettvhome.recs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import androidx.compose.ui.graphics.Color
import app.quiettvhome.StreamingApp
import org.junit.Test
import java.time.LocalDate

class ReleasesTest {
    // A fixed list, so these tests still pass after you change Config.
    private fun app(label: String, vararg ids: Int) = StreamingApp("pkg.$label", label, Color.White, ids.toList())
    private val rules = ReleaseRules(listOf(app("Disney+", 337), app("YouTube"), app("Netflix", 8), app("Paramount+", 2303, 2616),
        app("Hulu", 15), app("HBO Max", 1899), app("Prime Video", 9), app("Movies Anywhere")))
    private val today = LocalDate.of(2026, 11, 27)
    private fun d(s: String) = LocalDate.parse(s)
    private fun show(
        first: String?, vararg seasons: Pair<Int, String?>, providers: List<Int> = listOf(8), id: Int = 1,
    ) = ShowFacts(id, "Show $id", "", null, null, first?.let(::d), seasons.map { SeasonFacts(it.first, it.second?.let(::d)) }, providers)
    private fun rel(id: Int, date: String) =
        ShowRelease(id, "T$id", "", null, null, ReleaseKind.NEW_SERIES, d(date), "Netflix")

    @Test fun newSeriesInWindow() {
        val r = rules.toRelease(show("2026-11-24", 1 to "2026-11-24"), today)!!
        assertEquals(ReleaseKind.NEW_SERIES, r.kind); assertEquals(d("2026-11-24"), r.date); assertEquals("Netflix", r.service)
    }

    @Test fun newSeasonInWindow() {
        val r = rules.toRelease(show("2022-01-01", 1 to "2022-01-01", 3 to "2026-11-20", providers = listOf(1899)), today)!!
        assertEquals(ReleaseKind.NEW_SEASON, r.kind); assertEquals(d("2026-11-20"), r.date); assertEquals("HBO Max", r.service)
    }

    @Test fun weeklyEpisodesOnlyLeftOut() {
        assertNull(rules.toRelease(show("2003-09-23", 24 to "2026-10-06", providers = listOf(9)), today))
    }

    @Test fun futureOrUndatedSeasonIgnored() {
        val r = rules.toRelease(show("2020-01-01", 2 to "2026-11-15", 3 to "2027-02-01", 4 to null), today)!!
        assertEquals(ReleaseKind.NEW_SEASON, r.kind); assertEquals(d("2026-11-15"), r.date)
        assertNull(rules.toRelease(show("2020-01-01", 2 to "2026-09-01", 3 to "2027-02-01"), today))
    }

    @Test fun windowEdges() {
        assertEquals(d("2026-11-06"), rules.toRelease(show("2026-11-06"), today)!!.date)
        assertNull(rules.toRelease(show("2026-11-05"), today))
        assertNull(rules.toRelease(show("2026-11-28"), today))
        assertEquals(today, rules.toRelease(show("2026-11-27"), today)!!.date)
    }

    @Test fun serviceFollowsLibraryOrder() {
        assertEquals("Netflix", rules.serviceFor(listOf(9, 8)))
        assertEquals("Disney+", rules.serviceFor(listOf(1899, 337)))
        assertEquals("Paramount+", rules.serviceFor(listOf(2616)))
        assertNull(rules.serviceFor(emptyList()))
    }

    @Test fun noServiceLeftOut() {
        assertNull(rules.toRelease(show("2026-11-24", providers = emptyList()), today))
        assertNull(rules.toRelease(show("2026-11-24", providers = listOf(192)), today))
    }

    @Test fun waitingFirstThenNewest() {
        val row = rules.row(listOf(rel(1, "2026-11-20"), rel(2, "2026-11-25"), rel(3, "2026-11-10")), waiting = setOf(3))
        assertEquals(listOf(3, 2, 1), row.map { it.id })
    }

    @Test fun noDuplicates() {
        assertEquals(listOf(1), rules.row(listOf(rel(1, "2026-11-20"), rel(1, "2026-11-20")), emptySet()).map { it.id })
    }

    @Test fun capAtTwenty() {
        assertEquals(20, rules.row((1..25).map { rel(it, "2026-11-20") }, emptySet()).size)
    }

    @Test fun heroBlurbIsFirstSentence() {
        assertEquals("One thing happens.", rules.blurb("One thing happens. Then another."))
        assertEquals("", rules.blurb(""))
        val long = rules.blurb("word ".repeat(60))
        assertEquals(true, long.length <= 120 && long.endsWith("…"))
        assertEquals("Dr. Who returns", rules.blurb("Dr. Who returns"))
    }

    // A failed lookup must fail the refresh, so the last good row is kept and retried in 10 min.
    @Test fun anyFailedLookupFailsTheRefresh() {
        val ok = show("2026-11-24")
        assertNull(rules.candidates(listOf(ok, null), today))
        assertEquals(1, rules.candidates(listOf(ok, show("2003-01-01", id = 2)), today)!!.size)
    }

    // Each person's row is ordered by their own "Waiting for" list only.
    @Test fun rowUsesOnlyThatPersonsList() {
        val c = listOf(rel(1, "2026-11-25"), rel(2, "2026-11-10"))
        assertEquals(listOf(1, 2), rules.byService(c, emptySet())["Netflix"]!!.map { it.id })
        assertEquals(listOf(2, 1), rules.byService(c, setOf(2))["Netflix"]!!.map { it.id })
    }

    // Library tiles: each service's shows, "Waiting for" first then newest; the first one is the tile's art.
    @Test fun groupedByServiceForTiles() {
        fun r(id: Int, date: String, svc: String) = rel(id, date).copy(service = svc)
        val c = listOf(r(1, "2026-11-25", "Netflix"), r(2, "2026-11-10", "Netflix"), r(3, "2026-11-20", "Hulu"), r(4, "2026-11-01", "Netflix"))
        val g = rules.byService(c, waiting = setOf(4))
        assertEquals(listOf(4, 1, 2), g["Netflix"]!!.map { it.id })
        assertEquals(listOf(3), g["Hulu"]!!.map { it.id })
        assertNull(g["Disney+"])
    }

    // Tile artwork rotates every 6 s, staggered by tile so they don't all change at once.
    @Test fun tileRotation() {
        assertEquals(0, rules.rotationIndex(tick = 0, tile = 0, count = 3))
        assertEquals(0, rules.rotationIndex(tick = 5, tile = 0, count = 3))
        assertEquals(1, rules.rotationIndex(tick = 6, tile = 0, count = 3))
        assertEquals(0, rules.rotationIndex(tick = 18, tile = 0, count = 3))
        assertEquals(1, rules.rotationIndex(tick = 5, tile = 1, count = 3)) // tile 1 changes a second earlier
        assertEquals(0, rules.rotationIndex(tick = 99, tile = 4, count = 1))
        assertEquals(0, rules.rotationIndex(tick = 7, tile = 0, count = 0))
    }

    // A show streaming on two subscribed services appears on both tiles.
    @Test fun sharedShowOnEveryService() {
        val rs = rules.toReleases(show("2026-11-24", providers = listOf(15, 337, 2303, 2616)), today)
        assertEquals(listOf("Disney+", "Paramount+", "Hulu"), rs.map { it.service })
        val g = rules.byService(rs, emptySet())
        assertEquals(1, g["Hulu"]!!.size); assertEquals(1, g["Disney+"]!!.size)
        assertEquals(3, rules.candidates(listOf(show("2026-11-24", providers = listOf(15, 337, 2303))), today)!!.size)
    }

    // Services with nothing new get a "Popular" fallback; Movies Anywhere and YouTube aren't TV services.
    @Test fun servicesNeedingPopular() {
        val c = listOf(rel(1, "2026-11-20").copy(service = "Netflix"), rel(2, "2026-11-20").copy(service = "Hulu"))
        assertEquals(listOf("Disney+", "Paramount+", "HBO Max", "Prime Video"), rules.servicesWithoutNew(c))
        assertEquals(listOf(337), rules.providersFor("Disney+"))
        assertEquals(listOf(2303, 2616), rules.providersFor("Paramount+"))
    }

    @Test fun heroWordingPerKind() {
        assertEquals("Also new on Netflix", ReleaseKind.NEW_SEASON.alsoLabel("Netflix"))
        assertEquals("Also popular on Hulu", ReleaseKind.POPULAR.alsoLabel("Hulu"))
        assertEquals("Also new on digital", ReleaseKind.NEW_ON_DIGITAL.alsoLabel("Movies Anywhere"))
        assertEquals(true, ReleaseKind.NEW_SEASON.isNew && ReleaseKind.NEW_ON_DIGITAL.isNew && !ReleaseKind.POPULAR.isNew)
        assertEquals(false, ReleaseKind.NEW_ON_DIGITAL.canWait) // "Waiting for" follows series seasons only
        assertEquals(true, ReleaseKind.POPULAR.canWait)
    }
}

package app.quiettvhome.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Glow
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.quiettvhome.Inter
import app.quiettvhome.Josefin
import app.quiettvhome.Palette
import app.quiettvhome.Person
import app.quiettvhome.TvApp
import app.quiettvhome.Weather
import app.quiettvhome.drawStar
import app.quiettvhome.recs.ReleaseKind
import app.quiettvhome.recs.Releases
import app.quiettvhome.recs.ShowRelease
import app.quiettvhome.type
import kotlinx.coroutines.delay
import java.time.format.DateTimeFormatter

@Composable
fun LibraryScreen(
    person: Person,
    t: LibraryTheme,
    apps: List<TvApp>,
    weather: Weather?,
    onLaunch: (TvApp) -> Unit,
    onSmartHome: () -> Unit,
    onSettings: () -> Unit,
    onWifi: () -> Unit,
    onProfile: () -> Unit,
    shows: Map<String, List<ShowRelease>> = emptyMap(),
    waiting: Set<Int> = emptySet(),
    onToggleWaiting: (ShowRelease) -> Unit = {},
) {
    val now = rememberNow()
    var focusedApp by remember { mutableStateOf<TvApp?>(null) }
    val heroApp = focusedApp ?: apps.firstOrNull()
    // Tiles with several new shows rotate their artwork; the tile in focus holds still (at focusedIndex) so the
    // hero, and what a hold marks, don't change under the viewer.
    var tick by remember { mutableStateOf(0L) }
    LaunchedEffect(Unit) { while (true) { delay(1_000); tick++ } }
    var focusedTile by remember { mutableStateOf<String?>(null) }
    var focusedIndex by remember { mutableStateOf(0) }
    fun shownIndex(tile: Int, label: String, count: Int) =
        if (count == 0) 0 else if (focusedTile == label) focusedIndex % count else Releases.rotationIndex(tick, tile, count)
    val firstCard = remember { FocusRequester() }
    LaunchedEffect(apps.isNotEmpty()) {
        if (apps.isNotEmpty()) runCatching { firstCard.requestFocus() }
    }

    Box(Modifier.fillMaxSize()) {
        LibraryBackground(t)
        Column(Modifier.fillMaxSize().padding(start = 60.dp, end = 60.dp, top = 40.dp, bottom = 18.dp)) {

            // Header: wordmark, status readout, clock, profile
            Row(verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(12.dp)) { drawStar(Palette.orange) }
                Spacer(Modifier.width(9.dp))
                Wordmark(t.ink, t.muted, 11.sp)
                Spacer(Modifier.weight(1f))
                Text(statusLine(now.format(DateTimeFormatter.ofPattern("EEE d MMM")), weather),
                    style = type(Inter, 9.sp, 500, t.muted).copy(letterSpacing = 0.12.em))
                Spacer(Modifier.width(34.dp))
                Text(now.format(DateTimeFormatter.ofPattern("h:mm")), style = type(Inter, 17.sp, 500, t.ink))
                Text(" " + now.format(DateTimeFormatter.ofPattern("a")), style = type(Inter, 9.sp, 400, t.muted))
                Spacer(Modifier.width(12.dp))
                ProfileChip(person, onProfile, textSize = 9.sp)
            }

            Row(Modifier.padding(top = 34.dp).height(220.dp)) {
                // Greeting and quick actions
                Column(Modifier.width(340.dp).padding(top = 6.dp)) {
                    Text("${partOfDay(now.hour)},", style = type(Josefin, 22.sp, 300, t.muted))
                    Text("${person.name}.", style = type(Josefin, 56.sp, 600, t.ink), modifier = Modifier.offset(x = (-3).dp, y = 2.dp))
                    if (person.tagline.isNotBlank()) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                        Box(Modifier.width(28.dp).height(1.5.dp).background(t.accent))
                        Spacer(Modifier.width(10.dp))
                        Text(person.tagline, style = type(Inter, 12.sp, 400, t.muted))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 26.dp)) {
                        listOf("Smart home" to onSmartHome, "Wi‑Fi" to onWifi, "Settings" to onSettings).forEach { (l, a) ->
                            OutlinePill(l, a, 10.sp, t.soft, t.ink.copy(alpha = 0.22f), t.ink, t.bgTop)
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                val heroModifier = Modifier.width(500.dp).height(220.dp)
                if (heroApp != null) {
                    // A service with something new shows its featured show; the rest are listed underneath.
                    val appShows = shows[heroApp.app.label].orEmpty()
                    val featured = appShows.getOrNull(shownIndex(apps.indexOf(heroApp), heroApp.app.label, appShows.size))
                    if (featured != null) ShowHero(featured, appShows - featured, featured.id in waiting, heroModifier, t)
                    else HeroPanel(heroApp.app.label, heroModifier, t)
                }
            }

            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.Bottom) {
                Text("LIBRARY", style = type(Inter, 9.sp, 600, t.muted).copy(letterSpacing = 0.2.em))
                Spacer(Modifier.weight(1f))
                val newCount = shows.values.flatten().filter { it.kind.isNew }.map { it.id }.distinct().size
                if (newCount > 0) Text("$newCount new in the last 21 days", style = type(Inter, 9.sp, 500, t.accent))
                else Text("${apps.size} apps", style = type(Inter, 9.sp, 400, t.faint))
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                apps.forEachIndexed { i, app ->
                    val label = app.app.label
                    val appShows = shows[label].orEmpty()
                    val shown = appShows.getOrNull(shownIndex(i, label, appShows.size))
                    ShelfCard(
                        app = app,
                        count = appShows.size,
                        featured = shown,
                        isWaiting = shown != null && shown.id in waiting,
                        modifier = Modifier.weight(1f).let { if (i == 0) it.focusRequester(firstCard) else it },
                        onFocusChange = { isFocused ->
                            if (isFocused) {
                                focusedIndex = shownIndex(i, label, appShows.size)
                                focusedTile = label
                                focusedApp = app
                            } else if (focusedTile == label) {
                                focusedTile = null
                            }
                        },
                        onClick = { onLaunch(app) },
                        onLongClick = { shown?.let(onToggleWaiting) },
                        t = t,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Row {
                Text(
                    if (shows.isNotEmpty()) "◀ ▶ browse   ·   ▲ quick actions   ·   hold a tile to mark its show Waiting for"
                    else "◀ ▶ browse   ·   ▲ quick actions   ·   Back stays home",
                    style = type(Inter, 8.sp, 400, t.faint),
                )
                Spacer(Modifier.weight(1f))
                if (shows.isNotEmpty()) Text("Show info and artwork from TMDB  ·  Streaming data from JustWatch", style = type(Inter, 8.sp, 400, t.faint))
            }
        }
    }
}


private fun statusLine(date: String, weather: Weather?): String {
    val base = date.uppercase()
    return if (weather == null) base
    else "$base   ·   ${weather.temp}°${weather.unit} ${weather.summary.uppercase()}   ·   ${weather.place.uppercase()}"
}


@Composable
private fun LibraryBackground(t: LibraryTheme) {
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.linearGradient(listOf(t.bgTop, t.bgBottom), Offset.Zero, Offset(size.width, size.height)))
        val step = 24.dp.toPx()
        // Texture fades in from the right third.
        fun fade(x: Float) = (((x / size.width) - 0.35f) / 0.65f).coerceIn(0f, 1f)
        when (t.texture) {
            Texture.BLUEPRINT -> {
                var x = 0f
                while (x < size.width) {
                    val a = fade(x) * 0.07f
                    if (a > 0f) drawLine(t.grid.copy(alpha = a), Offset(x, 0f), Offset(x, size.height), 1f)
                    x += step
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(
                        Brush.horizontalGradient(0.35f to Color.Transparent, 1f to t.grid.copy(alpha = 0.07f), startX = 0f, endX = size.width),
                        Offset(0f, y), Offset(size.width, y), 1f,
                    )
                    y += step
                }
            }
            Texture.CROSS_STITCH -> {
                // Small "x" stitches on an even grid, like cross-stitch fabric.
                val arm = 3.dp.toPx()
                var x = step / 2
                while (x < size.width) {
                    val a = fade(x) * 0.16f
                    if (a > 0f) {
                        val c = t.grid.copy(alpha = a)
                        var y = step / 2
                        while (y < size.height) {
                            drawLine(c, Offset(x - arm, y - arm), Offset(x + arm, y + arm), 1.2f)
                            drawLine(c, Offset(x - arm, y + arm), Offset(x + arm, y - arm), 1.2f)
                            y += step
                        }
                    }
                    x += step
                }
            }
        }
    }
}

/** Wheat stalk (drawn in a 1920×1080 px space), shown small in the stitched panel. */
private val WHEAT_SPRIG by lazy {
    listOf(
        "M1830 1080 C1790 860 1720 700 1600 560",
        "M1748 860 c-46 -18 -70 -52 -74 -92 c40 12 66 44 74 92z",
        "M1748 860 c38 -30 50 -70 40 -108 c-34 24 -48 62 -40 108z",
        "M1712 760 c-44 -16 -66 -48 -70 -86 c38 12 62 42 70 86z",
        "M1712 760 c36 -28 48 -66 38 -102 c-32 22 -46 58 -38 102z",
        "M1668 668 c-40 -14 -60 -44 -64 -78 c34 10 56 38 64 78z",
        "M1668 668 c32 -26 42 -60 34 -92 c-28 20 -40 52 -34 92z",
        "M1620 590 c-12 -30 -10 -58 4 -80 c14 24 12 52 -4 80z",
    ).map { PathParser().parsePathString(it).toPath() }
}

/** The selected app, shown big like a game library hero, with the theme's seam detail. */
@Composable
private fun HeroPanel(name: String, modifier: Modifier, t: LibraryTheme) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier
            .background(Brush.linearGradient(listOf(t.heroTop, t.heroBottom)), shape)
            .border(1.dp, t.ink.copy(alpha = 0.18f), shape)
            .semantics { contentDescription = "Now selected: $name" }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val y = size.height - 38.dp.toPx()
            val c = Offset(size.width - 94.dp.toPx(), y)
            when (t.seam) {
                Seam.WELD -> {
                    drawLine(
                        t.seamLine, Offset(20.dp.toPx(), y), Offset(size.width - 20.dp.toPx(), y),
                        strokeWidth = 1.dp.toPx(), cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(1.dp.toPx(), 5.dp.toPx())),
                    )
                    drawCircle(Brush.radialGradient(listOf(t.accent.copy(alpha = 0.55f), Color.Transparent), c, 35.dp.toPx()), 35.dp.toPx(), c)
                }
                Seam.STITCH -> {
                    // Running stitch, interrupted by a sewn-on button.
                    val gapStart = c.x - 16.dp.toPx()
                    val gapEnd = c.x + 16.dp.toPx()
                    val stitch = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 5.dp.toPx()))
                    drawLine(t.seamLine, Offset(20.dp.toPx(), y), Offset(gapStart, y), 1.5.dp.toPx(), StrokeCap.Round, stitch)
                    drawLine(t.seamLine, Offset(gapEnd, y), Offset(size.width - 20.dp.toPx(), y), 1.5.dp.toPx(), StrokeCap.Round, stitch)
                    val r = 11.dp.toPx()
                    drawCircle(Color.Black.copy(alpha = 0.18f), r, c + Offset(0f, 1.5.dp.toPx()))
                    drawCircle(t.spark, r, c)
                    drawCircle(t.heroBottom.copy(alpha = 0.35f), r - 2.5.dp.toPx(), c, style = Stroke(1.dp.toPx()))
                    val h = 3.2.dp.toPx()
                    listOf(Offset(-h, -h), Offset(h, -h), Offset(-h, h), Offset(h, h)).forEach {
                        drawCircle(t.heroText.copy(alpha = 0.75f), 1.4.dp.toPx(), c + it)
                    }
                    // Thread crossing the holes.
                    drawLine(t.heroText.copy(alpha = 0.6f), c + Offset(-h, -h), c + Offset(h, h), 1.dp.toPx())
                    drawLine(t.heroText.copy(alpha = 0.6f), c + Offset(h, -h), c + Offset(-h, h), 1.dp.toPx())
                    // Fine-line wheat sprig in the top-right corner.
                    val k = 0.2f * density
                    translate(size.width - 92.dp.toPx() - 1600f * k, 14.dp.toPx() - 510f * k) {
                        scale(k, k, pivot = Offset.Zero) {
                            WHEAT_SPRIG.forEach { drawPath(it, t.heroText.copy(alpha = 0.28f), style = Stroke(2.2f / 0.2f * 0.5f, cap = StrokeCap.Round)) }
                        }
                    }
                }
            }
        }
        if (t.seam == Seam.WELD) {
            Canvas(Modifier.align(Alignment.BottomEnd).offset(x = (-83).dp, y = (-27).dp).size(22.dp)) { drawStar(t.spark) }
        }
        Column(Modifier.padding(start = 26.dp, top = 24.dp, end = 26.dp)) {
            Text("NOW SELECTED", style = type(Inter, 9.sp, 600, t.heroLabel).copy(letterSpacing = 0.2.em))
            Spacer(Modifier.height(16.dp))
            Text(name, maxLines = 2, style = type(Josefin, if (name.length > 12) 46.sp else 66.sp, 600, t.heroText).copy(lineHeight = 52.sp))
            Spacer(Modifier.height(10.dp))
            Text("Press select to open", style = type(Inter, 12.sp, 400, t.heroSub))
        }
    }
}

@Composable
private fun ShelfCard(
    app: TvApp,
    count: Int,
    featured: ShowRelease?,
    isWaiting: Boolean,
    modifier: Modifier,
    onFocusChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    t: LibraryTheme,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(10.dp)
    Surface(
        onClick = onClick,
        onLongClick = onLongClick,
        interactionSource = interaction,
        modifier = modifier.height(98.dp).onFocusChanged { onFocusChange(it.isFocused) }
            .semantics {
                contentDescription = app.app.label + (featured?.let { ", $count new, featuring ${it.title}" } ?: "")
            },
        shape = ClickableSurfaceDefaults.shape(shape),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.1f),
        colors = ClickableSurfaceDefaults.colors(containerColor = t.card, focusedContainerColor = t.cardFocused),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, t.ink.copy(alpha = 0.10f)), shape = shape),
            focusedBorder = Border(BorderStroke(1.5.dp, t.accent), shape = shape),
        ),
        glow = ClickableSurfaceDefaults.glow(focusedGlow = Glow(t.accent.copy(alpha = 0.45f), 16.dp)),
    ) {
        Box(Modifier.fillMaxSize()) {
            if (featured == null && app.app.pkg == YOUTUBE_PKG) {
                // No show feed for YouTube: a drawn artwork tile instead, so it matches its neighbors.
                Canvas(Modifier.matchParentSize()) { drawYouTubeArt() }
                Box(Modifier.fillMaxWidth().height(if (focused) 2.5.dp else 2.dp).background(app.app.accent))
                Box(
                    Modifier.align(Alignment.BottomStart).fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(start = 9.dp, end = 6.dp, top = 5.dp, bottom = 7.dp)
                ) { Text(app.app.label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, style = type(Inter, 9.5.sp, 600, Color.White)) }
            } else if (featured == null) {
                Box(Modifier.fillMaxWidth().height(if (focused) 2.5.dp else 2.dp).background(app.app.accent))
                Text(
                    app.app.label,
                    maxLines = 2,
                    style = type(Inter, 10.5.sp, if (focused) 600 else 500, if (focused) t.cardFocusedText else t.soft).copy(lineHeight = 13.sp),
                    modifier = Modifier.align(Alignment.BottomStart).padding(start = 11.dp, end = 8.dp, bottom = 12.dp),
                )
            } else {
                // The service's featured new show, fading between shows as the tile rotates.
                Crossfade(targetState = featured, animationSpec = tween(700), label = "tile art", modifier = Modifier.matchParentSize()) { f ->
                    ArtImage(f.backdropPath ?: f.posterPath, if (f.backdropPath != null) "w780" else "w342", Modifier.fillMaxSize()) {}
                }
                Box(Modifier.fillMaxWidth().height(if (focused) 2.5.dp else 2.dp).background(app.app.accent))
                Text(
                    when {
                        isWaiting -> "Waiting for"
                        featured.kind == ReleaseKind.POPULAR -> "Popular"
                        else -> "$count new"
                    },
                    maxLines = 1,
                    style = type(Inter, 7.5.sp, 600, t.bgTop),
                    modifier = Modifier.align(Alignment.TopEnd).padding(5.dp)
                        .background(t.accent, RoundedCornerShape(3.dp)).padding(horizontal = 4.dp, vertical = 1.dp),
                )
                Column(
                    Modifier.align(Alignment.BottomStart).fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.62f))
                        .padding(start = 9.dp, end = 6.dp, top = 4.dp, bottom = 6.dp)
                ) {
                    Text(app.app.label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, style = type(Inter, 9.5.sp, 600, Color.White))
                    Text(featured.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = type(Inter, 8.sp, 400, Color.White.copy(alpha = 0.8f)))
                }
            }
        }
    }
}

/** Hero text over show artwork stays light whatever the theme, so it reads on any backdrop. */
private val ArtInk = Color(0xFFFFF8EC)
private val ArtSub = Color(0xFFE8DFCC)

/** The focused show: its backdrop, what's new, a one-line summary, and where it's streaming. */
@Composable
private fun ShowHero(show: ShowRelease, also: List<ShowRelease>, isWaiting: Boolean, modifier: Modifier, t: LibraryTheme) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier
            .clip(shape)
            .background(t.heroBottom)
            .border(1.dp, t.ink.copy(alpha = 0.18f), shape)
            .semantics { contentDescription = "Now selected: ${show.title}, ${show.kind.label} on ${show.service}" }
    ) {
        ArtImage(show.backdropPath, "w780", Modifier.matchParentSize()) {
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(t.heroTop, t.heroBottom))))
        }
        Box(
            Modifier.matchParentSize().background(
                Brush.horizontalGradient(0f to Color.Black.copy(alpha = 0.85f), 0.6f to Color.Black.copy(alpha = 0.35f), 1f to Color.Transparent)
            )
        )
        Column(Modifier.padding(start = 22.dp, top = 20.dp, end = 22.dp).width(330.dp)) {
            val label = listOfNotNull("WAITING FOR".takeIf { isWaiting }, show.kind.label.uppercase(), show.service.uppercase())
            Text(label.joinToString(" · "), style = type(Inter, 9.sp, 600, t.accent).copy(letterSpacing = 0.2.em))
            Spacer(Modifier.height(6.dp))
            Text(show.title, maxLines = 2, style = type(Josefin, if (show.title.length > 22) 28.sp else 38.sp, 600, ArtInk).copy(lineHeight = 40.sp))
            Spacer(Modifier.height(4.dp))
            Text(Releases.blurb(show.overview), maxLines = 2, overflow = TextOverflow.Ellipsis, style = type(Inter, 10.sp, 400, ArtSub).copy(lineHeight = 13.sp))
            if (also.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    show.kind.alsoLabel(show.service) + ": " + also.joinToString("  ·  ") { it.title },
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                    style = type(Inter, 10.sp, 500, t.accent).copy(lineHeight = 13.sp),
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Press select to open ${show.service}",
                style = type(Inter, 9.sp, 600, t.bgTop),
                modifier = Modifier.background(t.accent, RoundedCornerShape(99.dp)).padding(horizontal = 10.dp, vertical = 3.dp),
            )
        }
    }
}

private const val YOUTUBE_PKG = "com.google.android.youtube.tv"

/**
 * YouTube's tile art: a warm play mark over mid-century rings, with a small star.
 * Drawn, not downloaded: nothing is fetched for it.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawYouTubeArt() {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF3A2219), Color(0xFF1A1310))))
    val c = Offset(w * 0.64f, h * 0.36f)
    listOf(0.95f, 0.72f, 0.50f).forEachIndexed { i, r ->
        drawCircle(Palette.mustard.copy(alpha = 0.16f + 0.08f * i), radius = h * r, center = c, style = Stroke(1.2f * density))
    }
    val th = h * 0.36f
    val play = androidx.compose.ui.graphics.Path().apply {
        moveTo(c.x - th * 0.42f, c.y - th / 2)
        lineTo(c.x + th * 0.58f, c.y)
        lineTo(c.x - th * 0.42f, c.y + th / 2)
        close()
    }
    drawPath(play, Palette.orange)
    drawPath(play, Palette.orange, style = Stroke(5f * density, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    val starSize = 11f * density
    translate(w * 0.14f, h * 0.16f) {
        val path = androidx.compose.ui.graphics.Path().apply {
            val half = starSize / 2; val k = starSize * 0.12f
            moveTo(half, 0f); lineTo(half + k, half - k); lineTo(starSize, half); lineTo(half + k, half + k)
            lineTo(half, starSize); lineTo(half - k, half + k); lineTo(0f, half); lineTo(half - k, half - k); close()
        }
        drawPath(path, Palette.mustard)
    }
}

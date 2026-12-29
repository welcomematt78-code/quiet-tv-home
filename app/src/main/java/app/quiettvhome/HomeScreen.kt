package app.quiettvhome

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Glow
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.quiettvhome.ui.ProfileChip
import app.quiettvhome.ui.Wordmark
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val CardShape = RoundedCornerShape(18.dp)
private val PillShape = RoundedCornerShape(999.dp)

@Composable
fun HomeScreen(
    apps: List<TvApp>,
    weather: Weather?,
    onLaunch: (TvApp) -> Unit,
    onSmartHome: () -> Unit,
    onSettings: () -> Unit,
    onWifi: () -> Unit,
    person: Person? = null,
    onProfile: () -> Unit = {},
) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) { now = LocalDateTime.now(); delay(15_000) }
    }
    val firstTile = remember { FocusRequester() }
    LaunchedEffect(apps.isNotEmpty()) {
        if (apps.isNotEmpty()) runCatching { firstTile.requestFocus() }
    }

    Box(Modifier.fillMaxSize()) {
        WarmModernBackground(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().padding(horizontal = 56.dp, vertical = 36.dp)) {

            // Header: wordmark, quick actions, clock
            Row(verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(13.dp)) { drawStar(Palette.orange) }
                Spacer(Modifier.width(10.dp))
                Wordmark(Palette.ink, Palette.muted, 15.sp)
                Spacer(Modifier.weight(1f))
                GhostPill("Smart home", onSmartHome)
                Spacer(Modifier.width(8.dp))
                GhostPill("Wi-Fi", onWifi)
                Spacer(Modifier.width(8.dp))
                GhostPill("Settings", onSettings)
                Spacer(Modifier.width(8.dp))
                ProfileChip(person, onProfile)
                Spacer(Modifier.width(24.dp))
                Text(now.format(DateTimeFormatter.ofPattern("h:mm")), style = type(Inter, 18.sp, 500, Palette.ink))
                Text(" " + now.format(DateTimeFormatter.ofPattern("a")), style = type(Inter, 13.sp, 400, Palette.muted))
            }

            Spacer(Modifier.height(52.dp))

            // Greeting: light display weight, lots of air
            Text(greeting(now.hour), style = type(Josefin, 58.sp, 300, Palette.ink).copy(letterSpacing = (-0.01).em))
            Spacer(Modifier.height(8.dp))
            Text(
                buildAnnotatedString {
                    append(now.format(DateTimeFormatter.ofPattern("EEEE, MMMM d")))
                    if (weather != null) {
                        append("   ·   ")
                        withStyle(SpanStyle(color = Palette.ink, fontWeight = FontWeight(500))) { append("${weather.temp}°") }
                        append("  ${weather.summary} in ${weather.place}")
                    }
                },
                style = type(Inter, 15.sp, 400, Palette.muted),
            )

            Spacer(Modifier.weight(1f))

            Text("Watch", style = type(Inter, 13.sp, 500, Palette.muted).copy(letterSpacing = 0.06.em))
            Spacer(Modifier.height(14.dp))

            apps.chunked(4).forEachIndexed { row, chunk ->
                if (row > 0) Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.fillMaxWidth()) {
                    chunk.forEachIndexed { col, app ->
                        val m = Modifier.weight(1f).let { if (row == 0 && col == 0) it.focusRequester(firstTile) else it }
                        AppCard(app, m) { onLaunch(app) }
                    }
                    repeat(4 - chunk.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            if (apps.isEmpty()) {
                Text("Your apps will show up here once they're installed.", style = type(Inter, 15.sp, 400, Palette.muted))
            }
        }
    }
}

/**
 * A quiet espresso card with a thin edge in the app's accent color.
 * Selected: it lifts, the edge thickens, it glows softly in its own color, and the star appears.
 */
@Composable
private fun AppCard(tv: TvApp, modifier: Modifier, onClick: () -> Unit) {
    val app = tv.app
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()

    Surface(
        onClick = onClick,
        modifier = modifier.aspectRatio(2.05f).semantics { contentDescription = app.label },
        interactionSource = interaction,
        shape = ClickableSurfaceDefaults.shape(CardShape),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.06f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Palette.card,
            focusedContainerColor = Palette.cardFocused,
            pressedContainerColor = Palette.cardFocused,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, Palette.hairline), shape = CardShape),
            focusedBorder = Border(BorderStroke(1.5.dp, Palette.ink.copy(alpha = 0.85f)), shape = CardShape),
        ),
        glow = ClickableSurfaceDefaults.glow(
            focusedGlow = Glow(elevationColor = app.accent.copy(alpha = 0.55f), elevation = 20.dp),
        ),
    ) {
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().height(if (focused) 5.dp else 3.dp).background(app.accent))
            if (focused) {
                Canvas(Modifier.align(Alignment.TopEnd).padding(top = 18.dp, end = 18.dp).size(12.dp)) {
                    drawStar(app.accent)
                }
            }
            Text(
                app.label,
                style = type(Inter, 17.sp, 500, if (focused) Palette.ink else Palette.label),
                maxLines = 1,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 18.dp, bottom = 16.dp, end = 12.dp),
            )
        }
    }
}

/** Outlined pill for quick actions; fills with cream when selected. */
@Composable
internal fun GhostPill(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(PillShape),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = Palette.label,
            focusedContainerColor = Palette.ink,
            focusedContentColor = Palette.onInk,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, Palette.ink.copy(alpha = 0.22f)), shape = PillShape),
            focusedBorder = Border(BorderStroke(1.dp, Palette.ink), shape = PillShape),
        ),
    ) {
        Text(
            label,
            style = type(Inter, 13.sp, 500, Color.Unspecified),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
        )
    }
}

internal fun greeting(hour: Int) = when (hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    else -> "Good evening"
}

internal fun type(family: FontFamily, size: TextUnit, weight: Int, color: Color) =
    TextStyle(fontFamily = family, fontWeight = FontWeight(weight), fontSize = size, color = color)

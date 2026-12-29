package app.quiettvhome.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.em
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.quiettvhome.Config
import app.quiettvhome.Inter
import app.quiettvhome.Josefin
import app.quiettvhome.type
import kotlinx.coroutines.delay
import java.time.LocalDateTime

/** The current time, refreshed every 15 seconds. */
@Composable
fun rememberNow(): LocalDateTime {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) { now = LocalDateTime.now(); delay(15_000) }
    }
    return now
}

/** "Morning" / "Afternoon" / "Evening", on the same hours as the shared screen's greeting. */
fun partOfDay(hour: Int) = when (hour) {
    in 5..11 -> "Morning"
    in 12..16 -> "Afternoon"
    else -> "Evening"
}

private val Pill = RoundedCornerShape(999.dp)

/** Outlined pill used for the quick actions; fills with [focusFill] when selected. */
@Composable
fun OutlinePill(
    label: String,
    onClick: () -> Unit,
    textSize: TextUnit,
    text: Color,
    outline: Color,
    focusFill: Color,
    focusText: Color,
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(Pill),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = text,
            focusedContainerColor = focusFill,
            focusedContentColor = focusText,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, outline), shape = Pill),
            focusedBorder = Border(BorderStroke(1.dp, focusFill), shape = Pill),
        ),
    ) {
        Text(label, style = type(Inter, textSize, 500, Color.Unspecified), modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
    }
}

/** The household name from [Config], with its optional note, as a nameplate. */
@Composable
fun Wordmark(ink: Color, muted: Color, size: TextUnit) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(Config.HOUSEHOLD_NAME.uppercase(), style = type(Josefin, size, 400, ink).copy(letterSpacing = 0.24.em))
        if (Config.HOUSEHOLD_NOTE.isNotBlank()) {
            Spacer(Modifier.width(size.value.dp * 0.9f))
            Text(
                Config.HOUSEHOLD_NOTE.uppercase(),
                style = type(Inter, size * 0.62f, 500, muted).copy(letterSpacing = 0.18.em),
                modifier = Modifier.padding(bottom = (size.value * 0.12f).dp),
            )
        }
    }
}

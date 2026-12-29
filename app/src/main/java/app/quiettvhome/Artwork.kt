package app.quiettvhome

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.cos
import kotlin.math.sin

/** A four-point star, scaled to the canvas: the app's mark. */
fun DrawScope.drawStar(color: Color) {
    val s = size.minDimension
    val c = s / 2f
    val k = s * 0.12f
    drawPath(Path().apply {
        moveTo(c, 0f)
        lineTo(c + k, c - k); lineTo(s, c)
        lineTo(c + k, c + k); lineTo(c, s)
        lineTo(c - k, c + k); lineTo(0f, c)
        lineTo(c - k, c - k); close()
    }, color)
}

/**
 * Espresso backdrop with a single fine-line sunburst in the top-right corner:
 * the mid-century hint, drawn as a hairline so it reads as contemporary.
 */
@Composable
fun WarmModernBackground(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawRect(Palette.bg)
        val u = size.height / 360f
        // Centered just off the top-right corner, so only arcs and rays sweep into view.
        val c = Offset(size.width + 30f * u, -40f * u)
        val line = Palette.mustard.copy(alpha = 0.15f)
        val stroke = Stroke(width = 1f * u)

        drawCircle(line, 150f * u, c, style = stroke)
        drawCircle(line, 205f * u, c, style = stroke)
        drawCircle(Palette.mustard.copy(alpha = 0.08f), 260f * u, c, style = stroke)

        // Rays fanning down and to the left, alternating long and short; they stop above the cards.
        for (i in 0..10) {
            val a = Math.toRadians(112.0 + i * 5.5)
            val inner = 70f * u
            val outer = (if (i % 2 == 0) 235f else 185f) * u
            drawLine(
                line,
                Offset(c.x + (inner * cos(a)).toFloat(), c.y + (inner * sin(a)).toFloat()),
                Offset(c.x + (outer * cos(a)).toFloat(), c.y + (outer * sin(a)).toFloat()),
                strokeWidth = 1f * u,
            )
        }
    }
}

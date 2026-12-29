package app.quiettvhome

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight

/**
 * "Warm modern" colors: a contemporary espresso-dark base with mid-century accents.
 * Change these to restyle the shared screen, the app tiles and the drawn artwork.
 */
object Palette {
    // Neutrals
    val bg = Color(0xFF161210)          // espresso, the page
    val card = Color(0xFF1F1916)        // resting card
    val cardFocused = Color(0xFF2A221D) // selected card
    val ink = Color(0xFFF2E9DD)         // primary text
    val label = Color(0xFFD9CBBB)       // card labels at rest
    val muted = Color(0xFFA8998A)       // secondary text
    val hairline = Color(0x1FF2E9DD)    // 12% ink: borders and dividers
    val onInk = Color(0xFF1A1411)       // text on a cream fill

    // Accents
    val navy = Color(0xFF6A8FAE)
    val orange = Color(0xFFD97A4C)
    val teal = Color(0xFF3E9490)
    val mustard = Color(0xFFE8B96B)
    val avocado = Color(0xFF84A866)
    val walnut = Color(0xFFC9B29B)
}

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun variable(res: Int, w: Int) =
    Font(res, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))

/** Display: headlines and the wordmark. */
val Josefin = FontFamily(variable(R.font.josefin_sans, 300), variable(R.font.josefin_sans, 400), variable(R.font.josefin_sans, 600))

/** Interface: everything small and functional. */
val Inter = FontFamily(variable(R.font.inter, 400), variable(R.font.inter, 500), variable(R.font.inter, 600))

package app.quiettvhome.ui

import androidx.compose.ui.graphics.Color

/** Background texture. */
enum class Texture { BLUEPRINT, CROSS_STITCH }

/** Detail along the bottom of the big panel: a weld seam with a spark, or a running stitch with a button. */
enum class Seam { WELD, STITCH }

/** Colors and details for one person's "library" home screen. Copy one of the themes below to make your own. */
data class LibraryTheme(
    val texture: Texture,
    val seam: Seam,
    val bgTop: Color,
    val bgBottom: Color,
    val ink: Color,
    val soft: Color,
    val muted: Color,
    val faint: Color,
    val grid: Color,
    val accent: Color,        // focus outline, glow and tagline rule
    val card: Color,
    val cardFocused: Color,
    val cardFocusedText: Color,
    val heroTop: Color,
    val heroBottom: Color,
    val heroText: Color,
    val heroSub: Color,
    val heroLabel: Color,
    val spark: Color,         // seam detail (spark or button)
    val seamLine: Color,
)

/** Deep navy and ember orange over a blueprint grid. */
val BlueprintTheme = LibraryTheme(
    texture = Texture.BLUEPRINT, seam = Seam.WELD,
    bgTop = Color(0xFF0F161E), bgBottom = Color(0xFF0A0F14),
    ink = Color(0xFFE6EDF3), soft = Color(0xFFC9D4DE), muted = Color(0xFF8FA3B5), faint = Color(0xFF5E7286),
    grid = Color(0xFF6A8FAE), accent = Color(0xFFFF8A3D),
    card = Color(0xFF151E28), cardFocused = Color(0xFF241A16), cardFocusedText = Color(0xFFFFF4EA),
    heroTop = Color(0xFF7A3A1D), heroBottom = Color(0xFF2A1A12),
    heroText = Color(0xFFFFF4EA), heroSub = Color(0xFFF2D6C2), heroLabel = Color(0xFFFFD2A8),
    spark = Color(0xFFFFD2A8), seamLine = Color(0xFFFFB37A).copy(alpha = 0.45f),
)

/** Golden yellow on warm black over cross-stitch fabric. */
val CraftTheme = LibraryTheme(
    texture = Texture.CROSS_STITCH, seam = Seam.STITCH,
    bgTop = Color(0xFF1B1810), bgBottom = Color(0xFF100E09),
    ink = Color(0xFFF7F0DC), soft = Color(0xFFE0D6BC), muted = Color(0xFFB8AB85), faint = Color(0xFF7C7254),
    grid = Color(0xFFF2C14E), accent = Color(0xFFF2C14E),
    card = Color(0xFF221E14), cardFocused = Color(0xFF2F2815), cardFocusedText = Color(0xFFFFF6DC),
    heroTop = Color(0xFFF6CB5A), heroBottom = Color(0xFFC98A1E),
    heroText = Color(0xFF2A2110), heroSub = Color(0xFF4A3A18), heroLabel = Color(0xFF5A4410),
    spark = Color(0xFFFFF6DC), seamLine = Color(0xFF2A2110).copy(alpha = 0.45f),
)

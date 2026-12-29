package app.quiettvhome

import androidx.compose.ui.graphics.Color
import app.quiettvhome.ui.BlueprintTheme
import app.quiettvhome.ui.CraftTheme
import app.quiettvhome.ui.LibraryTheme

/**
 * Everything you're likely to change, in one place. Edit, rebuild, reinstall.
 *
 * If you publish your own copy of this project, remember that this file will hold your
 * family's names and your town.
 */
object Config {
    /** Shown at the top left of every screen. */
    const val HOUSEHOLD_NAME = "Quiet TV Home"

    /** Small text after the household name, e.g. "Est. 2020". Leave blank for none. */
    const val HOUSEHOLD_NOTE = ""

    /**
     * The people who use this TV. [Person.name] must start with the first name shown under that person's
     * picture on Google TV's "Choose an account" screen: that's how the right home screen is picked.
     * Anyone not listed gets the shared screen, and so does anyone without a theme.
     */
    val PEOPLE = listOf(
        Person("Alex", tagline = "What are we watching?", theme = BlueprintTheme,
            chipFill = Color(0xFF2F4A66), chipRing = Color(0xFFFF8A3D)),
        Person("Sam", tagline = "Get comfortable.", theme = CraftTheme,
            chipFill = Color(0xFF6B5418), chipRing = Color(0xFFF2C14E)),
        Person("Riley"),
    )

    /**
     * The apps shown, in order. Anything not installed on the TV is skipped. Up to eight fit well.
     *
     * If you add an app, also add its package name to <queries> in AndroidManifest.xml, or Android hides it
     * from this one. `providerIds` are TMDB's IDs for a subscription service; they put new shows on its tile.
     */
    val APPS = listOf(
        StreamingApp("com.disney.disneyplus", "Disney+", Palette.navy, providerIds = listOf(337)),
        StreamingApp("com.google.android.youtube.tv", "YouTube", Palette.orange),
        StreamingApp("com.netflix.ninja", "Netflix", Palette.teal, providerIds = listOf(8)),
        StreamingApp("com.cbs.ott", "Paramount+", Palette.mustard, providerIds = listOf(2303, 2616)),
        StreamingApp("com.hulu.livingroomplus", "Hulu", Palette.avocado, providerIds = listOf(15)),
        StreamingApp("com.wbd.stream", "HBO Max", Palette.walnut, providerIds = listOf(1899)),
        StreamingApp("com.amazon.amazonvideo.livingroom", "Prime Video", Palette.navy, providerIds = listOf(9)),
        StreamingApp("com.moviesanywhere.goo", "Movies Anywhere", Palette.orange, newDigitalMovies = true),
    )

    /** Where to show the weather for. City-level numbers are plenty. Set to null to turn weather off. */
    val WEATHER: WeatherPlace? = WeatherPlace("New York", lat = 40.71, lon = -74.01)
    const val FAHRENHEIT = true

    /** Country for "what's streaming here" (two-letter code) and the original language of shows to include. */
    const val REGION = "US"
    const val SHOW_LANGUAGE = "en"
}

/** One person's profile. Without a [theme] they get the shared screen, with their name on the profile chip. */
data class Person(
    val name: String,
    val tagline: String = "",
    val theme: LibraryTheme? = null,
    val chipFill: Color = Color(0xFF3C5228),
    val chipRing: Color = Color(0xFF84A866),
) {
    /** What's stored on the TV to remember whose screen is showing: the lowercase first word of [name]. */
    val key: String get() = name.trim().substringBefore(' ').lowercase()
}

data class StreamingApp(
    val pkg: String,
    val label: String,
    val accent: Color,
    /** TMDB watch-provider IDs. Empty = no new shows on this tile. */
    val providerIds: List<Int> = emptyList(),
    /** Show movies newly released to buy digitally on this tile, for movie-library apps. */
    val newDigitalMovies: Boolean = false,
)

data class WeatherPlace(val name: String, val lat: Double, val lon: Double)

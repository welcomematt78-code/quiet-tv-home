package app.quiettvhome.recs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TmdbTest {
    @Test fun blankKeyDisables() {
        assertFalse(Tmdb.enabled(""))
        assertFalse(Tmdb.enabled("   "))
        assertTrue(Tmdb.enabled("abc"))
    }

    @Test fun imageUrls() {
        assertEquals("https://image.tmdb.org/t/p/w342/p.jpg", Tmdb.imageUrl("/p.jpg", "w342"))
        assertNull(Tmdb.imageUrl(null, "w342"))
        assertNull(Tmdb.imageUrl("", "w780"))
    }
}

package app.quiettvhome.ui

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import app.quiettvhome.recs.Tmdb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/** Recently shown show artwork, in memory only. */
private val artCache = LruCache<String, ImageBitmap>(40)

/** TMDB artwork for [path] at [size] (e.g. "w342"); [fallback] shows while loading, on failure, or with no art. */
@Composable
fun ArtImage(path: String?, size: String, modifier: Modifier, fallback: @Composable () -> Unit) {
    val url = Tmdb.imageUrl(path, size)
    // produceState keeps its value when [url] changes, so reset it first: otherwise the last show's art lingers.
    val bitmap by produceState(initialValue = url?.let { artCache.get(it) }, url) {
        value = url?.let { artCache.get(it) }
        if (url == null || value != null) return@produceState
        value = withContext(Dispatchers.IO) {
            runCatching {
                val conn = URL(url).openConnection() as HttpsURLConnection
                conn.connectTimeout = 10_000
                conn.readTimeout = 10_000
                try {
                    conn.inputStream.use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
        }?.also { artCache.put(url, it) }
    }
    Box(modifier) {
        val b = bitmap
        if (b != null) Image(b, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
        else fallback()
    }
}

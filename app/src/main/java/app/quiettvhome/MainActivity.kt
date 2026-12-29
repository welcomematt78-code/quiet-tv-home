package app.quiettvhome

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import app.quiettvhome.profile.ProfileStore
import app.quiettvhome.recs.Releases
import app.quiettvhome.recs.ShowRelease
import app.quiettvhome.recs.Tmdb
import app.quiettvhome.recs.WaitingStore
import app.quiettvhome.ui.LibraryScreen
import app.quiettvhome.ui.chooserIntent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {

    private var apps by mutableStateOf<List<TvApp>>(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ProfileStore.init(this)
        WaitingStore.init(this)
        setContent {
            val profile by ProfileStore.current.collectAsState()
            val person = Config.PEOPLE.firstOrNull { it.key == profile }
            val waitingLists by WaitingStore.lists().collectAsState()
            var candidates by remember { mutableStateOf<List<ShowRelease>>(emptyList()) }
            // "New on your services": one feed for everyone, refreshed on its own schedule. Holding a poster
            // doesn't trigger a refresh (those shows are already in the feed); the next refresh reads the latest lists.
            val currentLists by rememberUpdatedState(waitingLists)
            LaunchedEffect(Unit) {
                if (!Tmdb.enabled()) return@LaunchedEffect
                while (true) {
                    val latest = Tmdb.fetchCandidates(currentLists.values.flatten().toSet())
                    if (latest != null) candidates = latest // on failure, keep the last good row
                    delay(if (latest != null) TimeUnit.HOURS.toMillis(6) else TimeUnit.MINUTES.toMillis(10))
                }
            }
            var weather by remember { mutableStateOf<Weather?>(null) }
            LaunchedEffect(Unit) {
                val place = Config.WEATHER ?: return@LaunchedEffect
                while (true) {
                    val latest = fetchWeather(place)
                    if (latest != null) weather = latest
                    // On a failed request, try again soon instead of waiting the full interval.
                    val wait = if (latest != null) 30L else 2L
                    delay(TimeUnit.MINUTES.toMillis(wait))
                }
            }
            // This is the home screen: Back has nowhere to go.
            BackHandler(enabled = true) {}
            val onSmartHome = {
                open(
                    Intent("android.app.action.OPEN_NOTIFICATION_HANDLER_PANEL")
                        .setPackage("com.google.android.apps.tv.launcherx")
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    "Smart home",
                )
            }
            val onSettings = { open(Intent(Settings.ACTION_SETTINGS), "Settings") }
            val onWifi = { open(Intent(Settings.ACTION_WIFI_SETTINGS), "Wi-Fi settings") }
            val onProfile = { open(chooserIntent(), "Choose an account") }
            val onLaunch = { app: TvApp -> open(app.launch, app.app.label) }
            val onToggleWaiting = toggle@{ show: ShowRelease ->
                if (!show.kind.canWait) {
                    Toast.makeText(this, "Waiting for works with series", Toast.LENGTH_SHORT).show()
                    return@toggle
                }
                val added = WaitingStore.toggle(profile, show.id)
                Toast.makeText(this, if (added) "Added to Waiting for" else "Removed from Waiting for", Toast.LENGTH_SHORT).show()
            }
            val theme = person?.theme
            if (person != null && theme != null) {
                LibraryScreen(
                    person, theme, apps, weather, onLaunch, onSmartHome, onSettings, onWifi, onProfile,
                    shows = Releases.byService(candidates, waitingLists[profile].orEmpty()),
                    waiting = waitingLists[profile].orEmpty(),
                    onToggleWaiting = onToggleWaiting,
                )
            } else {
                HomeScreen(
                    apps = apps, weather = weather, onLaunch = onLaunch, onSmartHome = onSmartHome,
                    onSettings = onSettings, onWifi = onWifi, person = person, onProfile = onProfile,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Re-read installed apps each time Home shows, so installs and removals appear.
        lifecycleScope.launch {
            apps = withContext(Dispatchers.Default) { loadApps(this@MainActivity) }
        }
    }

    private fun open(intent: Intent, label: String) {
        runCatching { startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { Toast.makeText(this, "Couldn't open $label", Toast.LENGTH_SHORT).show() }
    }
}

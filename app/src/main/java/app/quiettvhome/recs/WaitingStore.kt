package app.quiettvhome.recs

import android.content.Context
import android.content.SharedPreferences
import app.quiettvhome.Config
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Pure helpers for the "Waiting for" lists (TMDB show IDs). */
object WaitingLists {
    fun toggle(current: Set<Int>, id: Int): Set<Int> = if (id in current) current - id else current + id

    fun encode(ids: Set<Int>): String = ids.sorted().joinToString(",")
    fun decode(s: String?): Set<Int> = s.orEmpty().split(',').mapNotNull { it.trim().toIntOrNull() }.toSet()
}

/** Each person's "Waiting for" list, kept only in this app's private storage on the TV. */
object WaitingStore {
    private const val FILE = "waiting"

    private val state = MutableStateFlow<Map<String, Set<Int>>>(emptyMap())
    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        prefs = p
        state.value = Config.PEOPLE.filter { it.theme != null }.associate { it.key to WaitingLists.decode(p.getString(it.key, null)) }
    }

    fun lists(): StateFlow<Map<String, Set<Int>>> = state.asStateFlow()

    /** Adds or removes [id] on the list of the person whose key is [profile]. True if it's now on the list. */
    fun toggle(profile: String, id: Int): Boolean {
        if (profile !in state.value) return false
        val next = WaitingLists.toggle(state.value[profile].orEmpty(), id)
        state.value = state.value + (profile to next)
        prefs?.edit()?.putString(profile, WaitingLists.encode(next))?.apply()
        return id in next
    }
}

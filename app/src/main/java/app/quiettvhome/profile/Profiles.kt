package app.quiettvhome.profile

import android.content.Context
import android.content.SharedPreferences
import app.quiettvhome.Config
import app.quiettvhome.Person
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Reads the labels on Google TV's "Choose an account" screen.
 *
 * Privacy: labels contain full names and email addresses. Only the first word is looked at,
 * and nothing from the label is kept: callers get a [Config.PEOPLE] key or [SHARED] back and nothing else.
 */
object ChooserLabels {
    /** Stored when the account in use isn't in [Config.PEOPLE]: show the shared screen. */
    const val SHARED = ""

    private val notAPerson = setOf("add", "manage")

    /** The profile an avatar label belongs to, or null for "Add account", "Manage accounts" or blank. */
    fun profileFor(label: CharSequence?, people: List<Person> = Config.PEOPLE): String? {
        val first = label?.toString()?.trim()?.split(' ', ',')?.firstOrNull()?.lowercase().orEmpty()
        if (first.isEmpty() || first in notAPerson) return null
        return people.firstOrNull { it.key == first }?.key ?: SHARED
    }

    /** True for an account avatar ("…: select to log in" / "…: select to continue…"), not other buttons or tiles. */
    fun isAvatar(description: CharSequence?): Boolean =
        description?.contains(": select to", ignoreCase = true) == true

    /** True if these on-screen descriptions are Google's account chooser (used when no window event was seen). */
    fun looksLikeChooser(descriptions: Sequence<CharSequence?>): Boolean = descriptions.any { isAvatar(it) }

    /** True for the avatar Google marks as the account currently in use. */
    fun isCurrent(description: CharSequence?): Boolean =
        description?.contains("continue with current account", ignoreCase = true) == true
}

/** Whose home screen to show ([Person.key]), kept in this app's private storage on the TV. Defaults to shared. */
object ProfileStore {
    private const val FILE = "profile"
    private const val KEY = "active"

    private val state = MutableStateFlow(ChooserLabels.SHARED)
    val current: StateFlow<String> = state.asStateFlow()

    private var prefs: SharedPreferences? = null
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { p, k ->
        if (k == KEY) state.value = p.getString(KEY, null) ?: ChooserLabels.SHARED
    }

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        prefs = p
        state.value = p.getString(KEY, null) ?: ChooserLabels.SHARED
        p.registerOnSharedPreferenceChangeListener(listener)
    }

    fun set(key: String) {
        if (state.value == key) return
        state.value = key
        prefs?.edit()?.putString(KEY, key)?.apply()
    }
}

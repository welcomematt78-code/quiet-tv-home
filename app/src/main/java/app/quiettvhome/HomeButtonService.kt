package app.quiettvhome

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import app.quiettvhome.profile.ChooserLabels
import app.quiettvhome.profile.ProfileStore

/**
 * Two jobs, both limited to Google's TV launcher (see res/xml/home_button_service.xml):
 *
 * 1. Google TV sends the remote's Home button to Google's own home screen, whatever home app is
 *    chosen. This sends it to Quiet TV Home instead.
 * 2. When Google's "Choose an account" screen is showing, it reads which account is current or
 *    picked, so the app shows the matching person's home screen.
 *
 * Privacy: avatar labels hold full names and email addresses. They are read in memory only on
 * Google's launcher screens, mapped to a key from [Config.PEOPLE] by [ChooserLabels], and dropped. That key
 * is the only thing kept. Nothing is logged or sent.
 */
class HomeButtonService : AccessibilityService() {

    /**
     * Class of the most recent Google launcher window; [RedirectRule.REDIRECTED] once Quiet TV Home has
     * been brought forward; [CHOOSER_DETECTED] when the chooser was recognised from its contents;
     * null until anything is known (e.g. right after boot).
     */
    private var lastWindow: String? = null
    private val inChooser get() = lastWindow?.contains(CHOOSER_CLASS_HINT) == true

    /** Set once a person picks an avatar in this chooser, so the old "current" label can't overwrite it. */
    private var pickedInThisChooser = false

    private val handler = Handler(Looper.getMainLooper())
    private var redirectPending = false
    private val pendingRedirect = Runnable {
        redirectPending = false
        if (RedirectRule.onContentChange(lastWindow) && launcherIsInFront() && !chooserShowing()) {
            redirect()
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        ProfileStore.init(this)
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_HOME) return false
        if (event.action == KeyEvent.ACTION_UP) redirect()
        return true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.packageName != GOOGLE_HOME_PKG) return
        runCatching {
            when (event.eventType) {
                AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                    handler.removeCallbacks(pendingRedirect) // a new window settles it either way
                    redirectPending = false
                    pickedInThisChooser = false
                    val cls = event.className?.toString().orEmpty()
                    lastWindow = cls
                    if (RedirectRule.onWindowState(cls)) redirect()
                    if (inChooser) readCurrentAccount()
                }
                AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> when {
                    inChooser -> readCurrentAccount()
                    // Nothing known yet (just connected): Google's wake chooser may already be up.
                    lastWindow == null && chooserShowing() -> { lastWindow = CHOOSER_DETECTED; readCurrentAccount() }
                    // Google's home may already be showing (Home pressed there, or the TV just booted into it).
                    // A new window's first redraw can arrive just before its window event, so wait briefly and
                    // redirect only if no new window turned up meanwhile. Google's home redraws constantly,
                    // so later redraws must not restart the wait.
                    RedirectRule.onContentChange(lastWindow) && !redirectPending -> {
                        redirectPending = true
                        handler.postDelayed(pendingRedirect, SETTLE_MS)
                    }
                }
                AccessibilityEvent.TYPE_VIEW_CLICKED -> if (inChooser) {
                    val label = event.contentDescription
                    if (ChooserLabels.isAvatar(label)) {
                        ChooserLabels.profileFor(label)?.let {
                            ProfileStore.set(it)
                            pickedInThisChooser = true
                        }
                    }
                }
            }
        }
    }

    /** Finds the avatar Google marks "continue with current account" and records whose it is. */
    private fun readCurrentAccount() {
        if (pickedInThisChooser) return
        launcherNodes { desc ->
            if (ChooserLabels.isCurrent(desc)) {
                ChooserLabels.profileFor(desc)?.let(ProfileStore::set)
                true
            } else false
        }
    }

    private fun launcherIsInFront() = rootInActiveWindow?.packageName == GOOGLE_HOME_PKG

    private fun chooserShowing(): Boolean {
        var found = false
        launcherNodes { desc -> ChooserLabels.isAvatar(desc).also { found = it } }
        return found
    }

    /**
     * Walks the front window's descriptions, only when it belongs to Google's launcher, until
     * [visit] returns true. Descriptions are passed straight through and never kept.
     */
    private fun launcherNodes(visit: (CharSequence?) -> Boolean) {
        val root = rootInActiveWindow ?: return
        if (root.packageName != GOOGLE_HOME_PKG) return
        val stack = ArrayDeque<AccessibilityNodeInfo>().apply { add(root) }
        var visited = 0
        while (stack.isNotEmpty() && visited < MAX_NODES) {
            val node = stack.removeLast()
            visited++
            if (visit(node.contentDescription)) return
            for (i in 0 until node.childCount) node.getChild(i)?.let(stack::add)
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private var lastRedirect = 0L

    /** Brings Quiet TV Home forward (at most once a second). */
    private fun redirect() {
        val now = SystemClock.uptimeMillis()
        if (now - lastRedirect < 1_000) return
        lastRedirect = now
        startActivity(
            Intent(this, MainActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        )
        // Quiet TV Home is in front now: later launcher redraws aren't the viewer looking at Google's home.
        lastWindow = RedirectRule.REDIRECTED
    }

    companion object {
        const val GOOGLE_HOME_PKG = "com.google.android.apps.tv.launcherx"
        const val GOOGLE_HOME_ACTIVITY = "com.google.android.apps.tv.launcherx.home.HomeActivity"
        /** Matches both ProfileChooserActivity and the ProxyProfileChooserActivity shown on wake. */
        const val CHOOSER_CLASS_HINT = "ProfileChooser"
        private const val CHOOSER_DETECTED = "ProfileChooser(detected)"
        private const val MAX_NODES = 200
        private const val SETTLE_MS = 700L
    }
}

/** When to send the viewer from Google's launcher to Quiet TV Home. Pure, so it can be unit tested. */
object RedirectRule {
    /** Marker for "Quiet TV Home was just brought forward". */
    const val REDIRECTED = "redirected"

    /** A launcher window opened: redirect only if it's Google's home screen. */
    fun onWindowState(windowClass: String): Boolean = windowClass == HomeButtonService.GOOGLE_HOME_ACTIVITY

    /**
     * Something in the launcher redrew without a new window: redirect if the last window seen was
     * Google's home screen, or none has been seen yet (the service just started, e.g. at boot).
     */
    fun onContentChange(lastWindow: String?): Boolean =
        lastWindow == null || lastWindow == HomeButtonService.GOOGLE_HOME_ACTIVITY
}

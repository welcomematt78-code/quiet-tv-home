package app.quiettvhome.profile

import app.quiettvhome.RedirectRule
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RedirectRuleTest {
    private val home = "com.google.android.apps.tv.launcherx.home.HomeActivity"
    private val chooser = "com.google.android.apps.tv.launcherx.profile.chooser.ProfileChooserActivity"
    private val dashboard = "com.google.android.apps.tv.launcherx.dashboard.DashboardHandler"

    @Test fun homeOpeningRedirects() = assertTrue(RedirectRule.onWindowState(home))
    @Test fun chooserAndDashboardDoNot() {
        assertFalse(RedirectRule.onWindowState(chooser))
        assertFalse(RedirectRule.onWindowState(dashboard))
    }
    @Test fun contentChangeOnHomeAlreadyShowingRedirects() = assertTrue(RedirectRule.onContentChange(lastWindow = home))
    @Test fun contentChangeRightAfterConnectRedirects() = assertTrue(RedirectRule.onContentChange(lastWindow = null))
    @Test fun contentChangeInChooserOrDashboardDoesNot() {
        assertFalse(RedirectRule.onContentChange(lastWindow = chooser))
        assertFalse(RedirectRule.onContentChange(lastWindow = dashboard))
    }

    // Once Quiet TV Home has been brought forward, launcher redraws must not pull it again.
    @Test fun contentChangeAfterRedirectDoesNot() =
        assertFalse(RedirectRule.onContentChange(lastWindow = RedirectRule.REDIRECTED))
}

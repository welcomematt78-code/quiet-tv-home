package app.quiettvhome.profile

import app.quiettvhome.Person
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChooserLabelsTest {

    private val people = listOf(Person("Alex"), Person("Sam"), Person("Riley Jo"))
    private fun profileFor(label: String?) = ChooserLabels.profileFor(label, people)

    @Test fun peopleAreFoundByFirstName() {
        assertEquals("alex", profileFor("Alex B. Example, alex@example.com, : select to log in"))
        assertEquals("sam", profileFor("Sam"))
        assertEquals("riley", profileFor("Riley Example, Google kids profile, : select to log in"))
    }

    @Test fun firstWordOnly() {
        assertEquals("alex", profileFor("  alex,foo"))
        assertEquals("sam", profileFor("SAM"))
    }

    @Test fun unknownPersonGetsSharedScreen() {
        assertEquals(ChooserLabels.SHARED, profileFor("Grandma Example, grandma@example.com"))
    }

    @Test fun addAndManageAreIgnored() {
        assertNull(profileFor("Add account"))
        assertNull(profileFor("Manage accounts"))
        assertNull(profileFor(""))
        assertNull(profileFor(null))
    }

    @Test fun currentItemWins() {
        assertTrue(ChooserLabels.isCurrent("Alex B. Example, e, : select to continue with current account"))
        assertFalse(ChooserLabels.isCurrent("Sam Example, e, : select to log in"))
        assertFalse(ChooserLabels.isCurrent(null))
    }

    // Only avatar items (": select to …") count as a pick.
    @Test fun onlyAvatarsArePicks() {
        assertTrue(ChooserLabels.isAvatar("Sam Example, sam@example.com, : select to log in"))
        assertTrue(ChooserLabels.isAvatar("Alex B. Example, alex@example.com, : select to continue with current account"))
        assertFalse(ChooserLabels.isAvatar("Living room lights"))
        assertFalse(ChooserLabels.isAvatar("Use another account"))
        assertFalse(ChooserLabels.isAvatar(null))
    }

    // Recognise the chooser from its contents when no window event was seen.
    @Test fun recognisesChooserFromContents() {
        assertTrue(ChooserLabels.looksLikeChooser(sequenceOf(null, "Choose an account", "Sam Example, e, : select to log in")))
        assertFalse(ChooserLabels.looksLikeChooser(sequenceOf("For you", "Continue watching", null)))
    }
}

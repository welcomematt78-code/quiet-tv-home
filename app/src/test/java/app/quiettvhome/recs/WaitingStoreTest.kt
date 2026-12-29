package app.quiettvhome.recs

import org.junit.Assert.assertEquals
import org.junit.Test

class WaitingStoreTest {
    @Test fun toggleAddsThenRemoves() {
        assertEquals(setOf(5), WaitingLists.toggle(emptySet(), 5))
        assertEquals(setOf(7), WaitingLists.toggle(setOf(5, 7), 5))
    }

    @Test fun savedFormRoundTrips() {
        assertEquals(setOf(1, 22, 333), WaitingLists.decode(WaitingLists.encode(setOf(1, 22, 333))))
        assertEquals(emptySet<Int>(), WaitingLists.decode(""))
        assertEquals(setOf(4), WaitingLists.decode("4,x,"))
    }
}

package com.dannycom888.shieldkaraoke.state

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.1.7: the runtime pack registry. [DancerKeys.ALL] is
 * computed from [DancerKeys.installedPackKeys] (published
 * once by KaraokeApp's pack discovery): Amy first, then the
 * installed packs' keys in canonical stage order. With no
 * packs installed the roster is exactly the v1.1.0 Amy-only
 * roster — which is what [DancerKeysTest] pins in its own
 * fresh JVM. The registry is reset after every test here so
 * no state leaks between tests in a shared JVM.
 */
class DancerKeysRegistryTest {

    @After
    fun resetRegistry() {
        DancerKeys.installedPackKeys = emptyList()
    }

    @Test
    fun noPacksInstalledKeepsTheAmyOnlyRoster() {
        DancerKeys.installedPackKeys = emptyList()
        assertEquals(listOf("modern"), DancerKeys.ALL)
        assertFalse(DancerKeys.isValid(DancerKeys.ANCIENT))
    }

    @Test
    fun anInstalledPackJoinsTheRosterAfterAmy() {
        DancerKeys.installedPackKeys = listOf("ancient")
        assertEquals(listOf("modern", "ancient"), DancerKeys.ALL)
        assertTrue(DancerKeys.isValid(DancerKeys.ANCIENT))
        // Still not selectable: packs that are not installed.
        assertFalse(DancerKeys.isValid(DancerKeys.SUMO))
        assertFalse(DancerKeys.isValid(DancerKeys.ROBOT))
    }

    @Test
    fun rosterOrderIsCanonicalStageOrderNotInstallOrder() {
        DancerKeys.installedPackKeys = listOf("robot", "sumo", "ancient")
        assertEquals(
            listOf("modern", "ancient", "sumo", "robot"),
            DancerKeys.ALL,
        )
    }

    @Test
    fun junkInTheRegistryIsFilteredOut() {
        // Unknown keys, Amy herself and duplicates can never
        // corrupt the roster: ALL is built by walking the
        // known keys in stage order.
        DancerKeys.installedPackKeys =
            listOf("nonsense", "modern", "ancient", "ancient", "girl")
        assertEquals(listOf("modern", "ancient"), DancerKeys.ALL)
    }
}

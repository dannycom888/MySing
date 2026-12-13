package com.dannycom888.shieldkaraoke.video

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.1.7: the dancer-pack contract's pure predicates — the
 * values the pack apps' manifests are written against, which
 * keys may arrive via a pack, the same-signer check, and
 * the canonical stage ordering.
 */
class DancerPackContractTest {

    @Test
    fun contractConstantsMatchThePackManifests() {
        assertEquals(
            "com.dannycom888.shieldkaraoke.action.DANCER_PACK",
            DancerPackContract.ACTION,
        )
        assertEquals(
            "com.dannycom888.shieldkaraoke.pack.DANCER_KEY",
            DancerPackContract.META_DANCER_KEY,
        )
        assertEquals(
            "com.dannycom888.shieldkaraoke.pack.",
            DancerPackContract.PACKAGE_PREFIX,
        )
        assertTrue(
            "com.dannycom888.shieldkaraoke.pack.xiuying"
                .startsWith(DancerPackContract.PACKAGE_PREFIX),
        )
    }

    @Test
    fun packKeysAreKnownNonAmyKeys() {
        assertTrue(DancerPackContract.isPackKey("ancient"))
        assertTrue(DancerPackContract.isPackKey("sumo"))
        assertTrue(DancerPackContract.isPackKey("robot"))
        assertTrue(DancerPackContract.isPackKey("william"))
        // Amy is built in — never a pack.
        assertFalse(DancerPackContract.isPackKey("modern"))
        // Unknown keys have no stage name or join law.
        assertFalse(DancerPackContract.isPackKey("girl"))
        assertFalse(DancerPackContract.isPackKey("nonsense"))
        assertFalse(DancerPackContract.isPackKey(null))
        assertFalse(DancerPackContract.isPackKey(""))
    }

    @Test
    fun sameSignerNeedsOneByteEqualDigestPair() {
        val a = listOf(byteArrayOf(1, 2, 3), byteArrayOf(4, 5))
        assertTrue(
            DancerPackContract.sameSigner(
                a, listOf(byteArrayOf(9), byteArrayOf(4, 5)),
            ),
        )
        assertFalse(
            DancerPackContract.sameSigner(a, listOf(byteArrayOf(1, 2, 4))),
        )
        assertFalse(DancerPackContract.sameSigner(a, emptyList()))
        assertFalse(DancerPackContract.sameSigner(emptyList(), a))
        // Same bytes, different length is not the same digest.
        assertFalse(
            DancerPackContract.sameSigner(
                listOf(byteArrayOf(1, 2)), listOf(byteArrayOf(1, 2, 0)),
            ),
        )
    }

    @Test
    fun stageOrderFollowsTheLabelsTable() {
        assertEquals(
            listOf("ancient", "sumo", "robot"),
            DancerPackContract.stageOrder(listOf("robot", "ancient", "sumo")),
        )
        // v1.1.15 stage order: Hannah before Sanshiro,
        // WALL-E then William last of the pack dancers.
        assertEquals(
            listOf("ancient", "ancient_girl", "sumo", "robot", "william"),
            DancerPackContract.stageOrder(
                listOf("william", "robot", "sumo", "ancient_girl", "ancient"),
            ),
        )
        assertEquals(
            listOf("modern", "ancient"),
            DancerPackContract.stageOrder(listOf("ancient", "modern")),
        )
        // Unknown keys drop out, duplicates collapse.
        assertEquals(
            listOf("ancient"),
            DancerPackContract.stageOrder(listOf("nonsense", "ancient", "ancient")),
        )
        assertEquals(emptyList<String>(), DancerPackContract.stageOrder(emptyList()))
    }
}

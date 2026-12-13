package com.dannycom888.shieldkaraoke.state

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.1.0 roster: Amy is the ONLY selectable dancer — the
 * video pack ships her alone. The other five keys stay
 * defined (with their stage names) so stored picks and queue
 * entries from the six-dancer era still resolve a name, but
 * they are no longer valid selections and degrade to the
 * default exactly like the retired "girl" key or any unknown
 * key — phones and TV prefs still holding them must not
 * crash or wedge.
 */
class DancerKeysTest {

    @Test
    fun rosterIsAmyOnly() {
        assertEquals(listOf("modern"), DancerKeys.ALL)
    }

    @Test
    fun onlyAmyIsAValidSelection() {
        assertTrue(DancerKeys.isValid(DancerKeys.MODERN))
        assertFalse(DancerKeys.isValid(DancerKeys.ANCIENT))
        assertFalse(DancerKeys.isValid(DancerKeys.SUMO))
        assertFalse(DancerKeys.isValid(DancerKeys.ANCIENT_GIRL))
        assertFalse(DancerKeys.isValid(DancerKeys.BABY))
        assertFalse(DancerKeys.isValid(DancerKeys.ROBOT))
        // v1.1.15: William is registered but, like every
        // pack dancer, selectable only with his pack
        // installed — no packs exist in the JVM tests.
        assertFalse(DancerKeys.isValid(DancerKeys.WILLIAM))
        assertFalse(DancerKeys.isValid("girl"))
    }

    @Test
    fun knownKeysCarryNamesEvenWhenNotSelectable() {
        // isKnown is the name table's domain: all seven keys
        // are known; garbage and null are not. Name display
        // resolves through it, selection through isValid.
        for (key in listOf("modern", "ancient", "sumo", "ancient_girl", "baby", "robot", "william")) {
            assertTrue(DancerKeys.isKnown(key))
        }
        assertFalse(DancerKeys.isKnown("girl"))
        assertFalse(DancerKeys.isKnown("nonsense"))
        assertFalse(DancerKeys.isKnown(null))
    }

    @Test
    fun stageNamesSurviveForLegacyPicks() {
        // The name records stay complete even though only
        // Amy is selectable: an old queue entry naming 秀颖
        // still displays her name.
        assertEquals("Amy", DancerKeys.label("modern"))
        assertEquals("秀颖", DancerKeys.label("ancient"))
        assertEquals("姿三四郎", DancerKeys.label("sumo"))
        assertEquals("汉娜", DancerKeys.label("ancient_girl"))
        assertEquals("哪吒", DancerKeys.label("baby"))
        assertEquals("瓦力", DancerKeys.label("robot"))
        assertEquals("伟霖", DancerKeys.label("william"))
        assertEquals(
            setOf("modern", "ancient", "sumo", "ancient_girl", "baby", "robot", "william"),
            DancerKeys.LABELS.keys,
        )
    }

    @Test
    fun stageOrderIsTheGroupLineup() {
        // v1.1.15: LABELS' order is the canonical stage
        // order every picker and the pack contract read:
        // Amy → 秀颖 → 汉娜 → 姿三四郎 → 瓦力 → 伟霖， with
        // 哪吒's name record last. With every pack
        // installed, ALL is exactly this order minus 哪吒
        // (he has no pack).
        assertEquals(
            listOf("modern", "ancient", "ancient_girl", "sumo", "robot", "william", "baby"),
            DancerKeys.LABELS.keys.toList(),
        )
        assertEquals(
            DancerKeys.LABELS.keys.toList(),
            DancerKeys.LABELS_EN.keys.toList(),
        )
    }

    @Test
    fun englishStageNames() {
        // v1.0.13: the phone page's English cards read these names;
        // the page carries the same mapping inline and PhonePageTest
        // pins the two sides together.
        assertEquals("Amy", DancerKeys.labelEn("modern"))
        assertEquals("Xiuying", DancerKeys.labelEn("ancient"))
        assertEquals("Sanshiro", DancerKeys.labelEn("sumo"))
        assertEquals("Hannah", DancerKeys.labelEn("ancient_girl"))
        assertEquals("Nezha", DancerKeys.labelEn("baby"))
        assertEquals("WALL-E", DancerKeys.labelEn("robot"))
        assertEquals("William", DancerKeys.labelEn("william"))
        assertEquals(
            setOf("modern", "ancient", "sumo", "ancient_girl", "baby", "robot", "william"),
            DancerKeys.LABELS_EN.keys,
        )
        assertEquals("Amy", DancerKeys.labelEn("girl"))
        assertEquals("Amy", DancerKeys.labelEn(null))
    }

    @Test
    fun retiredAndUnknownKeysFallBackToDefault() {
        assertEquals("Amy", DancerKeys.label("girl"))
        assertEquals("Amy", DancerKeys.label("nonsense"))
        assertEquals("Amy", DancerKeys.label(null))
        assertEquals(DancerKeys.MODERN, DancerKeys.DEFAULT)
    }
}

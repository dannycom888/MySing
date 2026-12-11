package com.dannycom888.shieldkaraoke.server

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.1.7: the phone page's dancer cards are generated from
 * the roster the serving app passes in (Amy plus installed
 * dancer packs). Every key gets a card in all three sets —
 * the standing picker's data-who, the order box's
 * data-opick and the change box's data-pick — and each set
 * still ends with exactly one mystery card.
 */
class PhonePagePackCardsTest {

    private val page = PhonePage.html("", emptyMap(), listOf("modern", "ancient"))

    @Test
    fun packDancerHasACardInAllThreeSets() {
        assertTrue(page.contains("data-who=\"ancient\""))
        assertTrue(page.contains("data-pick=\"ancient\""))
        assertTrue(page.contains("data-opick=\"ancient\""))
        // Same artwork routes as Amy's card: the anim route
        // with the static portrait as the onerror fallback.
        assertTrue(page.contains("src=\"/dancer-anim/ancient\""))
        assertTrue(page.contains("this.src='/dancer-img/ancient'"))
        // The name span starts on the Chinese stage name; the
        // page's language switch relabels it from there.
        assertTrue(page.contains("<span data-dancer=\"ancient\">秀颖</span>"))
        // Amy's cards are untouched.
        assertTrue(page.contains("data-who=\"modern\""))
        assertTrue(page.contains("data-pick=\"modern\""))
        assertTrue(page.contains("data-opick=\"modern\""))
    }

    @Test
    fun eachSetStillEndsWithExactlyOneMysteryCard() {
        assertEquals(3, page.split("class=\"dcard mystery\"").size - 1)
        // And the mystery cards still trail the real cards.
        assertTrue(page.indexOf("data-who=\"ancient\"") < page.indexOf("class=\"dcard mystery\""))
    }

    @Test
    fun defaultPageStaysAmyOnly() {
        val plain = PhonePage.html()
        assertEquals(3, plain.split("class=\"dcard mystery\"").size - 1)
        assertTrue(plain.contains("data-who=\"modern\""))
    }
}

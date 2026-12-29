package com.dannycom888.shieldkaraoke.library

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Cache protection (v1.1.16): a scan that could not reach
 * its SAF root, or that found nothing where a catalogue
 * already exists (the unplugged-drive signature), must
 * never replace the live catalogue or overwrite its
 * on-disk cache. A scan that really walked the tree —
 * even one that found fewer songs than before — replaces
 * as usual.
 */
class CacheProtectionTest {

    @Test
    fun unreachableRootNeverReplaces() {
        // Whatever the scan claims, a root that did not
        // answer proves nothing about the library.
        assertFalse(CacheProtection.shouldReplaceCatalog(0, 1092, rootReachable = false))
        assertFalse(CacheProtection.shouldReplaceCatalog(500, 1092, rootReachable = false))
        assertFalse(CacheProtection.shouldReplaceCatalog(0, 0, rootReachable = false))
        assertFalse(CacheProtection.shouldSaveCache(0, 1092, rootReachable = false))
        assertFalse(CacheProtection.shouldSaveCache(500, 1092, rootReachable = false))
    }

    @Test
    fun emptyScanNeverOverwritesNonEmptyCatalogue() {
        assertFalse(CacheProtection.shouldReplaceCatalog(0, 1092, rootReachable = true))
        assertFalse(CacheProtection.shouldReplaceCatalog(0, 1, rootReachable = true))
        assertFalse(CacheProtection.shouldSaveCache(0, 1092, rootReachable = true))
    }

    @Test
    fun nonEmptyScanReplaces() {
        assertTrue(CacheProtection.shouldReplaceCatalog(1092, 1092, rootReachable = true))
        // A smaller non-empty scan is a real walk: songs
        // really were deleted, so it replaces.
        assertTrue(CacheProtection.shouldReplaceCatalog(900, 1092, rootReachable = true))
        assertTrue(CacheProtection.shouldReplaceCatalog(1, 1092, rootReachable = true))
        assertTrue(CacheProtection.shouldSaveCache(900, 1092, rootReachable = true))
    }

    @Test
    fun emptyScanOverEmptyCatalogueReplaces() {
        // Nothing to protect: an empty library stays empty.
        assertTrue(CacheProtection.shouldReplaceCatalog(0, 0, rootReachable = true))
        assertTrue(CacheProtection.shouldSaveCache(0, 0, rootReachable = true))
    }

    @Test
    fun firstScanFillsEmptyCatalogue() {
        assertTrue(CacheProtection.shouldReplaceCatalog(1092, 0, rootReachable = true))
        assertTrue(CacheProtection.shouldSaveCache(1092, 0, rootReachable = true))
    }
}

package com.dannycom888.shieldkaraoke.library

/**
 * Decides whether a fresh library scan may replace the
 * catalogue the app is already showing (and the on-disk
 * cache behind it, [LibraryCache]), kept pure so the rule
 * can be unit tested without a SAF tree.
 *
 * Why this exists (v1.1.16): the song library lives on an
 * external drive behind a SAF tree. When that drive is
 * unplugged or its volume unmounts, the tree root stops
 * answering and a rescan "succeeds" with zero songs — not
 * because the library emptied, but because there was
 * nothing to scan. Replacing the catalogue with that empty
 * result wipes the singer/song lists on screen and, worse,
 * overwrites the cache file, so even after the drive is
 * plugged back in the app cold-starts to an empty library
 * until a full rescan lands. A scan that could not reach
 * its root, or that found nothing where a catalogue
 * already exists, is evidence about the drive — never
 * evidence that the songs are gone — so it must not
 * replace anything.
 *
 * The rule, shared by the in-memory replacement and the
 * cache save so the two can never disagree:
 * - root unreachable → never replace, whatever the scan
 *   claims to have found;
 * - empty scan over a non-empty catalogue → never
 *   replace (the unplugged-drive signature);
 * - otherwise replace — including a non-empty scan (the
 *   normal rescan, even a smaller one: songs really were
 *   deleted) and an empty scan over an empty catalogue
 *   (a genuinely empty library stays empty, harmlessly).
 */
object CacheProtection {

    /** May the scan result replace the catalogue currently
     *  in memory? [scannedCount] is how many songs the scan
     *  found, [currentCount] how many the live catalogue
     *  holds, [rootReachable] whether the scan's tree root
     *  answered at all. */
    fun shouldReplaceCatalog(
        scannedCount: Int,
        currentCount: Int,
        rootReachable: Boolean,
    ): Boolean = allowed(scannedCount, currentCount, rootReachable)

    /** May the scan result be written over the on-disk
     *  catalogue cache? The same rule as
     *  [shouldReplaceCatalog]: the cache is the catalogue's
     *  cold-start twin, and protecting one while overwriting
     *  the other would just move the wipe to the next
     *  launch. */
    fun shouldSaveCache(
        scannedCount: Int,
        currentCount: Int,
        rootReachable: Boolean,
    ): Boolean = allowed(scannedCount, currentCount, rootReachable)

    private fun allowed(
        scannedCount: Int,
        currentCount: Int,
        rootReachable: Boolean,
    ): Boolean {
        if (!rootReachable) return false
        if (scannedCount <= 0 && currentCount > 0) return false
        return true
    }
}

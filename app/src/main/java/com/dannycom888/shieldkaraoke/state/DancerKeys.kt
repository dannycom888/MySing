package com.dannycom888.shieldkaraoke.state

/**
 * The dancers, identified by stable string keys shared by
 * the phone page, the HTTP server, [Prefs] and the TV UI (which maps
 * keys to drawables). Whoever orders a song picks its dancer — and
 * since v1.0.52 that pick is frozen into the song's queue entry at
 * order time (bound to the *song*, no longer resolved per orderer
 * at playback).
 *
 * v1.0.12: the modern girl was replaced by the sumo wrestler
 * （姿三四郎） and every dancer got a stage name. Keys stay stable —
 * only the sumo key is new; a stored "girl" selection (TV prefs or
 * a phone's localStorage) is simply no longer valid and falls back
 * to the default everywhere, exactly like any unknown key.
 *
 * v1.1.0: only Amy ships (see [ALL]); the other five keys and
 * their stage names stay defined so old picks still resolve a
 * name, but they are no longer valid selections.
 */
object DancerKeys {
    const val MODERN = "modern"
    const val ANCIENT = "ancient"
    const val SUMO = "sumo"
    const val ANCIENT_GIRL = "ancient_girl"
    const val BABY = "baby"
    const val ROBOT = "robot"

    /**
     * Dancer packs installed on this device (v1.1.7), discovered
     * once at app start by KaraokeApp (DancerPackDiscovery) and
     * published here before any picker composes. Only pack keys
     * belong in this list (known, non-MODERN — [ALL] filters
     * defensively anyway). Empty on a device with no packs —
     * and in every JVM unit test, which is why the roster there
     * stays Amy-only.
     */
    @Volatile
    var installedPackKeys: List<String> = emptyList()

    /** Selection cycle order on the phone page.
     *
     *  v1.1.0: the build ships Amy's video pack only — she is
     *  the ONLY selectable dancer. The other keys stay defined
     *  (and in [LABELS]) so stored picks and queue entries from
     *  the six-dancer era still resolve a name, but they are no
     *  longer valid selections: [isValid] rejects them and every
     *  consumer falls back to Amy.
     *
     *  v1.1.7: computed — Amy first, then the keys of the
     *  dancer packs actually installed on this device
     *  ([installedPackKeys]), filtered to known non-MODERN
     *  keys, distinct, in canonical stage order (the order
     *  the keys appear in [LABELS]). */
    val ALL: List<String>
        get() = listOf(MODERN) + LABELS.keys.filter {
            it != MODERN && it in installedPackKeys
        }

    val LABELS = mapOf(
        MODERN to "Amy",
        ANCIENT to "秀颖",
        SUMO to "姿三四郎",
        ANCIENT_GIRL to "汉娜",
        BABY to "哪吒",
        ROBOT to "瓦力",
    )

    /**
     * English stage names (v1.0.13), the shared mapping behind the
     * phone page's English picker cards: William can't read the
     * Chinese names, so in English mode the cards read Amy /
     * Xiuying / Sanshiro / Hannah / Nezha / WALL-E. The phone
     * page is static HTML and carries the same six names inline;
     * tests pin both sides to this table.
     */
    val LABELS_EN = mapOf(
        MODERN to "Amy",
        ANCIENT to "Xiuying",
        SUMO to "Sanshiro",
        ANCIENT_GIRL to "Hannah",
        BABY to "Nezha",
        ROBOT to "WALL-E",
    )

    /** TV-ordered songs and unknown orderers get Amy （Amy）. */
    const val DEFAULT = MODERN

    /** Selectable right now (v1.1.0: Amy only) — pickers,
     *  stored selections and the order endpoints validate
     *  against this. */
    fun isValid(key: String): Boolean = key in ALL

    /** Has a name record — every key [LABELS] knows,
     *  including the five unshipped dancers. Name resolution
     *  (display names, stored renames) validates against
     *  THIS, so a legacy pick or rename still shows its own
     *  dancer's name even though she can no longer be
     *  picked. */
    fun isKnown(key: String?): Boolean = key != null && key in LABELS

    fun label(key: String?): String = LABELS[key] ?: LABELS.getValue(DEFAULT)

    fun labelEn(key: String?): String = LABELS_EN[key] ?: LABELS_EN.getValue(DEFAULT)
}

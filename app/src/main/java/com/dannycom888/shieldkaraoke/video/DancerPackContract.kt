package com.dannycom888.shieldkaraoke.video

import com.dannycom888.shieldkaraoke.state.DancerKeys

/**
 * The dancer-pack contract (v1.1.7): how a separately installed
 * dancer pack app announces itself to MySing.
 *
 * A pack is its own application whose package name starts with
 * [PACKAGE_PREFIX]. It declares an activity answering [ACTION]
 * and carries its dancer's key as application meta-data under
 * [META_DANCER_KEY]. MySing discovers packs at startup (see
 * [DancerPackDiscovery]), verifies the pack is signed with the
 * SAME certificate as MySing itself (packs are side-loaded
 * companions, never store downloads — an unrelated app must not
 * be able to inject a dancer), and reads the pack's video
 * catalogue and picker portrait out of the pack's own assets
 * through a package context.
 *
 * Pure constants and predicates — unit-tested directly.
 */
object DancerPackContract {

    /** The intent action a pack's marker activity answers. The
     *  main app's manifest <queries> declares exactly this
     *  action, which is what makes packs visible to the query
     *  on Android 11+. */
    const val ACTION = "com.dannycom888.shieldkaraoke.action.DANCER_PACK"

    /** Application meta-data key carrying the pack's dancer key
     *  (a [DancerKeys] key, e.g. "ancient"). */
    const val META_DANCER_KEY = "com.dannycom888.shieldkaraoke.pack.DANCER_KEY"

    /** Every pack package name starts with this prefix. */
    const val PACKAGE_PREFIX = "com.dannycom888.shieldkaraoke.pack."

    /**
     * Whether [key] may arrive via a pack: a KNOWN dancer key
     * that is not Amy herself. Amy is built in — a "pack" for
     * her would be a spoof, and an unknown key has no stage
     * name, no join law and no picker slot.
     */
    fun isPackKey(key: String?): Boolean =
        key != null && key != DancerKeys.MODERN && DancerKeys.isKnown(key)

    /**
     * Whether two signing-certificate digest sets belong to
     * the same signer: ANY pair of digests byte-equal. (A set
     * can carry a rotation history; one shared certificate in
     * the chain is the same signer.)
     */
    fun sameSigner(a: Collection<ByteArray>, b: Collection<ByteArray>): Boolean =
        a.any { x -> b.any { y -> x.contentEquals(y) } }

    /**
     * [keys] in canonical stage order — the order the keys
     * appear in [DancerKeys.LABELS]. Unknown keys drop out;
     * duplicates collapse (LABELS keys are distinct).
     */
    fun stageOrder(keys: Collection<String>): List<String> =
        DancerKeys.LABELS.keys.filter { it in keys }
}

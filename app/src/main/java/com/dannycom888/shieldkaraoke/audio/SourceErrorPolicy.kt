package com.dannycom888.shieldkaraoke.audio

/**
 * Classifies a playback error as a source (IO) error or
 * anything else, kept pure so it can be unit tested on the
 * JVM: the caller passes the Media3 error-code name (for
 * example `ERROR_CODE_IO_FILE_NOT_FOUND`) and gets back
 * whether the failure came from reading the media source.
 *
 * Why this matters (v1.1.16): the audio fallback ladder
 * ([FallbackStateMachine]) heals renderer/sink faults by
 * rebuilding the player one rung plainer and retrying. A
 * source error — the external drive was unplugged, the SAF
 * tree root was lost, the file vanished mid-song — cannot
 * be healed by any rebuild: every rung re-opens the same
 * missing file and dies the same way. Letting source errors
 * step the ladder down would burn the CUSTOM → PLAIN_RETRY
 * → BARE rungs on a fault they cannot fix, latch the sticky
 * floor at BARE for the rest of the run, and stall the
 * queue retrying a song whose bytes are simply not there.
 * Source errors must instead skip the ladder entirely: the
 * song fails fast, the ladder stays where it was, and the
 * next song (or the same song once the drive is back) gets
 * the build it would have had anyway.
 *
 * The test is deliberately a prefix match on the Media3
 * naming convention: every IO-family code starts with
 * `ERROR_CODE_IO_` (`ERROR_CODE_IO_UNSPECIFIED`,
 * `ERROR_CODE_IO_FILE_NOT_FOUND`,
 * `ERROR_CODE_IO_NETWORK_CONNECTION_FAILED`, …), and no
 * decoder/renderer/runtime code does. An empty or unknown
 * name is OTHER — when in doubt, let the ladder try; it
 * exists for exactly the faults this policy does not claim.
 */
object SourceErrorPolicy {

    enum class Kind { SOURCE, OTHER }

    /** [Kind.SOURCE] iff [errorCodeName] is in Media3's
     *  `ERROR_CODE_IO_*` family. */
    fun classify(errorCodeName: String): Kind =
        if (errorCodeName.startsWith(IO_PREFIX)) Kind.SOURCE else Kind.OTHER

    /** Convenience for call sites that only need the
     *  yes/no: "is this a source error the ladder must not
     *  try to heal?" */
    fun isSourceError(errorCodeName: String): Boolean =
        classify(errorCodeName) == Kind.SOURCE

    private const val IO_PREFIX = "ERROR_CODE_IO_"
}

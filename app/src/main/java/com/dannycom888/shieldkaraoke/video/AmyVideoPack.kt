package com.dannycom888.shieldkaraoke.video

import android.content.res.AssetManager
import org.json.JSONObject
import kotlin.math.abs

/**
 * One packed Amy video clip (v1.0.70 pilot): a green-screen
 * H.264 master in the app assets plus the accent list the
 * packaging pipeline measured off it. v1.1.0: the pack is the
 * redo-v2 set (see tools/pack_dancer_video.py) — 22 dance
 * clips plus the invite / celebrate / idle specials, all
 * under [ASSET_DIR]; the two five-figure group clips ship
 * alongside by fixed path ([GROUP_INVITE_ASSET] /
 * [GROUP_CLAP_ASSET]) and are NOT catalogue entries (the
 * group stage plays them whole, never beat-sliced).
 */
data class AmyClip(
    /** Clip name, also its file stem ("fast-01", "invite"). */
    val name: String,
    /** "fast" | "slow" | "special" (the pack's own grouping). */
    val group: String,
    /** Asset path of the MP4 ("amy_video/fast-01.mp4"). */
    val assetPath: String,
    /** Clip length in seconds. */
    val durationS: Double,
    /** Movement accents in seconds, ascending. */
    val accentsS: List<Double>,
    /** The tempo the accent spacing implies (0 when the
     *  pipeline could not measure one — the specials). */
    val impliedBpm: Double,
    /** The clip's measured figure height, as a fraction of
     *  the frame (v1.0.72: packaging-approach trend median,
     *  written by tools/measure_figure_scales.py; 0 when the
     *  packaged JSON predates the field). */
    val figureHeight: Double = 0.0,
    /** Playback scale factor that lands this clip's figure
     *  on the pack's common on-stage height (v1.0.72):
     *  figureHeight × figureScale is the same anchor for
     *  every clip, so chaining no longer changes Amy's size
     *  mid-song. 1.0 when the packaged JSON predates it. */
    val figureScale: Double = 1.0,
    /** The clip's foot baseline, as a texture v fraction
     *  measured UP from the frame's bottom edge (v1.0.73,
     *  tools/measure_feet.py): the wide-shot framing keeps
     *  a green margin below the boots — 0.035..0.120 across
     *  the pack — so the stage anchors the GL sampling on
     *  this row: the feet land exactly on the stage
     *  baseline and the reflection mirrors from the same
     *  row, closing the gap that made her float. The pack
     *  median when the packaged JSON predates the field. */
    val feetV: Double = AmyVideoSizing.DEFAULT_FEET_V,
)

/**
 * The Amy video pack catalogue: parsing the packaged accent
 * JSONs and choosing which clip dances next. Pure logic —
 * the asset reading itself lives with the stage glue.
 */
object AmyVideoPack {

    /** Asset directory the pack ships in (v1.1.0: the
     *  redo-v2 pack; the v1.0.70–v1.0.90 "amy_video" pack is
     *  removed from the app). */
    const val ASSET_DIR = "dancer_video"

    const val GROUP_FAST = "fast"
    const val GROUP_SLOW = "slow"
    const val GROUP_SPECIAL = "special"

    const val SPECIAL_INVITE = "invite"
    const val SPECIAL_CLAP = "clap"
    const val SPECIAL_IDLE = "idle"
    const val SPECIAL_COMBO = "combo"

    /** v1.1.0: Amy's celebrate special (catalogued for the
     *  pack's completeness; the applause scenes themselves
     *  are the group clips below). */
    const val SPECIAL_CELEBRATE = "celebrate"

    /** The five-figure group invite clip (v1.1.0): played
     *  whole by the group stage during the handover
     *  ceremony. Landscape 1216×640, green repainted to the
     *  pack standard by the packaging pipeline. */
    const val GROUP_INVITE_ASSET = "$ASSET_DIR/group-invite.mp4"

    /** The five-figure group clap clip (v1.1.0): the outro
     *  applause and the no-next-song send-off. */
    const val GROUP_CLAP_ASSET = "$ASSET_DIR/group-clap.mp4"

    /**
     * Clips that stay in the pack but are never chosen for
     * the dance rotation. v1.0.79 excluded fast-03 and
     * fast-07 under the user's ruling after the punch audit
     * (the OLD clips' fist-thrust choreography). Those
     * clips were re-shot punch-free in pack2 (fast-03
     * shoulder-groove, fast-07 marching-groove, shipped in
     * v1.0.80), and on 2026-11-24 the user ruled
     * 「解除剔除，两条新舞进轮换」 — the exclusion is
     * lifted and all 20 dance clips rotate. The mechanism
     * stays (applied in [dancePool], the one place pools
     * are computed) with an empty set.
     */
    val EXCLUDED_FROM_ROTATION: Set<String> = emptySet()

    /**
     * Whether a dance clip may serve a song at [songBpm]
     * (v1.0.79, the user's ruling replacing the hard
     * fast/slow pool split at 100 BPM): the speed the
     * scheduler would have to play the clip at — the song
     * tempo over the clip's own implied tempo, the same
     * ratio [pickNext] has always filtered on — must sit
     * inside the scheduler's own guard band
     * ([BeatSliceScheduler.MIN_SPEED]..[BeatSliceScheduler.MAX_SPEED]).
     * Group labels no longer gate anything: a slow-group
     * clip whose accents genuinely pace fast may speed into
     * fast service, a fast-group clip may slow into slow
     * service, and only out-of-ratio clips sit out. A clip
     * with no measured tempo (impliedBpm 0) never qualifies
     * on ratio — it can still dance through the empty-pool
     * widening in [dancePool].
     */
    fun tempoEligible(clip: AmyClip, songBpm: Double): Boolean {
        if (clip.impliedBpm <= 0.0 || songBpm <= 0.0) return false
        val speed = songBpm / clip.impliedBpm
        return speed >= BeatSliceScheduler.MIN_SPEED &&
            speed <= BeatSliceScheduler.MAX_SPEED
    }

    /**
     * Parse one packaged accent JSON (the exact shape
     * pack_pipeline.py writes: clip / group / duration_s /
     * accents / implied_bpm). Throws on malformed input —
     * the loader treats a bad file as a missing clip.
     */
    fun parseAccentsJson(text: String): AmyClip {
        val json = JSONObject(text)
        val name = json.getString("clip")
        val accentsJson = json.getJSONArray("accents")
        val accents = (0 until accentsJson.length())
            .map { accentsJson.getDouble(it) }
            .sorted()
        return AmyClip(
            name = name,
            group = json.optString("group", GROUP_SPECIAL),
            assetPath = "$ASSET_DIR/$name.mp4",
            durationS = json.getDouble("duration_s"),
            accentsS = accents,
            impliedBpm = json.optDouble("implied_bpm", 0.0),
            figureHeight = json.optDouble("figure_height", 0.0),
            figureScale = json.optDouble("figure_scale", 1.0),
            feetV = json.optDouble("feet_v", AmyVideoSizing.DEFAULT_FEET_V),
        )
    }

    /**
     * Read a pack catalogue from [assets]: every
     * `*.accents.json` under [ASSET_DIR] becomes one
     * [AmyClip]. A malformed file is skipped (a missing
     * clip), never fatal — the caller treats an empty
     * catalogue as "video unavailable". The assets may be
     * the app's own (Amy's built-in pack) or a dancer pack's,
     * reached through its package context (v1.1.7): the
     * catalogue shape is the contract both sides share.
     */
    fun loadCatalogue(assets: AssetManager): List<AmyClip> {
        val files = try {
            assets.list(ASSET_DIR)?.toList() ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
        return files.filter { it.endsWith(".accents.json") }.mapNotNull { file ->
            try {
                val text = assets.open("$ASSET_DIR/$file")
                    .bufferedReader().use { it.readText() }
                parseAccentsJson(text)
            } catch (e: Exception) {
                null
            }
        }
    }

    /** The special clip called [name] ("invite", "clap",
     *  "idle", "combo"), or null when the pack lacks it. */
    fun special(clips: List<AmyClip>, name: String): AmyClip? =
        clips.firstOrNull { it.group == GROUP_SPECIAL && it.name == name }

    /**
     * The dance pool for a song at [songBpm]: every dance
     * clip — both groups, minus [EXCLUDED_FROM_ROTATION] —
     * whose beat-match speed at this tempo sits inside the
     * scheduler's guard band (see [tempoEligible]). Falls
     * back to every non-excluded dance clip when nothing
     * qualifies (a damaged pack, or a tempo outside every
     * clip's reach, still dances rather than not dancing).
     */
    fun dancePool(clips: List<AmyClip>, songBpm: Double): List<AmyClip> {
        val dance = clips.filter {
            (it.group == GROUP_FAST || it.group == GROUP_SLOW) &&
                it.name !in EXCLUDED_FROM_ROTATION
        }
        val eligible = dance.filter { tempoEligible(it, songBpm) }
        if (eligible.isNotEmpty()) return eligible
        return dance
    }

    /**
     * Whether the pool implied by [measuredBpm] differs
     * from the pool a song is already dancing (v1.0.76).
     * The pool is picked at song start with the tempo known
     * at that instant — for an uncached song that is the
     * 96 BPM default, whose eligible set is the mid-tempo
     * mix around 96, not the set a fast or slow song ends
     * up needing — so when the background measurement lands
     * mid-song the caller rebuilds the walk if (and only
     * if) this says the measured tempo's eligible set is a
     * different set. The comparison is by clip names; a
     * widened (empty-eligibility) pool equals itself, so a
     * tempo that qualifies nothing new never rebuilds.
     */
    fun poolNeedsRebuild(
        clips: List<AmyClip>,
        inUsePool: List<AmyClip>,
        measuredBpm: Double,
    ): Boolean =
        dancePool(clips, measuredBpm).map { it.name } != inUsePool.map { it.name }

    /**
     * The first clip of the rebuilt rotation when a
     * measured tempo swaps the pool mid-song (v1.0.79).
     *
     * Mid-dance, the handoff is the outgoing walk's next
     * clip: that clip is already loaded on the preload
     * player and plays at the next pass boundary whatever
     * the rotation says, so leading the new rotation with
     * it keeps the walk's bookkeeping aligned with what
     * the driver is about to do (see [DanceRotation]).
     *
     * But when the measurement lands while the song is
     * still in its intro — the dance has not entered, and
     * nothing from the old walk has been loaded anywhere
     * (the common case: intros run tens of seconds, the
     * measurement needs only seconds) — leading with that
     * clip guarantees the song's first dance pass comes
     * from the OLD pool for no benefit at all. The
     * rotation then starts from a fresh pick in the new
     * pool instead: exactly the pick startSong would have
     * made had the tempo been known at song start. Falls
     * back to the handoff when the new pool offers no pick
     * (an empty pool — the caller treats a null result as
     * "no rebuild" only when the handoff is missing too).
     */
    fun rebuildFirstClip(
        newPool: List<AmyClip>,
        oldWalk: DanceRotation?,
        introShowing: Boolean,
        measuredBpm: Double,
        lastClipName: String?,
        rotation: Int,
    ): AmyClip? {
        if (introShowing) {
            pickNext(newPool, measuredBpm, lastClipName, rotation)?.let { return it }
        }
        return oldWalk?.peekNext() ?: oldWalk?.current()
    }

    /**
     * Pick the next clip from [pool] for a song at [songBpm]:
     * the pool ordered by how close each clip's implied tempo
     * sits to the song's, walked by [rotation] (the caller
     * advances it once per song, so consecutive songs rotate
     * through the best-fitting clips instead of always taking
     * the single closest one) — and never the clip that just
     * played when the pool offers any other.
     */
    fun pickNext(
        pool: List<AmyClip>,
        songBpm: Double,
        lastClipName: String?,
        rotation: Int,
    ): AmyClip? {
        if (pool.isEmpty()) return null
        val byFit = pool.sortedBy { abs(it.impliedBpm - songBpm) }
        var index = ((rotation % byFit.size) + byFit.size) % byFit.size
        if (byFit[index].name == lastClipName && byFit.size > 1) {
            index = (index + 1) % byFit.size
        }
        return byFit[index]
    }

    /**
     * The next clip when CHAINING inside a song (v1.0.71):
     * the clips are building blocks, not loops — at each
     * pass boundary the dance moves on to the next clip of
     * the same tempo pool, walked in pool order from
     * [currentName] and wrapping at the end, so a long song
     * cycles the whole group. Never the current clip itself
     * when the pool offers any other. Null when the pool has
     * fewer than two clips (nothing to chain to) or the
     * current clip is not in the pool — the caller then
     * simply loops the current clip, as the pilot did.
     *
     * v1.0.73: the dance driver no longer walks with this —
     * it rotates with [DanceRotation] (shuffle-with-
     * exhaustion). chainNext stays as the stateless fallback
     * for a driver that has no rotation to consult.
     */
    fun chainNext(pool: List<AmyClip>, currentName: String): AmyClip? {
        if (pool.size < 2) return null
        val index = pool.indexOfFirst { it.name == currentName }
        if (index < 0) return null
        return pool[(index + 1) % pool.size]
    }
}

/**
 * One song's dance rotation (v1.0.73): shuffle-with-
 * exhaustion over the song's tempo pool — EVERY clip of
 * the group dances before any clip repeats (the user's
 * ruling: the group's ten clips are enough for one song;
 * what read as repetition was the walk, not the pool).
 *
 * The rotation is created in startSong and held in
 * MainActivity state, NOT inside the video figure: the
 * figure's own remembered state re-keys and dies with
 * composition, and a walk that restarts from the song's
 * pick every time the stage recomposes is a walk that
 * keeps serving the same first clips. Held here, the
 * walk survives the figure entirely — if the figure is
 * disposed and rebuilt mid-song it re-reads [current]
 * and continues where the song left off.
 *
 * The song's pick plays first (startSong chose it for
 * tempo fit); the rest of the cycle is shuffled. (v1.0.76:
 * a mid-song pool rebuild anchors the replacement rotation
 * on the outgoing walk's [peekNext] instead — the clip
 * already loaded for the next pass boundary — so that clip
 * still "plays first" for the new rotation and everything
 * after it comes from the new pool.) When a
 * cycle is exhausted the next one is pre-shuffled so
 * [peekNext] is always defined, and its head is guarded
 * against the outgoing cycle's tail (see [shuffledCycle]):
 * no clip ever plays twice in a row — and, since v1.1.0,
 * no clip reappears within the next three plays either
 * (the user's "no repeat of the last 3" rule), wherever
 * the pool is big enough to allow it. [shuffle] is
 * injectable for tests.
 */
class DanceRotation(
    private val pool: List<AmyClip>,
    first: AmyClip,
    private val shuffle: (List<AmyClip>) -> List<AmyClip> = { it.shuffled() },
) {
    private var order: List<AmyClip>
    private var nextOrder: List<AmyClip>
    private var index: Int = 0

    init {
        val rest = pool.filter { it.name != first.name }
        order = listOf(first) + shuffle(rest)
        nextOrder = shuffledCycle(tail = order)
    }

    /**
     * A fresh shuffled cycle guarded against [tail] (the
     * outgoing cycle, in play order): its first clip is
     * never any of the tail's last three clips, its second
     * is never either of the tail's last two or the new
     * first, and its third is never the tail's last clip —
     * so across the seam no clip reappears within three
     * plays of its previous outing (v1.1.0's last-3 rule).
     * Pools of three or fewer cannot satisfy the full rule
     * (pigeonhole); there only the immediate repeat is
     * rotated away, as before.
     */
    private fun shuffledCycle(tail: List<AmyClip>): List<AmyClip> {
        if (pool.size <= 1) return pool
        val candidate = shuffle(pool).toMutableList()
        if (pool.size <= 3) {
            if (candidate.first().name != tail.last().name) return candidate
            return candidate.drop(1) + candidate.first()
        }
        val bannedFirst = tail.takeLast(3).map { it.name }.toSet()
        var guard = 0
        while (candidate.first().name in bannedFirst && guard++ < candidate.size) {
            candidate.add(candidate.removeAt(0))
        }
        val bannedSecond =
            (tail.takeLast(2).map { it.name } + candidate.first().name).toSet()
        if (candidate[1].name in bannedSecond) {
            val idx = candidate.indices.firstOrNull {
                it > 1 && candidate[it].name !in bannedSecond
            }
            if (idx != null) {
                val tmp = candidate[1]
                candidate[1] = candidate[idx]
                candidate[idx] = tmp
            }
        }
        // Third play of the new cycle: the three plays
        // before it are the tail's last clip and the new
        // first two — distinctness covers the new two, so
        // only the tail's last clip needs rotating away
        // (any later slot is a valid home for it: by then
        // it is four or more plays back).
        if (candidate[2].name == tail.last().name && candidate.size > 3) {
            val tmp = candidate[2]
            candidate[2] = candidate[3]
            candidate[3] = tmp
        }
        return candidate
    }

    /** The clip dancing now. */
    fun current(): AmyClip = order[index]

    /**
     * The clip that dances after [current] — what
     * [advance] will land on. The driver preloads exactly
     * this clip, so the pass boundary is a swap to a
     * ready player, never a guess. Null when the pool has
     * fewer than two clips (nothing to rotate to — the
     * driver loops the current clip, as the pilot did).
     */
    fun peekNext(): AmyClip? = when {
        pool.size < 2 -> null
        index + 1 < order.size -> order[index + 1]
        else -> nextOrder.first()
    }

    /**
     * Move the walk to [peekNext]'s clip and return it.
     * With a one-clip pool this is a no-op returning the
     * same clip.
     */
    fun advance(): AmyClip {
        if (pool.size < 2) return current()
        if (index + 1 < order.size) {
            index++
        } else {
            order = nextOrder
            index = 0
            nextOrder = shuffledCycle(tail = order)
        }
        return current()
    }
}

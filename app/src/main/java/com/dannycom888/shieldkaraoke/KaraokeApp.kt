package com.dannycom888.shieldkaraoke

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.dannycom888.shieldkaraoke.server.DancerAnims
import com.dannycom888.shieldkaraoke.server.DancerImages
import com.dannycom888.shieldkaraoke.server.KaraokeHttpServer
import com.dannycom888.shieldkaraoke.state.DancerKeys
import com.dannycom888.shieldkaraoke.state.KaraokeState
import com.dannycom888.shieldkaraoke.state.Prefs
import com.dannycom888.shieldkaraoke.ui.DanceMotion
import com.dannycom888.shieldkaraoke.ui.Dancer
import com.dannycom888.shieldkaraoke.ui.Dancers
import com.dannycom888.shieldkaraoke.video.DancerPackDiscovery
import com.dannycom888.shieldkaraoke.video.InstalledDancerPack
import java.io.ByteArrayOutputStream

/**
 * MySing — 本地 KTV 点歌播放器。
 * 本软件由 Muse 协助制作。
 */
class KaraokeApp : Application() {

    lateinit var state: KaraokeState
        private set
    lateinit var prefs: Prefs
        private set

    private var server: KaraokeHttpServer? = null

    /** Dancer packs installed on this device (v1.1.7),
     *  discovered once in [onCreate] before anything can
     *  compose a picker or start a song. Empty when no pack
     *  is installed — the app then behaves exactly as the
     *  Amy-only build did. */
    var installedPacks: List<InstalledDancerPack> = emptyList()
        private set

    /** The installed pack for [key], or null (built-ins and
     *  unknown keys have no pack). */
    fun packFor(key: String?): InstalledDancerPack? =
        installedPacks.firstOrNull { it.dancerKey == key }

    /** Phone-ordering service status, mirrored from the HTTP
     *  server's status listener into Compose state so the home
     *  screen can say out loud when phone ordering is down
     *  (v1.0.8: a bind failure must never be a silent death). */
    var serverAlive by mutableStateOf(false)
        private set
    var serverError: String? by mutableStateOf(null)
        private set

    override fun onCreate() {
        super.onCreate()
        state = KaraokeState()
        prefs = Prefs(this)
        // v1.1.7: dancer-pack discovery runs ONCE, here,
        // before the server starts and before any UI can
        // compose: it publishes the installed pack keys into
        // the DancerKeys registry and the packs' Dancer
        // records into the Dancers list, so every picker,
        // validator and stage path sees the same roster for
        // the whole session. A discovery failure is simply
        // "no packs" — never a crash at startup.
        installedPacks = try {
            DancerPackDiscovery.discover(this)
        } catch (e: Exception) {
            emptyList()
        }
        DancerKeys.installedPackKeys = installedPacks.map { it.dancerKey }
        Dancers.packDancers = installedPacks.map { pack ->
            Dancer(
                key = pack.dancerKey,
                label = DancerKeys.label(pack.dancerKey),
                resId = 0,
                inviteResId = 0,
                frames = emptyList(),
                profile = DanceMotion.Profile.MODERN,
                inviteFrames = emptyList(),
                bowFrames = emptyList(),
                clapOpenResId = 0,
                clapClosedResId = 0,
            )
        }
        server = KaraokeHttpServer(
            state = state,
            port = KaraokeHttpServer.DEFAULT_PORT,
            favoritesProvider = { prefs.favorites() },
            recentsProvider = { prefs.recents() },
            favoriteToggle = { id, fav -> prefs.setFavorite(id, fav) },
            dancerSelectionsProvider = { prefs.dancerSelections() },
            dancerSetter = { name, key ->
                // v1.0.52: a pick change only updates the stored
                // last-used pick (the pickers preselect it). Songs
                // already queued or playing keep the dancer frozen
                // into their queue entry, so there is deliberately
                // NO state.bump() here anymore — the old live swap
                // of the on-stage dancer is gone.
                prefs.setDancer(name, key)
            },
            dancerImageProvider = { key -> dancerImage(key) },
            dancerAnimProvider = { key -> dancerAnim(key) },
            // v1.0.21: the phone page labels its dancer cards with
            // the host's renames; read fresh from prefs per page
            // load, so a rename shows on the next scan/refresh.
            dancerNamesProvider = { prefs.customDancerNames() },
            // v1.1.7: the phone page builds its dancer cards
            // from the live roster (Amy + installed packs).
            dancerKeysProvider = { DancerKeys.ALL },
        ).also { srv ->
            srv.statusListener = { alive, error ->
                serverAlive = alive
                serverError = error
            }
            srv.start()
        }
    }

    /** Portrait bytes for the phone page's dancer picker, decoded
     *  and downscaled ONCE per dancer, then cached — the HTTP
     *  server never re-decodes per request. */
    private val dancerImageCache = mutableMapOf<String, ByteArray?>()

    private fun dancerImage(key: String): ByteArray? {
        synchronized(dancerImageCache) {
            if (dancerImageCache.containsKey(key)) return dancerImageCache[key]
            val bytes = try {
                val dancer = Dancers.ALL.firstOrNull { it.key == key }
                // v1.1.7: a pack dancer has no drawable here
                // (resId 0) — its portrait is the pack's own
                // picker.png, decoded by packPortrait.
                val bmp = when {
                    dancer == null -> null
                    dancer.resId != 0 ->
                        BitmapFactory.decodeResource(resources, dancer.resId)
                    else -> packPortrait(key)
                }
                if (bmp == null) {
                    null
                } else {
                    val scaled = if (bmp.height > DancerImages.SERVED_HEIGHT_PX) {
                        val w = (bmp.width.toFloat() * DancerImages.SERVED_HEIGHT_PX / bmp.height)
                            .toInt().coerceAtLeast(1)
                        Bitmap.createScaledBitmap(bmp, w, DancerImages.SERVED_HEIGHT_PX, true)
                    } else {
                        bmp
                    }
                    val baos = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.PNG, 100, baos)
                    baos.toByteArray()
                }
            } catch (e: Exception) {
                null
            }
            dancerImageCache[key] = bytes
            return bytes
        }
    }

    /** Animated picker-card bytes for the phone page (v1.0.11):
     *  the generated WebP loops bundled in assets, read ONCE per
     *  dancer and cached, same pattern as the portraits above. */
    private val dancerAnimCache = mutableMapOf<String, ByteArray?>()

    private fun dancerAnim(key: String): ByteArray? {
        synchronized(dancerAnimCache) {
            if (dancerAnimCache.containsKey(key)) return dancerAnimCache[key]
            val bytes = try {
                assets.open(DancerAnims.assetPathFor(key)).use { it.readBytes() }
            } catch (e: Exception) {
                null
            }
            dancerAnimCache[key] = bytes
            return bytes
        }
    }

    /** Decoded pack portraits (v1.1.7), one per dancer key. */
    private val packPortraitCache = mutableMapOf<String, Bitmap?>()

    /**
     * The picker portrait of the pack dancer [key] — the
     * pack's own `picker.png`, decoded once and cached. Null
     * for built-in dancers, unknown keys and packs that ship
     * no portrait; the TV pickers then simply draw no image
     * for the card.
     */
    fun packPortrait(key: String): Bitmap? {
        synchronized(packPortraitCache) {
            if (packPortraitCache.containsKey(key)) return packPortraitCache[key]
            val bmp = try {
                packFor(key)?.portraitPng?.let { bytes ->
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }
            } catch (e: Exception) {
                null
            }
            packPortraitCache[key] = bmp
            return bmp
        }
    }

    fun localServerPort(): Int = server?.port ?: KaraokeHttpServer.DEFAULT_PORT
}

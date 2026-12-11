package com.dannycom888.shieldkaraoke.video

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

/**
 * One installed dancer pack (v1.1.7): everything the main app
 * needs from it, gathered once at startup. [packContext] is
 * the pack's own package context — the video stage builds its
 * players with it so ExoPlayer's `asset:///` URIs resolve
 * against the PACK's assets, not MySing's. [catalogue] is the
 * pack's parsed video catalogue (never empty — a pack whose
 * catalogue does not parse is not a pack). [portraitPng] is
 * the pack's picker portrait (`picker.png` at its assets
 * root), raw bytes or null when the pack ships none.
 */
data class InstalledDancerPack(
    val dancerKey: String,
    val packageName: String,
    val packContext: Context,
    val catalogue: List<AmyClip>,
    val portraitPng: ByteArray?,
)

/**
 * Startup discovery of dancer packs (v1.1.7), per
 * [DancerPackContract]: query who answers the pack action,
 * read each candidate's declared dancer key, verify the pack
 * is signed with MySing's own certificate, then load its
 * catalogue from its own assets. Every per-package failure —
 * a bad key, a foreign signer, an unreadable catalogue — is
 * skip-and-continue: a broken or hostile pack must never
 * crash or wedge the host, it simply does not exist.
 */
object DancerPackDiscovery {

    fun discover(context: Context): List<InstalledDancerPack> {
        val pm = context.packageManager
        val ownCerts = signingCertDigests(pm, context.packageName) ?: return emptyList()
        val activities = try {
            pm.queryIntentActivities(Intent(DancerPackContract.ACTION), 0)
        } catch (e: Exception) {
            emptyList()
        }
        val packageNames = activities
            .mapNotNull { it.activityInfo?.packageName }
            .distinct()
            .filter { it != context.packageName }
        val packs = mutableListOf<InstalledDancerPack>()
        for (pkg in packageNames) {
            try {
                val appInfo = pm.getApplicationInfo(pkg, PackageManager.GET_META_DATA)
                val key = appInfo.metaData?.getString(DancerPackContract.META_DANCER_KEY)
                if (!DancerPackContract.isPackKey(key)) continue
                val certs = signingCertDigests(pm, pkg) ?: continue
                if (!DancerPackContract.sameSigner(ownCerts, certs)) continue
                val packContext = context.createPackageContext(pkg, 0)
                val catalogue = AmyVideoPack.loadCatalogue(packContext.assets)
                if (catalogue.isEmpty()) continue
                val portrait = try {
                    packContext.assets.open("picker.png").use { it.readBytes() }
                } catch (e: Exception) {
                    null
                }
                packs += InstalledDancerPack(
                    dancerKey = key!!,
                    packageName = pkg,
                    packContext = packContext,
                    catalogue = catalogue,
                    portraitPng = portrait,
                )
            } catch (e: Exception) {
                continue
            }
        }
        // One pack per dancer key (the first candidate wins),
        // returned in canonical stage order.
        val byKey = packs.groupBy { it.dancerKey }.mapValues { it.value.first() }
        return DancerPackContract.stageOrder(byKey.keys).mapNotNull { byKey[it] }
    }

    /**
     * SHA-256 digests of [pkg]'s signing certificates, or
     * null when they cannot be read. API 28+ reads the
     * signing info (the current signers when there are
     * several, the certificate history otherwise); below 28
     * the deprecated signatures array is the only source
     * (minSdk is 26).
     */
    private fun signingCertDigests(pm: PackageManager, pkg: String): List<ByteArray>? {
        return try {
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo ?: return null
                if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES).signatures
            } ?: return null
            signatures.map { signature ->
                MessageDigest.getInstance("SHA-256").digest(signature.toByteArray())
            }
        } catch (e: Exception) {
            null
        }
    }
}

package com.dannycom888.shieldkaraoke.library

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile

/**
 * Walks a user-picked folder (SAF tree — the way an external hard
 * disk is reached on Shield/Android TV) and lists every file that
 * sits inside one of the four category folders, wherever those
 * folders are under the picked root (root itself may be a category
 * folder, or contain them, or contain a "karaoke" folder that does).
 */
object SafLibrarySource {

    /** v1.1.16: is the picked tree's root reachable right
     *  now? When the external drive is unplugged, asleep or
     *  remounted under a new volume id, the persisted tree
     *  URI's root vanishes ("No root for <volumeId>") and
     *  every song URI under it dies with it. The rescan
     *  path checks this BEFORE trusting a scan: an
     *  unreachable root must never overwrite the catalogue
     *  or its cache with the empty result it produces. */
    fun rootReachable(context: Context, treeUri: Uri): Boolean = try {
        val root = DocumentFile.fromTreeUri(context, treeUri)
        root != null && root.exists() && root.canRead()
    } catch (e: Exception) {
        false
    }

    /** v1.1.16: can this song URI be opened right now?
     *  The pre-load IO check behind the source-error skip:
     *  opening the descriptor is the cheapest proof the
     *  drive still holds the file. */
    fun uriReadable(context: Context, uri: Uri): Boolean = try {
        context.contentResolver.openFileDescriptor(uri, "r")?.use { true } ?: false
    } catch (e: Exception) {
        false
    }

    fun listFiles(context: Context, treeUri: Uri): List<RawFile> {
        val root = DocumentFile.fromTreeUri(context, treeUri) ?: return emptyList()
        val out = mutableListOf<RawFile>()
        walk(root, inheritedCategory = null, depth = 0, out = out)
        return out
    }

    private fun walk(
        dir: DocumentFile,
        inheritedCategory: String?,
        depth: Int,
        out: MutableList<RawFile>,
    ) {
        if (depth > 4) return
        val ownCategory = Category.fromFolderName(dir.name ?: "")?.folderName ?: inheritedCategory
        val children = try { dir.listFiles() } catch (e: Exception) { return }
        for (child in children) {
            if (child.isDirectory) {
                walk(child, ownCategory, depth + 1, out)
            } else if (ownCategory != null) {
                val name = child.name ?: continue
                out += RawFile(folderName = ownCategory, fileName = name, ref = child.uri.toString())
            }
        }
    }
}

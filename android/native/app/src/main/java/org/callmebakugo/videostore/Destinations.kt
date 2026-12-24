package org.callmebakugo.videostore

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract

const val DEFAULT_DESTINATION = "Downloads/VideoStore"
data class Destination(val tree: String = "", val label: String = DEFAULT_DESTINATION)
fun destinationFor(context: Context, format: Int): Destination {
    val key = destinationKind(format)
    val settings = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    return Destination(settings.getString("${key}Tree", "").orEmpty(), settings.getString("${key}Name", DEFAULT_DESTINATION).orEmpty())
}
fun rememberDestination(context: Context, kind: String, uri: Uri, flags: Int) {
    require(kind in setOf("audio", "video"))
    check(flags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION != 0) { "The selected folder does not allow writing." }
    val grants = flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
    val root = DocumentsContract.buildDocumentUriUsingTree(uri, DocumentsContract.getTreeDocumentId(uri))
    val label = context.contentResolver.query(root, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use {
        if (it.moveToFirst()) it.getString(0) else null
    } ?: "Selected folder"
    synchronized(Jobs) {
        context.contentResolver.takePersistableUriPermission(uri, grants)
        context.getSharedPreferences("settings", Context.MODE_PRIVATE).edit()
            .putString("${kind}Tree", uri.toString()).putString("${kind}Name", label).apply()
        releaseUnusedTrees(context)
    }
}

fun resetDestination(context: Context, kind: String) = synchronized(Jobs) {
    context.getSharedPreferences("settings", Context.MODE_PRIVATE).edit()
        .remove("${kind}Tree").remove("${kind}Name").apply()
    releaseUnusedTrees(context)
}

fun retainedTrees(audio: String, video: String, jobs: List<Job>) =
    jobs.mapNotNullTo(mutableSetOf(audio, video)) { job ->
        // An expanded playlist is a summary. Its children own their own destinations.
        job.destination.takeUnless { job.expanded && job.uri.isEmpty() && job.canClearFromHistory() }
    }

// Call under the queue lock so a new grant cannot be swept before its setting is stored.
fun releaseUnusedTrees(context: Context) {
    val keep = retainedTrees(destinationFor(context, 4).tree, destinationFor(context, 0).tree, Jobs.snapshot())
    val resolver = context.contentResolver
    val grants = try { resolver.persistedUriPermissions } catch (_: SecurityException) { return }
    for (grant in grants) {
        if (!DocumentsContract.isTreeUri(grant.uri) || grant.uri.toString() in keep) continue
        var flags = 0
        if (grant.isReadPermission) flags = flags or Intent.FLAG_GRANT_READ_URI_PERMISSION
        if (grant.isWritePermission) flags = flags or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        try {
            resolver.releasePersistableUriPermission(grant.uri, flags)
        } catch (_: SecurityException) { /* The provider may already have revoked it. */ }
    }
}

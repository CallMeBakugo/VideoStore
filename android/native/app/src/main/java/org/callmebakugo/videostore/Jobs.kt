package org.callmebakugo.videostore

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.Base64
import java.util.UUID

data class Job(val id: String, val url: String, val format: Int, val status: String = "Queued", val progress: Int = 0, val uri: String = "", val pending: String = "", val title: String = "", val thumbnail: String = "", val speed: String = "", val eta: String = "", val details: String = "", val message: String = "", val destination: String = "", val destinationLabel: String = DEFAULT_DESTINATION,
    val playlist: Boolean = false, val playlistIndex: Int = 0, val parentId: String = "", val expanded: Boolean = false,
    val pendingName: String = "", val pendingComplete: Boolean = false, val urlDigest: String = "")
fun Job.canClearFromHistory() = status !in activeStatuses && pending.isEmpty() && pendingName.isEmpty()

fun urlDigest(url: String): String =
    Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256").digest(url.toByteArray()))

private val exceptionName = Regex("[A-Za-z_][A-Za-z0-9_]{0,127}")

// Applied to old queue rows and new metadata before display, publication, or persistence.
fun Job.forStorage(): Job {
    val finished = expanded || status == "Complete"
    return copy(
        url = if (finished) "" else url,
        urlDigest = if (finished && url.isNotEmpty()) urlDigest(url) else urlDigest,
        title = if (title.contains("://")) "" else title,
        details = if (finished || !exceptionName.matches(details)) "" else details,
        thumbnail = if (finished || status !in activeStatuses) "" else thumbnail
    )
}

object Jobs {
    val items = mutableStateListOf<Job>()
    private lateinit var file: AtomicFile
    private var loaded = false
    @Synchronized fun load(context: Context) {
        if (loaded) return
        file = AtomicFile(File(context.filesDir, "queue.json"))
        if (file.baseFile.exists()) {
            val array = JSONArray(file.openRead().bufferedReader().use { it.readText() })
            var migrated = false
            for (i in 0 until array.length()) {
                val j = array.getJSONObject(i)
                val job = Job(j.getString("id"), j.getString("url"), j.getInt("format").coerceIn(0, 4), j.getString("status"), j.optInt("progress"), j.optString("uri"), j.optString("pending"), j.optString("title"), j.optString("thumbnail"), details = j.optString("details"), message = j.optString("message"),
                    destination = j.optString("destination"), destinationLabel = j.optString("destinationLabel", DEFAULT_DESTINATION),
                    playlist = j.optBoolean("playlist"), playlistIndex = j.optInt("playlistIndex"), parentId = j.optString("parentId"), expanded = j.optBoolean("expanded"),
                    pendingName = j.optString("pendingName"), pendingComplete = j.optBoolean("pendingComplete"), urlDigest = j.optString("urlDigest"))
                val stored = job.copy(thumbnail = "").forStorage()
                if (stored != job) migrated = true
                items.add(stored)
            }
            if (migrated) {
                // Keep the sanitized queue usable even if storage is full. The next save retries.
                try { save() } catch (_: java.io.IOException) { }
            }
        }
        loaded = true
        // Upgrades may inherit unused grants even if the user never changes folders again.
        releaseUnusedTrees(context)
    }
    @Synchronized fun snapshot(): List<Job> = items.toList()
    @Synchronized fun addAll(urls: List<String>, format: Int, destination: Destination, playlist: Boolean): List<Job> {
        val jobs = urls.map { Job(UUID.randomUUID().toString(), it, format, destination = destination.tree, destinationLabel = destination.label, playlist = playlist) }
        items.addAll(jobs); save(); return jobs
    }
    /** Parent and all children commit together, so replay after process death cannot duplicate expansion. */
    @Synchronized fun expand(id: String, entries: List<PlaylistEntry>) {
        val index = items.indexOfFirst { it.id == id }
        if (index < 0 || items[index].expanded || items[index].status in setOf("Cancelled", "Cancelling")) return
        val parent = items[index]
        val children = playlistChildren(parent, entries)
        items[index] = parent.copy(status = "Added ${children.size} items to queue", expanded = true, speed = "", eta = "").forStorage()
        items.addAll(index + 1, children)
        save()
    }
    @Synchronized fun update(id: String, transform: (Job) -> Job) {
        val index = items.indexOfFirst { it.id == id }
        if (index >= 0) { items[index] = transform(items[index]).forStorage(); save() }
    }
    @Synchronized fun retry(id: String) = update(id) {
        it.copy(status = "Queued", speed = "", eta = "", details = "", message = "")
    }
    @Synchronized fun remove(id: String, context: Context) {
        val job = items.firstOrNull { it.id == id }
        check(job == null || (job.pending.isEmpty() && job.pendingName.isEmpty())) { "Restore folder access and retry the unfinished save before removing this entry." }
        items.removeAll { it.id == id }
        File(context.filesDir, "downloads/$id").deleteRecursively()
        save()
        releaseUnusedTrees(context)
    }
    fun clearHistory(context: Context) {
        val removed = synchronized(this) {
            val (history, keep) = items.partition { it.canClearFromHistory() }
            if (history.isEmpty()) return
            save(keep)
            items.removeAll(history.toSet())
            releaseUnusedTrees(context)
            history
        }
        for (job in removed) File(context.filesDir, "downloads/${job.id}").deleteRecursively()
    }
    private fun save(jobs: List<Job> = items) {
        val array = JSONArray()
        jobs.forEach { j -> array.put(JSONObject().put("id", j.id).put("url", j.url).put("urlDigest", j.urlDigest).put("format", j.format).put("status", j.status).put("progress", j.progress).put("uri", j.uri).put("pending", j.pending).put("title", j.title).put("details", j.details).put("message", j.message)
            .put("destination", j.destination).put("destinationLabel", j.destinationLabel).put("playlist", j.playlist).put("playlistIndex", j.playlistIndex)
            .put("parentId", j.parentId).put("expanded", j.expanded).put("pendingName", j.pendingName).put("pendingComplete", j.pendingComplete)) }
        val stream = file.startWrite()
        try { stream.write(array.toString().toByteArray()); file.finishWrite(stream) }
        catch (error: Throwable) { file.failWrite(stream); throw error }
    }
}
val formatLabels = listOf("Best video+audio", "Best ≤1080p", "Best ≤720p", "Audio only (mp3)", "Audio only (best)")
val formatSelectors = listOf("bv*+ba/b", "bv*[height<=1080]+ba/b[height<=1080]", "bv*[height<=720]+ba/b[height<=720]", "ba/b", "ba/b")

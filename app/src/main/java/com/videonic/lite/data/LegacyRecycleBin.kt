package com.videonic.lite.data

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

class LegacyRecycleBin(private val context: Context) {
    data class Entry(
        val id: String,
        val name: String,
        val size: Long,
        val duration: Long,
        val modified: Long,
        val relativePath: String,
        val originalPath: String,
        val mimeType: String,
        val file: File
    )

    private val root = File(context.filesDir, "recycle-bin").apply { mkdirs() }

    private fun metadataFile(id: String) = File(root, "$id.json")
    private fun mediaFile(id: String) = File(root, "$id.video")

    @Synchronized
    fun entries(): List<Entry> {
        return root.listFiles { file -> file.extension == "json" }.orEmpty().mapNotNull { metadata ->
            runCatching {
                val json = JSONObject(metadata.readText())
                val id = json.getString("id")
                val file = mediaFile(id)
                if (!file.isFile) return@runCatching null
                Entry(
                    id = id,
                    name = json.getString("name"),
                    size = json.getLong("size"),
                    duration = json.getLong("duration"),
                    modified = json.getLong("modified"),
                    relativePath = json.optString("relativePath"),
                    originalPath = json.optString("originalPath"),
                    mimeType = json.optString("mimeType", "video/mp4"),
                    file = file
                )
            }.getOrNull()
        }
    }

    @Synchronized
    fun stage(video: LocalVideo): Entry {
        val existing = entries().firstOrNull { it.id == video.id.toString() }
        if (existing != null) return existing

        val id = video.id.toString()
        val destination = mediaFile(id)
        val staging = File(root, "$id.video.part")
        try {
            val source = context.contentResolver.openInputStream(video.uri)
                ?: throw IOException("Unable to read ${video.title}")
            source.use { input -> staging.outputStream().buffered().use(input::copyTo) }
            if (video.size > 0L && staging.length() != video.size) {
                throw IOException("The copied video is incomplete")
            }
            if (staging.length() == 0L || !staging.renameTo(destination)) {
                throw IOException("Unable to store ${video.title} in Recycle Bin")
            }

            val entry = Entry(
                id = id,
                name = video.title,
                size = destination.length(),
                duration = video.duration,
                modified = video.modified,
                relativePath = video.relativePath,
                originalPath = video.legacyPath,
                mimeType = context.contentResolver.getType(video.uri) ?: "video/mp4",
                file = destination
            )
            metadataFile(id).writeText(JSONObject().apply {
                put("id", entry.id)
                put("name", entry.name)
                put("size", entry.size)
                put("duration", entry.duration)
                put("modified", entry.modified)
                put("relativePath", entry.relativePath)
                put("originalPath", entry.originalPath)
                put("mimeType", entry.mimeType)
            }.toString())
            return entry
        } catch (error: Exception) {
            staging.delete()
            destination.delete()
            metadataFile(id).delete()
            throw error
        }
    }

    @Synchronized
    fun restore(entry: Entry): Uri {
        if (Build.VERSION.SDK_INT <= 28) return restoreLegacy(entry)

        val name = entry.name.substringAfterLast('/').ifBlank { "Video.mp4" }
        val fallbackPath = "${Environment.DIRECTORY_MOVIES}/Videonic/"
        val originalPath = entry.relativePath.ifBlank { fallbackPath }
        val destination = try {
            restoreToMediaStore(entry, name, originalPath)
        } catch (originalError: Exception) {
            if (originalPath.trimEnd('/') == fallbackPath.trimEnd('/')) throw originalError
            try {
                restoreToMediaStore(entry, name, fallbackPath)
            } catch (fallbackError: Exception) {
                fallbackError.addSuppressed(originalError)
                throw fallbackError
            }
        }
        try {
            remove(entry)
        } catch (error: Exception) {
            runCatching { context.contentResolver.delete(destination, null, null) }
                .onFailure(error::addSuppressed)
            throw error
        }
        rememberRestoreTimestamp(destination, entry.modified)
        return destination
    }

    private fun restoreToMediaStore(entry: Entry, name: String, relativePath: String): Uri {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, entry.mimeType)
            if (entry.modified > 0L) {
                put(MediaStore.MediaColumns.DATE_MODIFIED, entry.modified)
            }
            if (Build.VERSION.SDK_INT >= 29) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }
        val destination = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException("Android could not create the restored video")
        try {
            val copiedBytes = resolver.openOutputStream(destination, "w")?.buffered()?.use { output ->
                entry.file.inputStream().buffered().use { input -> input.copyTo(output) }
            } ?: throw IOException("Android could not write the restored video")
            if (entry.size > 0L && copiedBytes != entry.size) {
                throw IOException("The restored video is incomplete")
            }
            val updated = resolver.update(destination, ContentValues().apply {
                if (entry.modified > 0L) {
                    put(MediaStore.MediaColumns.DATE_MODIFIED, entry.modified)
                }
                if (Build.VERSION.SDK_INT >= 29) {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }
            }, null, null)
            if (updated <= 0) throw IOException("Android could not finish restoring the video")
            return destination
        } catch (error: Exception) {
            runCatching { resolver.delete(destination, null, null) }
                .onFailure(error::addSuppressed)
            throw error
        }
    }

    @Suppress("DEPRECATION")
    private fun restoreLegacy(entry: Entry): Uri {
        val name = entry.name.substringAfterLast('/').ifBlank { "Video.mp4" }
        val target = entry.originalPath.takeIf { it.isNotBlank() }?.let(::File)
            ?.takeIf { it.isAbsolute } ?: File(
                File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
                    "Videonic"), name)
        val parent = target.parentFile
        if (parent != null && !parent.isDirectory && !parent.mkdirs()) {
            throw IOException("Unable to create the original folder for ${entry.name}")
        }

        entry.file.inputStream().buffered().use { input ->
            target.outputStream().buffered().use(input::copyTo)
        }
        if (entry.modified > 0L) target.setLastModified(entry.modified * 1000L)

        val scannedUri = AtomicReference<Uri?>()
        val scanComplete = CountDownLatch(1)
        MediaScannerConnection.scanFile(context, arrayOf(target.absolutePath), arrayOf(entry.mimeType)) { _, uri ->
            scannedUri.set(uri)
            scanComplete.countDown()
        }
        val completed = try {
            scanComplete.await(30, TimeUnit.SECONDS)
        } catch (error: InterruptedException) {
            Thread.currentThread().interrupt()
            throw IOException("Interrupted while adding ${entry.name} back to the video library", error)
        }
        if (!completed) throw IOException("Timed out while adding ${entry.name} back to the video library")
        val result = scannedUri.get()
            ?: throw IOException("Android could not add ${entry.name} back to the video library")
        rememberRestoreTimestamp(result, entry.modified)
        remove(entry)
        return result
    }

    private fun rememberRestoreTimestamp(uri: Uri, modified: Long) {
        val mediaId = uri.lastPathSegment?.toLongOrNull() ?: return
        if (modified > 0L) {
            context.getSharedPreferences("videonic", Context.MODE_PRIVATE).edit()
                .putLong("restore_modified_$mediaId", modified)
                .apply()
        }
    }

    @Synchronized
    fun remove(entry: Entry) {
        if (!entry.file.delete() && entry.file.exists()) {
            throw IOException("Unable to remove ${entry.name} from Recycle Bin")
        }
        if (!metadataFile(entry.id).delete() && metadataFile(entry.id).exists()) {
            throw IOException("Unable to update Recycle Bin")
        }
    }

    @Synchronized
    fun discard(videoId: Long) {
        val id = videoId.toString()
        mediaFile(id).delete()
        metadataFile(id).delete()
    }
}
/*
 * File: ImageLibraryStore.kt
 * Purpose: Dedicated app-private local image library for teaching screenshots, AI-generated visuals,
 *          and customer reply visuals (filesDir/image_library/).
 * What it does:
 *   - Stores images under filesDir/image_library/ with a persistent JSON index (index.json).
 *   - Tracks id, filePath, title, prompt, tags, category (source | generated | reply), createdAt,
 *     linkedRuleId, status (saved | queued_for_generation | generated), parentId, provider, model, forReplies.
 *   - Supports filtering by All / Source / Generated / For Replies, toggling "Mark for Replies",
 *     linking teaching screenshots to INS-NNNN rule IDs, and sharing images to WhatsApp via FileProvider.
 * Created: 2026-12-20
 */
package tz.sinnovate.messenger

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object ImageLibraryStore {

    const val CAT_SOURCE = "source"
    const val CAT_GENERATED = "generated"
    const val CAT_REPLY = "reply"

    const val ST_SAVED = "saved"
    const val ST_QUEUED = "queued_for_generation"
    const val ST_GENERATED = "generated"

    const val FILTER_ALL = "all"
    const val FILTER_SOURCE = "source"
    const val FILTER_GENERATED = "generated"
    const val FILTER_REPLY = "reply"

    private const val DIR_NAME = "image_library"
    private const val INDEX_FILE = "index.json"
    private val lock = Any()

    data class ImageEntry(
        val id: String,
        val filePath: String,
        val title: String,
        val prompt: String = "",
        val tags: List<String> = emptyList(),
        val category: String = CAT_SOURCE,
        val createdAt: Long = System.currentTimeMillis(),
        val linkedRuleId: String = "",
        val status: String = ST_SAVED,
        val parentId: String = "",
        val provider: String = "",
        val model: String = "",
        val forReplies: Boolean = false
    )

    // ---------------- pure helpers (mirrored in Python tests) ----------------

    fun parseTags(raw: String): List<String> =
        raw.split(',', ';', '\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

    fun filterEntries(entries: List<ImageEntry>, filter: String): List<ImageEntry> = when (filter) {
        FILTER_SOURCE -> entries.filter { it.category == CAT_SOURCE }
        FILTER_GENERATED -> entries.filter { it.category == CAT_GENERATED || it.status == ST_QUEUED }
        FILTER_REPLY -> entries.filter { it.forReplies || it.category == CAT_REPLY }
        else -> entries
    }

    // ---------------- directory & index ----------------

    fun dir(ctx: Context): File = File(ctx.applicationContext.filesDir, DIR_NAME).apply { mkdirs() }

    private fun indexFile(ctx: Context): File = File(dir(ctx), INDEX_FILE)

    fun fileFor(ctx: Context, entry: ImageEntry): File? {
        if (entry.filePath.isBlank()) return null
        val f = File(entry.filePath)
        return if (f.isAbsolute) f else File(dir(ctx), entry.filePath)
    }

    fun list(ctx: Context): List<ImageEntry> = synchronized(lock) { loadIndex(ctx).sortedByDescending { it.createdAt } }

    fun get(ctx: Context, id: String): ImageEntry? = synchronized(lock) { loadIndex(ctx).firstOrNull { it.id == id } }

    private fun loadIndex(ctx: Context): List<ImageEntry> {
        val f = indexFile(ctx)
        if (!f.exists()) return emptyList()
        return try {
            val arr = JSONArray(f.readText(Charsets.UTF_8))
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val tagsArr = o.optJSONArray("tags") ?: JSONArray()
                val tags = (0 until tagsArr.length()).map { tagsArr.optString(it) }.filter { it.isNotEmpty() }
                ImageEntry(
                    id = o.optString("id"),
                    filePath = o.optString("filePath"),
                    title = o.optString("title"),
                    prompt = o.optString("prompt"),
                    tags = tags,
                    category = o.optString("category", CAT_SOURCE),
                    createdAt = o.optLong("createdAt"),
                    linkedRuleId = o.optString("linkedRuleId"),
                    status = o.optString("status", ST_SAVED),
                    parentId = o.optString("parentId"),
                    provider = o.optString("provider"),
                    model = o.optString("model"),
                    forReplies = o.optBoolean("forReplies", false)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveIndex(ctx: Context, entries: List<ImageEntry>) {
        val arr = JSONArray()
        for (e in entries) {
            arr.put(
                JSONObject()
                    .put("id", e.id)
                    .put("filePath", e.filePath)
                    .put("title", e.title)
                    .put("prompt", e.prompt)
                    .put("tags", JSONArray(e.tags))
                    .put("category", e.category)
                    .put("createdAt", e.createdAt)
                    .put("linkedRuleId", e.linkedRuleId)
                    .put("status", e.status)
                    .put("parentId", e.parentId)
                    .put("provider", e.provider)
                    .put("model", e.model)
                    .put("forReplies", e.forReplies)
            )
        }
        val f = indexFile(ctx)
        val tmp = File(f.parentFile, "$INDEX_FILE.tmp")
        tmp.writeText(arr.toString(), Charsets.UTF_8)
        tmp.renameTo(f)
    }

    // ---------------- mutations ----------------

    fun saveBitmap(
        ctx: Context,
        bitmap: Bitmap,
        title: String,
        prompt: String = "",
        tags: List<String> = emptyList(),
        category: String = CAT_SOURCE,
        status: String = ST_SAVED,
        linkedRuleId: String = "",
        parentId: String = "",
        provider: String = "",
        model: String = "",
        forReplies: Boolean = category == CAT_REPLY
    ): ImageEntry = synchronized(lock) {
        val id = "img_" + UUID.randomUUID().toString().take(8)
        val fileName = "$id.jpg"
        val out = File(dir(ctx), fileName)
        FileOutputStream(out).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, fos)
        }
        val entry = ImageEntry(
            id = id,
            filePath = fileName,
            title = title.trim().ifEmpty { "Image $id" },
            prompt = prompt.trim(),
            tags = tags,
            category = category,
            createdAt = System.currentTimeMillis(),
            linkedRuleId = linkedRuleId,
            status = status,
            parentId = parentId,
            provider = provider,
            model = model,
            forReplies = forReplies
        )
        saveIndex(ctx, loadIndex(ctx) + entry)
        entry
    }

    fun saveBytes(
        ctx: Context,
        bytes: ByteArray,
        mimeType: String,
        title: String,
        prompt: String = "",
        tags: List<String> = emptyList(),
        category: String = CAT_GENERATED,
        status: String = ST_GENERATED,
        linkedRuleId: String = "",
        parentId: String = "",
        provider: String = "",
        model: String = "",
        forReplies: Boolean = category == CAT_REPLY
    ): ImageEntry = synchronized(lock) {
        val id = "img_" + UUID.randomUUID().toString().take(8)
        val ext = if (mimeType.contains("png", true)) "png" else "jpg"
        val fileName = "$id.$ext"
        File(dir(ctx), fileName).writeBytes(bytes)
        val entry = ImageEntry(
            id = id,
            filePath = fileName,
            title = title.trim().ifEmpty { "Generated $id" },
            prompt = prompt.trim(),
            tags = tags,
            category = category,
            createdAt = System.currentTimeMillis(),
            linkedRuleId = linkedRuleId,
            status = status,
            parentId = parentId,
            provider = provider,
            model = model,
            forReplies = forReplies
        )
        saveIndex(ctx, loadIndex(ctx) + entry)
        entry
    }

    fun saveQueuedPrompt(
        ctx: Context,
        title: String,
        prompt: String,
        tags: List<String> = emptyList(),
        provider: String = AiImageStudio.PROVIDER_GEMINI,
        model: String = AiImageStudio.defaultModel(provider)
    ): ImageEntry = synchronized(lock) {
        val id = "img_" + UUID.randomUUID().toString().take(8)
        val entry = ImageEntry(
            id = id,
            filePath = "",
            title = title.trim().ifEmpty { prompt.trim().take(40) },
            prompt = prompt.trim(),
            tags = tags,
            category = CAT_GENERATED,
            createdAt = System.currentTimeMillis(),
            status = ST_QUEUED,
            provider = provider,
            model = model,
            forReplies = false
        )
        saveIndex(ctx, loadIndex(ctx) + entry)
        entry
    }

    fun markGenerated(
        ctx: Context,
        queuedId: String,
        bytes: ByteArray,
        mimeType: String,
        provider: String,
        model: String
    ): ImageEntry? = synchronized(lock) {
        val entries = loadIndex(ctx)
        val target = entries.firstOrNull { it.id == queuedId } ?: return@synchronized null
        val ext = if (mimeType.contains("png", true)) "png" else "jpg"
        val fileName = "${target.id}.$ext"
        File(dir(ctx), fileName).writeBytes(bytes)
        val updated = target.copy(
            filePath = fileName,
            status = ST_GENERATED,
            category = CAT_GENERATED,
            provider = provider,
            model = model,
            createdAt = System.currentTimeMillis()
        )
        saveIndex(ctx, entries.map { if (it.id == queuedId) updated else it })
        updated
    }

    fun toggleForReplies(ctx: Context, id: String): Boolean = synchronized(lock) {
        val entries = loadIndex(ctx)
        var next = false
        val updated = entries.map {
            if (it.id == id) {
                next = !it.forReplies
                it.copy(forReplies = next)
            } else it
        }
        saveIndex(ctx, updated)
        next
    }

    fun linkRule(ctx: Context, id: String, ruleId: String) = synchronized(lock) {
        val entries = loadIndex(ctx)
        saveIndex(ctx, entries.map { if (it.id == id) it.copy(linkedRuleId = ruleId) else it })
    }

    fun delete(ctx: Context, id: String) = synchronized(lock) {
        val entries = loadIndex(ctx)
        entries.firstOrNull { it.id == id }?.let { entry ->
            fileFor(ctx, entry)?.delete()
        }
        saveIndex(ctx, entries.filterNot { it.id == id })
    }

    fun decodeThumbnail(ctx: Context, entry: ImageEntry, maxPx: Int = 360): Bitmap? {
        val f = fileFor(ctx, entry) ?: return null
        if (!f.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.absolutePath, bounds)
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (maxDim / sample > maxPx) sample *= 2
        return BitmapFactory.decodeFile(f.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    fun shareUri(ctx: Context, entry: ImageEntry): Uri? {
        val f = fileFor(ctx, entry) ?: return null
        if (!f.exists()) return null
        return FileProvider.getUriForFile(ctx.applicationContext, "${ctx.packageName}.files", f)
    }

    fun shareToWhatsApp(ctx: Context, entry: ImageEntry): Boolean {
        val uri = shareUri(ctx, entry) ?: return false
        val share = Intent(Intent.ACTION_SEND).apply {
            type = if (entry.filePath.endsWith(".png", true)) "image/png" else "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            if (entry.title.isNotBlank()) putExtra(Intent.EXTRA_TEXT, entry.title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(share, "Share image to WhatsApp").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            ctx.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }
}

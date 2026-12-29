/*
 * File: AiImageStudio.kt
 * Purpose: Multi-provider, multimodal AI image generation, cross-AI editing, and prompt polishing.
 * What it does:
 *   - Supports Gemini (default, gemini-2.5-flash-image via generateContent with responseModalities TEXT+IMAGE)
 *     for both text-to-image generation and image-to-image editing with inline base64 image input.
 *   - Supports OpenAI (gpt-image-1 via /v1/images/generations for new images and /v1/images/edits multipart
 *     upload for editing an existing image).
 *   - Supports cross-AI editing: take any saved, captured, or generated image (from Gemini, OpenAI, gallery,
 *     or screenshot) and edit it using another AI provider with a custom edit instruction.
 *   - Optional "Polish prompt" using the configured vision/text AI via AiClient.askWithFallback so a rough
 *     idea or reference image produces a clear, high-quality visual prompt.
 *   - Uses plain HttpURLConnection + org.json (matching AiClient.kt, zero new Gradle dependencies).
 * Created: 2026-12-20
 */
package tz.sinnovate.messenger

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

object AiImageStudio {

    const val PROVIDER_GEMINI = "gemini"
    const val PROVIDER_OPENAI = "openai"

    const val MODEL_GEMINI_IMAGE = "gemini-2.5-flash-image"
    const val MODEL_OPENAI_IMAGE = "gpt-image-1"

    val PROVIDERS = listOf(
        PROVIDER_GEMINI to "Gemini ($MODEL_GEMINI_IMAGE)",
        PROVIDER_OPENAI to "OpenAI ($MODEL_OPENAI_IMAGE)"
    )

    data class GeneratedResult(
        val bytes: ByteArray,
        val mimeType: String,
        val provider: String,
        val model: String,
        val note: String = ""
    )

    fun defaultModel(provider: String): String = when (provider) {
        PROVIDER_OPENAI -> MODEL_OPENAI_IMAGE
        else -> MODEL_GEMINI_IMAGE
    }

    fun providerLabel(provider: String): String = when (provider) {
        PROVIDER_OPENAI -> "OpenAI ($MODEL_OPENAI_IMAGE)"
        PROVIDER_GEMINI -> "Gemini ($MODEL_GEMINI_IMAGE)"
        else -> provider.ifBlank { "Saved" }
    }

    fun otherProvider(current: String): String =
        if (current == PROVIDER_GEMINI) PROVIDER_OPENAI else PROVIDER_GEMINI

    // ---------------- pure request/response helpers (mirrored in Python tests) ----------------

    fun buildGeminiRequest(
        prompt: String,
        sourceImageB64: String? = null,
        sourceMime: String = "image/jpeg"
    ): JSONObject {
        val parts = JSONArray()
        if (!sourceImageB64.isNullOrBlank()) {
            parts.put(
                JSONObject().put(
                    "inline_data",
                    JSONObject().put("mime_type", sourceMime).put("data", sourceImageB64)
                )
            )
        }
        parts.put(JSONObject().put("text", prompt))
        return JSONObject()
            .put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", parts)))
            .put(
                "generationConfig",
                JSONObject().put("responseModalities", JSONArray().put("TEXT").put("IMAGE"))
            )
    }

    fun extractGeminiImage(response: JSONObject): Triple<String, String, String>? {
        val candidates = response.optJSONArray("candidates") ?: return null
        if (candidates.length() == 0) return null
        val parts = candidates.getJSONObject(0).optJSONObject("content")?.optJSONArray("parts") ?: return null
        var imgB64 = ""
        var mime = "image/png"
        val note = StringBuilder()
        for (i in 0 until parts.length()) {
            val p = parts.optJSONObject(i) ?: continue
            val text = p.optString("text", "")
            if (text.isNotEmpty()) note.append(text).append(' ')
            val inline = p.optJSONObject("inlineData") ?: p.optJSONObject("inline_data")
            if (inline != null && imgB64.isEmpty()) {
                val data = inline.optString("data", "")
                if (data.isNotEmpty()) {
                    imgB64 = data
                    mime = inline.optString("mimeType", inline.optString("mime_type", "image/png"))
                }
            }
        }
        if (imgB64.isEmpty()) return null
        return Triple(imgB64, mime, note.toString().trim())
    }

    fun buildOpenAiGenerationRequest(prompt: String, model: String = MODEL_OPENAI_IMAGE): JSONObject =
        JSONObject()
            .put("model", model)
            .put("prompt", prompt)
            .put("n", 1)
            .put("size", "1024x1024")

    fun extractOpenAiImageB64(response: JSONObject): String? {
        val data = response.optJSONArray("data") ?: return null
        if (data.length() == 0) return null
        val first = data.optJSONObject(0) ?: return null
        val b64 = first.optString("b64_json", "")
        return b64.ifEmpty { null }
    }

    // ---------------- public operations (call on background thread) ----------------

    fun generate(prefs: Prefs, provider: String, prompt: String): GeneratedResult {
        val clean = prompt.trim()
        if (clean.isEmpty()) throw IOException("Enter a prompt describing the image first.")
        return when (provider) {
            PROVIDER_OPENAI -> generateWithOpenAi(prefs, clean)
            else -> generateWithGemini(prefs, clean, sourceFile = null)
        }
    }

    fun edit(prefs: Prefs, provider: String, sourceFile: File, instruction: String): GeneratedResult {
        val clean = instruction.trim()
        if (clean.isEmpty()) throw IOException("Enter an edit instruction first.")
        if (!sourceFile.exists()) throw IOException("Source image file could not be found.")
        return when (provider) {
            PROVIDER_OPENAI -> editWithOpenAi(prefs, sourceFile, clean)
            else -> generateWithGemini(prefs, clean, sourceFile = sourceFile)
        }
    }

    fun polishPrompt(prefs: Prefs, rawIdea: String, referenceFile: File? = null): String {
        val idea = rawIdea.trim()
        if (idea.isEmpty() && referenceFile == null) {
            throw IOException("Type a rough idea first so the AI can polish it.")
        }
        val images = if (referenceFile != null && referenceFile.exists()) {
            val b64 = encodeFileJpegB64(referenceFile, maxPx = 1024)
            if (b64 != null) listOf(b64) else emptyList()
        } else emptyList()
        val system = "You are a visual prompt designer for Sinnovate Institute (Tanzania). " +
            "Rewrite the operator's rough idea into one clear, vivid, professional image generation or edit prompt " +
            "suited for clean WhatsApp customer visuals (diagrams, course posters, explainers). " +
            "Keep text minimal and legible, avoid clutter, and return ONLY the polished prompt text with no quotes."
        val userText = if (referenceFile != null) {
            "Reference image attached. Operator's edit or visual idea: ${idea.ifEmpty { "Make this cleaner and easier to read for WhatsApp customers." }}"
        } else {
            "Operator's rough idea: $idea"
        }
        val (_, polished) = AiClient.askWithFallback(
            prefs,
            system,
            listOf(AiClient.Msg("user", userText, images))
        )
        return polished.trim().trim('"')
    }

    // ---------------- provider implementations ----------------

    private fun generateWithGemini(prefs: Prefs, prompt: String, sourceFile: File?): GeneratedResult {
        val key = prefs.apiKey(PROVIDER_GEMINI).trim()
        if (key.isEmpty()) {
            throw IOException("Gemini API key is missing. Connect Gemini in Settings → AI setup first.")
        }
        val srcB64 = if (sourceFile != null) encodeFileJpegB64(sourceFile, maxPx = 1280) else null
        val body = buildGeminiRequest(prompt, srcB64, "image/jpeg")
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL_GEMINI_IMAGE:generateContent"
        val res = AiUsage.counted(PROVIDER_GEMINI, key) { postJson(url, mapOf("x-goog-api-key" to key), body) }
        val extracted = extractGeminiImage(res)
            ?: throw IOException("Gemini returned text without an image. Try making the prompt more explicit about the visual to draw.")
        val bytes = Base64.decode(extracted.first, Base64.DEFAULT)
        return GeneratedResult(bytes, extracted.second, PROVIDER_GEMINI, MODEL_GEMINI_IMAGE, extracted.third)
    }

    private fun generateWithOpenAi(prefs: Prefs, prompt: String): GeneratedResult {
        val key = prefs.apiKey(PROVIDER_OPENAI).trim()
        if (key.isEmpty()) {
            throw IOException("OpenAI API key is missing. Connect ChatGPT (OpenAI) in Settings → AI setup first.")
        }
        val body = buildOpenAiGenerationRequest(prompt, MODEL_OPENAI_IMAGE)
        val res = AiUsage.counted(PROVIDER_OPENAI, key) { postJson("https://api.openai.com/v1/images/generations", mapOf("Authorization" to "Bearer $key"), body) }
        val bytes = decodeOpenAiResponse(res)
        return GeneratedResult(bytes, "image/png", PROVIDER_OPENAI, MODEL_OPENAI_IMAGE)
    }

    private fun editWithOpenAi(prefs: Prefs, sourceFile: File, instruction: String): GeneratedResult {
        val key = prefs.apiKey(PROVIDER_OPENAI).trim()
        if (key.isEmpty()) {
            throw IOException("OpenAI API key is missing. Connect ChatGPT (OpenAI) in Settings → AI setup first.")
        }
        val pngBytes = fileToPngBytes(sourceFile, maxPx = 1536)
        val boundary = "----SinnoBoundary" + UUID.randomUUID().toString().replace("-", "")
        val baos = ByteArrayOutputStream()
        fun field(name: String, value: String) {
            baos.write("--$boundary\r\n".toByteArray(Charsets.UTF_8))
            baos.write("Content-Disposition: form-data; name=\"$name\"\r\n\r\n".toByteArray(Charsets.UTF_8))
            baos.write(value.toByteArray(Charsets.UTF_8))
            baos.write("\r\n".toByteArray(Charsets.UTF_8))
        }
        field("model", MODEL_OPENAI_IMAGE)
        field("prompt", instruction)
        field("n", "1")
        field("size", "1024x1024")
        baos.write("--$boundary\r\n".toByteArray(Charsets.UTF_8))
        baos.write("Content-Disposition: form-data; name=\"image\"; filename=\"source.png\"\r\n".toByteArray(Charsets.UTF_8))
        baos.write("Content-Type: image/png\r\n\r\n".toByteArray(Charsets.UTF_8))
        baos.write(pngBytes)
        baos.write("\r\n--$boundary--\r\n".toByteArray(Charsets.UTF_8))

        val res = AiUsage.counted(PROVIDER_OPENAI, key) { postMultipart(
            "https://api.openai.com/v1/images/edits",
            mapOf("Authorization" to "Bearer $key"),
            boundary,
            baos.toByteArray()
        ) }
        val bytes = decodeOpenAiResponse(res)
        return GeneratedResult(bytes, "image/png", PROVIDER_OPENAI, MODEL_OPENAI_IMAGE)
    }

    private fun decodeOpenAiResponse(res: JSONObject): ByteArray {
        val b64 = extractOpenAiImageB64(res)
        if (!b64.isNullOrEmpty()) return Base64.decode(b64, Base64.DEFAULT)
        val url = res.optJSONArray("data")?.optJSONObject(0)?.optString("url", "") ?: ""
        if (url.startsWith("https://")) return downloadBytes(url)
        throw IOException("OpenAI did not return image data.")
    }

    // ---------------- networking & bitmap helpers ----------------

    private fun encodeFileJpegB64(file: File, maxPx: Int): String? {
        val bmp = decodeScaled(file, maxPx) ?: return null
        return try {
            val out = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        } finally {
            bmp.recycle()
        }
    }

    private fun fileToPngBytes(file: File, maxPx: Int): ByteArray {
        val bmp = decodeScaled(file, maxPx) ?: throw IOException("Could not decode source image.")
        return try {
            val out = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.toByteArray()
        } finally {
            bmp.recycle()
        }
    }

    private fun decodeScaled(file: File, maxPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        if (maxDim <= 0) return null
        var sample = 1
        while (maxDim / sample > maxPx) sample *= 2
        return BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    private fun postJson(url: String, headers: Map<String, String>, body: JSONObject): JSONObject {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.requestMethod = "POST"
            c.connectTimeout = 25000
            c.readTimeout = 120000
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
            c.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            return readJsonResponse(c)
        } finally {
            c.disconnect()
        }
    }

    private fun postMultipart(url: String, headers: Map<String, String>, boundary: String, payload: ByteArray): JSONObject {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.requestMethod = "POST"
            c.connectTimeout = 25000
            c.readTimeout = 120000
            c.doOutput = true
            c.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
            c.outputStream.use { it.write(payload) }
            return readJsonResponse(c)
        } finally {
            c.disconnect()
        }
    }

    private fun readJsonResponse(c: HttpURLConnection): JSONObject {
        val code = c.responseCode
        val stream = if (code in 200..299) c.inputStream else c.errorStream
        val txt = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
        if (code !in 200..299) {
            val detail = runCatching {
                JSONObject(txt).optJSONObject("error")?.optString("message", "")
            }.getOrNull().orEmpty().ifBlank { txt.take(240) }
            throw IOException("HTTP $code: $detail")
        }
        return JSONObject(txt)
    }

    private fun downloadBytes(url: String): ByteArray {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 20000
            c.readTimeout = 60000
            val code = c.responseCode
            if (code !in 200..299) throw IOException("Image download failed (HTTP $code)")
            return c.inputStream.use { it.readBytes() }
        } finally {
            c.disconnect()
        }
    }
}

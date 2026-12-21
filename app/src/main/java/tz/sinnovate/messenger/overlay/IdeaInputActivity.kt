/*
 * File: IdeaInputActivity.kt
 * Purpose: Voice, scan and handwriting input for the "Tip / idea for the AI" box of Smart Reply Studio (A093).
 *          The Studio is a floating window over WhatsApp and cannot open the microphone or the camera itself,
 *          so it opens this see-through screen, which returns plain text and closes.
 * What it does:
 *   - MODE_VOICE:   Android's speech typing (English or Swahili – whatever the phone's voice typing supports).
 *   - MODE_SCAN:    the camera takes a picture of a page (printed or handwritten); the AI reads out the words.
 *   - MODE_PICTURE: pick a picture from the phone; the AI reads out the words.
 *   - MODE_PAD:     write with your finger on a white pad; the AI reads the handwriting.
 *   - The text goes back through IdeaInput.deliver(); null when cancelled or nothing was read. Pictures are only
 *     sent to the connected AI to read the words and are deleted from the cache afterwards.
 * Created: 2026-12-21 (A093)
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognizerIntent
import android.widget.LinearLayout
import android.widget.Toast
import java.io.File

object IdeaInput {
    const val MODE_VOICE = "voice"
    const val MODE_SCAN = "scan"
    const val MODE_PICTURE = "picture"
    const val MODE_PAD = "pad"

    @Volatile private var listener: ((String?) -> Unit)? = null

    // [P001] Open the input screen; onText gets the words (null = nothing) on the main thread
    fun start(ctx: Context, mode: String, onText: (String?) -> Unit) {
        listener = onText
        try {
            ctx.startActivity(Intent(ctx, IdeaInputActivity::class.java).putExtra("mode", mode)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION))
        } catch (_: Exception) { deliver(null) }
    }

    fun deliver(text: String?) {
        val l = listener; listener = null
        Handler(Looper.getMainLooper()).post { l?.invoke(text?.trim()?.ifEmpty { null }) }
    }

    // [P002] The words in a picture (printed or handwritten), read by the connected AI; null = none
    fun readPicture(prefs: Prefs, b64: String): String? = try {
        val system = "You read text from a picture: printed text or handwriting. Write out exactly the words in the picture, " +
            "in the same language, as plain text. Do not add, explain or translate anything. If there is no readable text, " +
            "answer only: NO_TEXT"
        val (_, t) = AiClient.askWithFallback(prefs, system, listOf(AiClient.Msg("user", "Read the words in this picture.", listOf(b64))))
        t.trim().takeIf { it.isNotEmpty() && !it.contains("NO_TEXT") }
    } catch (_: Exception) { null }
}

class IdeaInputActivity : Activity() {

    private val main = Handler(Looper.getMainLooper())
    private var done = false

    companion object {
        private const val REQ_SPEAK = 9301
        private const val REQ_CAMERA = 9302
        private const val REQ_PICK = 9303
        private const val SIDE = 1600
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return
        when (intent.getStringExtra("mode")) {
            IdeaInput.MODE_VOICE -> speak()
            IdeaInput.MODE_SCAN -> camera()
            IdeaInput.MODE_PICTURE -> pick()
            IdeaInput.MODE_PAD -> pad()
            else -> finishWith(null)
        }
    }

    // [P003] Return the text once and close
    private fun finishWith(text: String?) {
        if (done) return
        done = true
        IdeaInput.deliver(text)
        finish()
    }

    private fun speak() {
        try {
            startActivityForResult(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Say your idea for the reply")
            }, REQ_SPEAK)
        } catch (_: Exception) {
            Toast.makeText(this, "Speech typing is not available on this phone. Use the keyboard microphone instead.", Toast.LENGTH_LONG).show()
            finishWith(null)
        }
    }

    private fun cameraFile(): File = File(File(cacheDir, "share").apply { mkdirs() }, "idea_scan.jpg")

    private fun camera() {
        try {
            val f = cameraFile(); if (f.exists()) f.delete()
            val uri = androidx.core.content.FileProvider.getUriForFile(this, "$packageName.files", f)
            startActivityForResult(Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE).apply {
                putExtra(android.provider.MediaStore.EXTRA_OUTPUT, uri)
                addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }, REQ_CAMERA)
        } catch (_: Exception) {
            Toast.makeText(this, "No camera app found.", Toast.LENGTH_LONG).show(); finishWith(null)
        }
    }

    private fun pick() {
        try {
            startActivityForResult(Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*"; addCategory(Intent.CATEGORY_OPENABLE) }, REQ_PICK)
        } catch (_: Exception) {
            Toast.makeText(this, "No app to pick a picture.", Toast.LENGTH_LONG).show(); finishWith(null)
        }
    }

    // [P004] Finger pad (the same pad as Suggest a feature)
    private fun pad() {
        val pad = FeatureRequestActivity.InkPad(this)
        pad.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (resources.displayMetrics.heightPixels * 0.45f).toInt())
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val p = UiKit.dp(this@IdeaInputActivity, 12)
            setPadding(p, p / 2, p, 0)
            addView(UiKit.label(this@IdeaInputActivity, "Write your idea with your finger. Big, clear letters read best.", 0.85f, false, UiKit.MUTED))
            addView(pad)
        }
        val dlg = AlertDialog.Builder(this).setTitle("Write your idea").setView(wrap)
            .setPositiveButton("Read it", null).setNeutralButton("Clear", null).setNegativeButton("Cancel", null).create()
        dlg.setOnShowListener {
            dlg.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener { pad.clear() }
            dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val b64 = pad.toBase64()
                if (b64 == null) Toast.makeText(this, "Write something first.", Toast.LENGTH_SHORT).show()
                else { dlg.setOnDismissListener(null); dlg.dismiss(); read(b64) }
            }
        }
        dlg.setOnDismissListener { finishWith(null) }
        dlg.show()
    }

    // [P005] Let the AI read a picture in the background, then return the words
    private fun read(b64: String) {
        Toast.makeText(this, "Reading the words…", Toast.LENGTH_SHORT).show()
        val app = applicationContext
        Thread {
            val t = IdeaInput.readPicture(Prefs(app), b64)
            try { cameraFile().delete() } catch (_: Exception) { }
            main.post {
                if (t == null) Toast.makeText(app, "No readable words were found. Try again with more light or bigger letters.", Toast.LENGTH_LONG).show()
                finishWith(t)
            }
        }.start()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) { finishWith(null); return }
        when (requestCode) {
            REQ_SPEAK -> finishWith(data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull())
            REQ_CAMERA -> Thread {
                val b64 = try { ImageUtil.toBase64Jpeg(cameraFile().readBytes(), SIDE) } catch (_: Exception) { null }
                main.post { if (b64 == null) { Toast.makeText(this, "The camera did not give a picture.", Toast.LENGTH_LONG).show(); finishWith(null) } else read(b64) }
            }.start()
            REQ_PICK -> {
                val uri = data?.data ?: return finishWith(null)
                Thread {
                    val b64 = try { contentResolver.openInputStream(uri)?.use { it.readBytes() }?.let { ImageUtil.toBase64Jpeg(it, SIDE) } } catch (_: Exception) { null }
                    main.post { if (b64 == null) { Toast.makeText(this, "That file is not a picture SINNOGRAM can read.", Toast.LENGTH_LONG).show(); finishWith(null) } else read(b64) }
                }.start()
            }
            else -> finishWith(null)
        }
    }

    override fun onDestroy() {
        if (!done && isFinishing) { done = true; IdeaInput.deliver(null) }
        super.onDestroy()
    }
}

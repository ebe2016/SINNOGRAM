/*
 * File: FeatureRequestActivity.kt
 * Purpose: The "Suggest a feature" screen (A074), opened from ⚙ Settings → About → 💡 Suggest a feature.
 * What it does: - A box for the idea (up to 5000 characters, live count). The text is kept on this phone while you type,
 *                 so leaving the screen or a failed send loses nothing.
 *               - 📎 Add screenshot (optional): picks a picture from the phone (no permission needed), shrinks it to
 *                 1600 px JPEG and shows a small preview; ✖ Remove takes it off.
 *               - "Include my name and phone" (on by default) – the profile name ("Written by") and the signed-in phone
 *                 go with the request; off = "Not given" and no phone.
 *               - Send: posts to the feature-requests receiver on a background thread, shows the answer in plain words;
 *                 a retry after a failure re-uses the same request id, so it is never recorded twice.
 *               - Test connection checks the receiver; "Sent from this phone" lists the last 20 requests.
 *               - When the build has no receiver link / code, the screen says so and Send is off.
 *               A076: ⚙ on the "Your idea" card chooses which input buttons show under the box (saved on this phone):
 *                 🎤 Voice note (records up to 2 minutes and sends the recording; ▶ plays it back, ✖ removes it),
 *                 🗣 Speak to text (Android's speech typing adds the words to the box), 📷 Take photo (camera picture
 *                 becomes the screenshot), 🖼 Browse screenshot (same picker as 📎 Add screenshot), ✍ Handwriting to
 *                 text (photo of paper, a picture, or writing with your finger; the AI set in Settings reads it and adds
 *                 the words to the box). Typing always stays. The Screenshot card is unchanged.
 * Created: 2026-12-12 (A074); input methods 2026-12-13 (A076)
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.app.AlertDialog
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.speech.RecognizerIntent
import android.util.Base64
import android.view.MotionEvent
import android.view.View
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FeatureRequestActivity : Activity() {

    companion object {
        private const val REQ_IMAGE = 7401
        private const val REQ_SPEAK = 7602       // A076
        private const val REQ_CAMERA = 7603      // A076: camera picture → screenshot
        private const val REQ_HAND_CAMERA = 7604 // A076: camera picture → handwriting reader
        private const val REQ_HAND_PICK = 7605   // A076: picked picture → handwriting reader
        private const val REQ_MIC = 7606         // A076: microphone permission
        fun open(ctx: Context) {
            val i = Intent(ctx, FeatureRequestActivity::class.java)
            if (ctx !is Activity) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try { ctx.startActivity(i) } catch (_: Exception) { }
        }
    }

    private val main = Handler(Looper.getMainLooper())
    private var busy = false
    private var status: TextView? = null
    // A076: voice note recording / playback
    private var recorder: MediaRecorder? = null
    private var recFile: File? = null
    private var recStart = 0L
    private var recButton: android.widget.Button? = null
    private var player: MediaPlayer? = null
    private var handStatus: TextView? = null
    private var handBusy = false
    private val tick = object : Runnable {
        override fun run() {
            if (recorder == null) return
            val sec = ((System.currentTimeMillis() - recStart) / 1000).toInt()
            recButton?.text = "⏹  Stop recording (${FeatureRequest.audioTime(sec)} / ${FeatureRequest.audioTime(FeatureRequest.MAX_AUDIO_SECONDS)})"
            if (sec >= FeatureRequest.MAX_AUDIO_SECONDS) stopRecording(keep = true) else main.postDelayed(this, 500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        TextScale.bind(this) { if (!isFinishing) try { build() } catch (_: Exception) { } }
        build()
    }

    private fun muted(s: String) = UiKit.label(this, s, 0.85f, false, UiKit.MUTED)
    private fun say(s: String, bad: Boolean) {
        status?.text = s
        status?.setTextColor(if (bad) 0xFFB91C1C.toInt() else UiKit.GREEN_DARK)
    }

    // [P001] The screen
    private fun build() {
        val c = UiKit.screen(this, "Suggest a feature", onGear = null, onBack = { finish() })

        if (!FeatureRequest.configured()) {
            val off = UiKit.card(this, "Not set up in this build", "⚠")
            off.addView(muted("This copy of SINNOGRAM was built without the feature-requests link. Ask the developer " +
                "to add the repo secrets SINNOGRAM_FEATURE_URL and SINNOGRAM_FEATURE_TOKEN and build again. " +
                "You can still write your idea here; it is kept until it can be sent."))
            c.addView(off)
        }

        // ---- your idea ----
        val card = UiKit.card(this)
        // A076: ⚙ next to the title chooses the input methods
        val ideaGear = UiKit.gear(this, "Choose how to give your idea") { chooseInputs() }
        InfoMode.mark(ideaGear, "fr_input_gear")
        card.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            addView(UiKit.sectionHeader(this@FeatureRequestActivity, "Your idea", "💡"),
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            addView(ideaGear)
        })
        card.addView(UiKit.divider(this))
        InfoMode.mark(card, "fr_text")
        card.addView(muted("What should SINNOGRAM do better or do next? One idea per request works best."))
        val box: EditText = UiKit.input(this, "Describe the feature…", FeatureRequest.draftText(this), lines = 6)
        val count = muted("")
        fun showCount(n: Int) { count.text = "$n / ${FeatureRequest.MAX_TEXT}" }
        showCount(box.text.length)
        box.filters = arrayOf<android.text.InputFilter>(android.text.InputFilter.LengthFilter(FeatureRequest.MAX_TEXT))
        box.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, d: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, d: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val t = s?.toString() ?: ""
                FeatureRequest.setDraftText(this@FeatureRequestActivity, t)
                showCount(t.length)
            }
        })
        card.addView(box)
        card.addView(count)
        addInputButtons(card)
        c.addView(card)

        // ---- screenshot ----
        val shot = UiKit.card(this, "Screenshot (optional)", "📎")
        InfoMode.mark(shot, "fr_screenshot")
        val img = FeatureRequest.draftImage(this)
        if (img.isNotEmpty()) {
            try {
                val bytes = Base64.decode(img, Base64.NO_WRAP)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let { bmp ->
                    shot.addView(ImageView(this).apply {
                        setImageBitmap(bmp); adjustViewBounds = true
                        maxHeight = UiKit.dp(this@FeatureRequestActivity, 220)
                        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                    })
                    shot.addView(muted("${bmp.width} × ${bmp.height} px · ${bytes.size / 1024} KB"))
                }
            } catch (_: Exception) { }
            shot.addView(UiKit.button(this, "✖  Remove screenshot", primary = false) {
                FeatureRequest.setDraftImage(this, ""); build()
            })
        } else {
            shot.addView(muted("Add a picture that shows what you mean (for example a screenshot of the screen to change)."))
        }
        shot.addView(UiKit.button(this, if (img.isEmpty()) "📎  Add screenshot" else "📎  Pick another", primary = false) {
            try {
                startActivityForResult(Intent(Intent.ACTION_GET_CONTENT).apply {
                    type = "image/*"; addCategory(Intent.CATEGORY_OPENABLE)
                }, REQ_IMAGE)
            } catch (_: Exception) { Toast.makeText(this, "No app to pick a picture.", Toast.LENGTH_LONG).show() }
        })
        c.addView(shot)

        // ---- who / send ----
        val send = UiKit.card(this, "Send", "📨")
        val who = FeatureRequest.writtenBy(this).ifBlank { "no name in your profile" }
        val ph = FeatureRequest.phone(this).ifBlank { "no phone (not signed in)" }
        val inc = CheckBox(this).apply {
            text = "Include my name and phone ($who · $ph)"
            isChecked = FeatureRequest.includeContact(this@FeatureRequestActivity)
            setOnCheckedChangeListener { _, on -> FeatureRequest.setIncludeContact(this@FeatureRequestActivity, on) }
        }
        InfoMode.mark(inc, "fr_contact")
        send.addView(inc)
        send.addView(muted("The app version (${AppVersion.installedLabel(this)}) is sent too."))
        status = muted("").also { send.addView(it) }
        val sendBtn = UiKit.button(this, "📨  Send") { doSend() }
        sendBtn.isEnabled = FeatureRequest.configured()
        InfoMode.mark(sendBtn, "fr_send")
        send.addView(sendBtn)
        val testBtn = UiKit.button(this, "Test connection", primary = false) { doTest() }
        testBtn.isEnabled = FeatureRequest.configured()
        InfoMode.mark(testBtn, "fr_test")
        send.addView(testBtn)
        c.addView(send)

        // ---- sent from this phone ----
        val list = FeatureRequest.sent(this)
        if (list.isNotEmpty()) {
            val h = UiKit.card(this, "Sent from this phone", "🕘")
            InfoMode.mark(h, "fr_history")
            val f = SimpleDateFormat("d MMM yyyy HH:mm", Locale.getDefault())
            list.forEach { s ->
                h.addView(UiKit.label(this, f.format(Date(s.at)) + (if (s.row > 0) "  ·  row ${s.row}" else ""), 0.85f, true))
                h.addView(muted(s.text))
            }
            c.addView(h)
        }
    }

    // [P002] Send / Test on a background thread
    private fun doSend() {
        if (busy) return
        if (recorder != null) stopRecording(keep = true)
        if (FeatureRequest.draftText(this).isBlank() && FeatureRequest.draftAudio(this).isEmpty()) { say("Write your idea first.", true); return }
        busy = true; say("Sending…", false)
        Thread {
            val r = FeatureRequest.send(applicationContext)
            main.post {
                busy = false
                if (isFinishing) return@post
                if (r.ok) {
                    Toast.makeText(this, r.message, Toast.LENGTH_LONG).show()
                    build()
                    say(r.message + if (r.row > 0) " (row ${r.row})" else "", false)
                } else say(r.message + " Your text is kept – tap Send to try again.", true)
            }
        }.start()
    }

    private fun doTest() {
        if (busy) return
        busy = true; say("Checking…", false)
        Thread {
            val r = FeatureRequest.test()
            main.post { busy = false; if (!isFinishing) say(r.message, !r.ok) }
        }.start()
    }

    // [P003] Picked picture → shrunk JPEG in the draft
    @Deprecated("Activity result API is not used in this app")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        when (requestCode) {
            REQ_SPEAK -> {
                val words = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim() ?: ""
                if (words.isNotEmpty()) { appendText(words); build() }
                return
            }
            REQ_CAMERA, REQ_HAND_CAMERA -> {
                val f = cameraFile()
                Thread {
                    val b64 = try { ImageUtil.toBase64Jpeg(f.readBytes(), FeatureRequest.SCREENSHOT_SIDE) } catch (_: Exception) { null }
                    main.post {
                        if (isFinishing) return@post
                        if (b64 == null) { Toast.makeText(this, "The camera did not give a picture.", Toast.LENGTH_LONG).show(); return@post }
                        if (requestCode == REQ_CAMERA) { FeatureRequest.setDraftImage(this, b64); build() } else readHandwriting(b64)
                    }
                }.start()
                return
            }
            REQ_HAND_PICK -> {
                val uri = data?.data ?: return
                Thread {
                    val b64 = try {
                        contentResolver.openInputStream(uri)?.use { it.readBytes() }?.let { ImageUtil.toBase64Jpeg(it, FeatureRequest.SCREENSHOT_SIDE) }
                    } catch (_: Exception) { null }
                    main.post {
                        if (isFinishing) return@post
                        if (b64 == null) Toast.makeText(this, "That file is not a picture SINNOGRAM can read.", Toast.LENGTH_LONG).show()
                        else readHandwriting(b64)
                    }
                }.start()
                return
            }
        }
        if (requestCode != REQ_IMAGE) return
        val uri = data?.data ?: return
        Thread {
            val b64 = try {
                contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?.let { ImageUtil.toBase64Jpeg(it, FeatureRequest.SCREENSHOT_SIDE) }
            } catch (_: Exception) { null }
            main.post {
                if (isFinishing) return@post
                if (b64 == null) { Toast.makeText(this, "That file is not a picture SINNOGRAM can read.", Toast.LENGTH_LONG).show(); return@post }
                FeatureRequest.setDraftImage(this, b64)
                build()
            }
        }.start()
    }

    // [P004] A076: ⚙ – which input buttons show under "Your idea"
    private fun chooseInputs() {
        val ids = FeatureRequest.INPUTS
        val names = ids.map { FeatureRequest.inputLabel(it).replace("  ", " ") + "\n" + FeatureRequest.inputHint(it) }.toTypedArray()
        val on = ids.map { FeatureRequest.inputOn(this, it) }.toBooleanArray()
        AlertDialog.Builder(this).setTitle("How do you want to give your idea?")
            .setMultiChoiceItems(names, on) { _, i, v -> FeatureRequest.setInputOn(this, ids[i], v) }
            .setPositiveButton("Done") { _, _ -> build() }
            .setOnCancelListener { build() }
            .show()
    }

    // [P005] A076: the input buttons (and the voice note in the draft) under the text box
    private fun addInputButtons(card: LinearLayout) {
        val shown = FeatureRequest.INPUTS.filter { FeatureRequest.inputOn(this, it) }
        if (shown.isNotEmpty()) card.addView(muted("Or give it another way (⚙ chooses these buttons):"))
        shown.forEach { id ->
            val b = UiKit.button(this, FeatureRequest.inputLabel(id), primary = false) {
                when (id) {
                    FeatureRequest.IN_VOICE -> if (recorder != null) stopRecording(keep = true) else startRecording()
                    FeatureRequest.IN_SPEAK -> speak()
                    FeatureRequest.IN_PHOTO -> takePhoto(REQ_CAMERA)
                    FeatureRequest.IN_BROWSE -> pickPicture(REQ_IMAGE)
                    else -> chooseHandwriting()
                }
            }
            InfoMode.mark(b, "fr_in_$id")
            if (id == FeatureRequest.IN_VOICE) {
                recButton = b
                if (recorder != null) b.text = "⏹  Stop recording"
            }
            card.addView(b)
            if (id == FeatureRequest.IN_SPEAK) {
                val lang = Prefs(this).voiceInputLang
                val chip = muted("Voice language: ${VoiceLang.label(lang)}  (tap to change)")
                chip.setOnClickListener { pickVoiceLang() }
                InfoMode.mark(chip, "voice_input_lang")
                card.addView(chip)
            }
        }
        if (FeatureRequest.inputOn(this, FeatureRequest.IN_HAND)) handStatus = muted("").also { card.addView(it) }
        // the recorded voice note (shown even if the Voice note button was unticked later)
        val aud = FeatureRequest.draftAudio(this)
        if (aud.isNotEmpty()) {
            val sec = FeatureRequest.draftAudioSeconds(this)
            card.addView(UiKit.label(this, "🎤 Voice note ${FeatureRequest.audioTime(sec)} · ${aud.length * 3 / 4 / 1024} KB – it is sent with your idea", 0.9f, true))
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(UiKit.button(this, "▶  Play", primary = false) { play(aud) },
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = UiKit.dp(this@FeatureRequestActivity, 6) })
            row.addView(UiKit.button(this, "✖  Remove", primary = false) {
                stopPlaying(); FeatureRequest.setDraftAudio(this, "", 0); build()
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            card.addView(row)
        }
    }

    private fun appendText(words: String) {
        val cur = FeatureRequest.draftText(this).trimEnd()
        val next = (if (cur.isEmpty()) words else "$cur $words").take(FeatureRequest.MAX_TEXT)
        FeatureRequest.setDraftText(this, next)
    }

    // Voice language for Speak to text: Swahili, English, or Automatic
    private fun pickVoiceLang() {
        val keys = VoiceLang.CHOICES
        val labels = keys.map { VoiceLang.label(it) }.toTypedArray()
        val cur = keys.indexOf(Prefs(this).voiceInputLang).coerceAtLeast(0)
        AlertDialog.Builder(this).setTitle("Voice input language")
            .setSingleChoiceItems(labels, cur) { d, i ->
                Prefs(this).voiceInputLang = keys[i]
                d.dismiss()
                build()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // [P006] A076: Speak to text – Android's own speech typing
    private fun speak() {
        try {
            startActivityForResult(
                VoiceLang.intent(Prefs(this).voiceInputLang, "Say your idea"),
                REQ_SPEAK
            )
        } catch (_: Exception) {
            Toast.makeText(this, "Speech typing is not available on this phone. Use the microphone on the keyboard instead.", Toast.LENGTH_LONG).show()
        }
    }

    // [P007] A076: camera (full-size picture through the app's file provider) and picture picker
    private fun cameraFile(): File = File(File(cacheDir, "share").apply { mkdirs() }, "idea_camera.jpg")

    private fun takePhoto(req: Int) {
        try {
            val f = cameraFile(); if (f.exists()) f.delete()
            val uri = androidx.core.content.FileProvider.getUriForFile(this, "$packageName.files", f)
            startActivityForResult(Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE).apply {
                putExtra(android.provider.MediaStore.EXTRA_OUTPUT, uri)
                addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }, req)
        } catch (_: Exception) { Toast.makeText(this, "No camera app found.", Toast.LENGTH_LONG).show() }
    }

    private fun pickPicture(req: Int) {
        try {
            startActivityForResult(Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "image/*"; addCategory(Intent.CATEGORY_OPENABLE)
            }, req)
        } catch (_: Exception) { Toast.makeText(this, "No app to pick a picture.", Toast.LENGTH_LONG).show() }
    }

    // [P008] A076: Voice note – record with the microphone (asks for permission the first time)
    private fun startRecording() {
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), REQ_MIC); return
        }
        stopPlaying()
        try {
            val f = File(cacheDir, "idea_voice.m4a"); if (f.exists()) f.delete()
            @Suppress("DEPRECATION")
            val r = if (android.os.Build.VERSION.SDK_INT >= 31) MediaRecorder(this) else MediaRecorder()
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(32000)
            r.setAudioSamplingRate(16000)
            r.setOutputFile(f.absolutePath)
            r.prepare(); r.start()
            recorder = r; recFile = f; recStart = System.currentTimeMillis()
            main.post(tick)
        } catch (_: Exception) {
            recorder = null
            Toast.makeText(this, "Could not start recording.", Toast.LENGTH_LONG).show()
        }
    }

    private fun stopRecording(keep: Boolean) {
        val r = recorder ?: return
        recorder = null
        main.removeCallbacks(tick)
        val sec = ((System.currentTimeMillis() - recStart) / 1000).toInt().coerceAtMost(FeatureRequest.MAX_AUDIO_SECONDS)
        val ok = try { r.stop(); true } catch (_: Exception) { false }
        try { r.release() } catch (_: Exception) { }
        val f = recFile
        if (keep && ok && f != null && f.exists() && sec >= 1) {
            val b64 = try { Base64.encodeToString(f.readBytes(), Base64.NO_WRAP) } catch (_: Exception) { "" }
            if (b64.isNotEmpty()) FeatureRequest.setDraftAudio(this, b64, sec)
        } else if (keep) Toast.makeText(this, "The recording was too short.", Toast.LENGTH_SHORT).show()
        try { f?.delete() } catch (_: Exception) { }
        if (!isFinishing) build()
    }

    private fun play(b64: String) {
        stopPlaying()
        try {
            val f = File(cacheDir, "idea_play.m4a")
            f.writeBytes(Base64.decode(b64, Base64.NO_WRAP))
            player = MediaPlayer().apply {
                setDataSource(f.absolutePath); prepare(); start()
                setOnCompletionListener { stopPlaying() }
            }
        } catch (_: Exception) { Toast.makeText(this, "Could not play the voice note.", Toast.LENGTH_SHORT).show() }
    }

    private fun stopPlaying() {
        try { player?.stop() } catch (_: Exception) { }
        try { player?.release() } catch (_: Exception) { }
        player = null
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQ_MIC) return
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) startRecording()
        else Toast.makeText(this, "SINNOGRAM needs the microphone to record a voice note.", Toast.LENGTH_LONG).show()
    }

    override fun onPause() {
        super.onPause()
        if (recorder != null) stopRecording(keep = true)
        stopPlaying()
    }

    // [P009] A076: Handwriting to text – photo of paper, a picture, or writing with your finger; the AI reads it
    private fun chooseHandwriting() {
        if (handBusy) return
        val opts = arrayOf("📷  Photo of the paper", "🖼  Pick a picture", "✍  Write with your finger")
        AlertDialog.Builder(this).setTitle("Handwriting to text")
            .setItems(opts) { _, i ->
                when (i) { 0 -> takePhoto(REQ_HAND_CAMERA); 1 -> pickPicture(REQ_HAND_PICK); else -> fingerPad() }
            }.setNegativeButton("Cancel", null).show()
    }

    private fun fingerPad() {
        val pad = InkPad(this)
        val h = (resources.displayMetrics.heightPixels * 0.45f).toInt()
        pad.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, h)
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val p = UiKit.dp(this@FeatureRequestActivity, 12)
            setPadding(p, p / 2, p, 0)
            addView(muted("Write with your finger. Big, clear letters read best."))
            addView(pad)
        }
        val dlg = AlertDialog.Builder(this).setTitle("Write your idea").setView(wrap)
            .setPositiveButton("Read it", null)
            .setNeutralButton("Clear", null)
            .setNegativeButton("Cancel", null).create()
        dlg.setOnShowListener {
            dlg.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener { pad.clear() }
            dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val b64 = pad.toBase64()
                if (b64 == null) Toast.makeText(this, "Write something first.", Toast.LENGTH_SHORT).show()
                else { dlg.dismiss(); readHandwriting(b64) }
            }
        }
        dlg.show()
    }

    private fun readHandwriting(b64: String) {
        if (handBusy) return
        handBusy = true
        handStatus?.text = "✍ Reading the handwriting…"
        handStatus?.setTextColor(UiKit.GREEN_DARK)
        Thread {
            val res: Pair<Boolean, String> = try {
                val system = "You read handwriting. Write out exactly the words that are handwritten in the picture, in the " +
                    "same language, as plain text. Do not add, explain or translate anything. If there is no readable " +
                    "writing, answer only: NO_TEXT"
                val (_, t) = AiClient.askWithFallback(Prefs(applicationContext), system,
                    listOf(AiClient.Msg("user", "Read the handwriting in this picture.", listOf(b64))))
                val clean = t.trim()
                if (clean.isEmpty() || clean.contains("NO_TEXT")) Pair(false, "No readable handwriting was found. Try again with bigger letters or more light.")
                else Pair(true, clean)
            } catch (e: Exception) {
                Pair(false, "Could not read it: the AI did not answer. Check ⚙ Settings → AI setup (an API key is needed), then try again.")
            }
            main.post {
                handBusy = false
                if (isFinishing) return@post
                if (res.first) {
                    appendText(res.second); build()
                    handStatus?.text = "✍ Added to your idea – check the words and correct them if needed."
                    handStatus?.setTextColor(UiKit.GREEN_DARK)
                } else {
                    handStatus?.text = res.second
                    handStatus?.setTextColor(0xFFB91C1C.toInt())
                }
            }
        }.start()
    }

    // A076: a simple white drawing pad for the finger (black ink)
    class InkPad(ctx: Context) : View(ctx) {   // A093: also used by IdeaInputActivity
        private val paint = Paint().apply {
            color = Color.BLACK; style = Paint.Style.STROKE; strokeWidth = 8f * ctx.resources.displayMetrics.density / 2f
            isAntiAlias = true; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        }
        private val path = Path()
        private var drawn = false
        init { setBackgroundColor(Color.WHITE) }
        override fun onDraw(canvas: Canvas) { super.onDraw(canvas); canvas.drawPath(path, paint) }
        override fun onTouchEvent(e: MotionEvent): Boolean {
            parent?.requestDisallowInterceptTouchEvent(true)
            when (e.action) {
                MotionEvent.ACTION_DOWN -> path.moveTo(e.x, e.y)
                MotionEvent.ACTION_MOVE -> { path.lineTo(e.x, e.y); drawn = true }
                MotionEvent.ACTION_UP -> { path.lineTo(e.x, e.y); drawn = true; performClick() }
            }
            invalidate(); return true
        }
        override fun performClick(): Boolean = super.performClick()
        fun clear() { path.reset(); drawn = false; invalidate() }
        fun toBase64(): String? {
            if (!drawn || width <= 0 || height <= 0) return null
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp); c.drawColor(Color.WHITE); c.drawPath(path, paint)
            val out = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 85, out)
            return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        }
    }
}

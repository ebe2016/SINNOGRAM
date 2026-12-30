/*
 * File: PhotoSound.kt
 * Purpose: SIN-A28 (B18) – the two sounds and the voice of the photo reminder.
 * What it does: Makes the sounds itself, exactly as in the approved drawing SINNOGRAM_PHOTO_REMINDER_ver004: two short high beeps
 *               (phone locked) and one long deep tone (phone open). The voice is the phone's own: Swahili when the phone has it,
 *               otherwise English. Nothing leaves the phone. The sounds follow the phone's notification volume; only
 *               "Ring anyway" uses the alarm volume.
 * Created: 2026-12-30 (B18)
 */
package tz.sinnovate.messenger

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

object PhotoSound {
    private const val RATE = 22_050
    private val main = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null

    // frequency, start, length, loudness
    private class Note(val hz: Double, val at: Double, val len: Double, val vol: Double)
    private val BEEP = listOf(Note(1175.0, 0.0, 0.14, 0.35), Note(1175.0, 0.24, 0.14, 0.35))
    private val DEEP = listOf(Note(196.0, 0.0, 0.9, 0.5), Note(392.0, 0.0, 0.7, 0.22), Note(588.0, 0.0, 0.45, 0.1))

    private fun make(notes: List<Note>): ShortArray {
        val out = DoubleArray(((notes.maxOf { it.at + it.len } + 0.05) * RATE).toInt())
        for (n in notes) {
            val from = (n.at * RATE).toInt(); val size = (n.len * RATE).toInt()
            for (k in 0 until size) {
                if (from + k >= out.size) break
                val t = k.toDouble() / RATE
                val loud = if (t < 0.015) n.vol * t / 0.015 else n.vol * (0.001 / n.vol).pow((t - 0.015) / (n.len - 0.015))
                out[from + k] += loud * sin(2 * PI * n.hz * t)
            }
        }
        return ShortArray(out.size) { (out[it].coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort() }
    }

    private fun attrs(alarm: Boolean) = AudioAttributes.Builder()
        .setUsage(if (alarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_NOTIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()

    // Plays and returns its length in milliseconds
    private fun play(notes: List<Note>, alarm: Boolean): Long {
        return try {
            val pcm = make(notes)
            val t = AudioTrack.Builder().setAudioAttributes(attrs(alarm))
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(pcm.size * 2).build()
            t.write(pcm, 0, pcm.size)
            t.play()
            val ms = pcm.size * 1000L / RATE
            main.postDelayed({ try { t.release() } catch (_: Exception) { } }, ms + 400)
            ms
        } catch (_: Exception) { 0L }
    }

    fun play(ctx: Context, s: PhotoReminderRules.Sound, count: Int, swahili: Boolean, alarm: Boolean) {
        if (s == PhotoReminderRules.Sound.NONE) return
        // the phone may be asleep: keep it awake until the voice has finished
        try {
            (ctx.getSystemService(Context.POWER_SERVICE) as PowerManager)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "sinnogram:photo-reminder").acquire(20_000L)
        } catch (_: Exception) { }
        when (s) {
            PhotoReminderRules.Sound.DEEP -> play(DEEP, alarm)
            PhotoReminderRules.Sound.BEEP -> play(BEEP, alarm)
            PhotoReminderRules.Sound.VOICE -> speak(ctx, count, swahili, alarm)
            else -> { val ms = play(BEEP, alarm); main.postDelayed({ speak(ctx, count, swahili, alarm) }, ms + 250) }
        }
    }

    private fun speak(ctx: Context, count: Int, swahili: Boolean, alarm: Boolean) {
        quiet()
        var e: TextToSpeech? = null
        e = TextToSpeech(ctx.applicationContext) { st ->
            main.post {
                val v = e
                if (v == null || st != TextToSpeech.SUCCESS || tts !== v) return@post
                val sw = if (!swahili) null else listOf(Locale("sw", "TZ"), Locale("sw", "KE"), Locale("sw")).firstOrNull {
                    try { v.isLanguageAvailable(it) >= TextToSpeech.LANG_AVAILABLE } catch (_: Exception) { false }
                }
                try { v.language = sw ?: Locale.ENGLISH; v.setAudioAttributes(attrs(alarm)) } catch (_: Exception) { }
                v.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) {}
                    override fun onDone(id: String?) { main.post { if (tts === v) quiet() } }
                    @Deprecated("old") override fun onError(id: String?) { main.post { if (tts === v) quiet() } }
                })
                v.speak(PhotoReminderRules.say(count, sw != null), TextToSpeech.QUEUE_FLUSH, null, "photo-reminder")
            }
        }
        tts = e
    }

    // Stop the voice (the phone was unlocked, or Later was pressed)
    fun quiet() {
        val v = tts ?: return
        tts = null
        try { v.stop(); v.shutdown() } catch (_: Exception) { }
    }
}

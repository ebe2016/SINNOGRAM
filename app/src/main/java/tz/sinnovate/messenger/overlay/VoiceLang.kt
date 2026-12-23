/*
 * File: VoiceLang.kt
 * Purpose: Voice-input language for Smart Reply Studio and Suggest a feature.
 * What it does: The owner chooses Swahili, English, or Automatic. The choice is stored in Prefs.
 *               apply() puts the matching extras on Android's ACTION_RECOGNIZE_SPEECH intent
 *               (Google's speech dialog). Automatic asks the recogniser to accept Swahili or English.
 *               The Google dialog's own language label is drawn by Google and may still show the
 *               phone's Google speech language; the extras below are what SINNOGRAM requests.
 * Created: 2026-12-23
 */
package tz.sinnovate.messenger

import android.content.Intent
import android.os.Build
import android.speech.RecognizerIntent

object VoiceLang {
    const val SW = "sw"
    const val EN = "en"
    const val AUTO = "auto"
    const val SW_TAG = "sw-TZ"
    const val EN_TAG = "en-US"
    val CHOICES = listOf(SW, EN, AUTO)

    fun clean(v: String?): String = when (v) {
        SW, EN, AUTO -> v
        else -> AUTO
    }

    fun label(v: String): String = when (clean(v)) {
        SW -> "Swahili"
        EN -> "English"
        else -> "Automatic"
    }

    fun shortLabel(v: String): String = when (clean(v)) {
        SW -> "SW"
        EN -> "EN"
        else -> "Auto"
    }

    fun prompt(choice: String, fallback: String): String = when (clean(choice)) {
        SW -> "Sema kwa Kiswahili"
        EN -> "Speak in English"
        else -> fallback
    }

    // Hidden extra used by Google's recogniser for a second language. Harmless if ignored.
    const val EXTRA_ADDITIONAL_LANGUAGES = "android.speech.extra.EXTRA_ADDITIONAL_LANGUAGES"

    fun apply(intent: Intent, choice: String, sdk: Int = Build.VERSION.SDK_INT) {
        val c = clean(choice)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        when (c) {
            SW -> {
                intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, SW_TAG)
                intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, SW_TAG)
            }
            EN -> {
                intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, EN_TAG)
                intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, EN_TAG)
            }
            else -> {
                // Start from Swahili so a Tanzania phone whose Google default is English (US)
                // still hears Kiswahili, and ask the recogniser to detect / switch to English.
                intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, SW_TAG)
                intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, SW_TAG)
                intent.putExtra(EXTRA_ADDITIONAL_LANGUAGES, arrayOf(EN_TAG, SW_TAG, "sw", "en"))
                if (sdk >= 34) {
                    val allowed = arrayListOf(SW_TAG, EN_TAG, "sw-KE", "en-GB", "sw", "en")
                    intent.putExtra(RecognizerIntent.EXTRA_ENABLE_LANGUAGE_DETECTION, true)
                    intent.putStringArrayListExtra(RecognizerIntent.EXTRA_LANGUAGE_DETECTION_ALLOWED_LANGUAGES, allowed)
                    intent.putExtra(RecognizerIntent.EXTRA_ENABLE_LANGUAGE_SWITCH, RecognizerIntent.LANGUAGE_SWITCH_BALANCED)
                    intent.putStringArrayListExtra(RecognizerIntent.EXTRA_LANGUAGE_SWITCH_ALLOWED_LANGUAGES, allowed)
                }
            }
        }
    }

    fun intent(choice: String, fallbackPrompt: String): Intent =
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).also {
            apply(it, choice)
            it.putExtra(RecognizerIntent.EXTRA_PROMPT, prompt(choice, fallbackPrompt))
            it.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
}

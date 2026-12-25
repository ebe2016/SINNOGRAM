/*
 * File: AppVersion.kt
 * Purpose: The version label shown in the app (A017 … A100, then B01 … B99, C01 … Z99) and how it maps to
 *          Android's versionCode.
 * What it does: Turns a release tag or version name into a number that only ever grows:
 *               A-series keeps three digits (A017 = 17, A099 = 99, A100 = 100).
 *               From B01 the letter series uses two digits: letter index * 999 + the number
 *               (B01 = 1000, B02 = 1001, B99 = 1098, C01 = 1999, Z99 = 25973).
 *               Older releases named ver017 are still understood (ver017 = 17), so A018 is newer than
 *               ver017 for both new and old copies of the app. A100 stays readable so B01 installs over it.
 * Created: 2026-12-06 (A018)
 * Changed: 2026-12-25 (B01): after A099 the next names are B01, B02 … B99, then C01.
 */
package tz.sinnovate.messenger

import android.content.Context

object AppVersion {

    // Historical A-series: A017 … A100 (three digits). Kept so installed copies and A100 stay comparable.
    private val aForm = Regex("^A(\\d{3})$", RegexOption.IGNORE_CASE)
    // New series from B01: two digits, B01 … B99, then C01 … Z99. B001 is accepted as the same as B01.
    private val laterForm = Regex("^([B-Z])(\\d{2})$", RegexOption.IGNORE_CASE)
    private val laterLegacyForm = Regex("^([B-Z])(\\d{3})$", RegexOption.IGNORE_CASE)
    private val legacyForm = Regex("^ver(\\d+)$", RegexOption.IGNORE_CASE)

    // "A018" -> 18, "A100" -> 100, "B01" -> 1000, "B02" -> 1001, "C01" -> 1999, "ver017" -> 17;
    // anything else: the first number in the text (0 if none)
    fun code(tag: String): Int {
        val t = tag.trim()
        aForm.matchEntire(t)?.let { m ->
            val n = m.groupValues[1].toInt()
            return if (n in 1..999) n else 0
        }
        laterForm.matchEntire(t)?.let { m ->
            return laterCode(m.groupValues[1], m.groupValues[2].toInt())
        }
        laterLegacyForm.matchEntire(t)?.let { m ->
            val n = m.groupValues[2].toInt()
            // Old docs used B001 … Z999. B001 maps to the same code as B01 so a leftover tag is not read as 1.
            return if (n in 1..999) laterCode(m.groupValues[1], n) else 0
        }
        legacyForm.matchEntire(t)?.let { return it.groupValues[1].toIntOrNull() ?: 0 }
        return Regex("(\\d+)").find(t)?.value?.toIntOrNull() ?: 0
    }

    private fun laterCode(letter: String, n: Int): Int {
        if (n < 1) return 0
        val idx = letter.uppercase()[0] - 'A'
        return idx * 999 + n
    }

    // 18 -> "A018", 99 -> "A099", 100 -> "A100", 1000 -> "B01", 1001 -> "B02", 1999 -> "C01"
    fun label(code: Int): String {
        if (code <= 0) return "A000"
        if (code <= 999) return "A" + code.toString().padStart(3, '0')
        val idx = ((code - 1) / 999).coerceAtMost(25)
        val n = code - idx * 999
        val letter = 'A' + idx
        return if (letter == 'A') "A" + n.toString().padStart(3, '0')
        else letter.toString() + n.toString().padStart(if (n <= 99) 2 else 3, '0')
    }

    @Suppress("DEPRECATION")
    fun installedCode(ctx: Context): Int = try {
        val info = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
        if (android.os.Build.VERSION.SDK_INT >= 28) info.longVersionCode.toInt() else info.versionCode
    } catch (_: Exception) { 0 }

    // What the screens show: A017, A099, A100, B01, …
    fun installedLabel(ctx: Context): String = label(installedCode(ctx))
}

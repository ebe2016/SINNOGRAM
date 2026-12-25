/*
 * File: AppVersion.kt
 * Purpose: The version label shown in the app (A017 … A100, then B01 … B99, C01 … Z99) and how it maps to
 *          Android's versionCode.
 * What it does: Turns a release tag or version name into a number that only ever grows:
 *               letter index * 999 + the number (A017 = 17, A100 = 100, B01 = 1000, B99 = 1098, C01 = 1998).
 *               The release tag on GitHub keeps three digits (B01 is tagged B001), because copies up to
 *               A100 understand only three digits. Both forms give the same number here.
 *               Older releases named ver017 are still understood (ver017 = 17), so A018 is newer than
 *               ver017 for both new and old copies of the app.
 * Created: 2026-12-06 (A018); two digits after the letter from B01 (2026-12-25, Ismail)
 */
package tz.sinnovate.messenger

import android.content.Context

object AppVersion {

    private val letterForm = Regex("^([A-Za-z])(\\d{2,3})$")
    private val legacyForm = Regex("^ver(\\d+)$", RegexOption.IGNORE_CASE)

    // "A018" -> 18, "B01" and "B001" -> 1000, "ver017" -> 17; anything else: the first number in the text (0 if none)
    fun code(tag: String): Int {
        val t = tag.trim()
        letterForm.matchEntire(t)?.let { m ->
            val idx = m.groupValues[1].uppercase()[0] - 'A'
            val n = m.groupValues[2].toInt()
            return idx * 999 + n
        }
        legacyForm.matchEntire(t)?.let { return it.groupValues[1].toIntOrNull() ?: 0 }
        return Regex("(\\d+)").find(t)?.value?.toIntOrNull() ?: 0
    }

    // 18 -> "A018", 1000 -> "B01", 1098 -> "B99", 1998 -> "C01"
    fun label(code: Int): String {
        if (code <= 0) return "A000"
        val idx = ((code - 1) / 999).coerceAtMost(25)
        val n = code - idx * 999
        return ('A' + idx).toString() + n.toString().padStart(if (idx == 0) 3 else 2, '0')
    }

    @Suppress("DEPRECATION")
    fun installedCode(ctx: Context): Int = try {
        val info = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
        if (android.os.Build.VERSION.SDK_INT >= 28) info.longVersionCode.toInt() else info.versionCode
    } catch (_: Exception) { 0 }

    // What the screens show: A017, A018, …
    fun installedLabel(ctx: Context): String = label(installedCode(ctx))
}

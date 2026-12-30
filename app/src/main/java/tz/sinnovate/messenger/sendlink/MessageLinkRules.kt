/*
 * File: MessageLinkRules.kt
 * Purpose: SIN-A30 (B19) – the rules of the link with which SVT hands SINNOGRAM a message: sinnogram://send-message?m=...
 * What it does: Any app or web page can open such a link, so nothing in it is trusted. parse() takes only one form of link, one valid
 *               phone number and a text up to MAX_TEXT; everything else is refused with plain words, and a text that is too long is
 *               refused, never cut. clean() takes out signs nobody can see, so that the words on the screen are the words that go.
 *               verdict() says after a try whether WhatsApp took the message, did not, or nobody can tell; only the first is "sent".
 *               FORM OF THE LINK: after m= stands, in Base64 for addresses (as SvtLink.pack), a text whose first line is
 *               "To: +255700000001" and whose other lines are the message.
 *               Pure Kotlin, no Android calls. Runs in tools/kotlin-checks/MessageLinkCheck.kt.
 * Created: 2026-12-30 (B19)
 */
package tz.sinnovate.messenger

import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

object MessageLinkRules {

    const val SCHEME = "sinnogram"
    const val HOST = "send-message"
    const val TO = "To: "
    const val MAX_TEXT = 1500
    const val MAX_LINK = 12_000
    const val MAX_WAITING = 10

    // Exactly one of the two is filled: error == "" means number and text may be shown
    data class Parsed(val number: String, val text: String, val error: String)

    enum class Verdict { SENT, NOT_SENT, UNSURE }

    private const val B64 = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"
    private val LINK = Regex("^sinnogram://send-message/?\\?m=([A-Za-z0-9_-]+)$")

    private fun no(why: String) = Parsed("", "", why)

    // [P001] The whole link
    fun parse(link: String?): Parsed {
        val s = link?.trim().orEmpty()
        if (s.length > MAX_LINK) return no("The link is too long.")
        val m = LINK.find(s) ?: return no("The link has no message in it, or it is damaged.")
        val body = unpack(m.groupValues[1]) ?: return no("The link is damaged and cannot be read.")
        val first = body.substringBefore('\n').trimEnd('\r')
        if (!first.startsWith(TO)) return no("The link does not say whom the message is for.")
        val number = number(first.substring(TO.length))
        if (number.isEmpty()) return no("The phone number in the link is not a valid number.")
        val text = clean(body.substringAfter('\n', ""))
        if (text.isEmpty()) return no("The link has no words to send.")
        if (text.length > MAX_TEXT) return no("The message has ${text.length} characters. The most is $MAX_TEXT.")
        return Parsed(number, text, "")
    }

    // [P002] One number as +255700000001, or "" when it is not one. Letters or two numbers are refused, not repaired
    fun number(raw: String): String {
        val s = raw.trim()
        if (!Regex("^\\+?[0-9][0-9 ().-]*$").matches(s) || s.startsWith("+0")) return ""
        val n = GroupShareFormat.normalizeNumber(s)
        val d = n.drop(1)
        return when {
            d.length !in 8..15 || d.startsWith("0") -> ""
            d.startsWith("255") && d.length != 12 -> ""
            else -> n
        }
    }

    // +255 700 000 001: easier to compare with the eye
    fun show(number: String): String {
        val d = number.removePrefix("+")
        if (d.length <= 9) return number
        return "+" + d.dropLast(9) + " " + d.takeLast(9).chunked(3).joinToString(" ")
    }

    // [P003] No hidden signs: controls, zero width, signs that turn the direction of the words; at most one empty line in a row
    fun clean(text: String): String = text.replace("\r\n", "\n").replace('\r', '\n').replace('\t', ' ')
        .filter { c ->
            c == '\n' || !(c.isISOControl() || c == '\u00AD' || c == '\u061C' || c in '\u200B'..'\u200C' || c in '\u200E'..'\u200F' ||
                c in '\u2028'..'\u202E' || c in '\u2060'..'\u206F' || c == '\uFEFF' || c == '\u3164' || c in '\uFFF9'..'\uFFFB')
        }
        .replace(Regex("[ \\u00A0]+\\n"), "\n").replace(Regex("\\n{3,}"), "\n\n").trim()

    // Base64 for addresses, strictly: a wrong sign, a wrong length or words that are not UTF-8 give null
    fun unpack(s: String): String? {
        if (s.length % 4 == 1) return null
        val out = ByteArray(s.length * 6 / 8)
        var bits = 0; var have = 0; var at = 0
        for (c in s) {
            val v = B64.indexOf(c)
            if (v < 0) return null
            bits = ((bits shl 6) or v) and 0xFFFFFF; have += 6
            if (have >= 8) { have -= 8; out[at++] = ((bits shr have) and 0xFF).toByte() }
        }
        return try {
            Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(out)).toString()
        } catch (_: Exception) { null }
    }

    // [P004] Did it go? pressed = Send was pressed; box = what stands in WhatsApp's message box now (null: cannot be seen);
    //        lastMine = the last message on your side of the open chat (null: cannot be seen)
    fun verdict(pressed: Boolean, box: String?, lastMine: String?, text: String): Verdict {
        val t = flat(text)
        val stillThere = box != null && flat(box).let { it.isNotEmpty() && (it == t || (it.length >= 20 && t.startsWith(it)) || it.startsWith(t)) }
        val shown = lastMine != null && flat(lastMine).let { it.isNotEmpty() && (it == t || (it.length >= 40 && t.startsWith(it.take(40)))) }
        return when {
            stillThere -> Verdict.NOT_SENT
            pressed && box != null -> Verdict.SENT
            pressed -> if (shown) Verdict.SENT else Verdict.UNSURE
            shown -> Verdict.UNSURE        // the same words stand in the chat, but this try did not press Send
            else -> Verdict.NOT_SENT
        }
    }

    // WhatsApp shows *bold* and _italic_ without the signs
    private fun flat(s: String) = s.replace(Regex("[*_~`]"), "").replace(Regex("\\s+"), " ").trim()
}

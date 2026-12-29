/*
 * File: SvtLink.kt
 * Purpose: B12 (IN-186, IN-188) – hand a WhatsApp group that was read in SINNOGRAM straight to SVT.
 * What it does: Builds the address of SVT's page "Add a WhatsApp group" with the share text
 *               (GroupShareFormat) packed after the # sign. What stands after # is read by the
 *               page on the phone only: the browser never sends it to a server. SVT fills its form
 *               from it and the consultant checks the list there before anything is saved.
 *               The addresses of SVT and of the questionnaire are fixed here, so the list can go to these two and nowhere else.
 *               Pure Kotlin, no Android calls.
 * Created: 2026-12-29 (B12)
 */
package tz.sinnovate.messenger

object SvtLink {

    // The one place a group may be sent to by "Send to SVT"
    const val BASE = "https://svt-erp.jh.frappe.cloud/svt/support"
    const val PAGE = "wagnew"

    // B16: the questionnaire of company registration takes the same list after #g=
    const val QUESTIONNAIRE = "https://link.svt.ac.tz/dodoso-kampuni"

    // The link SVT's button uses to open this tool: sinnogram://group-info
    const val SCHEME = "sinnogram"
    const val HOST = "group-info"

    private const val B64 = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    // Base64 for web addresses (- and _ in place of + and /, no = at the end)
    fun pack(text: String): String {
        val b = text.toByteArray(Charsets.UTF_8)
        val out = StringBuilder((b.size * 4 + 2) / 3)
        var i = 0
        while (i < b.size) {
            val b0 = b[i].toInt() and 0xFF
            val b1 = if (i + 1 < b.size) b[i + 1].toInt() and 0xFF else -1
            val b2 = if (i + 2 < b.size) b[i + 2].toInt() and 0xFF else -1
            out.append(B64[b0 shr 2])
            out.append(B64[((b0 and 0x03) shl 4) or (if (b1 >= 0) b1 shr 4 else 0)])
            if (b1 >= 0) out.append(B64[((b1 and 0x0F) shl 2) or (if (b2 >= 0) b2 shr 6 else 0)])
            if (b2 >= 0) out.append(B64[b2 and 0x3F])
            i += 3
        }
        return out.toString()
    }

    fun address(groupName: String, members: List<GroupShareFormat.Member>): String =
        BASE + "#" + PAGE + "=" + pack(GroupShareFormat.text(groupName, members))

    fun questionnaire(groupName: String, members: List<GroupShareFormat.Member>): String =
        QUESTIONNAIRE + "#g=" + pack(GroupShareFormat.text(groupName, members))
}

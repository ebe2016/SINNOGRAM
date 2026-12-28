/*
 * File: MessageLogRules.kt
 * Purpose: The rules of the message log (SIN-A15), without a phone: is this WhatsApp's "message was deleted" line, and which
 *          kept message does it belong to.
 * What it does: WhatsApp keeps a deleted message's place in the notification and replaces its words. The kept message is found by
 *               its time; when the time differs, only if exactly one message of that sender has disappeared. Otherwise nothing
 *               is guessed. Checked by tools/kotlin-checks/MessageLogCheck.kt and tools/test_message_log_b10.py.
 * Created: 2026-12-28 (B10)
 */
package tz.sinnovate.messenger

object MessageLogRules {
    data class Line(val sender: String, val text: String, val time: Long)
    data class Kept(val id: Long, val sender: String, val text: String, val time: Long, val deletedAt: Long)

    val KEEP_DAYS = listOf(30, 90, 365)
    const val DAY_MS = 86_400_000L

    // The whole line, as WhatsApp writes it (English and Swahili), never a message that only talks about deleting
    private val DELETED = Regex("^(this message was deleted|you deleted this message|this message was deleted by admin.{0,80}|" +
        "ujumbe huu (umefutwa|ulifutwa)( na msimamizi.{0,80})?|(umefuta|ulifuta) ujumbe huu)[.!]?$", RegexOption.IGNORE_CASE)

    fun isDeleted(text: String): Boolean = DELETED.matches(text.replace("\uD83D\uDEAB", "").replace("\u200E", "").trim())

    fun keepDays(v: Int): Int = if (v in KEEP_DAYS) v else 90
    fun cutoff(now: Long, days: Int): Long = now - keepDays(days) * DAY_MS

    /** The kept message that was deleted, or null when it cannot be known for certain. shown = the notification now. */
    fun match(gone: Line, kept: List<Kept>, shown: List<Line>): Kept? {
        val mine = kept.filter { it.sender == gone.sender && !isDeleted(it.text) }
        mine.filter { it.time == gone.time }.let { if (it.isNotEmpty()) return it.singleOrNull() }
        val oldest = shown.minOfOrNull { it.time } ?: return null
        val still = shown.filter { !isDeleted(it.text) }.map { it.time to it.text }.toSet()
        return mine.filter { it.deletedAt == 0L && it.time in oldest..gone.time && (it.time to it.text) !in still }.singleOrNull()
    }
}

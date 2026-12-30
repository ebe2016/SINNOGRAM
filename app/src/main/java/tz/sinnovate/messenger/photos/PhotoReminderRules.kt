/*
 * File: PhotoReminderRules.kt
 * Purpose: SIN-A28 (B18) – the plain rules of the photo reminder, without Android, so that they can be checked without a phone.
 * What it does: When the next reminder is due (every so many minutes inside the day, or at chosen times), whether photos that come
 *               together make one sound, which sound fits (locked, open, silent phone, quiet hours, a call), the words the voice says,
 *               and which things in a WhatsApp chat are a photo that may be opened (never a "view once" photo, a video or a sticker).
 *               Checked by tools/kotlin-checks/PhotoReminderCheck.kt.
 * Created: 2026-12-30 (B18)
 */
package tz.sinnovate.messenger

object PhotoReminderRules {

    const val TOGETHER_MS = 2 * 60_000L      // photos within two minutes make one sound
    const val REPEAT_MIN = 5
    const val MAX_REPEATS = 3
    const val MAX_TRIES = 3
    const val DAY = 24 * 60

    val EVERY = listOf(30, 60, 120, 180)
    fun everyLabel(min: Int): String = when { min < 60 -> "$min min"; min == 60 -> "1 hour"; else -> "${min / 60} hours" }

    // one chat with photos that could not be read
    data class Item(val key: String, val name: String, val pkg: String, val group: Boolean, val time: Long, val count: Int, val tries: Int = 0)

    fun total(list: List<Item>): Int = list.sumOf { it.count }

    // Is this a photo we did not know about? (the same photo is looked for more than once while a reply is written)
    fun isNew(list: List<Item>, key: String, time: Long): Boolean = list.none { it.key == key && it.time >= time }

    fun add(list: List<Item>, n: Item): List<Item> {
        val old = list.firstOrNull { it.key == n.key }
        val one = if (old == null) n else n.copy(time = maxOf(old.time, n.time), count = maxOf(old.count, n.count), tries = if (n.time > old.time) 0 else old.tries)
        return list.filter { it.key != n.key } + one
    }

    // ---- times ----

    // from = until means the whole day; a window may cross midnight; the last minute still counts
    fun inWindow(now: Int, from: Int, until: Int): Boolean = when {
        from == until -> true
        from < until -> now in from..until
        else -> now >= from || now <= until
    }

    fun parseTimes(s: String): List<Int> = s.split(",").mapNotNull {
        val m = Regex("^(\\d{1,2}):(\\d{2})$").find(it.trim()) ?: return@mapNotNull null
        val h = m.groupValues[1].toInt(); val mi = m.groupValues[2].toInt()
        if (h in 0..23 && mi in 0..59) h * 60 + mi else null
    }.distinct().sorted()

    fun timesText(list: List<Int>): String = list.distinct().sorted().joinToString(",") { "%02d:%02d".format(it / 60, it % 60) }

    // Minutes from now until the next reminder. sinceLast = minutes since the last one.
    fun nextIn(now: Int, sinceLast: Int, every: Int, times: List<Int>, from: Int, until: Int): Int {
        if (times.isNotEmpty()) return times.minOf { t -> ((t - now + DAY) % DAY).let { if (it == 0) DAY else it } }
        val wait = (every - sinceLast.coerceAtLeast(0)).coerceAtLeast(1)
        if (inWindow((now + wait) % DAY, from, until)) return wait
        return ((from - now + DAY) % DAY).let { if (it == 0) DAY else it }
    }

    fun repeats(on: Boolean, done: Int, locked: Boolean): Boolean = on && locked && done < MAX_REPEATS

    fun ringsOnArrival(now: Long, lastArrivalRing: Long): Boolean = now - lastArrivalRing >= TOGETHER_MS || now < lastArrivalRing

    // ---- which sound ----

    enum class Sound { NONE, BEEP, VOICE, BEEP_VOICE, DEEP }

    fun sound(locked: Boolean, lockKind: String, openKind: String, phoneSilent: Boolean, evenSilent: Boolean, quiet: Boolean, inCall: Boolean): Sound {
        if (quiet || inCall || (phoneSilent && !evenSilent)) return Sound.NONE
        return if (locked) when (lockKind) { "beep" -> Sound.BEEP; "voice" -> Sound.VOICE; "none" -> Sound.NONE; else -> Sound.BEEP_VOICE }
        else when (openKind) { "beep" -> Sound.BEEP; "none" -> Sound.NONE; else -> Sound.DEEP }
    }

    // ---- the voice ----

    private val SW = listOf("", "moja", "mbili", "tatu", "nne", "tano", "sita", "saba", "nane", "tisa", "kumi")

    fun say(n: Int, swahili: Boolean): String = when {
        swahili && n == 1 -> "Kuna picha moja ya mteja inasubiri. Tafadhali fungua simu."
        swahili -> "Kuna picha ${SW.getOrNull(n) ?: n.toString()} za wateja zinasubiri. Tafadhali fungua simu."
        n == 1 -> "One customer photo is waiting. Please unlock the phone."
        else -> "$n customer photos are waiting. Please unlock the phone."
    }

    fun waitingTitle(n: Int): String = if (n == 1) "1 customer photo is waiting" else "$n customer photos are waiting"

    // ---- what may be opened in a chat ----

    // The ids and the words of everything in one message. A "view once" photo is never opened: opening it would use it up.
    fun mayOpen(ids: List<String>, words: List<String>): Boolean {
        val i = ids.map { it.lowercase() }; val w = words.map { it.lowercase() }
        if (i.any { s -> listOf("view_once", "sticker", "video", "gif", "location", "document", "contact_card", "link_preview", "web_page_preview").any { s.contains(it) } }) return false
        return w.none { s -> listOf("view once", "mara moja", "video", "sticker", "stika", "gif", "location", "mahali").any { s.contains(it) } }
    }

    private val SIZE = Regex("^\\d+([.,]\\d+)?\\s?(kb|mb)$")

    fun isDownload(id: String, desc: String, text: String): Boolean {
        val d = desc.trim().lowercase(); val t = text.trim().lowercase()
        if (d.contains("cancel") || d.contains("ghairi")) return false
        return d.contains("download") || d.contains("pakua") || SIZE.matches(t) || SIZE.matches(d) || id.lowercase().contains("download")
    }
}

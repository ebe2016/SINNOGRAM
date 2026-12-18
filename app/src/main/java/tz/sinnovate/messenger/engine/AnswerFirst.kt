/*
 * File: AnswerFirst.kt
 * Purpose: AI-11.01–AI-11.08 (SIN-CR-20261216-001, A087) – answer the customer's actual question first; a chatbot
 *          menu (numbered options, "Reply 1/2/3", buttons) is only ever a supplement after the answer.
 * What it does:
 *   - isQuestion(): does the customer's message ask something (question mark, or English/Swahili question and
 *     request words such as what/how/when/price/fee, nini/vipi/lini/bei/ada/gharama/naomba)? A greeting on its own
 *     ("Hi", "Habari", "Mambo") is not a question.
 *   - menuOnly(): is a draft reply just a menu (mostly numbered option lines plus "reply with a number") without an
 *     answer? Used by the pre-send gate as a fixed check: "answer-first: the reply is a menu, not an answer".
 *   - promptRule(): the ANSWER-FIRST rule added to the instructions of every AI (replier, pre-send reviewer and
 *     post-send review all read the same system prompt).
 *   - First contact (AI-11.04): a greeting on its own still gets the menu. (AI-11.03 "answer + menu under it" is
 *     superseded by SIN-173 in A088: a real question gets the answer only.)
 *   SIN-173 (A088, replaces AI-11.02 and AI-11.03): a direct answer is never followed by the numbered menu and never
 *   opens with "Hello! How can we help you?":
 *   - wantsMenu() / showMenu() (.02): the menu is sent only for a bare greeting, an unclear message or an explicit
 *     request ("menu", "0", "orodha", "menyu" …) – also on first contact;
 *   - stripMenu() / stripGreetingOpener() / finalize() (.01/.04/.05): an appended menu block and a greeting opener are
 *     removed from an answer to a question before it is sent (before and after the pre-send gate);
 *   - hintLine() (.03): at most one short line "Reply 0 for the menu." / "Jibu 0 kupata menyu." after the answer, only
 *     when the setting cb_menu_hint is on (default off);
 *   - check() (.05): the pre-send gate also flags a menu added after the answer and a greeting opener.
 *   - The same rules are mirrored in tools/test_answer_first_a087.py, tools/test_sin173_answer_only_a088.py and in the WhatsApp Cloud API bot module
 *     integrations/whatsapp-cloud-bot/answer_first.php (AI-11.07).
 * Created: 2026-12-16 (A087)
 */
package tz.sinnovate.messenger

import java.util.Locale

object AnswerFirst {

    // [AF_P001] Question and request words (English and Swahili)
    private val Q_WORDS = listOf(
        "what", "how", "when", "where", "which", "who", "why", "can i", "can you", "could", "do you", "does", "is there",
        "are there", "price", "fee", "fees", "cost", "how much", "register", "enrol", "enroll", "pay", "payment", "date",
        "start", "duration", "certificate", "available", "offer", "tell me", "send me", "i want", "i would like", "need",
        "nini", "vipi", "lini", "wapi", "gani", "ngapi", "kiasi", "bei", "ada", "gharama", "naomba", "nataka", "nahitaji",
        "je", "nawezaje", "inaanza", "inaisha", "kujiandikisha", "kujisajili", "kulipa", "malipo", "cheti", "tarehe",
        "mnatoa", "mna", "kuna", "nipe", "niambie", "nitumie"
    )

    // [AF_P002] Greetings that are not a question on their own
    private val GREETINGS = setOf(
        "hi", "hello", "hey", "hallo", "good morning", "good afternoon", "good evening", "morning", "habari", "habari yako",
        "habari zenu", "mambo", "vipi", "salama", "shikamoo", "hujambo", "hamjambo", "asalaam aleykum", "assalamu alaikum",
        "salaam", "niaje", "sasa", "mzima", "poa", "ok", "okay", "sawa", "asante", "thanks", "thank you"
    )

    private fun clean(t: String): String = t.lowercase(Locale.ROOT).replace(Regex("[^\\p{L}\\p{Nd}? ]"), " ")
        .replace(Regex("\\s+"), " ").trim()

    // [AF_P003] Greeting only (short, every word is part of a greeting)
    fun greetingOnly(text: String): Boolean {
        val t = clean(text).replace("?", "").trim()
        if (t.isEmpty()) return true
        if (t in GREETINGS) return true
        val words = t.split(' ')
        return words.size <= 4 && GREETINGS.any { g -> t.startsWith(g) } &&
            words.all { w -> GREETINGS.any { it.split(' ').contains(w) } || w in setOf("sir", "madam", "dada", "kaka", "boss", "team", "sinnovate", "there") }
    }

    // [AF_P004] Does the message ask something that needs an answer?
    fun isQuestion(text: String): Boolean {
        val t = clean(text)
        if (t.isEmpty() || greetingOnly(text)) return false
        if (t.contains('?')) return true
        val padded = " $t "
        if (Q_WORDS.any { padded.contains(" $it ") }) return true
        // a longer message (6+ words) that is not a greeting is treated as a question/request
        return t.split(' ').size >= 6
    }

    // [AF_P005] Is the draft just a menu (no answer)? Numbered option lines are ≥ 60 % of the content lines,
    //           there are at least 3 of them, and the other lines are short (header / "reply with a number").
    fun menuOnly(reply: String): Boolean {
        val lines = reply.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.size < 3) return false
        val opt = lines.count { Regex("^(\\d{1,2}|[a-zA-Z])[.)]\\s+\\S").containsMatchIn(it) || Regex("^\\d{1,2}\\s*[-–:]\\s*\\S").containsMatchIn(it) }
        if (opt < 3) return false
        val other = lines.filterNot { Regex("^(\\d{1,2}|[a-zA-Z])[.)]\\s+\\S").containsMatchIn(it) || Regex("^\\d{1,2}\\s*[-–:]\\s*\\S").containsMatchIn(it) }
        val otherWords = other.sumOf { it.split(Regex("\\s+")).size }
        return opt.toDouble() / lines.size >= 0.6 && otherWords <= 25
    }

    // [AF_P006] Pre-send fixed check (AI-11.05, SIN-173.05): null = fine
    fun check(customer: String, draft: String): String? = when {
        !isQuestion(customer) -> null
        menuOnly(draft) -> "answer-first: the reply is a menu, not an answer to the customer's question"
        stripMenu(draft) != draft.trim() -> "answer-first: a menu was added after the answer (SIN-173 – answer only, no menu)"
        stripGreetingOpener(draft) != draft.trim() -> "answer-first: a greeting opener before the answer (SIN-173.04)"
        else -> null
    }

    // [AF_P007] The rule every AI gets (AI-11.01/.06, SIN-173)
    fun promptRule(): String =
        "\n\nANSWER-FIRST RULE: Answer the customer's actual question directly, in your first sentence, from the knowledge base. " +
        "When the customer has asked something, do not open with a greeting or 'How can we help you?'. " +
        "Never reply with a menu, a numbered list of options, buttons or 'reply with a number' when the customer asked a question, " +
        "never ask them to pick from a menu instead of answering, and never add the menu after your answer. " +
        "If you cannot answer from the knowledge base, say so honestly first."

    // [AF_P008] (A087 withMenuAfter() removed – SIN-173 replaces AI-11.03: no menu after an answer)

    // ---------------- SIN-173 (A088) ----------------

    // [AF_P009] SIN-173.02: an explicit request for the menu
    private val MENU_WORDS = setOf(
        "menu", "main menu", "the menu", "show menu", "show me the menu", "send menu", "send the menu", "menu please",
        "options", "0", "00", "menyu", "orodha", "orodha kuu", "chaguo", "naomba menu", "naomba menyu", "nipe menu",
        "nipe menyu", "nionyeshe menu", "nionyeshe menyu", "tuma menu", "tuma menyu", "naomba orodha"
    )

    fun wantsMenu(text: String): Boolean = clean(text).replace("?", "").trim() in MENU_WORDS

    // [AF_P010] SIN-173.02: the numbered menu only for a bare greeting, an unclear message or an explicit request
    fun showMenu(text: String): Boolean = wantsMenu(text) || !isQuestion(text)

    // [AF_P011] Words of a menu's header / footer (English + Swahili)
    private val MENU_CHROME = Regex(
        "(?i)(reply with (a|the) number|reply with one of|reply 0\\b|choose a number|pick a number|select a number|" +
        "how can (we|i) help( you)?( today)?\\s*\\?|how may (we|i) (help|assist)( you)?\\s*\\?|just type your question|" +
        "to see this menu|jibu kwa namba|jibu 0\\b|chagua namba|tuma namba|tunaweza kukusaidiaje|nikusaidie (nini|vipi)|" +
        "andika swali lako|kuona menyu)")
    private val OPTION = Regex("(?:^|\\s)(\\d{1,2})[.)]\\s+\\S")

    private fun sentenceStart(t: String, at: Int): Int {
        var i = at - 1
        while (i >= 0) {
            val c = t[i]
            if (c == '\n' || ((c == '.' || c == '!' || c == '?' || c == ':') && (i + 1 >= t.length || t[i + 1].isWhitespace()))) return i + 1
            i--
        }
        return 0
    }

    // [AF_P012] SIN-173.05: remove a numbered menu added after an answer (header/footer words + 3 or more numbered
    //           options, on separate lines or run together in one line). A reply that is only a menu is left as it is
    //           (menuOnly() / the pre-send gate deal with that).
    fun stripMenu(reply: String, extraChrome: List<String> = emptyList()): String {
        val t = reply.trim()
        var cut = -1
        val starts = MENU_CHROME.findAll(t).map { it.range.first }.toMutableList()
        extraChrome.map { it.trim() }.filter { it.length >= 8 }.forEach { h ->
            val k = t.indexOf(h, ignoreCase = true); if (k >= 0) starts.add(k)
        }
        // the LAST header word that still has 3+ options after it ("Hello! How can we help you? Reply with a number:")
        for (k in starts.sorted().reversed()) {
            if (OPTION.findAll(t.substring(k)).count() >= 3) { cut = sentenceStart(t, k); break }
        }
        if (cut < 0) {
            // numbered menu lines at the end with no header: at least 3 trailing option lines naming menu buttons
            val lines = t.lines()
            var j = lines.size
            while (j > 0 && (lines[j - 1].isBlank() || Regex("^\\s*\\d{1,2}[.)]\\s+\\S").containsMatchIn(lines[j - 1]))) j--
            val opts = lines.subList(j, lines.size).filter { it.isNotBlank() }
            val known = opts.count { l -> MENU_LABELS.any { l.contains(it, ignoreCase = true) } }
            if (opts.size >= 3 && known >= 2) cut = lines.take(j).joinToString("\n").length
        }
        if (cut <= 0) return t
        val head = t.substring(0, cut).trimEnd()
        if (head.isBlank() || isOpenerOnly(head)) return t
        val out = stripTrailingGreeting(head)
        return if (out.isBlank()) t else out
    }

    private val MENU_LABELS = listOf("List of courses", "Next sessions", "View course content", "How to pay", "Register",
        "Talk to an officer", "Main menu", "Login", "Orodha ya kozi", "Ratiba", "Jinsi ya kulipa", "Jisajili", "Ongea na afisa")

    // [AF_P013] SIN-173.04: greeting / "how can we help" sentences
    private val OPENER = Regex(
        "^\\s*(?:(?:hello|hi|hey|dear|greetings|good (?:morning|afternoon|evening)|habari(?: yako| zenu)?|hujambo|" +
        "salaam|karibu|welcome)\\b[^.!?,\\n]{0,40}[.!?,]|how (?:can|may) (?:we|i) (?:help|assist)(?: you)?(?: today)?\\s*\\?|" +
        "tunaweza kukusaidiaje\\s*\\??|nikusaidie (?:nini|vipi)\\s*\\??|" +
        "thank you for (?:contacting|reaching out to|your interest in)[^.!?\\n]{0,60}[.!]|" +
        "asante kwa kuwasiliana[^.!?\\n]{0,60}[.!])\\s*", RegexOption.IGNORE_CASE)

    fun stripGreetingOpener(reply: String): String {
        var t = reply.trim()
        repeat(3) {
            val m = OPENER.find(t) ?: return@repeat
            val rest = t.substring(m.range.last + 1).trim()
            if (rest.isEmpty()) return t
            t = rest.replaceFirstChar { c -> c.uppercaseChar() }
        }
        return t
    }

    private fun isOpenerOnly(s: String): Boolean {
        var t = s.trim()
        repeat(3) { OPENER.find(t)?.let { m -> t = t.substring(m.range.last + 1).trim() } }
        return t.isEmpty()
    }

    // A lone greeting left at the end once the menu below it is removed ("… 18:00–20:30 EAT. Hello!")
    private fun stripTrailingGreeting(t: String): String {
        var s = t.trimEnd()
        repeat(2) {
            val k = sentenceStart(s, s.length - 1).coerceAtMost(s.length)
            val last = s.substring(k).trim()
            if (last.isNotEmpty() && k > 0 && OPENER.matches(last + " ")) s = s.substring(0, k).trimEnd()
        }
        return s
    }

    // [AF_P014] SIN-173.03: the one short line after an answer (only when the setting is on)
    private val SW_WORDS = setOf("ni", "ya", "na", "kwa", "za", "wa", "kozi", "bei", "ada", "gani", "nini", "je", "lini",
        "naomba", "nataka", "habari", "kiasi", "muda", "siku", "mafunzo", "darasa", "tafadhali", "asante", "gharama",
        "inachukua", "mnatoa", "kuna", "jinsi", "kulipa", "kujisajili", "vipi", "wapi", "ngapi")

    fun looksSwahili(text: String): Boolean {
        val w = clean(text).replace("?", " ").split(' ').filter { it.isNotBlank() }
        if (w.isEmpty()) return false
        val hits = w.count { it in SW_WORDS }
        return hits >= 2 || (w.size <= 3 && hits >= 1)
    }

    fun hintLine(customer: String): String = if (looksSwahili(customer)) "Jibu 0 kupata menyu." else "Reply 0 for the menu."

    // [AF_P015] SIN-173: what goes out for a question – the answer only (menu and greeting opener removed), plus the
    //           optional one-line hint. Anything that is not a question is returned unchanged.
    fun finalize(customer: String, reply: String, hint: Boolean, extraChrome: List<String> = emptyList()): String {
        if (!isQuestion(customer) || reply.isBlank()) return reply
        var t = stripMenu(reply, extraChrome)
        t = stripGreetingOpener(t)
        if (hint && !t.contains(hintLine(customer), ignoreCase = true)) t = t.trimEnd() + "\n\n" + hintLine(customer)
        return t
    }
    // ---------------- SIN-173 scope (a): chatbot fragments in what the AI reads ----------------

    // [AF_P016] A link, or a link-preview line (Facebook post links and other URLs)
    private val URL = Regex("(?i)\\b(?:https?://|www\\.)\\S+|\\b(?:facebook\\.com|fb\\.me|fb\\.watch|fb\\.com|wa\\.me)/\\S*")
    private val OPTION_LINE = Regex("^\\s*\\d{1,2}[.)]\\s+(.+)$")

    private fun isMenuOption(line: String): Boolean {
        val m = OPTION_LINE.find(line) ?: return false
        val label = m.groupValues[1].trim()
        return MENU_LABELS.any { label.equals(it, ignoreCase = true) || label.startsWith(it, ignoreCase = true) }
    }

    // [AF_P017] One line that is a chatbot fragment, not something the customer wrote: a menu option, a menu header or
    //           footer ("Reply with a number:", "Reply 0 …", "Hello! How can we help you?"), a bare link, a lone greeting
    fun isBotLine(line: String): Boolean {
        val l = line.trim()
        if (l.isEmpty()) return true
        if (isMenuOption(l)) return true
        if (MENU_CHROME.containsMatchIn(l) && l.length <= 160) {
            // "Hello! How can we help you? Reply with a number:" – chrome only; a customer sentence around it is kept
            val rest = MENU_CHROME.replace(l, " ").let { OPENER.replace(it, " ") }.replace(Regex("[\\s:.,!?–-]+"), " ").trim()
            if (rest.isEmpty() || rest.split(' ').size <= 4 && !rest.contains('?')) return true
        }
        return URL.replace(l, "").replace(Regex("[\\s:.,!?–|-]+"), "").isEmpty()
    }

    // [AF_P018] The text without chatbot fragments: inline menus ("… Reply with a number: 1. … 2. … 3. …") are cut,
    //           then bot lines are dropped. "" when nothing of the customer's own is left.
    fun stripBotFragments(text: String, keepLinks: Boolean = false): String {
        val lines = text.lines().map { line ->
            val m = MENU_CHROME.find(line)
            if (m != null && OPTION.findAll(line.substring(m.range.first)).count() >= 3)
                line.substring(0, sentenceStart(line, m.range.first)).trimEnd().let { if (isOpenerOnly(it)) "" else it }
            else line
        }
        return lines.filterNot { isBotLine(it) && !(keepLinks && URL.containsMatchIn(it)) }.joinToString("\n").trim()
    }

    // [AF_P019] A whole message that is a chatbot fragment (an old bot menu, greeting or "Reply 0" line)
    fun isBotMessage(text: String): Boolean = menuOnly(text) || stripBotFragments(text).isEmpty()

    // [AF_P020] What the AI reads: earlier bot menus / greetings / "Reply 0" lines dropped, customer messages cleaned of
    //           pasted menu lines and bare links. Photos are kept. If nothing would be left, the original is used.
    fun cleanHistory(msgs: List<AiClient.Msg>): List<AiClient.Msg> {
        val out = msgs.mapNotNull { m ->
            if (m.images.isNotEmpty()) return@mapNotNull m
            if (m.role == "assistant") { if (isBotMessage(m.text)) null else m }
            else {
                val t = stripBotFragments(m.text, keepLinks = true)   // the customer's own link stays as context
                if (t.isEmpty()) null else if (t == m.text.trim()) m else AiClient.Msg(m.role, t, m.images)
            }
        }
        return if (out.none { it.role == "user" }) msgs else out
    }

    // [AF_P021] The customer's actual questions in their unanswered messages (bot fragments and link previews ignored).
    //           In a message with a link, only what comes after the last link counts (the rest is the preview / post).
    fun customerQuestions(texts: List<String>): List<String> {
        val out = mutableListOf<String>()
        for (raw in texts) {
            var lines = raw.lines()
            val lastLink = lines.indexOfLast { URL.containsMatchIn(it) }
            if (lastLink >= 0) lines = lines.drop(lastLink + 1)
            val clean = stripBotFragments(lines.joinToString("\n"))
            if (clean.isEmpty()) continue
            clean.split(Regex("(?<=\\?)\\s+|\\n+")).map { it.trim() }.filter { it.isNotEmpty() }.forEach { q ->
                if (asks(q) && out.none { it.equals(q, ignoreCase = true) }) out.add(q.take(300))
            }
        }
        return out.takeLast(6)
    }

    // A question line asks something: a question mark or a question / request word (the 6-words rule of isQuestion()
    // is not used here, so a forwarded post's title is not taken for a question)
    private fun asks(q: String): Boolean {
        if (greetingOnly(q)) return false
        val t = clean(q)
        if (t.contains('?')) return true
        val padded = " $t "
        return Q_WORDS.any { padded.contains(" $it ") }
    }

    // [AF_P022] Added to the instructions: answer each of the customer's questions, ignore the bot fragments
    fun questionsDirective(questions: List<String>): String {
        val sb = StringBuilder("\n\nCUSTOMER QUESTIONS (SIN-173): The chat may contain chatbot menus, greetings, 'Reply 0' lines and " +
            "link previews – ignore them and never respond to them. ")
        if (questions.isEmpty()) return ""
        if (questions.size == 1) sb.append("Answer this question directly: ").append(questions[0])
        else {
            sb.append("Answer each of these questions, in this order, briefly and directly (one short paragraph each):")
            questions.forEachIndexed { i, q -> sb.append("\n").append(i + 1).append(") ").append(q) }
        }
        return sb.toString()
    }
}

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
 *   - withMenuAfter(): joins an answer and the supplementary menu (answer first, menu after a blank line).
 *   - First contact (AI-11.03/.04): when "Send the menu automatically" is on, a new customer who asks a real question
 *     gets the AI's answer with the menu added under it; a greeting on its own still gets the menu, as before.
 *   - The same rules are mirrored in tools/test_answer_first_a087.py and in the WhatsApp Cloud API bot module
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

    // [AF_P006] Pre-send fixed check (AI-11.05): null = fine
    fun check(customer: String, draft: String): String? =
        if (isQuestion(customer) && menuOnly(draft)) "answer-first: the reply is a menu, not an answer to the customer's question" else null

    // [AF_P007] The rule every AI gets (AI-11.01/.02/.06)
    fun promptRule(): String =
        "\n\nANSWER-FIRST RULE: Answer the customer's actual question directly, in your first sentence, from the knowledge base. " +
        "Never reply with only a menu, a numbered list of options, buttons or 'reply 1/2/3' when the customer asked a question, " +
        "and never ask them to pick from a menu instead of answering. If a menu, a list of options or a link would help, add it " +
        "only AFTER the answer, as an optional extra. If you cannot answer from the knowledge base, say so honestly first."

    // [AF_P008] Answer first, then the supplementary menu
    fun withMenuAfter(answer: String, menu: String): String =
        if (menu.isBlank()) answer else answer.trimEnd() + "\n\n" + menu.trim()
}

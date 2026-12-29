/*
 * File: LinkRules.kt
 * Purpose: SIN-A20 – the rules of Link tools: what a link's name may be, what a long link may be, how the
 *          short link and its message are put together.
 * What it does: Pure Kotlin, no Android calls. cleanName turns typed words into a name of small letters, digits
 *               and dashes; nameOk and urlOk say whether they can be saved; shortLink joins the address of the
 *               link server and the name; fill puts the short link into the message at {link}. The server
 *               (server/links/index.php) checks the same rules again. Mirrored in tools/test_link_tool_b13.py.
 * Created: 2026-12-29 (B13)
 */
package tz.sinnovate.messenger

object LinkRules {
    const val MARK = "{link}"
    const val DEFAULT_MESSAGE = "Please open this link: {link}"
    const val MAX_ITEMS = 30
    const val DEFAULT_BASE = "https://link.svt.ac.tz"   // the owner's choice, 29 Dec 2026; it can be changed in Set up
    val RESERVED = setOf("index", "data", "config", "api", "admin", "login")
    private val NAME = Regex("^[a-z0-9][a-z0-9-]{1,39}$")
    private val URL = Regex("^https?://[^\\s<>\"']+$", RegexOption.IGNORE_CASE)

    // "Company Registration!" becomes "company-registration"
    fun cleanName(raw: String): String =
        raw.trim().lowercase().replace(Regex("[\\s_/.]+"), "-").replace(Regex("[^a-z0-9-]"), "")
            .replace(Regex("-{2,}"), "-").trim('-').take(40).trim('-')

    fun nameOk(name: String): Boolean = NAME.matches(name) && name !in RESERVED

    // A long link pasted without "https://" gets it; anything that is not a web link gives ""
    fun cleanUrl(raw: String): String {
        var u = raw.trim()
        if (u.isEmpty() || u.any { it.isWhitespace() }) return ""
        if (!u.contains("://")) u = "https://$u"
        return if (URL.matches(u) && u.length <= 2000 && u.substringAfter("://").contains('.')) u else ""
    }

    fun cleanBase(raw: String): String {
        val u = cleanUrl(raw).trimEnd('/')
        return if (u.startsWith("https://", true)) u else ""
    }

    fun shortLink(base: String, name: String): String = base.trimEnd('/') + "/" + name

    fun fill(message: String, link: String): String {
        val m = message.trim()
        return when {
            m.isEmpty() -> link
            m.contains(MARK) -> m.replace(MARK, link)
            else -> "$m\n$link"
        }
    }

    // What the server's refusal means, in plain words
    fun say(error: String): String = when (error) {
        "taken" -> "That name is already used. Choose another name."
        "bad_name" -> "Use 2 to 40 small letters, digits or dashes for the name."
        "bad_url" -> "That does not look like a web link."
        "bad_page" -> "A page needs a title and at least one link."
        "unauthorized" -> "The code is not accepted. Open Set up and paste the code again."
        "not_set_up" -> "The link server has no code yet."
        else -> "The link server did not accept it ($error)."
    }
}

/*
 * File: NavShell.kt
 * Purpose: A063 (redesign phase 1, step 1) – the navigation shell: Home, Inbox and the raised ＋ Actions button.
 * What it does: Pure rules (mirrored in tools/test_nav_a063.py) for the bottom bar that is pinned to the app screen and
 *               to the full-height floating panel: which bar button a stored tab belongs to, where a bar tap goes, what
 *               system Back does, and the short Home lines. The existing tabs keep their stored values: "quick"
 *               (Quick actions = Actions), "officer" and "waiting" (= Inbox); "home" is new. Nothing stored is renamed.
 *               The compact floating card and the half-screen panel keep their tab chips (no bar there).
 * Created: 2026-12-09 (A063)
 * Changed: 2026-12-18 (SIN-A01.02, A089): Inbox gains a fourth list, Leads (CRM), after Handled.
 */
package tz.sinnovate.messenger

object NavShell {
    const val HOME = "home"
    const val INBOX = "inbox"
    const val ACTIONS = "actions"
    const val POSTS = "posts"
    const val AUDIENCE = "audience"
    const val COLLECTION = "collection"
    const val TRAIN_AI = "train_ai"
    const val IMAGES = "images"

    // Stored panel_tab values (unchanged meaning; "home" added in A063)
    const val TAB_HOME = "home"
    const val TAB_QUICK = "quick"
    const val TAB_OFFICER = "officer"
    const val TAB_WAITING = "waiting"
    const val TAB_HANDLED = "handled"          // A064: Inbox → Handled (bar screens only)
    const val TAB_LEADS = "leads"              // SIN-A01.02: Inbox → Leads (CRM, bar screens only)

    // A064: the Inbox lists, in the order shown
    val INBOX_TABS = listOf(TAB_WAITING, TAB_OFFICER, TAB_HANDLED, TAB_LEADS)

    val BAR = listOf(HOME, INBOX, ACTIONS, POSTS, AUDIENCE, TRAIN_AI, IMAGES)

    fun label(item: String): String = when (item) {
        HOME -> "Home"
        INBOX -> "Inbox"
        POSTS -> "Posts"
        AUDIENCE -> "Audience"
        TRAIN_AI -> "Train AI"
        IMAGES -> "Images"
        else -> "Actions"
    }

    fun icon(item: String): String = when (item) {
        HOME -> "🏠"
        INBOX -> "📥"
        POSTS -> "▤"
        AUDIENCE -> "♟"
        TRAIN_AI -> "🧠"
        IMAGES -> "🖼"
        else -> "＋"
    }

    // The bar is on the app screen and the full-height floating panel; never on the small card / half screen
    fun showBar(embedded: Boolean, mode: String): Boolean = embedded || mode == "full"

    // Which bar button a stored tab lights up
    fun itemFor(tab: String?): String = when (tab) {
        TAB_HOME -> HOME
        POSTS -> POSTS
        AUDIENCE -> AUDIENCE
        TRAIN_AI -> TRAIN_AI
        IMAGES -> IMAGES
        TAB_OFFICER, TAB_WAITING, TAB_HANDLED, TAB_LEADS -> INBOX
        else -> ACTIONS
    }

    // Where a bar tap goes. Inbox reopens the list used last (Waiting first time).
    fun tabFor(item: String, lastInbox: String?): String = when (item) {
        HOME -> TAB_HOME
        POSTS -> POSTS
        AUDIENCE -> AUDIENCE
        TRAIN_AI -> TRAIN_AI
        IMAGES -> IMAGES
        INBOX -> if (lastInbox == TAB_OFFICER || lastInbox == TAB_HANDLED || lastInbox == TAB_LEADS) lastInbox else TAB_WAITING
        else -> TAB_QUICK
    }

    // What the tab looks like where there is no bar (small card / half screen): Home there shows Quick actions
    fun tabWithoutBar(tab: String?): String = when (tab) {
        null, TAB_HOME -> TAB_QUICK
        TAB_HANDLED, TAB_LEADS -> TAB_WAITING   // the small card / half screen keep their three chips
        TRAIN_AI, IMAGES -> TAB_QUICK
        else -> tab
    }

    // System Back on the app screen: Inbox / Actions go to Home first; on Home Back leaves the app as before
    fun backTarget(tab: String?, barShown: Boolean): String? =
        if (barShown && tab != TAB_HOME) TAB_HOME else null

    // ---- Home lines (illustrative wording from the blueprint, with real counts) ----
    fun waitingLine(n: Int): String = when (n) {
        0 -> "Nobody is waiting for a reply"
        1 -> "1 conversation needs a reply"
        else -> "$n conversations need a reply"
    }

    fun officerLine(n: Int): String = when (n) {
        0 -> "Nothing for the Officer"
        1 -> "1 chat is waiting for the Officer"
        else -> "$n chats are waiting for the Officer"
    }

    fun autoLine(enabled: Boolean, automatic: Boolean): String =
        if (!enabled) "Auto-reply is off" else if (automatic) "Auto-reply is on · sends by itself" else "Auto-reply is on · you tap Send"

    fun resultsLine(today: Int, week: Int): String =
        "Today: $today repl" + (if (today == 1) "y" else "ies") + " sent · last 7 days: $week"

    // A066: crowded = three tab chips would not fit well: a narrow screen (≈360 dp) or large text
    fun crowded(screenWidthDp: Int, textSize: Float): Boolean = screenWidthDp < 400 || textSize >= 18f

    // A066: under large text / big system font the three Inbox buttons stack instead of squeezing side by side
    fun stackButtons(textSize: Float, fontScale: Float): Boolean = textSize >= 17f || fontScale >= 1.3f

    fun inboxBadge(unanswered: Int): String = if (unanswered <= 0) "" else if (unanswered > 99) "99+" else unanswered.toString()
}

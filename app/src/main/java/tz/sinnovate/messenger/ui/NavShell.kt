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
 * Changed: 2026-12-24 (SIN-A08, A099): five places – Home, Chats (the old Inbox), the round Quick actions button, Projects,
 *               Tools. Posts, Audience, Train AI and Images moved into Tools (and Home). Chats has three categories: Customers,
 *               Projects and General (matters of all projects); the last two show the same threads as the Projects place. The Bell is a page of Home. Stored tab values are unchanged; new ones were added.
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
    const val PROJECTS = "projects"            // SIN-A08.04
    const val TOOLS = "tools"                  // everything that is not Home, Chats or Projects
    const val BELL = "bell"                    // SIN-A08.02: what needs Ismail (opened from the header, lights Home)

    // Stored panel_tab values (unchanged meaning; "home" added in A063)
    const val TAB_HOME = "home"
    const val TAB_QUICK = "quick"
    const val TAB_OFFICER = "officer"
    const val TAB_WAITING = "waiting"
    const val TAB_HANDLED = "handled"          // A064: Inbox → Handled (bar screens only)
    const val TAB_LEADS = "leads"              // SIN-A01.02: Inbox → Leads (CRM, bar screens only)

    const val TAB_MINUTES = "project_minutes"  // SIN-A08: Chats → Projects (the same threads as in the Projects place)
    const val TAB_GENERAL = "project_general"  // SIN-A08: Chats → General (threads that touch all projects)
    val PROJECT_CHATS = listOf(TAB_MINUTES, TAB_GENERAL)

    // A064: the Inbox lists, in the order shown
    val INBOX_TABS = listOf(TAB_WAITING, TAB_OFFICER, TAB_HANDLED, TAB_LEADS)

    val BAR = listOf(HOME, INBOX, ACTIONS, PROJECTS, TOOLS)
    val IN_TOOLS = listOf(POSTS, AUDIENCE, COLLECTION, TRAIN_AI, IMAGES)

    fun label(item: String): String = when (item) {
        HOME -> "Home"
        INBOX -> "Chats"
        PROJECTS -> "Projects"
        TOOLS -> "Tools"
        POSTS -> "Posts"
        AUDIENCE -> "Audience"
        TRAIN_AI -> "Knowledge Center"
        IMAGES -> "Images"
        else -> "Quick actions"
    }

    fun icon(item: String): Int = when (item) {
        HOME -> R.drawable.ic_nl_home
        INBOX -> R.drawable.ic_nl_chats
        PROJECTS -> R.drawable.ic_nl_projects
        TOOLS -> R.drawable.ic_nl_tools
        POSTS -> R.drawable.ic_nl_posts
        AUDIENCE -> R.drawable.ic_nl_audience
        TRAIN_AI -> R.drawable.ic_nl_train
        IMAGES -> R.drawable.ic_nl_images
        else -> R.drawable.ic_nl_plus
    }

    // The bar is on the app screen and the full-height floating panel; never on the small card / half screen
    fun showBar(embedded: Boolean, mode: String): Boolean = embedded || mode == "full"

    // Which bar button a stored tab lights up
    fun itemFor(tab: String?): String = when (tab) {
        TAB_HOME, BELL -> HOME
        PROJECTS -> PROJECTS
        TOOLS, POSTS, AUDIENCE, COLLECTION, TRAIN_AI, IMAGES -> TOOLS
        TAB_MINUTES, TAB_GENERAL -> INBOX
        TAB_OFFICER, TAB_WAITING, TAB_HANDLED, TAB_LEADS -> INBOX
        else -> ACTIONS
    }

    // Where a bar tap goes. Inbox reopens the list used last (Waiting first time).
    fun tabFor(item: String, lastInbox: String?): String = when (item) {
        HOME -> TAB_HOME
        PROJECTS -> PROJECTS
        TOOLS -> TOOLS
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
        TRAIN_AI, IMAGES, PROJECTS, TOOLS, BELL, TAB_MINUTES, TAB_GENERAL -> TAB_QUICK
        else -> tab
    }

    // System Back on the app screen: Inbox / Actions go to Home first; on Home Back leaves the app as before
    fun backTarget(tab: String?, barShown: Boolean): String? =
        if (barShown && tab in IN_TOOLS) TOOLS else if (barShown && tab != TAB_HOME) TAB_HOME else null

    // The words at the top of each place (Home shows the logo)
    fun title(tab: String?): String = when (tab) {
        TAB_HOME, null -> "SINNOGRAM"
        BELL -> "What needs you"
        TAB_OFFICER, TAB_WAITING, TAB_HANDLED, TAB_LEADS, TAB_MINUTES, TAB_GENERAL -> "Chats"
        PROJECTS -> "Projects"
        TOOLS -> "Tools"
        POSTS -> "Posts"
        AUDIENCE -> "Audience"
        COLLECTION -> "Select & Sender"
        TRAIN_AI -> "Knowledge Center"
        IMAGES -> "Images"
        else -> "Quick actions"
    }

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

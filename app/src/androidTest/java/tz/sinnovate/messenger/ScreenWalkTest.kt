/*
 * File: ScreenWalkTest.kt (androidTest only – never part of the released app)
 * Purpose: SIN-A08 – walks through the main screens on an emulator and takes a picture of each.
 * What it does: Puts made-up projects in memory, opens Home, the Bell, Projects, one project, a thread, the three Chats
 *               categories, every tool, Settings and the connection screen, checks the words that must be there, checks Back,
 *               and fails if a screen crashes or a place is missing. No real sheet, customer or key is used.
 * Created: 2026-12-24 (A099)
 */
package tz.sinnovate.messenger

import android.content.Intent
import android.graphics.Bitmap
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
class ScreenWalkTest {
    private val ins = InstrumentationRegistry.getInstrumentation()
    private val ctx = ins.targetContext
    private val look = InstrumentationRegistry.getArguments().getString("look") ?: "light"
    private var n = 0

    private fun item(project: String, id: String, req: String, scope: String, ai: String, status: String, approval: String, next: String = "",
                     blockers: String = "", due: String = "", capability: String = "Accept", minutes: List<ProjectBoard.Minute> = emptyList()) =
        ProjectBoard.Item(project, id, req, scope, ai, capability, "A made-up reason.", blockers, "It works in the test.", due, status, "", "", "ChatGPT", "", next,
            approval, "Acknowledged", "Read and understood. This is a made-up reply.", minutes)

    // Made-up assignments around today, so that the chart has bars, a today line and one without a date
    private fun steps(): List<ProjectBoard.Step> {
        fun d(n: Long) = java.time.LocalDate.now().plusDays(n).toString()
        return listOf(ProjectBoard.Step("Example design", "Draw the example screens", "Claude", d(-2), d(-2), true, "Shown"), ProjectBoard.Step("Example design", "Say yes to the example drawing", "Ismail", d(-1), d(1), false, "Waiting for you"),
            ProjectBoard.Step("Example build", "Build the example and test it on a phone", "Grok", d(1), d(3), false, "After the yes"), ProjectBoard.Step("Example build", "Write the example guide", "Claude", "", "", false, ""))
    }

    private fun board(): ProjectBoard.Board {
        val now = System.currentTimeMillis()
        fun p(key: String, name: String, items: List<ProjectBoard.Item>, ok: Boolean = true) = ProjectBoard.Project(key, name, "https://example.invalid/$key", ok, if (ok) "" else "Made-up: no access", now - 60_000, items)
        val said = ProjectBoard.Minute(1, "24 Dec 2026, 10:00", "Ismail", "Claude", "Go ahead with step one.", "Approved", "Claude")
        return ProjectBoard.Board(listOf(
            ProjectBoard.Project(ProjectBoard.SHARED, "Shared by all projects", "https://example.invalid/all", true, "", now, listOf(
                item("ALL", "ALL-MIN-001", "", "Agree one colour for every app", "Grok", "Open", "Not needed", minutes = listOf(said.copy(from = "Grok", next = "Ismail", kind = "Answer")))),
                listOf(ProjectBoard.Rule("GOV-001", "Authority", "A made-up rule text."))),
            p("ERMS", "Example helper", listOf(
                item("ERMS", "ERM-ASG-1", "ERM-X01", "Take the example key out of the code. More words follow.", "Claude", "Proposed", "Pending approval", blockers = "A made-up concern."),
                item("ERMS", "ERM-ASG-2", "ERM-X02", "Review the example build steps", "ChatGPT", "In progress", "Scope approved", next = "ChatGPT reads it"),
                item("ERMS", "ERM-ASG-3", "ERM-X03", "Old finished example", "Grok", "Closed", "Closed approved"))),
            p("SIN", "Example messenger", listOf(item("SIN", "SIN-ASG-1", "SIN-X01", "Accept the example screens", "Claude", "Completed", "Scope approved"),
                item("SIN", "SIN-ASG-2", "SIN-X02", "An example that Ismail answered", "Claude", "Proposed", "Pending approval", minutes = listOf(said)))).copy(steps = steps()),
            p("PEP", "Example forms", listOf(item("PEP", "PEP-ASG-1", "PEP-X01", "Example upload that is stuck", "Grok", "Blocked", "Scope approved"),
                item("PEP", "PEP-ASG-2", "PEP-X02", "Example that is late", "Grok", "In progress", "Scope approved", due = "2026-01-01"))),
            p("SCR", "Example reader", emptyList(), ok = false)), now - 60_000)
    }

    private fun show(b: ProjectBoard.Board?, write: Boolean = b != null) {
        ProjectSheets::class.java.getDeclaredField("board").apply { isAccessible = true }.set(ProjectSheets, b)
        // Test-only in-memory fixture; production writes still require the verified owner.
        ProjectSheets::class.java.getDeclaredField("canWrite").apply { isAccessible = true }.setBoolean(ProjectSheets, write)
        ProjectSheets::class.java.getDeclaredField("canTick").apply { isAccessible = true }.setBoolean(ProjectSheets, write)
    }

    private fun words(v: View): String = when {
        v.visibility != View.VISIBLE -> ""
        v is TextView -> v.text.toString() + "\n"
        v is ViewGroup -> (0 until v.childCount).joinToString("") { words(v.getChildAt(it)) }
        else -> ""
    }

    private fun shot(name: String, vararg must: String) {
        ins.waitForIdleSync(); Thread.sleep(900)
        n += 1
        val dir = File(ctx.getExternalFilesDir(null), "ui-check").apply { mkdirs() }
        ins.uiAutomation.takeScreenshot()?.let { bmp -> FileOutputStream(File(dir, "%s-%02d-%s.png".format(look, n, name))).use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) } }
        var all = ""
        ins.runOnMainSync { all = App.top?.window?.decorView?.let { words(it) } ?: "" }
        must.forEach { assertTrue("$name should show \"$it\" but shows:\n$all", all.contains(it)) }
    }

    private fun open(tab: String) {
        ins.runOnMainSync { Prefs(ctx).panelTab = tab }
        val i = Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        ctx.startActivity(i)
        ins.waitForIdleSync(); Thread.sleep(900)
        ins.runOnMainSync { App.top?.let { SetupScanUi.release(it) } }      // the setup reminder of an empty phone
    }

    private fun tapWords(s: String) {
        var hit: View? = null
        fun find(v: View) { if (hit != null || v.visibility != View.VISIBLE) return
            if (v is TextView && v.text.toString() == s || v.contentDescription?.toString()?.startsWith(s) == true && v.isClickable) { hit = v; return }
            if (v is ViewGroup) for (k in 0 until v.childCount) find(v.getChildAt(k)) }
        ins.runOnMainSync {
            find(App.top!!.window.decorView)
            var v = hit
            while (v != null && !v.hasOnClickListeners()) v = v.parent as? View
            assertTrue("could not tap $s", v != null)
            v!!.performClick()
        }
        ins.waitForIdleSync(); Thread.sleep(500)
    }

    @Test fun walk() {
        // first-run cards out of the way
        ins.runOnMainSync {
            FirstRun.done(ctx); AuthStore.setPromptShown(ctx)
            Prefs(ctx).lookMode = Look.MODE_DEVICE; Look.apply(ctx, Look.MODE_DEVICE)
            Prefs(ctx).profName = "Test Person"
            Prefs(ctx).quietOn = false      // the walk must not depend on the hour of the day
        }
        show(null)
        open(NavShell.TAB_HOME); shot("home-not-connected", "Connect your project sheets", "Chats", "Projects", "Tools")
        show(board())
        open(NavShell.TAB_HOME); shot("home", "SINNOGRAM", "Auto-reply is", "Hello, Test", "0  Reply", "0  Officer", "5  Minutes", "INBOX", "Waiting for reply", "Leads (CRM)", "PROJECTS", "All projects", "Example helper", "2 need you", "RESULTS")
        ins.runOnMainSync { fun down(v: View): Boolean { if (v is android.widget.ScrollView && v.isShown) { v.fullScroll(View.FOCUS_DOWN); return true }; return v is ViewGroup && (0 until v.childCount).any { down(v.getChildAt(it)) } }; down(App.top!!.window.decorView) }; shot("home-end", "RESULTS")
        open(NavShell.TAB_HOME); tapWords("Example helper"); shot("home-to-project", "Your turn")
        open(NavShell.TAB_HOME)
        tapWords("Bell."); shot("bell", "What needs you", "Approve", "Accept the work", "Blocked", "Late", "Refresh", "Your assignments 1", "I finished this", "It does not ring here")
        tapWords("Projects"); shot("projects", "Refresh", "3 of 4 sheets are up to date", "Shared by all projects", "Example helper", "2 need you", "1 needs you")
        tapWords("Example helper"); shot("project", "Your turn", "Waiting for someone else", "Start a new thread")
        tapWords("Concerns"); shot("project-concerns", "A made-up concern.")
        tapWords("Closed"); shot("project-closed", "Old finished example")
        ins.runOnMainSync { App.top!!.onBackPressed() }; shot("back-to-projects", "Shared by all projects")
        tapWords("Example messenger"); shot("project-progress", "Refresh", "I finished this", "25%", "1 of 4 finished", "1 waiting for you", "Example design", "Draw the example screens", "Example build")
        tapWords("Ongoing"); shot("project-ongoing", "Say yes to the example drawing")
        tapWords("Everything"); tapWords("Grok,"); shot("project-who", "Build the example and test it on a phone"); tapWords("Everyone,"); tapWords("Minutes"); shot("project-progress-minutes", "Your turn")
        open(NavShell.TAB_WAITING); shot("chats-customers", "Customers", "Projects", "General", "Nobody is waiting")
        tapWords("Projects (4)"); shot("chats-projects", "Open project", "Take the example key out of the code")
        tapWords("General (1)"); shot("chats-general", "Agree one colour for every app")
        open(NavShell.TOOLS); shot("tools", "Train AI", "Posts", "Audience", "Images", "Apps", "SVT app", "Group knowledge", "Group replies", "Group check", "SINNONOTE", "Knowledge and courses", "Daily stats", "App settings", "Link tools", "WhatsApp group info")
        tapWords("Train AI"); shot("train-ai")
        ins.runOnMainSync { App.top!!.onBackPressed() }; shot("back-to-tools", "Group check")
        listOf(NavShell.POSTS, NavShell.AUDIENCE, NavShell.IMAGES, NavShell.COLLECTION, NavShell.TAB_QUICK, NavShell.TAB_OFFICER, NavShell.TAB_HANDLED, NavShell.TAB_LEADS)
            .forEach { open(it); shot(it) }
        open(NavShell.TAB_HOME); tapWords("Quick actions"); shot("quick-actions", "Create post")
        // B14 (SIN-A21): the three lines open the side menu, with the two tools near its top
        open(NavShell.TAB_HOME); tapWords("Menu: tools"); shot("side-menu", "WhatsApp group info", "Link tools", "Everything else", "Officer list")
        LinkToolActivity.open(ctx); shot("link-tools-setup", "Set up", "Steps", "Copy the code", "config.php")
        ins.runOnMainSync { App.top!!.finish() }
        // B15 (SIN-A22): words stay when the page is left; after Save: Saved, Edit, Copy, Share. Made-up server and link, nothing is sent
        ins.runOnMainSync { Prefs(ctx).linkBase = "https://links.invalid"; Prefs(ctx).linkCode = "made-up-code-for-the-test" }
        LinkToolActivity.open(ctx); shot("link-tools", "Shorten a link", "Saved links")
        val lt = App.top as LinkToolActivity
        // B16 (SIN-A22.01): Saved links opens and closes; empty says so; a saved one shows its buttons
        fun saved(rows: List<LinkServer.Row>, open: Boolean) = ins.runOnMainSync {
            for ((k, v) in listOf("rows" to rows, "listError" to "", "savedOpen" to open)) LinkToolActivity::class.java.getDeclaredField(k).apply { isAccessible = true }.set(lt, v)
            LinkToolActivity::class.java.getDeclaredMethod("draw").apply { isAccessible = true }.invoke(lt)
        }
        saved(emptyList(), true); shot("link-tools-empty", "Saved links (0)", "Empty. No link is saved yet")
        saved(emptyList(), false); shot("link-tools-closed", "Saved links (0)")
        fun put(field: String, v: String) = LinkToolActivity::class.java.getDeclaredField(field).apply { isAccessible = true }.set(lt, v)
        tapWords("Shorten a link")
        ins.runOnMainSync { put("name", "example-form"); put("longLink", "https://example.org/form"); put("message", "Please fill in this example form: {link} Thank you"); lt.onBackPressed() }
        tapWords("Shorten a link"); shot("link-tools-kept", "https://example.org/form", "example-form", "Please fill in this example form", "Clear and start again")
        ins.runOnMainSync { LinkToolActivity::class.java.getDeclaredMethod("saved", Boolean::class.javaPrimitiveType, String::class.java).apply { isAccessible = true }.invoke(lt, true, "") }
        shot("link-tools-saved", "links.invalid/example-form", "Saved", "Edit", "Copy the new link", "Share", "Please fill in this example form: https://links.invalid/example-form Thank you")
        tapWords("Edit"); shot("link-tools-edit", "Change a short link", "https://example.org/form", "Please fill in this example form")
        ins.runOnMainSync { lt.finish(); Prefs(ctx).linkCode = ""; Prefs(ctx).linkBase = LinkRules.DEFAULT_BASE }
        // B16 (SIN-A19.01): the bar that stands over WhatsApp while a group is read, drawn here without WhatsApp; made-up people
        GroupReadActivity.open(ctx); shot("group-info-consent", "I agree")
        ins.runOnMainSync {
            val a = App.top!!
            val all = android.widget.LinearLayout(a).apply { orientation = android.widget.LinearLayout.VERTICAL }
            GroupReadBar.Step.values().forEach { st -> all.addView(GroupReadBar.view(a, st, if (st == GroupReadBar.Step.DONE) 34 else 14, "Test Group", {}, {}, {}), android.widget.LinearLayout.LayoutParams(-1, -2).apply { topMargin = 40 }) }
            a.setContentView(all)
        }
        shot("group-read-bar", "Open the group you want", "You chose: Test Group", "Read it", "Not this one", "Reading Test Group… 14 people so far", "Finished: 34 people in Test Group", "Check the list", "Stop")
        ins.runOnMainSync { App.top!!.finish() }
        open(NavShell.TAB_HOME); tapWords("Profile"); shot("profile-menu", "All modules", "Settings for this screen", "Half screen")
        ProjectThreadActivity.open(ctx, "ERMS", "ERM-ASG-1"); shot("thread", "Minutes, ERM-X01", "You, to approve", "Approve", "Write an answer", "Reject")
        tapWords("Approve"); shot("thread-confirm")
        ins.runOnMainSync { App.top!!.finish() }
        show(board(), false)
        ProjectThreadActivity.open(ctx, "ERMS", "ERM-ASG-1")
        shot("thread-read-only", "Owner Google sign-in required", "Open source sheet to record a decision")
        ins.runOnMainSync { App.top!!.finish() }
        show(board())
        ProjectThreadActivity.open(ctx, "SIN", "SIN-ASG-2"); shot("thread-answered", "Go ahead with step one.", "Claude")
        ProjectConnectActivity.open(ctx); shot("connect", "Paste the connection code")
        SettingsActivity.open(ctx, "text", ""); shot("settings", "Light or dark", "Top bar", "SINNOGRAM version B")
        for (s in listOf(Look.TOP_WHITE, Look.TOP_GREY, Look.TOP_TEAL)) {
            ins.runOnMainSync { Prefs(ctx).topStyle = s; Look.sync(ctx); App.top!!.finish() }
            open(NavShell.TAB_HOME); shot("home-top-$s", "Hello, Test", "RESULTS")
            open(NavShell.TAB_WAITING); shot("chats-top-$s", "Customers")
            SettingsActivity.open(ctx, "text", ""); shot("settings-top-$s", "Top bar")
        }
        ins.runOnMainSync { Prefs(ctx).topStyle = Look.TOP_BLUE; Look.sync(ctx) }
        assertTrue(NavShell.BAR.size == 5)
        // B17 (SIN-A24): every sentence with the word, under its place; a press goes to that very line
        SearchActivity.open(ctx, "fingerprint"); Thread.sleep(1500); shot("search-sentences", "Places", "in every setting", "AI setup")
        ins.runOnMainSync { App.top!!.finish() }
        SettingsActivity.openWithQuery(ctx, "invite"); Thread.sleep(1200); shot("settings-search", "Settings › Group check", "The sections themselves")
        ins.runOnMainSync {
            val box = App.top!!.window.decorView.findViewWithTag<ViewGroup>(SettingsViews.LINES)
            (0 until box.childCount).map { box.getChildAt(it) }.last { it.hasOnClickListeners() }.performClick()
        }
        Thread.sleep(700); shot("settings-line", "Back to results: “invite”")
        ins.runOnMainSync { App.top!!.finish() }
        // B17 (SIN-A25): the state and the three dots of an AI key; made-up key, nothing is sent
        ins.runOnMainSync { Prefs(ctx).setApiKey("claude", "made-up-key-for-the-test"); AiUsage.saw("claude", "made-up-key-for-the-test", AiUsage.State.CREDIT); Prefs(ctx).setApiKey("openai", "made-up-key-number-two"); AiUsage.saw("openai", "made-up-key-number-two", AiUsage.State.OK) }
        SettingsActivity.open(ctx, "ai_provider", ""); shot("ai-keys", "Connected: it works", "Out of credit", "Disconnected: no key is saved", "Last check:")
        Thread.sleep(1500); shot("ai-keys-still", "Connect with this key")
        tapWords("More for OpenAI"); shot("ai-key-dots")
        ins.runOnMainSync {
            assertTrue(AiKeyMenu.usageWords(AiUsage.Sum(3, 40, 2, 0L, "2026-12-29"), Prefs(ctx)).contains("Last 30 days: 40 calls, 2 of them failed"))
            ProviderConnect.disconnect(ctx, "claude"); ProviderConnect.disconnect(ctx, "openai"); App.top?.finish()
        }
        SettingsActivity.open(ctx, "text", ""); Thread.sleep(900)
        // A100: decisions are written in the sheet while the app cannot prove the owner
        ins.runOnMainSync { App.top!!.finish() }
        show(board(), false)
        open(NavShell.BELL); shot("bell-read-only", "Open source sheet", "Open the checklist")
        // A100: made-up customers, to see the three buttons of a waiting chat
        ins.runOnMainSync {
            val store = ChatStore(ctx); val now = System.currentTimeMillis()
            store.noteIncoming("test|1", "Asha Mfano", "com.whatsapp", false, listOf("Habari, bei ya kozi ya kodi ni kiasi gani?" to now - 720_000))
            store.noteIncoming("test|2", "Juma Mfano", "com.whatsapp", false, listOf("Naomba ratiba ya darasa la jioni" to now - 2_880_000))
        }
        open(NavShell.TAB_HOME); shot("home-with-customers", "2  Reply")
        open(NavShell.TAB_WAITING); shot("chats-with-customers", "Open chat", "Draft reply", "Mark handled")
        ins.runOnMainSync { listOf("test|1", "test|2").forEach { ChatStore(ctx).noteAnswered(it) } }      // leave nothing for the dark walk
        groupFeatures()
        messageLog()
        notes()
        photoReminder()
        messageFromSvt()
    }

    // B19 (SIN-A30): real links with made-up numbers go through the door; WhatsApp is not on the emulator, so nothing can be sent
    private fun messageFromSvt() {
        fun door(body: String) {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("sinnogram://send-message?m=" + SvtLink.pack(body))).setPackage(ctx.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            Thread.sleep(1200)
        }
        MessageBox.list(ctx).forEach { MessageBox.delete(ctx, it.id) }
        val words = "Habari Asha Mfano,\n\nBRELA imetoa namba ya malipo ya kampuni yako.\n\nNamba ya malipo: 99000000001\nKiasi: TSh 95,000\n\nUkilipa, tafadhali nijulishe. Asante."
        door("To: 0700000001\n$words")
        shot("message-from-svt", "Messages to send", "+255 700 000 001", "Namba ya malipo: 99000000001", "Any app or web page can open such a link", "SINNO accessibility is off", "The message waits here", "Do not send: delete it")
        assertTrue("nothing goes by itself", MessageBox.list(ctx).single().text == words && !MessageSender.running)
        door("To: 0700000001\n$words"); assertTrue("the same message stands once", MessageBox.list(ctx).size == 1)
        door("To: +255700000002\nUjumbe wa pili wa mfano"); shot("message-second", "+255 700 000 002", "Also waiting (1)", "+255 700 000 001")
        door("To: Asha\nUjumbe"); shot("message-refused", "This link was refused", "not a valid number", "Nothing was sent.")
        assertTrue("a refused link leaves nothing", MessageBox.list(ctx).size == 2)
        // the button Send, drawn as on a phone with WhatsApp; pressed while accessibility is off, the message must stay
        val a = App.top as MessageSendActivity
        val m = MessageBox.list(ctx).first()
        fun state(st: String, note: String) { MessageBox.mark(ctx, m.id, st, note) }
        ins.runOnMainSync {
            val box = UiKit.card(a)
            MessageSendActivity::class.java.getDeclaredMethod("sendWith", android.widget.LinearLayout::class.java, MessageBox.Item::class.java, String::class.java).apply { isAccessible = true }
                .invoke(a, box, m, "WhatsApp Business")
            a.setContentView(box)
        }
        shot("message-send-button", "It goes from WhatsApp Business", "Send to +255 700 000 001")
        tapWords("Send to +255 700 000 001"); shot("message-not-sent", "Not sent. SINNO accessibility is off. The message waits.")
        assertTrue("still waiting", MessageBox.list(ctx).size == 2)
        state(MessageBox.TRYING, ""); MessageSendActivity.open(ctx, m.id); shot("message-unsure", "Not certain whether it went")
        // the row in Tools stands there only while something waits
        ins.runOnMainSync { a.finish() }
        open(NavShell.TAB_WAITING); shot("message-row", "Messages to send (2)")
        MessageSendActivity.open(ctx, m.id); Thread.sleep(900)
        tapWords("Do not send: delete it"); shot("message-delete")
        ins.runOnMainSync { App.top!!.finish() }
        MessageBox.sent(ctx, m); assertTrue("sent: off the list, remembered", MessageBox.list(ctx).size == 1 && MessageBox.sentBefore(ctx, m.number, m.text) > 0)
        door("To: 0700000001\n$words"); shot("message-again", "You already sent these same words")
        MessageBox.list(ctx).forEach { MessageBox.delete(ctx, it.id) }
        ins.runOnMainSync { App.top!!.finish() }
        open(NavShell.TAB_WAITING); var all = ""; ins.runOnMainSync { all = words(App.top!!.window.decorView) }
        assertTrue("no message, no row", !all.contains("Messages to send"))
    }

    // B18 (SIN-A28): the photo reminder with a made-up chat; WhatsApp is not on the emulator, so nothing is opened
    private fun photoReminder() {
        val p = Prefs(ctx)
        ins.runOnMainSync { p.prEvery = 60; p.prTimes = ""; p.prQueue = "" }
        PhotoReminder.note(ctx, "test|photo", "Asha Mfano", "com.whatsapp", false, 1_000L, 2)
        PhotoReminder.note(ctx, "test|photo", "Asha Mfano", "com.whatsapp", false, 1_000L, 2)
        Thread.sleep(1500)
        assertTrue("one chat, two photos", PhotoReminder.list(ctx).single().count == 2)
        assertTrue("the next reminder is ahead", PhotoReminder.nextAt(ctx) > System.currentTimeMillis())
        PhotoReminder.failed(ctx, PhotoReminder.list(ctx).single(), "made up."); assertTrue("tried once", PhotoReminder.list(ctx).single().tries == 1)
        PhotoReminder.drop(ctx, "test|photo"); assertTrue("read: gone from the list", PhotoReminder.list(ctx).isEmpty())
        ins.runOnMainSync { p.dismissIssue(IssueLog.PHOTO) }
        PhotoReminderActivity.open(ctx)
        shot("photo-reminder", "Remind me to unlock", "When a photo arrives", "Every 1 hour", "Extra repeat", "Beep and voice", "Deep sound", "Kiswahili", "Stay silent", "Try the sounds")
        tapWords("Try the sounds"); Thread.sleep(9500)
        tapWords("Schedule"); shot("photo-reminder-schedule", "Change the schedule", "30 min", "2 hours", "3 hours", "Or at times I choose", "Add a time", "From", "Until", "Save")
        tapWords("2 hours"); assertTrue("nothing changes before Save", p.prEvery == 60)
        tapWords("Save"); shot("photo-reminder-saved", "Every 2 hours"); assertTrue("saved", p.prEvery == 120)
        ins.runOnMainSync {
            val a = App.top!!
            val all = android.widget.LinearLayout(a).apply { orientation = android.widget.LinearLayout.VERTICAL }
            listOf(PhotoReader.countView(a, 3, 5, {}, {}), PhotoReader.readView(a, 1, 3) {}).forEach { all.addView(it, android.widget.LinearLayout.LayoutParams(-1, -2).apply { topMargin = 60 }) }
            a.setContentView(all)
        }
        shot("photo-reminder-bars", "Reading 3 photos in 5 seconds", "Start now", "Not now", "Reading photo 1 of 3", "Stop")
        ins.runOnMainSync { p.prEvery = 60; App.top!!.finish() }
    }

    // B11 (SIN-A18): SINNONOTE with made-up notes; one was sent and answered
    private fun notes() {
        show(board())
        SinnoNote.follow(ctx, ProjectSheets.board)
        val a = SinnoNote.fresh(ctx, "SIN", "Ideas").copy(text = "Kitufe cha mfano\n☐ Rangi\n☐ Jina", who = "Claude")
        assertTrue("kept", SinnoNote.put(ctx, a))
        assertTrue("kept", SinnoNote.put(ctx, SinnoNote.fresh(ctx).copy(text = "Wazo la mfano bila mradi")))
        assertTrue("kept", SinnoNote.put(ctx, SinnoNote.fresh(ctx, "SIN", "Improvements").copy(text = "Noti iliyojibiwa", who = "Claude", thread = "SIN-ASG-2", sentAt = System.currentTimeMillis())))
        SinnoNote.forget()
        assertTrue("read again from the phone", SinnoNote.one(ctx, a.id)?.text == a.text && SinnoNote.all(ctx).size == 3)
        SinnoNoteActivity.open(ctx); shot("sinnonote", "SINNONOTE", "Write a note", "Needs a project", "Wazo la mfano bila mradi", "Notebooks", "My own notebook")
        tapWords("Example messenger"); shot("sinnonote-notebook", "Improvements", "Kitufe cha mfano", "Noti iliyojibiwa", "New page")
        tapWords("Kitufe cha mfano"); shot("sinnonote-note", "Send to Claude", "Change", "Share", "Delete")
        tapWords("Change"); shot("sinnonote-write", "Speak", "Handwrite", "Tidy up", "Which project?", "Who should do it?", "Send to Claude", "Keep on this phone")
        tapWords("Grok"); shot("sinnonote-who", "Send to Grok")
        ins.runOnMainSync { App.top!!.finish() }; ins.waitForIdleSync(); Thread.sleep(800)
        SinnoNote.all(ctx).forEach { SinnoNote.remove(ctx, it.id) }
    }

    // B10 (SIN-A15): the message log with made-up messages, one of them deleted
    private fun messageLog() {
        val now = System.currentTimeMillis(); val key = "com.whatsapp|made-up-log-$look"
        val a = MessageLogRules.Line("Juma Mfano", "Nimetuma malipo ya kwanza leo asubuhi, nitamalizia Ijumaa.", now - 60_000)
        val b = MessageLogRules.Line("Juma Mfano", "Asante sana.", now - 30_000)
        MessageLog.note(ctx, key, "Juma Mfano", false, listOf(a, b)); MessageLog.note(ctx, key, "Juma Mfano", false, listOf(a, b))
        MessageLog.note(ctx, key, "Juma Mfano", false, listOf(a.copy(text = "\uD83D\uDEAB This message was deleted"), b))
        Thread.sleep(1500)
        val mine = MessageLog.find(ctx, "malipo Juma", true)
        assertTrue("the deleted words are kept once: $mine", mine.isNotEmpty() && mine.first().text == a.text && mine.first().deletedAt > 0L && mine.size <= 2)
        assertTrue("the other message is not marked", MessageLog.find(ctx, "Asante", true).isEmpty() && MessageLog.find(ctx, "Asante", false).isNotEmpty())
        MessageLogActivity.open(ctx); shot("message-log", "Message log", "Nimetuma malipo", "Deleted, seen")
        tapWords("Settings"); shot("message-log-settings", "Keep every message", "Open with fingerprint", "What it cannot catch")
        ins.runOnMainSync { App.top!!.finish() }
    }

    // B06 (SIN-A11, SIN-A10): the two group features with made-up groups
    private fun groupFeatures() {
        val p = Prefs(ctx); val now = System.currentTimeMillis()
        ins.runOnMainSync {
            assertTrue("both features start off", look == "dark" || (!p.gkOn && !p.groups))
            p.gkOn = false; p.gkGroups = emptyList(); p.gkLearned = emptyList()      // the second walk starts clean
            listOf("Mfano Tax Group", "Jaribio Accountants", "Mfano Family").forEachIndexed { k, g -> p.setGroupReplyMode("com.whatsapp|made-up-$k", g, GroupFeatures.OFF) }
            val store = ChatStore(ctx)
            listOf("Mfano Tax Group", "Jaribio Accountants", "Mfano Family").forEachIndexed { k, g -> store.noteIncoming("com.whatsapp|made-up-$k", g, "com.whatsapp", true, listOf("Asha Mfano: Habari" to now)) }
            assertTrue("a new group is Off", p.groupReplyMode("com.whatsapp|made-up-2", "Mfano Family") == GroupFeatures.OFF)
        }
        GroupsActivity.open(ctx, GroupsActivity.KNOWLEDGE); shot("group-knowledge-off", "Read and back up", "Mfano Tax Group", "Jaribio Accountants", "0 of 3")
        ins.runOnMainSync {
            p.gkOn = true
            p.gkGroups = GroupFeatures.pick(emptyList(), "com.whatsapp|made-up-0", "Mfano Tax Group", true)
            assertTrue("reading does not turn replies on", !p.groups && !p.groupReplies("com.whatsapp|made-up-0", "Mfano Tax Group"))
        }
        val said = listOf(GroupKnowledge.Seen("Asha Mfano", "When is the last day to file the VAT return?", now - 60_000), GroupKnowledge.Seen("Juma Mfano", "The 20th of the next month.", now - 30_000))
        GroupKnowledge.note(ctx, "com.whatsapp|made-up-0", "Mfano Tax Group", said)
        GroupKnowledge.note(ctx, "com.whatsapp|made-up-0", "Mfano Tax Group (2 messages)", said)
        GroupKnowledge.note(ctx, "com.whatsapp|made-up-2", "Mfano Family", said)
        Thread.sleep(1500)
        val kept = GroupKnowledge.stats(ctx)
        assertTrue("only the ticked group is kept: $kept", kept.keys == setOf("mfano tax group") && (kept["mfano tax group"]!!.count == 2 || look == "dark"))
        assertTrue("search finds a word and a name", GroupKnowledge.search(ctx, "asha VAT").isNotEmpty() && GroupKnowledge.search(ctx, "100%").isEmpty())
        ins.runOnMainSync { p.gkLearned = GroupFeatures.merge(emptyList(), listOf(Triple("When is the last day to file the VAT return?", "The 20th of the next month.", 6), Triple("How do I get a control number for PAYE?", "Open the return, submit it, then print the control number.", 1)), "Mfano Tax Group", now); App.top!!.finish() }
        GroupsActivity.open(ctx, GroupsActivity.KNOWLEDGE); shot("group-knowledge", "1 of 3", "messages, last", "Notification access is off", "Accessibility is off", "Switch it on", "2 new things to look at", "Check my groups now")
        ins.runOnMainSync { fun down(v: View): Boolean { if (v is android.widget.ScrollView && v.isShown) { v.fullScroll(View.FOCUS_DOWN); return true }; return v is ViewGroup && (0 until v.childCount).any { down(v.getChildAt(it)) } }; down(App.top!!.window.decorView) }; shot("group-knowledge-end", "Search the backup")
        tapWords("What was learned"); shot("group-learned", "Question asked 6 times", "Leave out", "Use it")
        ins.runOnMainSync { assertTrue("nothing reaches the AI before Use it", "20th" !in CourseData.forAi(p)) }
        tapWords("Use it"); ins.runOnMainSync { assertTrue("an approved answer reaches the AI", "The 20th of the next month." in CourseData.forAi(p)) }
        tapWords("Used 1"); shot("group-learned-used", "When is the last day")
        ins.runOnMainSync { App.top!!.finish() }
        GroupsActivity.open(ctx, GroupsActivity.REPLIES); shot("group-replies-off", "Reply in groups", "Ask me", "By itself")
        ins.runOnMainSync {
            p.groups = true
            p.setGroupReplyMode("com.whatsapp|made-up-0", "Mfano Tax Group", GroupFeatures.ASK); p.setGroupReplyMode("com.whatsapp|made-up-1", "Jaribio Accountants", GroupFeatures.AUTO)
            fun sends(k: Int, n: String) = GroupGuard.canAutoSend(true, p.groupReplies("com.whatsapp|made-up-$k", n), p.groupApprovalRequired, p.isGroupAutoAllowed("com.whatsapp|made-up-$k", n), false)
            assertTrue("only By itself sends without asking", !sends(0, "Mfano Tax Group") && sends(1, "Jaribio Accountants") && !sends(2, "Mfano Family"))
            assertTrue("Ask me waits for a yes", GroupGuard.skipGroupReason(true, p.groupReplies("com.whatsapp|made-up-0", "Mfano Tax Group"), p.groupApprovalRequired, false) == GroupGuard.NEEDS_APPROVAL)
            App.top!!.finish()
        }
        GroupsActivity.open(ctx, GroupsActivity.REPLIES); shot("group-replies", "Mfano Family", "Off: no answer.")
        ins.runOnMainSync {
            p.groups = false
            assertTrue("switch off = no group is answered", !p.groupReplies("com.whatsapp|made-up-1", "Jaribio Accountants"))
            assertTrue("reading goes on without replies", p.gkReads("com.whatsapp|made-up-0", "Mfano Tax Group"))
            App.top!!.finish()
        }
    }

    // Exercise the actual Settings selector and native resources, including Android 8–11.
    @Test fun chooseAppearanceAndReopen() {
        ins.runOnMainSync {
            FirstRun.done(ctx); AuthStore.setPromptShown(ctx)
            Prefs(ctx).lookMode = Look.MODE_DEVICE
            Look.apply(ctx, Look.MODE_DEVICE)
        }
        open(NavShell.TAB_HOME)
        SettingsActivity.open(ctx, "text", "")
        ins.waitForIdleSync(); Thread.sleep(1200)
        fun choose(index: Int, mode: String, wantDark: Boolean) {
            ins.runOnMainSync {
                fun find(v: View): android.widget.Spinner? {
                    if (v is android.widget.Spinner && v.contentDescription?.toString()?.contains("Same as my phone, Light, Dark") == true) return v
                    if (v is ViewGroup) for (j in 0 until v.childCount) find(v.getChildAt(j))?.let { return it }
                    return null
                }
                val selector = find(App.top!!.window.decorView)
                assertTrue("all three appearance settings must exist", selector != null)
                selector!!.setSelection(index)
            }
            // Native per-app configuration is applied asynchronously on Android 12+.
            // Wait for BOTH the visible activity theme and palette, not a fixed delay.
            var matched = false
            val deadline = android.os.SystemClock.uptimeMillis() + 12_000
            do {
                ins.waitForIdleSync()
                ins.runOnMainSync {
                    val configuration = App.top?.resources?.configuration?.uiMode
                    val visibleDark = configuration?.let { (it and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES }
                    matched = Prefs(ctx).lookMode == mode && Look.dark == wantDark && visibleDark == wantDark
                }
                if (!matched) Thread.sleep(250)
            } while (!matched && android.os.SystemClock.uptimeMillis() < deadline)
            ins.runOnMainSync {
                assertTrue("saved appearance $mode", Prefs(ctx).lookMode == mode)
                assertTrue("resolved palette $mode: expected=$wantDark actual=${Look.dark}", Look.dark == wantDark)
                val dark = App.top!!.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
                assertTrue("native activity resources $mode: expected=$wantDark actual=$dark", (dark == android.content.res.Configuration.UI_MODE_NIGHT_YES) == wantDark)
            }
        }
        choose(1, Look.MODE_LIGHT, false)
        choose(2, Look.MODE_DARK, true)
        open(NavShell.TAB_HOME)
        ins.runOnMainSync {
            assertTrue("theme saved across screen restart", Prefs(ctx).lookMode == Look.MODE_DARK && Look.dark)
        }
        SettingsActivity.open(ctx, "text", "")
        ins.waitForIdleSync(); Thread.sleep(1200)
        // ui-check.sh independently sets the emulator's system night mode before
        // each run. Never derive the expected result from the forced-dark app.
        choose(0, Look.MODE_DEVICE, look == "dark")
        ins.runOnMainSync { App.top?.finish() }
    }

}

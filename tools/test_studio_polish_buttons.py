#!/usr/bin/env python3
"""Smart Reply Studio (polish): Insert only / Send apply the text, and a Copy button copies the draft.
Checks the wiring in FloatingBubble.kt and mirrors the decision made before the text is written (no Android needed)."""
import os
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
FB = open(os.path.join(R, "app/src/main/java/tz/sinnovate/messenger/overlay/FloatingBubble.kt"), encoding="utf-8").read()
fails = []
def ok(c, m):
    if not c: fails.append(m)

st = FB.split("private fun smartReplyStudio(", 1)[1].split("private fun runScreenReply(", 1)[0]
fin = st.split("fun finish(press: Boolean) {", 1)[1].split("send.setOnClickListener", 1)[0]

# buttons wired
ok("send.setOnClickListener { finish(true) }" in st, "Send wired to finish(true)")
ok("insert.setOnClickListener { finish(false) }" in st, "Insert only wired to finish(false)")
ok("if (!ready || draft.text.isNullOrBlank()) return" not in fin, "no silent return when a tap cannot be applied")
# WhatsApp is checked after the Studio closed, with retries while it cannot be read
ok(fin.index("dlg.dismiss()") < fin.index("a11y.readOpenChat()"), "WhatsApp checked after the Studio dialog is dismissed")
ok("tries < 4" in fin and "apply(tries + 1)" in fin, "retry while WhatsApp's chat / box cannot be read")
ok("entryState()?.text.orEmpty()" not in fin, "an unreadable box is no longer treated as an empty box")
# polish still replaces only the selection / whole box, and goes through the same writer
ok("ReplyAssist.applyPolish(entry, sel, value)" in fin, "polish replaces the selection (or whole box) as before")
ok("if (sel != null) sendTextHere(full, press, \"Smart reply\")" in fin, "polish uses sendTextHere(press) – insert without send, send with send")
ok("studioSend(a11y, chat, full, press" in fin, "quoted / copied replies still use studioSend")
ok("now.name != chat.name" in fin, "a different chat is never written to")

# Copy button
ok('val copyDraft = android.widget.Button(ctx).apply { text = "📋 Copy" }' in st, "Copy button in the Studio reply pane")
ok("replyPane.addView(copyDraft)" in st, "Copy button shown on the Reply tab")
cp = st.split("copyDraft.setOnClickListener {", 1)[1].split("}", 3)[0:3]
cp = "copyDraft.setOnClickListener {" + "}".join(cp)
ok("draft.text" in cp and "ClipData.newPlainText" in cp and "setPrimaryClip" in cp, "Copy puts the current draft text on the clipboard")
ok('toast("Copied' in cp, "Copy confirms with a toast")
ok(st.index("replyPane.addView(undo)") < st.index("replyPane.addView(copyDraft)"), "Copy sits under Restore original")

# mirror of the decision in finish(): write / refuse
def decide(chat_same, box, entry):
    if chat_same is False: return "refuse"
    if box is not None and box != entry and box.strip(): return "refuse"
    return "write"
E = "tunatoa vyeti?"
ok(decide(True, E, E) == "write", "polish: box unchanged -> insert / send")
ok(decide(True, "", E) == "write", "polish: box emptied since opening -> still insert / send")
ok(decide(True, None, E) == "write", "polish: box unreadable after retries -> writer tries and reports")
ok(decide(True, "something else", E) == "refuse", "box changed to other text -> left alone")
ok(decide(False, E, E) == "refuse", "other chat open -> nothing written")
ok(decide(True, "", "") == "write", "quoted / copied reply with empty box -> as before")

if fails:
    print("FAILED:"); [print(" -", f) for f in fails]; raise SystemExit(1)
print("test_studio_polish_buttons: all checks passed")

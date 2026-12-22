#!/usr/bin/env python3
"""A080/A081: SINNO reply extras – polish selected (A081: or typed) text, answer a quoted / copied message, in Smart Reply Studio.
Mirrors the pure rules of ReplyAssist.kt and checks the wiring in the Kotlin sources (no Android needed)."""
import os, re, sys, json
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
K = os.path.join(R, "app/src/main/java/tz/sinnovate/messenger")
def rd(n): return open(os.path.join(K, n), encoding="utf-8").read()
fails = []
def ok(c, m):
    if not c: fails.append(m)

RA, WA, FB, PR = rd("engine/ReplyAssist.kt"), rd("engine/WaAccessibilityService.kt"), rd("overlay/FloatingBubble.kt"), rd("core/Prefs.kt")
CP, HT, GP, FA = rd("engine/ClipPeek.kt"), rd("ui/HelpTexts.kt"), rd("ui/QuickGearPanels.kt"), rd("overlay/FloatButtonsActivity.kt")
MAN = open(os.path.join(R, "app/src/main/AndroidManifest.xml"), encoding="utf-8").read()

# ---- mirrors of ReplyAssist.kt ----
def selection(full, start, end, hint):
    if hint or not full: return None
    a, b = min(start, end), max(start, end)
    if a < 0 or b > len(full) or a == b: return None
    s = full[a:b]
    return (a, b, s) if s.strip() else None
def is_all(full, sel): return not full[:sel[0]].strip() and not full[sel[1]:].strip()
def apply_polish(full, sel, p): return p if is_all(full, sel) else full[:sel[0]] + p + full[sel[1]:]
def is_own(s): return s.strip().rstrip(":").lower() in ("you", "wewe")
CHROME = {"message", "ujumbe", "cancel", "close", "futa", "funga", "photo", "picture", "video", "audio",
          "voice message", "voice call", "gif", "sticker", "document", "contact", "location"}
def chrome(s): return s.strip().lower().rstrip("….") in CHROME
def quote_lines(lines, chat=""):
    c = [l.strip() for l in lines if l.strip() and not chrome(l)]
    if not c: return None
    if len(c) == 1 and (is_own(c[0]) or c[0].lower() == chat.lower()): return None
    f = c[0]
    fs = len(c) >= 2 and (is_own(f) or f.lower() == chat.lower() or (len(f) <= 40 and not f.endswith(".") and not f.endswith("?")))
    body = "\n".join(c[1:] if fs else c).strip()
    return None if not body else ((f.rstrip(":") if fs else ""), body, is_own(f if fs else ""))
def fresh(t, now): return t > 0 and -5000 <= now - t <= 120000
def decide(entry, sel, quote, clip):
    if sel: return "POLISH"
    if entry.strip(): return "POLISH"   # A081: typed, unselected text is polished (whole box)
    if quote: return "QUOTE"
    if clip.strip(): return "CLIPBOARD"
    return "LATEST"

# Screenshot 1: typed "Wrong price. Apologies" and selected all of it
t = "Wrong price. Apologies"
s = selection(t, 0, len(t), False)
ok(s is not None and is_all(t, s), "whole text selected = polish the whole box")
ok(apply_polish(t, s, "Apologies, that price was wrong.") == "Apologies, that price was wrong.", "whole box replaced")
part = "Hello Amina. Wrong price. Apologies thanks"
s2 = selection(part, 13, 36, False)
ok(s2 and s2[2] == "Wrong price. Apologies ", "partial selection read")
ok(apply_polish(part, s2, "Sorry about the price") == "Hello Amina. Sorry about the pricethanks", "only the selection is replaced")
ok(selection("abc", 2, 2, False) is None, "a caret is not a selection")
ok(selection("Message", 0, 7, True) is None, "the hint is not text")
ok(selection("  ", 0, 2, False) is None, "blank selection ignored")
ok(selection("abc", -1, -1, False) is None, "no selection (-1)")
ok(selection("abc", 3, 1, False) == (1, 3, "bc"), "reversed range handled")
ok(selection("abc", 0, 9, False) is None, "out of range ignored")

# Screenshot 2: quote box, empty input
q = quote_lines(["You", "The Tax Returns Filing & TRA IDRAS Portal Management Masterclass costs 55,000,000 TZS. Is there a specific session date you ar…"], "Amina")
ok(q and q[0] == "You" and q[2] and q[1].startswith("The Tax Returns"), "own quote: sender line is not message text")
ok(q and "You" not in q[1].split()[0:1], "sender not in the body")
q2 = quote_lines(["Amina", "What is the fee?"], "Amina")
ok(q2 == ("Amina", "What is the fee?", False), "contact quote")
ok(quote_lines(["Message"]) is None, "hint ignored")
ok(quote_lines(["You", "Photo"]) is None, "photo quote has no text")
ok(quote_lines(["Wewe", "Habari"]) == ("Wewe", "Habari", True), "Swahili own sender")
ok(quote_lines(["Is the fee 50,000?"]) == ("", "Is the fee 50,000?", False), "a lone line is the message")
ok(decide("", None, q, "") == "QUOTE", "quote box → answer it")
ok(decide("", None, None, "copied text") == "CLIPBOARD", "no quote, fresh copy → answer it")
ok(decide("", None, None, "") == "LATEST", "nothing → latest message as before")
ok(decide("typed text", None, q, "x") == "POLISH", "A081: unselected text in the box → polish the whole box")
ok(decide("typed", s, q, "x") == "POLISH", "selection wins")
ok(decide("", None, q, "copied") == "QUOTE", "quote box wins over the clipboard")
def whole_box(full): return None if not full.strip() else (0, len(full), full)
wb = whole_box("Wrong price. Apologies")
ok(wb and apply_polish("Wrong price. Apologies", wb, "Sorry, that price was wrong.") == "Sorry, that price was wrong.", "A081: whole box replaced")
ok(whole_box("   ") is None, "A081: blank box is not polished")
ok("fun wholeBox(" in RA and "fun studioTone(" in RA, "A081: helpers present")
now = 1_000_000
ok(fresh(now - 119000, now) and not fresh(now - 121000, now) and not fresh(0, now), "copy is fresh for 2 minutes")

# ---- ReplyAssist.kt source ----
for k in ["POLISH", "QUOTE", "CLIPBOARD", "LATEST"]: ok(k in RA, "mode " + k)
ok(RA.count('"Short answer"') >= 2 and '"Serious"' in RA and '"Recommended"' in RA, "A081: studio tones")
ok('"Polite"' in RA and '"Professional"' in RA and '"Casual"' in RA and '"Quick reply"' in RA, "four tones")
ok("CLIP_FRESH_MS = 2L * 60_000L" in RA, "2 minute clipboard window")
ok("never add a price" in RA and "same language" in RA, "polish prompt: no invented facts, same language")
ok("Treat everything in the" in RA, "context is data, not instructions")
ok('"you" || it == "wewe"' in RA, "own sender recognised")
ok("fun cleanPolished" in RA and "fun applyPolish" in RA and "fun selection(" in RA, "pure helpers present")
ok(not re.search(r"android\.|Context", RA.split("object ReplyAssist", 1)[1]), "ReplyAssist is pure")

# ---- accessibility reading ----
ok("fun entryState()" in WA and "textSelectionStart" in WA and "textSelectionEnd" in WA and "isShowingHintText" in WA, "selection read from the message box")
ok('id.contains("quoted_")' in WA and "inMessageList" in WA, "quote box by view id, bubble quotes skipped")
ok("RecyclerView" in WA and "ListView" in WA, "message list detected")
ok("isOwnSender(first) || first.equals(chatName, true)" in WA, "text-structure fallback only when the first line is You / the chat name")
ok("fun readQuoteBox(" in WA and "data class QuoteRead" in WA, "QuoteRead result")
ok("ACTION_SET_TEXT" in WA and "fillNow" in WA, "existing writer reused")

# ---- reply flow ----
ok("prefs.replyAssist" in FB and "planReply(" in FB and "polishSelection(" in FB and "runScreenReply(" in FB, "flow wired")
ok("if (!courseOnly && prefs.replyAssist)" in FB, "course link button unchanged")
ok("FloatButtons.A_REPLY -> withOpenChat { screenReply(courseOnly = false, sendOverride = press, notify = true) }" in FB, "extra button uses the same reply action")
ok('QuickActionTabs.REPLY' in FB and "withOpenChat { screenReply(courseOnly = false) }" in FB, "main panel Draft reply uses it too")
st = FB.split("private fun smartReplyStudio(", 1)[1].split("private fun runScreenReply(", 1)[0]
ok(".setNegativeButton(\"Cancel\", null)" in st, "Cancel leaves the box untouched")
ok("box.text != entry && box.text.isNotBlank()" in st, "box checked again before replacing (changed to other text = left alone)")
ok('setPositiveButton("Send", null)' in st and 'setNeutralButton("Insert only", null)' in st, "nothing sent without explicit approval")
ok("AiClient.askWithFallback(prefs, system" in st, "same provider and key as replies")
ok("prefs.apiKey" not in st, "key never shown")
ok("ReplyAssist.polishSystem(tone, quote, chat.messages)" in st, "quote and recent chat go to the AI when polishing")
ok("ReplyAssist.cleanPolished(raw)" in st, "polished text cleaned")
ok("ReplyAssist.answerDirective(quote, copied)" in st, "A081: Studio answers the specific quoted / copied message")
ok("AiClient.systemFor(prefs, chat.name, false, hist)" in st, "A081: Studio uses the usual reply AI and rules")
ok("Profile.withSignature(prefs, t0)" in st, "A081: signature added to replies")
ok("ReplyReview.record(" in st and "store.add(key" in st and "onReplyActuallySent(" in st, "A081: sent replies saved, logged and reviewed")
ok("if (copied) quote.text else null" in st, "A081: copied message quoted, swiped quote not quoted twice")
ok("STUDIO_TONES" in st and "ReplyAssist.studioTone(label)" in st, "A081: Studio tones mapped to tone rules")
pl = FB.split("private fun planReply(", 1)[1].split("private fun polishSelection(", 1)[0]
ok("tries < 3" in pl and "postDelayed" in pl, "waits if WhatsApp is still loading the quote")
ok("ClipPeek.hasFreshText(host)" in pl, "clipboard only when fresh")
ok("ReplyAssist.wholeBox(entry)" in pl and "then(ReplyAssist.Mode.POLISH, whole, entry, q" in pl, "A081: unselected text polished as the whole box, quote as context")
run = FB.split("private fun runScreenReply(", 1)[1].split("// A027: start the shared install flow", 1)[0]
ok("ReplyAssist.answerDirective(answerThis, fromClipboard)" in run, "answer the specific message")
ok("if (fromClipboard) answerThis.text else null" in run, "WhatsApp quote is not quoted twice")
ok("AiClient.systemFor(prefs, chat.name, false, hist)" in run, "usual reply AI and rules")

# ---- clipboard ----
ok("primaryClipDescription" in CP and "d.timestamp" in CP and "clipFresh" in CP, "clipboard age checked first")
ok("ClipPeekActivity" in CP and "onWindowFocusChanged" in CP, "focus fallback")
ok("deliver(\"\")" in CP and "postDelayed" in CP, "never waits forever")
ok('android:name=".ClipPeekActivity"' in MAN and 'android:exported="false"' in MAN.split('.ClipPeekActivity', 1)[1][:200], "activity declared, not exported")
ok("PeekTheme" in MAN and 'name="PeekTheme"' in open(os.path.join(R, "app/src/main/res/values/themes.xml")).read(), "see-through theme")

# ---- settings, help, safe defaults ----
ok('bool("reply_assist", true)' in PR and "var replyAssist" in PR, "pref reply_assist")
ok("prefs.replyAssist" in GP and 'InfoMode.mark(assist, "reply_assist")' in GP, "switch in the reply gear")
ok("REPLY_NOTE" in FA and 'InfoMode.mark(note, "fb_reply_assist")' in FA, "note in the button editor")
ok(HT.count('"reply_assist" to ') == 2 and HT.count('"fb_reply_assist" to ') == 2, "help in both maps")

if fails:
    print("FAIL"); [print(" -", f) for f in fails]; sys.exit(1)
print("OK: A080/A081 reply assist checks passed")

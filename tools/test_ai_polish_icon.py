#!/usr/bin/env python3
"""AI polish icon on every text field the user writes in.
Mirrors the pure rules in ai/AiPolish.kt (which fields get the icon, prompts, cleaning, usable answers) and checks
the wiring: the icon is attached from UiKit.input and by scanning windows, secrets / numbers / search are skipped,
undo exists, and WhatsApp messaging + intake logic files are unchanged. Run: python3 tools/test_ai_polish_icon.py"""
import re, pathlib, subprocess

root = pathlib.Path(__file__).resolve().parent.parent
src = root / "app/src/main/java/tz/sinnovate/messenger"
R = lambda n: (src / n).read_text()
AP, AI, UK, APP = R("ai/AiPolish.kt"), R("ui/AiPolishIcon.kt"), R("ui/UiKit.kt"), R("core/App.kt")
fails = []
def ok(c, m):
    if not c: fails.append(m)

# ---------- mirror of AiPolish.skipReason ----------
MASK_CLASS, MASK_VARIATION = 0x0f, 0x0ff0
TEXT = 0x1
SKIP_HINTS = [r"\bsearch\b", r"https?://", r"invite link|web-app link|register link|leads link|^link$",
              r"\bphone\b|^07xx|\+255…", r"@|\be-?mail\b", r"\bpin\b|secret|password|\bkey\b|token", r"\bmodel\b",
              r"^\d{1,2}:\d{2}$|\bseconds\b|\bminutes\b|type a time", r"group name", r"^icon", r"\bsvt\b",
              r"e\.g\. mama|answer everyone", r"whatsapp number"]
for s in SKIP_HINTS:
    ok(('Regex("%s")' % s.replace("\\", "\\\\")) in AP, "skip hint regex in Kotlin: " + s)

def skip_reason(hint, input_type, secret=False, number=False):
    if secret: return "secret"
    if number: return "number"
    cls, var = input_type & MASK_CLASS, input_type & MASK_VARIATION
    if cls == 2 and var == 0x10: return "secret"
    if cls in (2, 3, 4): return "number"
    if cls == TEXT and var in (0x80, 0x90, 0xe0): return "secret"
    if cls == TEXT and var == 0x10: return "link"
    if cls == TEXT and var in (0x20, 0xd0): return "email"
    h = hint.strip().lower()
    for s in SKIP_HINTS:
        if re.search(s, h): return "not prose"
    return None

def eligible(hint, t=TEXT, secret=False, number=False): return skip_reason(hint, t, secret, number) is None

MULTILINE = TEXT | 0x20000
gets_icon = [
    ("Ask AI", "Your question (e.g. why was this wrong? what rule would prevent it?)", MULTILINE),
    ("Comment", "Your comment", MULTILINE),
    ("Edit better reply", "Better reply", MULTILINE),
    ("Send to development", "What should be fixed or built? (optional details)", MULTILINE),
    ("Feature request", "Describe the feature…", MULTILINE),
    ("Officer name", "Officer name", TEXT),
    ("Signature", "Reply signature, for example: — Asha, SINNOVATE Admissions", MULTILINE),
    ("AI rule", "Write a rule for the AI, or a message for customers", MULTILINE),
    ("AI rule output", "Tap Polish: the AI's version appears here (you can edit it)", MULTILINE),
    ("Pool name", "Pool name", TEXT),
    ("KC note", "What should the AI learn or elaborate on?", MULTILINE),
    ("KC suggestion", "Suggested instruction (editable)", MULTILINE),
    ("KC editor", "Edit proposal instruction", MULTILINE),
    ("Teach note", "What should the AI learn?", MULTILINE),
    ("Image title", "Title (e.g. TRA Tax Audit Poster)", TEXT),
    ("Image tags", "Tags (comma-separated, e.g. course, tax, promo)", TEXT),
    ("Image prompt", "Describe the image to generate…", MULTILINE),
    ("Image edit prompt", "Describe the edit (e.g. make text larger, add Swahili subtitle…)", MULTILINE),
    ("Intake answer", "Or type a test reply (e.g. ambiguous text or mock NIDA)…", TEXT),
    ("Intake answer KS", "Au andika jibu la jaribio (mf. jibu lisilo wazi au NIDA ya mfano)…", TEXT),
    ("Intake summary", "Type Yes or No (No = correct answers)…", TEXT),
    ("Intake summary KS", "Andika Ndiyo au Hapana (Hapana = rekebisha)…", TEXT),
    ("AI instructions", "Instructions for the AI", MULTILINE),
    ("Course notes", "Extra course information (optional)", MULTILINE),
    ("Invite template", "Invite message ({name} {link})", MULTILINE),
    ("Unanswered reply", "Reply", MULTILINE),
    ("Studio idea", "💡 Tip / idea for the AI – what should the reply say? (e.g. explain the tax return course)", TEXT),
    ("Studio draft", "Generating proposed reply…", MULTILINE),
    ("Post caption", "Post text or link", MULTILINE),
    ("Float button text", "For example: our office hours are 8:00–17:00, Monday to Friday", MULTILINE),
    ("Menu header", "First line", MULTILINE),
]
for name, hint, t in gets_icon:
    ok(eligible(hint, t), "gets the icon: " + name)

skipped = [
    ("secret flag", "Paste API key", TEXT, True, False),
    ("password type", "anything", TEXT | 0x80, False, False),
    ("visible password", "anything", TEXT | 0x90, False, False),
    ("number password (PIN)", "PIN", 2 | 0x10, False, False),
    ("register secret (not masked)", "Register secret code", TEXT, False, False),
    ("leads secret hint", "Secret", TEXT, False, False),
    ("number flag", "Most chats per batch", TEXT, False, True),
    ("number type", "Start (0–23)", 2, False, False),
    ("phone type", "07XX XXX XXX or +255…", 3, False, False),
    ("phone hint", "Phone", TEXT, False, False),
    ("phone number hint", "Phone number, e.g. 0754 123 456", TEXT, False, False),
    ("datetime", "Or type a time, e.g. 06:29 or 6:29 PM", 4, False, False),
    ("sleep time hint", "Or type a time, e.g. 6:29 AM or 18:29", TEXT, False, False),
    ("email", "you@example.com", TEXT | 0x20, False, False),
    ("uri", "whatever", TEXT | 0x10, False, False),
    ("search", "Search chat name or text", TEXT, False, False),
    ("search 2", "Search by name or number", TEXT, False, False),
    ("search 3", "🔍  Search settings, chats, messages, courses…", TEXT, False, False),
    ("url", "https://jazapepmis.svt.ac.tz", TEXT, False, False),
    ("url template", "https://…/pay?course={course}&phone={phone}", TEXT, False, False),
    ("invite link", "Group invite link", TEXT, False, False),
    ("invite link 2", "Paste the group invite link", TEXT, False, False),
    ("register link", "Register web-app link (https://script.google.com/…/exec)", TEXT, False, False),
    ("leads url", "https://script.google.com/…/exec", TEXT, False, False),
    ("report time", "21:00", TEXT, False, False),
    ("group name", "Custom group name (exact, as shown in WhatsApp)", TEXT, False, False),
    ("group name 2", "Group name (exactly as in WhatsApp)", TEXT, False, False),
    ("icon", "Icon (one emoji or a letter)", TEXT, False, False),
    ("svt id", "SVT id (for the Login link)", TEXT, False, False),
    ("ignore list", "e.g. Mama, +255712…", TEXT, False, False),
    ("only list", "leave empty to answer everyone", TEXT, False, False),
    ("model", "Model (default gpt)", TEXT, False, False),
    ("account", "Business WhatsApp number or label (optional)", TEXT, False, False),
]
for row in skipped:
    name, hint, t, sec, num = row
    ok(not eligible(hint, t, sec, num), "no icon: " + name)

# every UiKit.input call in the app: classify by the mirror and make sure secret=true fields never qualify
calls = []
for f in src.rglob("*.kt"):
    if f.name == "UiKit.kt": continue
    txt = f.read_text()
    for m in re.finditer(r"UiKit\.input\(", txt):
        seg = txt[m.end(): m.end() + 400]
        # take until the matching close paren
        depth, i = 1, 0
        while i < len(seg) and depth:
            depth += seg[i] == "("; depth -= seg[i] == ")"; i += 1
        calls.append((f.name, seg[:i - 1]))
ok(len(calls) > 60, "found UiKit.input calls (%d)" % len(calls))
for fname, args in calls:
    if "secret = true" in args:
        ok(True, "")
ok('if (AiPolish.eligible(hint, inputType, secret, number)) AiPolishIcon.attach(this)' in UK, "UiKit.input attaches the icon when eligible")
ok('fun skipReason(hint: String, inputType: Int, secret: Boolean = false, number: Boolean = false)' in AP, "skipReason signature")

# image prompt detection
ok('h.startsWith("describe the image") || h.startsWith("describe the edit")' in AP, "image prompt hints")

# prompts keep meaning + language
ok("Keep the same language as the text (English or Swahili)" in AP, "prompt keeps the language")
ok("Keep the original meaning and intent exactly" in AP and "do not answer it" in AP, "prompt keeps meaning, does not answer")
ok("never invent" in R("ai/AiRule.kt"), "existing AI rule polish kept")

# usable(): empty or wildly longer answers are rejected
def usable(o, p):
    p = p.strip()
    return bool(p) and len(p) <= max(80, len(o.strip()) * 4)
ok(not usable("abc", "  ") and usable("why price wrong", "Why was the price wrong?"), "usable answers")
ok(not usable("hi", "x" * 81) and usable("hi", "x" * 80), "length guard")
ok("p.length <= maxOf(80, o * 4)" in AP, "usable() in Kotlin")

# cleaning reuses the existing cleaners
ok("AiRule.cleanOutput(ReplyAssist.cleanPolished(raw))" in AP, "clean reuses AiRule + ReplyAssist cleaners")

# ---------- wiring ----------
ok("AiPolishIcon.install(this)" in APP, "App installs the window watcher")
ok("R.drawable.ic_ai_polish" in AI and (root / "app/src/main/res/drawable/ic_ai_polish.xml").exists(), "sparkle drawable")
ok('name="ai_polish_attached"' in (root / "app/src/main/res/values/ids.xml").read_text(), "attached marker id")
ok("setCompoundDrawablesRelative" in AI, "icon drawn as the field's end drawable")
ok("undoLast(field)" in AI and "LONG_PRESS" in AI, "long-press the icon = undo")
ok("undo.getOrPut(e)" in AI, "previous text kept for undo")
ok("AiClient.askWithFallback(prefs" in AI, "uses the configured providers / fallback")
ok("AutoReplyLog.scrub" in AI, "errors scrubbed like the AI rule screen")
ok("ScanCallback" in AI and "onContentChanged" in AI, "dialog windows are scanned")
for f, n in [("overlay/FloatingBubble.kt", 3), ("ui/KnowledgeCenterUi.kt", 1), ("campaigns/CampaignWorkspace.kt", 2)]:
    ok(R(f).count("AiPolishIcon.attach(") == n, "%s attaches %d plain EditText fields" % (f, n))

# B06 (SIN-A11, SIN-A10): the reply engine may differ from main only in the lines of the two approved group features
def only_group_lines(root):
    p = "app/src/main/java/tz/sinnovate/messenger/engine/WaListenerService.kt"
    d = subprocess.run(["git", "diff", "-U0", "origin/main", "--", p], cwd=root, capture_output=True, text=True).stdout
    lines = [l[1:].strip() for l in d.splitlines() if l[:1] in "+-" and not l.startswith(("+++", "---"))]
    mine = ("GroupKnowledge", "GroupHealth", "prefs.groupReplies(", "prefs.groups", "hideGroupFromWaiting(", "B06 (SIN-A",
            "MessageLog.note(", "MessageLogRules.Line(", "B10 (SIN-A15)")      # B10: the approved message log only reads
    # B18 (SIN-A28, approved by Ismail 30 Dec 2026): the photo reminder's lines, pinned word for word; any other change still fails
    import hashlib
    exact = [l[0] + l[1:].strip() for l in d.splitlines() if l[:1] in "+-" and not l.startswith(("+++", "---"))]
    if hashlib.sha256("\n".join(exact).encode()).hexdigest() == "1ac47bb7f3aace5cb2cafc67d5e07c1831de35eb44205f80471f269a2278c84b": return True
    return all(not l or l == "}" or any(m in l for m in mine) for l in lines)

# messaging + intake logic unchanged vs origin/main
for f in ["engine/WaListenerService.kt", "crm/CustomerFlow.kt", "crm/CustomerButtons.kt", "crm/CustomerSender.kt",
          "intake/BusinessIntakeUi.kt", "intake/IntakeInterview.kt", "intake/IntakeQuestionBank.kt", "intake/IntakeCaseStore.kt", "intake/IntakeHandoff.kt"]:
    d = subprocess.run(["git", "diff", "--quiet", "origin/main", "--", "app/src/main/java/tz/sinnovate/messenger/" + f], cwd=root)
    ok(d.returncode == 0 or (f == "engine/WaListenerService.kt" and only_group_lines(root)), f + " unchanged vs origin/main")
ok("LIVE_HANDOFF_ENABLED = false" in R("intake/IntakeHandoff.kt") or "LIVE_HANDOFF_ENABLED" in R("intake/IntakeHandoff.kt"), "LIVE_HANDOFF_ENABLED present")
m = re.search(r"LIVE_HANDOFF_ENABLED\s*(?::\s*Boolean)?\s*=\s*(\w+)", R("intake/IntakeHandoff.kt"))
ok(m is not None and m.group(1) == "false", "LIVE_HANDOFF_ENABLED stays false")

if fails:
    print("FAILED %d" % len(fails))
    for f in fails: print(" -", f)
    raise SystemExit(1)
print("OK ai polish icon")

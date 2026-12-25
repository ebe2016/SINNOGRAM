#!/usr/bin/env python3
"""
File: tools/test_sin173_answer_only_a088.py
Purpose: SIN-173 / SIN-173.01–.06 (A088) – regression test: a customer's question gets the answer only. No numbered
         menu before, instead of or after the answer, no "Hello! How can we help you?" opener; the menu still goes to a
         greeting, an unclear message or an explicit request ("menu", "0", "orodha"). Scope (a): old chatbot menus,
         greetings, "Reply 0" lines and link previews in the chat are ignored, every real question is answered.
What it does: Mirrors the SIN-173 functions of AnswerFirst.kt in Python (word lists read from the Kotlin source),
              runs the exact 17 Dec 2026 conversation (forwarded Facebook post "Become an Expert in TRA Tax Returns &
              IDRAS" + "What is the course duration for TRA Tax Returns?"), Swahili and greeting-only cases, several
              questions and an old bot menu above the real question; runs the same cases through the Cloud API bot
              module (integrations/whatsapp-cloud-bot/answer_first.php) when php is installed and checks they agree;
              checks the wiring (listener, first contact, pre-send gate, reply review, setting default off, help).
Run: python3 tools/test_sin173_answer_only_a088.py
Created: 2026-12-17 (A088)
"""
import json, os, re, shutil, subprocess, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "app/src/main/java/tz/sinnovate/messenger")
def rd(n): return open(os.path.join(SRC, n), encoding="utf-8").read()
AF, WL, CF, G, RR, FB = rd("engine/AnswerFirst.kt"), rd("engine/WaListenerService.kt"), rd("crm/CustomerFlow.kt"), rd("engine/PreSendGate.kt"), rd("review/ReplyReviewLogic.kt"), rd("overlay/FloatingBubble.kt")
PR, CBA, HT = rd("core/Prefs.kt"), rd("crm/CustomerButtonsActivity.kt"), rd("ui/HelpTexts.kt")
RN = open(os.path.join(ROOT, "RELEASE_NOTES.md"), encoding="utf-8").read()
GR = open(os.path.join(ROOT, "app/build.gradle.kts"), encoding="utf-8").read()
PHP = os.path.join(ROOT, "integrations/whatsapp-cloud-bot/answer_first.php")
fails = []
def ok(c, m):
    if not c: fails.append(m)

# ---------------- mirror of AnswerFirst.kt ----------------
def kt_list(name):
    m = re.search(r"val " + name + r" = (?:listOf|setOf)\((.*?)\)\s*\n", AF, re.S)
    return re.findall(r'"([^"]+)"', m.group(1))
Q = kt_list("Q_WORDS"); GREET = set(kt_list("GREETINGS")); MENU_WORDS = set(kt_list("MENU_WORDS")); SW = set(kt_list("SW_WORDS"))
LABELS = re.findall(r'"([^"]+)"', re.search(r"MENU_LABELS = listOf\((.*?)\)", AF, re.S).group(1))
EXTRA = {"sir", "madam", "dada", "kaka", "boss", "team", "sinnovate", "there"}
def clean(t): return re.sub(r"\s+", " ", re.sub(r"[^\w? ]", " ", t.lower(), flags=re.U).replace("_", " ")).strip()
def greeting_only(t):
    c = clean(t).replace("?", "").strip()
    if not c or c in GREET: return True
    w = c.split(" ")
    return len(w) <= 4 and any(c.startswith(g) for g in GREET) and all(any(x in g.split(" ") for g in GREET) or x in EXTRA for x in w)
def is_question(t):
    c = clean(t)
    if not c or greeting_only(t): return False
    if "?" in c: return True
    p = " " + c + " "
    return any(" " + q + " " in p for q in Q) or len(c.split(" ")) >= 6
OPT_A = re.compile(r"^(\d{1,2}|[a-zA-Z])[.)]\s+\S"); OPT_B = re.compile(r"^\d{1,2}\s*[-–:]\s*\S")
def menu_only(r):
    lines = [l.strip() for l in r.splitlines() if l.strip()]
    if len(lines) < 3: return False
    opt = [l for l in lines if OPT_A.search(l) or OPT_B.search(l)]
    if len(opt) < 3: return False
    other = sum(len(l.split()) for l in lines if l not in opt)
    return len(opt) / len(lines) >= 0.6 and other <= 25
def wants_menu(t): return clean(t).replace("?", "").strip() in MENU_WORDS
def show_menu(t): return wants_menu(t) or not is_question(t)
CHROME = re.compile(r"(reply with (a|the) number|reply with one of|reply 0\b|choose a number|pick a number|select a number|"
    r"how can (we|i) help( you)?( today)?\s*\?|how may (we|i) (help|assist)( you)?\s*\?|just type your question|"
    r"to see this menu|jibu kwa namba|jibu 0\b|chagua namba|tuma namba|tunaweza kukusaidiaje|nikusaidie (nini|vipi)|"
    r"andika swali lako|kuona menyu)", re.I)
OPTION = re.compile(r"(?:^|\s)(\d{1,2})[.)]\s+\S")
OPENER = re.compile(r"^\s*(?:(?:hello|hi|hey|dear|greetings|good (?:morning|afternoon|evening)|habari(?: yako| zenu)?|hujambo|"
    r"salaam|karibu|welcome)\b[^.!?,\n]{0,40}[.!?,]|how (?:can|may) (?:we|i) (?:help|assist)(?: you)?(?: today)?\s*\?|"
    r"tunaweza kukusaidiaje\s*\??|nikusaidie (?:nini|vipi)\s*\??|"
    r"thank you for (?:contacting|reaching out to|your interest in)[^.!?\n]{0,60}[.!]|"
    r"asante kwa kuwasiliana[^.!?\n]{0,60}[.!])\s*", re.I)
URL = re.compile(r"\b(?:https?://|www\.)\S+|\b(?:facebook\.com|fb\.me|fb\.watch|fb\.com|wa\.me)/\S*", re.I)
def sentence_start(t, at):
    i = at - 1
    while i >= 0:
        c = t[i]
        if c == "\n" or (c in ".!?:" and (i + 1 >= len(t) or t[i + 1].isspace())): return i + 1
        i -= 1
    return 0
def opener_only(s):
    t = s.strip()
    for _ in range(3):
        m = OPENER.match(t)
        if m: t = t[m.end():].strip()
    return t == ""
def strip_trailing_greeting(t):
    s = t.rstrip()
    for _ in range(2):
        k = min(sentence_start(s, len(s) - 1), len(s))
        last = s[k:].strip()
        if last and k > 0 and OPENER.fullmatch(last + " "): s = s[:k].rstrip()
    return s
def strip_menu(reply, extra=()):
    t = reply.strip(); cut = -1
    starts = [m.start() for m in CHROME.finditer(t)]
    for h in extra:
        h = h.strip()
        if len(h) >= 8:
            k = t.lower().find(h.lower())
            if k >= 0: starts.append(k)
    for k in sorted(starts, reverse=True):
        if len(OPTION.findall(t[k:])) >= 3: cut = sentence_start(t, k); break
    if cut < 0:
        lines = t.split("\n"); j = len(lines)
        while j > 0 and (not lines[j - 1].strip() or re.search(r"^\s*\d{1,2}[.)]\s+\S", lines[j - 1])): j -= 1
        opts = [l for l in lines[j:] if l.strip()]
        known = sum(1 for l in opts if any(x.lower() in l.lower() for x in LABELS))
        if len(opts) >= 3 and known >= 2: cut = len("\n".join(lines[:j]))
    if cut <= 0: return t
    head = t[:cut].rstrip()
    if not head.strip() or opener_only(head): return t
    out = strip_trailing_greeting(head)
    return t if not out.strip() else out
def strip_opener(reply):
    t = reply.strip()
    for _ in range(3):
        m = OPENER.match(t)
        if not m: break
        rest = t[m.end():].strip()
        if not rest: return t
        t = rest[0].upper() + rest[1:]
    return t
def looks_sw(t):
    w = [x for x in clean(t).replace("?", " ").split(" ") if x]
    if not w: return False
    h = sum(1 for x in w if x in SW)
    return h >= 2 or (len(w) <= 3 and h >= 1)
def hint_line(c): return "Jibu 0 kupata menyu." if looks_sw(c) else "Reply 0 for the menu."
def finalize(customer, reply, hint, extra=()):
    if not is_question(customer) or not reply.strip(): return reply
    t = strip_opener(strip_menu(reply, extra))
    if hint and hint_line(customer).lower() not in t.lower(): t = t.rstrip() + "\n\n" + hint_line(customer)
    return t
def check(customer, draft):
    if not is_question(customer): return None
    if menu_only(draft): return "menu-only"
    if strip_menu(draft) != draft.strip(): return "menu-after"
    if strip_opener(draft) != draft.strip(): return "opener"
    return None
def is_menu_option(l):
    m = re.match(r"^\s*\d{1,2}[.)]\s+(.+)$", l)
    return bool(m) and any(m.group(1).strip().lower().startswith(x.lower()) for x in LABELS)
def is_bot_line(line):
    l = line.strip()
    if not l: return True
    if is_menu_option(l): return True
    if CHROME.search(l) and len(l) <= 160:
        rest = re.sub(r"[\s:.,!?–-]+", " ", OPENER.sub(" ", CHROME.sub(" ", l))).strip()
        if not rest or (len(rest.split(" ")) <= 4 and "?" not in rest): return True
    return re.sub(r"[\s:.,!?–|-]+", "", URL.sub("", l)) == ""
def strip_bot(text, keep_links=False):
    out = []
    for line in text.split("\n"):
        m = CHROME.search(line)
        if m and len(OPTION.findall(line[m.start():])) >= 3:
            line = line[:sentence_start(line, m.start())].rstrip()
            if opener_only(line): line = ""
        if is_bot_line(line) and not (keep_links and URL.search(line)): continue
        out.append(line)
    return "\n".join(out).strip()
def is_bot_message(t): return menu_only(t) or strip_bot(t) == ""
def clean_history(msgs):
    out = []
    for role, text in msgs:
        if role == "assistant":
            if not is_bot_message(text): out.append((role, text))
        else:
            t = strip_bot(text, True)
            if t: out.append((role, t))
    return out if any(r == "user" for r, _ in out) else msgs
def asks(q):
    if greeting_only(q): return False
    c = clean(q)
    return "?" in c or any(" " + w + " " in " " + c + " " for w in Q)
def questions(texts):
    out = []
    for raw in texts:
        lines = raw.split("\n")
        last = max([i for i, l in enumerate(lines) if URL.search(l)], default=-1)
        if last >= 0: lines = lines[last + 1:]
        c = strip_bot("\n".join(lines))
        if not c: continue
        for q in re.split(r"(?<=\?)\s+|\n+", c):
            q = q.strip()
            if q and asks(q) and not any(o.lower() == q.lower() for o in out): out.append(q[:300])
    return out[-6:]

# ---------------- the exact conversation (SIN-173.06) ----------------
POST = ("Sinnovate Institute – Become an Expert in TRA Tax Returns & IDRAS Portal Management. Learn to file returns correctly, "
        "avoid penalties and manage your IDRAS account. 5 days live on Zoom.\nhttps://www.facebook.com/share/p/1ABCdefGHij/")
ASK = "What is the course duration for TRA Tax Returns?"
ANSWER = ("The TRA Tax Returns & IDRAS Portal Management course runs for 5 days, Monday to Friday, 18:00–20:30 EAT, live on Zoom. "
          "Would you like the details of the next session?")
MENU = ("Hello! How can we help you? Reply with a number:\n1. List of courses\n2. Next sessions\n3. View course content\n"
        "4. How to pay\n5. Register\n6. Talk to an officer\n\nReply 0 to see this menu again, or just type your question.")
MENU_INLINE = MENU.replace("\n\n", " ").replace("\n", " ")
asked = POST + "\n" + ASK
ok(is_question(asked) and is_question(ASK), ".01 the duration question is a question")
ok(not show_menu(ASK) and not show_menu(asked), ".02 no menu for the question (first contact included)")
for bad in [ANSWER + "\n\n" + MENU, ANSWER + " " + MENU_INLINE, "Hello! How can we help you? " + ANSWER + "\n\n" + MENU,
            "Hi there! " + ANSWER, ANSWER + "\n\nHello!\n1. List of courses\n2. Next sessions\n3. How to pay\n4. Register"]:
    out = finalize(asked, bad, False)
    ok(out == ANSWER, ".06 exact conversation → duration answer only:\n" + bad[:80] + "\n→ " + out)
    ok(check(asked, bad) is not None, ".05 pre-send check flags: " + bad[:60])
ok(finalize(asked, ANSWER, False) == ANSWER and check(asked, ANSWER) is None, "a clean answer is unchanged and not flagged")
ok(check(asked, MENU) == "menu-only", ".05 menu instead of the answer is flagged")
ok(finalize(asked, ANSWER, True) == ANSWER + "\n\nReply 0 for the menu.", ".03 one short line only when the setting is on")
ok(finalize(asked, ANSWER + "\n\nReply 0 for the menu.", True).count("Reply 0") == 1, ".03 never twice")
ok("Hello" not in finalize(asked, "Hello! How can we help you? " + ANSWER, False), ".04 no greeting opener")
# a numbered answer that is NOT the menu stays (course content list)
CONTENT = "The course covers:\n1. Income tax returns\n2. VAT returns\n3. IDRAS registration\n4. Penalties and objections"
ok(finalize("What does the course cover?", CONTENT, False) == CONTENT, "a numbered answer (course content) is kept")

# ---------------- Swahili ----------------
SW_ASK = "Kozi ya TRA Tax Returns inachukua muda gani?"
SW_ANS = "Kozi ya TRA Tax Returns inachukua siku 5, Jumatatu hadi Ijumaa, saa 18:00–20:30 EAT kupitia Zoom."
SW_MENU = "Habari! Tunaweza kukusaidiaje? Jibu kwa namba:\n1. Orodha ya kozi\n2. Ratiba\n3. Jinsi ya kulipa\n4. Jisajili"
ok(is_question(SW_ASK) and not show_menu(SW_ASK), "Swahili question answered, no menu")
ok(finalize(SW_ASK, SW_ANS + "\n\n" + SW_MENU, False) == SW_ANS, "Swahili: menu removed")
ok(finalize(SW_ASK, "Habari! " + SW_ANS, False) == SW_ANS, "Swahili: greeting opener removed")
ok(finalize(SW_ASK, SW_ANS, True).endswith("Jibu 0 kupata menyu."), "Swahili hint line")
for q in ["Ada ya kozi ya VAT ni kiasi gani?", "Mafunzo yanaanza lini?", "Nawezaje kulipa?", "Je kuna cheti?"]:
    ok(is_question(q) and not show_menu(q), "Swahili question: " + q)

# ---------------- greetings and explicit requests still get the menu (.02) ----------------
for g in ["Hi", "Hello", "Habari", "Habari yako", "Mambo", "Good morning", "Asante"]:
    ok(show_menu(g), "greeting gets the menu: " + g)
    ok(finalize(g, MENU, False) == MENU, "menu to a greeting is not stripped: " + g)
    ok(check(g, MENU) is None, "menu to a greeting is not flagged: " + g)
for m in ["menu", "MENU", "0", "Orodha", "menyu", "Naomba menu", "main menu"]:
    ok(wants_menu(m) and show_menu(m), "explicit request: " + m)
ok(not wants_menu("What is on the menu of courses?"), "a question mentioning 'menu' is not a request")

# ---------------- scope (a): bot fragments, several questions ----------------
hist = [("assistant", MENU), ("user", "Hello"), ("assistant", "Hello! How can we help you? Reply with a number: 1. List of courses 2. Next sessions 3. How to pay"),
        ("user", POST), ("user", ASK)]
ch = clean_history(hist)
ok(all("Reply with a number" not in t for _, t in ch), "old bot menus are not given to the AI")
ok(ch[-1] == ("user", ASK) and any("facebook.com" in t for _, t in ch), "the question and the customer's link stay")
ok(questions([POST, ASK]) == [ASK], "old bot menu above + forwarded post: only the real question is answered")
pasted = "Reply 0 to see this menu again, or just type your question.\n1. List of courses\n2. Next sessions\n3. How to pay\nHow much is the VAT course?"
ok(questions([pasted]) == ["How much is the VAT course?"], "pasted bot menu lines are ignored")
two = "What is the fee for the TRA Tax Returns course? And when does the next class start?"
ok(questions([two]) == ["What is the fee for the TRA Tax Returns course?", "And when does the next class start?"], "two questions in one message")
ok(questions(["What is the fee?", "Do you give a certificate?"]) == ["What is the fee?", "Do you give a certificate?"], "two questions in two messages")
ok(questions(["Bei ya kozi ni kiasi gani? Mnatoa cheti?"]) == ["Bei ya kozi ni kiasi gani?", "Mnatoa cheti?"], "two Swahili questions")
ok(questions(["Hi", "Hello! How can we help you? Reply with a number: 1. List of courses 2. Next sessions 3. How to pay"]) == [], "greetings and menus are not questions")
ok(questions(["https://www.facebook.com/share/p/1ABCdefGHij/"]) == [], "a bare link preview is not a question")
ok(is_bot_message(MENU) and is_bot_message("Reply 0 to see this menu again, or just type your question.") and not is_bot_message(ANSWER), "bot message detection")

# ---------------- Cloud API bot module (php) gives the same results ----------------
CASES = {"finalize": [[asked, ANSWER + "\n\n" + MENU, False], [asked, ANSWER + " " + MENU_INLINE, False], [asked, "Hello! How can we help you? " + ANSWER, False],
                      [SW_ASK, SW_ANS + "\n\n" + SW_MENU, False], [SW_ASK, SW_ANS, True], [asked, ANSWER, True], ["Hi", MENU, False],
                      ["What does the course cover?", CONTENT, False]],
         "show_menu": [ASK, SW_ASK, "Hi", "Habari", "menu", "0", "orodha", "Mambo"],
         "questions": [[POST, ASK], [pasted], [two], ["Bei ya kozi ni kiasi gani? Mnatoa cheti?"], ["Hi", MENU_INLINE]]}
py = {"finalize": [finalize(a, b, c) for a, b, c in CASES["finalize"]], "show_menu": [show_menu(x) for x in CASES["show_menu"]],
      "questions": [questions(x) for x in CASES["questions"]]}
php_src = open(PHP, encoding="utf-8").read()
for fn in ["sinno_finalize", "sinno_show_menu", "sinno_wants_menu", "sinno_strip_menu", "sinno_strip_greeting_opener",
           "sinno_customer_questions", "sinno_questions_directive", "sinno_strip_bot_fragments"]:
    ok("function " + fn + "(" in php_src, "PHP has " + fn)
ok(re.findall(r"'([^']+)'", re.search(r"SINNO_MENU_WORDS = \[(.*?)\];", php_src, re.S).group(1)) == kt_list("MENU_WORDS"), "PHP menu words = Kotlin")
ok("return sinno_finalize($text, $answer, false, [$menuText]);" in php_src and "if (sinno_show_menu($text)) return $menuText;" in php_src,
   "PHP first contact: answer only, menu only for greeting / unclear / request")
if shutil.which("php"):
    runner = ("<?php require '" + PHP.replace("'", "\\'") + "'; $c = json_decode(stream_get_contents(STDIN), true);"
              "$o = ['finalize' => [], 'show_menu' => [], 'questions' => []];"
              "foreach ($c['finalize'] as $x) $o['finalize'][] = sinno_finalize($x[0], $x[1], $x[2]);"
              "foreach ($c['show_menu'] as $x) $o['show_menu'][] = sinno_show_menu($x);"
              "foreach ($c['questions'] as $x) $o['questions'][] = sinno_customer_questions($x);"
              "echo json_encode($o);")
    r = subprocess.run(["php", "-r", runner[5:]], input=json.dumps(CASES), capture_output=True, text=True)
    ok(r.returncode == 0, "php run: " + r.stderr[:300])
    if r.returncode == 0:
        got = json.loads(r.stdout)
        for k in py:
            for i, (a, b) in enumerate(zip(py[k], got[k])):
                ok(a == b, "PHP differs from AnswerFirst.kt (%s #%d):\n  kt : %r\n  php: %r" % (k, i, a, b))
else:
    print("(php not installed – PHP run skipped; the build checks the structure only)")

# ---------------- wiring ----------------
ok("AnswerFirst.wantsMenu(text)) return menu(ctx, prefs, chat)" in CF, ".02 explicit menu request at any time")
ok("if (AnswerFirst.showMenu(text)) return menu(ctx, prefs, chat)" in CF and "menuAfter" not in CF, ".02 first contact: menu only for greeting / unclear")
ok("AnswerFirst.finalize(askedNow, text, false, menuWords)" in WL, ".05 answer only BEFORE the pre-send gate")
ok("AnswerFirst.finalize(askedNow, gate.text, prefs.cbMenuHint && prefs.cbOn && !p.isGroup, menuWords)" in WL, ".05/.03 answer only AFTER the gate, hint only when the setting is on")
ok("PreSendGate.check(prefs, system, askedNow, ctxLine, answerOnly," in WL, "the gate reviews the answer-only text")
ok("withMenuAfter" not in WL and "takeMenuAfter" not in WL, "AI-11.03 menu-after removed")
ok("AnswerFirst.cleanHistory(withLivePhotos(p, win))" in WL and "AnswerFirst.questionsDirective(questions)" in WL, "(a) bot fragments dropped, every question listed")
ok("AnswerFirst.cleanHistory(hist)" in FB and "AnswerFirst.finalize(askedNow, text1" in FB, "on-screen SINNO reply: same rules")
ok("stripMenu(draft) != draft.trim()" in AF and "stripGreetingOpener(draft) != draft.trim()" in AF, ".05 pre-send check flags menu after / opener")
ok("AnswerFirst.check(customer, reply)" in G, "pre-send gate uses the check")
ok("SIN-173" in RR and "question_coverage" in RR and "Hello! How can we help you?" in RR, ".05 reply review flags menu / greeting")
ok("never add the menu after your answer" in AF and "do not open with a greeting" in AF, "prompt rule")
ok('bool("cb_menu_hint", false)' in PR, ".03 setting default OFF")
ok("prefs.cbMenuHint" in CBA and 'InfoMode.mark(hint, "cb_menu_hint")' in CBA, ".03 setting next to the customer-button settings")
ok(HT.count('"cb_menu_hint" to ') == 2, "help text in both maps")
ok(int(re.search(r"versionCode = (\d+)", GR).group(1)) >= 88, "version A088 or later")
# A089 (SIN-A01): look up the A088 entry itself, so later releases on top keep this check valid
starts = [m.start() for m in re.finditer(r"(?m)^(?:[A-Z]\d{3}|[B-Z]\d{2}) – ", RN)]
a088 = next((RN[st:(starts[i + 1] if i + 1 < len(starts) else len(RN))] for i, st in enumerate(starts) if RN.startswith("A088 – ", st)), "")
ok("SIN-173" in a088 and "AI-11.03" in a088, "release notes: SIN-173 replaces AI-11.03")

if fails:
    print("FAIL test_sin173_answer_only_a088:"); [print(" -", f) for f in fails]; sys.exit(1)
print("OK test_sin173_answer_only_a088")

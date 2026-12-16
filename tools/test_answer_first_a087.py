#!/usr/bin/env python3
"""
File: tools/test_answer_first_a087.py
Purpose: AI-11.01–AI-11.08 (SIN-CR-20261216-001, A087) – checks the answer-first rule without a phone.
What it does: Mirrors AnswerFirst.kt (question / greeting detection, menu-only detection, the pre-send check,
              answer-then-menu) on English and Swahili scenarios, and checks the wiring: the rule is in every AI's
              system prompt BEFORE the language rule, the pre-send gate uses allFixed (answer-first), the first
              contact menu no longer replaces an answer to a question (greetings still get the menu), the menu is added
              after the reviewed answer, the PHP Cloud API bot module has the same rule, help/versions/release notes.
Run: python3 tools/test_answer_first_a087.py
Created: 2026-12-16 (A087)
"""
import os, re, subprocess, shutil
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "app/src/main/java/tz/sinnovate/messenger")
def rd(n): return open(os.path.join(SRC, n), encoding="utf-8").read()
AF = rd("AnswerFirst.kt"); AI = rd("AiClient.kt"); G = rd("PreSendGate.kt"); CF = rd("CustomerFlow.kt"); WL = rd("WaListenerService.kt")
GR = open(os.path.join(ROOT, "app/build.gradle.kts"), encoding="utf-8").read()
RN = open(os.path.join(ROOT, "RELEASE_NOTES.md"), encoding="utf-8").read()
PHP = os.path.join(ROOT, "integrations/whatsapp-cloud-bot/answer_first.php")
fails = []
def ok(c, m):
    if not c: fails.append(m)

# ---- mirror of AnswerFirst.kt (word lists read from the Kotlin source so they cannot drift) ----
def kt_list(name):
    m = re.search(name + r" = (?:listOf|setOf)\((.*?)\n    \)", AF, re.S)
    return re.findall(r'"([^"]+)"', m.group(1))
Q = kt_list("Q_WORDS"); GREET = set(kt_list("GREETINGS"))
EXTRA = {"sir", "madam", "dada", "kaka", "boss", "team", "sinnovate", "there"}
def clean(t): return re.sub(r"\s+", " ", re.sub(r"[^\w? ]", " ", t.lower(), flags=re.U)).strip().replace("_", " ")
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
    if any(" " + q + " " in p for q in Q): return True
    return len(c.split(" ")) >= 6
OPT = re.compile(r"^(\d{1,2}|[a-zA-Z])[.)]\s+\S"); OPT2 = re.compile(r"^\d{1,2}\s*[-–:]\s*\S")
def menu_only(r):
    lines = [l.strip() for l in r.splitlines() if l.strip()]
    if len(lines) < 3: return False
    opt = [l for l in lines if OPT.search(l) or OPT2.search(l)]
    if len(opt) < 3: return False
    other = sum(len(l.split()) for l in lines if l not in opt)
    return len(opt) / len(lines) >= 0.6 and other <= 25

# AI-11.04: greetings are not questions (menu still sent)
for g in ["Hi", "Hello", "Habari", "Habari yako", "Mambo", "Vipi", "Good morning sir", "Asante", "ok"]:
    ok(not is_question(g), "greeting treated as a question: " + g)
# AI-11.01/.03: real questions in English and Swahili
for q in ["What is the fee for the VAT course?", "How do I register", "When does the IDRAS class start",
          "Bei ya kozi ya IDRAS ni kiasi gani", "Nataka kujisajili", "Mnatoa cheti?", "Je kuna darasa jumamosi",
          "I saw your advert about tax returns filing training this weekend", "Vipi naweza kulipa ada"]:
    ok(is_question(q), "question not recognised: " + q)
MENU = "Welcome to Sinnovate Institute! Reply with a number:\n1. Courses\n2. Next sessions\n3. How to pay\n4. Register\n0. Main menu"
ANSWER = "The VAT course fee is TSh 150,000.\nIt starts on 20 December.\nYou can register on the course page."
ok(menu_only(MENU), "menu not recognised")
ok(not menu_only(ANSWER), "answer taken for a menu")
# AI-11.05: pre-send check fires only for a menu-only reply to a question
ok(is_question("What is the fee?") and menu_only(MENU), "menu-only reply to a question must be flagged")
ok(not (is_question("Hi") and menu_only(MENU)), "menu after a greeting must not be flagged")

# ---- wiring ----
ok("fun promptRule()" in AF and "ANSWER-FIRST RULE" in AF, "AnswerFirst.promptRule")
li = AI.find("AnswerFirst.promptRule()"); ll = AI.find("LANGUAGE RULE (this overrides")
ok(li > 0 and ll > li, "answer-first rule must be in systemFor before the language rule (AI-11.06)")
ok("fun allFixed(" in G and "AnswerFirst.check(customer, reply)" in G, "PreSendGate.allFixed with answer-first")
ok(G.count("allFixed(") >= 3, "gate uses allFixed in Basic and in the review loop")
ok("if (!AnswerFirst.isQuestion(text)) return menu(ctx, prefs, chat)" in CF and "menuAfter.add(key)" in CF,
   "first contact: greeting → menu, question → AI answer (AI-11.03/.04)")
ok("fun takeMenuAfter(" in CF, "CustomerFlow.takeMenuAfter")
ok("CustomerFlow.takeMenuAfter(this, prefs, store.chat(p.chatKey))" in WL and "AnswerFirst.withMenuAfter(gate.text, menuAfter)" in WL,
   "menu added after the reviewed answer")
ti = WL.find("CustomerFlow.takeMenuAfter"); hi = WL.find('if (gate.action == "hold")', ti - 400)
ok(ti > 0 and hi > ti, "pending menu is taken before a held reply (never added to a later reply)")
ok("PreSendGate.allFixed(text," in WL, "trace shows the answer-first check")

# AI-11.07: the Cloud API bot module has the same rule and word lists
php = open(PHP, encoding="utf-8").read()
ok("ANSWER-FIRST RULE" in php and "function sinno_first_contact_reply" in php and "function sinno_menu_only" in php, "PHP module functions")
pq = re.findall(r"'([^']+)'", re.search(r"SINNO_Q_WORDS = \[(.*?)\];", php, re.S).group(1))
ok(pq == Q, "PHP question words match AnswerFirst.kt")
pg = re.findall(r"'([^']+)'", re.search(r"SINNO_GREETINGS = \[(.*?)\];", php, re.S).group(1))
ok(set(pg) == GREET, "PHP greetings match AnswerFirst.kt")
rule_kt = "".join(re.findall(r'"((?:[^"\\]|\\.)*)"', AF[AF.find("fun promptRule()"):AF.find("// [AF_P008]")]))
rule_php = "".join(re.findall(r'"((?:[^"\\]|\\.)*)"', php[php.find("function sinno_answer_first_rule"):php.find("// [AFP_P008]")]))
ok(rule_kt == rule_php, "PHP rule text matches the Kotlin rule text")
if shutil.which("php"):
    r = subprocess.run(["php", "-l", PHP], capture_output=True, text=True)
    ok(r.returncode == 0, "PHP syntax: " + r.stdout + r.stderr)

ok(int(re.search(r"versionCode = (\d+)", GR).group(1)) >= 87, "version A087 or later")
ok("AI-11" in RN and "SIN-CR-20261216-001" in RN, "release notes name AI-11 and the change request")

if fails:
    print("FAIL test_answer_first_a087:"); [print(" -", f) for f in fails]; raise SystemExit(1)
print("OK test_answer_first_a087")

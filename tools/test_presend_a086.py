#!/usr/bin/env python3
"""
File: tools/test_presend_a086.py
Purpose: AI-09 (A086) – checks the pre-send quality gate without a phone.
What it does: Mirrors PreSendGate's pure rules (amount extraction, known fees from cents, fixed checks, decision
              table) on the real mistake of 16 Dec 10:05 and checks the wiring: the gate runs after the draft and
              before sending, a held reply is never sent (Officer list + mistake alert), fail-closed when the reviewer
              fails, max 2 revision rounds, the reviewer is told the reply is NOT sent yet, Officer hand-overs pass,
              modes and default, settings dropdown, help texts, trace steps, version A086 and release notes.
Run: python3 tools/test_presend_a086.py
Created: 2026-12-16 (A086)
"""
import os, re, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "app/src/main/java/tz/sinnovate/messenger")
def rd(n): return open(os.path.join(SRC, n), encoding="utf-8").read()
G = rd("engine/PreSendGate.kt"); WL = rd("engine/WaListenerService.kt"); PREFS = rd("core/Prefs.kt"); SET = rd("settings/SettingsActivity.kt"); HELP = rd("ui/HelpTexts.kt")
GR = open(os.path.join(ROOT, "app/build.gradle.kts"), encoding="utf-8").read()
RN = open(os.path.join(ROOT, "RELEASE_NOTES.md"), encoding="utf-8").read()
fails = []
def ok(c, m):
    if not c: fails.append(m)

def amounts(t):
    out = []
    for m in re.finditer(r"(?i)(?:tsh\.?|tzs|shs?\.?)\s*([0-9][0-9,.\s]{2,12}[0-9])", t):
        v = re.sub(r"[,.\s]", "", m.group(1))
        if v.isdigit(): out.append(int(v))
    for m in re.finditer(r"([0-9][0-9,]{2,12})\s*/=", t):
        v = m.group(1).replace(",", "")
        if v.isdigit(): out.append(int(v))
    return list(dict.fromkeys(out))
ok(amounts("Fee: TSh 550,000 • later Tsh 450000 or 1,200,000/=") == [550000, 450000, 1200000], "amounts")
ok(amounts("Course 1, 5 days") == [], "no false amounts")
fees = {550000, 1200000}
def fixed(reply, fees, nums):
    p = []
    for a in amounts(reply):
        if a >= 1000 and a not in fees: p.append("fee")
    for m in re.finditer(r"(?i)\b(?:course|kozi)\s*(?:namba|no\.?|number|#)?\s*(\d{1,2})\b", reply):
        if int(m.group(1)) not in nums: p.append("name")
    if re.search(r"(?i)zoom\.us/|meet\.google\.com/", reply): p.append("link")
    return p
real = "Hii ni kozi ya Master TRA IDRAS & Tax Filing, course namba 1 yetu. Fee: TSh 550,000"
ok(fixed(real, fees, {1, 2, 3, 4}) == [], "the 16 Dec mistake passes fixed checks – the AI review is what stops it")
ok(fixed("Ada ni TSh 450,000 kwa Kozi namba 9", fees, {1, 2, 3, 4}) == ["fee", "name"], "wrong fee and course caught")
ok(fixed("Join: https://zoom.us/j/123", fees, {1}) == ["link"], "class link caught")
def decide(mode, verdict, has_corr, rnd):
    if verdict == "ok": return "send"
    if verdict == "minor" and mode != 3: return "send"
    if has_corr and rnd < 2: return "revise"
    return "hold"
ok(decide(2, "material", True, 0) == "revise" and decide(2, "material", True, 2) == "hold" and decide(2, "material", False, 0) == "hold", "material: revise up to 2 rounds, else hold")
ok(decide(2, "minor", False, 0) == "send" and decide(3, "minor", False, 0) == "hold" and decide(3, "minor", True, 0) == "revise", "strict fixes minor")

ok('verdict == "minor" && mode != STRICT -> "send"' in G and "hasCorrected && round < MAX_ROUNDS -> \"revise\"" in G and "MAX_ROUNDS = 2" in G, "Kotlin decision table")
ok('"(?i)(?:tsh\\\\.?|tzs|shs?\\\\.?)' in G, "Kotlin amount rule")
ok('"price_cents", "discount_price_cents", "non_tz_price_cents"' in G and "it / 100" in G, "fees from cents")
ok("Reviewer not reachable" in G and "held for you" in G and "No reviewer connected" in G, "fail-closed")
ok('and they have NOT been sent yet' in G, "reviewer told it is pre-send")
ok("if (mode == HUMAN) return Decision(\"hold\"" in G, "human approval holds all")
i_draft = WL.find("tr(p, ActivityTrace.K_DRAFT, ActivityTrace.OK,"); i_gate = WL.find("PreSendGate.check("); i_send = WL.find("main.post { if (p.force) send(p, prov, out) else typeThenSend(p, prov, out) }")
ok(0 < i_draft < i_gate < i_send, "gate runs after the draft and before sending")
ok('if (gate.action == "hold") {\n                    main.post { holdForApproval(p, prov, asked, text, gate) }\n                    return@execute' in WL, "held reply is not sent")
ok("fun holdForApproval(" in WL and "store.noteOfficer(p.chatKey" in WL.split("fun holdForApproval(")[1][:900] and "MistakeAlerts.notifyFinding" in WL.split("fun holdForApproval(")[1][:1600], "held: Officer list + alert")
ok('if (p.officer) PreSendGate.Decision("send"' in WL, "Officer hand-over passes")
ok('int("ps_mode", -1)' in PREFS and "PreSendGate.SMART else PreSendGate.BASIC" in PREFS, "default Smart with Claude, else Basic")
ok("Check replies before sending (AI-09)" in SET and 'InfoMode.mark(psDd, "ps_mode")' in SET, "settings dropdown")
ok(HELP.count('"ps_mode"') == 2, "help texts")
ok(int(re.search(r"versionCode = (\d+)", GR).group(1)) >= 86, "version A086 or later")  # A087: later versions allowed
ok("A086 –" in RN and RN.find("A086 –") < RN.find("A085 –"), "release notes newest first")  # A087: A086 may follow a newer entry
ok("Created: 2026-12-16 (A086)" in G, "header")
if fails:
    print("FAIL:", *fails, sep="\n  "); sys.exit(1)
print("test_presend_a086: all checks passed")

#!/usr/bin/env python3
"""
File: tools/test_activity_inspector_a083.py
Purpose: AUD-01 (A083) – checks the AI Activity Inspector without a phone.
What it does: Mirrors the pure rules of ActivityTrace.kt (keep 300 / 14 days, first failure, outcome from the send
              message) and of the screen's filter, and checks the wiring: the engine records the customer message,
              context, photo, Gemini (not built, AI-06), SVT knowledge, instructions, draft, validation and review (not
              built, AI-09), revisions, every send / fail / held outcome on both send paths; the post-send supervisor
              step is joined from Reply review; no API key or system prompt text is stored; screen, settings entry,
              search, manifest and help texts exist.
Run: python3 tools/test_activity_inspector_a083.py
Created: 2026-12-15 (A083)
"""
import os, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "app/src/main/java/tz/sinnovate/messenger")
def rd(n): return open(os.path.join(SRC, n), encoding="utf-8").read()
AT = rd("review/ActivityTrace.kt"); UI = rd("review/ActivityInspectorActivity.kt"); SVC = rd("engine/WaListenerService.kt")
RR = rd("review/ReplyReview.kt"); SET = rd("settings/SettingsActivity.kt"); HELP = rd("ui/HelpTexts.kt"); IDX = rd("ui/SearchIndex.kt"); NAV = rd("ui/SearchNav.kt")
MAN = open(os.path.join(ROOT, "app/src/main/AndroidManifest.xml"), encoding="utf-8").read()
fails = []
def ok(c, m):
    if not c: fails.append(m)

DAY = 86_400_000
def keep(lst, now): return sorted([t for t in lst if now - t["start"] <= 14 * DAY], key=lambda t: -t["start"])[:300]
now = 100 * DAY
lst = [{"start": now - i * 3_600_000} for i in range(500)]
k = keep(lst, now)
ok(len(k) == 300 and k[0]["start"] == now, "newest 300")
ok(all(now - t["start"] <= 14 * DAY for t in keep([{"start": now - 15 * DAY}, {"start": now}], now)) and len(keep([{"start": now - 15 * DAY}], now)) == 0, "14 days")
ok("const val MAX = 300" in AT and "KEEP_MS = 14L * 24 * 3_600_000" in AT, "limits in Kotlin")

def first_failure(steps): return next((s for s in steps if s == "FAIL"), None)
ok(first_failure(["OK", "SKIP", "FAIL", "FAIL"]) == "FAIL" and first_failure(["OK"]) is None, "first failure")
ok("t.steps.firstOrNull { it.status == FAIL }" in AT, "Kotlin first failure")

def outcome(msg):
    if msg == "Sent" or msg.startswith("Sent:"): return "sent"
    if msg.startswith("Reply written"): return "draft"
    return "failed"
ok(outcome("Sent") == "sent" and outcome("Reply written – tap Send") == "draft" and outcome("Chat not open") == "failed", "outcome")

def matches(outc, filt, q, mistake, chat="Asha", reply="Bei ni 150,000"):
    f = {"sent": outc in ("sent", "draft"), "failed": outc in ("failed", "skipped"), "mistake": mistake}.get(filt, True)
    if not f: return False
    q = q.strip().lower()
    return not q or q in chat.lower() or q in reply.lower()
ok(matches("sent", "sent", "", False) and not matches("failed", "sent", "", False), "filter sent")
ok(matches("skipped", "failed", "", False) and matches("sent", "mistake", "", True) and not matches("sent", "mistake", "", False), "filter failed / mistake")
ok(matches("sent", "all", "150,000", False) and not matches("sent", "all", "zoom", False), "search texts")

for k_ in ["K_MESSAGE", "K_CONTEXT", "K_GEMINI", "K_KNOWLEDGE", "K_INSTRUCTIONS", "K_DRAFT", "K_VALIDATION", "K_REVIEW", "K_REVISION", "K_SEND"]:
    ok(f"ActivityTrace.{k_}" in SVC, "engine records " + k_)
ok("ActivityTrace.K_IMAGE" in SVC, "photo outcome recorded")
ok('ActivityTrace.NOT_BUILT,\n                    "Not consulted – the Gemini image gateway (AI-06)' in SVC, "Gemini gap visible (AI-06)")
# A086: AI-09 is built – validation and review are now recorded from the pre-send gate (before A086: shown as gaps)
ok(("No automatic checks before sending yet (AI-09" in SVC and "No independent review before sending yet (AI-09" in SVC)
   or ("tr(p, ActivityTrace.K_VALIDATION" in SVC and "tr(p, ActivityTrace.K_REVIEW" in SVC and "PreSendGate.check(" in SVC), "AI-09 gap visible or AI-09 recorded")
ok(SVC.count("trEnd(p, ActivityTrace.O_FAILED") >= 4 and "trEnd(p, ActivityTrace.O_SENT" in SVC and "trEnd(p, ActivityTrace.O_SKIPPED" in SVC and "trEnd(p, oc, msg, text, provider)" in SVC,
   "every outcome recorded on both send paths")
ok("prefs.systemPrompt.length" in SVC and "prefs.systemPrompt)" not in SVC.split("K_INSTRUCTIONS")[1][:400], "only the size/version of the instructions, not the text")
ok("apiKey" not in AT and "apiKey" not in UI, "no keys in the record")
ok("fun resultFor(ctx: Context, chat: String, reply: String): Item?" in RR and "ReplyReview.resultFor(ctx, t.chat, t.reply)" in AT, "post-send supervisor joined from Reply review")
ok("ActivityInspectorActivity.open(this)" in SET and 'android:name=".ActivityInspectorActivity"' in MAN, "entry + manifest")
ok('"screen:inspector"' in IDX and '"inspector" -> ActivityInspectorActivity.open(c)' in NAV, "search")
for k_ in ["aud_intro", "aud_filter", "aud_search", "aud_item", "aud_clear"]:
    ok(f'"{k_}" to "' in HELP, "help " + k_)
for n, s in [("review/ActivityTrace.kt", AT), ("review/ActivityInspectorActivity.kt", UI)]:
    ok(s.startswith("/*") and "Created: 2026-12-15 (A083)" in s[:2500], n + " header")
if fails:
    print("FAIL"); [print(" -", f) for f in fails]; sys.exit(1)
print("activity inspector a083 ok")

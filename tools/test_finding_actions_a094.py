#!/usr/bin/env python3
"""
File: tools/test_finding_actions_a094.py
Purpose: SIN-A06 (A094) – checks the command options and Archive on a reply-review "Material mistake" sheet.
What it does: Checks the ⋮ menu beside the title and each of the five parts, the eight commands (Copy, Edit,
              Comment, Ask AI, Send to Instructions Centre, Send to development, Send to chat, Share), that Edit is
              only for Better reply / instruction line, that Send to chat only types the text (never sends), that the
              Instructions Centre gets a proposal (numbered INS-NNNN when accepted), that development uses the
              feature-requests sheet without touching the user's draft, Archive / Unarchive / Archived list and the
              🔔 count, history, version A094 and release notes.
Run: python3 tools/test_finding_actions_a094.py
Created: 2026-12-21 (A094)
"""
import os, re, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "app/src/main/java/tz/sinnovate/messenger")
def rd(p): return open(os.path.join(SRC, p), encoding="utf-8").read()
FA = rd("review/FindingActions.kt"); UI = rd("review/ReplyReviewUi.kt"); RR = rd("review/ReplyReview.kt")
KC = rd("ai/KnowledgeCenterStore.kt"); FR = rd("account/FeatureRequest.kt"); IR = rd("ai/InstructionRegister.kt")
GR = open(os.path.join(ROOT, "app/build.gradle.kts"), encoding="utf-8").read()
RN = open(os.path.join(ROOT, "RELEASE_NOTES.md"), encoding="utf-8").read()
fails = []
def ok(c, m):
    if not c: fails.append(m)
for c in ["Copy", "Edit", "Comment", "Ask AI", "Send to Instructions Centre", "Send to development", "Send to chat", "Share"]:
    ok('"%s"' % c in FA.split("val MENU = listOf(")[1].split(")")[0], "menu has " + c)
for p in ["P_CUSTOMER", "P_REPLY", "P_WHY", "P_BETTER", "P_RULE"]:
    ok("FindingActions.%s" % p in UI, "⋮ beside part " + p)
ok("FindingActions.dots(act, m, FindingActions.P_ALL, reopen)" in UI, "⋮ beside the title")
ok("fun canEdit(part: String) = part == P_BETTER || part == P_RULE" in FA, "Edit only for better reply / rule")
ok("WaOpen.open(act, m.number, m.pkg, t)" in FA and "fillAndSend" not in FA and "markSent" not in FA, "Send to chat only types the text")
ok("KnowledgeCenterStore.addProposalFromFinding(" in FA and "fun addProposalFromFinding(" in KC and 'sourceRef = "finding:$findingId"' in KC, "Instructions Centre proposal")
ok("fun nextNumber(ctx: Context): String = nextId(" in IR and "nextRuleNumber(act)" in FA, "numbered INS-NNNN shown")
ok("FeatureRequest.sendText(app," in FA and "fun sendText(ctx: Context, text: String): Result" in FR and "clearDraft" not in FR.split("fun sendText(")[1].split("fun ")[0], "development without touching the draft")
ok("FindingActions.setArchived(act, m.id, !archived)" in UI and '"Unarchive" else "Archive"' in UI and "fun showArchived(" in UI and 'Archived ($arch)' in UI, "Archive / Unarchive / list")
ok("it.item.id !in arch" in RR and "fun archivedFindings(" in RR, "archived leave the open list and 🔔 count")
ok("FindingActions.history(act, m.id)" in UI and "fun log(ctx: Context, id: String, what: String)" in FA, "history")
ok("Created: 2026-12-21 (A094)" in FA, "header")
ok('versionName = "A094"' in GR and "versionCode = 94" in GR, "version A094")
ok(RN.startswith("A094 – SIN-A06"), "release notes newest first")
if fails:
    print("FAIL:", *fails, sep="\n  "); sys.exit(1)
print("test_finding_actions_a094: all checks passed")

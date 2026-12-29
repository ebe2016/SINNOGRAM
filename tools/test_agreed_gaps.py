#!/usr/bin/env python3
"""
File: tools/test_agreed_gaps.py
Purpose: the agreed wishes of B02 to B16 that no other test proved (found on 29 Dec 2026 while making tools/AGREED.txt).
What it does: reads the Kotlin source, without its comments, and checks that each of those wishes is still wired. It does not run the app.
Created: 2026-12-29
"""
import pathlib, re, sys
S = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/java/tz/sinnovate/messenger"
strip = lambda s: re.sub(r"(?m)(?<!:)//.*$", "", re.sub(r"/\*.*?\*/", "", s, flags=re.S))
rd = lambda p: strip((S / p).read_text(encoding="utf-8"))
bad = []
def ok(c, s):
    if not c: bad.append(s)
def part(t, a, b):          # the words between two marks; a missing mark is a missing feature
    i = t.find(a); j = t.find(b, i + 1) if i >= 0 else -1
    return t[i:j] if i >= 0 and j > i else ""

FB, UP, PULL, NB = rd("overlay/FloatingBubble.kt"), rd("update/UpdateProgress.kt"), rd("update/UpdatePullPanel.kt"), rd("ui/NavBarView.kt")
done, clear = part(UP, "fun installed(version", "\n    }"), part(UP, "private fun clearInstalled(", "\n    }")
ok("set(State())" in done and "notify()" in done and "set(State())" in clear and "notify(ctx)" in clear, "B02 the update words and the notice go away once installed")
plus = part(NB, "private fun actions(", "private fun key(")
ok("GradientDrawable.OVAL" in plus and "0xFF1D6BC4" in plus and "NavShell.icon(NavShell.ACTIONS)" in plus, "B03 Quick actions is a round blue button with a plus")
home, head = part(FB, "private fun renderHome(", "private fun openPage("), part(FB, "private fun paintAppHead(", "private fun hello(")
ok(all('"%s"' % w in home for w in ("Waiting for reply", "Officer", "Leads (CRM)")) and '"Handled · ' in home, "B03 Home has the four inbox lists")
ok('title("Needs attention on this phone")' in home and "if (issues == 0) b.removeView(attention)" in home, "B03 Home says what needs attention, and nothing when all is well")
ok('openGear(if (ReplyStatus' in head and '"send")' in head, "B03 a tap on the auto-reply words opens its setting")
ok('"header_search")' in head and "SearchActivity.open(host)" in head, "B03 Search is a button at the top")
ok("if (n > 0) bell.addView(" in head and "0xFFE5484D" in head, "B03 the Bell shows a red dot when something needs him")

PP, PU, PC = rd("projects/ProjectProgress.kt"), rd("projects/ProjectsUi.kt"), rd("projects/ProjectConnectActivity.kt")
chart = PP[PP.find("override fun onDraw"):]
ok("Look.redText" in chart and "span.today" in chart and "drawRoundRect(day * span.at(from)" in chart, "B04 a bar for the days and a red line for today")
rows = part(PU, "fun projects(c: Context", "fun project(")
ok("ProjectBoard.percent(" in rows or "ProjectProgress.bar(" in rows, "B04 the list of projects shows how much is finished")
ok('"Disconnect"' in PC and "Connected" in PC, "B05 Connected and Disconnect stand on the connection screen")

GU, GH = rd("groups/GroupsActivity.kt"), rd("groups/GroupHealth.kt")
ok('"Search the backup"' in GU and "GroupKnowledge.search(this, q)" in GU and '"Add older messages"' in GU and "ImportActivity.openForGroup(this)" in GU, "B06 search the backup and add older messages")
chk = part(GH, "fun check(app", "private fun tell(")
ok("p.watchWhatsApp = true" in chk and "p.watchBusiness = true" in chk and chk.count("tell(app") >= 3, "B06 what is off is switched on or told")
ok("openIntent(app, it.id)" in chk and "setContentIntent(" in GH, "B06 a notice opens the right page")

RA = rd("overlay/ReadAloud.kt")
ok('Locale("sw"' in RA and "isSwahili(" in RA and "isLanguageAvailable" in RA and re.search(r"[Vv]oice", RA), "B07 the Swahili voice, else the phone's own, and the bar says which")

ML = rd("messages/MessageLogActivity.kt")
ok('"Any word, name or date"' in ML and "MessageLog.find(this, q, only)" in ML and 'choice("Deleted $gone"' in ML, "B10 search any word, name or date, and only the deleted ones")
away = re.search(r"AWAY_MS\s*=\s*([\d_]+)", ML)
ok(away and int(away.group(1).replace("_", "")) == 60000 and "leftAt > AWAY_MS) unlocked = false" in ML, "B10 it asks again after a minute away")

SN = rd("notes/SinnoNoteActivity.kt")
ok(all('chip("%s"' % w in SN for w in ("Speak", "Handwrite", "Photo", "Checklist")) and '"Scan a page into words"' in SN and "IdeaInput.MODE_VOICE" in SN, "B11 speak, handwrite, photo, scan and checklist")
ok("SinnoNote.addSection(" in SN and "SinnoNote.addPerson(" in SN and "SinnoNote.addBook(" in SN, "B11 own notebooks, sections and people")
tidy = part(SN, "private fun tidy()", "private fun send(")
ok('"Use this"' in tidy and '"Keep mine"' in tidy, "B11 Tidy up leaves the choice to him")

LR, LT = rd("links/LinkRules.kt"), rd("links/LinkToolActivity.kt")
ok(re.search(r"MAX_ITEMS\s*=\s*30\b", LR) and "items.size < LinkRules.MAX_ITEMS" in LT and "What people read" in LT, "B13 a page holds up to 30 links, each with its own words")
line = part(LT, "private fun savedLinks(", "private fun blank(")
ok(all('small("%s"' % w in line for w in ("Share", "Change", "Delete")) and "askDelete(r)" in line, "B16 a saved link has Share, Change and Delete")

if bad:
    print("\n".join("FAIL: " + b for b in bad)); sys.exit(1)
print("agreed gaps ok")

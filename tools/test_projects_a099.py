#!/usr/bin/env python3
"""
File: tools/test_projects_a099.py
Purpose: SIN-A08 – Projects, Bell, thread screens, live sheet connection, new look (A099).
What it does: Mirrors the rules that decide what needs Ismail, and checks the promises made to him in the source: no copy of the
              sheets on the phone, no secret or sheet id in this public repository or in the app file, no sample data shown,
              one source for the same thread in Projects and Chats, old minutes never changed, nothing lost from the old bar,
              and readable colours in light and dark.
Run: python3 tools/test_projects_a099.py
Created: 2026-12-24 (A099)
"""
import pathlib, re, sys
ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC = ROOT / "app/src/main/java/tz/sinnovate/messenger"
R = lambda n: (SRC / n).read_text(encoding="utf-8")
PB, PS, UI, TH, CO, NO = (R("projects/" + n + ".kt") for n in ("ProjectBoard", "ProjectSheets", "ProjectsUi", "ProjectThreadActivity", "ProjectConnectActivity", "ProjectsNotify"))
FB, NS, LK, HELP, SN = R("overlay/FloatingBubble.kt"), R("ui/NavShell.kt"), R("ui/Look.kt"), R("ui/HelpTexts.kt"), R("ui/SearchNav.kt")
GS = (ROOT / "tools/apps-script/ProjectSheets.gs").read_text(encoding="utf-8")
GR = (ROOT / "app/build.gradle.kts").read_text(encoding="utf-8")
fails = []
def ok(c, m):
    print(("PASS " if c else "FAIL ") + m)
    if not c: fails.append(m)

# ---- what needs Ismail (mirror of ProjectBoard.needOf / isClosed) ----
def closed(i):
    st, ap = i.get("status", "").strip().lower(), i.get("approval", "").strip().lower()
    if any(ap.startswith(x) for x in ("closed", "declined", "revoked", "rejected")): return True
    if any(st.startswith(x) for x in ("closed", "cancel", "reject", "withdrawn", "superseded", "deferred")): return True
    ms = i.get("minutes", [])
    return bool(ms) and ms[-1].get("kind") in ("Accepted", "Closed")
def need(i, today="2026-12-24"):
    if closed(i): return None
    ms = i.get("minutes", []); last = ms[-1] if ms else None
    if last and last["from"].strip().lower() == "ismail": return None
    st, ap, cap = (i.get(k, "").strip().lower() for k in ("status", "approval", "capability"))
    if not st and not ap and not last: return None
    if "pending" in ap or "await" in ap or st.startswith("awaiting approval") or (not ap and st.startswith("proposed")): return "APPROVE"
    if any(st.startswith(x) for x in ("completed", "done", "released", "verified", "review passed")): return "ACCEPT"
    if st.startswith("blocked"): return "BLOCKED"
    due = i.get("due", "").strip()
    if re.match(r"^\d{4}-\d{2}-\d{2}$", due) and due < today: return "LATE"
    if any(cap.startswith(x) for x in ("propose revision", "recommend reassignment", "decline", "block", "escalate")): return "DECIDE"
    if last and last.get("next", "").strip().lower() == "ismail": return "DECIDE"
    if re.match(r"^\W*(ismail|admin(istrator)?)\b", i.get("next", ""), re.I): return "DECIDE"
    return None
me = {"from": "Ismail", "next": "Claude", "kind": "Approved"}; ai = {"from": "Claude", "next": "Ismail", "kind": "Answer"}
CASES = [
    ({"status": "Proposed", "approval": "Pending approval"}, "APPROVE"), ({"status": "Proposed", "approval": "Scope approved"}, None),
    ({"status": "Proposed", "approval": "Pending approval", "minutes": [me]}, None), ({"status": "Proposed", "approval": "Scope approved", "minutes": [me, ai]}, "DECIDE"),
    ({"status": "Completed", "approval": "Scope approved"}, "ACCEPT"), ({"status": "Completed", "approval": "Closed approved"}, None),
    ({"status": "Blocked", "approval": "Scope approved"}, "BLOCKED"), ({"status": "In progress", "approval": "Scope approved", "due": "2026-12-23"}, "LATE"),
    ({"status": "In progress", "approval": "Scope approved", "due": "2026-12-24"}, None), ({"status": "In progress", "approval": "Scope approved", "capability": "Propose revision"}, "DECIDE"),
    ({"status": "Proposed", "approval": "Scope approved", "next": "Ismail connects the account"}, "DECIDE"),
    ({"status": "Proposed", "approval": "Scope approved", "next": "ChatGPT reviews. Then: Ismail approves"}, None),
    ({"status": "Closed", "approval": "Scope approved"}, None), ({"status": "Proposed", "approval": "Declined"}, None), ({}, None)]
for c, want in CASES: ok(need(c) == want, "need %s → %s" % (c, want))
order = [PB.index(x) for x in ("-> Need.APPROVE", "-> Need.ACCEPT", "-> Need.BLOCKED", "-> Need.LATE", "-> Need.DECIDE")]
ok(order == sorted(order), "Kotlin checks in the same order as this mirror")
ok('listOf("closed", "declined", "revoked", "rejected")' in PB and 'last.from.trim().equals(OWNER, true)) return null' in PB, "closed words and 'his turn is over' match")

# ---- one source of truth ----
ok("getSharedPreferences" not in PS and "FileOutputStream" not in PS and "writeText" not in PS, "what is read stays in memory: no copy of the sheets on the phone")
ok("discussions(" in UI and UI.count("ProjectSheets.board") >= 4 and "general = tabNow == NavShell.TAB_GENERAL" in FB, "Chats › Projects / General draw the same threads as Projects")
ok(FB.count("ProjectThreadActivity") == 0 and "fun openThread(c: Context, i: ProjectBoard.Item) { leaving(); ProjectThreadActivity.open(c, i.project, i.id) }" in UI, "one thread screen for every place")
ok(not (SRC / "minutes").exists() and "Sample" not in PS + UI, "the fictional sample minutes are gone")
ok("p.copy(items = before.items" in PB and "Sheet not read since" in PB, "an unread sheet is marked as old, never shown as fresh")

# ---- secrets (public repository, public app file) ----
ok("MINUTES_TOKEN" not in GR and "MINUTES_URL" not in GR and "BuildConfig" not in PS.replace("BuildConfig.VERSION_NAME", ""), "no link or secret is built into the app")
ok("EncryptedSharedPreferences" in PS and "FLAG_SECURE" in CO, "the connection code is encrypted and its screen cannot be captured")
for f in ("backup_rules.xml", "data_extraction_rules.xml"):
    t = (ROOT / "app/src/main/res/xml" / f).read_text()
    ok(t.count("sinno_project_sheets.xml") == t.count("sinno_auth_plain.xml"), f + " leaves the connection code out")
ok("ProjectSheets.FILE" in R("account/FullBackup.kt"), "the backup file leaves the connection code out")
for name, t in (("app", PB + PS + UI + TH + CO + NO), ("script", GS)):
    ok(not re.search(r"/d/[A-Za-z0-9_-]{30,}|['\"][A-Za-z0-9_-]{40,}['\"]", t), name + ": no sheet id or secret in the source")
ok("to.host == \"script.google.com\"" in PS and "to.protocol != \"https\"" in PS, "redirects stay on Google, https only")
ok("body.token !== token" in GS and "function doGet() { return out_({ ok: false" in GS, "the script refuses anything without the secret, and any GET")

# ---- writing ----
ok("appendCells" in GS and "deleteRow" not in GS and "insertColumn" not in GS and "deleteSheet" not in GS, "minutes are only added; nothing is removed")
ok("old ? old + '\\n' + line : line" in GS and "if (cell.getFormula()) return" in GS, "a decision is added below what the row already says; formulas untouched")
ok("rows[r][cc] === b.client" in GS and "LockService" in GS and '"client"' in PS and "val client = UUID" in TH, "a retried answer is not written twice")
ok("stringValue:" in GS and "userEnteredValue" in GS, "words are sent as typed strings, never formulas")
ok(all("to = '" + state + "'" in GS for state in ("Scope approved", "Declined", "Closed approved")), "only words the Approval state list allows")
ok("Session.getActiveUser().getEmail()" in GS and "if (!ownerAuthorized_(body))" in GS and "if (!canWrite)" in PS, "the shared secret cannot authorize a decision or a minute")
T = GS.split("function tick_")[1].split("var LOG_COLS")[0]
ok(T.count(".setValue(") == 2 and "!== 'ismail'" in T and "setValue(true)" in T and "LockService" in T and "b.done" not in T, "the one exception: a tick on his own unfinished row, Done and its date only")
ok('contentDescription = "A connection code is saved. It is hidden."' in CO and "code(" not in CO, "the connection screen shows dots, never the code")
ok("Sheets.Spreadsheets.batchUpdate({ requests: requests }, id)" in GS and "updateCells" in GS and "appendCells" in GS, "decision and minute are a single atomic batch")
ok("Your words are kept" in TH and 'if (err == null)' in TH, "called saved only after the sheet confirmed it")
ok("It does not release anything by itself" in TH and '"Yes, approve"' in TH, "approving asks once more and says what it does")

# ---- progress (B04, SIN-A08.06) ----
PP = R("projects/ProjectProgress.kt")
ok("getSheetByName('Project Checklist')" in GS and "getValue" not in GS.split("function checklist_")[1].split("var LOG_COLS")[0].replace("getDisplayValues", ""), "the checklist is only read")
ok(UI.count("refreshRow(c, b)") == 4 and "if (s.mine) card.addView(ProjectsUi.finishButton" in PP, "Refresh is at the top of every list, and only his own rows have a tick")
ok("ProjectSheets.send" not in PP and "if (p.steps.isEmpty()) emptyList() else listOf(\"Progress\")" in UI, "Progress shows only where there is a checklist")

# ---- notifications ----
ok("if (!ProjectSheets.connected(ctx)) return" in NO and "first || fresh.size > 3" in NO and "VISIBILITY_PRIVATE" in NO, "bell notifications: only when connected, no flood, private on the lock screen")
ok("cancelUniqueWork(OLD_WORK)" in NO, "the old sample check is stopped on update")

# ---- nothing lost from the old bar and menus ----
for t in ("POSTS", "AUDIENCE", "TRAIN_AI", "IMAGES", "COLLECTION", "TAB_QUICK"): ok("goTab(NavShell.%s)" % t in FB, t + " still has a way in")
tools = FB.split("private fun renderTools")[1].split("private fun navTap")[0]
for w in ('openGear("group")', 'openGear("send")', 'openGear("knowledge")', "BusinessIntakeActivity.open", "SettingsActivity.open(host)", "SettingsActivity.openSearch", "SetupScanUi.openManual", 'openPage("stats")', 'openPage("hours")', 'openPage("issues")', 'openPage("about")'):
    ok(w in tools, "Tools opens " + w)
prof = FB.split("private fun openProfileMenu")[1].split("private fun exportCsvNow")[0]
for w in ('"header_gear"', '"header_menu"', '"info"', '"header_half"', '"header_min"'): ok(w in prof, "profile menu keeps the old title-bar button " + w)
ok('"Customers", "chats_customers"' in FB and "chats_minutes" in FB and "chats_general" in FB, "Chats has three categories")
for k in ("nav_projects", "nav_tools", "nav_bell", "nav_posts", "nav_audience", "projects_row", "projects_progress", "projects_who", "projects_refresh", "projects_tick", "projects_sheet", "chats_customers", "chats_minutes", "chats_general", "look_mode"):
    ok(HELP.count('"%s" to' % k) == 2, "help + title for " + k)

# ---- colours: 4.5:1 for words, light and dark ----
pal = {m.group(1): (int(m.group(2), 16), int(m.group(3), 16)) for m in re.finditer(r"val (\w+): Int get\(\) = c\(0xFF([0-9A-F]{6}), 0xFF([0-9A-F]{6})\)", LK)}
pal["ground"] = pal["cool"]; pal["warmGround"] = tuple(int(x, 16) for x in re.search(r"val ground: Int get\(\) = if \(warm\) c\(0xFF([0-9A-F]{6}), 0xFF([0-9A-F]{6})\)", LK).groups())   # B03: two pages
def lum(c):
    f = lambda v: v / 12.92 if v <= 0.03928 else ((v + 0.055) / 1.055) ** 2.4
    return 0.2126 * f((c >> 16 & 255) / 255) + 0.7152 * f((c >> 8 & 255) / 255) + 0.0722 * f((c & 255) / 255)
def ratio(a, b):
    a, b = sorted((lum(a), lum(b)), reverse=True); return (a + 0.05) / (b + 0.05)
for k, name in enumerate(("light", "dark")):
    for w in ("ink", "sub", "brandText", "okText", "badText", "redText", "warnText"):
        for g in ("ground", "warmGround", "card", "soft"): ok(ratio(pal[w][k], pal[g][k]) >= 4.5, "%s: %s on %s %.1f" % (name, w, g, ratio(pal[w][k], pal[g][k])))
    for w, g in (("brandText", "tint"), ("okText", "okBg"), ("warnText", "warnBg"), ("ink", "neutral"), ("ink", "tint")): ok(ratio(pal[w][k], pal[g][k]) >= 4.5, "%s: %s on %s %.1f" % (name, w, g, ratio(pal[w][k], pal[g][k])))
    for g in ("fill", "fillDeep", "fillGreen", "fillBad"): ok(ratio(0xFFFFFF, pal[g][k]) >= 4.5, "%s: white on %s %.1f" % (name, g, ratio(0xFFFFFF, pal[g][k])))   # the top bar: test_top_b02.py
ok(ratio(0x13290A, 0x80CE28) >= 4.5, "dark words on the green mark")
left = [str(p.relative_to(SRC)) for p in SRC.rglob("*.kt") if re.search(r"128C7E|075E54", p.read_text(encoding="utf-8"))]
ok(not left, "no old teal left: %s" % left)
for p in sorted((SRC / "projects").glob("*.kt")) + [SRC / "ui/Look.kt", SRC / "ui/NavBarView.kt"]:
    h = p.read_text(encoding="utf-8")[:1400]; ok("File: " + p.name in h and "Purpose:" in h and "What it does:" in h and "Created: 2026-12-2" in h, "header " + p.name)
sys.exit(1 if fails else 0)

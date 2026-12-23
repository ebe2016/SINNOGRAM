#!/usr/bin/env python3
"""A076 – Quick actions ⚙ (buttons, order, tabs) and Suggest a feature input methods (⚙ on "Your idea").
Purpose: checks the wiring in the Kotlin source and mirrors the pure QuickActionTabs editing rules.
What it does: [T001] sheet + editor wiring, [T002] tab rules (Main kept, max 8, add/rename/delete/show/move),
              [T003] Suggest a feature input methods, voice note fields, permission and help texts, [T004] version.
Run: python3 tools/test_quick_tabs_a076.py
Created: 2026-12-13 (A076)"""
import pathlib, re, sys

root = pathlib.Path(__file__).resolve().parent.parent
src = root / "app/src/main/java/tz/sinnovate/messenger"
FB = (src / "overlay/FloatingBubble.kt").read_text()
QT = (src / "ui/QuickActionTabs.kt").read_text()
QE = (src / "ui/QuickActionsEditActivity.kt").read_text()
FR = (src / "account/FeatureRequest.kt").read_text()
FA = (src / "account/FeatureRequestActivity.kt").read_text()
HT = (src / "ui/HelpTexts.kt").read_text()
MF = (root / "app/src/main/AndroidManifest.xml").read_text()
GR = (root / "app/build.gradle.kts").read_text()
fails = []
def ok(c, m):
    if not c: fails.append(m)

# [T001] Quick actions sheet: ⚙ opens the editor, tabs chips, Close last; editor registered
sheet = FB[FB.index("private fun showQuickActionsSheet("):FB.index("// Back dismisses menus before changing")]
ok("QuickActionsEditActivity.open(workspaceContext())" in sheet, "sheet ⚙ opens the editor")
ok("if (tabs.size > 1)" in sheet, "tab chips only when there is more than one tab")
ok(sheet.rfind("menuItem(") == sheet.find('menuItem("Close", "nav_actions")'), "Close is always last")
for a in ["REPLY", "COURSE", "CREATE_POST", "SELECT_SENDER", "MORE", "FLOATING"]:
    ok("QuickActionTabs.%s ->" % a in sheet, "sheet handles " + a)
ok('prefs.quickAction("reply")' in sheet and 'prefs.quickAction("course")' in sheet, "old qa_reply / qa_course switches still apply")
ok('android:name=".QuickActionsEditActivity"' in MF, "editor in the manifest")
ok('listOf(Tab(MAIN_ID, "Main", ALL))' in QT, "default = Main with all six in the old order")
ok("val ALL = listOf(REPLY, COURSE, CREATE_POST, SELECT_SENDER, MORE, FLOATING)" in QT, "old order kept")

# [T002] mirror of the pure rules
MAIN, MAX = "main", 8
ALL = ["reply", "course", "create_post", "select_sender", "more", "floating"]
def new_id(tabs):
    n = len(tabs)
    while any(t["id"] == "t%d" % n for t in tabs): n += 1
    return "t%d" % n
def add(tabs, name): return tabs if len(tabs) >= MAX else tabs + [{"id": new_id(tabs), "name": name.strip()[:20] or "Tab %d" % (len(tabs) + 1), "items": []}]
def delete(tabs, i): return tabs if i == MAIN else [t for t in tabs if t["id"] != i]
def shown(tabs, i, a, on):
    out = []
    for t in tabs:
        if t["id"] == i:
            items = (t["items"] if a in t["items"] else t["items"] + [a]) if on else [x for x in t["items"] if x != a]
            t = dict(t, items=items)
        out.append(t)
    return out
def move(tabs, i, a, d):
    out = []
    for t in tabs:
        if t["id"] == i and a in t["items"]:
            k = t["items"].index(a); j = k + d
            if 0 <= j < len(t["items"]):
                it = list(t["items"]); it[k], it[j] = it[j], it[k]; t = dict(t, items=it)
        out.append(t)
    return out
tabs = [{"id": MAIN, "name": "Main", "items": list(ALL)}]
ok(delete(tabs, MAIN) == tabs, "Main cannot be deleted")
tabs = add(tabs, "Posting"); ok(tabs[1]["id"] == "t1" and tabs[1]["items"] == [], "new tab is empty")
tabs = shown(tabs, "t1", "create_post", True); tabs = shown(tabs, "t1", "reply", True)
ok(tabs[1]["items"] == ["create_post", "reply"], "ticking adds at the end")
tabs = move(tabs, "t1", "reply", -1); ok(tabs[1]["items"] == ["reply", "create_post"], "▲ moves up")
ok(move(tabs, "t1", "reply", -1) == tabs, "top item cannot move up")
ok("reply" in tabs[0]["items"], "same action can be in two tabs")
for _ in range(10): tabs = add(tabs, "x")
ok(len(tabs) == MAX, "at most 8 tabs")
ok("if (tabs.size >= MAX_TABS) tabs" in QT and "if (id == MAIN_ID) tabs" in QT, "Kotlin keeps the same limits")
ok("catch (_: Exception) { defaults() }" in QT, "broken save falls back to the default")

# [T003] Suggest a feature input methods
ok("UiKit.gear(this, \"Choose how to give your idea\")" in FA and "chooseInputs()" in FA, "⚙ on Your idea")
for k in ["IN_VOICE", "IN_SPEAK", "IN_PHOTO", "IN_BROWSE"]:
    ok("FeatureRequest.%s ->" % k in FA, "button handler for " + k)
ok("else -> chooseHandwriting()" in FA, "button handler for handwriting")
ok("RecognizerIntent.ACTION_RECOGNIZE_SPEECH" in FA or "VoiceLang.intent" in FA, "speak to text")
ok("MediaStore.ACTION_IMAGE_CAPTURE" in FA and '"$packageName.files"' in FA, "camera through the file provider")
ok("AiClient.askWithFallback" in FA, "handwriting read by the AI")
ok('android.permission.RECORD_AUDIO' in MF, "microphone permission declared")
ok('put("audio", audioB64)' in FR and 'put("audio_mime", "audio/mp4")' in FR, "voice note fields in the body")
ok('.remove("audio")' in FR, "voice note cleared after a successful send")
ok("MAX_AUDIO_SECONDS = 120" in FR, "2-minute limit")
ok('val shot = UiKit.card(this, "Screenshot (optional)", "📎")' in FA, "Screenshot card unchanged")
for k in ["fr_input_gear", "fr_in_voice", "fr_in_speak", "fr_in_photo", "fr_in_browse", "fr_in_hand",
          "qa_edit", "qa_tab_chips", "qa_tabs", "qa_tab_items"]:
    ok(HT.count('"%s" to' % k) == 2, "help text + title for " + k)

# [T005] A077 search bar in the editor (mirror of QuickActionTabs.matches)
ok('UiKit.searchBox(this, "🔍  Search buttons to add…", query)' in QE, "search bar under Buttons in …")
ok("QuickActionTabs.matches(id, q)" in QE and HT.count('"qa_search" to') == 2, "search filters the list + help text")
def matches(title, words, q):
    hay = (title + " " + words).lower()
    return all(w in hay for w in q.lower().split() if w)
ok(matches("Create post", "create post new campaign status chapisho", "POST"), "case does not matter")
ok(not matches("Send course link", "course link send svt kozi", "pause"), "no match hides the row")
ok(matches("More actions", "more actions pause ai sleep schedule group tools", "sleep pause"), "all words must match")

# [T004] version
vc = re.search(r"versionCode = (\d+)", GR)
ok(vc is not None and int(vc.group(1)) >= 76, "version A076 or newer")

if fails:
    print("A076 quick tabs + input methods – FAILED:"); [print("  -", f) for f in fails]; sys.exit(1)
print("A076 quick tabs + input methods ok")

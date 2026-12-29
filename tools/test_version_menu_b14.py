#!/usr/bin/env python3
"""B14 / SIN-A21: the version in the heading of Home and at the end of Settings, and the side menu (three lines) on the
main places of the app with Tools near its top. Static checks of the Kotlin source.
Created: 2026-12-29"""
import pathlib, sys

S = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/java/tz/sinnovate/messenger"
rd = lambda p: (S / p).read_text(encoding="utf-8")
bad = []
def ok(c, s):
    if not c: bad.append(s)

b = rd("overlay/FloatingBubble.kt")
head = b[b.index("private fun paintAppHead()"):b.index("private fun hello()")]
ok('if (home) col.addView(text(' in head and "AppVersion.installedLabel(ctx)" in head, "Home shows the version in its heading")
ok('if (!hasBack) h.addView(round(R.drawable.ic_menu' in head and "toggleDrawer()" in head, "the three lines open the side menu")
ok("else if (hasBack)" in head, "a place with Back keeps Back")
d = b[b.index("private fun toggleDrawer()"):b.index("// --- profile icon ---")]
ok(d.count('"drawer_link_tools"') == 1 and d.count('"drawer_group_info"') == 1, "each tool stands once")
ok(d.index('menuHeading("Tools")') < d.index('"drawer_link_tools"') < d.index('"drawer_quick"'), "Tools stand before the other modules")
ok(d.index("prefs.locked") < d.index('menuHeading("Tools")'), "a locked app shows no tools")
for k in ("drawer_quick", "drawer_officer", "drawer_waiting", "drawer_group", "drawer_send", "drawer_knowledge", "drawer_biz_intake",
          "drawer_minutes_inbox", "header_profile", "drawer_settings", "drawer_check_setup", "drawer_help", "drawer_about"):
    ok(d.count('"%s"' % k) == 1, "still in the side menu: " + k)
r = b[b.index("private fun renderTools("):b.index("private fun navTap(")]
ok('"drawer_link_tools"' in r and '"drawer_group_info"' in r, "the page Tools has both tools")
s = rd("settings/SettingsActivity.kt")
ok(s.index("SINNOGRAM version ") < s.index("viewsUi.attach(c, empty)") and s.index('mark(app, "app_settings")') < s.index("SINNOGRAM version "), "Settings ends with the version")
l, h = rd("links/LinkToolActivity.kt"), rd("ui/HelpTexts.kt")
import re
keys = set(re.findall(r'\.tip\("(lt_[a-z_]+)"\)', l))
ok(len(keys) >= 15, "every step of Link tools has its words")
for k in keys: ok(h.count('"%s" to' % k) == 2, "help and title for " + k)
ok('"Copy the code"' in l and "IS_SENSITIVE" in l and "config.php" in l, "Set up lists its steps and can copy the code")
if bad:
    print("FAILED:"); [print(" -", x) for x in bad]; sys.exit(1)
print("B14 version and side menu: all checks passed")

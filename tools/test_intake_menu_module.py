"""Business registration intake as its own module in the ☰ modules drawer. Static test."""
import pathlib

ROOT = pathlib.Path(__file__).resolve().parents[1]
SRC = ROOT / "app/src/main/java/tz/sinnovate/messenger"
FB = (SRC / "overlay/FloatingBubble.kt").read_text()
HT = (SRC / "ui/HelpTexts.kt").read_text()
SA = (SRC / "settings/SettingsActivity.kt").read_text()
SN = (SRC / "ui/SearchNav.kt").read_text()
HO = (SRC / "intake/IntakeHandoff.kt").read_text()

fail = []
def ok(c, m):
    if not c: fail.append(m)

start = FB.index("private fun toggleDrawer()")
drawer = FB[start:FB.index("private fun profileButton()", start)]
ok('"drawer_biz_intake"' in drawer, "modules drawer lists Business registration intake")
ok('menuItem("🏢  Business registration intake (preview)", "drawer_biz_intake"' in drawer, "drawer entry label")
entry = drawer[drawer.index('"drawer_biz_intake"'):] if '"drawer_biz_intake"' in drawer else ""
ok("openApp { BusinessIntakeActivity.open(host) }" in entry[:600], "drawer entry opens BusinessIntakeActivity")
ok(drawer.index('"drawer_knowledge"') < drawer.index('"drawer_biz_intake"') < drawer.index('"drawer_settings"')
   if '"drawer_biz_intake"' in drawer else False, "drawer entry sits with the other modules")
ok(HT.count('"drawer_biz_intake" to') == 2, "help text and title for the drawer entry")
ok("BusinessIntakeActivity.open(this)" in SA, "existing Settings › AI jobs entry kept")
ok('"business_intake" -> BusinessIntakeActivity.open(c)' in SN, "search entry kept")
ok("const val LIVE_HANDOFF_ENABLED: Boolean = false" in HO, "live handoff stays disabled")

if fail:
    print("FAIL test_intake_menu_module:")
    for f in fail: print("  -", f)
    raise SystemExit(1)
print("PASS test_intake_menu_module")

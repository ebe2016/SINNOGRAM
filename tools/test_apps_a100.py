"""
File: tools/test_apps_a100.py
Purpose: A100 - the SVT app entry, the project colours, the three numbers on Home and the Bell's sheet button.
What it does: Static checks of the source: only https addresses, no password handling, white words readable on every project
              colour, the three-digit version, help texts for the new controls.
Created: 2026-12-25 (A100)
"""
import re, sys
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]; SRC = ROOT / "app/src/main/java/tz/sinnovate/messenger"
fails = []
def ok(c, name):
    print(("PASS " if c else "FAIL ") + name)
    if not c: fails.append(name)
read = lambda p: (SRC / p).read_text(encoding="utf-8")
MA, LK, PU, FB, HELP, BD = (read(p) for p in ("ui/MiniApps.kt", "ui/Look.kt", "projects/ProjectsUi.kt", "overlay/FloatingBubble.kt", "ui/HelpTexts.kt", "projects/ProjectBoard.kt"))
urls = re.findall(r'MiniApp\("[^"]+", "[^"]+", "([^"]+)"', MA)
ok(urls and all(u.startswith("https://") and "?" not in u and "@" not in u for u in urls), "apps open over https, with nothing private in the address")
ok("CustomTabsIntent" in MA and "WebView" not in MA and not re.search(r"password\s*=|setText|cookie", MA, re.I), "the browser holds the sign-in, not SINNOGRAM")
ok(FB.count("renderApps(b)") == 1 and "openApp { MiniApps.open(host, app) }" in FB, "SVT app in Tools (B03: the agreed Home has no app cards)")
def lum(c):
    f = lambda v: v / 12.92 if v <= 0.03928 else ((v + 0.055) / 1.055) ** 2.4
    return 0.2126 * f((c >> 16 & 255) / 255) + 0.7152 * f((c >> 8 & 255) / 255) + 0.0722 * f((c & 255) / 255)
colours = [int(x, 16) for x in re.findall(r"0xFF([0-9A-F]{6})", LK.split("projectColors = intArrayOf(")[1].split("\n")[0])]
ok(len(colours) == 6 and all(1.05 / (lum(c) + 0.05) >= 4.5 for c in colours), "white words on every project colour, 4.5 to 1 or better")
ok('listOf(Triple(waitN, "Reply", NavShell.TAB_WAITING), Triple(offN, "Officer", NavShell.TAB_OFFICER)' in FB and '"Minutes", NavShell.BELL)' in FB, "each number opens its own list")
ok("fun opensSheet(n: Need, canWrite: Boolean): Boolean = !canWrite" in BD and "opensSheet(n, ProjectSheets.canWrite)" in PU, "the Bell never offers to approve while it cannot")
for k in ("app_svt", "home_counts", "bell_sheet"): ok(HELP.count('"%s" to' % k) == 2, "help + title for " + k)
ok("File: MiniApps.kt" in MA and "Purpose:" in MA and "Created: 2026-12-25" in MA, "header MiniApps.kt")
sys.exit(1 if fails else 0)

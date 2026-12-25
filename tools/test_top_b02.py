"""
File: tools/test_top_b02.py
Purpose: B02 (SIN-A07.02) - the three styles of the top bar and the light on the round button.
What it does: Static checks: words on every style are readable (4.5 to 1), low dark blue is the default, the choice is in
              Settings with help, the release tag keeps three digits so phones on A100 and older see the update.
Created: 2026-12-25 (B02)
"""
import re, sys
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]; SRC = ROOT / "app/src/main/java/tz/sinnovate/messenger"
read = lambda p: (SRC / p).read_text(encoding="utf-8")
LK, SET, HELP, NB, FB, PR = (read(p) for p in ("ui/Look.kt", "settings/SettingsActivity.kt", "ui/HelpTexts.kt", "ui/NavBarView.kt", "overlay/FloatingBubble.kt", "core/Prefs.kt"))
fails = []
def ok(c, name):
    print(("PASS " if c else "FAIL ") + name)
    if not c: fails.append(name)
def lum(c):
    f = lambda v: v / 12.92 if v <= 0.03928 else ((v + 0.055) / 1.055) ** 2.4
    return 0.2126 * f((c >> 16 & 255) / 255) + 0.7152 * f((c >> 8 & 255) / 255) + 0.0722 * f((c & 255) / 255)
def ratio(a, b):
    x, y = sorted((lum(a), lum(b)), reverse=True); return (x + .05) / (y + .05)
pairs = lambda line: [(int(a, 16), int(b, 16)) for a, b in re.findall(r"c\(0xFF([0-9A-F]{6}), 0xFF([0-9A-F]{6})\)", line)]
row = lambda n: next(l for l in LK.splitlines() if l.strip().startswith("val %s:" % n))
white, grey, blue = pairs(row("head")); ink, sub = pairs(row("headInk"))[0], pairs(row("headSub"))[0]
for name, bg in (("white", white), ("grey", grey)):
    for k in (0, 1): ok(ratio(bg[k], ink[k]) >= 7 and ratio(bg[k], sub[k]) >= 4.5, "%s top, %s: words are readable" % (name, ("light", "dark")[k]))
ok(all(ratio(b, 0xFFFFFF) >= 7 and ratio(b, 0xEAF4FF) >= 7 for b in blue), "blue top: white words are readable")
ok('str("top_style", Look.TOP_BLUE)' in PR, "low dark blue is the default")
ok(all(w in SET for w in ("Low, dark blue", "White, with a thin blue line", "Soft grey-blue")) and HELP.count('"top_style" to') == 2, "the choice is in Settings, with help")
ok("areAnimatorsEnabled()" in NB and "spin.cancel()" in NB, "the light stands still when animations are off, and stops when the bar is not seen")
ok("setBackgroundColor(Look.head); setPadding(dp(16), dp(6), dp(12), dp(62))" not in FB, "the tall blue block is gone from Home")
ok((ROOT / ".github/workflows/build-apk.yml").read_text().count("tag_name: ${{ steps.ver.outputs.tag }}") == 2, "the release tag keeps three digits")
sys.exit(1 if fails else 0)

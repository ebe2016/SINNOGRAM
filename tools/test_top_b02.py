"""
File: tools/test_top_b02.py
Purpose: B02 (SIN-A07.02) - the three styles of the top bar and the turning round button.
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
white, grey, teal, navy = pairs(row("head")); ink, sub = pairs(row("headInk"))[0], pairs(row("headSub"))[0]
for name, bg in (("warm white", white), ("pale blue", grey)):
    for k in (0, 1): ok(ratio(bg[k], ink[k]) >= 7 and ratio(bg[k], sub[k]) >= 4.5, "%s top, %s: words are readable" % (name, ("light", "dark")[k]))
for name, bg in (("navy", navy), ("green-blue", teal)): ok(all(ratio(b, 0xFFFFFF) >= 7 and ratio(b, 0xD9E3EE) >= 7 for b in bg), name + " top: light words are readable")
ok(navy[0] == 0x1C3557 and 'str("top_style", Look.TOP_BLUE)' in PR, "muted navy is the first choice (Ismail, 25 Dec 2026, 18:43)")
ok(all('"%s"' % w in LK for w in ("Muted navy", "Warm white", "Pale blue", "Dark green-blue")) and "Look.TOPS" in SET and HELP.count('"top_style" to') == 2, "the four agreed styles are in Settings, with help")
for k in ("header_search", "home_handled", "home_leads"): ok(HELP.count('"%s" to' % k) == 2, "help + title for " + k)
ok("Globe" not in NB and "Animator" not in NB and not list(ROOT.glob("app/src/main/res/*/nav_sphere.*")), "no ball in SINNOGRAM: it belongs to the SVT app")
ok(all(ratio(c, 0xFFFFFF) >= 4.5 for c in (0x1A63B8, 0x1C4A86, 0x1D6BC4)), "white words on the blue card and the plus")
for a, b in (("okTileInk", "okTile"), ("plumInk", "plumTile")): ok(all(ratio(x, y) >= 4.5 for x, y in zip(pairs(row(a))[0], pairs(row(b))[0])), a + " is readable")
ok((ROOT / ".github/workflows/build-apk.yml").read_text().count("tag_name: ${{ steps.ver.outputs.tag }}") == 2, "the release tag keeps three digits")
sys.exit(1 if fails else 0)

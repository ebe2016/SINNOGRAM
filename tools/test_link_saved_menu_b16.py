#!/usr/bin/env python3
"""B16 / SIN-A22.01: Saved links is a line that opens and closes on every screen of Link tools; with nothing saved it says Empty.
Static checks of the Kotlin source. Created: 2026-12-29"""
import pathlib, sys
u = (pathlib.Path(__file__).resolve().parent.parent / "app/src/main/java/tz/sinnovate/messenger/links/LinkToolActivity.kt").read_text(encoding="utf-8")
bad = []
def ok(c, s):
    if not c: bad.append(s)
ok(u.count("        savedLinks(c)\n") == 4, "the line stands on Home, Shorten, Page of links and Set up")
f = u[u.index("private fun savedLinks("):u.index("private fun blank(")]
ok("savedOpen = !savedOpen; draw()" in f and "keepDraft()" in f, "it opens and closes, and typed words stay")
ok("Empty. No link is saved yet" in f, "nothing saved: it says so")
for k in ('"Share"', '"Change"', '"Delete"'): ok(k in f, "each saved link has " + k)
ok("savedOpen = true; home()" in u, "See all your links opens the list")
if bad:
    print("FAILED:"); [print(" -", x) for x in bad]; sys.exit(1)
print("B16 saved links: all checks passed")

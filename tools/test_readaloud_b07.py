#!/usr/bin/env python3
"""
File: tools/test_readaloud_b07.py
Purpose: SIN-A12 (B07) – checks Read aloud from the floating button without a phone.
What it does: Mirrors ReadAloudText's pure rules (reading order, repeated text read once, Swahili detection, pieces in
              the box, tap = smallest piece, speeds) and checks the wiring: two lines in the floating-button menu, the
              screen text comes from the Accessibility service only on request and never from SINNOGRAM's own windows,
              buttons are skipped, password fields never read, the amber frame does not take touches, the control bar
              (back, pause, next, speed, stop, Reply to this only in WhatsApp, Copy, Share), the honest Accessibility
              description, version B07 and release notes.
Run: python3 tools/test_readaloud_b07.py
Created: 2026-12-27 (B07)
"""
import os, re, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "app/src/main/java/tz/sinnovate/messenger")
def rd(p): return open(os.path.join(SRC, p), encoding="utf-8").read()
RA = rd("overlay/ReadAloud.kt"); FB = rd("overlay/FloatingBubble.kt"); AS = rd("engine/WaAccessibilityService.kt")
STR = open(os.path.join(ROOT, "app/src/main/res/values/strings.xml"), encoding="utf-8").read()
GR = open(os.path.join(ROOT, "app/build.gradle.kts"), encoding="utf-8").read()
RN = open(os.path.join(ROOT, "RELEASE_NOTES.md"), encoding="utf-8").read()
fails = []
def ok(c, m):
    if not c: fails.append(m)

def inside(a, b): return a[1] >= b[1]-2 and a[2] >= b[2]-2 and a[3] <= b[3]+2 and a[4] <= b[4]+2
def order(lst):
    s = sorted(lst, key=lambda p: (p[2]//12, p[1]))
    out = []
    for p in s:
        dup = any(o[0] == p[0] or (p[0] in o[0] and inside(p, o)) or (o[0] in p[0] and inside(o, p) and len(o[0]) > 20) for o in out)
        if not dup: out.append(p)
    return [p for p in out if not (len(p[0]) > 40 and sum(1 for c in out if c is not p and inside(c, p) and c[0] in p[0]) >= 2)]
pieces = [("The fee is TSh 550,000.", 300, 500, 900, 560), ("Habari, kozi inaanza lini?", 20, 200, 700, 260),
          ("Habari, kozi inaanza lini?", 20, 200, 700, 260), ("Asante sana.", 20, 640, 400, 690)]
ok([p[0] for p in order(pieces)] == ["Habari, kozi inaanza lini?", "The fee is TSh 550,000.", "Asante sana."], "order and duplicates")
SW = re.compile(r"\b(na|ya|wa|kwa|ni|za|la|habari|asante|kozi|naomba|nataka|lini|gani|kiasi|kulipa|nalipaje|tafadhali|karibu|sana|hii|hiyo|kwamba|lakini|pia|mimi|wewe|yetu|yako)\b")
def sw(t):
    w = [x for x in t.lower().split() if x]
    return bool(w) and len(SW.findall(t.lower())) * 4 >= len(w)
ok(sw("Ada ni kiasi gani na nalipaje?") and not sw("The next course starts on Monday 11 January."), "Swahili detection")
def in_box(lst, l, t, r, b):
    out = []
    for p in lst:
        w = max(0, min(p[3], r) - max(p[1], l)); h = max(0, min(p[4], b) - max(p[2], t)); a = (p[3]-p[1])*(p[4]-p[2])
        if a > 0 and w*h*2 >= a: out.append(p[0])
    return out
ok(in_box(pieces[:2] + pieces[3:], 0, 180, 1000, 580) == ["The fee is TSh 550,000.", "Habari, kozi inaanza lini?"], "pieces in the box")

ok("fun order(list: List<Piece>): List<Piece>" in RA and "it.t / 12" in RA and "fun isSwahili(" in RA and "w.toLong() * h * 2 >= area" in RA, "Kotlin mirrors")
ok("listOf(0.75f, 1.0f, 1.25f, 1.5f)" in RA, "speeds")
ok('"🔊  Read the whole screen"' in FB and '"⛶  Read a part of the screen"' in FB and "readAloud.readWhole()" in FB and "readAloud.readPart()" in FB, "two lines in the floating-button menu")
ok("ReadAloud(host) { screenReply(false) }" in FB, "Reply to this opens Smart Reply Studio")
ok("fun screenTexts(): List<ScreenText>" in AS and "r.packageName?.toString() == packageName) continue" in AS and "!n.isPassword" in AS and 'cls.endsWith("Button")' in AS, "screen text: any app, never our windows, no passwords, buttons skipped")
ok("FLAG_NOT_TOUCHABLE" in RA.split("private fun showFrame()")[1][:800], "frame does not take touches")
for k in ['key("⏮"', 'key("⏸"', 'key("⏭"', 'key("1.0×"', 'key("✕"', 'action("⧉ Copy")', 'action("⇪ Share")']:
    ok(k in RA, "bar has " + k)
ok('if (inWhatsApp) rel.addView(action("✍ Reply to this")' in RA, "Reply to this only in WhatsApp")
ok("When you choose Read aloud on the floating icon" in STR and "not saved or sent" in STR, "honest Accessibility description")
ok("Created: 2026-12-27 (B07)" in RA, "header")
ok("versionCode = " in GR and int(GR.split("        versionCode = ")[1].split()[0]) >= 1006, "version B07 or later")
ok("B07 – Read aloud" in RN, "release notes")
if fails:
    print("FAIL:", *fails, sep="\n  "); sys.exit(1)
print("test_readaloud_b07: all checks passed")

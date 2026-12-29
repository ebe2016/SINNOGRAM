#!/usr/bin/env python3
"""B17 / SIN-A24: every sentence that has the searched word stands under its place, highlighted, and a press goes to that line.
Mirrors the pure rules of SearchLines.kt and checks the wiring and that every help text belongs to a place.
Created: 2026-12-29"""
import pathlib, re, sys
S = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/java/tz/sinnovate/messenger"
rd = lambda p: (S / p).read_text(encoding="utf-8")
bad = []
def ok(c, s):
    if not c: bad.append(s)
L, IDX, NAV, ACT, SET, SV, HELP = (rd(p) for p in ("ui/SearchLines.kt", "ui/SearchIndex.kt", "ui/SearchNav.kt", "ui/SearchActivity.kt", "settings/SettingsActivity.kt", "settings/SettingsViews.kt", "ui/HelpTexts.kt"))

split = lambda t: [x.strip() for x in re.split(r"(?<=[.!?])\s+|\s*\n+\s*", t) if len(x.strip()) > 1]
parts = lambda q: q.lower().split()
has = lambda line, w: bool(w) and all(x in line.lower() for x in w)
def hits(lines, q, same=()):
    d = [l for l in lines if has(l, parts(q))]
    return d if d or not same else [l for l in lines if any(len(x) > 2 and x.lower() in l.lower() for x in same)]
def spots(line, q, same=()):
    l, w = line.lower(), parts(q)
    if not has(line, w): w = [x.lower() for x in same if len(x) > 2 and x.lower() in l]
    on = [False] * len(line)
    for x in w:
        i = l.find(x)
        while i >= 0:
            for k in range(i, min(i + len(x), len(on))): on[k] = True
            i = l.find(x, i + len(x))
    out, a = [], None
    for i in range(len(on) + 1):
        o = i < len(on) and on[i]
        if o and a is None: a = i
        if not o and a is not None: out.append((a, i)); a = None
    return out
T = "Quiet hours. The AI waits until morning! Is it night? Set the time.\nA new line"
ok(split(T) == ["Quiet hours.", "The AI waits until morning!", "Is it night?", "Set the time.", "A new line"], "sentences")
ok(hits(split(T), "TIME set") == ["Set the time."], "every word must be in the sentence, capitals do not matter")
ok(hits(split(T), "sleep", ["night"]) == ["Is it night?"], "a word of the same meaning only when nothing has the word")
ok(hits(split(T), "quiet", ["night"]) == ["Quiet hours."], "with a direct hit no similar words")
ok([ "Invite, then invite"[a:b] for a, b in spots("Invite, then invite", "invite")] == ["Invite", "invite"], "each place of the word is marked")
ok('Regex("(?<=[.!?])\\\\s+|\\\\s*\\\\n+\\\\s*")' in L, "same cut as the Kotlin")
ok("words.all { l.contains(it) }" in L and "it.length > 2 && has(l.text, listOf(low(it)))" in L, "same rules as the Kotlin")

# every key named in the map exists, every target can be opened
keys = set(re.findall(r'^\s+"([a-z0-9_]+)" to "', HELP[:HELP.index("private val titles")], re.M))
for k in re.findall(r'"([a-z_]+)" to "(?:settings|screen|tab):', L.split("val HELP_KEYS")[1].split("val MORE_PREFIX")[0]): ok(k in keys, "help text exists: " + k)
tags = set(re.findall(r'\.tag = "([a-z_]+)"', SET))
for t in re.findall(r'"settings:([a-z_]+)"', L): ok(t in tags, "section exists: " + t)
for t in re.findall(r'"screen:([a-z_]+)"', L): ok('"%s" ->' % t in NAV, "screen opens: " + t)
ok("?: EVERYWHERE" in L and "SearchLines.EVERYWHERE" in IDX, "a help text of no single screen still has a place")
ok("substringBefore('#')" in NAV, "the place Buttons and bars opens Home")
# wiring
ok("SearchNav.go(this, h, l)" in ACT and "SearchLines.mark(l.text" in ACT, "a sentence is highlighted and leads to its line")
ok("line?.let { SearchLines.aim(it) }" in NAV and "SearchLines.land(this)" in rd(next(str(p.relative_to(S)) for p in S.rglob("LookActivity.kt"))), "the next screen looks for the line")
ok("if (v is EditText) v.hint" in L, "what a person typed in a box is not listed")
ok("goToLine(q, card" in SET and "SearchLines.show(" in SET and "Back to results" in SET, "Search settings goes to the line and back")
ok('LINES = "sinno_search_lines"' in SV and "deck_peek\", LINES)" in SV, "the list of sentences is not treated as a section")
if bad:
    print("FAIL"); [print(" -", x) for x in bad]; sys.exit(1)
print("B17 search sentences: all checks passed")

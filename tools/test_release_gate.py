#!/usr/bin/env python3
"""
File: tools/test_release_gate.py
Purpose: tries the gate itself (tools/release_gate.py): it must stop a release when something agreed is lost.
What it does: gives its judgment made-up lines and made-up results, and checks that the publishing workflow runs the gate before the build.
Created: 2026-12-29
"""
import pathlib, sys
R = pathlib.Path(__file__).resolve().parent.parent
sys.path.insert(0, str(R / "tools"))
import release_gate as G
bad = []
def ok(c, s):
    if not c: bad.append(s)

ROWS = G.lines("# words\nX-1 (5)|B01|one|test_a.py: it opens\nX-2|B02|two|test_a.py: *;walk:home: Hello\nX-3|B02|three|LEFT waits for his yes\n")
GOOD = {"test_a.py": (True, ["it opens and closes"], ""), "server": (True, ["save"], "")}
SEEN = G.walk('shot("home", "Hello, Test", "INBOX")\n// shot("gone", "x")')
stops = lambda rows=ROWS, before=ROWS, v="B02", said=GOOD, seen=SEEN, local=False: bool(G.judge(rows, before, v, said, seen, local)[1])
ok(not stops(), "all in order: it goes")
ok(stops(said={**GOOD, "test_a.py": (True, ["something else"], "")}), "the sentence is gone: stop")
ok(stops(said={**GOOD, "test_a.py": (False, ["it opens and closes"], "boom")}), "a test fails: stop")
ok(stops(said={"server": GOOD["server"]}), "the test file is gone: stop")
ok(stops(seen={}), "the screen is no longer walked: stop")
ok(stops(rows=ROWS[1:]), "a line was deleted from the list: stop")
ok(stops(v="B03"), "a new version without a line of its own: stop")
ok(not G.judge(ROWS + G.lines("X-4|B04|four|test_new.py: new"), ROWS, "B02", GOOD, SEEN)[2]["missing"], "a wish of a later version waits")
ok(stops(rows=ROWS + G.lines("X-4|B02|four|LEFT")), "LEFT needs a reason")
ok(stops(rows=ROWS + G.lines("X-1|B02|again|test_a.py: it opens")), "one number, one wish")
ok(stops(rows=ROWS + G.lines("X-5|B02|only two parts")), "half a line is not a proof")
ok(any("was proved before" in l for l in G.judge(G.lines("X-1|B01|one|LEFT taken out for now") + ROWS[1:], ROWS, "B02", GOOD, SEEN)[0]), "a proved wish that becomes LEFT is named")
ok(stops(said={**GOOD, "kotlin:K": None}) and not stops(said={**GOOD, "kotlin:K": None}, local=True), "what cannot run stops a release, not a try on a small computer")
ok(G.number("A100") < G.number("B01") < G.number("B17") < G.number("C01"), "versions in their order")
ok("gone" not in SEEN, "a screen in a comment is not a proof")
Y = (R / ".github/workflows/build-apk.yml").read_text(encoding="utf-8")
ok(0 < Y.find("run: bash tools/release_gate.sh HEAD^") < Y.find("- name: Build APK"), "the publishing workflow runs the gate before the build")
ok("bash tools/release_gate.sh origin/main" in (R / ".github/workflows/check-pr.yml").read_text(encoding="utf-8"), "a pull request runs it too")
if bad:
    print("\n".join("FAIL: " + b for b in bad)); sys.exit(1)
print("release gate: all checks passed")

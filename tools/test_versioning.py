#!/usr/bin/env python3
"""File: test_versioning.py
Purpose: Checks the version numbering A017..A100, then B01..B99, C01..Z99, and that every phone sees the next version as newer.
What it does: Mirrors AppVersion.kt (new apps), AppVersion.kt as it was up to A100, and the builder's release tag.
Created: 2026-12-06 (A018); two digits after the letter from B01 (2026-12-25).
Run: python3 tools/test_versioning.py
"""
import pathlib
import re

def code(tag, digits="{2,3}"):
    m = re.fullmatch(r"([A-Za-z])(\d%s)" % digits, tag.strip())
    if m:
        return (ord(m.group(1).upper()) - 65) * 999 + int(m.group(2))
    m = re.fullmatch(r"(?i)ver(\d+)", tag.strip())
    if m:
        return int(m.group(1))
    m = re.search(r"(\d+)", tag)
    return int(m.group(1)) if m else 0

def a100_code(tag):           # copies A018 to A100 understand three digits only
    return code(tag, "{3}")

def label(c):
    if c <= 0:
        return "A000"
    idx = min((c - 1) // 999, 25)
    return chr(65 + idx) + str(c - idx * 999).zfill(2 if idx else 3)

def tag(v):                   # the tag that build-apk.yml gives a version
    return v[0] + "%03d" % int(v[1:])

names = ["A%03d" % n for n in range(17, 101)] + [chr(c) + "%02d" % n for c in range(66, 91) for n in range(1, 100)]
assert names[83] == "A100" and names[84] == "B01" and names[182] == "B99" and names[183] == "C01"
prev = 0
for v in names:
    assert label(code(v)) == v, v
    assert code(tag(v)) == code(v) == a100_code(tag(v)), v
    assert code(v) > prev, v
    prev = code(v)
assert code("ver017") == 17 and code("B01") == code("B001") == 1000

# why the tag keeps three digits: a phone on A100 would read the tag B01 as version 1 and never offer it
assert a100_code("B01") == 1 and a100_code("B001") > 100

# the app's own file says the same
kt = pathlib.Path(__file__).resolve().parents[1].joinpath("app/src/main/java/tz/sinnovate/messenger/core/AppVersion.kt").read_text(encoding="utf-8")
assert "\\\\d{2,3}" in kt and "if (idx == 0) 3 else 2" in kt
print("versioning tests passed")

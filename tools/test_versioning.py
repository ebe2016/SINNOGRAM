#!/usr/bin/env python3
"""Checks the A017..A100, then B01..B99, C01.. version numbering against how the apps read release tags.

Mirrors AppVersion.kt (new apps) and the old Updater.versionNumber (ver017 and older: first number in the tag).
A099 and A100 stay readable. B01 is newer than both. Future names B02 … B99 then C01 keep growing.
Run: python3 tools/test_versioning.py
"""
import pathlib, re

ROOT = pathlib.Path(__file__).resolve().parent.parent
GR = (ROOT / "app/build.gradle.kts").read_text(encoding="utf-8")

def code(tag):
    t = tag.strip()
    m = re.fullmatch(r"A(\d{3})", t, flags=re.I)
    if m:
        n = int(m.group(1))
        return n if 1 <= n <= 999 else 0
    m = re.fullmatch(r"([B-Z])(\d{2})", t, flags=re.I)
    if m:
        n = int(m.group(2))
        return (ord(m.group(1).upper()) - 65) * 999 + n if n >= 1 else 0
    m = re.fullmatch(r"([B-Z])(\d{3})", t, flags=re.I)
    if m:
        n = int(m.group(2))
        return (ord(m.group(1).upper()) - 65) * 999 + n if 1 <= n <= 999 else 0
    m = re.fullmatch(r"(?i)ver(\d+)", t)
    if m:
        return int(m.group(1))
    m = re.search(r"(\d+)", t)
    return int(m.group(1)) if m else 0

def label(c):
    if c <= 0:
        return "A000"
    if c <= 999:
        return "A" + str(c).zfill(3)
    idx = min((c - 1) // 999, 25)
    n = c - idx * 999
    letter = chr(65 + idx)
    if letter == "A":
        return "A" + str(n).zfill(3)
    return letter + str(n).zfill(2 if n <= 99 else 3)

def old_client(tag):          # ver017 and older: Regex("(\d+)").find(v)
    m = re.search(r"(\d+)", tag)
    return int(m.group(1)) if m else 0

def a100_client(tag):         # A018 .. A100: three-digit letter form, else first number
    m = re.fullmatch(r"([A-Za-z])(\d{3})", tag.strip())
    if m:
        return (ord(m.group(1).upper()) - 65) * 999 + int(m.group(2))
    m = re.fullmatch(r"(?i)ver(\d+)", tag.strip())
    if m:
        return int(m.group(1))
    m = re.search(r"(\d+)", tag)
    return int(m.group(1)) if m else 0

assert code("A017") == 17 and code("ver017") == 17
assert code("A018") == 18 and code("A099") == 99 and code("A100") == 100
assert code("B01") == 1000 and code("B02") == 1001 and code("B99") == 1098
assert code("C01") == 1999 and code("C02") == 2000
assert code("B001") == 1000  # leftover three-digit B tag maps to the same code as B01
assert label(17) == "A017" and label(18) == "A018" and label(99) == "A099"
assert label(100) == "A100" and label(999) == "A999"
assert label(1000) == "B01" and label(1001) == "B02" and label(1098) == "B99"
assert label(1999) == "C01"

# B01 is newer than A099 and A100, and the two-digit series keeps growing
assert code("B01") > code("A099")
assert code("B01") > code("A100")
assert code("B02") > code("B01")
assert code("B99") > code("B02")
assert code("C01") > code("B99")
assert code("C02") > code("C01")

# Check for update compares the GitHub tag with the installed label
assert code("B01") > code(label(99))    # installed A099
assert code("B01") > code(label(100))   # installed A100
assert code("B02") > code(label(1000))  # installed B01
assert code("C01") > code(label(1098))  # installed B99

# round trip for A-series through A100 and the two-digit B/C series
prev = 0
for i in range(17, 101):
    t = label(i)
    assert code(t) == i, (i, t)
    assert i > prev
    prev = i
for letter, start, end in (("B", 1000, 1098), ("C", 1999, 2097)):
    prev = code("A100") if letter == "B" else code("B99")
    for n in range(1, 100):
        t = "%s%02d" % (letter, n)
        c = code(t)
        assert label(c) == t, (t, c, label(c))
        assert c > prev, (t, c, prev)
        prev = c

# the next release is newer than every older copy
assert code("A018") > code("ver017")
# an old (ver017 or earlier) client must see A018 .. A100 as newer than what it has installed (17)
for n in range(18, 101):
    tag = "A%03d" % n
    assert old_client(tag) == n > old_client("ver017"), tag
# honest limit: copies still on A099 or A100 read B01 as the first number 1, so Check for update
# on those older installs will not offer B01 until B01 itself is installed (then B02 is seen as newer)
assert old_client("B01") == 1
assert a100_client("B01") == 1
assert a100_client("A100") == 100
assert a100_client("B01") < a100_client("A100")

# Gradle versionName / versionCode agree, and this tree is B01 or a later two-digit name
vn = re.search(r'versionName = "([^"]+)"', GR).group(1)
vc = int(re.search(r"versionCode = (\d+)", GR).group(1))
assert re.fullmatch(r"[B-Z]\d{2}", vn), vn
assert code(vn) == vc, (vn, vc, code(vn))
assert vc >= 1000 and vc > code("A099") and vc > code("A100")
print("versioning tests passed")

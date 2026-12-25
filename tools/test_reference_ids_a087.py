#!/usr/bin/env python3
"""
File: tools/test_reference_ids_a087.py
Purpose: DOC-01.07 (SIN-CR-20261216-001, A087) – checks that reference numbers follow the permanent numbering standard.
What it does: Reads docs/numbering-standard.md (the prefix list and the seven DOC-01 rules) and the newest entry of
              RELEASE_NOTES.md, and checks every requirement ID quoted there: known prefix, two-digit parent number,
              optional two-digit sub-numbers (PREFIX-NN or PREFIX-NN.NN), change requests SIN-CR-YYYYMMDD-NNN with a real
              date, instruction IDs INS-NNNN. Runs in the GitHub Actions build on every push (no Android SDK needed).
Run: python3 tools/test_reference_ids_a087.py
Created: 2026-12-16 (A087)
"""
import os, re, datetime
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
STD = open(os.path.join(ROOT, "docs/numbering-standard.md"), encoding="utf-8").read()
RN = open(os.path.join(ROOT, "RELEASE_NOTES.md"), encoding="utf-8").read()
fails = []
def ok(c, m):
    if not c: fails.append(m)

# prefixes from DOC-01.01
row = re.search(r"Prefixes: (.*?)\. A new prefix", STD)
ok(row is not None, "prefix list missing in docs/numbering-standard.md")
PREFIXES = set(re.findall(r"\b([A-Z]{2,4}) \(", row.group(1))) if row else set()
ok({"AI", "LRN", "DOC", "QA", "INT"} <= PREFIXES, "core prefixes listed")
for n in range(1, 8):
    ok("| DOC-01.%02d |" % n in STD, "standard row DOC-01.%02d" % n)

def check_ids(text, where):
    for m in re.finditer(r"\b([A-Z]{2,4})-(\d+)((?:\.\d+)*)\b", text):
        pre, num, sub = m.group(1), m.group(2), m.group(3)
        if pre in ("SIN", "CR", "INS", "SUP", "UTF", "SHA", "HTTP", "ISO", "TSH"): continue
        ok(pre in PREFIXES, "%s: unknown prefix in %s" % (where, m.group(0)))
        ok(len(num) == 2, "%s: parent number must have two digits: %s" % (where, m.group(0)))
        for s in [x for x in sub.split(".") if x]:
            ok(len(s) == 2, "%s: sub-number must have two digits: %s" % (where, m.group(0)))
    for m in re.finditer(r"\bSIN-CR-(\d{8})-(\d+)\b", text):
        try: datetime.datetime.strptime(m.group(1), "%Y%m%d")
        except ValueError: fails.append("%s: change request date not valid: %s" % (where, m.group(0)))
        ok(len(m.group(2)) == 3, "%s: change request sequence must have 3 digits: %s" % (where, m.group(0)))
    for m in re.finditer(r"\bINS-(\d+)\b", text):
        ok(len(m.group(1)) >= 4, "%s: instruction ID needs 4 digits: %s" % (where, m.group(0)))

# newest release-notes entry = text up to the second line that starts with a version "A### –" or "B01 –"
heads = [m.start() for m in re.finditer(r"(?m)^(?:A\d{3}|[B-Z]\d{2}) – ", RN)]
newest = RN[heads[0]:heads[1]] if len(heads) > 1 else RN
check_ids(newest, "RELEASE_NOTES newest entry")
check_ids(STD, "numbering standard")

# self-test of the checker
probe = []
saved = list(fails)
check_ids("AI-1 and LRN-01.1 and XYZ-01 and SIN-CR-20261399-001", "probe")
probe = fails[len(saved):]
del fails[len(saved):]
ok(len(probe) == 4, "checker must reject bad IDs (got %d of 4)" % len(probe))

if fails:
    print("FAIL test_reference_ids_a087:"); [print(" -", f) for f in fails]; raise SystemExit(1)
print("OK test_reference_ids_a087")

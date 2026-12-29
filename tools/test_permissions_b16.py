#!/usr/bin/env python3
"""
File: test_permissions_b16.py
Purpose: SIN-A23 – static checks of Permissions / Ruhusa (B16).
What it does: compares the words of the app with the drawing's words, checks both languages, mirrors the order in which
              permissions are asked, and checks that every permission of the manifest that needs a yes has its place.
Created: 2026-12-29 (B16)
"""
import json, re, sys
from pathlib import Path
R = Path(__file__).resolve().parents[1]
S = R / "app/src/main/java/tz/sinnovate/messenger"
rd = lambda p: (S / p).read_text(encoding="utf-8")
bad = []
def ok(c, m):
    if not c: bad.append(m)

J = json.loads((R / "docs/design/src/permissions_words.json").read_text(encoding="utf-8"))
K, C, A, U = (rd("settings/" + f + ".kt") for f in ("PermissionWords", "PermissionCheck", "PermissionsActivity", "PermissionsUi"))
def strings(x):
    if isinstance(x, str): yield x
    else:
        for y in (x.values() if isinstance(x, dict) else x): yield from strings(y)
for part in ("perms", "steps", "ui"):
    for k, v in J[part].items():
        ok('"%s" to ' % k in K, "missing in the app: " + k)
        for s in strings(v): ok(s in K, "words differ from the drawing: " + s)
        if part == "ui": ok(len(v) == 2 and all(v), "two languages: " + k)
        if part == "steps": ok(len(v[4]) == len(v[5]) > 0, "same number of lines in both languages: " + k)
for k in set(re.findall(r'\b(?:w|ui)\("(\w+)"', A + U)): ok(k in J["ui"], "unknown word " + k)

# the order: Android's lock first, then one page each, the short questions together, updates last
SHORT = ["post", "contacts", "photos", "mic"]
def order(off, lock, asks):
    out = ["gate"] if lock else []
    out += [x for x in ("notif", "a11y", "overlay", "usage", "battery") if x in off]
    short = [x for x in off if x in SHORT]
    out += [x for x in short if not asks(x)]
    if any(map(asks, short)): out.append("quick")
    if "install" in off: out.append("install")
    return out
ids = list(J["perms"])
ok(order(ids, True, lambda x: True) == ["gate", "notif", "a11y", "overlay", "usage", "battery", "quick", "install"], "the whole way has eight steps")
ok(order(["mic"], False, lambda x: True) == ["quick"] and order(["post"], False, lambda x: False) == ["post"], "short questions")
ok(order([], False, lambda x: True) == [], "nothing off, nothing asked")
ok('if (lock) out.add(GATE)' in C and 'listOf("notif", "a11y", "overlay", "usage", "battery")' in C and '"install" in off' in C, "the app keeps that order")
ok(all('"%s" ->' % i in C.split("fun off(")[0] for i in ids), "every permission is read from Android")

M = (R / "app/src/main/AndroidManifest.xml").read_text(encoding="utf-8")
for p in ("RECORD_AUDIO", "READ_CONTACTS", "READ_MEDIA_IMAGES", "POST_NOTIFICATIONS", "SYSTEM_ALERT_WINDOW", "PACKAGE_USAGE_STATS",
          "REQUEST_IGNORE_BATTERY_OPTIMIZATIONS", "REQUEST_INSTALL_PACKAGES"): ok(p in M, "manifest: " + p)
ok('android:name=".PermissionsActivity"' in M and 'android:exported="false"' in M.split('".PermissionsActivity"')[1][:120], "private screen")
ok("setOffered(act)" in A and "Prefs(act).locked" in A, "the question comes by itself once, never over the PIN screen")
ok("SetupScanUi.onOpen(this)" in rd("ui/MainActivity.kt") and "PermissionsActivity.offerOnce(this)" in rd("ui/MainActivity.kt"), "Check setup stays")
ok("needCard(this, \"a11y\")" in rd("groups/GroupReadActivity.kt"), "reading a group has the button")
B = rd("overlay/FloatingBubble.kt")
ok(B.count("Settings.ACTION_ACCESSIBILITY_SETTINGS") == 1 and B.count('openPermission("a11y")') == 4, "the floating panel uses the same way")
for f in (C, A, U): ok("performAction" not in f and "WRITE_SECURE" not in f, "never switches on by itself")
if bad:
    print("FAILED:"); [print(" -", x) for x in bad]; sys.exit(1)
print("B16 permissions: all checks passed")

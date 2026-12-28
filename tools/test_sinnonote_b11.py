#!/usr/bin/env python3
"""SIN-A18 (B11): SINNONOTE. Checks from the source that notes stay on the phone until Send and the fingerprint, that only the words of
the note go to the sheet, that a note is kept when the screen is left, and that a backup never drops notes. The rules themselves run in
tools/kotlin-checks/NoteRulesCheck.kt.   Created: 2026-12-28"""
import pathlib, re, sys
R = pathlib.Path(__file__).resolve().parent.parent
S = R / "app/src/main/java/tz/sinnovate/messenger"
strip = lambda s: re.sub(r"(?m)(?<!:)//.*$", "", re.sub(r"/\*.*?\*/", "", s, flags=re.S))
rd = lambda p: strip((S / p).read_text(encoding="utf-8"))
bad = []
def ok(c, s):
    if not c: bad.append(s)
ST, UI, RU, PS, FB, BK = (rd(p) for p in ("notes/SinnoNote.kt", "notes/SinnoNoteActivity.kt", "notes/NoteRules.kt", "projects/ProjectSheets.kt", "overlay/FloatingBubble.kt", "account/FullBackup.kt"))
for w in ["http", "LogSync", "Supabase", "AiClient", "startThread"]:
    ok(w not in ST and w not in RU, "the store never sends (" + w + ")")
ok(UI.count("ProjectSheets.startThread(") == 1 and UI.index("OwnerCheck.confirm(") < UI.index("ProjectSheets.startThread("), "one way out, after the fingerprint or PIN")
ok('setPositiveButton("Send") { _, _ -> confirmed(n, where) }' in UI and UI.count("confirmed(n, where)") == 1, "it says what goes and where before it sends")
ok("NoteRules.message(n)" in UI and "NoteRules.clientId(n)" in UI and "Pictures are not sent" in UI, "words only, with a steady client id")
ok(UI.count("AiClient.") == 2 and 'chip("Tidy up"' in UI, "the AI reads a note only on Tidy up")
ok("override fun onPause() { keep(); super.onPause() }" in UI, "a note is kept when the screen is left")
ok("AtomicFile" in ST and "if (broken.isNotEmpty()) return false" in ST, "written in one piece; a file that cannot be read is not written over")
ok("SinnoNote.merge(local, incomingText)" in BK and "SinnoNote.forget()" in BK, "a backup adds notes and drops none")
ok('put("kind", "New thread")' in PS.split("fun startThread")[1].split("fun tick")[0] and '"Approved"' not in PS.split("fun startThread")[1].split("fun tick")[0], "a note can only start a thread, never approve")
ok("SinnoNoteActivity.open(host, true)" in FB and '"sn_open"' in FB, "both ways in")
ok('android:name=".SinnoNoteActivity"\n            android:exported="false"' in (R / "app/src/main/AndroidManifest.xml").read_text(), "the screen is private to the app")
if bad:
    print("\n".join("FAIL: " + b for b in bad)); sys.exit(1)
print("sinnonote b11 ok")

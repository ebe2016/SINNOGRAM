#!/usr/bin/env python3
"""SIN-A15 (B10): the message log. Checks from the source that it never sends, uploads or reaches the AI, that it runs before and
apart from the reply rules, opens with the fingerprint, and removes old messages only by the chosen days. The rules themselves run
in tools/kotlin-checks/MessageLogCheck.kt.   Created: 2026-12-28"""
import pathlib, re, sys
R = pathlib.Path(__file__).resolve().parent.parent
S = R / "app/src/main/java/tz/sinnovate/messenger"
strip = lambda s: re.sub(r"(?m)(?<!:)//.*$", "", re.sub(r"/\*.*?\*/", "", s, flags=re.S))
rd = lambda p: strip((S / p).read_text(encoding="utf-8"))
bad = []
def ok(c, s):
    if not c: bad.append(s)
ML, UI, PR, WL = rd("messages/MessageLog.kt"), rd("messages/MessageLogActivity.kt"), rd("core/Prefs.kt"), rd("engine/WaListenerService.kt")
for w in ["RemoteInput", "answerNow", "actionIntent", "ReplyQueue", "http", "LogSync", "Supabase", "AiClient", "askDirect"]:
    ok(w not in ML and w not in UI, "the log never sends, uploads or asks the AI (" + w + ")")
ok(WL.index("MessageLog.note(") < WL.index("GroupKnowledge.note(") < WL.index("val incoming = mutableListOf"), "it reads before the reply rules")
ok("CustomerFlow.maskForLog(app, chatKey" in ML.split("private fun save(")[0], "an ID number typed in registration stays hidden")
ok('bool("ml_on", true)' in PR and 'bool("ml_lock", true)' in PR and 'int("ml_days", 90)' in PR, "defaults")
ok("if (!open())" in UI and UI.index("if (!open())") < UI.index("UiKit.searchBox"), "nothing is drawn before the fingerprint")
ok(ML.count(".delete(") == 1 and '"time < ?"' in ML, "only messages past the chosen days are removed")
ok("if (d >= prefs.mlDays)" in UI and "cannot be brought back" in UI, "a shorter time asks first")
for x in ("backup_rules", "data_extraction_rules"):
    ok('domain="database"' not in (R / ("app/src/main/res/xml/" + x + ".xml")).read_text(), "the log stays on this phone (" + x + ")")
ok('android:name=".MessageLogActivity"\n            android:exported="false"' in (R / "app/src/main/AndroidManifest.xml").read_text(), "the screen is private to the app")
if bad:
    print("\n".join("FAIL: " + b for b in bad)); sys.exit(1)
print("message log b10 ok")

#!/usr/bin/env python3
"""SIN-A09 / SIN-A10 (B06): reading groups and replying in groups are two features.
Checks from the source: knowledge never sends, each switch is its own, both start off, a reply still needs the choice of that
group, the backup stays apart from the activity log, and only Unmute is ever tapped. The rules themselves run for real in
tools/kotlin-checks/GroupFeaturesCheck.kt.   Created: 2026-12-26"""
import pathlib, re, sys
R = pathlib.Path(__file__).resolve().parent.parent
S = R / "app/src/main/java/tz/sinnovate/messenger"
rd = lambda p: (S / p).read_text(encoding="utf-8")
strip = lambda s: re.sub(r"(?m)(?<!:)//.*$", "", re.sub(r"/\*.*?\*/", "", s, flags=re.S))
bad = []
def ok(c, s):
    if not c: bad.append(s)
KN, HE, UI = strip(rd("groups/GroupKnowledge.kt")), strip(rd("groups/GroupHealth.kt")), strip(rd("groups/GroupsActivity.kt"))
PR, WL, LS = strip(rd("core/Prefs.kt")), strip(rd("engine/WaListenerService.kt")), strip(rd("core/LogSync.kt"))
for w in ["RemoteInput", "fillAndSend", "pushToChat", "answerNow", "actionIntent", "ReplyQueue", "setText"]:
    ok(w not in KN and w not in HE, "group knowledge / health never sends (" + w + ")")
ok("prefs.groups" not in KN and "groupReply" not in KN, "knowledge does not look at the reply switch")
know = UI.split("private fun knowledge()")[1].split("private fun loadStats")[0]; rep = UI.split("private fun replies()")[1]
ok("prefs.groups =" not in know and "setGroupReplyMode" not in know, "the knowledge screen cannot turn replies on")
ok("gkOn =" not in rep and "gkGroups =" not in rep, "the replies screen cannot turn reading on")
ok('bool("gk_on", false)' in PR and 'bool("groups", false)' in PR, "both start off")
st = PR.split("fun startTwoGroupFeatures")[1].split("\n    }")[0]
ok("groups = false" in st and "group_two_features_b06" in st, "off once after the update")
ok("else GroupFeatures.OFF" in PR.split("fun groupReplyMode")[1].split("fun setGroupReplyMode")[0], "a group nobody chose for is Off")
ok("val groupApprovalRequired: Boolean get() = true" in PR, "no global switch lets every group answer by itself")
ok("prefs.groups," not in WL and "prefs.groups)" not in WL, "the reply engine asks for the choice of that group everywhere")
ok(WL.index("GroupKnowledge.note(") < WL.index("val incoming = mutableListOf"), "reading comes before the reply rules")
ok("!Prefs(ctx).gkReads(chatKey, name)" in KN, "only ticked groups are kept")
ok("kind=neq.${GroupKnowledge.KIND}" in LS and "kind=eq.$KIND" in KN, "group messages and the activity log stay apart")
ok("hidePrivate(it.text" in KN and "parseFound(" in KN, "private details are out before the AI reads")
ok("GroupFeatures.forAi(prefs.gkLearned)" in rd("ai/CourseData.kt"), "approved answers reach customer replies")
A = strip(rd("engine/WaAccessibilityService.kt")).split("fun clickUnmute")[1].split("fun rowIsHeld")[0]
ok("isUnmuteButton" in A and "clickPhrase" not in A, "only the exact word Unmute is tapped")
ok("a.rowIsHeld()) { a.goBack()" in HE, "Back only while a row is held")
ok('android:name=".GroupsActivity"\n            android:exported="false"' in (R / "app/src/main/AndroidManifest.xml").read_text(), "the screen is private to the app")
if bad:
    print("\n".join("FAIL: " + b for b in bad)); sys.exit(1)
print("group features b06 ok")

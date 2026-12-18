#!/usr/bin/env python3
"""
File: tools/test_mistake_alerts_a082.py
Purpose: NTF-01 / NTF-02 (A082) – checks the material-mistake alerts without a phone.
What it does: Mirrors the pure rules of MistakeAlerts.kt (channel id per choice set, quiet hours across midnight,
              HH:MM parsing, reminder limit) and checks the wiring: material findings use the new alert (the daily
              report keeps the review channel, so the A060 review is preserved), high importance + sound + vibration by
              default, private lock-screen content with a public version, no full-screen intent, deep link to the
              finding, reminders stop when nothing is open, test alert, settings entry, manifest, search, help texts,
              and new Prefs defaults.
Run: python3 tools/test_mistake_alerts_a082.py
Created: 2026-12-15 (A082)
"""
import os, re, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "app/src/main/java/tz/sinnovate/messenger")
def rd(n): return open(os.path.join(SRC, n), encoding="utf-8").read()
MA = rd("review/MistakeAlerts.kt"); ACT = rd("review/MistakeAlertsActivity.kt"); RR = rd("review/ReplyReview.kt"); PREFS = rd("core/Prefs.kt")
SET = rd("settings/SettingsActivity.kt"); HELP = rd("ui/HelpTexts.kt"); IDX = rd("ui/SearchIndex.kt"); NAV = rd("ui/SearchNav.kt")
MAN = open(os.path.join(ROOT, "app/src/main/AndroidManifest.xml"), encoding="utf-8").read()
fails = []
def ok(c, m):
    if not c: fails.append(m)

def in_quiet(now, start, end):
    if start == end: return False
    if start < end: return start <= now < end
    return now >= start or now < end
ok(in_quiet(23*60, 22*60, 6*60) and in_quiet(5*60, 22*60, 6*60) and not in_quiet(12*60, 22*60, 6*60), "window across midnight")
ok(in_quiet(13*60, 12*60, 14*60) and not in_quiet(14*60, 12*60, 14*60), "daytime window, end excluded")
ok(not in_quiet(10, 600, 600), "start == end means off")
ok("startMin < endMin -> nowMin in startMin until endMin" in MA and "else -> nowMin >= startMin || nowMin < endMin" in MA, "Kotlin quiet rule")

def parse_hm(s):
    m = re.match(r"^(\d{1,2}):(\d{2})$", s.strip())
    if not m: return None
    h, mi = int(m.group(1)), int(m.group(2))
    return h*60+mi if 0 <= h <= 23 and 0 <= mi <= 59 else None
ok(parse_hm("22:00") == 1320 and parse_hm("6:05") == 365 and parse_hm("24:00") is None and parse_hm("x") is None, "HH:MM parse")

def should_remind(open_, sent, every): return open_ > 0 and every > 0 and sent < 6
ok(should_remind(1, 0, 30) and not should_remind(0, 0, 30) and not should_remind(2, 6, 30) and not should_remind(1, 0, 0), "reminder rule")
ok("const val MAX_REMINDERS = 6" in MA, "6 reminders max")

ok('PREFIX + key' in MA and '"s" + (if (sound) 1 else 0) + "v"' in MA, "channel id changes with the choices")
ok("NotificationManager.IMPORTANCE_HIGH" in MA, "high importance (heads-up) by default")
ok("Settings.System.DEFAULT_NOTIFICATION_URI" in MA and "enableVibration(prefs.maVibrate)" in MA, "sound + vibration")
ok("setVisibility(Notification.VISIBILITY_PRIVATE)" in MA and ".setPublicVersion(pub)" in MA, "lock screen hides content")
ok("setFullScreenIntent" not in MA, "no full-screen intent")
ok("deleteNotificationChannel" in MA, "old mistake channels removed")
ok("IMPORTANCE_LOW" in MA and "setSound(null, null)" in MA, "quiet-hours channel is silent")
ok("MistakeAlerts.notifyFinding(ctx, notifId(m.id)" in RR and "EXTRA_FINDING, m.id)" in RR, "material finding → alert with deep link")
ok('post(ctx, 7599, "Daily reply review' in RR, "daily report keeps the review channel (A060 preserved)")
ok("ReplyReview.openFindings(ctx).size" in MA, "reminders only while findings are open")
ok("currentInterruptionFilter" in MA and "areNotificationsEnabled" in MA, "respects permission and Do Not Disturb")
for k, d in [("ma_sound", "true"), ("ma_vibrate", "true"), ("ma_popup", "true"), ("ma_quiet_on", "false")]:
    ok(f'bool("{k}", {d})' in PREFS, f"default {k}={d}")
ok('int("ma_remind_min", 30)' in PREFS, "reminders every 30 min by default")
ok("MistakeAlerts.test(this)" in ACT and "RingtoneManager.ACTION_RINGTONE_PICKER" in ACT and "TimePickerDialog" in ACT, "test, sound choice, quiet hours UI")
ok("MistakeAlertsActivity.open(this)" in SET, "Settings → AI jobs entry")
ok('android:name=".MistakeAlertsActivity"' in MAN, "screen declared")
ok('"screen:mistake_alerts"' in IDX and '"mistake_alerts" -> MistakeAlertsActivity.open(c)' in NAV, "findable in Search")
for k in ["ma_intro", "ma_android", "ma_sound", "ma_sound_pick", "ma_vibrate", "ma_popup", "ma_quiet", "ma_remind", "ma_test"]:
    ok(f'"{k}" to "' in HELP, "help " + k)
for n, s in [("review/MistakeAlerts.kt", MA), ("review/MistakeAlertsActivity.kt", ACT)]:
    ok(s.startswith("/*") and "Created: 2026-12-15 (A082)" in s[:2500], n + " header")
if fails:
    print("FAIL"); [print(" -", f) for f in fails]; sys.exit(1)
print("mistake alerts a082 ok")

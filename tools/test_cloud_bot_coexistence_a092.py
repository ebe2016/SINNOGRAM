#!/usr/bin/env python3
"""A092: SINNOGRAM coexists with the Cloud API bot on the shared WhatsApp number.

Checks: registration forms expire after 20 minutes; CANCEL/RESET, 0/MENU/MENYU and PEPMIS leave an active
registration or payment form (PEPMIS returns null); the Cloud API bot backup-mode switch gates skipReason
before the customer buttons and the AI reply, and is shown in Settings, SearchIndex and HelpTexts.
Run: python3 tools/test_cloud_bot_coexistence_a092.py
"""
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "app/src/main/java/tz/sinnovate/messenger"
CF = (SRC / "crm/CustomerFlow.kt").read_text()
CB = (SRC / "crm/CustomerButtons.kt").read_text()
WL = (SRC / "engine/WaListenerService.kt").read_text()
PR = (SRC / "core/Prefs.kt").read_text()
SA = (SRC / "settings/SettingsActivity.kt").read_text()
SI = (SRC / "ui/SearchIndex.kt").read_text()
HT = (SRC / "ui/HelpTexts.kt").read_text()

fails = 0
def ok(cond, msg):
    global fails
    print(("PASS " if cond else "FAIL ") + msg)
    if not cond:
        fails += 1

def body(src, start, end=None):
    i = src.index(start)
    j = src.index(end, i + len(start)) if end else len(src)
    return src[i:j]

# 1. form expiry
ok("private const val FORM_MAX_AGE_MS = 20L * 60_000L" in CF, "FORM_MAX_AGE_MS is 20 minutes")
ok("24L * 3_600_000L" not in CF, "the 24-hour form age is gone")
ok("now - snp.optLong(\"at\") < 30 * 60_000L" in CF, "payment form still expires after 30 minutes")

# 2. breakouts
form = body(CF, "private fun formStep(", "\n    private fun ")
snp = body(CF, "private fun snpStep(", "\n    private fun ")
ok("private fun formStep(ctx: Context, prefs: Prefs, chat: ChatStore.Chat, f: JSONObject, text: String): Reply?" in CF,
   "formStep may return null (PEPMIS)")
ok("private fun snpStep(ctx: Context, prefs: Prefs, chat: ChatStore.Chat, o: JSONObject, text: String): Reply?" in CF,
   "snpStep may return null (PEPMIS)")
ok('setOf("cancel", "stop", "acha", "sitisha")' in CB, "isCancel still covers CANCEL / STOP / ACHA / SITISHA")
for name, b, key in (("registration", form, 'o.remove("form")'), ("payment", snp, "saveSnp(ctx, key, null)")):
    pep = b.find("if (isPepmis(t))")
    can = b.find("if (CustomerButtons.isCancel(t) || isReset(t))")
    men = b.find("if (isMenuWord(t))")
    ok(pep >= 0 and "return null" in b[pep:pep + 160] and key in b[pep:pep + 160], f"{name}: PEPMIS clears the form and returns null")
    ok(can >= 0 and key in b[can:can + 220], f"{name}: CANCEL / RESET clear the form")
    ok(men >= 0 and "return menu(ctx, prefs, chat)" in b[men:men + 220] and key in b[men:men + 220], f"{name}: 0 / MENU / MENYU clear the form and show the menu")
    first_step = min(x for x in (b.find("when (f.optString(\"step\"))"), b.find("return when (o.optString(\"step\"))")) if x >= 0)
    ok(0 <= pep < first_step and 0 <= can < first_step and 0 <= men < first_step, f"{name}: breakouts run before the step checks (no 'email does not look right')")
ok('CustomerButtons.normalize(text) == "reset"' in CF, "RESET is recognised")
ok('n == "menu" || n == "menyu"' in CF and "CustomerButtons.numberChoice(text) == 0" in CF, "0 / MENU / MENYU are recognised")
ok('n == "pepmis" || n.startsWith("pepmis ")' in CF, "PEPMIS exact or 'PEPMIS ...' is recognised")
handle = body(CF, "fun handle(", "private fun jsonList")
ok("return formStep(ctx, prefs, chat, form, text)" in handle and "return snpStep(ctx, prefs, chat, snp, text)" in handle,
   "handle() passes a null breakout straight through")

# mirror the matching rules
import re
def normalize(t): return re.sub(r"\s+", " ", re.sub(r"[^\w ]", " ", t.lower(), flags=re.U)).strip()
def number(t):
    m = re.fullmatch(r"\s*(\d{1,2})\s*[.)]?\s*", t); return int(m.group(1)) if m else None
def pepmis(t): n = normalize(t); return n == "pepmis" or n.startswith("pepmis ")
def menu_word(t): n = normalize(t); return number(t) == 0 or n in ("menu", "menyu")
def reset(t): return normalize(t) == "reset"
ok(all(pepmis(x) for x in ("PEPMIS", "pepmis", "Pepmis menu", "PEPMIS!")), "PEPMIS matches")
ok(not any(pepmis(x) for x in ("pepmisx", "my pepmis", "name@gmail.com")), "other words are not PEPMIS")
ok(all(menu_word(x) for x in ("0", " 0 ", "MENU", "menyu", "Menu.")) and not menu_word("1"), "menu words match")
ok(reset("RESET") and reset("reset") and not reset("reset password"), "RESET matches only the whole word")

# 3. backup mode
ok("var cloudBotBackupMode: Boolean" in PR, "Prefs has cloudBotBackupMode")
cb = body(PR, "var cloudBotBackupMode: Boolean", "\n\n")
ok("get() = coexistActive" in cb and "set(v) { coexistActive = v }" in cb, "cloudBotBackupMode is the saved coexist_active switch")
ok('get() = bool("coexist_active", false)' in PR, "backup mode is off by default")
skip = body(WL, "private fun skipReason(", "private fun List<String>.anyMatch")
ok('if (prefs.cloudBotBackupMode) return "backup mode: Cloud API bot is active"' in skip, "skipReason stops replies in backup mode")
oninc = body(WL, "private fun onIncoming(", "fun pushToChat(")
ok(oninc.index("skipReason(chatKey, chatName, isGroup)") < oninc.index("customerButtons(chatKey, chatName, pkg"),
   "skipReason runs before the customer buttons in onIncoming")
ok(WL.count("skipReason(") >= 6, "skipReason also guards the delayed AI reply and catch-up paths")
ok('"Cloud API bot active (backup mode)"' in SA and "prefs.cloudBotBackupMode" in SA, "Settings shows the backup-mode switch")
ok("bot.sinnovateinstitute.ac.tz is handling that number" in SA, "Settings explains the backup mode")
ok("cloud api bot active backup mode" in SI, "SearchIndex finds the backup mode")
ok("Cloud API bot active (backup mode)" in HT, "HelpTexts explains the backup mode")

print("ALL PASS" if fails == 0 else f"{fails} FAILED")
raise SystemExit(1 if fails else 0)

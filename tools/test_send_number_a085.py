#!/usr/bin/env python3
"""
File: tools/test_send_number_a085.py
Purpose: A085 – checks sending a customer button to a typed number that is not in the chat list yet.
What it does: Mirrors the number key (last 9 digits) and checks the wiring: only when Answer customer buttons is on,
              one chat only, Login refused, accessibility required, the chat must open on that number (digits match)
              so nothing goes to the wrong chat, the remembered list moves to the real chat when the customer
              replies, the screen field and button, version A085 and release notes.
Run: python3 tools/test_send_number_a085.py
Created: 2026-12-16 (A085)
"""
import os, re, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "app/src/main/java/tz/sinnovate/messenger")
def rd(n): return open(os.path.join(SRC, n), encoding="utf-8").read()
CS = rd("crm/CustomerSender.kt"); CF = rd("crm/CustomerFlow.kt"); ACT = rd("crm/CustomerButtonsActivity.kt")
GR = open(os.path.join(ROOT, "app/build.gradle.kts"), encoding="utf-8").read()
RN = open(os.path.join(ROOT, "RELEASE_NOTES.md"), encoding="utf-8").read()
fails = []
def ok(c, m):
    if not c: fails.append(m)
def number_key(d): return "num:" + re.sub(r"\D", "", d)[-9:]
ok(number_key("+255 784 555 147") == number_key("0784555147") == "num:784555147", "number key from any format")
ok('fun numberKey(digits: String) = "num:" + digits.filter { it.isDigit() }.takeLast(9)' in CF, "Kotlin number key")
ok("adoptNumberState(ctx, chat)" in CF and "all.remove(nk)" in CF and "if (!all.has(chat.key)) all.put(chat.key, o)" in CF, "state moves to the real chat")
ok("fun startNumber(ctx: Context, buttonId: String, typed: String): String?" in CS, "startNumber")
ok('if (!prefs.cbOn) return' in CS.split("fun startNumber")[1][:600], "only when customer buttons are on")
ok("buttonId == CustomerButtons.LOGIN" in CS and "CustomerButtons.normalizePhone(typed)" in CS, "Login refused; number validated")
ok("sendOne(ctx, label, \"\", digits, reply.text)" in CS and "digits.endsWith(d.takeLast(9))" in CS, "sends only when the chat opened on that number")
ok("Send to this number" in ACT and "CustomerSender.startNumber(this, sendButton" in ACT, "screen field and button")
ok(int(re.search(r'versionCode = (\d+)', GR).group(1)) >= 85, "version A085 or later")
ok("A085 – Send a customer button" in RN, "release notes")
if fails:
    print("FAIL:", *fails, sep="\n  "); sys.exit(1)
print("test_send_number_a085: all checks passed")

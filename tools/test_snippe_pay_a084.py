#!/usr/bin/env python3
"""
File: tools/test_snippe_pay_a084.py
Purpose: INT-04 (A084) – checks paying inside WhatsApp with the Snippe PIN prompt without a phone.
What it does: Mirrors the pure rules of SnippePay.kt (Tanzanian number, key shape, fee from cents with the discount
              price first, verdicts, name split) and checks the wiring: off by default, key in the secure file
              (key_ prefix), How to pay only switches to Snippe when ready and the live fee is known, the payment
              steps (name, email, number, confirm 1/2/0, CANCEL, PIN warning), one open prompt per chat, the request
              body (payment_type mobile, details amount/currency TZS, phone_number, customer), the 20 s poll for 10 min,
              receipt in the chat through the notification Reply button with the Officer list as fallback, no class
              link promised, settings card, help texts, version A084 and release notes.
Run: python3 tools/test_snippe_pay_a084.py
Created: 2026-12-16 (A084)
"""
import os, re, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "app/src/main/java/tz/sinnovate/messenger")
def rd(n): return open(os.path.join(SRC, n), encoding="utf-8").read()
SP = rd("crm/SnippePay.kt"); CF = rd("crm/CustomerFlow.kt"); PREFS = rd("core/Prefs.kt"); ACT = rd("crm/CustomerButtonsActivity.kt")
WL = rd("engine/WaListenerService.kt"); HELP = rd("ui/HelpTexts.kt")
GR = open(os.path.join(ROOT, "app/build.gradle.kts" if os.path.exists(os.path.join(ROOT, "app/build.gradle.kts")) else "app/build.gradle"), encoding="utf-8").read()
RN = open(os.path.join(ROOT, "RELEASE_NOTES.md"), encoding="utf-8").read()
fails = []
def ok(c, m):
    if not c: fails.append(m)

# [T001] pure rules (mirrors)
def tz_mobile(raw):
    d = re.sub(r"\D", "", raw)
    m = re.match(r"^(?:255|0)?([67]\d{8})$", d)
    return "255" + m.group(1) if m else None
ok(tz_mobile("0754 123 456") == "255754123456" and tz_mobile("+255 684 000 111") == "255684000111", "TZ numbers")
ok(tz_mobile("754123456") == "255754123456" and tz_mobile("0222123456") is None and tz_mobile("12345") is None, "invalid numbers")
def key_ok(k): return re.match(r"^snp_[A-Za-z0-9_\-]{16,}$", k.strip()) is not None
ok(key_ok("snp_" + "a" * 64) and not key_ok("sk_live_x") and not key_ok("snp_short"), "key shape")
def fee(price, disc):
    cents = disc if disc and 0 < disc < price else price
    return cents // 100 if cents > 0 else None
ok(fee(55000000, None) == 550000 and fee(55000000, 45000000) == 450000 and fee(55000000, 60000000) == 550000, "fee from cents, discount first")
def verdict(st, created, now, limit=600000):
    s = st.lower()
    if s in ("completed", "success", "successful", "paid"): return "paid"
    if s in ("failed", "expired", "voided", "cancelled", "canceled", "reversed"): return "failed"
    return "give_up" if now - created > limit else "wait"
ok(verdict("completed", 0, 1) == "paid" and verdict("failed", 0, 1) == "failed" and verdict("pending", 0, 1) == "wait" and verdict("pending", 0, 700000) == "give_up", "verdicts")

# [T002] Kotlin mirrors exist
ok('Regex("^(?:255|0)?([67]\\\\d{8})$")' in SP, "Kotlin TZ rule")
ok('Regex("^snp_[A-Za-z0-9_\\\\-]{16,}$")' in SP, "Kotlin key rule")
ok('"completed", "success", "successful", "paid" -> "paid"' in SP and '"failed", "expired", "voided", "cancelled", "canceled", "reversed" -> "failed"' in SP, "Kotlin verdicts")
ok('optLong("discount_price_cents")' in SP and 'optLong("price_cents")' in SP and "cents / 100" in SP and '"TZS"' in SP, "fee from live record")

# [T003] off by default, key secure
ok('bool("snp_on", false)' in PREFS and 'str("key_snippe", "")' in PREFS, "prefs defaults; key in secure file")
ok('k.startsWith("key_")' in PREFS, "key_ prefix is secret")

# [T004] request + poll
ok('"payment_type", "mobile"' in SP and '"amount", amount).put("currency", "TZS")' in SP and '"phone_number", phone' in SP and '"firstname"' in SP and '"email", email' in SP, "request body")
ok('"Idempotency-Key"' in SP and 'Bearer $key' in SP and 'API = "https://api.snippe.sh/v1"' in SP, "auth + idempotency")
ok("POLL_SECONDS = 20L" in SP and "POLL_FOR_MS = 10 * 60_000L" in SP and "class SnippePollWorker" in SP, "poll every 20 s for 10 min")
ok("pushToChat(chatKey, chatName, text)" in SP and "noteOfficerFromFlow" in SP, "receipt in chat, Officer fallback")
ok("fun pushToChat(chatKey: String, chatName: String, text: String): Boolean" in WL and "fun noteOfficerFromFlow" in WL, "listener hooks")
ok("Zoom" not in SP and "class link" in SP, "no class link promised by the AI")
ok("openFor(ctx, key)" in CF, "one open prompt per chat")

# [T005] flow wiring
ok("if (SnippePay.ready(prefs)) SnippePay.feeFor(prefs, c.id)?.let { fee -> return startSnippe(" in CF, "How to pay switches only when ready + fee known")
for step in ('S_NAME = "name"', 'S_EMAIL = "email"', 'S_PHONE = "phone"', 'S_CONFIRM = "confirm"'): ok(step in CF, "step " + step)
ok("1. Send the payment prompt now\\n2. Use another number\\n0. Main menu" in CF, "confirm menu")
ok("never send your PIN here" in CF and "looksLikePin(t)" in CF, "PIN warning")
ok('st.remove("snp")' in CF and "30 * 60_000L" in CF, "payment state expires")
ok("fun markPaid(" in CF and '"paidRef"' in CF, "registration marked paid")

# [T006] UI, help, version, notes
ok("Mobile-money payments (Snippe)" in ACT and "prefs.snpKey = k" in ACT and "secret = true" in ACT, "settings card")
ok('"cb_snippe" to' in HELP and HELP.count('"cb_snippe"') == 2, "help texts")
ok(re.search(r'versionCode = (\d+)', GR) and int(re.search(r'versionCode = (\d+)', GR).group(1)) >= 84, "version A084 or later")
ok("A084 – Pay inside WhatsApp" in RN, "release notes")
ok("Created: 2026-12-16 (A084)" in SP, "header comment")

if fails:
    print("FAIL:", *fails, sep="\n  "); sys.exit(1)
print("test_snippe_pay_a084: all checks passed")

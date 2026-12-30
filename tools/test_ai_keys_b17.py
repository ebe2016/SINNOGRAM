#!/usr/bin/env python3
"""B17 / SIN-A25: the state of each AI key in plain words, its usage, and the three dots; the key opens only after a lock.
Mirrors AiUsage.kindOf and checks the wiring. Made-up messages only. Created: 2026-12-29"""
import pathlib, re, sys
R = pathlib.Path(__file__).resolve().parent.parent
S = R / "app/src/main/java/tz/sinnovate/messenger"
rd = lambda p: (S / p).read_text(encoding="utf-8")
bad = []
def ok(c, s):
    if not c: bad.append(s)
U, M, A, SET, PC, BK = rd("ai/AiUsage.kt"), rd("settings/AiKeyMenu.kt"), rd("ai/AiClient.kt"), rd("settings/SettingsActivity.kt"), rd("ai/ProviderConnect.kt"), rd("account/FullBackup.kt")
def classify(m):
    g = re.search(r"HTTP (\d{3})", m); c = int(g.group(1)) if g else 0; low = m.lower()
    if c in (401, 403) or c == 400 and any(x in low for x in ("api key", "api_key", "authentication")): return "KEY"
    return "LIMIT" if c == 429 else "SERVER" if 500 <= c < 600 else "OTHER"
def kind(p, m):
    low = m.lower()
    if "credit balance" in low or "insufficient_quota" in low or low.startswith("http 402") or (p == "openai" and "exceeded your current quota" in low): return "CREDIT"
    return classify(m)
ok(kind("claude", "HTTP 400: Your credit balance is too low to access the API") == "CREDIT", "Claude without credit")
ok(kind("openai", "HTTP 429: You exceeded your current quota, please check your plan") == "CREDIT", "OpenAI without credit")
ok(kind("gemini", "HTTP 429: You exceeded your current quota") == "LIMIT", "Gemini's free limit is not a bill")
ok(kind("claude", "HTTP 401: invalid x-api-key") == "KEY" and kind("gemini", "HTTP 400: API key not valid") == "KEY", "refused key")
ok(kind("openai", "HTTP 503: busy") == "SERVER", "provider down")
for s in ("credit balance", "insufficient_quota", "http 402", 'provider == "openai" && m.contains("exceeded your current quota")'): ok(s in U, "same rule in the Kotlin: " + s)
for s in ("Disconnected: no key is saved", "not tested yet", "Connected: it works", "Key refused or expired", "Out of credit"): ok(s in U, "plain words: " + s)
ok('listOf("State now", "Usage", "Edit the key", "Copy the key", "Disconnect")' in M, "the three dots")
ok("Last check: " in M, "the time of the last check")
ok(M.count("unlock(act, ") == 2 and '"Edit the key" -> unlock' in M and '"Copy the key" -> unlock' in M, "the key opens only after a lock")
ok("OwnerCheck.secure(act)" in M and "Profile.checkPin" in M and "A lock is needed first" in M, "phone lock, else SINNOGRAM's PIN, else it says so")
ok("FLAG_SECURE" in M and "IS_SENSITIVE" in M and "clearClipboardIf(app, key)" in M, "no pictures of the key; the copy leaves the clipboard")
for f, t in (("AiUsage", U), ("AiKeyMenu", M)): ok("Log." not in t and "LogDb" not in t and "IssueLog" not in t, f + " writes no log")
ok('put("fp", fp(key))' in U and not re.search(r"putString\([^)]*\bkey\b", U), "only a fingerprint of the key is kept")
ok("sinno_ai_usage" not in BK, "not part of a backup")
ok("AiUsage.ok(provider, key)" in A and "AiUsage.failed(provider, key, e)" in A and rd("ai/AiImageStudio.kt").count("AiUsage.counted(") == 3, "every call is counted, pictures too")
ok("AiUsage.init(this)" in rd("core/App.kt") and "AiUsage.saw(p, key, AiUsage.State.OK)" in PC and "AiUsage.forget(ctx, p)" in PC, "wired")
ok("AiKeyMenu.stateRow(" in SET and "OwnerCheck.onResult(" in SET, "on each provider card")
ok("stand with the provider only" in M and "usageUrl" in M, "says that the bill stands with the provider")
if bad:
    print("FAIL"); [print(" -", x) for x in bad]; sys.exit(1)
print("B17 AI keys: all checks passed")

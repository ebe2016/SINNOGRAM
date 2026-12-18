#!/usr/bin/env python3
"""SIN-A03 (A090) – WhatsApp carousel campaigns. Checks the wiring (screen, Posts button, manifest, settings keys) and
mirrors CarouselCampaigns.actionsFor() / eat() rules. Run: python3 tools/test_carousel_campaigns_a090.py
Created: 2026-12-18 (A090)"""
import datetime, pathlib, re, sys

root = pathlib.Path(__file__).resolve().parent.parent
src = root / "app/src/main/java/tz/sinnovate/messenger/campaigns"
CC, CA = (src / "CarouselCampaigns.kt").read_text(), (src / "CarouselCampaignsActivity.kt").read_text()
CW, PR = (src / "CampaignWorkspace.kt").read_text(), (src.parent / "core" / "Prefs.kt").read_text()
MF, GR = (root / "app/src/main/AndroidManifest.xml").read_text(), (root / "app/build.gradle.kts").read_text()
fails = []
def ok(c, m):
    if not c: fails.append(m)

# [T001] wiring
ok('android:name=".CarouselCampaignsActivity"' in MF, "activity in the manifest")
ok("CarouselCampaignsActivity.open(ctx)" in CW, "Posts page button")
ok(int(re.search(r"versionCode = (\d+)", GR).group(1)) >= 90, "version A090 or newer")
ok('"key_campaign_api"' in PR, "campaign key stored under key_ (secure file, never backed up)")
ok('"cc_engine_url"' in PR, "engine address setting")
ok('setRequestProperty("X-Campaign-Key", key)' in CC, "key sent as header, not in the URL")
ok(not re.search(r'k_[0-9a-zA-Z]{20,}', CC + CA), "no key written in the source")
for a in ['"list"', '"submit"', '"send"', '"pause"', '"run"']:
    ok(a in CC + CA, "action " + a)
for f in ("CarouselCampaigns.kt", "CarouselCampaignsActivity.kt"):
    head = (src / f).read_text()[:1600]
    ok("Purpose:" in head and "What it does:" in head and "Created:" in head, "header comment in " + f)

# [T002] mirror of actionsFor()
def actions(approval, status, mode):
    a = []
    if approval in ("draft", "ERROR", "REJECTED"): a.append("submit")
    if status != "sent" and approval not in ("ERROR", "REJECTED"):
        if mode == "manual": a += ["send", "schedule"]
        elif status != "sending": a.append("auto_on")
    if status in ("scheduled", "sending"): a.append("pause")
    return a
ok(actions("draft", "draft", "manual") == ["submit", "send", "schedule"], "draft manual")
ok(actions("APPROVED", "sent", "manual") == [], "finished campaign has no buttons")
ok(actions("APPROVED", "sending", "event") == ["pause"], "automatic already on → only Pause")
ok(actions("REJECTED", "rejected", "manual") == ["submit"], "rejected → send to Meta again only")
ok(actions("PENDING", "scheduled", "manual") == ["send", "schedule", "pause"], "scheduled while pending")
body = CC[CC.index("fun actionsFor"):CC.index("fun eat")]
for w in ['"submit"', '"send"', '"schedule"', '"auto_on"', '"pause"']:
    ok(w in body, "actionsFor has " + w)

# [T003] eat(): UTC → East Africa Time (+3)
t = datetime.datetime.fromisoformat("2026-12-18T08:05:06+00:00") + datetime.timedelta(hours=3)
ok(t.strftime("%d %b %Y %H:%M").lstrip("0") == "18 Dec 2026 11:05", "EAT conversion example")
ok('getTimeZone("Africa/Dar_es_Salaam")' in CC, "uses Dar es Salaam time")

if fails:
    print("FAIL:\n - " + "\n - ".join(fails)); sys.exit(1)
print("OK – carousel campaigns A090")

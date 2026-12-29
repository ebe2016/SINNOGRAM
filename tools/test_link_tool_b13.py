#!/usr/bin/env python3
"""B13 / SIN-A20: Link tools. Mirrors LinkRules.kt with made-up links, checks the wiring (menus, search, help,
manifest, settings, version) and the safety rules of the app side and of the link server, and runs the server
check (tools/links_server_check.sh) when php and curl are installed.
Created: 2026-12-29"""
import pathlib, re, shutil, subprocess, sys

R = pathlib.Path(__file__).resolve().parent.parent
S = R / "app/src/main/java/tz/sinnovate/messenger"
rd = lambda p: (S / p).read_text(encoding="utf-8")
bad = []
def ok(c, s):
    if not c: bad.append(s)

# ---- mirror of LinkRules.kt ----
RESERVED = {"index", "data", "config", "api", "admin", "login"}
def clean_name(raw):
    s = raw.strip().lower()
    s = re.sub(r"[\s_/.]+", "-", s); s = re.sub(r"[^a-z0-9-]", "", s); s = re.sub(r"-{2,}", "-", s)
    return s.strip("-")[:40].strip("-")
def name_ok(n): return bool(re.fullmatch(r"[a-z0-9][a-z0-9-]{1,39}", n)) and n not in RESERVED
def clean_url(raw):
    u = raw.strip()
    if not u or re.search(r"\s", u): return ""
    if "://" not in u: u = "https://" + u
    return u if re.fullmatch(r"https?://[^\s<>\"']+", u, re.I) and len(u) <= 2000 and "." in u.split("://", 1)[1] else ""
def fill(m, link):
    m = m.strip()
    return link if not m else (m.replace("{link}", link) if "{link}" in m else m + "\n" + link)

ok(clean_name("Company Registration!") == "company-registration", "words become a name")
ok(clean_name("  --Tax_Course 2027.. ") == "tax-course-2027", "dashes and dots are tidied")
ok(name_ok("kampuni") and not name_ok("k") and not name_ok("config") and not name_ok("-x") and not name_ok("a" * 41), "name rule")
ok(clean_url("example.org/form?x=1") == "https://example.org/form?x=1", "https is added")
ok(clean_url("javascript:alert(1)") == "" and clean_url("ftp://example.org") == "" and clean_url("two words") == "" and clean_url("localhost") == "", "only web links")
ok(fill("Fill this in: {link} Thank you", "https://l.example/a") == "Fill this in: https://l.example/a Thank you", "the link goes where {link} stands")
ok(fill("Hello", "https://l.example/a") == "Hello\nhttps://l.example/a" and fill("", "https://l.example/a") == "https://l.example/a", "a message without the mark still gets the link")

RULES, SRV, UI = rd("links/LinkRules.kt"), rd("links/LinkServer.kt"), rd("links/LinkToolActivity.kt")
PREFS, FB = rd("core/Prefs.kt"), rd("overlay/FloatingBubble.kt")
MAN = (R / "app/src/main/AndroidManifest.xml").read_text(encoding="utf-8")
PHP = (R / "server/links/index.php").read_text(encoding="utf-8")
ok('"^[a-z0-9][a-z0-9-]{1,39}$"' in RULES and "NAME_RULE', '/^[a-z0-9][a-z0-9-]{1,39}$/'" in PHP, "app and server use the same name rule")
for w in RESERVED: ok('"%s"' % w in RULES and "'%s'" % w in PHP, "reserved name " + w)
ok('DEFAULT_BASE = "https://link.svt.ac.tz"' in RULES, "the owner's address is the default")
ok('str("key_link_tool", "")' in PREFS and 'str("link_base", LinkRules.DEFAULT_BASE)' in PREFS and '"link_message"' in PREFS, "settings exist; the code is a secret key")
ok("instanceFollowRedirects = false" in SRV and 'startsWith("https://", true)' in RULES, "https only, no redirects followed")
ok("Log." not in SRV and "linkCode" not in UI.split("drawSetup")[0].replace("prefs.linkCode.isNotEmpty()", ""), "the code is not logged or shown")
ok("secret = true" in UI, "the code box hides what is typed")
ok('menuItem("Link tools", "drawer_link_tools"' in FB and 'iconRow("Link tools"' in FB, "side menu and Chats screen list Link tools")
ok('"link_tools" -> LinkToolActivity.open(c)' in rd("ui/SearchNav.kt") and "screen:link_tools" in rd("ui/SearchIndex.kt"), "search opens it")
ok(rd("ui/HelpTexts.kt").count('"drawer_link_tools"') == 2, "help text and its title")
ok("class LinkToolActivity : LookActivity()" in UI, "it follows the app's look")
door = MAN.split('android:name=".LinkToolActivity"')[1][:600]
ok('android.intent.action.SEND' in door and 'text/plain' in door, "a link shared from another app can be shortened")
ok("This cannot be undone" in UI and "Delete this link?" in UI, "deleting asks first")
ok("hash_equals" in PHP and "strlen($code) < 16" in PHP and "htmlspecialchars" in PHP, "server: constant-time code check, minimum length, escaped pages")
ok((R / "server/links/.gitignore").read_text().split() == ["config.php", "data/"], "the real code and the links never go to GitHub")
G = (R / "app/build.gradle.kts").read_text(encoding="utf-8")
# B14: later versions are fine too; Link tools came with B13 (code 1012)
ok(int(re.search(r"versionCode = (\d+)", G).group(1)) >= 1012, "version B13 / 1012 or newer")
for real in ("Ismail", "+255743", "sinnovate2020"):
    ok(real not in UI and real not in PHP, "no real names in the tool")

if shutil.which("php") and shutil.which("curl"):
    r = subprocess.run(["bash", str(R / "tools/links_server_check.sh")], capture_output=True, text=True, timeout=120)
    ok("ALL PASSED" in r.stdout, "link server check:\n" + r.stdout[-800:] + r.stderr[-300:])
else:
    print("note: php or curl not installed, server check skipped")

if bad:
    print("FAILED:"); [print(" -", b) for b in bad]; sys.exit(1)
print("B13 link tools: all checks passed")

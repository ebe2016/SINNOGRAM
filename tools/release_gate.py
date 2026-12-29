#!/usr/bin/env python3
"""
File: tools/release_gate.py
Purpose: the gate before every version of SINNOGRAM: what was agreed must never disappear again (Ismail, 29 Dec 2026, 20:13).
What it does: runs every tools/test_*.py, the real Kotlin rules (tools/kotlin-checks) and the real link server, then looks for the
              proof of every line of tools/AGREED.txt. It says STOP (exit 1) when a test fails, a proof is missing, a line of
              AGREED.txt was deleted, or the version has no line of its own. It changes nothing in the app.
Run: python3 tools/release_gate.py [--base <git ref with the older AGREED.txt>] [--local]
     --local  a check that needs a program this computer does not have (kotlinc, php) is named and does not stop. Never in a release.
     GroupFeaturesCheck needs org.json: put the path of its jar in ORG_JSON.
     The result is written to tools/AGREED_RESULT.txt (not kept in git).
Created: 2026-12-29
"""
import json, os, pathlib, re, runpy, shutil, subprocess, sys, tempfile
from concurrent.futures import ThreadPoolExecutor

T = pathlib.Path(__file__).resolve().parent
R = T.parent
SRC = R / "app/src/main/java/tz/sinnovate/messenger"
KOTLIN = {"GroupFeaturesCheck": ["groups/GroupFeatures.kt"], "GroupShareFormatCheck": ["groups/GroupShareFormat.kt", "groups/GroupReadParse.kt"],
          "MessageLogCheck": ["messages/MessageLogRules.kt"], "NoteRulesCheck": ["notes/NoteRules.kt"], "ProjectBoardCheck": ["projects/ProjectBoard.kt"]}


# [P001] Run one test and keep the sentences of its checks that passed (the calls of its own function ok)
def trace(path, out):
    said = []
    def look(frame, event, _):
        c = frame.f_code
        if event == "call" and c.co_name == "ok" and c.co_argcount == 2:
            cond, words = (frame.f_locals[n] for n in c.co_varnames[:2])
            if cond: said.append(str(words))
    sys.argv = [path]
    sys.path.insert(0, str(pathlib.Path(path).parent))
    try:
        sys.setprofile(look)
        runpy.run_path(path, run_name="__main__")
    finally:
        sys.setprofile(None)
        pathlib.Path(out).write_text(json.dumps(said))


def run(cmd, **k):
    try:
        r = subprocess.run(cmd, capture_output=True, text=True, timeout=600, cwd=R, **k)
        return r.returncode, r.stdout + r.stderr
    except subprocess.TimeoutExpired:
        return 1, "took longer than 10 minutes"


# [P002] Every test: name -> (passed, its good sentences)
def tests(files):
    def one(f):
        with tempfile.TemporaryDirectory() as d:
            out = pathlib.Path(d) / "said.json"
            code, text = run([sys.executable, str(T / "release_gate.py"), "--trace", str(f), str(out)])
            said = json.loads(out.read_text()) if out.exists() else []
        return f.name, (code == 0, said + re.findall(r"(?m)^(?:PASS|ok)\s+(.*)$", text), text[-1500:])
    # test_link_tool_b13 starts a server on a fixed port, so the server run below waits until all tests are done
    with ThreadPoolExecutor(4) as p: return dict(p.map(one, files))


# [P003] The app's real Kotlin rules. None = this computer cannot run them
def kotlin():
    out, comp = {}, shutil.which("kotlinc")
    for name, src in KOTLIN.items():
        own = (T / "kotlin-checks" / (name + ".kt"))
        lib = os.environ.get("ORG_JSON", "") if name == "GroupFeaturesCheck" else ""
        if not comp or (name == "GroupFeaturesCheck" and not os.path.exists(lib)): out[name] = None; continue
        with tempfile.TemporaryDirectory() as d:
            jar = d + "/x.jar"
            code, text = run([comp, *[str(SRC / s) for s in src], str(own), *(["-cp", lib] if lib else []), "-include-runtime", "-d", jar])
            if code == 0: code, text = run(["java", "-cp", jar + os.pathsep + lib, "tz.sinnovate.messenger." + name + "Kt"])
        # some checks print only their total: when the run passed, every sentence in the file was reached and is true
        body = re.sub(r"(?m)^\s*//.*$|/\*[\s\S]*?\*/", "", own.read_text(encoding="utf-8"))
        out[name] = (code == 0, re.findall(r'"((?:[^"\\\n]|\\.)*)"', body) + re.findall(r"(?m)^(?:PASS|ok)\s+(.*)$", text), text[-1500:])
    return out


def server():
    if not (shutil.which("php") and shutil.which("curl")): return None
    code, text = run(["bash", str(T / "links_server_check.sh")])
    return "ALL PASSED" in text, re.findall(r"(?m)^ok\s+(.*)$", text), text[-1500:]


# [P004] Words that the emulator must see on a screen; that walk itself runs on the pull request (check-pr.yml)
def walk(text):
    text = re.sub(r"(?m)^\s*//.*$", "", text)
    out = {}
    for m in re.finditer(r'shot\("([^"]+)"((?:,\s*"(?:[^"\\]|\\.)*")*)\)', text):
        out.setdefault(m.group(1), set()).update(re.findall(r'"((?:[^"\\]|\\.)*)"', m.group(2)))
    return out


def number(v):
    m = re.fullmatch(r"([A-Z])(\d{2,3})", v)
    return (ord(m.group(1)) - 65) * 999 + int(m.group(2)) if m else -1


def lines(text):
    rows = []
    for l in text.splitlines():
        if l.strip() and l[0] != "#":
            c = l.split("|", 3)
            rows.append(c if len(c) == 4 else [l, "", "", ""])
    return rows


# [P005] The judgment, without running anything, so that tools/test_release_gate.py can try it
def judge(rows, before, version, said, seen, local=False):
    """rows, before: lines of AGREED.txt now and in the base; said: {source: None or (passed, sentences, text)}; seen: walk()"""
    out, stop, count = [], [], dict(proved=0, missing=0, later=0, left=0, replaced=0, unseen=0)
    ids = [r[0].split(" ")[0] for r in rows]
    for d in sorted({i for i in ids if ids.count(i) > 1}): stop.append("the number %s stands twice in AGREED.txt" % d)
    for old in before:
        if old[0].split(" ")[0] not in ids: stop.append("a line was deleted from AGREED.txt: %s %s" % (old[0], old[2]))
    now = number(version)
    if not any(r[1] == version and not r[3].startswith("LEFT") for r in rows): stop.append("version %s has no line of its own in AGREED.txt: write down what was agreed for it" % version)
    was = {r[0].split(" ")[0]: r for r in before}
    for r in rows:
        num, ver, wish, proof = r
        kind = "LEFT" if proof.startswith("LEFT") else "REPLACED" if proof.startswith("REPLACED") else ""
        o = was.get(num.split(" ")[0])
        if kind and o and not o[3].startswith(("LEFT", "REPLACED")): out.append("[!] %s was proved before and is now %s: Ismail must know" % (num, kind))
        if number(ver) < 0 or not wish or not proof: stop.append("not a full line: " + "|".join(r)); count["missing"] += 1; continue
        if kind:
            if len(proof.split()) < 3: stop.append(num + " says " + kind + " without a reason")
            count["left" if kind == "LEFT" else "replaced"] += 1
            out.append("[%s] %s %s: %s" % (" " if kind == "LEFT" else "-", num, wish, proof)); continue
        if number(ver) > now: count["later"] += 1; out.append("[%s] %s %s: comes with %s" % (" ", num, wish, ver)); continue
        miss, blind = [], []
        for p in (x.strip() for x in proof.split(";")):
            where, _, words = p.partition(": ")
            if where.startswith("walk:"):
                have = seen.get(where[5:])
                if have is None or not words or not all(any(w in h for h in have) for w in words.split(", ")): miss.append(p)
                continue
            s = said.get("server" if where == "server" else where, ())
            if s is None: blind.append(p)
            # a test that fails stops the release anyway (below); here only the wish whose own sentence is gone is named
            elif not s or not words or ((words == "*" or where.startswith("kotlin:")) and not s[0]) or not (words == "*" or any(words in x for x in s[1])): miss.append(p)
        if miss or (blind and not local):
            count["missing"] += 1; out.append("[X] %s %s: NO PROOF: %s" % (num, wish, " ; ".join(miss + blind)))
        else:
            count["proved"] += 1; count["unseen"] += bool(blind); out.append("[v] %s %s%s" % (num, wish, "  (not run here: " + " ; ".join(blind) + ")" if blind else ""))
    for name, s in said.items():
        if s is not None and not s[0]: stop.append(name + " failed:\n" + s[2])
        if s is None and not local: stop.append(name + " could not run on this computer")
    if count["missing"]: stop.append("%d agreed wishes without proof" % count["missing"])
    return out, stop, count


def main():
    a = sys.argv[1:]
    base = a[a.index("--base") + 1] if "--base" in a else ""
    version = re.search(r'versionName = "([^"]+)"', (R / "app/build.gradle.kts").read_text()).group(1)
    before, note = [], ""
    if base:
        r = subprocess.run(["git", "show", base + ":tools/AGREED.txt"], capture_output=True, text=True, cwd=R)
        if r.returncode == 0: before = lines(r.stdout)
        else: note = "No older AGREED.txt at %s, so deleted lines were not looked for." % base
    said = tests(sorted(T.glob("test_*.py")))
    said.update({"kotlin:" + k: v for k, v in kotlin().items()})
    said["server"] = server()
    seen = walk((R / "app/src/androidTest/java/tz/sinnovate/messenger/ScreenWalkTest.kt").read_text(encoding="utf-8"))
    out, stop, n = judge(lines((T / "AGREED.txt").read_text(encoding="utf-8")), before, version, said, seen, "--local" in a)
    last = "%s %s: %d proved, %d without proof, %d for a later version, %d left, %d replaced, %d tests" % (
        "STOP, no release of" if stop else "GO:", version, n["proved"], n["missing"], n["later"], n["left"], n["replaced"], len(said))
    if n["unseen"]: last += ". %d of the proved were only partly run here (--local)" % n["unseen"]
    text = "\n".join(out + ([note] if note else []) + ["STOP: " + s for s in stop] + [last]) + "\n"
    (T / "AGREED_RESULT.txt").write_text(text, encoding="utf-8")
    print(text)
    sys.exit(1 if stop else 0)


if __name__ == "__main__":
    if sys.argv[1:2] == ["--trace"]: trace(sys.argv[2], sys.argv[3])
    else: main()

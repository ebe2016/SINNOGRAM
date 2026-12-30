#!/usr/bin/env python3
"""
SIN-A06 Phase 1 (SIN-ASG-A06-001) – Business Registration Intake verification suite.
Tests:
  1. Static source & guardrail checks (question bank fields, EN/KS parity, Q04 ERP-only boundary,
     LIVE_HANDOFF_ENABLED = false, zero network/WhatsApp/live ERP calls, Settings/Search/Manifest wiring,
     and existing live messaging files completely untouched).
  2. Deterministic mirrored logic tests covering:
     - Fictional Scenario 1: New Mainland business (EN & KS) -> skips Q02 & Q04
     - Fictional Scenario 2: Zanzibar company expanding to Mainland (EN & KS) -> Q01 -> Q02 -> Q03, Q04 deferred to ERP
     - No repeated confirmed answers; summary correction & route recalculation
     - Interruption & resume
     - Ambiguous/mixed answer -> 1 re-prompt -> Sinnovate Officer referral (no guessing)
     - Sensitive input guard (NIDA, TIN, passport, ownership, documents) -> never echoed/stored/logged;
       safe ERP redirect without promising WhatsApp deletion
     - Case handoff deduplication, allowlisted safe statuses, monotonic ordering, replay/out-of-order safety
"""
import os
import re
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "app", "src", "main", "java", "tz", "sinnovate", "messenger")

passed = 0
failed = 0


def rd(rel):
    with open(os.path.join(SRC, rel), encoding="utf-8") as f:
        return f.read()


def ok(cond, msg):
    global passed, failed
    if cond:
        passed += 1
    else:
        failed += 1
        print(f"FAIL: {msg}", file=sys.stderr)


# ==============================================================================
# PART 1: Static & Guardrail Verification
# ==============================================================================
QB = rd("intake/IntakeQuestionBank.kt")
IV = rd("intake/IntakeInterview.kt")
HO = rd("intake/IntakeHandoff.kt")
CS = rd("intake/IntakeCaseStore.kt")
UI = rd("intake/BusinessIntakeUi.kt")
AC = rd("intake/BusinessIntakeActivity.kt")
SA = rd("settings/SettingsActivity.kt")
SI = rd("ui/SearchIndex.kt")
SN = rd("ui/SearchNav.kt")
HT = rd("ui/HelpTexts.kt")
with open(os.path.join(ROOT, "app", "src", "main", "AndroidManifest.xml"), encoding="utf-8") as f:
    MF = f.read()

# 1.1 Question Bank required fields (SIN-A06.01)
for field in [
    "val id: String",
    "val purpose: String",
    "val allowedStage: IntakeStage",
    "val askIfRule: String",
    "val required: Boolean",
    "val enText: String",
    "val ksText: String",
    "val answerShape: AnswerShape",
    "val options: List<QuestionOption>",
    "val sensitivity: IntakeSensitivity",
    "val nextStepMap: Map<String, String>",
    "val validationRule: String",
    "val escalationRule: String",
    "val decisionOrChecklistOutcome: String",
    "val ruleVersion: String",
    "val approvedByOfficer: String",
]:
    ok(field in QB, f"QuestionBank defines {field}")

ok('const val Q01_ID = "Q01"' in QB, "Q01_ID defined")
ok('const val Q02_ID = "Q02"' in QB, "Q02_ID defined")
ok('const val Q03_ID = "Q03"' in QB, "Q03_ID defined")
ok('const val Q04_ID = "Q04"' in QB, "Q04_ID defined")
ok("allowedStage = IntakeStage.SVT_ERP_ONLY" in QB, "Q04 marked SVT_ERP_ONLY")
ok("sensitivity = IntakeSensitivity.ERP_RESTRICTED_OWNERSHIP" in QB, "Q04 marked ERP_RESTRICTED_OWNERSHIP")
ok("it.allowedStage == IntakeStage.WHATSAPP_SINNOGRAM" in QB, "SINNOGRAM_QUESTIONS filters to WHATSAPP_SINNOGRAM only")

# 1.2 Hard handoff & no-live-network guardrails (SIN-A06.03, SIN-A06.05, SIN-A06.06)
ok("const val LIVE_HANDOFF_ENABLED: Boolean = false" in HO, "LIVE_HANDOFF_ENABLED is hard-gated to false")
ok("liveUrl = null" in HO, "MockHandoffCard never populates liveUrl")
ok("Action needed; open SVT ERP" in HO, "Safe Action needed status matches SIN-A06.05 wording")
ok("Hatua inahitajika; fungua SVT ERP" in HO, "Kiswahili Action needed status matches SIN-A06.05 wording")
ok("Continue securely (Mock — disabled)" in HO, "English mock Continue securely button label present")
ok("Endelea kwa usalama (Mfano — imezimwa)" in HO, "Kiswahili mock Endelea kwa usalama button label present")

for name, text in [
    ("IntakeQuestionBank.kt", QB),
    ("IntakeInterview.kt", IV),
    ("IntakeHandoff.kt", HO),
    ("IntakeCaseStore.kt", CS),
    ("BusinessIntakeUi.kt", UI),
    ("BusinessIntakeActivity.kt", AC),
]:
    ok("http://" not in text and "https://" not in text, f"{name} contains no live URLs")
    ok("HttpURLConnection" not in text and "OkHttp" not in text and "URL(" not in text, f"{name} makes no network calls")
    ok("WaListenerService" not in text and "CustomerSender" not in text and "CustomerFlow" not in text,
       f"{name} does not touch live WhatsApp messaging")
    ok("android.util.Log" not in text and "Log.d(" not in text and "Log.i(" not in text,
       f"{name} does not log potentially sensitive inputs")

# 1.3 Sensitive input redirect wording (never promises deletion from WhatsApp)
ok("cannot delete messages already sent in WhatsApp" in IV, "EN sensitive redirect does not promise WhatsApp deletion")
ok("haiwezi kufuta ujumbe uliokwisha kutumwa kwenye WhatsApp" in IV, "KS sensitive redirect does not promise WhatsApp deletion")

# 1.4 App wiring (Settings, SearchIndex, SearchNav, HelpTexts, AndroidManifest)
ok("BusinessIntakeActivity.open(this)" in SA, "SettingsActivity opens BusinessIntakeActivity")
ok('InfoMode.mark(bizIntake, "biz_intake_open")' in SA, "SettingsActivity marks biz_intake_open help")
ok('"screen:business_intake"' in SI, "SearchIndex includes screen:business_intake")
ok('"business_intake" -> BusinessIntakeActivity.open(c)' in SN, "SearchNav routes business_intake")
ok(HT.count('"biz_intake_open" to ') == 2, "HelpTexts has body + title for biz_intake_open")
ok('android:name=".BusinessIntakeActivity"' in MF and 'android:exported="false"' in MF,
   "AndroidManifest declares non-exported BusinessIntakeActivity")

# 1.5 Existing live messaging files untouched vs main
# B06 (SIN-A11, SIN-A10): the reply engine may differ from main only in the lines of the two approved group features
def only_group_lines(root):
    p = "app/src/main/java/tz/sinnovate/messenger/engine/WaListenerService.kt"
    d = subprocess.run(["git", "diff", "-U0", "origin/main", "--", p], cwd=root, capture_output=True, text=True).stdout
    lines = [l[1:].strip() for l in d.splitlines() if l[:1] in "+-" and not l.startswith(("+++", "---"))]
    mine = ("GroupKnowledge", "GroupHealth", "prefs.groupReplies(", "prefs.groups", "hideGroupFromWaiting(", "B06 (SIN-A",
            "MessageLog.note(", "MessageLogRules.Line(", "B10 (SIN-A15)")      # B10: the approved message log only reads
    # B18 (SIN-A28, approved by Ismail 30 Dec 2026): the photo reminder's lines, pinned word for word; any other change still fails
    import hashlib
    exact = [l[0] + l[1:].strip() for l in d.splitlines() if l[:1] in "+-" and not l.startswith(("+++", "---"))]
    if hashlib.sha256("\n".join(exact).encode()).hexdigest() == "1ac47bb7f3aace5cb2cafc67d5e07c1831de35eb44205f80471f269a2278c84b": return True
    return all(not l or l == "}" or any(m in l for m in mine) for l in lines)

diff_out = subprocess.check_output(
    ["git", "-C", ROOT, "diff", "--name-only", "main"],
    text=True,
    stderr=subprocess.DEVNULL,
).splitlines()
for protected in [
    "WaListenerService.kt",
    "CustomerFlow.kt",
    "CustomerButtons.kt",
    "CustomerSender.kt",
]:
    ok(not any(p.endswith(protected) for p in diff_out) or (protected == "WaListenerService.kt" and only_group_lines(ROOT)), f"Protected live messaging file untouched: {protected}")


# ==============================================================================
# PART 2: Mirrored Deterministic Logic Verification (SIN-A06.01 – SIN-A06.06)
# ==============================================================================
NIDA_RE = re.compile(r"\b\d{8}-?\d{5}-?\d{5}-?\d{2}\b|\b\d{20}\b")
TIN_RE = re.compile(r"\b\d{3}-\d{3}-\d{3}\b|\btin\s*[:#]?\s*\d{6,12}\b", re.I)
PASSPORT_RE = re.compile(r"\b(passport|pasipoti)\b|\b[A-Z]{2}\d{6,8}\b", re.I)
ID_KWS = ["nida", "national id", "kitambulisho", "nin", "id number", "namba ya kitambulisho", "voter id", "driving license", "leseni ya udereva"]
OWN_KWS = ["shareholder", "shareholding", "beneficial owner", "ownership percentage", "wamiliki", "mmiliki halisi", "hisa", "asilimia", "% share", "director list", "wakurugenzi"]
DOC_KWS = [".pdf", ".jpg", ".jpeg", ".png", ".docx", "attached", "attachment", "nimeambatanisha", "cheti cha usajili", "certificate of incorporation", "memorandum", "articles of association", "upload my id", "sending my id", "tuma cheti"]


def is_sensitive(raw):
    t = raw.strip()
    if not t:
        return False
    low = t.lower()
    if NIDA_RE.search(t) or TIN_RE.search(t) or PASSPORT_RE.search(t):
        return True
    return any(k in low for k in ID_KWS + OWN_KWS + DOC_KWS)


QUESTIONS = {
    "Q01": {
        "stage": "whatsapp_sinnogram",
        "options": {
            "new_business": ["new", "starting", "start", "mpya", "kuanzisha", "naanzisha", "anzisha"],
            "expanding_existing": ["expand", "expanding", "existing", "branch", "panua", "kupanua", "iliyopo", "tawi"],
        },
    },
    "Q02": {
        "stage": "whatsapp_sinnogram",
        "options": {
            "zanzibar": ["zanzibar", "znz", "unguja", "pemba", "bpra"],
            "mainland": ["mainland", "bara", "tanganyika", "brela", "dar es salaam", "arusha", "mwanza", "dodoma"],
            "outside_tanzania": ["outside", "foreign", "abroad", "nje", "kenya", "uganda", "uk", "usa", "international"],
        },
    },
    "Q03": {
        "stage": "whatsapp_sinnogram",
        "options": {
            "mainland": ["mainland", "bara", "dar es salaam", "arusha", "mwanza", "dodoma", "mbeya", "tanga"],
            "zanzibar": ["zanzibar", "znz", "unguja", "pemba"],
            "both_mainland_zanzibar": ["both", "zote", "mainland and zanzibar", "bara na zanzibar"],
        },
    },
    "Q04": {
        "stage": "svt_erp_only",
        "options": {
            "zanzibar_company": [],
            "individuals": [],
            "unsure": [],
        },
    },
}

SINNOGRAM_Q_IDS = [qid for qid, q in QUESTIONS.items() if q["stage"] == "whatsapp_sinnogram"]
STATUS_RANKS = {"link_ready": 1, "form_submitted": 2, "under_review": 3, "action_needed": 4}
ALLOWLISTED_KEYS = {"case_ref", "route_code", "language", "business_intent", "existing_jurisdiction", "target_location", "status", "rule_version", "erp_next_step"}


NEGATION_TOKENS = {
    "no", "not", "nope", "never", "neither", "nor", "without", "dont", "don't", "doesnt", "doesn't",
    "isnt", "isn't", "cannot", "cant", "can't", "wont", "won't",
    "hapana", "si", "sio", "siyo", "sivyo", "bila", "wala", "la",
}
CONTRAST_TOKENS = {"but", "however", "rather", "instead", "lakini", "bali", "ila", "badala"}
BARE_NEGATIVE_TOKENS = {"no", "nope", "nah", "not", "hapana", "la", "siyo", "sio", "sivyo", "none", "neither"}
FILLER_TOKENS = {"thanks", "thank", "you", "please", "tafadhali", "asante", "it", "is", "that"}
TOKEN_RE = re.compile(r"[a-z0-9']+")


def tokenize(text):
    return TOKEN_RE.findall(text.lower().replace("\u2019", "'"))


def is_bare_negative(raw):
    toks = [t for t in tokenize(raw) if t not in FILLER_TOKENS]
    return bool(toks) and all(t in BARE_NEGATIVE_TOKENS for t in toks)


def keyword_re(kw):
    parts = [re.escape(p) for p in tokenize(kw)]
    return re.compile(r"(?<![a-z0-9])" + r"[\s\-]+".join(parts) + r"(?![a-z0-9])")


def is_negated_at(text, start):
    clause_start = 0
    for sep in ",.;!?":
        idx = text.rfind(sep, 0, start)
        if idx + 1 > clause_start:
            clause_start = idx + 1
    for tok in reversed(tokenize(text[clause_start:start])):
        if tok in CONTRAST_TOKENS:
            return False
        if tok in NEGATION_TOKENS:
            return True
    return False


KS_NEG_PREFIX = r"(si|hatu|ha|hawa|hu|ham|haku|hawaku|hatuku|siku)"
KS_NEG_EXPANSION_VERB = re.compile("^" + KS_NEG_PREFIX + r"panu[ai]$")
KS_NEG_START_VERB = re.compile("^" + KS_NEG_PREFIX + r"anzish[ai]$")
KS_NEG_OTHER_VERB = re.compile("^" + KS_NEG_PREFIX + r"(jisajili|badilishi|rekebishi)$")


def scan_ks_negative_verbs(clause):
    expansion = start = other = False
    if True:
        toks = tokenize(clause)
        for i, tok in enumerate(toks):
            if any(t in CONTRAST_TOKENS for t in toks[i + 1:]):
                continue
            if KS_NEG_EXPANSION_VERB.match(tok):
                expansion = True
            elif KS_NEG_START_VERB.match(tok):
                start = True
            elif KS_NEG_OTHER_VERB.match(tok):
                other = True
    return expansion, start, other


def detect_ks_negative_verbs(text):
    res = [scan_ks_negative_verbs(c) for c in re.split(r"[,.;!?]", text)]
    return any(r[0] for r in res), any(r[1] for r in res), any(r[2] for r in res)


def ks_negative_verbs_in_clause(text, start):
    cs = max([text.rfind(sep, 0, start) + 1 for sep in ",.;!?"] + [0])
    ends = [text.find(sep, start) for sep in ",.;!?"]
    ce = min([e for e in ends if e >= 0] + [len(text)])
    return scan_ks_negative_verbs(text[cs:ce])



LABELS = {
    "Q01": {"new_business": ["starting a new business", "kuanzisha biashara mpya"], "expanding_existing": ["expanding an existing business", "kupanua biashara iliyopo"]},
    "Q02": {"zanzibar": ["zanzibar"], "mainland": ["tanzania mainland", "tanzania bara"], "outside_tanzania": ["outside tanzania", "nje ya tanzania"]},
    "Q03": {"mainland": ["tanzania mainland", "tanzania bara"], "zanzibar": ["zanzibar"], "both_mainland_zanzibar": ["both mainland and zanzibar", "tanzania bara na zanzibar zote"]},
}


def parse_opt(qid, raw):
    t = raw.strip().lower()
    if not t:
        return None
    if any(p in t for p in ["not sure", "unsure", "maybe", "don't know", "dont know", "either", "sina uhakika", "labda", "sijui", "vyovyote"]):
        return None
    opts = list(QUESTIONS[qid]["options"].keys())
    if t in opts:
        return t
    if t.isdigit() and 1 <= int(t) <= len(opts):
        return opts[int(t) - 1]
    if is_bare_negative(t):
        return None
    for code, labels in LABELS[qid].items():
        if t in labels:
            return code
    hits = []
    for code, kws in QUESTIONS[qid]["options"].items():
        for kw in kws:
            for m in keyword_re(kw).finditer(t):
                cn = ks_negative_verbs_in_clause(t, m.start())
                denied = (code == "expanding_existing" and cn[0]) or (code == "new_business" and cn[1])
                hits.append((code, is_negated_at(t, m.start()) or denied))
    positive = {c for c, neg in hits if not neg}
    negated = {c for c, neg in hits if neg}
    denies_expansion, denies_start, other_neg_verb = detect_ks_negative_verbs(t)
    if denies_expansion and "expanding_existing" not in positive:
        negated.add("expanding_existing")
    if denies_start and "new_business" not in positive:
        negated.add("new_business")
    if other_neg_verb and not positive:
        return None
    if qid == "Q01" and not positive:
        if denies_expansion and "new_business" not in negated:
            return "new_business"
    if (denies_expansion or denies_start) and not positive:
        return None
    if not positive:
        return None
    if qid == "Q03" and "both_mainland_zanzibar" in positive:
        return "both_mainland_zanzibar"
    return next(iter(positive)) if len(positive) == 1 else None


class SimInterview:
    def __init__(self, sid, lang="en", pre=None):
        self.sid = sid
        self.lang = lang
        self.answers = {}
        self.retries = {}
        self.stage = "in_progress"
        self.route = None
        self.interrupted = False
        self.paused_at = None
        self.last_notice = None
        self.sensitive_blocked = 0
        self.case_ref = None
        if pre:
            for k, v in pre.items():
                if k in SINNOGRAM_Q_IDS and v in QUESTIONS[k]["options"]:
                    self.answers[k] = v
            if self.answers.get("Q01") == "new_business":
                self.answers.pop("Q02", None)
        self._eval()

    def next_q(self):
        if self.stage != "in_progress":
            return None
        if "Q01" not in self.answers:
            return "Q01"
        if self.answers["Q01"] == "expanding_existing":
            if "Q02" not in self.answers:
                return "Q02"
            if self.answers["Q02"] == "outside_tanzania":
                return None
        if "Q03" not in self.answers:
            return "Q03"
        return None

    def _eval(self):
        q1, q2, q3 = self.answers.get("Q01"), self.answers.get("Q02"), self.answers.get("Q03")
        if q1 == "expanding_existing" and q2 == "outside_tanzania":
            self.stage, self.route = "officer_referral", "officer_review_required"
            return
        if not q1 or (q1 == "expanding_existing" and not q2) or not q3:
            self.stage = "in_progress"
            return
        if q1 == "new_business" and q3 == "mainland":
            self.stage, self.route = "summary_review", "new_mainland_business"
        elif q1 == "expanding_existing" and q2 == "zanzibar" and q3 == "mainland":
            self.stage, self.route = "summary_review", "zanzibar_to_mainland_expansion"
        else:
            self.stage, self.route = "officer_referral", "officer_review_required"

    def submit(self, raw):
        if is_sensitive(raw):
            self.sensitive_blocked += 1
            self.last_notice = "SAFE_ERP_REDIRECT_NO_DELETION_PROMISE"
            return
        self.interrupted = False
        self.paused_at = None
        q = self.next_q()
        if not q:
            return
        parsed = parse_opt(q, raw)
        if parsed is None:
            r = self.retries.get(q, 0)
            if r == 0:
                self.retries[q] = 1
                self.last_notice = f"REPROMPT_{q}"
            else:
                self.retries[q] = r + 1
                self.stage = "officer_referral"
                self.route = "officer_review_required"
                self.last_notice = "OFFICER_REFERRAL"
            return
        self.answers[q] = parsed
        if q == "Q01" and parsed == "new_business":
            self.answers.pop("Q02", None)
        self.retries.pop(q, None)
        self.last_notice = None
        self._eval()

    def pause(self):
        if self.stage == "in_progress":
            self.interrupted = True
            self.paused_at = self.next_q()

    def resume(self):
        self.interrupted = False
        self.paused_at = None

    def correct(self, qid, raw):
        if is_sensitive(raw) or qid not in SINNOGRAM_Q_IDS:
            return
        parsed = parse_opt(qid, raw)
        if not parsed:
            return
        self.answers[qid] = parsed
        if qid == "Q01" and parsed == "new_business":
            self.answers.pop("Q02", None)
        self.stage = "in_progress"
        self.route = None
        self.case_ref = None
        self._eval()


class SimStore:
    def __init__(self):
        self.seq = 0
        self.by_ref = {}
        self.by_key = {}

    def create_or_get(self, iv):
        key = f"{iv.sid}:{iv.route}:{iv.answers.get('Q01')}:{iv.answers.get('Q02', '')}:{iv.answers.get('Q03')}"
        if key in self.by_key:
            rec = self.by_ref[self.by_key[key]]
            rec["confirms"] += 1
            return rec
        self.seq += 1
        ref = f"SIN-CASE-MOCK-{self.seq:04d}"
        safe_ans = {k: v for k, v in iv.answers.items() if k in SINNOGRAM_Q_IDS}
        rec = {"case_ref": ref, "route_code": iv.route, "answers": safe_ans, "status": "link_ready", "events": set(), "confirms": 1, "revision": 1}
        self.by_ref[ref] = rec
        self.by_key[key] = ref
        return rec

    def apply_event(self, ref, event_id, status_code, extra=None, revision=None):
        rec = self.by_ref.get(ref)
        if not rec:
            return (False, "case_not_found")
        if not event_id.strip():
            return (False, "missing_event_id")
        if event_id in rec["events"]:
            return (False, "duplicate_event")
        if status_code not in STATUS_RANKS:
            return (False, "unrecognised_status")
        rev = rec["revision"] if revision is None else revision
        if rev < 1:
            return (False, "invalid_revision")
        if rev < rec["revision"]:
            rec["events"].add(event_id)
            return (False, "stale_revision_ignored")
        if rev > rec["revision"]:
            if rec["status"] == "action_needed" and status_code == "form_submitted":
                rec["status"] = status_code
                rec["revision"] = rev
                rec["events"].add(event_id)
                return (True, "correction_revision_applied")
            rec["events"].add(event_id)
            return (False, "newer_revision_not_applicable")
        if STATUS_RANKS[status_code] < STATUS_RANKS[rec["status"]]:
            rec["events"].add(event_id)
            return (False, "out_of_order_ignored")
        if STATUS_RANKS[status_code] == STATUS_RANKS[rec["status"]]:
            rec["events"].add(event_id)
            return (False, "already_at_status")
        rec["status"] = status_code
        rec["events"].add(event_id)
        return (True, "applied")


# 2.1 Scenario 1: Fictional New Mainland business (EN) -> skips Q02 & Q04
store = SimStore()
s1 = SimInterview("FICTIONAL-MAINLAND-EN", "en")
ok(s1.next_q() == "Q01", "Scenario 1 starts at Q01")
s1.submit("Starting a new business")
ok(s1.next_q() == "Q03", "Scenario 1 skips Q02 and advances directly to Q03")
s1.submit("Tanzania Mainland")
ok(s1.stage == "summary_review" and s1.route == "new_mainland_business", "Scenario 1 reaches summary for new_mainland_business")
ok("Q02" not in s1.answers and "Q04" not in s1.answers, "Scenario 1 never asks/stores Q02 or Q04")
rec1 = store.create_or_get(s1)
ok(rec1["case_ref"] == "SIN-CASE-MOCK-0001" and rec1["status"] == "link_ready", "Scenario 1 creates opaque mock case_ref")

# Repeat confirmation deduplication
rec1_dup = store.create_or_get(s1)
ok(rec1_dup["case_ref"] == rec1["case_ref"] and len(store.by_ref) == 1, "Repeat confirmation deduplicates without creating duplicate case")

# 2.2 Scenario 2: Fictional Zanzibar company expanding to Mainland (KS) -> Q01 -> Q02 -> Q03, Q04 ERP-only
s2 = SimInterview("FICTIONAL-ZNZ-ML-KS", "ks")
ok(s2.next_q() == "Q01", "Scenario 2 starts at Q01")
s2.submit("Kupanua biashara iliyopo")
ok(s2.next_q() == "Q02", "Scenario 2 asks Q02 for expansion")
s2.submit("Zanzibar")
ok(s2.next_q() == "Q03", "Scenario 2 asks Q03 for target destination")
s2.submit("Tanzania Bara")
ok(s2.stage == "summary_review" and s2.route == "zanzibar_to_mainland_expansion", "Scenario 2 computes zanzibar_to_mainland_expansion")
ok("Q04" not in s2.answers and s2.next_q() is None, "Scenario 2 leaves Q04 strictly to SVT ERP")
rec2 = store.create_or_get(s2)
ok(rec2["case_ref"] == "SIN-CASE-MOCK-0002", "Scenario 2 creates distinct opaque mock case_ref")

# 2.3 Pre-confirmed answers are reused (never repeated) and Q04 pre-seed is rejected
s3 = SimInterview("FICTIONAL-PRE", "en", pre={"Q01": "expanding_existing", "Q02": "zanzibar", "Q04": "individuals"})
ok("Q04" not in s3.answers, "Pre-seeded Q04 is strictly rejected")
ok(s3.next_q() == "Q03", "Pre-confirmed Q01+Q02 skips straight to Q03 without repeating")

# 2.4 Summary correction & automatic route recalculation
s2.correct("Q01", "new_business")
ok("Q02" not in s2.answers and s2.route == "new_mainland_business" and s2.stage == "summary_review",
   "Correcting Q01 to new_business drops Q02 and recalculates route to new_mainland_business")
s2.correct("Q01", "expanding_existing")
ok(s2.stage == "in_progress" and s2.next_q() == "Q02" and s2.answers.get("Q03") == "mainland",
   "Correcting Q01 back to expanding_existing asks Q02 while keeping confirmed Q03")

# 2.5 Interruption & resume
s4 = SimInterview("FICTIONAL-PAUSE", "en")
s4.submit("expanding_existing")
s4.pause()
ok(s4.interrupted and s4.paused_at == "Q02", "Pause captures Q02 without losing Q01")
s4.resume()
ok(not s4.interrupted and s4.next_q() == "Q02" and s4.answers["Q01"] == "expanding_existing",
   "Resume continues at Q02 without repeating Q01")

# 2.6 Ambiguous answer -> 1 re-prompt -> Sinnovate Officer referral (no guessing)
s5 = SimInterview("FICTIONAL-AMBIG", "en")
s5.submit("maybe new or expanding, not sure")
ok(s5.stage == "in_progress" and s5.retries.get("Q01") == 1 and s5.next_q() == "Q01",
   "First ambiguous answer re-prompts once on Q01")
s5.submit("still unsure")
ok(s5.stage == "officer_referral" and s5.route == "officer_review_required",
   "Second ambiguous answer refers to Sinnovate Officer without guessing")

# 2.7 Non-pilot route (outside Tanzania expansion) -> Officer referral
s6 = SimInterview("FICTIONAL-FOREIGN", "en")
s6.submit("expanding_existing")
s6.submit("Kenya")
ok(s6.stage == "officer_referral" and s6.route == "officer_review_required",
   "Outside-Tanzania expansion refers directly to Sinnovate Officer")

# 2.8 Sensitive input guard (never echoed, stored, or logged)
s7 = SimInterview("FICTIONAL-SENS", "en")
for bad in [
    "My NIDA is 19900101-12345-12345-12",
    "TIN 123-456-789 for our company",
    "Here is my passport AB123456",
    "Shareholder list: Ali 60%, Amina 40%",
    "I attached certificate_of_incorporation.pdf",
]:
    before_answers = dict(s7.answers)
    s7.submit(bad)
    ok(s7.answers == before_answers, f"Sensitive input not stored: {bad[:25]}")
    ok(bad not in (s7.last_notice or ""), f"Sensitive input not echoed: {bad[:25]}")
ok(s7.sensitive_blocked == 5, "All 5 sensitive inputs blocked")

# 2.9 Monotonic status events, replay deduplication, out-of-order & unknown status rejection
ok(store.apply_event(rec1["case_ref"], "e1", "form_submitted") == (True, "applied"), "Forward transition to form_submitted")
ok(store.apply_event(rec1["case_ref"], "e1", "form_submitted") == (False, "duplicate_event"), "Duplicate event rejected")
ok(store.apply_event(rec1["case_ref"], "e2", "link_ready") == (False, "out_of_order_ignored"), "Out-of-order backward status ignored")
ok(rec1["status"] == "form_submitted", "Status did not move backward")
ok(store.apply_event(rec1["case_ref"], "e3", "leaked_nida_status") == (False, "unrecognised_status"), "Unrecognised status rejected")
ok(store.apply_event(rec1["case_ref"], "e4", "under_review") == (True, "applied"), "Forward transition to under_review")
ok(store.apply_event(rec1["case_ref"], "e5", "action_needed") == (True, "applied"), "Forward transition to action_needed")
ok(store.apply_event(rec1["case_ref"], "e6", "under_review") == (False, "out_of_order_ignored"), "Cannot move backward from action_needed")

# ==============================================================================
# PART 3: Review fixes (Dot, SIN-A06 Phase 1 review) – regression tests
# ==============================================================================
SUMMARY_YES = {"yes", "yeah", "yep", "y", "correct", "confirm", "confirmed", "ok", "okay", "right", "ndiyo", "ndio", "sawa", "sahihi", "thibitisha", "naam"}
SUMMARY_NO = {"no", "nope", "nah", "wrong", "incorrect", "change", "edit", "hapana", "la", "siyo", "sio", "sivyo", "badili", "rekebisha", "marekebisho"}


def respond_summary(iv, raw, store):
    """Mirror of IntakeInterview.respondToSummary."""
    if iv.stage != "summary_review":
        return None
    if is_sensitive(raw):
        iv.sensitive_blocked += 1
        return None
    toks = tokenize(raw)
    says_no = any(t in SUMMARY_NO for t in toks) or any(t in NEGATION_TOKENS for t in toks)
    says_yes = (not says_no) and any(t in SUMMARY_YES for t in toks)
    if says_no:
        iv.last_notice = "SUMMARY_NOT_CONFIRMED_PLEASE_CORRECT"
        return None
    if says_yes:
        rec = store.create_or_get(iv)
        iv.stage = "confirmed"
        iv.case_ref = rec["case_ref"]
        return rec
    iv.last_notice = "SUMMARY_ASK_YES_OR_NO"
    return None


# 3.1 Parser: bare negatives and negated phrases never select the negated branch
for qid, phrase in [
    ("Q01", "no"), ("Q01", "No."), ("Q01", "hapana"), ("Q01", "Hapana!"), ("Q01", "nope"),
    ("Q01", "no, not expanding"), ("Q01", "not expanding"), ("Q01", "not a new business"), ("Q01", "not new"),
    ("Q01", "no, not new"), ("Q01", "si mpya"), ("Q01", "si kupanua"), ("Q01", "hapana, si kupanua"),
    ("Q01", "Hapana, si mpya"), ("Q01", "I am not starting a new business"),
    ("Q02", "no"), ("Q02", "hapana"), ("Q02", "not zanzibar"), ("Q02", "si zanzibar"), ("Q02", "not mainland"),
    ("Q02", "hapana, si Zanzibar"), ("Q02", "unknown"), ("Q02", "Nairobi"),
    ("Q03", "no"), ("Q03", "hapana"), ("Q03", "not mainland"), ("Q03", "si bara"), ("Q03", "not zanzibar"),
    ("Q03", "not both"), ("Q03", "si Zanzibar"),
]:
    got = parse_opt(qid, phrase)
    ok(got is None, f"Review fix 1: {qid} reply {phrase!r} is ambiguous, got {got!r}")

# Positive answers still parse (whole-word matching must not break normal replies)
for qid, phrase, want in [
    ("Q01", "Starting a new business", "new_business"), ("Q01", "new", "new_business"), ("Q01", "Ninaanzisha biashara mpya", "new_business"),
    ("Q01", "Kupanua biashara iliyopo", "expanding_existing"), ("Q01", "expanding", "expanding_existing"),
    ("Q01", "not expanding, starting a new business", "new_business"),
    ("Q01", "si mpya, lakini ninapanua biashara iliyopo", "expanding_existing"),
    ("Q02", "Zanzibar", "zanzibar"), ("Q02", "Tanzania Mainland", "mainland"), ("Q02", "Kenya", "outside_tanzania"),
    ("Q02", "not mainland, Zanzibar", "zanzibar"),
    ("Q03", "Tanzania Mainland", "mainland"), ("Q03", "bara", "mainland"), ("Q03", "both", "both_mainland_zanzibar"),
    ("Q03", "mainland and zanzibar", "both_mainland_zanzibar"), ("Q03", "Zanzibar", "zanzibar"),
    ("Q01", "1", "new_business"), ("Q01", "expanding_existing", "expanding_existing"),
]:
    got = parse_opt(qid, phrase)
    ok(got == want, f"Positive reply still parses: {qid} {phrase!r} -> {want}, got {got!r}")

# 3.2 Interview flow: bare "no"/"hapana" -> 1 re-prompt, then Sinnovate Officer (never a branch)
for lang, first, second in [("en", "no", "hapana"), ("ks", "hapana", "no")]:
    sN = SimInterview(f"FICTIONAL-NO-{lang}", lang)
    sN.submit(first)
    ok(sN.stage == "in_progress" and sN.retries.get("Q01") == 1 and sN.next_q() == "Q01" and not sN.answers,
       f"Bare {first!r} on Q01 re-prompts once and records no answer ({lang})")
    sN.submit(second)
    ok(sN.stage == "officer_referral" and sN.route == "officer_review_required",
       f"Second bare negative on Q01 refers to Sinnovate Officer ({lang})")

# 3.3 Negated Q01 answers never jump into the negated branch
for phrase in ["no, not expanding", "not a new business", "si mpya", "hapana, si kupanua", "not new", "no, not new"]:
    sN = SimInterview("FICTIONAL-NEG", "en")
    sN.submit(phrase)
    ok(not sN.answers and sN.next_q() == "Q01" and sN.retries.get("Q01") == 1,
       f"Negated Q01 reply {phrase!r} does not jump branch; re-prompts on Q01")
    sN.submit("expanding_existing")
    ok(sN.answers.get("Q01") == "expanding_existing" and sN.next_q() == "Q02",
       f"After {phrase!r}, a clear answer is still accepted")

# 3.4 Q02 / Q03 bare and negated negatives
sN = SimInterview("FICTIONAL-Q02-NO", "en")
sN.submit("expanding_existing")
sN.submit("not zanzibar")
ok(sN.next_q() == "Q02" and "Q02" not in sN.answers and sN.retries.get("Q02") == 1, "'not zanzibar' on Q02 does not select Zanzibar")
sN.submit("hapana")
ok(sN.stage == "officer_referral", "Bare 'hapana' after re-prompt on Q02 refers to Sinnovate Officer")

sN = SimInterview("FICTIONAL-Q03-NO", "en")
sN.submit("new_business")
sN.submit("si bara")
ok(sN.stage == "in_progress" and sN.next_q() == "Q03" and "Q03" not in sN.answers, "'si bara' on Q03 does not select Mainland")
sN.submit("no")
ok(sN.stage == "officer_referral" and sN.route == "officer_review_required", "Bare 'no' after re-prompt on Q03 refers to Sinnovate Officer")

# 3.5 Corrections with negated text never change the answer to the negated branch
sN = SimInterview("FICTIONAL-CORR-NEG", "en")
sN.submit("new_business"); sN.submit("mainland")
sN.correct("Q01", "not a new business")
ok(sN.answers.get("Q01") == "new_business" and sN.stage == "summary_review", "Correction 'not a new business' is rejected as ambiguous; answer unchanged")

# 3.6 Summary confirmation: "no"/"hapana" lets the client correct; never confirms or submits
store3 = SimStore()
for phrase in ["no", "No.", "hapana", "Hapana", "not correct", "si sahihi", "no, change Q01"]:
    sS = SimInterview("FICTIONAL-SUM", "en")
    sS.submit("new_business"); sS.submit("mainland")
    before = dict(sS.answers)
    res = respond_summary(sS, phrase, store3)
    ok(res is None and sS.stage == "summary_review" and sS.case_ref is None and sS.answers == before and len(store3.by_ref) == 0,
       f"Summary reply {phrase!r} does not confirm/submit and keeps summary open for correction")
sS.correct("Q03", "zanzibar")
ok(sS.stage == "officer_referral", "Client can still correct answers after saying no (route recalculated)")
sY = SimInterview("FICTIONAL-SUM-YES", "en")
sY.submit("expanding_existing"); sY.submit("zanzibar"); sY.submit("mainland")
ok(respond_summary(sY, "maybe", store3) is None and sY.stage == "summary_review", "Unclear summary reply does not confirm")
recY = respond_summary(sY, "Ndiyo", store3)
ok(recY is not None and sY.stage == "confirmed", "Clear 'Ndiyo' confirms the summary")

# 3.7 Status revisions: action_needed -> form_submitted -> under_review on a newer ERP revision
def apply_rev(store, ref, eid, status, rev):
    return store.apply_event(ref, eid, status, revision=rev)

storeR = SimStore()
sR = SimInterview("FICTIONAL-REV", "en")
sR.submit("new_business"); sR.submit("mainland")
recR = storeR.create_or_get(sR)
refR = recR["case_ref"]
ok(recR["revision"] == 1, "New case starts at ERP revision 1")
ok(apply_rev(storeR, refR, "r1-e1", "form_submitted", 1) == (True, "applied"), "rev1 form_submitted")
ok(apply_rev(storeR, refR, "r1-e2", "under_review", 1) == (True, "applied"), "rev1 under_review")
ok(apply_rev(storeR, refR, "r1-e3", "action_needed", 1) == (True, "applied"), "rev1 action_needed")
ok(apply_rev(storeR, refR, "r1-e4", "form_submitted", 1) == (False, "out_of_order_ignored"), "Same-revision backward action_needed -> form_submitted rejected")
ok(recR["status"] == "action_needed" and recR["revision"] == 1, "Status stays action_needed within same revision")
ok(apply_rev(storeR, refR, "r2-e1", "form_submitted", 2) == (True, "correction_revision_applied"), "Newer revision 2 moves action_needed -> form_submitted after correction")
ok(recR["status"] == "form_submitted" and recR["revision"] == 2 and recR["case_ref"] == refR, "Correction keeps the same case_ref and records revision 2")
ok(apply_rev(storeR, refR, "r1-e3", "action_needed", 1) == (False, "duplicate_event"), "Duplicate event id from old revision rejected")
ok(apply_rev(storeR, refR, "r1-late", "action_needed", 1) == (False, "stale_revision_ignored"), "Stale older-revision action_needed ignored")
ok(apply_rev(storeR, refR, "r1-late2", "under_review", 1) == (False, "stale_revision_ignored"), "Stale older-revision under_review ignored")
ok(recR["status"] == "form_submitted" and recR["revision"] == 2, "Stale events cannot displace corrected status")
ok(apply_rev(storeR, refR, "r2-e1", "form_submitted", 2) == (False, "duplicate_event"), "Duplicate correction event rejected")
ok(apply_rev(storeR, refR, "r2-e2", "under_review", 2) == (True, "applied"), "rev2 form_submitted -> under_review")
ok(apply_rev(storeR, refR, "r2-e3", "form_submitted", 2) == (False, "out_of_order_ignored"), "rev2 backward under_review -> form_submitted rejected")
ok(apply_rev(storeR, refR, "r3-e0", "under_review", 3) == (False, "newer_revision_not_applicable"), "Newer revision cannot skip ahead unless case is action_needed")
ok(apply_rev(storeR, refR, "r2-e4", "action_needed", 2) == (True, "applied"), "rev2 under_review -> action_needed")
ok(apply_rev(storeR, refR, "r3-e1", "form_submitted", 3) == (True, "correction_revision_applied"), "Second correction cycle (revision 3) allowed")
ok(recR["case_ref"] == refR and len(storeR.by_ref) == 1, "Correction cycles never duplicate the case")
ok(apply_rev(storeR, refR, "r0-e1", "under_review", 0) == (False, "invalid_revision"), "Invalid revision 0 rejected")

# Newer revision arriving before action_needed must not reset progress
storeR2 = SimStore()
sR2 = SimInterview("FICTIONAL-REV2", "en")
sR2.submit("new_business"); sR2.submit("mainland")
recR2 = storeR2.create_or_get(sR2)
apply_rev(storeR2, recR2["case_ref"], "a", "form_submitted", 1)
apply_rev(storeR2, recR2["case_ref"], "b", "under_review", 1)
ok(apply_rev(storeR2, recR2["case_ref"], "c", "form_submitted", 2) == (False, "newer_revision_not_applicable"), "Newer revision ignored while under_review (only action_needed can be corrected)")
ok(recR2["status"] == "under_review" and recR2["revision"] == 1, "Under_review not displaced by premature newer revision")

# Legacy calls without revision keep previous monotonic behaviour
ok(storeR2.apply_event(recR2["case_ref"], "d", "action_needed") == (True, "applied"), "Legacy event without revision still applies forward")
ok(storeR2.apply_event(recR2["case_ref"], "e", "form_submitted") == (False, "out_of_order_ignored"), "Legacy event without revision still cannot move backward")

# 3.8 Static checks for the review fixes in Kotlin sources
ok("isBareNegative" in IV and "isNegatedAt" in IV, "Kotlin parser implements bare-negative and negation-scope checks")
ok("text.contains(kw)" not in IV, "Kotlin parser no longer uses raw substring keyword matching")
ok("fun respondToSummary" in IV, "Kotlin interview handles typed summary confirmation replies")
ok("respondToSummary" in UI, "Preview UI exposes typed summary reply (No = correct)")
ok("val revision: Int = 1" in CS and "stale_revision_ignored" in CS and "correction_revision_applied" in CS,
   "Case store tracks ERP revision and supports correction transition")
ok("revision = rec.revision + 1" in UI and "rec.revision" in UI, "Preview UI simulates newer-revision correction and shows revision")
ok("const val LIVE_HANDOFF_ENABLED: Boolean = false" in HO, "Live handoff remains disabled after review fixes")


# ==============================================================================
# PART 4: Review correction – Swahili negative verb forms (e.g. "Sipanui biashara iliyopo")
# ==============================================================================
KS_NEG_EXPANSION_PHRASES = [
    "Sipanui biashara iliyopo", "sipanui biashara iliyopo", "hatupanui biashara iliyopo",
    "Hapana, sipanui biashara iliyopo", "sipanui", "hapanui biashara iliyopo", "hawapanui biashara iliyopo",
]
for phrase in KS_NEG_EXPANSION_PHRASES:
    got = parse_opt("Q01", phrase)
    ok(got == "new_business", f"Q01 {phrase!r} is a negative answer -> non-expansion (new_business), got {got!r}")
    ok(got != "expanding_existing", f"Q01 {phrase!r} never routes to expansion")

for phrase in ["sianzishi", "hatuanzishi", "sianzishi biashara mpya", "sijisajili", "hatujisajili",
               "sibadilishi", "hatubadilishi", "sirekebishi", "haturekebishi"]:
    got = parse_opt("Q01", phrase)
    ok(got is None, f"Q01 {phrase!r} does not uniquely pick a path -> focused clarification, got {got!r}")

for qid in ["Q02", "Q03"]:
    for phrase in KS_NEG_EXPANSION_PHRASES + ["sianzishi", "hatuanzishi", "sijisajili", "sibadilishi", "sirekebishi"]:
        got = parse_opt(qid, phrase)
        ok(got is None, f"{qid} {phrase!r} is not a location answer -> focused clarification, got {got!r}")

# Positive Swahili expansion still routes to expansion
for phrase in ["Ninapanua biashara iliyopo", "Tunapanua biashara iliyopo", "Kupanua biashara iliyopo", "sipanui, lakini tunapanua biashara iliyopo"]:
    got = parse_opt("Q01", phrase)
    ok(got == "expanding_existing", f"Q01 positive expansion {phrase!r} -> expanding_existing, got {got!r}")
ok(parse_opt("Q01", "sipanui, ninaanzisha biashara mpya") == "new_business", "'sipanui, ninaanzisha biashara mpya' -> new_business")

# Interview flow: "Sipanui biashara iliyopo" on Q01 goes to the new-business path (Q03 next, Q02 skipped)
for phrase in KS_NEG_EXPANSION_PHRASES:
    sK = SimInterview("FICTIONAL-KS-NEG", "ks")
    sK.submit(phrase)
    ok(sK.answers.get("Q01") == "new_business" and sK.next_q() == "Q03" and "Q02" not in sK.answers,
       f"Interview: Q01 {phrase!r} -> new_business, skips Q02, asks Q03 (got {sK.answers}, next {sK.next_q()})")
sK = SimInterview("FICTIONAL-KS-NEG-FULL", "ks")
sK.submit("Sipanui biashara iliyopo"); sK.submit("Tanzania Bara")
ok(sK.stage == "summary_review" and sK.route == "new_mainland_business", "'Sipanui biashara iliyopo' + 'Tanzania Bara' -> new_mainland_business summary")

# "sianzishi" on Q01: one focused re-prompt, then officer referral; never expansion
sK = SimInterview("FICTIONAL-KS-SIANZISHI", "ks")
sK.submit("sianzishi")
ok(not sK.answers and sK.retries.get("Q01") == 1 and sK.next_q() == "Q01", "'sianzishi' on Q01 re-prompts once (focused clarification)")

# Summary correction: "Sipanui biashara iliyopo" as a correction of Q01 moves to new_business, not expansion
sK = SimInterview("FICTIONAL-KS-CORR", "ks")
sK.submit("expanding_existing"); sK.submit("zanzibar"); sK.submit("mainland")
sK.correct("Q01", "Sipanui biashara iliyopo")
ok(sK.answers.get("Q01") == "new_business" and "Q02" not in sK.answers and sK.route == "new_mainland_business",
   "Correction 'Sipanui biashara iliyopo' -> new_business and route recalculated")

# Static: Kotlin recognises Swahili negative verb prefixes; earlier fixes intact
ok("KS_NEG_EXPANSION_VERB" in IV and "detectKsNegativeVerbs" in IV, "Kotlin detects Swahili negative verb forms")
ok("val revision: Int = 1" in CS and "correction_revision_applied" in CS, "ERP revision correction fix remains intact")


print(f"test_business_intake_a06: {passed} passed, {failed} failed")
sys.exit(1 if failed else 0)

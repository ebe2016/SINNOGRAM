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
    ok(not any(p.endswith(protected) for p in diff_out), f"Protected live messaging file untouched: {protected}")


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
    matched = [code for code, kws in QUESTIONS[qid]["options"].items() if any(kw in t for kw in kws)]
    if qid == "Q03" and "both_mainland_zanzibar" in matched:
        return "both_mainland_zanzibar"
    return matched[0] if len(matched) == 1 else None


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
        rec = {"case_ref": ref, "route_code": iv.route, "answers": safe_ans, "status": "link_ready", "events": set(), "confirms": 1}
        self.by_ref[ref] = rec
        self.by_key[key] = ref
        return rec

    def apply_event(self, ref, event_id, status_code, extra=None):
        rec = self.by_ref.get(ref)
        if not rec:
            return (False, "case_not_found")
        if event_id in rec["events"]:
            return (False, "duplicate_event")
        if status_code not in STATUS_RANKS:
            return (False, "unrecognised_status")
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

print(f"test_business_intake_a06: {passed} passed, {failed} failed")
sys.exit(1 if failed else 0)

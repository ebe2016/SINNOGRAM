#!/usr/bin/env python3
"""
File: tools/test_studio_voice_reply.py
Purpose: Owner requests of 23 Dec 2026 – voice language (Swahili / English / Automatic),
         Smart Reply Studio < > tone stepping, and Reply staying on the open WhatsApp chat.
What it does: Mirrors VoiceLang.clean / labels and the tone wrap-around, and checks the wiring
              in VoiceLang.kt, IdeaInputActivity, FeatureRequestActivity, FloatingBubble,
              ClipPeek, Prefs and HelpTexts. No Android and no phone.
Run: python3 tools/test_studio_voice_reply.py
Created: 2026-12-23
"""
import os, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "app/src/main/java/tz/sinnovate/messenger")
def rd(p): return open(os.path.join(SRC, p), encoding="utf-8").read()
VL = rd("overlay/VoiceLang.kt")
IA = rd("overlay/IdeaInputActivity.kt")
FA = rd("account/FeatureRequestActivity.kt")
FB = rd("overlay/FloatingBubble.kt")
CP = rd("engine/ClipPeek.kt")
PR = rd("core/Prefs.kt")
HT = rd("ui/HelpTexts.kt")
fails = []
def ok(c, m):
    if not c: fails.append(m)

# ---- VoiceLang mirrors ----
SW, EN, AUTO = "sw", "en", "auto"
def clean(v):
    return v if v in (SW, EN, AUTO) else AUTO
def label(v):
    return {"sw": "Swahili", "en": "English"}.get(clean(v), "Automatic")
ok(clean(None) == AUTO and clean("") == AUTO and clean("fr") == AUTO, "unknown choice becomes Automatic")
ok(clean("sw") == SW and clean("en") == EN and clean("auto") == AUTO, "the three choices kept")
ok(label("sw") == "Swahili" and label("en") == "English" and label("auto") == "Automatic", "labels")

# wrap-around through the Studio tone list (Recommended … Short answer)
TONES = ["Recommended", "Polite", "Professional", "Serious", "Casual", "Short answer"]
def step(i, d, n=len(TONES)):
    return ((i + d) % n + n) % n
ok(step(0, -1) == 5, "< from Recommended wraps to Short answer")
ok(step(5, 1) == 0, "> from Short answer wraps to Recommended")
ok(step(2, -1) == 1 and step(2, 1) == 3, "< and > move one step")
ok(step(0, 1) == 1 and step(1, -1) == 0, "back and forth returns to the same option")

# ---- A: language wiring ----
ok("const val SW" in VL and "const val EN" in VL and "const val AUTO" in VL, "three choices in VoiceLang")
ok('SW_TAG = "sw-TZ"' in VL and 'EN_TAG = "en-US"' in VL, "Swahili Tanzania and English US tags")
ok("EXTRA_LANGUAGE" in VL and "EXTRA_ENABLE_LANGUAGE_DETECTION" in VL, "language extras and Automatic detection")
ok("EXTRA_ENABLE_LANGUAGE_SWITCH" in VL, "Automatic can switch language")
ok("fun intent(" in VL and "ACTION_RECOGNIZE_SPEECH" in VL, "speech intent builder")
ok("VoiceLang.intent(Prefs(this).voiceInputLang" in IA, "Studio microphone uses the saved language")
ok("VoiceLang.intent(Prefs(this).voiceInputLang" in FA, "Suggest a feature Speak uses the same language")
ok('str("voice_input_lang", VoiceLang.AUTO)' in PR and "var voiceInputLang" in PR, "choice remembered in Prefs, default Automatic")
ok("Voice: ${VoiceLang.label(lang)}" in FB, "current choice shown near the Studio microphone")
ok("Voice input language" in FB and "prefs.voiceInputLang = keys[i]" in FB, "Studio language picker saves the choice")
ok("Voice language:" in FA and "pickVoiceLang" in FA, "Speak to text shows the choice")
ok(HT.count('"voice_input_lang" to') == 2, "help text and title")

# ---- B: < > through the Recommended dropdown ----
st = FB.split("private fun smartReplyStudio(", 1)[1].split("private fun runScreenReply(", 1)[0]
ok('text = "<"' in st and 'text = ">"' in st, "visible < and > controls")
ok("prevTone.setOnClickListener { stepTone(-1) }" in st, "< steps back")
ok("nextTone.setOnClickListener { stepTone(1) }" in st, "> steps forward")
ok("picker.setSelection(next)" in st, "arrows change the Recommended dropdown")
ok("STUDIO_TONES" in st, "dropdown still holds the Studio tones")
ok("showCachedTone" in st, "stepping back can show the option already generated")

# ---- C: Reply stays on the open chat ----
ok("readOpenChat() != null) return done(\"\")" in CP, "clipboard peek skipped while the chat is open")
w = FB.split("private fun withOpenChat(", 1)[1].split("private fun bringBackChat(", 1)[0]
ok("whatsAppInFront()" in w and "retryOpenChatThen" in w, "Reply retries the open chat before leaving WhatsApp")
ok("fun retryOpenChatThen" in FB, "retry helper present")
ok("FloatButtons.A_REPLY -> withOpenChat { screenReply(courseOnly = false, sendOverride = press, notify = true) }" in FB, "floating Reply still uses the same path")

if fails:
    print("FAIL:", *fails, sep="\n  "); sys.exit(1)
print("test_studio_voice_reply: all checks passed")

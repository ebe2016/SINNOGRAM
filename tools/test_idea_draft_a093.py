#!/usr/bin/env python3
"""
File: tools/test_idea_draft_a093.py
Purpose: SIN-A05 (A093) – checks that Smart Reply Studio drafts from the owner's tip / rough idea and offers
         voice, scan, handwriting and picture input, without a phone.
What it does: Checks the tip box is at the top of the Reply tab (before the tone list and the draft), that the
              tip is sent to the AI as WHAT to say (no longer "style only"), facts still only from the knowledge,
              a tip turns polish mode into a fresh reply, a tip works with no visible customer message, ✨ Draft and
              keyboard Done draft from the tip, the 4 input buttons open IdeaInputActivity (voice, camera scan,
              finger pad, picture) and fill the tip, the activity is in the manifest (see-through theme), pictures
              are read by the AI and the camera file is deleted, version A093 and release notes.
Run: python3 tools/test_idea_draft_a093.py
Created: 2026-12-21 (A093)
"""
import os, re, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "app/src/main/java/tz/sinnovate/messenger")
def rd(p): return open(os.path.join(SRC, p), encoding="utf-8").read()
FB = rd("overlay/FloatingBubble.kt"); IA = rd("overlay/IdeaInputActivity.kt"); RA = rd("engine/ReplyAssist.kt")
FR = rd("account/FeatureRequestActivity.kt")
MAN = open(os.path.join(ROOT, "app/src/main/AndroidManifest.xml"), encoding="utf-8").read()
GR = open(os.path.join(ROOT, "app/build.gradle.kts"), encoding="utf-8").read()
RN = open(os.path.join(ROOT, "RELEASE_NOTES.md"), encoding="utf-8").read()
fails = []
def ok(c, m):
    if not c: fails.append(m)

studio = FB.split("private fun smartReplyStudio(")[1]
i_tip = studio.find("Tip / idea for the AI"); i_pick = studio.find("val picker = android.widget.Spinner(ctx)"); i_draft = studio.find("val draft = EditText(ctx)")
ok(0 < i_tip < i_pick < i_draft, "tip box at the top, before the tone list and the draft")
ok("style only, never new facts" not in studio, "tip is no longer style only")
ok("ReplyAssist.ideaDirective(custom)" in studio, "tip sent as the owner's idea")
ok("OWNER'S IDEA FOR THIS REPLY" in RA and "only from the" in RA and "officer will" in RA and "Do not mention the owner" in RA, "idea directive: content, facts only from knowledge")
ok("if (sel != null && custom.isEmpty()) {" in studio, "a tip turns polish into a fresh reply")
ok("if (hist.isEmpty() && custom.isNotEmpty())" in studio, "tip works with no visible customer message")
ok('fromIdea.setOnClickListener' in studio and "IME_ACTION_DONE" in studio, "Draft button and keyboard Done")
for m in ("MODE_VOICE", "MODE_SCAN", "MODE_PAD", "MODE_PICTURE"):
    ok("IdeaInput." + m in studio and "const val " + m in IA, "input " + m)
ok("IdeaInput.start(ctx, b.tag as String)" in studio and "instruction.setText(" in studio and "hideStudioAndOverlay()" in studio and "restoreStudioAndOverlay()" in studio, "inputs fill the tip; studio hidden meanwhile")
ok(("RecognizerIntent.ACTION_RECOGNIZE_SPEECH" in IA or "VoiceLang.intent" in IA) and "MediaStore.ACTION_IMAGE_CAPTURE" in IA and "ACTION_GET_CONTENT" in IA and "FeatureRequestActivity.InkPad(this)" in IA, "voice, camera, picture, pad")
ok("cameraFile().delete()" in IA and "NO_TEXT" in IA, "picture read by AI, file deleted")
ok("class InkPad(ctx: Context) : View(ctx)" in FR and "private class InkPad" not in FR, "pad shared")
ok('android:name=".IdeaInputActivity"' in MAN and MAN.split('android:name=".IdeaInputActivity"')[1][:200].count("PeekTheme") == 1, "manifest, see-through theme")
ok("Created: 2026-12-21 (A093)" in IA, "header")
ok(int(re.search(r'versionCode = (\d+)', GR).group(1)) >= 93, "version A093 or later")
ok("A093 – SIN-A05" in RN, "release notes")
if fails:
    print("FAIL:", *fails, sep="\n  "); sys.exit(1)
print("test_idea_draft_a093: all checks passed")

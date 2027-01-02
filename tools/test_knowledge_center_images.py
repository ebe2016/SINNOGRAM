#!/usr/bin/env python3
"""Knowledge Center (Train AI) & Images tabs + Smart Reply Studio 3-tab strip +
multi-provider multimodal AI image generation & cross-AI editing (Gemini + OpenAI).
Mirrors pure rules in KnowledgeCenterStore.kt, ImageLibraryStore.kt, and AiImageStudio.kt
and checks all Kotlin / XML wiring. Run: python3 tools/test_knowledge_center_images.py"""
import json, os, re, sys, xml.etree.ElementTree as ET

R = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
K = os.path.join(R, "app/src/main/java/tz/sinnovate/messenger")
def src(n): return open(os.path.join(K, n), encoding="utf-8").read()

fails = []
def ok(c, m):
    if not c: fails.append(m)

# ---- 1. NavShell: two separate bottom-bar tabs without renaming existing keys ----
NS = src("ui/NavShell.kt")
ok('const val TRAIN_AI = "train_ai"' in NS and 'const val IMAGES = "images"' in NS, "NavShell defines TRAIN_AI and IMAGES")
# A099 (SIN-A08): both moved from the bar into Tools and Home
ok("val IN_TOOLS = listOf(POSTS, AUDIENCE, COLLECTION, TRAIN_AI, IMAGES)" in NS, "Train AI and Images are in Tools")
ok('TRAIN_AI -> "Knowledge Center"' in NS and 'IMAGES -> "Images"' in NS, "NavShell labels Train AI and Images")
ok('TRAIN_AI -> R.drawable.ic_nl_train' in NS and 'IMAGES -> R.drawable.ic_nl_images' in NS, "NavShell icons for Train AI and Images")
ok('const val TAB_HOME = "home"' in NS and 'const val TAB_QUICK = "quick"' in NS
   and 'const val TAB_OFFICER = "officer"' in NS and 'const val TAB_WAITING = "waiting"' in NS
   and 'const val TAB_HANDLED = "handled"' in NS and 'const val TAB_LEADS = "leads"' in NS,
   "Existing stored tab keys unchanged")

# ---- 2. FloatingBubble: 7-tab scrollable bottom bar + Smart Reply Studio 3-tab strip ----
FB = src("overlay/FloatingBubble.kt")
ok("HorizontalScrollView" in FB and "isFillViewport = true" in FB, "7-item bottom bar scrolls cleanly on narrow phones")
ok("NavShell.TRAIN_AI ->" in FB and "KnowledgeCenterUi.render(" in FB, "Train AI bottom tab wired")
ok("NavShell.IMAGES ->" in FB and "ImageLibraryUi.render(" in FB, "Images bottom tab wired")
ok("hideOverlayForShot" in FB and "restoreOverlayAfterShot" in FB, "overlay hide/restore wired for screenshots")

st = FB.split("private fun smartReplyStudio(", 1)[1].split("private fun runScreenReply(", 1)[0]
ok('"reply" to "Reply", "train" to "Knowledge Center", "images" to "Images"' in st, "Smart Reply Studio has 3-tab strip (Reply, Train AI, Images)")
ok("KnowledgeCenterUi.render(" in st and "ImageLibraryUi.render(" in st, "Smart Reply Studio shares modular Train AI & Images UIs")
ok("hideStudioAndOverlay" in st and "restoreStudioAndOverlay" in st, "Smart Reply Studio hides dialog & overlay for screenshot")
ok("prefs.apiKey" not in st, "Smart Reply Studio never exposes API keys")

# ---- 3. SearchIndex & HelpTexts ----
SI = src("ui/SearchIndex.kt")
ok('"tab:" + NavShell.TRAIN_AI' in SI and '"tab:" + NavShell.IMAGES' in SI, "SearchIndex includes Train AI and Images tabs")
HT = src("ui/HelpTexts.kt")
for key in ("nav_train_ai", "nav_images", "tab_train_ai", "tab_images"):
    ok(HT.count(f'"{key}" to ') == 2, f"HelpTexts has body + title for {key}")

# ---- 4. KnowledgeCenterStore pure rules & wiring ----
KCS = src("ai/KnowledgeCenterStore.kt")
ok("knowledge_center_proposals.json" in KCS, "proposals persisted in dedicated app-private JSON file")
ok("ReplyReview.reports(ctx)" in KCS and "InstructionSupervisor.latest(ctx)" in KCS
   and "InstructionRegister.load(ctx)" in KCS, "aggregates Reply Review, Supervisor, and Register drafts")
ok("prefs.setSystemPromptNow(" in KCS and "InstructionRegister.afterSave(" in KCS,
   "acceptProposal saves through setSystemPromptNow + InstructionRegister.afterSave")
ok("fun retireApprovedRule(" in KCS and "removeRuleText(" in KCS, "retireApprovedRule removes rule and reconciles register")
ok("fun suggestImprovements(" in KCS and "AiClient.askWithFallback(" in KCS, "on-demand AI suggest improvements wired")

def norm(t):
    return re.sub(r"\s+", " ", t.lower()).strip().rstrip(".!; ")

def append_rule(existing, rule):
    c = rule.strip()
    if not c: return existing
    if any(norm(line) == norm(c) for line in existing.splitlines()): return existing
    return "\n".join([x for x in (existing.rstrip(), c) if x.strip()])

def remove_rule(existing, rule):
    target = norm(rule)
    if not target: return existing
    return "\n".join([l for l in existing.splitlines() if not (l.strip() and norm(l) == target)]).strip()

ok(append_rule("Rule A", "Rule B") == "Rule A\nRule B", "appendRuleText adds new rule")
ok(append_rule("Rule A.", "rule a") == "Rule A.", "appendRuleText skips normalized duplicate")
ok(remove_rule("Rule A\nRule B\nRule C", "rule b.") == "Rule A\nRule C", "removeRuleText removes matching rule")

# ---- 5. KnowledgeCenterUi two-split + screenshot capture + MarkedScreenshot ----
KCU = src("ui/KnowledgeCenterUi.kt")
ok("Cloud suggestions" in KCU and "Your proposals" in KCU and "Accepted rules" in KCU, "two-split Train AI UI + accepted rules")
ok("Send to proposals ↓" in KCU and "Dismiss" in KCU and "Suggest improvements" in KCU, "upper split actions present")
ok("Accept" in KCU and "Save edit" in KCU and "Reject" in KCU and "Retire" in KCU, "lower split actions present")
ok("screenshotBase64()" in KCU and "ImagePicker.pick(" in KCU, "Accessibility screenshot with gallery fallback")
ok("MarkedScreenshot(" in KCU and "ImageLibraryStore.saveBitmap(" in KCU
   and "KnowledgeCenterStore.addProposalFromScreenshot(" in KCU,
   "MarkedScreenshot saves to Images library and sends suggestion to proposals")

# ---- 6. ImageLibraryStore & FileProvider ----
ILS = src("ai/ImageLibraryStore.kt")
ok('private const val DIR_NAME = "image_library"' in ILS and 'private const val INDEX_FILE = "index.json"' in ILS,
   "ImageLibraryStore uses filesDir/image_library/ + index.json")
for field in ("id", "filePath", "title", "prompt", "tags", "category", "createdAt", "linkedRuleId", "status", "parentId", "provider", "model", "forReplies"):
    ok(f'"{field}"' in ILS, f"ImageLibraryStore serializes {field}")
ok("FileProvider.getUriForFile(" in ILS and "Intent.ACTION_SEND" in ILS and "FLAG_GRANT_READ_URI_PERMISSION" in ILS,
   "ImageLibraryStore shares to WhatsApp via FileProvider")

# Check res/xml/file_paths.xml and AndroidManifest.xml XML validity & entries
fp_path = os.path.join(R, "app/src/main/res/xml/file_paths.xml")
fp_tree = ET.parse(fp_path)
paths = [el.attrib.get("path") for el in fp_tree.getroot()]
ok("image_library/" in paths, "file_paths.xml exposes image_library/ for FileProvider")

am_path = os.path.join(R, "app/src/main/AndroidManifest.xml")
am_tree = ET.parse(am_path)
am_txt = open(am_path, encoding="utf-8").read()
ok(".ImagePickActivity" in am_txt, "AndroidManifest registers ImagePickActivity")

# ---- 7. AiImageStudio: Multi-provider (Gemini + OpenAI) + Cross-AI editing + Prompt polish ----
AIS = src("ai/AiImageStudio.kt")
ok('const val PROVIDER_GEMINI = "gemini"' in AIS and 'const val PROVIDER_OPENAI = "openai"' in AIS,
   "AiImageStudio supports Gemini and OpenAI")
ok('const val MODEL_GEMINI_IMAGE = "gemini-2.5-flash-image"' in AIS and 'const val MODEL_OPENAI_IMAGE = "gpt-image-1"' in AIS,
   "AiImageStudio uses gemini-2.5-flash-image and gpt-image-1")
ok("responseModalities" in AIS and '"IMAGE"' in AIS and "inline_data" in AIS,
   "Gemini multimodal generateContent request supports TEXT+IMAGE and inline_data editing")
ok("/v1/images/generations" in AIS and "/v1/images/edits" in AIS and "multipart/form-data" in AIS,
   "OpenAI supports /v1/images/generations and /v1/images/edits multipart")
ok("fun polishPrompt(" in AIS and "fun edit(" in AIS and "fun generate(" in AIS,
   "AiImageStudio exposes generate, edit, and polishPrompt")
ok("Gemini API key is missing" in AIS and "OpenAI API key is missing" in AIS,
   "Clear error messages when API keys are missing")

# ---- 8. ImageLibraryUi ----
ILU = src("ui/ImageLibraryUi.kt")
ok("AI Image Studio" in ILU and "Polish prompt" in ILU and "Save for later" in ILU and "Generate image now" in ILU,
   "ImageLibraryUi has studio controls")
ok("All (" in ILU and "Source (" in ILU and "Generated (" in ILU and "For Replies (" in ILU,
   "ImageLibraryUi has All / Source / Generated / For Replies filters")
ok("Edit with AI" in ILU and "AiImageStudio.otherProvider(" in ILU and "parentId = source.id" in ILU,
   "ImageLibraryUi supports Cross-AI editing linked via parentId")
ok("Mark for Replies" in ILU and "Share to WhatsApp" in ILU,
   "ImageLibraryUi has Mark for Replies toggle and Share to WhatsApp")

if fails:
    print("FAIL")
    for f in fails: print(" -", f)
    sys.exit(1)
print("OK: Knowledge Center (Train AI), Images tab, Smart Reply Studio 3-tab strip, and Multi-Provider AI Image Studio checks passed")

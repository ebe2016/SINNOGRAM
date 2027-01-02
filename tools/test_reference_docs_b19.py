"""
File: tools/test_reference_docs_b19.py
Purpose: SIN-A32 – Knowledge Center reference documents and Google folder stay as agreed (drawing verA02).
What it does: Reads the source and checks approval before use, read-only Drive access, the adjustable check
              interval, the rename and that the earlier Knowledge Center parts are still there.
Created: 2027-01-02
"""
import glob, os

ROOT = os.path.join(os.path.dirname(__file__), "..")
P = os.path.join(ROOT, "app/src/main/java/tz/sinnovate/messenger")
read = lambda *a: open(os.path.join(*a), encoding="utf-8").read()

docs, ui, kc = read(P, "ai/ReferenceDocs.kt"), read(P, "ui/ReferenceDocsUi.kt"), read(P, "ui/KnowledgeCenterUi.kt")
gs = read(ROOT, "integrations/drive-knowledge/DriveKnowledge.gs")

for label in ["Upload file", "Add web link", "Paste text", "Google Drive folder", "Connect Google folder",
              "Check now", "Change folder", "Disconnect", "View text", "Approve", "Use until", "Replace", "Delete"]:
    assert label in ui, "missing on the card: " + label
for label in ["Teach from a screenshot", "Screenshot & teach", "Gallery", "Cloud suggestions", "Your proposals"]:
    assert label in kc, "earlier part lost: " + label
assert 'Doc(UUID.randomUUID().toString(), title, kind, "", clean' in docs, "new text must wait for approval"
assert "it.text.isNotBlank() && !it.expired()" in docs, "only approved, unexpired text goes to the AI"
assert "ReferenceDocs.forPrompt(prefs.context, latest)" in read(P, "ai/AiClient.kt")
for word in ["setContent", "setTrashed", "removeFile", "setValue", "setName"]:
    assert word not in gs, "the Drive script must stay read only: " + word
assert 'int("drive_check_min", 60)' in read(P, "core/Prefs.kt"), "default is every hour"
assert "driveCheckMinutes" in read(P, "settings/SettingsActivity.kt"), "interval must be changeable in Settings"
for f in glob.glob(os.path.join(P, "**/*.kt"), recursive=True):
    assert '"Train AI"' not in read(f), "old name left in " + f
print("PASS test_reference_docs_b19")

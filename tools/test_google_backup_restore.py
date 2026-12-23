#!/usr/bin/env python3
"""Google-account backup restore: first-launch From Google, encrypted AI keys, older files still restore.
Fictional keys only. Never prints a real key."""
import hashlib, json, os, pathlib, sys
from cryptography.hazmat.primitives.ciphers.aead import AESGCM

ROOT = pathlib.Path(__file__).resolve().parents[1]
K = ROOT / "app/src/main/java/tz/sinnovate/messenger"
def rd(n): return (K / n).read_text()

GA = rd("account/GoogleAccounts.kt")
GC = rd("account/GoogleBackupCrypto.kt")
GD = rd("account/GoogleDriveBackup.kt")
GU = rd("account/GoogleBackupUi.kt")
FB = rd("account/FullBackup.kt")
BU = rd("account/BackupUi.kt")
MA = rd("ui/MainActivity.kt")
PA = rd("account/ProfileActivity.kt")
PR = rd("core/Prefs.kt")
MAN = (ROOT / "app/src/main/AndroidManifest.xml").read_text()
GR = (ROOT / "app/build.gradle.kts").read_text()
BR = (ROOT / "app/src/main/res/xml/backup_rules.xml").read_text()
DX = (ROOT / "app/src/main/res/xml/data_extraction_rules.xml").read_text()

fail = []
def ok(c, m):
    if not c: fail.append(m)

# ---- dialog ----
ok("From Google" in MA and "showFreshRestoreCard" in MA, "fresh card must offer From Google")
ok('"Choose file"' in MA and '"Start fresh"' in MA, "Choose file and Start fresh stay")
ok("GoogleAccounts.available" in MA, "From Google only when a Google account can be used")
ok("GoogleBackupUi.startRestore" in MA, "From Google must pull the Google backup")
ok("No Google account is signed in on this phone." in GA, "plain no-account message")
ok("No SINNOGRAM backup was found in this Google account." in GA, "plain no-backup message")
ok("Can't restore from Google" in GU, "failed Google restore is explained")
ok("onFail" in MA and "showFreshRestoreCard()" in MA, "after a Google miss, Choose file and Start fresh return")

# ---- Drive appDataFolder, not the public Downloads file ----
ok('FILE_NAME = "sinnogram-google-backup.json"' in GD, "Google backup file name")
ok("appDataFolder" in GD and "drive.appdata" in GD, "stored in Drive appDataFolder")
ok("play-services-auth" in GR, "Google Sign-In dependency")
ok("com.google.android.gms" in MAN, "Play services visible to the app")

# ---- keys protected, PIN / session left out ----
ok("AES/GCM/NoPadding" in GC and "PBKDF2WithHmacSHA256" in GC, "AES-GCM + PBKDF2")
ok("ITERATIONS = 120_000" in GC, "PBKDF2 work factor")
ok("buildForGoogle" in FB and "aiKeysEnc" in GC, "Google backup carries encrypted keys")
ok('j.remove("aiKeys")' in FB, "plaintext aiKeys rejected")
ok("exportAiKeys" in PR and 'k.startsWith("key_") || k.startsWith("keyok_")' in PR, "only AI keys exported for Google")
ok("pin_" not in PR[PR.find("fun exportAiKeys"):PR.find("fun importAiKeys")], "PIN not exported with AI keys")
ok("sinno_secure.xml" in BR and "sinno_auth.xml" in BR, "Android Auto Backup still excludes secrets")
ok("sinno_secure.xml" in DX and "sinno_auth.xml" in DX, "Android 12+ rules still exclude secrets")
ok("backupSkipKey" in FB[FB.find("fun build(ctx"):FB.find("fun buildForGoogle")], "Downloads backup still skips secrets")
ok("Log." not in GC + GD + GU, "no logging in Google backup code")
ok("Save backup to Google" in PA and "Restore backup from Google" in PA, "Profile can save/restore Google backup")

# ---- older files ----
ok("KIND_SETTINGS" in FB and "Exports.restoreBackup" in FB, "old settings-only files still restore")
ok("FORMAT = 1" in FB, "full-backup format stays 1 so older apps still read new files without keys")
ok("BackupUi.pick" in MA and "BackupUi.onPicked" in MA, "Choose file path unchanged")

# ---- crypto round-trip with a fictional key (Python mirror of GoogleBackupCrypto) ----
ACCOUNT = "fictional-google-account-001"
PLAIN = json.dumps({"key_openai": {"t": "s", "v": "sk-fictional-test-key-not-real"},
                    "keyok_openai": {"t": "b", "v": True}})
ITER = 120_000

def encrypt(plain, account_id, salt, iv):
    key = hashlib.pbkdf2_hmac("sha256", account_id.encode("utf-8"), salt, ITER, dklen=32)
    packed = AESGCM(key).encrypt(iv, plain.encode("utf-8"), None)
    return packed

def decrypt(packed, account_id, salt, iv):
    key = hashlib.pbkdf2_hmac("sha256", account_id.encode("utf-8"), salt, ITER, dklen=32)
    return AESGCM(key).decrypt(iv, packed, None).decode("utf-8")

salt = os.urandom(16)
iv = os.urandom(12)
packed = encrypt(PLAIN, ACCOUNT, salt, iv)
ok(b"sk-fictional-test-key-not-real" not in packed, "ciphertext must not contain the fictional key")
ok(decrypt(packed, ACCOUNT, salt, iv) == PLAIN, "same Google account unlocks the keys")
try:
    decrypt(packed, "other-fictional-account", salt, iv)
    ok(False, "a different Google account must not unlock the keys")
except Exception:
    ok(True, "wrong account fails")

# fictional backup JSON: keys only inside aiKeysEnc
backup = {
    "app": "SINNOGRAM", "kind": "full-backup", "format": 1,
    "settings": {}, "prefs": {}, "files": {},
    "googleBackup": True, "aiKeysPresent": True,
    "aiKeysEnc": {"v": 1, "kdf": "pbkdf2-sha256", "iter": ITER, "data": packed.hex()},
}
blob = json.dumps(backup)
ok("sk-fictional-test-key-not-real" not in blob, "backup JSON must not hold the fictional key in plaintext")
ok("pin_hash" not in blob and "refresh_token" not in blob, "PIN and sign-in stay out of the sample")

if fail:
    print("FAIL"); [print(" -", f) for f in fail]; sys.exit(1)
print("PASS test_google_backup_restore.py")

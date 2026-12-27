#!/usr/bin/env python3
"""
File: tools/test_owner_signin_b08.py
Purpose: SIN-A13 (B08) – checks Approve from SINNOGRAM (Google sign-in + fingerprint or PIN) without a phone.
What it does: Checks that the sheet script verifies the Google token with Google (audience, issuer, expiry, verified
              owner address) before any write, that the connection code alone still cannot write, that the phone keeps
              the token in memory only, asks for the fingerprint or PIN before every save, refuses a phone without a
              screen lock, sends the token with the save, forgets a refused sign-in, and the version, notes and setup steps.
Run: python3 tools/test_owner_signin_b08.py
Created: 2026-12-27 (B08)
"""
import os, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
def rd(p): return open(os.path.join(ROOT, p), encoding="utf-8").read()
GS = rd("tools/apps-script/ProjectSheets.gs")
SRC = "app/src/main/java/tz/sinnovate/messenger/projects/"
OS, PS, TA = rd(SRC + "OwnerSignIn.kt"), rd(SRC + "ProjectSheets.kt"), rd(SRC + "ProjectThreadActivity.kt")
GR, MF, RN = rd("app/build.gradle.kts"), rd("app/src/main/AndroidManifest.xml"), rd("RELEASE_NOTES.md")
fails = []
def ok(c, m):
    if not c: fails.append(m)

tok = GS.split("function tokenOwner_(")[1].split("\n}\n")[0]
ok("oauth2.googleapis.com/tokeninfo" in tok, "script asks Google about the token")
ok("t.aud !== client" in tok and "t.iss !==" in tok and "exp <= now" in tok and "email_verified" in tok and "!== wanted" in tok, "audience, issuer, expiry, verified owner")
ok("ownerAuthorized_(body) && atomicReady_()" in GS and "if (!ownerAuthorized_(body))" in GS and "if (!ownerAuthorized_(b))" in GS, "every write checks the owner")
ok("body.token !== token" in GS, "connection secret still required")
ok("cache.put(key, wanted" in tok and "computeDigest" in tok, "only a hash of the token is cached")
ok("tick_(body)" in GS, "tick unchanged")

ok("GetSignInWithGoogleOption" in OS and "setFilterByAuthorizedAccounts(true)" in OS, "Sign in with Google, quiet renewal")
ok("BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL" in OS and "isDeviceSecure" in OS, "fingerprint or PIN; screen lock needed")
ok("Created: 2026-12-27 (B08)" in OS, "header")
ok("@Volatile private var idToken" in PS and 'putString("idToken"' not in PS and 'putBoolean("owner_google"' in PS, "token in memory only")
ok('put("idToken", idToken)' in PS and 'put("idToken", tok)' in PS, "token sent with read and save")
ok("catch (e: SignInNeeded) { forgetSignIn(" in PS, "refused sign-in is forgotten")
ok("authorize(what) { token ->" in TA and "OwnerCheck.confirm(this, what)" in TA, "fingerprint or PIN before every save")
ok('"Sign in with Google") { signIn() }' in TA and '"Open source sheet instead"' in TA, "sign-in button and the sheet route")
ok("OwnerCheck.onResult(requestCode, resultCode)" in TA, "Android 8 PIN screen")
ok("androidx.credentials:credentials:" in GR and "googleid:" in GR, "dependencies")
ok("android.permission.USE_BIOMETRIC" in MF, "biometric permission")
ok(int(GR.split("        versionCode = ")[1].split()[0]) >= 1007, "version B08 or later")
ok("B08 – Approve from SINNOGRAM" in RN, "release notes")
ok(os.path.exists(os.path.join(ROOT, "docs/SIGN_IN_SETUP.md")) and "41:B2:B5:F2" in rd("docs/SIGN_IN_SETUP.md"), "setup steps")
if fails:
    print("FAIL:", *fails, sep="\n  "); sys.exit(1)
print("test_owner_signin_b08: all checks passed")

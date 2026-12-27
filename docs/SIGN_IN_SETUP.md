<!--
File: docs/SIGN_IN_SETUP.md
Purpose: SIN-A13 (B08) – the one-time owner setup so Ismail can approve from SINNOGRAM with Google sign-in.
What it does: Step-by-step: Google Cloud sign-in clients, the updated sheet script, and the first sign-in on the phone.
Created: 2026-12-27 (B08)
-->
# Approve from SINNOGRAM – one-time setup (SIN-A13)

You do this once, about 15 minutes, signed in as the Google account that owns the project sheets.
Nothing here is a password or a secret. The Client ID is safe to share.

## 1. Google Cloud: two sign-in clients
1. Open console.cloud.google.com, then create a new project named **SINNOGRAM** (or pick an existing one).
2. Open **Google Auth Platform**, then **Branding**. Fill in the app name **SINNOGRAM** and your email, then Save.
   Under **Audience**, choose External and add your own Gmail as a test user (or Publish app; only your email address is asked for).
3. **Clients → Create client → Android**:
   - Package name: `tz.sinnovate.messenger`
   - SHA-1: `41:B2:B5:F2:F9:8E:D1:C9:7E:85:B5:C2:38:FD:44:FE:CC:27:50:71`
   - Create.
4. **Clients → Create client → Web application**. Name it "SINNOGRAM sign-in" and Create.
   Copy its **Client ID** (it ends with `.apps.googleusercontent.com`).

## 2. The sheet script
1. Open your ProjectSheets script on script.google.com. Replace its code with the new `tools/apps-script/ProjectSheets.gs` from GitHub.
2. Put the Web Client ID in place of `PASTE_WEB_CLIENT_ID_HERE`. Save.
3. Run `connect()` once. Allow the new permission "Connect to an external service". The script uses it to ask Google whether a sign-in is genuine.
4. Go to **Deploy → Manage deployments**, then the pencil. Set Version to **New version**, then Deploy.
   The link stays the same, so the connection code on the phone stays the same.

## 3. On the phone (SINNOGRAM B08 or later)
1. Open Projects, then a thread that needs you. Pull to refresh.
2. Tap **Sign in with Google** and pick the owner account.
3. Approve, Write an answer or Reject. Each one asks for your fingerprint or phone PIN, then saves in the sheet.

If the phone says "Signed in as … only the owner may approve", pick the account that owns the sheets.
If it still says "Owner Google sign-in required", step 2.4 (New version) was not done.

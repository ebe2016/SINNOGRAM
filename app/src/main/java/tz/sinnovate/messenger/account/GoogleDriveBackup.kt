/*
 * File: GoogleDriveBackup.kt
 * Purpose: Save and pull the SINNOGRAM Google-account backup, including encrypted AI keys.
 * What it does: After the user picks a Google account, stores one file named
 *               sinnogram-google-backup.json in that account's Drive appDataFolder
 *               (hidden, readable only by SINNOGRAM). Uses Google Sign-In + a Drive
 *               access token and plain HttpURLConnection. The Downloads / Share backup
 *               files stay unchanged and still leave AI keys out. PIN, lock state and
 *               the SINNOGRAM sign-in session never go into the Google backup.
 * Created: 2026-12-23
 */
package tz.sinnovate.messenger

import android.accounts.Account
import android.app.Activity
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.UserRecoverableAuthException
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object GoogleDriveBackup {

    const val SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    const val FILE_NAME = "sinnogram-google-backup.json"
    const val AUTH_SCOPE = "oauth2:$SCOPE"
    private const val DRIVE = "https://www.googleapis.com/drive/v3"
    private const val UPLOAD = "https://www.googleapis.com/upload/drive/v3"

    class Recoverable(val intent: Intent) : IOException("Google needs you to allow Drive access")
    class NoAccount : IOException(GoogleAccounts.MSG_NONE)
    class NoBackup : IOException(GoogleAccounts.MSG_NO_BACKUP)
    class NotSetup(msg: String) : IOException(msg)

    fun signInIntent(act: Activity): Intent {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(Scope(SCOPE))
            .build()
        return GoogleSignIn.getClient(act, gso).signInIntent
    }

    fun accountFromIntent(data: Intent?): GoogleSignInAccount {
        val task = GoogleSignIn.getSignedInAccountFromIntent(data)
        return try {
            task.getResult(ApiException::class.java)
                ?: throw NoAccount()
        } catch (e: ApiException) {
            if (e.statusCode == 12501) throw IOException("Google sign-in was cancelled.")
            if (e.statusCode == 10 || e.statusCode == 12500) {
                throw NotSetup("Google sign-in failed (code ${e.statusCode}). Check the Google Cloud OAuth client, SHA-1 and Drive API.")
            }
            throw IOException("Google sign-in failed (code ${e.statusCode}).")
        }
    }

    fun token(ctx: Context, account: GoogleSignInAccount): String {
        val acc: Account = account.account ?: throw NoAccount()
        return try {
            GoogleAuthUtil.getToken(ctx.applicationContext, acc, AUTH_SCOPE)
        } catch (e: UserRecoverableAuthException) {
            val i = e.intent ?: throw IOException("Google needs you to allow Drive access")
            throw Recoverable(i)
        } catch (e: Exception) {
            val m = e.message ?: ""
            if (m.contains("DEVELOPER_ERROR", true) || m.contains("Unknown", true) && m.contains("client", true)) {
                throw NotSetup(GoogleAccounts.MSG_NOT_SETUP)
            }
            throw IOException("Could not open Google Drive: ${e.message ?: "unknown error"}")
        }
    }

    fun clearToken(ctx: Context, token: String) {
        try { GoogleAuthUtil.clearToken(ctx.applicationContext, token) } catch (_: Exception) { }
    }

    fun findFileId(token: String): String? {
        val q = URLEncoder.encode("name = '$FILE_NAME' and trashed = false", "UTF-8")
        val url = "$DRIVE/files?spaces=appDataFolder&q=$q&fields=files(id,name,modifiedTime)&pageSize=5"
        val (code, body) = http("GET", url, token, null, null)
        if (code == 401 || code == 403) throw IOException("Google Drive refused access. Allow Drive for SINNOGRAM and try again.")
        if (code !in 200..299) throw IOException("Could not look up the Google backup (HTTP $code).")
        val files = try { JSONObject(body).optJSONArray("files") } catch (_: Exception) { JSONArray() } ?: JSONArray()
        if (files.length() == 0) return null
        return files.optJSONObject(0)?.optString("id")?.ifBlank { null }
    }

    fun download(token: String, fileId: String): String {
        val (code, body) = http("GET", "$DRIVE/files/$fileId?alt=media", token, null, null)
        if (code == 404) throw NoBackup()
        if (code !in 200..299) throw IOException("Could not download the Google backup (HTTP $code).")
        if (body.length > FullBackup.MAX_BACKUP_BYTES) throw IOException("The Google backup is too large")
        return body
    }

    fun upload(token: String, json: String): String {
        val existing = findFileId(token)
        val bytes = json.toByteArray(Charsets.UTF_8)
        if (bytes.size > FullBackup.MAX_BACKUP_BYTES) throw IOException("The backup is too large to store in Google Drive")
        return if (existing == null) create(token, bytes) else update(token, existing, bytes)
    }

    private fun create(token: String, bytes: ByteArray): String {
        val boundary = "sinnogram_google_backup"
        val meta = JSONObject().put("name", FILE_NAME).put("parents", JSONArray().put("appDataFolder")).toString()
        val head = ("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$meta\r\n" +
            "--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n").toByteArray(Charsets.UTF_8)
        val tail = "\r\n--$boundary--\r\n".toByteArray(Charsets.UTF_8)
        val body = head + bytes + tail
        val (code, text) = http("POST", "$UPLOAD/files?uploadType=multipart", token, body,
            "multipart/related; boundary=$boundary")
        if (code !in 200..299) throw IOException("Could not save the Google backup (HTTP $code).")
        return try { JSONObject(text).optString("id") } catch (_: Exception) { "" }
    }

    private fun update(token: String, fileId: String, bytes: ByteArray): String {
        val (code, _) = http("PATCH", "$UPLOAD/files/$fileId?uploadType=media", token, bytes, "application/json; charset=UTF-8")
        if (code !in 200..299) throw IOException("Could not update the Google backup (HTTP $code).")
        return fileId
    }

    fun pull(ctx: Context, account: GoogleSignInAccount): Pair<String, String> {
        val token = token(ctx, account)
        try {
            val id = findFileId(token) ?: throw NoBackup()
            return Pair(GoogleAccounts.accountId(account), download(token, id))
        } finally {
            // Keep the token cached by Play services; do not write it to disk or logs.
        }
    }

    // Weekly / daily auto backup also refreshes the Google copy when Drive was already allowed.
    fun autoPushIfPossible(ctx: Context) {
        val acc = GoogleAccounts.lastSignedIn(ctx) ?: return
        if (acc.grantedScopes.none { it.scopeUri == SCOPE }) return
        try { push(ctx, acc) } catch (_: Exception) { }
    }

    fun push(ctx: Context, account: GoogleSignInAccount): String {
        val accountId = GoogleAccounts.accountId(account)
        if (accountId.isBlank()) throw NoAccount()
        val json = FullBackup.buildForGoogle(ctx, accountId).toString()
        val token = token(ctx, account)
        upload(token, json)
        Prefs(ctx).googleBackupLast = System.currentTimeMillis()
        Prefs(ctx).googleBackupAccount = account.email ?: accountId
        return "Saved a Google backup, including AI keys (hidden)."
    }

    private fun http(method: String, url: String, token: String, body: ByteArray?, contentType: String?): Pair<Int, String> {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.requestMethod = method
            c.connectTimeout = 20000
            c.readTimeout = 60000
            c.setRequestProperty("Authorization", "Bearer $token")
            c.setRequestProperty("Accept", "application/json")
            if (body != null) {
                c.doOutput = true
                if (contentType != null) c.setRequestProperty("Content-Type", contentType)
                c.outputStream.use { it.write(body) }
            }
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
            return Pair(code, text)
        } catch (e: IOException) {
            throw e
        } catch (e: Exception) {
            throw IOException(SupabaseAuth.generalMessage(e))
        } finally {
            c.disconnect()
        }
    }
}

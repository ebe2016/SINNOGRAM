/*
 * File: OwnerSignIn.kt
 * Purpose: SIN-A13 (B08) – approve from SINNOGRAM: proves to the sheet script that the person approving is the owner.
 *          Drawing SINNOGRAM_READALOUD_APPROVE_ver001 approved 27 Dec 2026 19:41 EAT; Google sign-in chosen 19:56 EAT.
 * What it does:
 *   - OwnerSignIn: "Sign in with Google" through Android's Credential Manager. Google gives a short-lived sign-in token
 *     (about one hour) made for the Web client ID that the sheet script names. The token is kept in memory only, never
 *     saved; later approvals renew it quietly with the same account. The script asks Google whether the token is genuine
 *     and that it belongs to the owner of the sheets; the app never decides that by itself.
 *   - OwnerCheck: before every save (Approve, Accept, Reject, an answer or a new thread) the phone asks for the
 *     fingerprint or the phone's own PIN / pattern. A phone without a screen lock cannot approve.
 *   - Jwt: reads the expiry time and address inside the token (only to know when to renew and what to show).
 * Created: 2026-12-27 (B08)
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.util.Base64
import androidx.credentials.CredentialManager
import androidx.credentials.CredentialManagerCallback
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import org.json.JSONObject
import java.util.concurrent.Executor

// [P001] What is inside a Google sign-in token (read only, never trusted for the decision)
object Jwt {
    fun claims(token: String): JSONObject? = try {
        val part = token.split('.').getOrNull(1) ?: ""
        JSONObject(String(Base64.decode(part, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING), Charsets.UTF_8))
    } catch (_: Exception) { null }
    fun exp(token: String): Long = claims(token)?.optLong("exp", 0L) ?: 0L
    fun email(token: String): String = claims(token)?.optString("email").orEmpty()
}

// [P002] Sign in with Google (Credential Manager)
object OwnerSignIn {
    private val main = Handler(Looper.getMainLooper())
    private val onMain = Executor { main.post(it) }

    /** quiet = renew with the account used before, without a picker; otherwise the "Sign in with Google" sheet. */
    fun get(act: Activity, client: String, quiet: Boolean, done: (token: String?, error: String?) -> Unit) {
        if (client.isBlank()) { done(null, "Google sign-in is not set up in the sheet script yet"); return }
        val option = if (quiet) GetGoogleIdOption.Builder().setServerClientId(client)
                .setFilterByAuthorizedAccounts(true).setAutoSelectEnabled(true).build()
            else GetSignInWithGoogleOption.Builder(client).build()
        val req = GetCredentialRequest.Builder().addCredentialOption(option).build()
        try {
            CredentialManager.create(act).getCredentialAsync(act, req, CancellationSignal(), onMain,
                object : CredentialManagerCallback<GetCredentialResponse, GetCredentialException> {
                    override fun onResult(result: GetCredentialResponse) {
                        val c = result.credential
                        if (c is CustomCredential && c.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                            val t = try { GoogleIdTokenCredential.createFrom(c.data).idToken } catch (_: Exception) { "" }
                            if (t.isNotBlank()) done(t, null) else done(null, "Google gave no sign-in")
                        } else done(null, "Google gave another kind of sign-in")
                    }
                    override fun onError(e: GetCredentialException) {
                        done(null, when (e) {
                            is GetCredentialCancellationException -> "Sign-in was cancelled"
                            is NoCredentialException -> if (quiet) "quiet" else "No Google account on this phone. Add one in Settings, Accounts"
                            else -> e.message?.take(140) ?: "Google sign-in did not work"
                        })
                    }
                })
        } catch (e: Exception) { done(null, e.message?.take(140) ?: "Google sign-in did not work") }
    }

    /** A token that is still good for 2 minutes, or a renewed one (quiet first, then the picker). */
    fun fresh(act: Activity, client: String, done: (token: String?, error: String?) -> Unit) {
        ProjectSheets.freshToken()?.let { done(it, null); return }
        get(act, client, true) { t, err ->
            if (t != null) done(t, null)
            else if (err == "Sign-in was cancelled") done(null, err)
            else get(act, client, false, done)
        }
    }
}

// [P003] Fingerprint or the phone's PIN before every save
object OwnerCheck {
    const val REQUEST = 7413
    private var pending: ((Boolean) -> Unit)? = null
    private val main = Handler(Looper.getMainLooper())

    fun secure(ctx: Context): Boolean =
        (ctx.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager).isDeviceSecure

    fun confirm(act: Activity, what: String, done: (ok: Boolean, error: String?) -> Unit) {
        if (!secure(act)) { done(false, "Set a screen lock (PIN, pattern or fingerprint) on this phone first. A phone without a lock cannot approve"); return }
        val title = "Confirm it is you"
        try {
            if (Build.VERSION.SDK_INT >= 28) {
                val b = BiometricPrompt.Builder(act).setTitle(title).setSubtitle(what)
                if (Build.VERSION.SDK_INT >= 30)
                    b.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                else @Suppress("DEPRECATION") b.setDeviceCredentialAllowed(true)
                b.build().authenticate(CancellationSignal(), { main.post(it) }, object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) { done(true, null) }
                    override fun onAuthenticationError(code: Int, msg: CharSequence?) { done(false, "Not confirmed (${msg ?: "cancelled"})") }
                })
            } else {
                @Suppress("DEPRECATION")
                val i = (act.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager).createConfirmDeviceCredentialIntent(title, what)
                if (i == null) { done(false, "Set a screen lock on this phone first"); return }
                pending = { ok -> done(ok, if (ok) null else "Not confirmed") }
                @Suppress("DEPRECATION") act.startActivityForResult(i, REQUEST)
            }
        } catch (e: Exception) { done(false, e.message?.take(140) ?: "The phone could not ask for the fingerprint or PIN") }
    }

    /** Android 8.x only: the PIN screen answers here. */
    fun onResult(requestCode: Int, resultCode: Int): Boolean {
        if (requestCode != REQUEST) return false
        val p = pending; pending = null
        p?.invoke(resultCode == Activity.RESULT_OK)
        return true
    }
}

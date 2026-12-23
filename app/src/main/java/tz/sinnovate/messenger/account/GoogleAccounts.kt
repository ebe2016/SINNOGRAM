/*
 * File: GoogleAccounts.kt
 * Purpose: Tell whether this phone already has a Google account SINNOGRAM can use for backup.
 * What it does: Looks for Google Play services, a previously chosen Google Sign-In account,
 *               and Google accounts Android will show this app. The first-launch restore
 *               dialog uses this to offer "From Google". If no account can be used, the
 *               caller says so plainly and still offers Choose file and Start fresh.
 * Created: 2026-12-23
 */
package tz.sinnovate.messenger

import android.accounts.AccountManager
import android.content.Context
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.auth.api.signin.GoogleSignIn

object GoogleAccounts {

    const val TYPE = "com.google"
    const val MSG_NONE = "No Google account is signed in on this phone."
    const val MSG_NO_PLAY = "Google Play services is not available on this phone, so SINNOGRAM cannot open the Google account."
    const val MSG_NO_BACKUP = "No SINNOGRAM backup was found in this Google account."
    const val MSG_NOT_SETUP = "Google backup is not set up in this build yet. The owner still needs to create a Google Cloud OAuth client and turn on the Drive API."

    fun playServicesReady(ctx: Context): Boolean = try {
        GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(ctx) == ConnectionResult.SUCCESS
    } catch (_: Exception) { false }

    fun lastSignedIn(ctx: Context) = try {
        GoogleSignIn.getLastSignedInAccount(ctx)
    } catch (_: Exception) { null }

    // Empty when Android hides other apps' accounts (normal on Android 8+ without GET_ACCOUNTS).
    fun visibleEmails(ctx: Context): List<String> = try {
        AccountManager.get(ctx).getAccountsByType(TYPE).map { it.name }.filter { it.isNotBlank() }
    } catch (_: Exception) { emptyList() }

    // Show "From Google" when a Google account can be used: Play services is present, or a
    // Google account is already visible, or this install already signed in with Google.
    fun available(ctx: Context): Boolean {
        if (lastSignedIn(ctx) != null) return true
        if (visibleEmails(ctx).isNotEmpty()) return true
        return playServicesReady(ctx)
    }

    fun accountId(account: com.google.android.gms.auth.api.signin.GoogleSignInAccount?): String {
        if (account == null) return ""
        val id = account.id?.trim().orEmpty()
        if (id.isNotEmpty()) return id
        return account.email?.trim()?.lowercase().orEmpty()
    }
}

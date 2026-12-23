/*
 * File: GoogleBackupUi.kt
 * Purpose: Screens for saving and restoring the SINNOGRAM backup in the user's Google account.
 * What it does: From Google on the first-launch dialog (and Profile) asks for a Google
 *               account, pulls sinnogram-google-backup.json from Drive appDataFolder,
 *               restores settings, chats and lists, and unlocks the AI keys without
 *               showing them. If there is no Google account or no backup, it says so
 *               plainly. Choose file and Start fresh stay available. Never logs keys.
 * Created: 2026-12-23
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.widget.Toast
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import java.util.concurrent.Executors

object GoogleBackupUi {

    const val REQ_SIGN_IN_RESTORE = 3111
    const val REQ_SIGN_IN_SAVE = 3112
    const val REQ_RECOVER_RESTORE = 3113
    const val REQ_RECOVER_SAVE = 3114

    private val io = Executors.newSingleThreadExecutor()

    @Volatile private var pendingAccount: GoogleSignInAccount? = null
    @Volatile private var pendingRestoreDone: (() -> Unit)? = null
    @Volatile private var pendingSaveDone: (() -> Unit)? = null
    @Volatile private var pendingRestoreFail: ((String) -> Unit)? = null

    fun startRestore(act: Activity, onDone: (() -> Unit)? = null, onFail: ((String) -> Unit)? = null) {
        pendingRestoreDone = onDone
        pendingRestoreFail = onFail
        if (!GoogleAccounts.playServicesReady(act) && GoogleAccounts.visibleEmails(act).isEmpty() &&
            GoogleAccounts.lastSignedIn(act) == null) {
            fail(act, if (!GoogleAccounts.playServicesReady(act)) GoogleAccounts.MSG_NO_PLAY else GoogleAccounts.MSG_NONE)
            return
        }
        val last = GoogleAccounts.lastSignedIn(act)
        if (last != null && last.grantedScopes.any { it.scopeUri == GoogleDriveBackup.SCOPE }) {
            pullWith(act, last)
            return
        }
        try { act.startActivityForResult(GoogleDriveBackup.signInIntent(act), REQ_SIGN_IN_RESTORE) }
        catch (_: Exception) { fail(act, "No Google sign-in screen found on this phone") }
    }

    fun startSave(act: Activity, onDone: (() -> Unit)? = null) {
        pendingSaveDone = onDone
        if (!GoogleAccounts.available(act)) {
            toast(act, if (!GoogleAccounts.playServicesReady(act)) GoogleAccounts.MSG_NO_PLAY else GoogleAccounts.MSG_NONE)
            onDone?.invoke()
            return
        }
        val last = GoogleAccounts.lastSignedIn(act)
        if (last != null && last.grantedScopes.any { it.scopeUri == GoogleDriveBackup.SCOPE }) {
            saveWith(act, last)
            return
        }
        try { act.startActivityForResult(GoogleDriveBackup.signInIntent(act), REQ_SIGN_IN_SAVE) }
        catch (_: Exception) {
            toast(act, "No Google sign-in screen found on this phone")
            onDone?.invoke()
        }
    }

    fun onActivityResult(act: Activity, requestCode: Int, resultCode: Int, data: Intent?): Boolean {
        when (requestCode) {
            REQ_SIGN_IN_RESTORE, REQ_RECOVER_RESTORE -> {
                if (resultCode != Activity.RESULT_OK) {
                    fail(act, if (requestCode == REQ_SIGN_IN_RESTORE) "Google sign-in was cancelled." else "Google Drive access was not allowed.")
                    return true
                }
                if (requestCode == REQ_RECOVER_RESTORE) {
                    val acc = pendingAccount
                    if (acc == null) fail(act, GoogleAccounts.MSG_NONE) else pullWith(act, acc)
                    return true
                }
                try { pullWith(act, GoogleDriveBackup.accountFromIntent(data)) }
                catch (e: Exception) { fail(act, e.message ?: GoogleAccounts.MSG_NONE) }
                return true
            }
            REQ_SIGN_IN_SAVE, REQ_RECOVER_SAVE -> {
                if (resultCode != Activity.RESULT_OK) {
                    toast(act, if (requestCode == REQ_SIGN_IN_SAVE) "Google sign-in was cancelled." else "Google Drive access was not allowed.")
                    pendingSaveDone?.invoke(); pendingSaveDone = null
                    return true
                }
                if (requestCode == REQ_RECOVER_SAVE) {
                    val acc = pendingAccount
                    if (acc == null) {
                        toast(act, GoogleAccounts.MSG_NONE)
                        pendingSaveDone?.invoke(); pendingSaveDone = null
                    } else saveWith(act, acc)
                    return true
                }
                try { saveWith(act, GoogleDriveBackup.accountFromIntent(data)) }
                catch (e: Exception) {
                    toast(act, e.message ?: "Google backup failed")
                    pendingSaveDone?.invoke(); pendingSaveDone = null
                }
                return true
            }
        }
        return false
    }

    private fun pullWith(act: Activity, account: GoogleSignInAccount) {
        pendingAccount = account
        io.execute {
            try {
                val (accountId, text) = GoogleDriveBackup.pull(act, account)
                val j = FullBackup.parse(text)
                val preview = FullBackup.preview(j)
                act.runOnUiThread {
                    if (act.isFinishing) return@runOnUiThread
                    BackupUi.confirmGoogle(act, j, preview, accountId, pendingRestoreDone)
                }
            } catch (e: GoogleDriveBackup.Recoverable) {
                act.runOnUiThread {
                    try { act.startActivityForResult(e.intent, REQ_RECOVER_RESTORE) }
                    catch (_: Exception) { fail(act, "Google needs you to allow Drive access") }
                }
            } catch (e: Exception) {
                fail(act, e.message ?: GoogleAccounts.MSG_NO_BACKUP)
            }
        }
    }

    private fun saveWith(act: Activity, account: GoogleSignInAccount) {
        pendingAccount = account
        io.execute {
            try {
                val msg = GoogleDriveBackup.push(act, account)
                act.runOnUiThread {
                    Toast.makeText(act, msg, Toast.LENGTH_LONG).show()
                    pendingSaveDone?.invoke(); pendingSaveDone = null
                }
            } catch (e: GoogleDriveBackup.Recoverable) {
                act.runOnUiThread {
                    try { act.startActivityForResult(e.intent, REQ_RECOVER_SAVE) }
                    catch (_: Exception) {
                        Toast.makeText(act, "Google needs you to allow Drive access", Toast.LENGTH_LONG).show()
                        pendingSaveDone?.invoke(); pendingSaveDone = null
                    }
                }
            } catch (e: Exception) {
                act.runOnUiThread {
                    Toast.makeText(act, e.message ?: "Google backup failed", Toast.LENGTH_LONG).show()
                    pendingSaveDone?.invoke(); pendingSaveDone = null
                }
            }
        }
    }

    private fun fail(act: Activity, msg: String) {
        act.runOnUiThread {
            if (!act.isFinishing) {
                AlertDialog.Builder(act)
                    .setTitle("Can't restore from Google")
                    .setMessage(msg)
                    .setPositiveButton("OK") { _, _ ->
                        pendingRestoreFail?.invoke(msg)
                        pendingRestoreFail = null
                        pendingRestoreDone = null
                    }
                    .setOnCancelListener {
                        pendingRestoreFail?.invoke(msg)
                        pendingRestoreFail = null
                        pendingRestoreDone = null
                    }
                    .show()
            } else {
                pendingRestoreFail?.invoke(msg)
                pendingRestoreFail = null
                pendingRestoreDone = null
            }
        }
    }

    private fun toast(act: Activity, s: String) {
        act.runOnUiThread { Toast.makeText(act, s, Toast.LENGTH_LONG).show() }
    }
}

/*
 * File: BackupUi.kt
 * Purpose: Screens for the SINNOGRAM full backup (A031): save, share, choose a file, preview, merge or replace.
 * What it does: Save writes the full backup to Download/SINNO (MediaStore). Share hands a copy to
 *               Drive, WhatsApp or any app (FileProvider). Choose file opens the system picker
 *               (ACTION_OPEN_DOCUMENT) starting at Download/SINNO, checks the file, shows how many
 *               settings, chats, Waiting entries, log lines, queue items and stats it has, then
 *               asks Merge or Replace (Replace asks once more). Old settings-only files restore
 *               as before.
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.IOException
import java.util.concurrent.Executors

object BackupUi {

    const val REQ_IMPORT = 3101
    const val PICKER_AUTHORITY = "com.android.externalstorage.documents"
    const val PICKER_DOC = "primary:Download/SINNO"

    private val io = Executors.newSingleThreadExecutor()

    fun initialUri(): Uri = DocumentsContract.buildDocumentUri(PICKER_AUTHORITY, PICKER_DOC)

    fun pickIntent(): Intent = Intent(Intent.ACTION_OPEN_DOCUMENT)
        .addCategory(Intent.CATEGORY_OPENABLE)
        .setType("*/*")
        .putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/json", "text/plain", "application/octet-stream"))
        .putExtra(DocumentsContract.EXTRA_INITIAL_URI, initialUri())

    fun pick(act: Activity, req: Int = REQ_IMPORT) {
        try { act.startActivityForResult(pickIntent(), req) }
        catch (_: Exception) {
            try {
                act.startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), req)
            } catch (_: Exception) { toast(act, "No file picker found on this phone") }
        }
    }

    private fun toast(act: Activity, s: String) {
        act.runOnUiThread { Toast.makeText(act, s, Toast.LENGTH_LONG).show() }
    }

    fun exportNow(act: Activity) {
        io.execute {
            val msg = try { "Saved to " + FullBackup.saveToDownloads(act) } catch (e: Exception) { "Backup failed: ${e.message}" }
            toast(act, msg)
        }
    }

    fun share(act: Activity) {
        io.execute {
            try {
                val f = FullBackup.shareFile(act)
                val uri = FileProvider.getUriForFile(act, act.packageName + ".files", f)
                val send = Intent(Intent.ACTION_SEND)
                    .setType("application/json")
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .putExtra(Intent.EXTRA_SUBJECT, FullBackup.TITLE)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                act.runOnUiThread {
                    try { act.startActivity(Intent.createChooser(send, "Share ${FullBackup.TITLE}")) }
                    catch (_: Exception) { Toast.makeText(act, "No app to share with", Toast.LENGTH_LONG).show() }
                }
            } catch (e: Exception) { toast(act, "Share failed: ${e.message}") }
        }
    }

    // After the picker: read, validate, preview, then Merge / Replace.
    fun onPicked(act: Activity, uri: Uri, onDone: (() -> Unit)? = null) {
        io.execute {
            try {
                val text = act.contentResolver.openInputStream(uri)?.use { s ->
                    val b = s.readBytes()
                    if (b.size > FullBackup.MAX_BACKUP_BYTES) throw IOException("The file is too large")
                    String(b, Charsets.UTF_8)
                } ?: throw IOException("Could not read the file")
                val j = FullBackup.parse(text)
                val preview = FullBackup.preview(j)
                act.runOnUiThread { if (!act.isFinishing) confirm(act, j, preview, onDone) }
            } catch (e: Exception) {
                act.runOnUiThread {
                    if (act.isFinishing) return@runOnUiThread
                    AlertDialog.Builder(act)
                        .setTitle("Can't use this file")
                        .setMessage(e.message ?: "It is not a SINNOGRAM backup.")
                        .setPositiveButton("OK") { _, _ -> onDone?.invoke() }
                        .setOnCancelListener { onDone?.invoke() }
                        .show()
                }
            }
        }
    }

    private fun confirm(act: Activity, j: org.json.JSONObject, preview: String, onDone: (() -> Unit)?) {
        confirmInternal(act, j, preview, null, onDone)
    }

    // Google restore: same preview / Merge / Replace, then unlock AI keys with the Google account id.
    fun confirmGoogle(act: Activity, j: org.json.JSONObject, preview: String, accountId: String, onDone: (() -> Unit)?) {
        confirmInternal(act, j, preview, accountId, onDone)
    }

    private fun confirmInternal(act: Activity, j: org.json.JSONObject, preview: String, accountId: String?, onDone: (() -> Unit)?) {
        val settingsOnly = j.optString("kind") == FullBackup.KIND_SETTINGS
        val b = AlertDialog.Builder(act).setTitle("Restore this backup?").setMessage(preview)
        if (settingsOnly) {
            b.setPositiveButton("Restore") { _, _ -> applyNow(act, j, true, accountId, onDone) }
        } else {
            b.setPositiveButton("Merge") { _, _ -> applyNow(act, j, false, accountId, onDone) }
            b.setNeutralButton("Replace") { _, _ ->
                AlertDialog.Builder(act)
                    .setTitle("Replace everything here?")
                    .setMessage(replaceWarning(j, accountId))
                    .setPositiveButton("Replace") { _, _ -> applyNow(act, j, true, accountId, onDone) }
                    .setNegativeButton("Cancel") { _, _ -> onDone?.invoke() }
                    .show()
            }
        }
        b.setNegativeButton("Cancel") { _, _ -> onDone?.invoke() }
        b.setOnCancelListener { onDone?.invoke() }
        b.show()
    }

    private fun replaceWarning(j: org.json.JSONObject, accountId: String?): String {
        val keys = if (!accountId.isNullOrBlank() && (j.optBoolean("aiKeysPresent") || j.has(GoogleBackupCrypto.FIELD)))
            "AI keys from the Google backup are restored and stay hidden. The PIN and your sign-in stay as they are."
        else
            "AI keys, the PIN and your sign-in stay as they are."
        return "Settings, chats, Waiting / answered, logs, the queue and stats on this phone are replaced by the backup. $keys"
    }

    private fun applyNow(act: Activity, j: org.json.JSONObject, replace: Boolean, accountId: String?, onDone: (() -> Unit)?) {
        io.execute {
            val msg = try {
                val summary = FullBackup.apply(act, j, replace, accountId)
                if (summary.contains("AI keys were restored")) summary
                else summary + " Add your AI keys again in Settings if they are missing."
            } catch (e: Exception) { "Restore failed: ${e.message}" }
            act.runOnUiThread {
                Toast.makeText(act, msg, Toast.LENGTH_LONG).show()
                WaListenerService.instance?.ensureBubble()
                onDone?.invoke()
                if (!act.isFinishing) act.recreate()
            }
        }
    }
}

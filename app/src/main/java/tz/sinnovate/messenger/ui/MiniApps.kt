/*
 * File: MiniApps.kt
 * Purpose: SIN-A08 / SVT A30.39 – other Sinnovate apps that open from SINNOGRAM.
 * What it does: Holds the list of apps and opens one in the phone's own secure browser tab. The person signs in there, the
 *               sign-in is kept by the browser, and SINNOGRAM never sees the password or anything on the page.
 *               To add an app, add one line to ALL.
 * Created: 2026-12-25 (A100)
 */
package tz.sinnovate.messenger

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent

object MiniApps {
    class MiniApp(val name: String, val note: String, val url: String, val help: String)

    val SVT = MiniApp("SVT app", "Your customers, projects and books", "https://svt-erp.jh.frappe.cloud/svt/home", "app_svt")
    val ALL = listOf(SVT)

    fun open(ctx: Context, app: MiniApp) {
        val uri = Uri.parse(app.url)
        try {
            CustomTabsIntent.Builder().setShowTitle(true).build().apply { intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }.launchUrl(ctx, uri)
        } catch (_: Exception) {
            try { ctx.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            catch (_: Exception) { Toast.makeText(ctx, "No browser was found to open ${app.name}", Toast.LENGTH_LONG).show() }
        }
    }
}

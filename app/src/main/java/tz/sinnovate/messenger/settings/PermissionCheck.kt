/*
 * File: PermissionCheck.kt
 * Purpose: SIN-A23 – which permissions are on, in which order they are asked, and the Android page of each one.
 * What it does: isOn() reads each of the ten permissions from Android. way() lists the pages for what is still off: Android's
 *               lock first (Allow restricted settings, Android 13 and later, for an app from outside the Play Store), then
 *               one page each, the short questions together, installing updates last. page() gives the Android page to open.
 *               The app can only open these pages; the user switches everything on himself.
 *               Android does not tell an app whether its lock is open, so the user's own answer is kept (lockOpen).
 * Created: 2026-12-29 (B16)
 */
package tz.sinnovate.messenger

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings

object PermissionCheck {
    const val GATE = "gate"
    const val QUICK = "quick"
    val IDS: List<String> = PermissionWords.PERMS.keys.toList()
    val SHORT = listOf("post", "contacts", "photos", "mic")       // Android asks these in a small window
    private val LOCKED = listOf("notif", "a11y")                  // what Android's lock keeps shut
    private const val SP = "sinno_permissions"
    private const val STORE = 2                                   // PackageInstaller.PACKAGE_SOURCE_STORE

    // ---- [P001] small notes of this part, on this phone only ----
    private fun sp(c: Context) = c.applicationContext.getSharedPreferences(SP, Context.MODE_PRIVATE)
    fun swahili(c: Context): Boolean = sp(c).getString("lang", null)?.let { it == "sw" }
        ?: (java.util.Locale.getDefault().language == "sw")
    fun setSwahili(c: Context, on: Boolean) { sp(c).edit().putString("lang", if (on) "sw" else "en").apply() }
    fun offered(c: Context): Boolean = sp(c).getBoolean("offered", false)
    fun setOffered(c: Context) { sp(c).edit().putBoolean("offered", true).apply() }
    fun lockOpen(c: Context): Boolean = sp(c).getBoolean("lock_open", false)
    fun setLockOpen(c: Context, on: Boolean) { sp(c).edit().putBoolean("lock_open", on).apply() }

    // ---- [P002] on or off ----
    private fun has(c: Context, p: String) = c.checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED

    fun isOn(c: Context, id: String): Boolean = try {
        when (id) {
            "notif" -> SetupScan.notificationAccess(c)
            "a11y" -> GroupHealth.accessibilityOn(c)
            "overlay" -> FloatingBubble.canOverlay(c)
            "usage" -> FloatingBubble.hasUsageAccess(c)
            "battery" -> SetupScan.ignoringBattery(c) && !SetupScan.backgroundRestricted(c)
            "post" -> NotifyPrompt.notificationsOn(c)
            "contacts" -> SavedContact.granted(c)
            "photos" -> ImageUtil.canReadPhotos(c)
            "mic" -> has(c, Manifest.permission.RECORD_AUDIO)
            "install" -> Updater.canInstall(c)
            else -> true
        }
    } catch (_: Exception) { false }

    fun off(c: Context): List<String> = IDS.filter { !isOn(c, it) }

    // ---- [P003] the way: only what is off, Android's lock first ----
    fun needsLock(c: Context, ids: List<String>): Boolean =
        Build.VERSION.SDK_INT >= 33 && !lockOpen(c) && !fromStore(c) && ids.any { it in LOCKED }

    private fun fromStore(c: Context): Boolean = try {
        Build.VERSION.SDK_INT >= 33 && c.packageManager.getInstallSourceInfo(c.packageName).packageSource == STORE
    } catch (_: Exception) { false }

    fun order(off: List<String>, lock: Boolean, asks: (String) -> Boolean): List<String> {
        val out = ArrayList<String>()
        if (lock) out.add(GATE)
        listOf("notif", "a11y", "overlay", "usage", "battery").filterTo(out) { it in off }
        val short = off.filter { it in SHORT }
        short.filterTo(out) { !asks(it) }          // switched off in Android's own settings: a page, not a question
        if (short.any(asks)) out.add(QUICK)
        if ("install" in off) out.add("install")
        return out
    }

    fun way(c: Context): List<String> { val o = off(c); return order(o, needsLock(c, o)) { asks(c, it) } }

    fun wayFor(c: Context, id: String): List<String> = if (needsLock(c, listOf(id))) listOf(GATE, id) else listOf(id)

    // ---- [P004] the short questions ----
    fun names(id: String): Array<String> = when (id) {
        "post" -> if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.POST_NOTIFICATIONS) else emptyArray()
        "contacts" -> arrayOf(Manifest.permission.READ_CONTACTS)
        "photos" -> ImageUtil.permissionRequest()
        "mic" -> arrayOf(Manifest.permission.RECORD_AUDIO)
        else -> emptyArray()
    }

    // Can Android still ask it in a small window? (Notifications can also be off in Android's settings)
    fun asks(c: Context, id: String): Boolean = names(id).let { it.isNotEmpty() && !has(c, it[0]) }

    // ---- [P005] Android's page for each permission ----
    fun appInfo(c: Context): Intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pack(c))
    private fun pack(c: Context) = Uri.parse("package:" + c.packageName)

    fun pages(c: Context, id: String): List<Intent> = when (id) {
        "notif" -> listOf(Intent("android.settings.NOTIFICATION_LISTENER_DETAIL_SETTINGS")
            .putExtra("android.provider.extra.NOTIFICATION_LISTENER_COMPONENT_NAME", SetupScan.listenerComponent(c)),
            point(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS), SetupScan.listenerComponent(c)))
        "a11y" -> listOf(point(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
            ComponentName(c, WaAccessibilityService::class.java).flattenToString()))
        "overlay" -> listOf(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pack(c)))
        "usage" -> listOf(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        "battery" -> if (SetupScan.ignoringBattery(c)) emptyList() else
            listOf(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pack(c)), Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        "install" -> listOf(Updater.permissionIntent(c))
        else -> emptyList()
    } + appInfo(c)

    // Many phones light up the line named here; others pass over it
    private fun point(i: Intent, key: String): Intent = i.putExtra(":settings:fragment_args_key", key)
        .putExtra(":settings:show_fragment_args", Bundle().apply { putString(":settings:fragment_args_key", key) })

    fun open(act: Activity, id: String): Boolean {
        if (id == "post") return try { NotifyPrompt.openSettings(act); true } catch (_: Exception) { false }
        for (i in if (id == GATE) listOf(appInfo(act)) else pages(act, id))
            try { act.startActivity(i); return true } catch (_: Exception) { }
        return false
    }
}

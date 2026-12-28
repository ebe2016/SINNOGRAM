/*
 * File: GroupContacts.kt
 * Purpose: IN-186 / IN-188 – match a WhatsApp display name to a number in the phone's contacts.
 * What it does: When READ_CONTACTS is granted, looks up an exact display name and returns the
 *               number only when that name has exactly one phone number. Several numbers, or no
 *               match, leave the number empty so the user can fill it in. Never invents a number.
 * Created: 2026-12-29 (IN-186, IN-188)
 */
package tz.sinnovate.messenger

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract

object GroupContacts {

    fun granted(ctx: Context): Boolean =
        ctx.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    fun numberForName(ctx: Context, name: String): String {
        val want = name.trim()
        if (want.isEmpty() || !granted(ctx)) return ""
        if (GroupShareFormat.looksLikeNumber(want)) return GroupShareFormat.normalizeNumber(want)
        return try {
            val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
            val cols = arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            )
            val found = LinkedHashSet<String>()
            ctx.contentResolver.query(uri, cols, "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME}=?", arrayOf(want), null)?.use { cur ->
                while (cur.moveToNext()) {
                    val n = GroupShareFormat.normalizeNumber(cur.getString(1) ?: "")
                    if (n.isNotEmpty()) found.add(n)
                }
            }
            if (found.size == 1) found.first() else ""
        } catch (_: Exception) { "" }
    }

    fun fillMissing(ctx: Context, members: List<GroupShareFormat.Member>): List<GroupShareFormat.Member> =
        members.map { m ->
            if (m.number.isNotBlank()) m.copy(number = GroupShareFormat.normalizeNumber(m.number).ifBlank { m.number })
            else m.copy(number = numberForName(ctx, m.name))
        }
}

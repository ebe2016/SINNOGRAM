/*
 * File: GroupInfoLinkActivity.kt
 * Purpose: B12 (IN-186, IN-188) – the door that SVT's button "Open SINNOGRAM" opens.
 * What it does: Answers the link sinnogram://group-info. It only opens WhatsApp group info
 *               (GroupReadActivity) and closes itself. It takes nothing from the link: no name,
 *               no number and no address. The consent screen of WhatsApp group info still comes
 *               first on every visit, so a link alone can never read a group.
 * Created: 2026-12-29 (B12)
 */
package tz.sinnovate.messenger

import android.os.Bundle

class GroupInfoLinkActivity : LookActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // [GroupInfoLink_P001] Open the tool itself, then leave: this screen shows nothing
        GroupReadActivity.open(this)
        finish()
    }
}

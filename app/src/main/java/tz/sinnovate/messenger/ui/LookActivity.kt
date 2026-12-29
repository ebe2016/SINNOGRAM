/*
 * File: LookActivity.kt
 * Purpose: Keep native widgets, dialogs and resource themes aligned with the saved look on Android 8–11.
 * What it does: Applies an app-only configuration context before Activity creation; refreshes a
 *               previously opened activity on resume if the selected appearance has changed.
 *               The same for the style of the top bar (B02), on every Android version.
 *               B17 (SIN-A24): a screen that comes to the front after a search goes to the pressed sentence.
 * Created: 2026-12-25 (SIN-A07 review fix)
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.content.Context
import android.os.Build

open class LookActivity : Activity() {
    private var recreatingForLook = false
    private var appliedMode = Look.MODE_DEVICE
    private var appliedTop = Look.TOP_BLUE

    override fun attachBaseContext(newBase: Context) {
        appliedMode = Prefs(newBase).lookMode
        appliedTop = Prefs(newBase).topStyle
        super.attachBaseContext(Look.themedContext(newBase))
    }

    override fun onResume() {
        super.onResume()
        Look.sync(this)
        SearchLines.land(this)
        if (Build.VERSION.SDK_INT < 31 && !recreatingForLook && !isFinishing && appliedMode != Prefs(this).lookMode) {
            recreatingForLook = true
            recreate()
        }
        // B02: the top bar was changed in Settings while this screen was open behind it
        if (!recreatingForLook && !isFinishing && appliedTop != Prefs(this).topStyle) {
            recreatingForLook = true
            recreate()
        }
    }
}

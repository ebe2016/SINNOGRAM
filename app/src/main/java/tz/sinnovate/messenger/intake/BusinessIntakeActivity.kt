/*
 * File: BusinessIntakeActivity.kt
 * Purpose: SIN-A06 Phase 1 (SIN-ASG-A06-001) – Standalone preview Activity for
 *          Business Registration Intake (fictional data only, live handoff disabled).
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle

class BusinessIntakeActivity : LookActivity() {
    companion object {
        fun open(ctx: Context) {
            ctx.startActivity(
                Intent(ctx, BusinessIntakeActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val c = UiKit.screen(this, "Business registration intake (preview)", onGear = null, onBack = { finish() })
        BusinessIntakeUi.Controller(this).mount(c)
    }
}

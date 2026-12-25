/*
 * File: ImagePickActivity.kt
 * Purpose: Transparent helper Activity to pick an image from the device gallery from any context
 *          (MainActivity, FloatingBubble overlay, or Smart Reply Studio dialog).
 * What it does: Opens Android's ACTION_OPEN_DOCUMENT picker for image files, decodes the chosen bitmap
 *               using ScreenshotTeaching.read() on a background thread, and invokes the caller's callback.
 * Created: 2026-12-20
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast

object ImagePicker {
    private val main = Handler(Looper.getMainLooper())
    @Volatile private var pending: ((Bitmap?) -> Unit)? = null

    fun pick(ctx: Context, onPicked: (Bitmap?) -> Unit) {
        pending = onPicked
        try {
            val intent = Intent(ctx, ImagePickActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            ctx.startActivity(intent)
        } catch (_: Exception) {
            deliver(null)
            main.post {
                Toast.makeText(ctx.applicationContext, "No image picker is available", Toast.LENGTH_SHORT).show()
            }
        }
    }

    internal fun deliver(bitmap: Bitmap?) {
        val cb = pending ?: return
        pending = null
        main.post { cb(bitmap) }
    }
}

class ImagePickActivity : LookActivity() {
    companion object {
        private const val REQ_PICK = 9104
    }

    private var launched = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        overridePendingTransition(0, 0)
        if (!launched) {
            launched = true
            try {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "image/*"
                }
                @Suppress("DEPRECATION")
                startActivityForResult(intent, REQ_PICK)
            } catch (_: Exception) {
                ImagePicker.deliver(null)
                finish()
            }
        }
    }

    @Deprecated("Uses the system document picker from the helper Activity")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri = if (requestCode == REQ_PICK && resultCode == RESULT_OK) data?.data else null
        if (uri == null) {
            ImagePicker.deliver(null)
            finish()
            overridePendingTransition(0, 0)
            return
        }
        val resolver = contentResolver
        Thread {
            val bmp = runCatching { ScreenshotTeaching.read(resolver, uri) }.getOrNull()
            ImagePicker.deliver(bmp)
            runOnUiThread {
                finish()
                overridePendingTransition(0, 0)
            }
        }.start()
    }
}

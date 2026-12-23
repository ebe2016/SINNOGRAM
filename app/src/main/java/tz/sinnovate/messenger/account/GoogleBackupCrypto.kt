/*
 * File: GoogleBackupCrypto.kt
 * Purpose: Protect AI API keys inside the Google-account SINNOGRAM backup.
 * What it does: Encrypts the AI keys JSON with AES-256-GCM. The key is derived with
 *               PBKDF2-HMAC-SHA256 from the Google account id, so the Drive file never
 *               holds plaintext keys. PIN, lock state and the sign-in session are not
 *               part of this blob. Keys are never logged or shown on screen.
 * Created: 2026-12-23
 */
package tz.sinnovate.messenger

import android.util.Base64
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object GoogleBackupCrypto {

    const val VERSION = 1
    const val KDF = "pbkdf2-sha256"
    const val ITERATIONS = 120_000
    const val KEY_BITS = 256
    const val SALT_BYTES = 16
    const val IV_BYTES = 12
    const val TAG_BITS = 128
    const val FIELD = "aiKeysEnc"

    fun encrypt(plainJson: String, accountId: String): JSONObject {
        val id = accountId.trim()
        if (id.isEmpty()) throw IllegalArgumentException("Google account id is missing")
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, derive(id, salt), GCMParameterSpec(TAG_BITS, iv))
        val packed = cipher.doFinal(plainJson.toByteArray(Charsets.UTF_8))
        return JSONObject()
            .put("v", VERSION)
            .put("kdf", KDF)
            .put("iter", ITERATIONS)
            .put("salt", b64(salt))
            .put("iv", b64(iv))
            .put("data", b64(packed))
    }

    fun decrypt(blob: JSONObject, accountId: String): String {
        val id = accountId.trim()
        if (id.isEmpty()) throw IllegalArgumentException("Google account id is missing")
        if (blob.optInt("v", 0) != VERSION) throw IllegalArgumentException("Unknown key backup version")
        if (blob.optString("kdf") != KDF) throw IllegalArgumentException("Unknown key backup lock")
        val iter = blob.optInt("iter", 0)
        if (iter < 10_000) throw IllegalArgumentException("Key backup lock is too weak")
        val salt = unb64(blob.optString("salt"))
        val iv = unb64(blob.optString("iv"))
        val packed = unb64(blob.optString("data"))
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, derive(id, salt, iter), GCMParameterSpec(TAG_BITS, iv))
        return String(cipher.doFinal(packed), Charsets.UTF_8)
    }

    fun derive(accountId: String, salt: ByteArray, iterations: Int = ITERATIONS): SecretKeySpec {
        val spec = PBEKeySpec(accountId.toCharArray(), salt, iterations, KEY_BITS)
        val raw = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(raw, "AES")
    }

    private fun b64(b: ByteArray): String = Base64.encodeToString(b, Base64.NO_WRAP)
    private fun unb64(s: String): ByteArray = Base64.decode(s, Base64.NO_WRAP)
}

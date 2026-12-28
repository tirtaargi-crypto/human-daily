package com.huly.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

internal data class Session(
    val userId: String,
    val email: String,
    val access: String,
    val refresh: String,
    /** Epoch seconds. */
    val expiresAt: Long,
)

/** Tokens are encrypted with a key that never leaves this phone's keystore. */
@Singleton
class SessionStore @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("account", Context.MODE_PRIVATE)

    internal fun session(): Session? {
        val access = prefs.getString("access", null)?.let(::decrypt) ?: return null
        val refresh = prefs.getString("refresh", null)?.let(::decrypt) ?: return null
        return Session(
            prefs.getString("userId", null) ?: return null,
            prefs.getString("email", null).orEmpty(),
            access,
            refresh,
            prefs.getLong("expiresAt", 0),
        )
    }

    internal fun save(session: Session) {
        prefs.edit()
            .putString("userId", session.userId)
            .putString("email", session.email)
            .putString("access", encrypt(session.access))
            .putString("refresh", encrypt(session.refresh))
            .putLong("expiresAt", session.expiresAt)
            .apply()
    }

    fun clear() = prefs.edit().clear().apply()

    /** Server revision this phone last wrote or restored. 0 means unknown. */
    var revision: Long
        get() = prefs.getLong("revision", 0)
        set(value) = prefs.edit().putLong("revision", value).apply()

    /** Id of an upload whose answer has not been seen yet, so a retry can recognise it. */
    var pendingUpload: String?
        get() = prefs.getString("pendingUpload", null)
        set(value) = prefs.edit().putString("pendingUpload", value).apply()

    var lastBackup: Long
        get() = prefs.getLong("lastBackup", 0)
        set(value) = prefs.edit().putLong("lastBackup", value).apply()

    var auto: Boolean
        get() = prefs.getBoolean("auto", false)
        set(value) = prefs.edit().putBoolean("auto", value).apply()

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build(),
        )
        return generator.generateKey()
    }

    private fun encrypt(text: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key()) }
        val bytes = cipher.iv + cipher.doFinal(text.toByteArray())
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    /** Null when the key is gone, for example after preferences were restored onto another phone. */
    private fun decrypt(value: String): String? = runCatching {
        val bytes = Base64.decode(value, Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes, 0, IV_LENGTH))
        String(cipher.doFinal(bytes, IV_LENGTH, bytes.size - IV_LENGTH))
    }.getOrNull()

    private companion object {
        const val ALIAS = "huly.session"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_LENGTH = 12
    }
}

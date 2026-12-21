package com.example.app11.data

import android.annotation.SuppressLint
import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Хранит пароль базы данных.
 *  1) Пароль — случайные 32 байта, создаются один раз при первом запуске.
 *  2) Его шифрует ключ из Android Keystore (AES-GCM): сам ключ из хранилища достать нельзя.
 *  3) В настройках лежит только зашифрованный пароль.
 */
object DbKeyProvider {
    private const val ANDROID_KS = "AndroidKeyStore"
    private const val ALIAS = "app11_db_wrap_key"
    private const val PREFS = "app11_secure"
    private const val PREF_KEY = "db_passphrase"
    private const val TRANSFORM = "AES/GCM/NoPadding"
    private const val TAG = "App11Db"

    // commit(), а не apply(): пароль обязан оказаться на диске раньше, чем создастся база
    @Synchronized
    @SuppressLint("ApplySharedPref")
    fun getPassphrase(context: Context): ByteArray {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return try {
            val wrapKey = getOrCreateWrapKey()
            val saved = prefs.getString(PREF_KEY, null)
            if (saved != null) {
                // Не первый запуск: расшифровываем сохранённый пароль (не перезаписываем его).
                decrypt(wrapKey, Base64.decode(saved, Base64.NO_WRAP))
            } else {
                // Первый запуск: создаём случайный пароль и сохраняем его в зашифрованном виде.
                val raw = ByteArray(32).also { SecureRandom().nextBytes(it) }
                val pass = Base64.encodeToString(raw, Base64.NO_WRAP).toByteArray()
                val blob = Base64.encodeToString(encrypt(wrapKey, pass), Base64.NO_WRAP)
                val committed = prefs.edit().putString(PREF_KEY, blob).commit()
                if (!committed) {
                    Log.e(TAG, "Failed to commit generated db passphrase preference")
                }
                pass
            }
        } catch (e: Throwable) {
            Log.e(TAG, "DbKeyProvider failed: ${e.javaClass.simpleName}: ${e.message}", e)
            throw e
        }
    }

    private fun getOrCreateWrapKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KS).apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KS)
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    /** Результат: 12 байт вектора инициализации + зашифрованные данные. */
    private fun encrypt(key: SecretKey, data: ByteArray): ByteArray {
        val c = Cipher.getInstance(TRANSFORM)
        c.init(Cipher.ENCRYPT_MODE, key)
        return c.iv + c.doFinal(data)
    }

    private fun decrypt(key: SecretKey, blob: ByteArray): ByteArray {
        val iv = blob.copyOfRange(0, 12)
        val data = blob.copyOfRange(12, blob.size)
        val c = Cipher.getInstance(TRANSFORM)
        c.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return c.doFinal(data)
    }
}

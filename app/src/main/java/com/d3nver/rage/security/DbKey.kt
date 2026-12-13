package com.d3nver.rage.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Makes and keeps the database password.
 *
 * 1. On first launch we make 32 random bytes: that is the database password.
 * 2. We encrypt those bytes with an AES key that lives inside the Android Keystore
 *    (hardware-backed on your phone, it can never be copied out).
 * 3. Only the encrypted version is saved in app-private storage.
 */
object DbKey {
    private const val KEYSTORE = "AndroidKeyStore"
    private const val ALIAS = "rage_db_key_wrapper"
    private const val PREFS = "rage_keys"
    private const val PREF_KEY = "db_key"
    private const val IV_SIZE = 12

    fun getOrCreate(context: Context): ByteArray {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val wrapper = wrapperKey()
        val stored = prefs.getString(PREF_KEY, null)

        if (stored != null) {
            val bytes = Base64.decode(stored, Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                wrapper,
                GCMParameterSpec(128, bytes.copyOfRange(0, IV_SIZE)),
            )
            return cipher.doFinal(bytes.copyOfRange(IV_SIZE, bytes.size))
        }

        val raw = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, wrapper)
        val sealed = cipher.iv + cipher.doFinal(raw)
        prefs.edit().putString(PREF_KEY, Base64.encodeToString(sealed, Base64.NO_WRAP)).commit()
        return raw
    }

    private fun wrapperKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }
}

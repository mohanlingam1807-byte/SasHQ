package com.mohan.sashq.features.sastralogin.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class SastraCredentials(
    val registerNumber: String,
    val password: String
)

class SastraCredentialStore(context: Context) {

    private val preferences = context.applicationContext
        .getSharedPreferences(
            "sashtra_secure_credentials",
            Context.MODE_PRIVATE
        )

    companion object {
        private const val KEY_ALIAS = "SasHQ_SASTRA_KEY"
        private const val DATA_KEY = "encrypted_credentials"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }

    private fun getSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore")
        keyStore.load(null)

        val existingKey = keyStore.getKey(KEY_ALIAS, null)
        if (existingKey is SecretKey) return existingKey

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        )

        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or
                    KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(
                    KeyProperties.ENCRYPTION_PADDING_NONE
                )
                .setRandomizedEncryptionRequired(true)
                .build()
        )

        return generator.generateKey()
    }

    fun save(credentials: SastraCredentials) {
        val json = JSONObject().apply {
            put("registerNumber", credentials.registerNumber)
            put("password", credentials.password)
        }.toString()

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getSecretKey())

        val encrypted = cipher.doFinal(
            json.toByteArray(Charsets.UTF_8)
        )

        val iv = cipher.iv

        val storedValue = Base64.encodeToString(
            iv + encrypted,
            Base64.NO_WRAP
        )

        preferences.edit()
            .putString(DATA_KEY, storedValue)
            .apply()
    }

    fun load(): SastraCredentials? {
        return try {
            val storedValue = preferences.getString(DATA_KEY, null)
                ?: return null

            val combined = Base64.decode(
                storedValue,
                Base64.NO_WRAP
            )

            val iv = combined.copyOfRange(0, 12)
            val encrypted = combined.copyOfRange(12, combined.size)

            val cipher = Cipher.getInstance(TRANSFORMATION)

            cipher.init(
                Cipher.DECRYPT_MODE,
                getSecretKey(),
                GCMParameterSpec(128, iv)
            )

            val decrypted = cipher.doFinal(encrypted)

            val json = JSONObject(
                String(decrypted, Charsets.UTF_8)
            )

            SastraCredentials(
                registerNumber = json.getString("registerNumber"),
                password = json.getString("password")
            )
        } catch (_: Exception) {
            null
        }
    }

    fun clear() {
        preferences.edit()
            .remove(DATA_KEY)
            .apply()
    }
}
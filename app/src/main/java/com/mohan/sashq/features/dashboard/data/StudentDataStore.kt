
package com.mohan.sashq.features.dashboard.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.mohan.sashq.features.dashboard.models.DashboardStudent
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Secure local storage for retrieved SASTRA student data.
 *
 * Uses Android Keystore and AES/GCM encryption.
 *
 * Stored information:
 * - Student name
 * - Degree
 * - Semester
 * - Last successful update timestamp
 */
class StudentDataStore(context: Context) {

    private val preferences = context.applicationContext
        .getSharedPreferences(
            "sashq_secure_student_data",
            Context.MODE_PRIVATE
        )

    companion object {
        private const val KEY_ALIAS = "SasHQ_STUDENT_DATA_KEY"
        private const val DATA_KEY = "encrypted_student_data"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val IV_LENGTH = 12
    }

    // --------------------------------------------------
    // ANDROID KEYSTORE
    // --------------------------------------------------

    private fun getSecretKey(): SecretKey {

        val keyStore = KeyStore.getInstance("AndroidKeyStore")
        keyStore.load(null)

        val existingKey = keyStore.getKey(KEY_ALIAS, null)

        if (existingKey is SecretKey) {
            return existingKey
        }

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
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
        )

        return generator.generateKey()
    }

    // --------------------------------------------------
    // ENCRYPT AND SAVE STUDENT DATA
    // --------------------------------------------------

    fun saveStudent(student: DashboardStudent) {

        val json = JSONObject().apply {
            put("name", student.name)
            put("degree", student.degree)
            put("semester", student.semester)
            put("lastUpdated", System.currentTimeMillis())
        }.toString()

        val cipher = Cipher.getInstance(TRANSFORMATION)

        cipher.init(
            Cipher.ENCRYPT_MODE,
            getSecretKey()
        )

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

    // --------------------------------------------------
    // DECRYPT AND RETRIEVE STUDENT DATA
    // --------------------------------------------------

    fun getStudent(): DashboardStudent? {

        return try {

            val storedValue = preferences.getString(
                DATA_KEY,
                null
            ) ?: return null

            val combined = Base64.decode(
                storedValue,
                Base64.NO_WRAP
            )

            if (combined.size <= IV_LENGTH) {
                return null
            }

            val iv = combined.copyOfRange(
                0,
                IV_LENGTH
            )

            val encrypted = combined.copyOfRange(
                IV_LENGTH,
                combined.size
            )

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

            DashboardStudent(
                name = json.getString("name"),
                degree = json.getString("degree"),
                semester = json.getString("semester")
            )

        } catch (e: Exception) {

            null
        }
    }

    // --------------------------------------------------
    // LAST SUCCESSFUL UPDATE
    // --------------------------------------------------

    fun getLastUpdated(): Long {

        return try {

            val storedValue = preferences.getString(
                DATA_KEY,
                null
            ) ?: return 0L

            val combined = Base64.decode(
                storedValue,
                Base64.NO_WRAP
            )

            if (combined.size <= IV_LENGTH) {
                return 0L
            }

            val iv = combined.copyOfRange(
                0,
                IV_LENGTH
            )

            val encrypted = combined.copyOfRange(
                IV_LENGTH,
                combined.size
            )

            val cipher = Cipher.getInstance(TRANSFORMATION)

            cipher.init(
                Cipher.DECRYPT_MODE,
                getSecretKey(),
                GCMParameterSpec(128, iv)
            )

            val decrypted = cipher.doFinal(encrypted)

            JSONObject(
                String(decrypted, Charsets.UTF_8)
            ).optLong("lastUpdated", 0L)

        } catch (e: Exception) {

            0L
        }
    }

    // --------------------------------------------------
    // CHECK STORED DATA
    // --------------------------------------------------

    fun hasStudentData(): Boolean {
        return getStudent() != null
    }

    // --------------------------------------------------
    // CLEAR STORED DATA
    // --------------------------------------------------

    fun clearStudentData() {

        preferences.edit()
            .remove(DATA_KEY)
            .apply()
    }
}

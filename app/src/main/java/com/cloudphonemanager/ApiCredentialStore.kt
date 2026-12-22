package com.cloudphonemanager

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class ApiCredentials(val accessKey: String, val secretKey: String)

class ApiCredentialStore(context: Context) {
    private val prefs = context.getSharedPreferences("api_credentials", Context.MODE_PRIVATE)
    private val alias = "cloud_phone_manager_api_key"

    fun load(providerId: String = "vmos"): ApiCredentials? {
        val packed = prefs.getString(providerId, null) ?: return null
        return try {
            val bytes = Base64.decode(packed, Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getKey(), GCMParameterSpec(128, bytes.copyOfRange(0, 12)))
            val raw = String(cipher.doFinal(bytes.copyOfRange(12, bytes.size)), Charsets.UTF_8)
            val split = raw.split("\n", limit = 2)
            if (split.size == 2 && split[0].isNotBlank() && split[1].isNotBlank())
                ApiCredentials(split[0], split[1]) else null
        } catch (_: Exception) { null }
    }

    fun save(credentials: ApiCredentials, providerId: String = "vmos") {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getKey())
        val encrypted = cipher.iv + cipher.doFinal(
            (credentials.accessKey + "\n" + credentials.secretKey).toByteArray(Charsets.UTF_8)
        )
        prefs.edit().putString(providerId, Base64.encodeToString(encrypted, Base64.NO_WRAP)).apply()
    }

    fun clear(providerId: String = "vmos") { prefs.edit().remove(providerId).apply() }

    private fun getKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(alias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(
            alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true).build())
        return generator.generateKey()
    }
}

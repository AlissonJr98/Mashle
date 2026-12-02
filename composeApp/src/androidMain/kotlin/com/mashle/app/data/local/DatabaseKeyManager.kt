package com.mashle.app.data.local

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
 * Gerencia a chave criptográfica do banco SQLCipher usando o Android Keystore.
 *
 * SEGURANÇA:
 * 1) Nenhuma senha ou chave fica escrita no código-fonte.
 * 2) Uma chave mestra AES-256-GCM é gerada dentro do cofre seguro do aparelho (Android Keystore)
 *    e nunca sai dele.
 * 3) Geramos 32 bytes aleatórios (256 bits) com SecureRandom para o SQLCipher, criptografamos
 *    esses bytes com a chave do Keystore e guardamos apenas o texto cifrado + IV localmente.
 * 4) Nenhum valor sensível é impresso em logs.
 */
internal class DatabaseKeyManager(
    private val context: Context
) {

    fun getOrCreatePassphrase(): ByteArray {
        val prefs = context.getSharedPreferences(KEY_PREFS_NAME, Context.MODE_PRIVATE)
        val encodedCiphertext = prefs.getString(KEY_CIPHERTEXT, null)
        val encodedIv = prefs.getString(KEY_IV, null)

        if (encodedCiphertext != null && encodedIv != null) {
            val ciphertext = Base64.decode(encodedCiphertext, Base64.NO_WRAP)
            val iv = Base64.decode(encodedIv, Base64.NO_WRAP)
            return decryptWithKeystore(ciphertext, iv)
        }

        // Primeiro acesso: cria uma senha aleatória forte de 256 bits (32 bytes)
        val rawPassphrase = ByteArray(PASSPHRASE_SIZE_BYTES).also { SecureRandom().nextBytes(it) }
        val (ciphertext, iv) = encryptWithKeystore(rawPassphrase)

        prefs.edit()
            .putString(KEY_CIPHERTEXT, Base64.encodeToString(ciphertext, Base64.NO_WRAP))
            .putString(KEY_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
            .apply()

        return rawPassphrase
    }

    private fun getOrCreateMasterKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existingKey = keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey
        if (existingKey != null) return existingKey

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        val spec = KeyGenParameterSpec.Builder(
            KEYSTORE_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()

        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encryptWithKeystore(plainBytes: ByteArray): Pair<ByteArray, ByteArray> {
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateMasterKey())
        val encrypted = cipher.doFinal(plainBytes)
        return encrypted to cipher.iv
    }

    private fun decryptWithKeystore(ciphertext: ByteArray, iv: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        val spec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateMasterKey(), spec)
        return cipher.doFinal(ciphertext)
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEYSTORE_ALIAS = "mashle_db_master_key_v1"
        const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_TAG_LENGTH_BITS = 128
        const val PASSPHRASE_SIZE_BYTES = 32
        const val KEY_PREFS_NAME = "mashle_keystore_vault"
        const val KEY_CIPHERTEXT = "db_key_ct"
        const val KEY_IV = "db_key_iv"
    }
}

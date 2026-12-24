package tokenmonitor.mobile.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.ProviderException
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts the hub secret with an AES-256-GCM key that never leaves the Android Keystore (AGENTS.md section 7).
 * The key needs no user authentication, so widgets and live mode can read the secret while the screen is locked.
 */
class SecretCipher(private val alias: String = DEFAULT_ALIAS) {
    fun encrypt(plaintext: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        cipher.updateAAD(AAD)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(byteArrayOf(FORMAT_VERSION, iv.size.toByte()) + iv + ciphertext)
    }

    /** Null when the value is malformed, was tampered with, or the key is gone (the user must enter it again). */
    fun decrypt(encoded: String): String? = try {
        val bytes = Base64.getDecoder().decode(encoded)
        require(bytes.size > HEADER_SIZE && bytes[0] == FORMAT_VERSION)
        val ivSize = bytes[1].toInt()
        require(bytes.size > HEADER_SIZE + ivSize)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val iv = bytes.copyOfRange(HEADER_SIZE, HEADER_SIZE + ivSize)
        cipher.init(Cipher.DECRYPT_MODE, existingKey() ?: return null, GCMParameterSpec(TAG_BITS, iv))
        cipher.updateAAD(AAD)
        String(cipher.doFinal(bytes, HEADER_SIZE + ivSize, bytes.size - HEADER_SIZE - ivSize), Charsets.UTF_8)
    } catch (_: GeneralSecurityException) {
        null
    } catch (_: ProviderException) {
        // How the Keystore reports that it is busy or broken; unchecked, it would take the app down with it.
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    fun deleteKey() {
        keyStore().deleteEntry(alias)
    }

    private fun keyStore(): KeyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }

    private fun existingKey(): SecretKey? = keyStore().getKey(alias, null) as? SecretKey

    private fun key(): SecretKey = existingKey() ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        .apply {
            init(
                KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(KEY_BITS)
                    .build(),
            )
        }
        .generateKey()

    private companion object {
        const val DEFAULT_ALIAS = "hub-secret-v1"
        const val KEYSTORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val KEY_BITS = 256
        const val TAG_BITS = 128
        const val FORMAT_VERSION: Byte = 1
        const val HEADER_SIZE = 2

        // Binds the ciphertext to its purpose so it cannot be swapped with another value encrypted by the same key.
        val AAD = "tokenmonitor.mobile/hub-secret".toByteArray(Charsets.UTF_8)
    }
}

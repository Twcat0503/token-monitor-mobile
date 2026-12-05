package tokenmonitor.mobile.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Base64
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

@RunWith(AndroidJUnit4::class)
class SecretCipherTest {
    private val cipher = SecretCipher(alias = "test-secret-cipher")

    @After
    fun deleteKey() = cipher.deleteKey()

    @Test
    fun roundTripsAndNeverStoresPlaintext() {
        val encrypted = cipher.encrypt("synthetic-secret")

        assertEquals("synthetic-secret", cipher.decrypt(encrypted))
        assertFalse("synthetic-secret" in String(Base64.getDecoder().decode(encrypted), Charsets.ISO_8859_1))
    }

    @Test
    fun usesAFreshIvForEveryEncryption() {
        assertNotEquals(cipher.encrypt("same"), cipher.encrypt("same"))
    }

    @Test
    fun rejectsTamperedOrMalformedValues() {
        val bytes = Base64.getDecoder().decode(cipher.encrypt("synthetic-secret"))
        bytes[bytes.size - 1] = (bytes[bytes.size - 1].toInt() xor 1).toByte()

        assertNull(cipher.decrypt(Base64.getEncoder().encodeToString(bytes)))
        assertNull(cipher.decrypt("not base64 !"))
        assertNull(cipher.decrypt(""))
    }

    @Test
    fun valuesBecomeUnreadableWhenTheKeyIsDeleted() {
        val encrypted = cipher.encrypt("synthetic-secret")
        cipher.deleteKey()

        assertNull(cipher.decrypt(encrypted))
    }
}

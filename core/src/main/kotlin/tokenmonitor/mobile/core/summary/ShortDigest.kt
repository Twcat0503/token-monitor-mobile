package tokenmonitor.mobile.core.summary

import java.security.MessageDigest

/** A one-way digest, just long enough to tell one user's accounts or computers apart. */
internal object ShortDigest {
    private const val CHARS = 16

    fun of(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }
        .take(CHARS)
}

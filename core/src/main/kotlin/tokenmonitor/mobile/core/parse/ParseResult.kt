package tokenmonitor.mobile.core.parse

sealed interface ParseResult<out T> {
    data class Success<T>(val value: T) : ParseResult<T>

    /** The body is not a JSON object, so nothing could be read. [reason] never contains body content. */
    data class Malformed(val reason: String) : ParseResult<Nothing>
}

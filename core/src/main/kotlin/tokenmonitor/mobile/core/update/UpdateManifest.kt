package tokenmonitor.mobile.core.update

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import tokenmonitor.mobile.core.parse.long
import tokenmonitor.mobile.core.parse.obj
import tokenmonitor.mobile.core.parse.string

/** What a release says about itself in `update.json` (ADR-0009). Everything but [notes] was checked when read. */
data class UpdateManifest(
    val versionCode: Long,
    val versionName: String,
    val minSdk: Int,
    val apkName: String,
    val apkBytes: Long,
    /** Lowercase hexadecimal. */
    val sha256: String,
    /** By language tag, `en` and `zh-TW`. */
    val notes: Map<String, String>,
) {
    fun notesIn(languageTag: String): String? = notes[languageTag] ?: notes[FALLBACK_LANGUAGE]

    companion object {
        /**
         * Null unless the whole file makes sense. Unlike the hub's data nothing here is optional: an update that is
         * only half described must not be offered. A later format is refused too, because its fields may mean
         * something else.
         */
        fun parse(body: String): UpdateManifest? = try {
            (Json.parseToJsonElement(body) as? JsonObject)
                ?.takeIf { it.long("format") == FORMAT }
                ?.let(::read)
                ?.takeIf { it.isSound() }
        } catch (_: IllegalArgumentException) {
            // Not JSON, or a field is missing.
            null
        }

        private fun read(json: JsonObject): UpdateManifest {
            val apk = requireNotNull(json.obj("apk"))
            val notes = json.obj("notes")
            return UpdateManifest(
                versionCode = requireNotNull(json.long("versionCode")),
                versionName = requireNotNull(json.string("versionName")),
                minSdk = requireNotNull(json.long("minSdk")?.takeIf { it in 1..Int.MAX_VALUE }).toInt(),
                apkName = requireNotNull(apk.string("name")),
                apkBytes = requireNotNull(apk.long("bytes")),
                sha256 = requireNotNull(apk.string("sha256")).lowercase(),
                notes = buildMap { notes?.keys?.forEach { tag -> notes.string(tag)?.let { put(tag, it.trim()) } } },
            )
        }

        private fun UpdateManifest.isSound(): Boolean = versionCode > 0 &&
            VERSION.matches(versionName) &&
            FILE_NAME.matches(apkName) &&
            apkBytes in 1..MAX_APK_BYTES &&
            SHA256.matches(sha256)

        private const val FORMAT = 1L
        private const val FALLBACK_LANGUAGE = "en"

        /** Many times the size of the app; a larger file is not an update of it. */
        private const val MAX_APK_BYTES = 100L * 1024 * 1024

        // Both become part of an address, so nothing that could change its path is allowed.
        private val VERSION = Regex("""\d{1,5}\.\d{1,5}\.\d{1,5}(-[0-9A-Za-z]+(\.[0-9A-Za-z]+)*)?""")
        private val FILE_NAME = Regex("""[0-9A-Za-z][0-9A-Za-z._-]{0,99}\.apk""")
        private val SHA256 = Regex("[0-9a-f]{64}")
    }
}

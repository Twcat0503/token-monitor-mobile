package tokenmonitor.mobile.core.model

import java.time.Instant

/** `GET /api/health`. Every field is optional on the wire; `null` means the hub did not send it. */
data class HubHealth(
    val ok: Boolean?,
    val role: String?,
    val runtime: String?,
    val deployment: String?,
    val build: HubBuild,
    val deviceCount: Long?,
    val secretRequired: Boolean?,
    val now: Instant?,
)

/** `hubBuild` metadata: absent means a legacy hub, present but malformed means unrecognized. */
sealed interface HubBuild {
    data object Legacy : HubBuild

    data object Unrecognized : HubBuild

    data class Known(
        val schemaVersion: Long,
        val coreRevision: Long,
        val runtime: String?,
        val runtimeRevision: Long?,
    ) : HubBuild
}

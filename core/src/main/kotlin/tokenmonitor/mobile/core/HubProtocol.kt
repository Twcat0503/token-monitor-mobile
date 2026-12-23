package tokenmonitor.mobile.core

/** Hub HTTP protocol constants. Reference: docs/research/hub-api.md. */
object HubProtocol {
    const val AUTHORIZATION_HEADER = "Authorization"
    const val STREAM_VERSION_HEADER = "x-token-monitor-stream"
    const val STREAM_VERSION = 4

    /** The only endpoints the app may call, always with GET (AGENTS.md § 5). */
    enum class Endpoint(val path: String) {
        HEALTH("/api/health"),
        STATS("/api/stats"),
        STATS_STREAM("/api/stats/stream"),
        HISTORY("/api/history"),
        DEVICES("/api/devices"),
        SUBSCRIPTIONS("/api/subscriptions"),

        /** The computers' shared model names; the hub also takes writes here, which the app never sends (ADR-0010). */
        MODEL_ALIASES("/api/sync/settings/modelAliases"),
    }

    fun bearer(secret: String): String = "Bearer $secret"
}

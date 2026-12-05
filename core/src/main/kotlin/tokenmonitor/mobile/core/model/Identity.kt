package tokenmonitor.mobile.core.model

/**
 * A value that identifies a person, account or machine (device id, hostname, account hash).
 * The UI may show it; `toString()` never does, so it cannot leak into logs by accident (ADR-0005).
 */
@JvmInline
value class Identity(val value: String) {
    override fun toString(): String = "Identity(<redacted>)"
}

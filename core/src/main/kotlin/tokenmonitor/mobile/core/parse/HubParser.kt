package tokenmonitor.mobile.core.parse

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import tokenmonitor.mobile.core.model.ComponentMaps
import tokenmonitor.mobile.core.model.DeviceSummary
import tokenmonitor.mobile.core.model.HubBuild
import tokenmonitor.mobile.core.model.HubHealth
import tokenmonitor.mobile.core.model.Identity
import tokenmonitor.mobile.core.model.LimitWindow
import tokenmonitor.mobile.core.model.Limits
import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.model.Periods
import tokenmonitor.mobile.core.model.ProviderLimit
import tokenmonitor.mobile.core.model.StatsSnapshot

/** Tolerant readers for hub responses. Unknown fields are ignored; see docs/research/hub-api.md. */
object HubParser {
    fun parseHealth(body: String): ParseResult<HubHealth> = parseObject(body) { health(it) }

    fun parseStats(body: String): ParseResult<StatsSnapshot> = parseObject(body) { stats(it) }

    /** The `error` code of an error body such as `{"error":"unauthorized"}`, or null. */
    fun parseErrorCode(body: String): String? {
        val result = parseObject(body) { it.string("error") }
        return (result as? ParseResult.Success)?.value
    }

    /** For callers that already hold the JSON tree, such as stream events carrying a `stats` object. */
    internal fun stats(json: JsonObject): StatsSnapshot = StatsSnapshot(
        updatedAt = json.instant("updatedAt"),
        staleAfterMs = json.long("staleAfterMs"),
        periods = json.obj("periods")?.let(::periods) ?: Periods(null, null, null),
        limits = json.obj("limits")?.let(::limits),
        devices = json.array("devices")?.objects(::device),
    )

    private fun <T> parseObject(body: String, read: (JsonObject) -> T): ParseResult<T> {
        val element = try {
            Json.parseToJsonElement(body)
        } catch (_: SerializationException) {
            null
        }
        return when (element) {
            null -> ParseResult.Malformed("not JSON")
            is JsonObject -> ParseResult.Success(read(element))
            else -> ParseResult.Malformed("not a JSON object")
        }
    }

    private fun health(json: JsonObject) = HubHealth(
        ok = json.boolean("ok"),
        role = json.string("role"),
        runtime = json.string("runtime"),
        deployment = json.string("deployment"),
        build = build(json),
        deviceCount = json.long("deviceCount"),
        secretRequired = json.boolean("secretRequired"),
        now = json.instant("now"),
    )

    private fun build(health: JsonObject): HubBuild {
        val json = health.obj("hubBuild")
        val schemaVersion = json?.long("schemaVersion")
        val coreRevision = json?.long("coreRevision")
        return when {
            !health.containsKey("hubBuild") -> HubBuild.Legacy

            json == null || schemaVersion == null || coreRevision == null -> HubBuild.Unrecognized

            else -> HubBuild.Known(
                schemaVersion = schemaVersion,
                coreRevision = coreRevision,
                runtime = json.string("runtime"),
                runtimeRevision = json.long("runtimeRevision"),
            )
        }
    }

    private fun periods(json: JsonObject) = Periods(
        today = json.obj("today")?.let(::period),
        month = json.obj("month")?.let(::period),
        allTime = json.obj("allTime")?.let(::period),
    )

    private fun period(json: JsonObject) = PeriodSummary(
        totalTokens = json.long("totalTokens"),
        costUsd = json.double("costUsd"),
        outputTokens = json.long("outputTokens"),
        cacheReadTokens = json.long("cacheReadTokens"),
        cacheWriteTokens = json.long("cacheWriteTokens"),
        clients = json.longMap("clients"),
        clientCosts = json.doubleMap("clientCosts"),
        models = json.longMap("models"),
        modelCosts = json.doubleMap("modelCosts"),
        unclassifiedTokens = json.long("unclassifiedTokens"),
        tokenComponentsExact = json.obj("capabilities")?.boolean("tokenComponents"),
        clientComponents = components(json, "client"),
        modelComponents = components(json, "model"),
        clientModels = json.nested("clientModels") { longMap(it) },
        clientModelCosts = json.nested("clientModelCosts") { doubleMap(it) },
    )

    /** `clientCacheReads` and its siblings for [prefix] `client`, `modelCacheReads` and so on for `model`. */
    private fun components(json: JsonObject, prefix: String): ComponentMaps? {
        val maps = ComponentMaps(
            cacheRead = json.longMap("${prefix}CacheReads"),
            cacheWrite = json.longMap("${prefix}CacheWrites"),
            output = json.longMap("${prefix}Outputs"),
            unclassified = json.longMap("${prefix}UnclassifiedTokens"),
        )
        val any = listOf(maps.cacheRead, maps.cacheWrite, maps.output, maps.unclassified).any { it != null }
        return maps.takeIf { any }
    }

    private fun limits(json: JsonObject) = Limits(
        updatedAt = json.instant("updatedAt"),
        providers = json.array("providers")?.objects(::provider),
    )

    private fun provider(json: JsonObject) = ProviderLimit(
        provider = json.string("provider"),
        accountKey = json.string("accountKey")?.let(::Identity),
        planLabel = json.string("planLabel"),
        status = json.string("status"),
        stale = json.boolean("stale"),
        updatedAt = json.instant("updatedAt"),
        windows = json.array("windows")?.objects(::window),
        accountLabel = json.string("accountLabel")?.let(::Identity),
        accountName = json.string("accountName")?.let(::Identity),
        accountEmail = json.string("accountEmail")?.let(::Identity),
    )

    private fun window(json: JsonObject) = LimitWindow(
        kind = json.string("kind"),
        label = json.string("label"),
        metric = json.string("metric"),
        usedPercent = json.double("usedPercent"),
        remainingPercent = json.double("remainingPercent"),
        used = json.double("used"),
        limit = json.double("limit"),
        remaining = json.double("remaining"),
        currency = json.string("currency"),
        showMeter = json.boolean("showMeter"),
        additional = json.boolean("additional"),
        resetsAt = json.instant("resetsAt"),
        windowMinutes = json.long("windowMinutes"),
        boundaryKind = json.string("boundaryKind"),
    )

    private fun device(json: JsonObject) = DeviceSummary(
        deviceId = json.string("deviceId")?.let(::Identity),
        hostname = json.string("hostname")?.let(::Identity),
        displayName = json.string("displayName")?.let(::Identity),
        deviceKind = json.string("deviceKind"),
        platform = json.string("platform"),
        osName = json.string("osName"),
        osVersion = json.string("osVersion"),
        updatedAt = json.instant("updatedAt"),
        receivedAt = json.instant("receivedAt"),
        ageMs = json.long("ageMs"),
        stale = json.boolean("stale"),
        periods = json.obj("periods")?.let(::periods),
    )
}

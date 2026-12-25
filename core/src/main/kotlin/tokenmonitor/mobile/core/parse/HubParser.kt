package tokenmonitor.mobile.core.parse

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import tokenmonitor.mobile.core.model.Breakdowns
import tokenmonitor.mobile.core.model.ComponentMaps
import tokenmonitor.mobile.core.model.CreditGrant
import tokenmonitor.mobile.core.model.DeviceSummary
import tokenmonitor.mobile.core.model.History
import tokenmonitor.mobile.core.model.HubBuild
import tokenmonitor.mobile.core.model.HubHealth
import tokenmonitor.mobile.core.model.Identity
import tokenmonitor.mobile.core.model.LimitWindow
import tokenmonitor.mobile.core.model.Limits
import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.model.Periods
import tokenmonitor.mobile.core.model.ProjectSummary
import tokenmonitor.mobile.core.model.ProviderBalance
import tokenmonitor.mobile.core.model.ProviderLimit
import tokenmonitor.mobile.core.model.SessionSummary
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.model.SubscriptionList
import tokenmonitor.mobile.core.model.TimedCounters
import tokenmonitor.mobile.core.names.SharedModelNames

/** Tolerant readers for hub responses. Unknown fields are ignored; see docs/research/hub-api.md. */
object HubParser {
    fun parseHealth(body: String): ParseResult<HubHealth> = parseObject(body) { health(it) }

    fun parseStats(body: String): ParseResult<StatsSnapshot> = parseObject(body) { stats(it) }

    fun parseHistory(body: String): ParseResult<History> = parseObject(body) { HistoryReading.history(it) }

    fun parseSubscriptions(body: String): ParseResult<SubscriptionList> =
        parseObject(body) { SubscriptionReading.list(it) }

    fun parseModelNames(body: String): ParseResult<SharedModelNames> =
        parseObject(body) { ModelNamesReading.shared(it) }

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
        breakdowns = breakdowns(json),
        historyRevision = json.string("historyRevision"),
        subscriptionsUpdatedAt = json.string("subscriptionsUpdatedAt"),
        modelNamesRevision = json.obj("syncSettingsRevisions")?.long("modelAliases"),
    )

    private fun breakdowns(json: JsonObject): Breakdowns? = Breakdowns(
        projectsIncomplete = json.boolean("projectsIncomplete"),
        periodProjectsOmitted = json.longMap("periodProjectsOmitted"),
        sessionDetailsOmitted = json.longMap("sessionDetailsOmitted"),
    ).takeIf { it.projectsIncomplete != null || it.periodProjectsOmitted != null || it.sessionDetailsOmitted != null }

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
        projects = json.objectMap("projects") { _, value -> project(value) },
        sessions = json.objectMap("sessions", ::session),
        throughput = counters(json),
        throughputReported = json.obj("capabilities")?.boolean("throughput"),
        modelThroughput = json.objectMap("modelThroughput") { _, value -> counters(value) },
    )

    /** Null when the object carries none of the three counters. */
    private fun counters(json: JsonObject): TimedCounters? = TimedCounters(
        timedTokens = json.long("timedTokens"),
        timedOutputTokens = json.long("timedOutputTokens"),
        timedDurationMs = json.long("timedDurationMs"),
    ).takeIf { it.timedTokens != null || it.timedOutputTokens != null || it.timedDurationMs != null }

    private fun project(json: JsonObject) = ProjectSummary(
        label = json.string("label")?.let(::Identity),
        tokens = json.long("tokens"),
        costUsd = json.double("costUsd"),
        clients = json.longMap("clients"),
        models = json.longMap("models"),
    )

    /** [key] is `client:sessionId`; its client stands in when the session itself does not name one. */
    private fun session(key: String, json: JsonObject) = SessionSummary(
        client = json.string("client") ?: key.substringBefore(':', "").ifEmpty { null },
        title = json.string("title")?.let(::Identity),
        projectLabel = json.string("projectLabel")?.let(::Identity),
        totalTokens = json.long("totalTokens"),
        costUsd = json.double("costUsd"),
        inputTokens = json.long("inputTokens"),
        outputTokens = json.long("outputTokens"),
        cacheReadTokens = json.long("cacheReadTokens"),
        cacheWriteTokens = json.long("cacheWriteTokens"),
        messageCount = json.long("messageCount"),
        startedAt = json.instant("startedAt"),
        lastUsedAt = json.instant("lastUsedAt"),
        contextTokens = json.long("contextTokens"),
        contextWindow = json.long("contextWindow"),
        models = json.longMap("models"),
        modelCosts = json.doubleMap("modelCosts"),
        latestModel = json.string("latestModel"),
        parentSessionId = json.string("parentSessionId"),
        parentClient = json.string("parentClient"),
        sessionKind = json.string("sessionKind"),
        turnEnded = json.boolean("turnEnded"),
        waitingForInput = json.boolean("waitingForInput"),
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
        balance = json.obj("balance")?.let(::balance),
        webAccountKey = json.string("webAccountKey")?.let(::Identity),
        accountKeyAliases = json.array("accountKeyAliases")?.mapNotNull { (it as? JsonPrimitive)?.identity() },
    )

    private fun balance(json: JsonObject) = ProviderBalance(
        amount = json.double("amount"),
        currency = json.string("currency"),
        todaySpend = json.double("todaySpend"),
        weekSpend = json.double("weekSpend"),
        monthSpend = json.double("monthSpend"),
        allTimeSpend = json.double("allTimeSpend"),
        grants = json.array("tranches")?.objects { grant ->
            CreditGrant(grant.double("amount"), grant.string("currency"), grant.instant("expiresAt"))
        },
    )

    private fun JsonPrimitive.identity(): Identity? = takeIf { it.isString }?.content?.let(::Identity)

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

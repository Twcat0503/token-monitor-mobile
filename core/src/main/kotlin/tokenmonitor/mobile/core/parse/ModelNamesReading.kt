package tokenmonitor.mobile.core.parse

import kotlinx.serialization.json.JsonObject
import tokenmonitor.mobile.core.names.ModelGrouping
import tokenmonitor.mobile.core.names.SharedModelNames

/** Reads `GET /api/sync/settings/modelAliases`; `value` is null until a computer shares its names. */
internal object ModelNamesReading {
    fun shared(json: JsonObject): SharedModelNames {
        val value = json.obj("value")
        val aliases = value?.obj("modelAliases")
        return SharedModelNames(
            revision = json.long("revision") ?: 0,
            aliases = buildMap { aliases?.keys?.forEach { alias -> aliases.string(alias)?.let { put(alias, it) } } },
            grouping = when (value?.string("modelAliasGrouping")?.trim()?.lowercase()) {
                "duplicates" -> ModelGrouping.Duplicates
                "prefix" -> ModelGrouping.Prefix
                else -> ModelGrouping.Off
            },
        )
    }
}

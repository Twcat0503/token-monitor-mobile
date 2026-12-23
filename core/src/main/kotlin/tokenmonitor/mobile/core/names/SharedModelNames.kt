package tokenmonitor.mobile.core.names

/** How far different spellings of one model are put together without an alias naming them. */
enum class ModelGrouping {
    Off,

    /** Only names that occur in two or more spellings, such as `claude-opus-5` and `anthropic/claude-opus-5`. */
    Duplicates,

    /** Every name, so the provider before the `/` is gone everywhere. */
    Prefix,
}

/**
 * The model names the user's computers share through the hub (docs/research/hub-api.md, "Model names"): [aliases]
 * map a reported name to the one to show. [revision] `0` means nothing was ever shared.
 */
data class SharedModelNames(val revision: Long, val aliases: Map<String, String>, val grouping: ModelGrouping)

/** Which names the phone shows models under (Settings → Display). */
enum class ModelNames {
    /** As the user's computers do, when they share their names through the hub. */
    AsHub,
    MergeDuplicates,
    StripPrefix,

    /** Every name as the tools reported it. */
    AsReported,
}

/** The aliases and grouping to apply; shared aliases hold for every choice but [ModelNames.AsReported]. */
data class NameRules(val aliases: Map<String, String>, val grouping: ModelGrouping) {
    companion object {
        /** Null when names stay as reported. */
        fun of(choice: ModelNames, shared: SharedModelNames?): NameRules? {
            val grouping = when (choice) {
                ModelNames.AsReported -> return null
                ModelNames.AsHub -> shared?.grouping ?: ModelGrouping.Off
                ModelNames.MergeDuplicates -> ModelGrouping.Duplicates
                ModelNames.StripPrefix -> ModelGrouping.Prefix
            }
            val aliases = shared?.aliases.orEmpty()
            return NameRules(aliases, grouping).takeUnless { grouping == ModelGrouping.Off && aliases.isEmpty() }
        }
    }
}

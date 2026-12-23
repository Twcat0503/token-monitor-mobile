package tokenmonitor.mobile.core.names

/**
 * Finds the name a model is shown under, with the rules of upstream's `src/electron/renderer/modelAliases.js` (MIT), so
 * the phone and the computers agree. Names match whatever their case and whether they use `.`, `_`, `-` or spaces.
 * An endpoint's own suffix (`-cc`, `-pro`, a date) is part of the name and never dropped.
 *
 * [observed] holds every name in the data: [ModelGrouping.Duplicates] depends on which spellings occur together.
 */
class ModelNameResolver(rules: NameRules, observed: Collection<String>) {
    private val explicit = explicit(rules.aliases)
    private val inferred = inferred(observed, rules.grouping)
    private val resolved = HashMap<String, String>()

    fun resolve(model: String): String = resolved.getOrPut(model) {
        val key = matchKey(model)
        explicit[key] ?: inferred[key]?.let { explicit[matchKey(it)] ?: it } ?: model
    }

    private companion object {
        const val MAX_ALIASES = 4096
        const val MAX_OBSERVED = 16_384
        const val MAX_NAME_LENGTH = 256

        fun explicit(aliases: Map<String, String>): Map<String, String> {
            val result = LinkedHashMap<String, String>()
            for ((source, target) in aliases) {
                val alias = source.trim()
                val name = target.trim()
                val key = matchKey(alias)
                if (isPair(alias, name) && key != matchKey(name)) result.putIfAbsent(key, name)
                if (result.size == MAX_ALIASES) break
            }
            return result
        }

        fun isPair(alias: String, name: String): Boolean =
            alias.isNotEmpty() && name.isNotEmpty() && maxOf(alias.length, name.length) <= MAX_NAME_LENGTH

        fun inferred(observed: Collection<String>, grouping: ModelGrouping): Map<String, String> {
            if (grouping == ModelGrouping.Off) return emptyMap()
            val families = observed.asSequence().map(String::trim)
                .filter { it.isNotEmpty() && it.length <= MAX_NAME_LENGTH }
                .distinct()
                .take(MAX_OBSERVED)
                .groupBy { matchKey(leaf(it)) }
            val result = LinkedHashMap<String, String>()
            for ((identity, family) in families) {
                if (identity.isEmpty() || (grouping == ModelGrouping.Duplicates && family.size < 2)) continue
                val name = leaf(family.minWith(PLAINEST_FIRST))
                family.filter { it != name }.forEach {
                    if (result.size < MAX_ALIASES) result[matchKey(it)] = name
                }
            }
            return result
        }

        /** The spelling a family is shown under: without a provider, lowercase, with hyphens, then the shortest. */
        val PLAINEST_FIRST: Comparator<String> = compareBy(
            { it != leaf(it) },
            { leaf(it) != leaf(it).lowercase() },
            { leaf(it).any { char -> char.isSeparator() } },
            { leaf(it).length },
            { leaf(it).lowercase() },
            { leaf(it) },
        )

        /** `Claude.Sonnet_4.5` and `claude-sonnet-4-5` share one key. */
        fun matchKey(model: String): String = buildString(model.length) {
            for (char in model.trim().lowercase()) {
                val hyphen = char == '-' || char.isSeparator()
                if (!hyphen || (isNotEmpty() && last() != '-')) append(if (hyphen) '-' else char)
            }
        }.trimEnd('-')

        fun Char.isSeparator(): Boolean = this == '.' || this == '_' || isWhitespace()

        /** The part after the last `/`: the model without its provider. */
        fun leaf(model: String): String = model.trim().let { name ->
            name.split('/').lastOrNull(String::isNotEmpty) ?: name
        }
    }
}

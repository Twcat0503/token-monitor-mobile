package tokenmonitor.mobile.core.names

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ModelNameResolverTest {
    @Test
    fun `two spellings of one model become the plain name`() {
        val names = resolver(ModelGrouping.Duplicates, "anthropic/claude-opus-5", "claude-opus-5", "gpt-5.5")

        assertEquals("claude-opus-5", names.resolve("anthropic/claude-opus-5"))
        assertEquals("claude-opus-5", names.resolve("claude-opus-5"))
        assertEquals("gpt-5.5", names.resolve("gpt-5.5"))
    }

    @Test
    fun `case, dots, underscores and spaces do not tell models apart`() {
        val names = resolver(ModelGrouping.Duplicates, "openrouter/anthropic/Claude.Sonnet_4.5", "claude-sonnet-4-5")

        assertEquals("claude-sonnet-4-5", names.resolve("openrouter/anthropic/Claude.Sonnet_4.5"))
        assertEquals("claude-sonnet-4-5", names.resolve("claude-sonnet-4-5"))
    }

    @Test
    fun `an endpoint's own suffix or date stays a model of its own`() {
        val reported = listOf("claude-opus-5", "claude-opus-5-cc", "gpt-5.5", "gpt-5.5-pro", "gpt-5.5-2026-01-02")
        val names = resolver(ModelGrouping.Prefix, *reported.toTypedArray())

        assertEquals(reported, reported.map(names::resolve))
    }

    @Test
    fun `a lone provider name is dropped only when prefixes are stripped`() {
        val lone = "deepseek/deepseek-v4"

        assertEquals(lone, resolver(ModelGrouping.Duplicates, lone).resolve(lone))
        assertEquals("deepseek-v4", resolver(ModelGrouping.Prefix, lone).resolve(lone))
    }

    @Test
    fun `an alias covers the whole family it names`() {
        val rules = NameRules(mapOf("claude-opus-5" to "opus"), ModelGrouping.Duplicates)
        val names = ModelNameResolver(rules, listOf("claude-opus-5", "anthropic/claude-opus-5"))

        assertEquals("opus", names.resolve("claude-opus-5"))
        assertEquals("opus", names.resolve("anthropic/claude-opus-5"))
    }

    @Test
    fun `an alias on one spelling leaves the others grouped`() {
        val rules = NameRules(mapOf("anthropic/claude-opus-5" to "opus-direct"), ModelGrouping.Duplicates)
        val observed = listOf("claude-opus-5", "anthropic/claude-opus-5", "openrouter/claude-opus-5")
        val names = ModelNameResolver(rules, observed)

        assertEquals("opus-direct", names.resolve("anthropic/claude-opus-5"))
        assertEquals("claude-opus-5", names.resolve("openrouter/claude-opus-5"))
    }

    @Test
    fun `aliases apply without grouping, and empty or circular ones are ignored`() {
        val aliases = mapOf(" Model_A " to " alpha ", "model-b" to "", "model.c" to "Model C", "" to "x")
        val names = ModelNameResolver(NameRules(aliases, ModelGrouping.Off), emptyList())

        assertEquals("alpha", names.resolve("model-a"))
        assertEquals(listOf("model-b", "model-c", ""), listOf("model-b", "model-c", "").map(names::resolve))
    }

    @Test
    fun `shared aliases hold for every choice but the reported names`() {
        val shared = SharedModelNames(3, mapOf("model-a" to "alpha"), ModelGrouping.Prefix)

        assertEquals(NameRules(shared.aliases, ModelGrouping.Prefix), NameRules.of(ModelNames.AsHub, shared))
        assertEquals(
            NameRules(shared.aliases, ModelGrouping.Duplicates),
            NameRules.of(ModelNames.MergeDuplicates, shared),
        )
        assertEquals(NameRules(emptyMap(), ModelGrouping.Prefix), NameRules.of(ModelNames.StripPrefix, null))
        assertNull(NameRules.of(ModelNames.AsReported, shared))
        assertNull(NameRules.of(ModelNames.AsHub, null))
        assertNull(NameRules.of(ModelNames.AsHub, SharedModelNames(0, emptyMap(), ModelGrouping.Off)))
    }

    private fun resolver(grouping: ModelGrouping, vararg observed: String) =
        ModelNameResolver(NameRules(emptyMap(), grouping), observed.toList())
}

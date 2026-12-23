package tokenmonitor.mobile.core.stream

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class JsonPatchTest {
    @Test
    fun `members are added, removed and replaced`() {
        assertPatched(
            """{"a":1,"c":{"d":[1,2]},"e":0}""",
            """{"a":2,"c":{"d":[1,2],"f":null}}""",
            """[{"op":"replace","path":"/a","value":2},{"op":"add","path":"/c/f","value":null},
                {"op":"remove","path":"/e"}]""",
        )
    }

    @Test
    fun `adding an existing member replaces it`() {
        assertPatched("""{"a":1}""", """{"a":[]}""", """[{"op":"add","path":"/a","value":[]}]""")
    }

    @Test
    fun `items are inserted, appended, removed and replaced by index`() {
        assertPatched(
            """{"a":[1,2,3]}""",
            """{"a":[0,9,3,4]}""",
            """[{"op":"add","path":"/a/0","value":0},{"op":"remove","path":"/a/1"},
                {"op":"replace","path":"/a/1","value":9},{"op":"add","path":"/a/-","value":4}]""",
        )
    }

    @Test
    fun `an item edited inside keeps its edit when the items before it move`() {
        assertPatched(
            """{"a":[{"x":1},{"x":2}]}""",
            """{"a":[{"x":0},{"x":1},{"x":3,"y":4}]}""",
            """[{"op":"replace","path":"/a/1/x","value":3},{"op":"add","path":"/a/0","value":{"x":0}},
                {"op":"add","path":"/a/2/y","value":4}]""",
        )
    }

    @Test
    fun `a container edited inside and then replaced or removed leaves nothing behind`() {
        assertPatched(
            """{"a":{"x":1},"b":{"x":1}}""",
            """{"a":{"z":1}}""",
            """[{"op":"replace","path":"/a/x","value":2},{"op":"replace","path":"/a","value":{"z":1}},
                {"op":"replace","path":"/b/x","value":2},{"op":"remove","path":"/b"}]""",
        )
    }

    @Test
    fun `escaped and unusual member names are plain names`() {
        assertPatched(
            """{"a/b":1,"m~n":1,"":{"__proto__":1},"~1":1}""",
            """{"a/b":2,"m~n":3,"":{"__proto__":4},"~1":5}""",
            """[{"op":"replace","path":"/a~1b","value":2},{"op":"replace","path":"/m~0n","value":3},
                {"op":"replace","path":"//__proto__","value":4},{"op":"replace","path":"/~01","value":5}]""",
        )
    }

    @Test
    fun `the whole document can be replaced and then edited`() {
        assertPatched(
            """{"a":1}""",
            """{"b":{"c":2}}""",
            """[{"op":"replace","path":"","value":{"b":{"c":1}}},{"op":"replace","path":"/b/c","value":2}]""",
        )
    }

    @Test
    fun `an empty patch changes nothing`() {
        assertPatched("""{"a":1}""", """{"a":1}""", "[]")
    }

    @Test
    fun `invalid operations are refused`() {
        listOf(
            """{"op":"remove","path":"/missing"}""",
            """{"op":"replace","path":"/missing","value":1}""",
            """{"op":"add","path":"/missing/child","value":1}""",
            """{"op":"add","path":"/number/child","value":1}""",
            """{"op":"add","path":"/list/4","value":1}""",
            """{"op":"replace","path":"/list/3","value":1}""",
            """{"op":"replace","path":"/list/-","value":1}""",
            """{"op":"remove","path":"/list/-1"}""",
            """{"op":"replace","path":"/list/01","value":1}""",
            """{"op":"replace","path":"/list/99999999999999","value":1}""",
            """{"op":"add","path":"/list/-/x","value":1}""",
            """{"op":"remove","path":""}""",
            """{"op":"replace","path":"number","value":1}""",
            """{"op":"replace","path":"/number~2","value":1}""",
            """{"op":"replace","path":"/number"}""",
            """{"op":"replace","value":1}""",
            """{"op":"replace","path":1,"value":1}""",
            """{"op":"test","path":"/number","value":1}""",
            """{"op":"move","from":"/number","path":"/other"}""",
            """{"path":"/number","value":1}""",
            "1",
            "null",
        ).forEach { operation ->
            val document = Json.parseToJsonElement("""{"number":1,"list":[1,2,3]}""")
            assertNull(JsonPatch.apply(document, patch("[$operation]")), operation)
        }
    }

    @Test
    fun `one invalid operation refuses the patch and leaves the document as it was`() {
        val text = """{"a":{"b":[1,2]}}"""
        val document = Json.parseToJsonElement(text)
        val patch = """[{"op":"add","path":"/a/b/0","value":0},{"op":"remove","path":"/a/x"}]"""

        assertNull(JsonPatch.apply(document, patch(patch)))
        assertEquals(text, document.toString())
    }

    @Test
    fun `values from the patch are never changed by a later operation`() {
        val patch = patch("""[{"op":"add","path":"/a","value":{"b":1}},{"op":"replace","path":"/a/b","value":2}]""")
        val before = patch.toString()

        JsonPatch.apply(JsonObject(emptyMap()), patch)

        assertEquals(before, patch.toString())
    }

    /** The hub's way of building patches, on random documents: applying the difference always gives the newer one. */
    @Test
    fun `patches built like the hub's lead from any state to the next`() {
        val random = Random(SEED)
        repeat(RUNS) {
            val before = JsonObject(mapOf("sessions" to random.members(3), "rest" to random.members(3)))
            val after = random.changed(before)
            assertEquals(after, JsonPatch.apply(before, difference(before, after)))
        }
    }

    private fun assertPatched(before: String, after: String, patch: String) {
        val document = Json.parseToJsonElement(before)
        assertEquals(Json.parseToJsonElement(after), JsonPatch.apply(document, patch(patch)))
        assertEquals(Json.parseToJsonElement(before), document)
    }

    private fun patch(text: String) = Json.parseToJsonElement(text) as JsonArray

    private fun Random.members(depth: Int) = JsonObject(List(nextInt(5)) { names.random(this) to value(depth) }.toMap())

    private fun Random.value(depth: Int): JsonElement = when (nextInt(if (depth > 0) 6 else 4)) {
        0 -> JsonNull
        1 -> JsonPrimitive(nextInt(3))
        2 -> JsonPrimitive(names.random(this))
        3 -> JsonPrimitive(nextBoolean())
        4 -> JsonArray(List(nextInt(4)) { value(depth - 1) })
        else -> members(depth - 1)
    }

    private fun Random.changed(value: JsonElement): JsonElement = when {
        value is JsonObject -> {
            val kept = value.filter { nextInt(5) > 0 }.mapValues { (_, child) -> changed(child) }
            JsonObject(if (nextInt(3) == 0) kept + (names.random(this) to value(2)) else kept)
        }

        value is JsonArray && nextInt(3) > 0 -> JsonArray(value.map { changed(it) })

        nextInt(4) == 0 -> value(2)

        else -> value
    }

    private fun difference(before: JsonElement, after: JsonElement): JsonArray {
        val operations = mutableListOf<JsonElement>()
        collect(before, after, "", operations)
        return JsonArray(operations)
    }

    private fun collect(before: JsonElement, after: JsonElement, path: String, into: MutableList<JsonElement>) {
        when {
            before == after -> Unit

            before is JsonObject && after is JsonObject -> {
                (before.keys - after.keys).forEach { into += operation("remove", path.child(it), null) }
                after.forEach { (name, value) ->
                    val old = before[name]
                    val child = path.child(name)
                    if (old == null) into += operation("add", child, value) else collect(old, value, child, into)
                }
            }

            before is JsonArray && after is JsonArray && before.size == after.size ->
                after.forEachIndexed { index, value -> collect(before[index], value, "$path/$index", into) }

            else -> into += operation("replace", path, after)
        }
    }

    private fun operation(op: String, path: String, value: JsonElement?): JsonObject {
        val head = mapOf("op" to JsonPrimitive(op), "path" to JsonPrimitive(path))
        return JsonObject(if (value == null) head else head + ("value" to value))
    }

    private fun String.child(name: String) = "$this/${name.replace("~", "~0").replace("/", "~1")}"

    private companion object {
        const val SEED = 20261223
        const val RUNS = 3_000
        val names = listOf("a", "b", "c/d", "e~f", "", "0", "-", "client:session")
    }
}

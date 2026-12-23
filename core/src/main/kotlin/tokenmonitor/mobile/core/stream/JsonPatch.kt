package tokenmonitor.mobile.core.stream

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import tokenmonitor.mobile.core.parse.string

/**
 * The part of RFC 6902 the hub uses: `add`, `remove` and `replace`, with RFC 6901 paths
 * (docs/research/hub-api.md, "`/api/stats/stream`").
 */
internal object JsonPatch {
    /**
     * [document] with every operation applied in order, or null when any of them is invalid. The input is
     * immutable and is never changed, so a patch applies as a whole or not at all.
     */
    fun apply(document: JsonElement, patch: JsonArray): JsonElement? {
        var root: Document = Document(document)
        for (entry in patch) {
            val operation = Operation.read(entry) ?: return null
            root = root.after(operation) ?: return null
        }
        return root.build()
    }
}

private enum class Op { Add, Remove, Replace }

private class Operation(val op: Op, val path: List<String>, val value: JsonElement?) {
    companion object {
        fun read(entry: JsonElement): Operation? {
            val json = entry as? JsonObject ?: return null
            val op = when (json.string("op")) {
                "add" -> Op.Add
                "remove" -> Op.Remove
                "replace" -> Op.Replace
                else -> null
            }
            val path = json.string("path")?.let(::tokens)
            // An explicit null is a value; only a missing one is an error.
            val value = json["value"]
            val complete = value != null || op == Op.Remove
            return if (op != null && path != null && complete) Operation(op, path, value) else null
        }

        private val invalidEscape = Regex("~(?![01])")

        /** The reference tokens of an RFC 6901 pointer; none for the whole document. */
        private fun tokens(pointer: String): List<String>? = when {
            pointer.isEmpty() -> emptyList()
            !pointer.startsWith('/') || invalidEscape.containsMatchIn(pointer) -> null
            else -> pointer.substring(1).split('/').map { it.replace("~1", "/").replace("~0", "~") }
        }
    }
}

/** The document between two operations: still the element it was, or a draft once something inside it changed. */
private class Document(private val element: JsonElement, private val draft: Draft? = Draft.of(element)) {
    fun after(operation: Operation): Document? {
        if (operation.path.isEmpty()) return if (operation.op == Op.Remove) null else operation.value?.let(::Document)
        val parent = operation.path.dropLast(1).fold(draft) { node, token -> node?.open(token) }
        return takeIf { parent != null && parent.edit(operation.op, operation.path.last(), operation.value) }
    }

    fun build(): JsonElement = draft?.build() ?: element
}

/**
 * A container on the path of a change, copied once however many operations touch it. Snapshots hold thousands of
 * sessions, so copying them per operation would add up. Children nobody touched stay the shared elements.
 */
private sealed class Draft {
    protected val opened = LinkedHashMap<String, Draft>()

    protected abstract fun get(token: String): JsonElement?

    protected abstract fun set(token: String, value: JsonElement)

    /** Applies one operation to a direct child; false when it is invalid here. */
    abstract fun edit(op: Op, token: String, value: JsonElement?): Boolean

    protected abstract fun toElement(): JsonElement

    /** The child at [token] ready for editing, or null when there is none or it holds no children itself. */
    fun open(token: String): Draft? = opened[token]
        ?: get(token)?.let(::of)?.also { opened[token] = it }

    fun build(): JsonElement {
        settle()
        return toElement()
    }

    /** Puts the opened children back as elements. */
    protected fun settle() {
        opened.forEach { (token, child) -> set(token, child.build()) }
        opened.clear()
    }

    class Members(json: JsonObject) : Draft() {
        private val members = LinkedHashMap(json)

        override fun get(token: String): JsonElement? = members[token]

        override fun set(token: String, value: JsonElement) {
            members[token] = value
        }

        override fun edit(op: Op, token: String, value: JsonElement?): Boolean {
            if (op != Op.Add && token !in members) return false
            opened.remove(token)
            if (value == null || op == Op.Remove) members.remove(token) else members[token] = value
            return true
        }

        override fun toElement() = JsonObject(members)
    }

    class Items(json: JsonArray) : Draft() {
        private val items = ArrayList(json)

        override fun get(token: String): JsonElement? = index(token)?.let(items::getOrNull)

        override fun set(token: String, value: JsonElement) {
            index(token)?.let { items[it] = value }
        }

        override fun edit(op: Op, token: String, value: JsonElement?): Boolean {
            // Adding and removing moves the items behind, and with them the indexes of opened children.
            settle()
            val index = if (token == "-") items.size else index(token)
            val last = if (op == Op.Add) items.size else items.size - 1
            if (index == null || index > last) return false
            when {
                value == null || op == Op.Remove -> items.removeAt(index)
                op == Op.Add -> items.add(index, value)
                else -> items[index] = value
            }
            return true
        }

        override fun toElement() = JsonArray(items)

        private fun index(token: String): Int? = token.takeIf(arrayIndex::matches)?.toIntOrNull()
    }

    companion object {
        private val arrayIndex = Regex("0|[1-9][0-9]*")

        fun of(element: JsonElement): Draft? = when (element) {
            is JsonObject -> Members(element)
            is JsonArray -> Items(element)
            else -> null
        }
    }
}

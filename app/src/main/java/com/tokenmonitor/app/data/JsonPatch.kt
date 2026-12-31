package com.tokenmonitor.app.data

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Minimal RFC 6902 patch application over kotlinx JSON values.
 * The Hub only emits `add`, `remove` and `replace`, with JSON Pointer paths.
 * Returns null for any malformed operation or pointer so the caller can
 * reconnect and receive a fresh snapshot instead of keeping a broken baseline.
 */
internal fun applyJsonPatch(document: JsonObject, patch: JsonArray): JsonObject? {
    var root: JsonElement = document
    for (opElement in patch) {
        val op = opElement as? JsonObject ?: return null
        val operation = (op["op"] as? JsonPrimitive)?.content ?: return null
        val path = (op["path"] as? JsonPrimitive)?.content ?: return null
        val value = op["value"]
        val tokens = parsePointer(path) ?: return null
        root = when (operation) {
            "add" -> {
                val added = value ?: return null
                if (tokens.isEmpty()) added else modifyAt(root, tokens, 0, "add", added)
            }
            "remove" -> {
                if (tokens.isEmpty()) return null
                modifyAt(root, tokens, 0, "remove", null)
            }
            "replace" -> {
                val replacement = value ?: return null
                if (tokens.isEmpty()) replacement else modifyAt(root, tokens, 0, "replace", replacement)
            }
            else -> return null
        } ?: return null
    }
    return root as? JsonObject
}

/** RFC 6901 pointer decoding into reference tokens. */
private fun parsePointer(path: String): List<String>? {
    if (path.isEmpty()) return emptyList()
    if (!path.startsWith("/")) return null
    return path.substring(1).split('/').map { raw ->
        val out = StringBuilder()
        var index = 0
        while (index < raw.length) {
            val ch = raw[index]
            if (ch == '~') {
                if (index + 1 >= raw.length) return null
                when (raw[index + 1]) {
                    '0' -> out.append('~')
                    '1' -> out.append('/')
                    else -> return null
                }
                index += 2
            } else {
                out.append(ch)
                index += 1
            }
        }
        out.toString()
    }
}

private fun modifyAt(
    target: JsonElement,
    tokens: List<String>,
    position: Int,
    operation: String,
    value: JsonElement?
): JsonElement? {
    val token = tokens[position]
    val isLeaf = position == tokens.size - 1
    return when (target) {
        is JsonObject -> {
            if (isLeaf) {
                when (operation) {
                    "add" -> JsonObject(target + (token to (value ?: return null)))
                    "remove" -> if (target.containsKey(token)) JsonObject(target - token) else null
                    "replace" -> if (target.containsKey(token)) {
                        JsonObject(target + (token to (value ?: return null)))
                    } else null
                    else -> null
                }
            } else {
                val child = target[token] ?: return null
                val updated = modifyAt(child, tokens, position + 1, operation, value) ?: return null
                JsonObject(target + (token to updated))
            }
        }
        is JsonArray -> {
            if (isLeaf) {
                when (operation) {
                    "add" -> {
                        val added = value ?: return null
                        if (token == "-") {
                            JsonArray(target + added)
                        } else {
                            val index = token.toIntOrNull() ?: return null
                            if (index < 0 || index > target.size) return null
                            val list = target.toMutableList()
                            list.add(index, added)
                            JsonArray(list)
                        }
                    }
                    "remove" -> {
                        val index = token.toIntOrNull() ?: return null
                        if (index < 0 || index >= target.size) return null
                        JsonArray(target.filterIndexed { i, _ -> i != index })
                    }
                    "replace" -> {
                        val replacement = value ?: return null
                        val index = token.toIntOrNull() ?: return null
                        if (index < 0 || index >= target.size) return null
                        val list = target.toMutableList()
                        list[index] = replacement
                        JsonArray(list)
                    }
                    else -> null
                }
            } else {
                val index = token.toIntOrNull() ?: return null
                if (index < 0 || index >= target.size) return null
                val child = target[index]
                val updated = modifyAt(child, tokens, position + 1, operation, value) ?: return null
                val list = target.toMutableList()
                list[index] = updated
                JsonArray(list)
            }
        }
        else -> null
    }
}

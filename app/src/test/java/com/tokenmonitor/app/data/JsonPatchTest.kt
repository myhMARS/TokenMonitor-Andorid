package com.tokenmonitor.app.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonPatchTest {

    private val json = Json

    @Test
    fun appliesAddRemoveAndReplaceWithPointerEscapes() {
        val base = json.parseToJsonElement(
            """{"a":1,"b":{"c":[1,2],"d":"old"},"x/y":{"~k":true}}"""
        ).jsonObject
        val patch = json.parseToJsonElement(
            """[
                {"op":"replace","path":"/a","value":2},
                {"op":"add","path":"/b/c/1","value":9},
                {"op":"add","path":"/b/e","value":"new"},
                {"op":"remove","path":"/b/d"},
                {"op":"remove","path":"/x~1y/~0k"}
            ]"""
        ).jsonArray
        val result = applyJsonPatch(base, patch)
        requireNotNull(result)
        assertEquals(2, result["a"]!!.jsonPrimitive.int)
        assertEquals(
            json.parseToJsonElement("""{"c":[1,9,2],"e":"new"}"""),
            result["b"]
        )
        assertTrue(result["x/y"]!!.jsonObject.isEmpty())
    }

    @Test
    fun rejectsMissingTraversalAndBadIndexes() {
        val base = json.parseToJsonElement("""{"a":1,"b":[1,2]}""").jsonObject
        assertNull(
            applyJsonPatch(
                base,
                json.parseToJsonElement("""[{"op":"replace","path":"/missing/x","value":1}]""").jsonArray
            )
        )
        assertNull(
            applyJsonPatch(
                base,
                json.parseToJsonElement("""[{"op":"remove","path":"/b/5"}]""").jsonArray
            )
        )
        assertNull(
            applyJsonPatch(
                base,
                json.parseToJsonElement("""[{"op":"remove","path":"/a/child"}]""").jsonArray
            )
        )
        assertNull(
            applyJsonPatch(
                base,
                json.parseToJsonElement("""[{"op":"move","path":"/a","from":"/b"}]""").jsonArray
            )
        )
    }

    @Test
    fun replacesWholeArrayAndAppendsWithDash() {
        val base = json.parseToJsonElement("""{"items":[{"x":1}]}""").jsonObject
        val patch = json.parseToJsonElement(
            """[
                {"op":"replace","path":"/items","value":[{"x":2},{"x":3}]},
                {"op":"add","path":"/items/-","value":{"x":4}}
            ]"""
        ).jsonArray
        val result = applyJsonPatch(base, patch)
        requireNotNull(result)
        assertEquals(3, result["items"]!!.jsonArray.size)
        assertEquals(4, result["items"]!!.jsonArray[2].jsonObject["x"]!!.jsonPrimitive.int)
    }
}

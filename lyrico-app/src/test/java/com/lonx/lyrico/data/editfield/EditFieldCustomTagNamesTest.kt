package com.lonx.lyrico.data.editfield

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class EditFieldCustomTagNamesTest {
    private val key = "A91A0BCE-DCAC-3205-8810-C49F51430E2A"

    @Test
    fun collapsedFieldsRoundTripAndRemovingCustomTagClearsItsPreference() {
        val code = EditFieldRegistry.customTagCode(key)
        val original = EditFieldConfig().withAddedCustomTag(key)
            .copy(collapsedFields = setOf("lyrics", code))
        val restored = EditFieldConfigJson.decode(EditFieldConfigJson.from(original).encode(), null, null)

        assertEquals(setOf("lyrics", code), restored.collapsedFields)
        assertEquals(setOf("lyrics"), restored.withRemovedCustomTag(key).collapsedFields)
        assertEquals(emptySet<String>(), EditFieldConfigJson.decode("""{"version":6}""", null, null).collapsedFields)
    }

    @Test
    fun importedCollapsedFieldsNormalizeKeysAndDiscardUnknownFields() {
        val config = EditFieldConfigJson(
            customTags = listOf("SOURCE"),
            collapsedFields = setOf("tag:source", "lyrics", "unknown"),
        ).toConfig()
        assertEquals(setOf("tag:SOURCE", "lyrics"), config.collapsedFields)
    }

    @Test
    fun oldConfigRetainsKeyAsTitleAndVisibility() {
        val config = EditFieldConfigJson.decode(
            """{"version":5,"customTags":["$key"],"overrides":{"tag:$key":false}}""",
            null,
            null,
        )
        assertFalse(config.isEnabled(EditFieldRegistry.customTagCode(key)))
        assertEquals(key, config.customFields.single().customTagTitle)
        assertEquals(emptyMap<String, String>(), config.customTagNames)
    }

    @Test
    fun namesRoundTripWithoutChangingKeyOrderOrVisibility() {
        val original = EditFieldConfig().withAddedCustomTag(key)
            .withCustomTagName(key, " 番号 ")
            .withEnabled(EditFieldRegistry.customTagCode(key), false)
        val restored = EditFieldConfigJson.decode(EditFieldConfigJson.from(original).encode(), null, null)

        assertEquals(listOf(key), restored.customTags)
        assertEquals("番号", restored.customFields.single().customTagTitle)
        assertEquals(original.orderedCodes(), restored.orderedCodes())
        assertFalse(restored.isEnabled(EditFieldRegistry.customTagCode(key)))
    }

    @Test
    fun clearingAndRemovingNameDoNotLeaveStaleAliases() {
        val named = EditFieldConfig().withAddedCustomTag(key).withCustomTagName(key, "番号")
        assertEquals(key, named.withCustomTagName(key, " ").customFields.single().customTagTitle)
        val removed = named.withRemovedCustomTag(key)
        assertEquals(emptyMap<String, String>(), removed.customTagNames)
        assertEquals(key, removed.withAddedCustomTag(key).customFields.single().customTagTitle)
    }

    @Test
    fun importedNamesNormalizeKeysAndDiscardUnknownOrEmptyNames() {
        val config = EditFieldConfigJson(
            customTags = listOf(" source ", "EMPTY"),
            customTagNames = mapOf(" source " to " 来源 ", "EMPTY" to " ", "UNKNOWN" to "lost"),
        ).toConfig()
        assertEquals(mapOf("SOURCE" to "来源"), config.customTagNames)
        assertEquals(listOf("SOURCE", "EMPTY"), config.customTags)
    }
}

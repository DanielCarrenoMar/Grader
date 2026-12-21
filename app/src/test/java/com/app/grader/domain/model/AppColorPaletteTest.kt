package com.app.grader.domain.model

import com.app.grader.core.locale.AppLanguage
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AppColorPaletteTest {

    @Test
    fun `all 22 tokens can be read and updated via ColorTokenKey`() {
        assertEquals(22, ColorTokenKey.entries.size)
        var palette = AppColorPalette.default()
        ColorTokenKey.entries.forEachIndexed { index, key ->
            val newColor = 0xFF100000L + index
            palette = palette.withToken(key, newColor)
            assertEquals(newColor, palette.getToken(key))
        }
    }

    @Test
    fun `json serialization roundtrip preserves all palette tokens`() {
        val original = PalettePreset.OCEAN.palette.withToken(ColorTokenKey.PRIMARY_LIGHT, 0xFF123456L)
        val encoded = Json.encodeToString(AppColorPalette.serializer(), original)
        val decoded = Json.decodeFromString(AppColorPalette.serializer(), encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun `formatHex and parseHexOrNull handle valid and invalid inputs`() {
        assertEquals("#8B23CC", AppColorPalette.formatHex(0xFF8B23CCL))
        assertEquals(0xFF8B23CCL, AppColorPalette.parseHexOrNull("#8B23CC"))
        assertEquals(0xFF8B23CCL, AppColorPalette.parseHexOrNull("8b23cc"))
        assertNull(AppColorPalette.parseHexOrNull("#FFF"))
        assertNull(AppColorPalette.parseHexOrNull("#ZZZZZZ"))
    }

    @Test
    fun `presets resolve by id and fallback cleanly`() {
        PalettePreset.entries.forEach { preset ->
            assertEquals(preset, PalettePreset.fromId(preset.id))
            assertNotNull(preset.palette)
        }
        assertNull(PalettePreset.fromId(PalettePreset.CUSTOM_ID))
        assertNull(PalettePreset.fromId("UNKNOWN"))
    }

    @Test
    fun `app language resolves tags case insensitively`() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag(""))
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromTag("es"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("EN"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag("fr"))
    }
}

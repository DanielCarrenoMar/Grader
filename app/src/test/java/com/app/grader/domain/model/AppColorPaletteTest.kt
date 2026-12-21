package com.app.grader.domain.model

import com.app.grader.core.locale.AppLanguage
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppColorPaletteTest {

    @Test
    fun `all 11 tokens can be read and updated via ColorTokenKey`() {
        assertEquals(11, ColorTokenKey.entries.size)
        var palette = AppColorPalette.defaultLight()
        ColorTokenKey.entries.forEachIndexed { index, key ->
            val newColor = 0xFF100000L + index
            palette = palette.withToken(key, newColor)
            assertEquals(newColor, palette.getToken(key))
        }
    }

    @Test
    fun `defaultLight and defaultDark have expected metadata and system flags`() {
        val light = AppColorPalette.defaultLight()
        val dark = AppColorPalette.defaultDark()

        assertEquals(AppColorPalette.DEFAULT_LIGHT_ID, light.id)
        assertFalse(light.isDark)
        assertTrue(light.isFromSystem)

        assertEquals(AppColorPalette.DEFAULT_DARK_ID, dark.id)
        assertTrue(dark.isDark)
        assertTrue(dark.isFromSystem)
    }

    @Test
    fun `json serialization roundtrip preserves all palette tokens and metadata`() {
        val original = AppColorPalette.defaultDark().withToken(ColorTokenKey.PRIMARY, 0xFF123456L)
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
    fun `app language resolves tags case insensitively`() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag(""))
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromTag("es"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("EN"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag("fr"))
    }
}

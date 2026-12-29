package com.example

import androidx.compose.ui.graphics.Color
import com.example.data.local.AppPreferences
import com.example.ui.theme.AccentColorVariant
import com.example.ui.theme.EditorialDarkBackgroundCool
import com.example.ui.theme.EditorialDarkBackgroundWarm
import com.example.ui.theme.EditorialDarkSurface
import com.example.ui.theme.EditorialLightBackground
import com.example.ui.theme.EditorialLightSurface
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.buildDarkColorScheme
import com.example.ui.theme.buildLightColorScheme
import com.example.ui.theme.buildSemanticColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ThemePaletteTest {

    @Test
    fun obsidianaAmbarVariantMatchesExactSpec() {
        val scheme = buildDarkColorScheme(AccentColorVariant.OBSIDIANA_AMBAR)
        val semantic = buildSemanticColors(AccentColorVariant.OBSIDIANA_AMBAR, darkTheme = true)

        assertEquals(Color(0xFFE5B567), scheme.primary)
        assertEquals(Color(0xFF141210), scheme.onPrimary)
        assertEquals(Color(0xFFA68A56), scheme.secondary)
        assertEquals(Color(0xFF3A9B7A), scheme.tertiary)
        assertEquals(Color(0xFF3A9B7A), semantic.available)
        assertEquals(EditorialDarkBackgroundWarm, scheme.background)
        assertEquals(Color(0xFF121110), scheme.background)
        assertEquals(EditorialDarkSurface, scheme.surface)
        assertEquals(Color(0xFF1E1D1B), scheme.surface)
        assertEquals(Color(0xFFE5B567).copy(alpha = 0.35f), AccentColorVariant.OBSIDIANA_AMBAR.dailyGlowBorder)
    }

    @Test
    fun terracotaRefinadaVariantMatchesExactSpec() {
        val scheme = buildDarkColorScheme(AccentColorVariant.TERRACOTA_REFINADA)
        val semantic = buildSemanticColors(AccentColorVariant.TERRACOTA_REFINADA, darkTheme = true)

        assertEquals(Color(0xFFD96B43), scheme.primary)
        assertEquals(Color(0xFFFFFFFF), scheme.onPrimary)
        assertEquals(Color(0xFFC49A6C), scheme.secondary)
        assertEquals(Color(0xFF2D8A68), scheme.tertiary)
        assertEquals(Color(0xFF2D8A68), semantic.available)
        assertEquals(Color(0xFF121110), scheme.background)
        assertEquals(Color(0xFF1E1D1B), scheme.surface)
        assertEquals(Color(0xFFC49A6C).copy(alpha = 0.35f), AccentColorVariant.TERRACOTA_REFINADA.dailyGlowBorder)
    }

    @Test
    fun platinoCobaltoVariantMatchesExactSpec() {
        val scheme = buildDarkColorScheme(AccentColorVariant.PLATINO_COBALTO)
        val semantic = buildSemanticColors(AccentColorVariant.PLATINO_COBALTO, darkTheme = true)

        assertEquals(Color(0xFF4C82F7), scheme.primary)
        assertEquals(Color(0xFFFFFFFF), scheme.onPrimary)
        assertEquals(Color(0xFF7C8AA6), scheme.secondary)
        assertEquals(Color(0xFF2EB886), scheme.tertiary)
        assertEquals(Color(0xFF2EB886), semantic.available)
        assertEquals(EditorialDarkBackgroundCool, scheme.background)
        assertEquals(Color(0xFF141416), scheme.background)
        assertEquals(Color(0xFF1E1D1B), scheme.surface)
        assertEquals(Color(0xFF4C82F7).copy(alpha = 0.35f), AccentColorVariant.PLATINO_COBALTO.dailyGlowBorder)
    }

    @Test
    fun allThreeVariantsApplyInLightModeWithExactBaseSurfacesAndTertiary() {
        assertEquals(3, AccentColorVariant.entries.size)
        AccentColorVariant.entries.forEach { variant ->
            val light = buildLightColorScheme(variant)
            val semantic = buildSemanticColors(variant, darkTheme = false)
            assertEquals(variant.swatch, light.primary)
            assertEquals(variant.onSwatch, light.onPrimary)
            assertEquals(variant.secondarySwatch, light.secondary)
            assertEquals(variant.tertiarySwatch, light.tertiary)
            assertEquals(variant.tertiarySwatch, semantic.available)
            assertEquals(EditorialLightBackground, light.background)
            assertEquals(EditorialLightSurface, light.surface)
        }
    }

    @Test
    fun defaultPreferencesAndLegacyMigrationAreSafe() {
        val defaults = AppPreferences()
        assertEquals(ThemeMode.SYSTEM, defaults.themeMode)
        assertEquals(AccentColorVariant.OBSIDIANA_AMBAR, defaults.accentVariant)
        assertFalse(defaults.dynamicColor)

        assertEquals(AccentColorVariant.OBSIDIANA_AMBAR, AccentColorVariant.fromStoredName("MUSTARD"))
        assertEquals(AccentColorVariant.OBSIDIANA_AMBAR, AccentColorVariant.fromStoredName("SAGE"))
        assertEquals(AccentColorVariant.TERRACOTA_REFINADA, AccentColorVariant.fromStoredName("ORANGE"))
        assertEquals(AccentColorVariant.PLATINO_COBALTO, AccentColorVariant.fromStoredName("COBALT"))
        assertEquals(AccentColorVariant.OBSIDIANA_AMBAR, AccentColorVariant.fromStoredName("UNKNOWN"))
        assertEquals(AccentColorVariant.OBSIDIANA_AMBAR, AccentColorVariant.fromStoredName(null))
    }
}

package com.example

import com.example.domain.model.BrandIconCatalog
import com.example.ui.components.GroupBarMorphMath
import com.example.ui.components.NumericPadMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrandIconAndKeyboardTest {

    @Test
    fun brandCatalog_hasAtLeast250UniqueValidEntries() {
        val entries = BrandIconCatalog.all
        assertTrue("Expected >= 250 brands, got ${entries.size}", entries.size >= 250)

        val uniqueSlugs = entries.map { it.slug }.toSet()
        assertEquals("Slugs must be unique", entries.size, uniqueSlugs.size)

        val hexRegex = Regex("^[0-9A-Fa-f]{6}$")
        entries.forEach { def ->
            assertTrue("Invalid hex '${def.hexColor}' for ${def.slug}", hexRegex.matches(def.hexColor))
            assertTrue("Blank name for ${def.slug}", def.displayName.isNotBlank())
            assertTrue(
                "Invalid CDN URL for ${def.slug}",
                def.cdnUrl(isDark = false).startsWith("https://cdn.simpleicons.org/${def.slug}/")
            )
        }
    }

    @Test
    fun brandCatalog_autoDetectsPopularSubscriptionsAndPrefersSpecificAliases() {
        val cases = listOf(
            "Gemini" to "googlegemini",
            "Google IA Pro 2TB" to "googlegemini",
            "ChatGPT Plus" to "openai",
            "Spotify Family" to "spotify",
            "YouTube Premium" to "youtube",
            "YouTube Music" to "youtubemusic",
            "Netflix 4K UHD" to "netflix",
            "Disney+ Estándar" to "disneyplus",
            "HBO Max" to "max",
            "Prime Video" to "primevideo",
            "CapCut Pro" to "capcut",
            "Surfshark VPN" to "surfshark",
            "NordVPN" to "nordvpn",
            "PlayStation Plus" to "playstation",
            "Nintendo Switch Online" to "nintendoswitch"
        )
        cases.forEach { (serviceName, expectedSlug) ->
            val resolved = BrandIconCatalog.resolve(name = serviceName)
            assertNotNull("Expected match for '$serviceName'", resolved)
            assertEquals("Wrong slug for '$serviceName'", expectedSlug, resolved?.slug)
        }
    }

    @Test
    fun brandCatalog_respectsManualOverridePriorityAndDarkModeContrast() {
        val overrides = mapOf(
            "service:netflix" to "crunchyroll",
            "product:p-1" to "disneyplus"
        )
        val byProduct = BrandIconCatalog.resolve(
            name = "Netflix",
            overrides = overrides,
            productId = "p-1"
        )
        assertEquals("disneyplus", byProduct?.slug)

        val byService = BrandIconCatalog.resolve(
            name = "Netflix",
            overrides = overrides,
            productId = "p-2"
        )
        assertEquals("crunchyroll", byService?.slug)

        val darkBrand = BrandIconCatalog.bySlug["apple"]
        assertNotNull(darkBrand)
        assertEquals("f2f4f8", darkBrand!!.effectiveHex(isDark = true))
        assertEquals(darkBrand.hexColor.lowercase(), darkBrand.effectiveHex(isDark = false))

        val brightBrand = BrandIconCatalog.bySlug["spotify"]
        assertNotNull(brightBrand)
        assertEquals(brightBrand!!.hexColor.lowercase(), brightBrand.effectiveHex(isDark = true))
    }

    @Test
    fun numericPadMath_handlesDigitsDecimalsIncrementsAndBackspace() {
        assertEquals("1", NumericPadMath.appendDigit("", "1"))
        assertEquals("12.5", NumericPadMath.appendDigit("12.", "5"))
        assertEquals("12.50", NumericPadMath.appendDigit("12.5", "0"))
        assertEquals("12.50", NumericPadMath.appendDigit("12.50", "9"))
        assertEquals("12.5", NumericPadMath.appendDigit("12.5", "."))
        assertEquals("0.", NumericPadMath.appendDigit("", "."))
        assertEquals("15", NumericPadMath.appendDigit("5", "+10"))
        assertEquals("12.5", NumericPadMath.appendDigit("2.5", "+10"))
        assertEquals("7", NumericPadMath.appendDigit("0", "7"))
        assertEquals("12", NumericPadMath.backspace("123"))
        assertEquals("", NumericPadMath.backspace(""))
    }

    @Test
    fun groupBarMorphMath_interpolatesUnifiedSingleBarDimensionsCleanly() {
        assertEquals(GroupBarMorphMath.EXPANDED_BAR_HEIGHT_DP, GroupBarMorphMath.barHeightDp(0f), 0.001f)
        assertEquals(GroupBarMorphMath.COLLAPSED_BAR_HEIGHT_DP, GroupBarMorphMath.barHeightDp(1f), 0.001f)
        assertEquals(78f, GroupBarMorphMath.coverStackHeightDp(0f), 0.001f)
        assertEquals(0f, GroupBarMorphMath.coverStackHeightDp(1f), 0.001f)
        assertEquals(0f, GroupBarMorphMath.capsuleChromeAlpha(0f), 0.001f)
        assertEquals(1f, GroupBarMorphMath.capsuleChromeAlpha(1f), 0.001f)
        assertEquals(1f, GroupBarMorphMath.itemCardAlpha(0f), 0.001f)
        assertEquals(0f, GroupBarMorphMath.itemCardAlpha(1f), 0.001f)

        val midHeight = GroupBarMorphMath.barHeightDp(0.5f)
        assertTrue(midHeight < GroupBarMorphMath.EXPANDED_BAR_HEIGHT_DP)
        assertTrue(midHeight > GroupBarMorphMath.COLLAPSED_BAR_HEIGHT_DP)
        assertEquals(44f, GroupBarMorphMath.COLLAPSED_BAR_HEIGHT_DP, 0.001f)
        assertEquals(48f, GroupBarMorphMath.COLLAPSED_TOUCH_HEIGHT_DP, 0.001f)
        assertEquals(0f, GroupBarMorphMath.edgeAlphaMarginDp(0f), 0.001f)
        assertEquals(8f, GroupBarMorphMath.edgeAlphaMarginDp(0.5f), 0.001f)
        assertEquals(16f, GroupBarMorphMath.edgeAlphaMarginDp(1f), 0.001f)
        assertEquals(0f, GroupBarMorphMath.alphaClipCornerDp(0f), 0.001f)
        assertEquals(22f, GroupBarMorphMath.alphaClipCornerDp(1f), 0.001f)
        assertTrue(GroupBarMorphMath.alphaClipCornerDp(0.5f) > 0f)
        assertTrue(GroupBarMorphMath.alphaClipCornerDp(0.5f) < 22f)
        assertEquals(0f, GroupBarMorphMath.pillReveal(0f), 0.001f)
        assertTrue(GroupBarMorphMath.pillReveal(0.1f) > 0f)
        assertTrue(GroupBarMorphMath.pillReveal(0.5f) > GroupBarMorphMath.pillReveal(0.1f))
        assertEquals(1f, GroupBarMorphMath.pillReveal(1f), 0.001f)
        assertTrue(GroupBarMorphMath.capsuleChromeAlpha(0.1f) > 0f)
        assertEquals(0f, GroupBarMorphMath.smoothStep(0f), 0.001f)
        assertEquals(0.5f, GroupBarMorphMath.smoothStep(0.5f), 0.001f)
        assertEquals(1f, GroupBarMorphMath.smoothStep(1f), 0.001f)
    }

    @Test
    fun brandCatalog_handlesSpanishFillersTyposSuggestionsAndManualFilter() {
        assertEquals("googlegemini", BrandIconCatalog.resolve("Cuenta de Gemini Pro 1 mes")?.slug)
        assertEquals("max", BrandIconCatalog.resolve("Suscripción HBO Max mensual")?.slug)
        assertEquals("netflix", BrandIconCatalog.resolve("Combo Netflix 4K pantalla")?.slug)
        assertEquals("capcut", BrandIconCatalog.resolve("Cap Cut Pro")?.slug)
        assertEquals("microsoft", BrandIconCatalog.resolve("Licencia Office 2024")?.slug)
        // Mild typos
        assertEquals("netflix", BrandIconCatalog.resolve("Netflx")?.slug)
        assertEquals("spotify", BrandIconCatalog.resolve("Spotifi")?.slug)
        assertEquals("openai", BrandIconCatalog.resolve("Chatgtp")?.slug)
        // Compound names, commercial tiers, and glued suffixes
        assertEquals("googlegemini", BrandIconCatalog.resolve("Gemini AI Pro 2TB")?.slug)
        assertEquals("max", BrandIconCatalog.resolve("Max")?.slug)
        assertEquals("max", BrandIconCatalog.resolve("MaxPro")?.slug)
        assertEquals("spotify", BrandIconCatalog.resolve("SpotifyDuo")?.slug)
        assertEquals("openai", BrandIconCatalog.resolve("ChatGPTPlus")?.slug)
        assertEquals("canva", BrandIconCatalog.resolve("Canva Edu")?.slug)
        assertEquals("youtubemusic", BrandIconCatalog.resolve("YouTube Music Premium")?.slug)
        assertTrue(BrandIconCatalog.resolve("Combo Netflix + Disney") != null)
        // Obsidiana & Ambar light mode champagne amber with high-contrast dark ink
        val scheme = com.example.ui.theme.buildLightColorScheme(com.example.ui.theme.AccentColorVariant.OBSIDIANA_AMBAR)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFD89B2B), scheme.primary)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF1B1408), scheme.onPrimary)
        val lumBg = BrandIconCatalog.relativeLuminance("D89B2B")
        val lumFg = BrandIconCatalog.relativeLuminance("1B1408")
        val contrast = (maxOf(lumBg, lumFg) + 0.05) / (minOf(lumBg, lumFg) + 0.05)
        assertTrue("Expected high contrast >= 7.0, got $contrast", contrast >= 7.0)

        val suggestions = BrandIconCatalog.suggest("Cuenta YouTube", limit = 5)
        assertTrue("Expected YouTube in suggestions", suggestions.any { it.slug == "youtube" })
        assertTrue("Expected YouTube Music in suggestions", suggestions.any { it.slug == "youtubemusic" })

        val overrides = mapOf("service:miapp" to "spotify", "product:p1" to "netflix")
        val manualOnly = BrandIconCatalog.filter("", category = null, overrides = overrides, onlyManual = true)
        assertEquals(setOf("spotify", "netflix"), manualOnly.map { it.slug }.toSet())
    }

    @Test
    fun overviewBarMorphMath_morphsCleanlyAndFormatsCompactUsd() {
        assertEquals(
            com.example.ui.components.OverviewBarMorphMath.EXPANDED_HEIGHT_DP,
            com.example.ui.components.OverviewBarMorphMath.containerHeightDp(0f),
            0.001f
        )
        assertEquals(
            com.example.ui.components.OverviewBarMorphMath.COLLAPSED_HEIGHT_DP,
            com.example.ui.components.OverviewBarMorphMath.containerHeightDp(1f),
            0.001f
        )
        assertEquals(1f, com.example.ui.components.OverviewBarMorphMath.subtitleAlpha(0f), 0.001f)
        assertEquals(0f, com.example.ui.components.OverviewBarMorphMath.subtitleAlpha(1f), 0.001f)
        assertEquals("—", com.example.ui.components.OverviewBarMorphMath.formatCompactUsd(null))
        assertEquals("$45", com.example.ui.components.OverviewBarMorphMath.formatCompactUsd(45.0))
        assertEquals("$45.3", com.example.ui.components.OverviewBarMorphMath.formatCompactUsd(45.26))
        assertEquals("$126", com.example.ui.components.OverviewBarMorphMath.formatCompactUsd(125.7))
        assertEquals("$1.4k", com.example.ui.components.OverviewBarMorphMath.formatCompactUsd(1420.0))

        // Vertical clearance must grow monotonically with fontScale and stay generous for all rows.
        val exp10 = com.example.ui.components.OverviewBarMorphMath.expandedHeightDp(1.0f)
        val exp13 = com.example.ui.components.OverviewBarMorphMath.expandedHeightDp(1.3f)
        val exp16 = com.example.ui.components.OverviewBarMorphMath.expandedHeightDp(1.6f)
        assertTrue(exp13 > exp10)
        assertTrue(exp16 > exp13)
        assertEquals(exp13, com.example.ui.components.OverviewBarMorphMath.containerHeightDp(0f, 1.3f), 0.001f)
        val col10 = com.example.ui.components.OverviewBarMorphMath.collapsedHeightDp(1.0f)
        val col13 = com.example.ui.components.OverviewBarMorphMath.collapsedHeightDp(1.3f)
        assertTrue(col13 > col10)
        assertEquals(col13, com.example.ui.components.OverviewBarMorphMath.containerHeightDp(1f, 1.3f), 0.001f)
        // Row 2 base height holds padding(14) + icon(17) + value(19) + label(14) + subtitle(13) + gaps(4) = 81dp.
        assertTrue(com.example.ui.components.OverviewBarMorphMath.row2HeightDp(1.0f) >= 88f)
        // Collapsed row holds padding(10) + icon(14) + value(15) + label(12) + gaps(3) = 54dp.
        assertTrue(com.example.ui.components.OverviewBarMorphMath.collapsedRowHeightDp(1.0f) >= 62f)
        // Pinned offset sits right below TopAppBar so the 24dp header fade tail flows behind the card.
        val minWithHeader = com.example.ui.components.OverviewBarMorphMath.pinnedTopDp(
            measuredHeaderHeightDp = 112f,
            statusBarTopDp = 24f,
            headerFadeTailDp = 24f,
            topGapDp = 4f
        )
        assertEquals(92f, minWithHeader, 0.001f)
        val minBeforeMeasure = com.example.ui.components.OverviewBarMorphMath.pinnedTopDp(
            measuredHeaderHeightDp = 0f,
            statusBarTopDp = 28f,
            headerFadeTailDp = 24f,
            topGapDp = 4f
        )
        assertEquals(96f, minBeforeMeasure, 0.001f)
    }
}

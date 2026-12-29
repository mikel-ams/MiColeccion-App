package com.example

import com.example.domain.model.CatalogGroup
import com.example.domain.model.Product
import com.example.domain.model.ServiceCostCodec
import com.example.domain.model.ServiceCostEntry
import com.example.domain.model.ServiceProductLink
import com.example.domain.model.ServiceProductMatcher
import com.example.ui.screens.formatUsdInputValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ServiceProductMatcherTest {

    private val sampleGroups = listOf(
        CatalogGroup(id = "g_streaming", name = "Streaming", parentId = null),
        CatalogGroup(id = "g_netflix", name = "Netflix", parentId = "g_streaming"),
        CatalogGroup(id = "g_netflix_vip", name = "Perfiles 4K", parentId = "g_netflix"),
        CatalogGroup(id = "g_cuentas", name = "Cuentas Digitales", parentId = null),
        CatalogGroup(id = "g_ai", name = "IA", parentId = "g_cuentas"),
        CatalogGroup(id = "g_other", name = "Accesorios", parentId = null),
        CatalogGroup(id = "g_discounts", name = "Descuentos", parentId = null)
    )

    private val sampleProducts = listOf(
        Product(id = "p_netflix_std", name = "Netflix Estándar", groupId = "g_netflix", primaryPrice = 6.5),
        Product(id = "p_netflix_4k", name = "Netflix 4K Perfil", groupId = "g_netflix_vip", primaryPrice = 4.0),
        Product(id = "p_gemini", name = "Gemini Pró", groupId = "g_ai", primaryPrice = 12.0),
        Product(id = "p_charger", name = "Cargador USB-C", groupId = "g_other", primaryPrice = 15.0),
        Product(id = "p_promo", name = "Cupón Especial", groupId = "g_discounts", primaryPrice = 2.0)
    )

    @Test
    fun eligibleProducts_includesCuentasStreamingAndNestedSubgroupsOnly() {
        val eligible = ServiceProductMatcher.eligibleProducts(sampleProducts, sampleGroups)
        val ids = eligible.map { it.product.id }.toSet()

        assertEquals(setOf("p_netflix_std", "p_netflix_4k", "p_gemini"), ids)
        assertFalse(ids.contains("p_charger"))
        assertFalse(ids.contains("p_promo"))

        val deep = eligible.first { it.product.id == "p_netflix_4k" }
        assertEquals("Streaming › Netflix › Perfiles 4K", deep.groupPath)
    }

    @Test
    fun eligibleGroupIds_handlesParentCyclesSafely() {
        val cyclicGroups = listOf(
            CatalogGroup(id = "root", name = "Cuentas", parentId = "child"),
            CatalogGroup(id = "child", name = "Subgrupo", parentId = "root")
        )
        val ids = ServiceProductMatcher.eligibleGroupIds(cyclicGroups)
        assertEquals(setOf("root", "child"), ids)
    }

    @Test
    fun autoMatch_ignoresAccentsAndCaseAndMatchesLongestPhrase() {
        val eligible = ServiceProductMatcher.eligibleProducts(sampleProducts, sampleGroups)

        val matchedGemini = ServiceProductMatcher.autoMatch("gemini pro mensual", eligible)
        assertNotNull(matchedGemini)
        assertEquals("p_gemini", matchedGemini!!.product.id)

        val matchedNetflix = ServiceProductMatcher.autoMatch("Netflix 4K Perfil", eligible)
        assertNotNull(matchedNetflix)
        assertEquals("p_netflix_4k", matchedNetflix!!.product.id)

        assertNull(ServiceProductMatcher.autoMatch("Cargador USB-C", eligible))
    }

    @Test
    fun resolve_prefersManualLinkAndOverridePriceOverAutoMatch() {
        val eligible = ServiceProductMatcher.eligibleProducts(sampleProducts, sampleGroups)
        val links = listOf(
            ServiceProductLink(
                serviceName = "Netflix",
                productId = "p_netflix_4k",
                overridePriceUsd = 5.25
            )
        )

        val resolved = ServiceProductMatcher.resolve("Netflix", links, eligible)
        assertNotNull(resolved)
        assertTrue(resolved!!.isManualLink)
        assertEquals("p_netflix_4k", resolved.item.product.id)
        assertEquals(5.25, resolved.effectivePriceUsd!!, 0.001)
    }

    @Test
    fun serviceCostCodec_keepsV1CompatibilityAndRoundTripsLinksWithoutFakeCosts() {
        val legacyV1 = """
            {
              "version": 1,
              "currency": "USD",
              "services": [
                { "service": "Netflix", "costUsd": 3.5 }
              ]
            }
        """.trimIndent()

        val legacySnap = ServiceCostCodec.decodeSnapshot(legacyV1)
        assertEquals(1, legacySnap.costs.size)
        assertEquals("Netflix", legacySnap.costs.first().serviceName)
        assertTrue(legacySnap.links.isEmpty())

        val linksOnly = listOf(
            ServiceProductLink(serviceName = "Gemini Pro", productId = "p_gemini", overridePriceUsd = 10.5)
        )
        val encoded = ServiceCostCodec.encode(entries = emptyList(), links = linksOnly)
        val decoded = ServiceCostCodec.decodeSnapshot(encoded)
        assertTrue("Linking a product must not invent a $0 cost entry", decoded.costs.isEmpty())
        assertEquals(1, decoded.links.size)
        assertEquals("p_gemini", decoded.links.first().productId)
        assertEquals(10.5, decoded.links.first().overridePriceUsd!!, 0.001)

        val merged = ServiceCostCodec.encode(
            entries = listOf(ServiceCostEntry("Netflix", 3.5)),
            links = linksOnly
        )
        val mergedSnap = ServiceCostCodec.decodeSnapshot(merged)
        assertEquals(1, mergedSnap.costs.size)
        assertEquals(1, mergedSnap.links.size)
    }

    @Test
    fun formatUsdInputValue_formatsCleanly() {
        assertEquals("", formatUsdInputValue(null))
        assertEquals("", formatUsdInputValue(0.0))
        assertEquals("12", formatUsdInputValue(12.0))
        assertEquals("4.5", formatUsdInputValue(4.50))
        assertEquals("6.75", formatUsdInputValue(6.75))
    }
}

package com.example

import com.example.domain.logic.MarkdownManifestParser
import com.example.domain.model.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class R03RegressionTest {
    private val today = LocalDate.of(2026, 12, 29)
    private fun product(name: String, cost: String): Product = Product(
        id = name, name = name, providerPrices = listOf(ProviderPrice("p", "Proveedor", 0.0, cost))
    )
    private val products = listOf(
        product("Google IA Pro", "4"), product("CapCut", "6"),
        product("ChatGPT Plus Personal", "16"), product("ChatGPT Plus Compartido", "5"),
        product("Netflix (1 Perfil)", "3.5"), product("Netflix Cuenta Completa", "17"),
        product("OleadaTV", "2.5"), product("XuperTV", "2.5"), product("Canva Pro", "1.5"),
        Product("Spotify", "Spotify", modality = CommercialModality.PLANS, options = listOf(
            ProductOption("s1", "Spotify", "Plan individual", 7.0, costText = "5.5"),
            ProductOption("s3", "Spotify", "Oferta 3 meses", 15.0, costText = "10"),
            ProductOption("sf", "Spotify", "Plan Familiar (5 Perfiles)", 16.0, costText = "12")
        ))
    ).map { EligibleServiceProduct(it, "Cuentas y Streaming") }

    private fun entry(index: Int, service: String, amount: Double, months: Int = 1) =
        SubscriptionEntry(index + 2, "Cliente ${index % 15}", "", service, "01/12/2026",
            "01/03/2027", amount, months, if (index % 3 == 0) "" else "cuenta-compartida", SubscriptionKind.CLIENT)

    @Test fun realCase26Subscriptions() {
        val amounts = listOf(
            Triple("Surfshark VPN", 2.0, 1), Triple("Gemini Pro", 5.0, 1), Triple("Surfshark VPN", 6.0, 3),
            Triple("Gemini Pro", 8.0, 1), Triple("Perfil Netflix", 5.0, 1), Triple("Gemini Pro", 8.0, 1),
            Triple("CapCut Pro", 6.0, 1), Triple("ChatGPT Personal", 25.0, 1), Triple("OleadaTV Personal", 4.0, 1),
            Triple("XuperTV", 4.0, 1), Triple("Spotify Perfil Premium", 8.0, 1), Triple("Spotify Perfil Premium", 16.0, 3),
            Triple("Netflix Perfil Personal", 5.0, 1), Triple("OleadaTV Personal", 4.0, 1), Triple("Surfshark VPN (2 Perfiles)", 3.0, 1),
            Triple("Surfshark VPN", 2.0, 1), Triple("CapCut Pro", 6.0, 1), Triple("Canva Pro", 8.0, 1),
            Triple("Google IA Pro", 8.0, 1), Triple("Netflix Cuenta Completa", 20.0, 1), Triple("ChatGPT Compartido", 7.0, 1),
            Triple("Surfshark VPN", 2.0, 1), Triple("CapCut Pro", 8.0, 1), Triple("Google IA Pro", 8.0, 1),
            Triple("CapCut Pro", 8.0, 1), Triple("OleadaTV Personal", 4.0, 1)
        )
        val entries = amounts.mapIndexed { i, (name, amount, months) -> entry(i, name, amount, months) }
        val result = CatalogMonthlyProfit.calculate(entries, emptyList(), products, emptyList(), today, 400.0, 20.0)
        assertEquals(26, result.summary.totalClientsCount)
        assertEquals(26, result.summary.matchedCostClientsCount)
        assertEquals(175.333333, result.summary.totalRevenueUsd!!, 0.00001)
        assertEquals(109.333333, result.summary.totalCostUsd!!, 0.00001)
        assertEquals(66.0, result.summary.totalProfitUsd!!, 0.00001)
        assertTrue(result.summary.missingServices.isEmpty())
    }

    @Test fun unknownAndNegativeAreNotSilentlyDiscarded() {
        val rows = listOf(entry(0, "CapCut Pro", 3.0), entry(1, "Desconocido", 10.0))
        val result = CatalogMonthlyProfit.calculate(rows, emptyList(), products, emptyList(), today, null, 0.0)
        assertEquals(1, result.summary.matchedCostClientsCount)
        assertEquals(-3.0, result.summary.totalProfitUsd!!, 0.001)
        assertEquals(listOf("Desconocido"), result.summary.missingServices)
        assertEquals(13.0, result.summary.totalRevenueUsd!!, 0.001)
    }

    @Test fun missingImagesAndOriginalRevisionSurviveRoundTrip() {
        val original = """---
            {"id":"12345678901234567890123456789012","title":"Prueba","revision":"abcdefabcdefabcdefabcdefabcdefab","updated":"2026-12-01T00:00:00Z","images":[{"src":"datos/imagenes/foto.webp","name":"original.webp"}],"colors":["red","blue"],"planMode":"profiles","plans":[{"id":"p1","name":"Sin precio","price":"","cost":"0","inStock":false}]}
            ---
        """.trimIndent()
        val product = MarkdownManifestParser.parseMarkdownProduct("original.md", original)!!
        assertEquals("original.md", MarkdownManifestParser.productFileName(product))
        assertEquals(1, product.images.size)
        assertEquals(1, product.options.size)
        assertEquals(0, product.options.single().stock!!)
        val exported = MarkdownManifestParser.toMarkdown(product)
        assertTrue(exported.contains("abcdefabcdefabcdefabcdefabcdefab"))
        assertTrue(exported.contains("original.webp"))
        assertEquals(listOf("red", "blue"), MarkdownManifestParser.parseMarkdownProduct("original.md", exported)!!.colorIds)
        assertTrue(MarkdownManifestParser.isTrashPath("datos/historial/copia/productos/x.md"))
    }

    @Test fun sourceHeadingDoesNotCreatePhantomClient() {
        val entries = SubscriptionSheetParser.parseMatrix(listOf(
            listOf("Gestión de subscriptores de servicios"),
            listOf("Cliente", "", "Gemini Pro", "01/12/2026", "31/12/2026", "\$5", "1", "")
        ))
        assertEquals(1, entries.size)
        assertEquals(2, entries.single().sheetRowNumber)
    }
}

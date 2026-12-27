package com.example

import com.example.data.zip.ZipCatalogService
import com.example.domain.logic.CatalogSorter
import com.example.domain.logic.CommercialRules
import com.example.domain.logic.DailySuggestionsEngine
import com.example.domain.logic.MarkdownManifestParser
import com.example.domain.logic.PriceFormatter
import com.example.domain.model.AvailabilityStatus
import com.example.domain.model.CatalogFilter
import com.example.domain.model.CommercialModality
import com.example.domain.model.Product
import com.example.domain.model.ProductCondition
import com.example.domain.model.ProductOption
import com.example.domain.model.SortOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MiColeccionDomainTest {

    @Test
    fun parseBundle_readsRealV113JsonFrontmatterAndSeparateConfigs() {
        val gruposJson = """
            [{"id":"group-audio","name":"Audio","icon":"Headphones","parentId":null}]
        """.trimIndent()
        val proveedoresJson = """
            [{"id":"prov-tech","name":"TechImport","icon":"Store"}]
        """.trimIndent()
        val coloresJson = """
            [{"id":"color-titan","name":"Titanio Natural","hex":"#8E8D8A"}]
        """.trimIndent()
        // Partial manifest.json intentionally omits item-2 to ensure all .md files are still discovered
        val manifestJson = """
            {"productos":["auriculares-pro.md"],"imagenes":["182971.webp"],"papelera":["viejo.md"]}
        """.trimIndent()

        val md1 = """
            ---
            {
              "id": "auriculares-pro",
              "title": "Auriculares Pro",
              "condition": "new",
              "inStock": true,
              "features": "Cancelación activa • USB-C",
              "group": "group-audio",
              "provider": "prov-tech",
              "offers": [{"provider":"prov-tech","price":"45","cost":"30","commission":"15"}],
              "planMode": "variants",
              "plans": [
                {"id":"v1","name":"Negro","price":"45","description":"Estuche compacto","tags":["USB-C"],"provider":"prov-legacy","inStock":true},
                {"id":"v2","name":"Blanco","price":"49","description":"","tags":[],"inStock":false}
              ],
              "colors": ["color-titan"],
              "images": [{"src":"/Anuncios-Local/datos/imagenes/182971.webp","name":"182971.webp"}],
              "created": "2026-10-01T12:00:00Z",
              "updated": "2026-10-02T15:30:00Z"
            }
            ---

            Sonido inmersivo con estuche compacto.
        """.trimIndent()

        val md2 = """
            ---
            {
              "id": "plan-stream",
              "title": "Streaming HD",
              "condition": "new",
              "inStock": false,
              "planMode": "profiles",
              "plans": [{"id":"p1","name":"Mensual","price":"5.50","description":"1 pantalla","inStock":true}],
              "images": [{"src":"datos/imagenes/stream.webp","name":"stream.webp"}]
            }
            ---
            Acceso inmediato.
        """.trimIndent()

        val trashMd = """
            ---
            {"id":"trash-1","title":"Eliminado","price":"10"}
            ---
            No debe importarse.
        """.trimIndent()

        val bundle = MarkdownManifestParser.parseBundle(
            manifestJson = manifestJson,
            markdownFiles = mapOf(
                "datos/productos/auriculares-pro.md" to md1,
                "datos/productos/plan-stream.md" to md2,
                "datos/papelera/viejo.md" to trashMd
            ),
            knownImagePaths = setOf("182971.webp", "stream.webp"),
            gruposJson = gruposJson,
            proveedoresJson = proveedoresJson,
            coloresJson = coloresJson
        )

        assertEquals(2, bundle.products.size)
        assertTrue(bundle.products.none { it.id == "trash-1" })

        val prod1 = bundle.products.first { it.id == "auriculares-pro" }
        assertEquals("Auriculares Pro", prod1.name)
        assertEquals("group-audio", prod1.groupId)
        assertEquals("Audio", prod1.groupName)
        assertEquals(CommercialModality.VARIANTS, prod1.modality)
        assertEquals(AvailabilityStatus.AVAILABLE, prod1.availability)
        assertEquals("Titanio Natural", prod1.detectedColorName)
        assertEquals("#8E8D8A", prod1.detectedColorHex)
        assertEquals(listOf("Cancelación activa", "USB-C"), prod1.tags)
        assertTrue(prod1.providerIds.contains("prov-tech"))
        assertTrue(prod1.providerIds.contains("prov-legacy"))
        assertEquals(1, prod1.providerPrices.size)
        assertEquals(45.0, prod1.providerPrices.first().price, 0.001)
        assertEquals(2, prod1.options.size)
        assertEquals(0, prod1.options[1].stock)
        assertEquals(listOf("182971.webp"), prod1.images.map { it.relativePath })
        assertTrue(prod1.description.contains("Sonido inmersivo"))

        val prod2 = bundle.products.first { it.id == "plan-stream" }
        assertEquals(CommercialModality.PLANS, prod2.modality)
        assertEquals(AvailabilityStatus.OUT_OF_STOCK, prod2.availability)
        assertTrue(prod2.options.first().isPlan)

        // Round-trip check via toMarkdown
        val serialized = MarkdownManifestParser.toMarkdown(prod1)
        val reparsed = MarkdownManifestParser.parseMarkdownProduct("auriculares-pro.md", serialized)
        assertNotNull(reparsed)
        assertEquals(prod1.id, reparsed?.id)
        assertEquals(prod1.name, reparsed?.name)
        assertEquals(prod1.modality, reparsed?.modality)
        assertEquals(prod1.options.size, reparsed?.options?.size)
        assertEquals(prod1.images.map { it.relativePath }, reparsed?.images?.map { it.relativePath })
    }

    @Test
    fun parseMarkdown_supportsLegacyYamlFallback() {
        val md = """
            ---
            id: "camisa-lino"
            name: "Camisa de Lino"
            condition: "new"
            modality: "single"
            price: "25,50"
            group: "Ropa"
            tags:
              - Fresca
              - Verano
            ---
            Camisa ligera de verano.
        """.trimIndent()

        val bundle = MarkdownManifestParser.parseBundle(
            manifestJson = null,
            markdownFiles = mapOf("datos/productos/camisa-lino.md" to md)
        )

        assertEquals(1, bundle.products.size)
        val prod = bundle.products.first()
        assertEquals("Camisa de Lino", prod.name)
        assertEquals(25.5, prod.primaryPrice!!, 0.001)
        assertEquals(listOf("Fresca", "Verano"), prod.tags)
        assertEquals("Ropa", prod.groupName)
    }

    @Test
    fun inspectRealDatosZip_ifPresent_parsesAllProductsAndImages() {
        val candidates = listOf(
            java.io.File("datos.zip"),
            java.io.File("../datos.zip")
        )
        val zipFile = candidates.firstOrNull { it.exists() } ?: return
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        val db = com.example.data.local.AppDatabase.create(app)
        try {
            val service = ZipCatalogService(
                context = app,
                repository = com.example.data.repository.CatalogRepository(db, db.catalogDao()),
                mediaStorage = com.example.data.local.MediaStorageManager(app)
            )
            val summary = zipFile.inputStream().use { service.inspectStream(it, "datos.zip") }
            println("REAL datos.zip summary => products=${summary.productCount}, images=${summary.imageCount}, groups=${summary.groupCount}, providers=${summary.providerCount}, warnings=${summary.warnings.size}")
            if (summary.warnings.isNotEmpty()) {
                println("Warnings sample: ${summary.warnings.take(10)}")
            }
            assertTrue("Expected >= 190 products in datos.zip, got ${summary.productCount}", summary.productCount >= 190)
            assertTrue("Expected >= 290 images in datos.zip, got ${summary.imageCount}", summary.imageCount >= 290)
            assertTrue("Expected groups from grupos.json", summary.groupCount > 0)
            assertTrue("Expected providers from proveedores.json", summary.providerCount > 0)
        } finally {
            db.close()
        }
    }

    @Test
    fun commercialRules_requirePrimaryPriceUnlessValidOptionExists() {
        assertNotNull(
            CommercialRules.validateProductForSave(
                name = "Laptop",
                modality = CommercialModality.SINGLE_PRICE,
                primaryPriceText = "",
                options = emptyList()
            )
        )
        assertNull(
            CommercialRules.validateProductForSave(
                name = "Laptop",
                modality = CommercialModality.VARIANTS,
                primaryPriceText = "",
                options = listOf(ProductOption("o1", "p1", "16GB", 650.0))
            )
        )
        assertTrue(CommercialRules.shouldShowProviderPrices(CommercialModality.SINGLE_PRICE))
        assertTrue(!CommercialRules.shouldShowProviderPrices(CommercialModality.VARIANTS))
        assertTrue(!CommercialRules.shouldShowProviderPrices(CommercialModality.PLANS))
    }

    @Test
    fun priceFormatter_parsesCommaAndRejectsInvalidValues() {
        assertEquals(12.5, PriceFormatter.parsePositiveDouble("12,50")!!, 0.001)
        assertNull(PriceFormatter.parsePositiveDouble("0"))
        assertNull(PriceFormatter.parsePositiveDouble("-5"))
        assertNull(PriceFormatter.parsePositiveDouble("abc"))
    }

    @Test
    fun zipSanitize_blocksPathTraversalAndMacOsxMetadata() {
        assertNull(ZipCatalogService.sanitizeEntryName("../../etc/passwd"))
        assertNull(ZipCatalogService.sanitizeEntryName("__MACOSX/datos/._manifest.json"))
        assertEquals("datos/config/manifest.json", ZipCatalogService.sanitizeEntryName("datos\\config\\manifest.json"))
    }

    @Test
    fun dailySuggestions_isDeterministicForSameDate() {
        val sample = (1..5).map { idx ->
            Product(
                id = "item-$idx",
                name = "Item $idx",
                condition = if (idx % 2 == 0) ProductCondition.USED else ProductCondition.NEW,
                primaryPrice = idx * 10.0,
                availability = if (idx == 5) AvailabilityStatus.OUT_OF_STOCK else AvailabilityStatus.AVAILABLE
            )
        }
        val day = LocalDate.of(2026, 12, 23)
        val first = DailySuggestionsEngine.suggestForDate(sample, day)
        val second = DailySuggestionsEngine.suggestForDate(sample, day)
        assertEquals(first.map { it.product.id }, second.map { it.product.id })
        assertTrue(first.none { it.product.availability == AvailabilityStatus.OUT_OF_STOCK })
    }

    @Test
    fun catalogSorter_filtersAndSortsCorrectly() {
        val items = listOf(
            Product("1", "Zapatillas", primaryPrice = 80.0, groupId = "calzado", detectedColorName = "Negro"),
            Product("2", "Camisa", primaryPrice = 30.0, groupId = "ropa", detectedColorName = "Blanco"),
            Product("3", "Botas", primaryPrice = 120.0, groupId = "calzado", detectedColorName = "Negro")
        )
        val filtered = CatalogSorter.filterAndSort(
            items,
            CatalogFilter(groupId = "calzado", sortOption = SortOption.PRICE_DESC)
        )
        assertEquals(listOf("3", "1"), filtered.map { it.id })
    }

    @Test
    fun catalogViewMode_cyclesGridListCompactAndBack() {
        val m1 = com.example.domain.model.CatalogViewMode.GRID
        val m2 = m1.next()
        val m3 = m2.next()
        val m4 = m3.next()
        assertEquals(com.example.domain.model.CatalogViewMode.LIST, m2)
        assertEquals(com.example.domain.model.CatalogViewMode.COMPACT, m3)
        assertEquals(com.example.domain.model.CatalogViewMode.GRID, m4)
    }

    @Test
    fun exportEditorState_defaultsMatchPromoCardRequirements() {
        val state = com.example.ui.viewmodel.ExportEditorState()
        assertEquals(com.example.ui.viewmodel.AdCardFormat.STORY, state.format)
        assertEquals(9f / 16f, state.format.aspectRatio, 0.0001f)
        assertEquals(4, com.example.ui.viewmodel.AdCardTheme.entries.size)
        assertTrue(com.example.ui.viewmodel.AdCardTheme.entries.contains(com.example.ui.viewmodel.AdCardTheme.WHITE_PURE))
        assertEquals("App Móvil Shop", state.customFooter)
        assertEquals("+535 322 6526", state.phoneNumber)
    }

    @Test
    fun parseGroups_preservesParentIdHierarchyAndRoundTrips() {
        val gruposJson = """
            [
              {"id":"elec","name":"Electrónica","parentId":null,"sortOrder":0},
              {"id":"phones","name":"Teléfonos","parentId":"elec","sortOrder":0},
              {"id":"audio","name":"Audio","parentId":"elec","sortOrder":1},
              {"id":"self","name":"Autoreferido","parentId":"self","sortOrder":2}
            ]
        """.trimIndent()
        val bundle = MarkdownManifestParser.parseBundle(
            manifestJson = null,
            markdownFiles = emptyMap(),
            gruposJson = gruposJson
        )
        val byId = bundle.groups.associateBy { it.id }
        assertNull(byId["elec"]?.parentId)
        assertEquals("elec", byId["phones"]?.parentId)
        assertEquals("elec", byId["audio"]?.parentId)
        assertNull(byId["self"]?.parentId)

        val serialized = MarkdownManifestParser.toGroupsJson(bundle.groups)
        val reparsed = MarkdownManifestParser.parseBundle(
            manifestJson = null,
            markdownFiles = emptyMap(),
            gruposJson = serialized
        ).groups.associateBy { it.id }
        assertEquals("elec", reparsed["phones"]?.parentId)
        assertEquals("elec", reparsed["audio"]?.parentId)
    }

    @Test
    fun roomMigration1to2_addsParentIdAndPreservesExistingGroups() {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        val templateName = "test_template_v2.db"
        val dbName = "test_mig_1_2.db"
        val templateFile = app.getDatabasePath(templateName)
        val dbFile = app.getDatabasePath(dbName)
        templateFile.delete()
        dbFile.delete()
        dbFile.parentFile?.mkdirs()

        // Create a real v2 database file solely to copy all untouched v1 tables cleanly
        val templateDb = androidx.room.Room.databaseBuilder(
            app,
            com.example.data.local.AppDatabase::class.java,
            templateName
        ).allowMainThreadQueries().build()
        templateDb.openHelper.writableDatabase
        templateDb.close()
        templateFile.copyTo(dbFile, overwrite = true)
        templateFile.delete()

        // Downgrade ONLY the groups table + PRAGMA user_version back to v1 and insert a real row
        val rawDb = android.database.sqlite.SQLiteDatabase.openDatabase(dbFile.path, null, android.database.sqlite.SQLiteDatabase.OPEN_READWRITE)
        rawDb.execSQL("DROP TABLE groups")
        rawDb.execSQL("CREATE TABLE groups (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, sortOrder INTEGER NOT NULL)")
        rawDb.execSQL("INSERT INTO groups (id, name, sortOrder) VALUES ('g1', 'Tecnología', 0)")
        rawDb.version = 1
        rawDb.close()

        val migrated = androidx.room.Room.databaseBuilder(
            app,
            com.example.data.local.AppDatabase::class.java,
            dbName
        )
            .addMigrations(com.example.data.local.AppDatabase.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()

        try {
            val cursor = migrated.openHelper.readableDatabase.query("SELECT id, name, sortOrder, parentId FROM groups")
            cursor.use {
                assertTrue(it.moveToFirst())
                assertEquals("g1", it.getString(0))
                assertEquals("Tecnología", it.getString(1))
                assertEquals(0, it.getInt(2))
                assertTrue(it.isNull(3))
            }
        } finally {
            migrated.close()
            dbFile.delete()
        }
    }
}

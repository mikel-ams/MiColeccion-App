package com.example

import com.example.data.zip.ZipCatalogService
import com.example.domain.logic.AdFormatCodec
import com.example.domain.logic.CatalogSorter
import com.example.domain.logic.CommercialRules
import com.example.domain.logic.DailySuggestionsEngine
import com.example.domain.logic.MarkdownManifestParser
import com.example.domain.logic.PriceFormatter
import com.example.domain.logic.ProfitSource
import com.example.domain.logic.ProviderPricingResolver
import com.example.domain.model.AvailabilityStatus
import com.example.domain.model.CatalogFilter
import com.example.domain.model.CatalogGroup
import com.example.domain.model.CatalogLimits
import com.example.domain.model.CatalogProvider
import com.example.domain.model.CommercialModality
import com.example.domain.model.Product
import com.example.domain.model.ProductCondition
import com.example.domain.model.ProductOption
import com.example.domain.model.ProviderPrice
import com.example.domain.model.SortOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId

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
    fun roomMigration1to2to3_preservesExistingGroupsAndUpgradesSchema() {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        val templateName = "test_template_v3.db"
        val dbName = "test_mig_1_2_3.db"
        val templateFile = app.getDatabasePath(templateName)
        val dbFile = app.getDatabasePath(dbName)
        templateFile.delete()
        dbFile.delete()
        dbFile.parentFile?.mkdirs()

        val templateDb = androidx.room.Room.databaseBuilder(
            app,
            com.example.data.local.AppDatabase::class.java,
            templateName
        ).allowMainThreadQueries().build()
        templateDb.openHelper.writableDatabase
        templateDb.close()
        templateFile.copyTo(dbFile, overwrite = true)
        templateFile.delete()

        val rawDb = android.database.sqlite.SQLiteDatabase.openDatabase(
            dbFile.path,
            null,
            android.database.sqlite.SQLiteDatabase.OPEN_READWRITE
        )
        rawDb.execSQL("DROP TABLE IF EXISTS color_cache")
        rawDb.execSQL("DROP TABLE IF EXISTS daily_suggestion_history")
        rawDb.execSQL("DROP TABLE groups")
        rawDb.execSQL("CREATE TABLE groups (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, sortOrder INTEGER NOT NULL)")
        rawDb.execSQL("INSERT INTO groups (id, name, sortOrder) VALUES ('g1', 'Tecnología', 0)")
        rawDb.execSQL("DROP TABLE providers")
        rawDb.execSQL("CREATE TABLE providers (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, contactNote TEXT NOT NULL, sortOrder INTEGER NOT NULL)")
        rawDb.execSQL("DROP TABLE products")
        rawDb.execSQL(
            "CREATE TABLE products (" +
                "id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, description TEXT NOT NULL, " +
                "conditionCode TEXT NOT NULL, modalityCode TEXT NOT NULL, primaryPrice REAL, " +
                "currency TEXT NOT NULL, availabilityCode TEXT NOT NULL, groupId TEXT, " +
                "providerIdsJson TEXT NOT NULL, detectedColorHex TEXT, detectedColorName TEXT, " +
                "sortOrder INTEGER NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)"
        )
        rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_products_groupId ON products(groupId)")
        rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_products_conditionCode ON products(conditionCode)")
        rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_products_availabilityCode ON products(availabilityCode)")
        rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_products_updatedAt ON products(updatedAt)")
        rawDb.execSQL("DROP TABLE product_options")
        rawDb.execSQL(
            "CREATE TABLE product_options (" +
                "id TEXT NOT NULL PRIMARY KEY, productId TEXT NOT NULL, name TEXT NOT NULL, " +
                "price REAL NOT NULL, stock INTEGER, featuresJson TEXT NOT NULL, " +
                "sortOrder INTEGER NOT NULL, isPlan INTEGER NOT NULL, " +
                "FOREIGN KEY(productId) REFERENCES products(id) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_product_options_productId ON product_options(productId)")
        rawDb.execSQL("DROP TABLE product_provider_prices")
        rawDb.execSQL(
            "CREATE TABLE product_provider_prices (" +
                "productId TEXT NOT NULL, providerId TEXT NOT NULL, providerName TEXT NOT NULL, " +
                "price REAL NOT NULL, PRIMARY KEY(productId, providerId), " +
                "FOREIGN KEY(productId) REFERENCES products(id) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_product_provider_prices_productId ON product_provider_prices(productId)")
        rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_product_provider_prices_providerId ON product_provider_prices(providerId)")
        rawDb.execSQL("DROP TABLE muse_history")
        rawDb.execSQL(
            "CREATE TABLE muse_history (" +
                "id TEXT NOT NULL PRIMARY KEY, fileName TEXT NOT NULL, createdAt INTEGER NOT NULL, " +
                "itemCount INTEGER NOT NULL, selectedProductIdsJson TEXT NOT NULL, " +
                "selectedOptionIdsJson TEXT NOT NULL, summaryText TEXT NOT NULL)"
        )
        rawDb.version = 1
        rawDb.close()

        val migrated = androidx.room.Room.databaseBuilder(
            app,
            com.example.data.local.AppDatabase::class.java,
            dbName
        )
            .addMigrations(
                com.example.data.local.AppDatabase.MIGRATION_1_2,
                com.example.data.local.AppDatabase.MIGRATION_2_3
            )
            .allowMainThreadQueries()
            .build()

        try {
            val cursor = migrated.openHelper.readableDatabase.query(
                "SELECT id, name, sortOrder, parentId, iconName FROM groups"
            )
            cursor.use {
                assertTrue(it.moveToFirst())
                assertEquals("g1", it.getString(0))
                assertEquals("Tecnología", it.getString(1))
                assertEquals(0, it.getInt(2))
                assertTrue(it.isNull(3))
                assertEquals("Folder", it.getString(4))
            }
        } finally {
            migrated.close()
            dbFile.delete()
        }
    }

    @Test
    fun roomMigration2to3_preservesAllRowsAndCreatesV3Tables() {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        val templateName = "test_template_m23.db"
        val dbName = "test_mig_2_3.db"
        val templateFile = app.getDatabasePath(templateName)
        val dbFile = app.getDatabasePath(dbName)
        templateFile.delete()
        dbFile.delete()
        dbFile.parentFile?.mkdirs()

        val templateDb = androidx.room.Room.databaseBuilder(
            app,
            com.example.data.local.AppDatabase::class.java,
            templateName
        ).allowMainThreadQueries().build()
        templateDb.openHelper.writableDatabase
        templateDb.close()
        templateFile.copyTo(dbFile, overwrite = true)
        templateFile.delete()

        val rawDb = android.database.sqlite.SQLiteDatabase.openDatabase(
            dbFile.path,
            null,
            android.database.sqlite.SQLiteDatabase.OPEN_READWRITE
        )
        rawDb.execSQL("DROP TABLE IF EXISTS color_cache")
        rawDb.execSQL("DROP TABLE IF EXISTS daily_suggestion_history")
        rawDb.execSQL("DROP TABLE groups")
        rawDb.execSQL("CREATE TABLE groups (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, sortOrder INTEGER NOT NULL, parentId TEXT)")
        rawDb.execSQL("INSERT INTO groups VALUES ('g1', 'Audio', 0, NULL)")
        rawDb.execSQL("DROP TABLE providers")
        rawDb.execSQL("CREATE TABLE providers (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, contactNote TEXT NOT NULL, sortOrder INTEGER NOT NULL)")
        rawDb.execSQL("INSERT INTO providers VALUES ('pr1', 'Proveedor Norte', 'WhatsApp', 0)")
        rawDb.execSQL("DROP TABLE products")
        rawDb.execSQL(
            "CREATE TABLE products (" +
                "id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, description TEXT NOT NULL, " +
                "conditionCode TEXT NOT NULL, modalityCode TEXT NOT NULL, primaryPrice REAL, " +
                "currency TEXT NOT NULL, availabilityCode TEXT NOT NULL, groupId TEXT, " +
                "providerIdsJson TEXT NOT NULL, detectedColorHex TEXT, detectedColorName TEXT, " +
                "sortOrder INTEGER NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)"
        )
        rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_products_groupId ON products(groupId)")
        rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_products_conditionCode ON products(conditionCode)")
        rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_products_availabilityCode ON products(availabilityCode)")
        rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_products_updatedAt ON products(updatedAt)")
        rawDb.execSQL(
            "INSERT INTO products VALUES ('p1', 'Audífonos X', 'Graves profundos', 'new', 'variants', 40.0, 'USD', 'available', 'g1', '[\"pr1\"]', '#111111', 'Negro', 2, 1000, 2000)"
        )
        rawDb.execSQL("DROP TABLE product_options")
        rawDb.execSQL(
            "CREATE TABLE product_options (" +
                "id TEXT NOT NULL PRIMARY KEY, productId TEXT NOT NULL, name TEXT NOT NULL, " +
                "price REAL NOT NULL, stock INTEGER, featuresJson TEXT NOT NULL, " +
                "sortOrder INTEGER NOT NULL, isPlan INTEGER NOT NULL, " +
                "FOREIGN KEY(productId) REFERENCES products(id) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_product_options_productId ON product_options(productId)")
        rawDb.execSQL("INSERT INTO product_options VALUES ('o1', 'p1', 'Negro', 40.0, 5, '[\"BT 5.3\"]', 0, 0)")
        rawDb.execSQL("DROP TABLE product_provider_prices")
        rawDb.execSQL(
            "CREATE TABLE product_provider_prices (" +
                "productId TEXT NOT NULL, providerId TEXT NOT NULL, providerName TEXT NOT NULL, " +
                "price REAL NOT NULL, PRIMARY KEY(productId, providerId), " +
                "FOREIGN KEY(productId) REFERENCES products(id) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_product_provider_prices_productId ON product_provider_prices(productId)")
        rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_product_provider_prices_providerId ON product_provider_prices(providerId)")
        rawDb.execSQL("INSERT INTO product_provider_prices VALUES ('p1', 'pr1', 'Proveedor Norte', 38.0)")
        rawDb.execSQL("DROP TABLE muse_history")
        rawDb.execSQL(
            "CREATE TABLE muse_history (" +
                "id TEXT NOT NULL PRIMARY KEY, fileName TEXT NOT NULL, createdAt INTEGER NOT NULL, " +
                "itemCount INTEGER NOT NULL, selectedProductIdsJson TEXT NOT NULL, " +
                "selectedOptionIdsJson TEXT NOT NULL, summaryText TEXT NOT NULL)"
        )
        rawDb.execSQL("INSERT INTO muse_history VALUES ('m1', 'muse.zip', 3000, 1, '[\"p1\"]', '[\"o1\"]', 'Audífonos X')")
        rawDb.version = 2
        rawDb.close()

        val migrated = androidx.room.Room.databaseBuilder(
            app,
            com.example.data.local.AppDatabase::class.java,
            dbName
        )
            .addMigrations(com.example.data.local.AppDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()

        try {
            val db = migrated.openHelper.readableDatabase
            db.query("SELECT id, revision, colorIdsJson FROM products WHERE id = 'p1'").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("p1", c.getString(0))
                assertEquals(0, c.getInt(1))
                assertEquals("[]", c.getString(2))
            }
            db.query("SELECT id, iconName FROM providers WHERE id = 'pr1'").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("Store", c.getString(1))
            }
            db.query("SELECT id, costText, commissionText, legacyProviderId FROM product_options WHERE id = 'o1'").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("", c.getString(1))
                assertEquals("", c.getString(2))
                assertTrue(c.isNull(3))
            }
            db.query("SELECT productId, costText, commissionText FROM product_provider_prices WHERE productId = 'p1'").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("", c.getString(1))
                assertEquals("", c.getString(2))
            }
            db.query("SELECT id, deliveredAt, isArchived FROM muse_history WHERE id = 'm1'").use { c ->
                assertTrue(c.moveToFirst())
                assertTrue(c.isNull(1))
                assertEquals(0, c.getInt(2))
            }
            db.query("SELECT COUNT(*) FROM color_cache").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(0, c.getInt(0))
            }
            db.query("SELECT COUNT(*) FROM daily_suggestion_history").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(0, c.getInt(0))
            }
        } finally {
            migrated.close()
            dbFile.delete()
        }
    }

    @Test
    fun roundTrip_preservesRevisionColorIdsCostsIconAndAllConfigJsons() {
        val groups = listOf(CatalogGroup("g-tech", "Tecnología", 0, null, "Devices"))
        val providers = listOf(CatalogProvider("p-norte", "Norte", "Tel", 0, "LocalShipping", "#00B894"))
        val product = Product(
            id = "cable-usb",
            name = "Cable USB-C",
            description = "Carga rápida 100W",
            primaryPrice = 12.0,
            groupId = "g-tech",
            groupName = "Tecnología",
            providerIds = listOf("p-norte"),
            providerPrices = listOf(
                ProviderPrice("p-norte", "Norte", 12.0, costText = "7.5", commissionText = "4.5")
            ),
            options = listOf(
                ProductOption(
                    id = "opt-1",
                    productId = "cable-usb",
                    name = "1 metro",
                    price = 12.0,
                    features = listOf("Trenzado"),
                    costText = "7.5",
                    commissionText = "4.5",
                    legacyProviderId = "p-norte"
                )
            ),
            tags = listOf("USB-C", "Carga rápida"),
            detectedColorHex = "#222222",
            detectedColorName = "Negro Mate",
            sortOrder = 0,
            revision = 4,
            colorIds = listOf("color-negro-mate")
        )

        val md = MarkdownManifestParser.toMarkdown(product)
        val gruposJson = MarkdownManifestParser.toGroupsJson(groups)
        val proveedoresJson = MarkdownManifestParser.toProvidersJson(providers)
        val etiquetasJson = MarkdownManifestParser.toTagsJson(listOf(product))
        val ordenJson = MarkdownManifestParser.toProductOrderJson(listOf(product))
        val coloresJson = MarkdownManifestParser.toColorsJson(listOf(product))
        val ajustesJson = MarkdownManifestParser.toSettingsJson(theme = "dark", glass = "liquid")

        val reparsed = MarkdownManifestParser.parseBundle(
            manifestJson = null,
            markdownFiles = mapOf("datos/productos/cable-usb.md" to md),
            gruposJson = gruposJson,
            proveedoresJson = proveedoresJson,
            coloresJson = coloresJson,
            etiquetasJson = etiquetasJson,
            ordenProductosJson = ordenJson,
            ajustesJson = ajustesJson
        )

        assertEquals("Devices", reparsed.groups.first().iconName)
        assertEquals("LocalShipping", reparsed.providers.first().iconName)
        assertEquals("#00B894", reparsed.providers.first().accentHex)
        assertTrue(reparsed.tagsCatalog.contains("USB-C"))
        assertEquals(listOf("cable-usb"), reparsed.customProductOrder)
        assertNotNull(reparsed.rawSettingsJson)
        assertTrue(reparsed.colors.any { it.name == "Negro Mate" && it.hex == "#222222" })

        val out = reparsed.products.first()
        assertEquals(4, out.revision)
        assertEquals(listOf("color-negro-mate"), out.colorIds)
        assertEquals("7.5", out.providerPrices.first().costText)
        assertEquals("4.5", out.providerPrices.first().commissionText)
        assertEquals("7.5", out.options.first().costText)
        assertEquals("4.5", out.options.first().commissionText)
        assertEquals("p-norte", out.options.first().legacyProviderId)
    }

    @Test
    fun zipSanitize_allowsDoubleDotInFilenameAndBlocksTraversalNullAndDrive() {
        assertEquals("datos/imagenes/cable..usb.webp", ZipCatalogService.sanitizeEntryName("datos/imagenes/cable..usb.webp"))
        assertNull(ZipCatalogService.sanitizeEntryName("../secret.txt"))
        assertNull(ZipCatalogService.sanitizeEntryName("datos/../secret.txt"))
        assertNull(ZipCatalogService.sanitizeEntryName("datos/bad\u0000name.md"))
        assertNull(ZipCatalogService.sanitizeEntryName("C:/Windows/win.ini"))
        assertNull(ZipCatalogService.sanitizeEntryName("/absolute/path.md"))
    }

    @Test
    fun ftsCandidateFiltering_respectsActiveGroupAndAvailabilityFilters() {
        val products = listOf(
            Product("p1", "Cargador A", groupId = "elec", availability = AvailabilityStatus.AVAILABLE),
            Product("p2", "Cargador B", groupId = "hogar", availability = AvailabilityStatus.AVAILABLE),
            Product("p3", "Cargador C", groupId = "elec", availability = AvailabilityStatus.OUT_OF_STOCK)
        )
        val filter = CatalogFilter(
            query = "cargador",
            groupId = "elec",
            availability = AvailabilityStatus.AVAILABLE
        )
        val extraCandidates = products.filter { it.id in setOf("p2", "p3") }
        val filteredExtras = CatalogSorter.filterAndSort(extraCandidates, filter.copy(query = ""))
        assertTrue("Non-matching group/availability FTS hits must be excluded", filteredExtras.isEmpty())
    }

    @Test
    fun dailySuggestions_usesHavanaZoneAndPenalizesRecentlyShown() {
        assertEquals(ZoneId.of("America/Havana"), DailySuggestionsEngine.HAVANA_ZONE)
        val sample = (1..6).map { idx ->
            Product(
                id = "prod-$idx",
                name = "Producto $idx",
                primaryPrice = idx * 10.0,
                availability = AvailabilityStatus.AVAILABLE
            )
        }
        val day = LocalDate.of(2026, 12, 27)
        val initial = DailySuggestionsEngine.suggestForDate(sample, day, maxItems = 3)
        val initialIds = initial.map { it.product.id }.toSet()
        val nextDayAvoid = DailySuggestionsEngine.suggestForDate(
            products = sample,
            date = day,
            maxItems = 3,
            recentlyShownIds = initialIds
        )
        assertTrue(
            "Recently shown IDs should be pushed behind fresh items",
            nextDayAvoid.none { it.product.id in initialIds }
        )
    }

    @Test
    fun adFormatCodec_parsesSingleAndVariantBlocksAndValidatesErrors() {
        val singleRaw = "$15 USD\nLámpara LED. Recargable, 3 niveles."
        val single = AdFormatCodec.parse(singleRaw).getOrThrow()
        assertEquals("Lámpara LED", single.name)
        assertEquals(15.0, single.primaryPrice!!, 0.001)
        assertEquals("Recargable, 3 niveles", single.description)
        assertTrue(single.variants.isEmpty())

        val formatted = AdFormatCodec.format(
            Product(
                id = "lamp",
                name = "Lámpara LED",
                description = "Recargable",
                primaryPrice = 15.0,
                tags = listOf("LED")
            )
        )
        assertEquals("$15 USD\nLámpara LED. Recargable. LED.", formatted)

        val variantsRaw = """
            $20 USD
            Cable HDMI. 2 metros, 4K.

            $35 USD
            Cable HDMI. 5 metros, 8K.
        """.trimIndent()
        val variants = AdFormatCodec.parse(variantsRaw).getOrThrow()
        assertEquals("Cable HDMI", variants.name)
        assertNull(variants.primaryPrice)
        assertEquals(2, variants.variants.size)
        assertEquals("2 metros", variants.variants[0].label)
        assertEquals(20.0, variants.variants[0].price, 0.001)
        assertEquals(35.0, variants.variants[1].price, 0.001)

        val mismatch = AdFormatCodec.parse(
            "$10 USD\nItem A. Uno.\n\n$20 USD\nItem B. Dos."
        )
        assertFalse(mismatch.isSuccess)

        val badPrice = AdFormatCodec.parse("15 dolares\nProducto. detalle.")
        assertFalse(badPrice.isSuccess)
    }

    @Test
    fun museLimit_matchesV113MaxOf200Products() {
        assertEquals(200, CatalogLimits.MAX_MUSE_PRODUCTS)
    }

    @Test
    fun parseNonNegativeAmount_handlesSeparatorsCurrencyZeroAndInvalid() {
        assertEquals(7.5, PriceFormatter.parseNonNegativeAmount("7.5")!!, 0.0001)
        assertEquals(7.5, PriceFormatter.parseNonNegativeAmount("7,50")!!, 0.0001)
        assertEquals(12.34, PriceFormatter.parseNonNegativeAmount("$ 12.34 USD")!!, 0.0001)
        assertEquals(1250.5, PriceFormatter.parseNonNegativeAmount("1,250.50")!!, 0.0001)
        assertEquals(1250.5, PriceFormatter.parseNonNegativeAmount("1.250,50")!!, 0.0001)
        assertEquals(1250.0, PriceFormatter.parseNonNegativeAmount("1,250")!!, 0.0001)
        assertEquals(0.0, PriceFormatter.parseNonNegativeAmount("0")!!, 0.0001)
        assertNull(PriceFormatter.parseNonNegativeAmount(""))
        assertNull(PriceFormatter.parseNonNegativeAmount("sin costo"))
        assertNull(PriceFormatter.parseNonNegativeAmount("-5"))
    }

    @Test
    fun providerPricingResolver_mergesAllProvidersAndPrioritizesSavedCommission() {
        val providers = listOf(
            CatalogProvider("p1", "Norte", "", 0),
            CatalogProvider("p2", "Sur", "", 1),
            CatalogProvider("p3", "Centro", "", 2)
        )
        val product = Product(
            id = "gemini-pro",
            name = "Gemini Pro",
            primaryPrice = 20.0,
            currency = "USD",
            providerIds = listOf("p1", "p2", "p3"),
            providerPrices = listOf(
                ProviderPrice("p1", "Norte", price = 20.0, costText = "12", commissionText = "6.5"),
                ProviderPrice("p2", "", price = 18.0, costText = "11,50", commissionText = ""),
                // Offer with sale price only (no cost/commission) must NOT treat sale price as cost
                ProviderPrice("p-extra", "Extra", price = 19.0, costText = "", commissionText = "")
            )
        )

        val resolved = ProviderPricingResolver.resolveOffers(product, providers)
        // p1, p2, p-extra, plus p3 from providerIds (4 unique providers total)
        assertEquals(4, resolved.size)

        val p1 = resolved.first { it.providerId == "p1" }
        assertEquals(12.0, p1.costPrice!!, 0.0001)
        assertEquals(20.0, p1.salePrice!!, 0.0001)
        assertEquals(6.5, p1.profit!!, 0.0001)
        assertEquals(ProfitSource.SAVED_COMMISSION, p1.profitSource)

        val p2 = resolved.first { it.providerId == "p2" }
        assertEquals("Sur", p2.providerName)
        assertEquals(11.5, p2.costPrice!!, 0.0001)
        assertEquals(18.0, p2.salePrice!!, 0.0001)
        assertEquals(6.5, p2.profit!!, 0.0001)
        assertEquals(ProfitSource.COMPUTED_MARGIN, p2.profitSource)

        val pExtra = resolved.first { it.providerId == "p-extra" }
        assertNull(pExtra.costPrice)
        assertNull(pExtra.profit)
        assertNull(pExtra.profitSource)

        val p3 = resolved.first { it.providerId == "p3" }
        assertEquals("Centro", p3.providerName)
        assertNull(p3.costPrice)
        assertEquals(20.0, p3.salePrice!!, 0.0001)
        assertTrue(p3.usesProductPrimaryPrice)
        assertNull(p3.profit)
    }

    @Test
    fun providerPricingResolver_readsCostTextNeverSalePriceAndConvertsCup() {
        val saleOnly = ProviderPrice("p1", "Norte", price = 5000.0, costText = "", commissionText = "")
        assertNull(ProviderPricingResolver.resolveCatalogUnitCostUsd("CUP", saleOnly, baseRateCup = 400.0))

        val withCost = ProviderPrice("p1", "Norte", price = 5000.0, costText = "3200", commissionText = "800")
        assertEquals(8.0, ProviderPricingResolver.resolveCatalogUnitCostUsd("CUP", withCost, baseRateCup = 400.0)!!, 0.0001)
        assertEquals(2.0, ProviderPricingResolver.resolveCatalogUnitCommissionUsd("CUP", withCost, baseRateCup = 400.0)!!, 0.0001)
        assertNull(ProviderPricingResolver.resolveCatalogUnitCostUsd("CUP", withCost, baseRateCup = null))
    }

    @Test
    fun markdownParser_preservesCostOnlyOffersWithoutSettingZeroPrimaryPrice() {
        val md = """
            ---
            {
              "id": "netflix-4k",
              "title": "Netflix 4K",
              "price": "15",
              "currency": "USD",
              "offers": [
                { "provider": "prov-a", "cost": "8.50", "commission": "5.00" },
                { "provider": "prov-b", "price": "16", "cost": "9", "commission": "" }
              ]
            }
            ---
            Cuenta individual.
        """.trimIndent()

        val parsed = MarkdownManifestParser.parseBundle(
            manifestJson = null,
            markdownFiles = mapOf("datos/productos/netflix-4k.md" to md),
            gruposJson = null,
            proveedoresJson = null,
            coloresJson = null,
            etiquetasJson = null,
            ordenProductosJson = null,
            ajustesJson = null
        )
        val prod = parsed.products.first()
        assertEquals(15.0, prod.primaryPrice!!, 0.0001)
        assertEquals(2, prod.providerPrices.size)
        val offerA = prod.providerPrices.first { it.providerId == "prov-a" }
        assertEquals(0.0, offerA.price, 0.0001)
        assertEquals("8.50", offerA.costText)
        assertEquals("5.00", offerA.commissionText)

        // Round-trip export must not write "price":"0" for cost-only offers
        val exported = MarkdownManifestParser.toMarkdown(prod)
        assertFalse(exported.contains("\"price\":\"0\""))
        val reparsed = MarkdownManifestParser.parseBundle(
            manifestJson = null,
            markdownFiles = mapOf("datos/productos/netflix-4k.md" to exported),
            gruposJson = null,
            proveedoresJson = null,
            coloresJson = null,
            etiquetasJson = null,
            ordenProductosJson = null,
            ajustesJson = null
        ).products.first()
        assertEquals("8.50", reparsed.providerPrices.first { it.providerId == "prov-a" }.costText)
        assertEquals("5.00", reparsed.providerPrices.first { it.providerId == "prov-a" }.commissionText)
    }
}

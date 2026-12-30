package com.example.domain.logic

import com.example.domain.model.AvailabilityStatus
import com.example.domain.model.CatalogGroup
import com.example.domain.model.CatalogProvider
import com.example.domain.model.CommercialModality
import com.example.domain.model.Product
import com.example.domain.model.ProductCondition
import com.example.domain.model.ProductImage
import com.example.domain.model.ProductOption
import com.example.domain.model.ProviderPrice
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.util.Locale
import java.util.UUID

data class ColorDefinition(
    val id: String,
    val name: String,
    val hex: String
)

data class ParsedCatalogBundle(
    val products: List<Product>,
    val groups: List<CatalogGroup>,
    val providers: List<CatalogProvider>,
    val colors: List<ColorDefinition> = emptyList(),
    val tagsCatalog: List<String> = emptyList(),
    val customProductOrder: List<String> = emptyList(),
    val rawSettingsJson: String? = null,
    val warnings: List<String> = emptyList()
)

/**
 * Parses and serializes Mi Colección v1.13.3 `datos/` archives and workspace folders.
 *
 * Faithful to `scripts/storage.js` & `scripts/service-plans.js`:
 * - Supports separate config files: `grupos.json`, `proveedores.json`, `colores.json`, `etiquetas.json`,
 *   `orden-productos.json`, `ajustes.json`, and `manifest.json`.
 * - Supports JSON frontmatter inside `--- { ... } ---` (the exact format in `datos.zip`),
 *   plus fallback YAML-like frontmatter for legacy bundles.
 * - Preserves internal round-trip fields (`revision`, `colorIds`, `cost`, `commission`, `plan.provider`)
 *   without ever exposing cost/commission in UI listings or Muse packages.
 * - Maps `planMode` (`single`/`variants`/`profiles`) + `plans` -> `ProductOption` list,
 *   promoting any legacy `plan.provider` to the product's `providerIds`.
 * - Maps `images` objects (`{ src, name }`) by basename so legacy `/Anuncios-Local/datos/imagenes/...`
 *   paths resolve cleanly.
 * - Resolves color IDs through `colores.json`.
 */
object MarkdownManifestParser {

    fun parseBundle(
        manifestJson: String?,
        markdownFiles: Map<String, String>,
        knownImagePaths: Set<String> = emptySet(),
        gruposJson: String? = null,
        proveedoresJson: String? = null,
        coloresJson: String? = null,
        etiquetasJson: String? = null,
        ordenProductosJson: String? = null,
        ajustesJson: String? = null
    ): ParsedCatalogBundle {
        val warnings = mutableListOf<String>()
        val groupsMap = linkedMapOf<String, CatalogGroup>()
        val providersMap = linkedMapOf<String, CatalogProvider>()
        val colorsMap = linkedMapOf<String, ColorDefinition>()
        val tagsCatalog = linkedSetOf<String>()
        val customOrderIds = mutableListOf<String>()
        val products = mutableListOf<Product>()

        // 1. Parse separate config JSON files (real Mi Colección v1.13.3 format)
        if (!gruposJson.isNullOrBlank()) {
            parseGroupsArray(gruposJson, groupsMap, warnings)
        }
        if (!proveedoresJson.isNullOrBlank()) {
            parseProvidersArray(proveedoresJson, providersMap, warnings)
        }
        if (!coloresJson.isNullOrBlank()) {
            parseColorsArray(coloresJson, colorsMap, warnings)
        }
        if (!etiquetasJson.isNullOrBlank()) {
            parseTagsCatalog(etiquetasJson, tagsCatalog, warnings)
        }
        if (!ordenProductosJson.isNullOrBlank()) {
            parseProductOrderJson(ordenProductosJson, customOrderIds, warnings)
        }

        // 2. Also support unified manifest.json format (backwards compatibility)
        if (!manifestJson.isNullOrBlank()) {
            try {
                val root = JSONObject(manifestJson.stripBom())
                root.optJSONArray("groups")?.let { arr ->
                    parseGroupsFromJsonArray(arr, groupsMap)
                }
                root.optJSONArray("providers")?.let { arr ->
                    parseProvidersFromJsonArray(arr, providersMap)
                }
                root.optJSONArray("products")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val parsed = parseProductJsonObject(
                            obj = obj,
                            fallbackOrder = i,
                            bodyDescription = "",
                            groupsMap = groupsMap,
                            providersMap = providersMap,
                            colorsMap = colorsMap,
                            knownImagePaths = knownImagePaths
                        )
                        if (parsed != null) products.add(parsed)
                    }
                }
            } catch (e: Exception) {
                warnings.add("manifest.json no pudo leerse por completo: ${e.message ?: "formato inválido"}")
            }
        }

        // 3. Parse ALL markdown files (ignoring papelera/trash!)
        val seenMarkdownIds = mutableSetOf<String>()
        val byIdIndex = products.mapIndexed { idx, p -> p.id to idx }.toMap().toMutableMap()
        markdownFiles.entries
            .filterNot { (path, _) -> isTrashPath(path) }
            .forEachIndexed { index, (path, content) ->
                try {
                    val product = parseMarkdownProduct(
                        fileName = path.substringAfterLast('/'),
                        rawContent = content,
                        fallbackOrder = products.size + index,
                        groupsMap = groupsMap,
                        providersMap = providersMap,
                        colorsMap = colorsMap,
                        knownImagePaths = knownImagePaths
                    )
                    if (product != null) {
                        require(seenMarkdownIds.add(product.id)) { "ID duplicado: ${product.id}" }
                        val existingIdx = byIdIndex[product.id]
                        if (existingIdx != null) {
                            products[existingIdx] = product
                        } else {
                            byIdIndex[product.id] = products.size
                            products.add(product)
                        }
                    }
                } catch (e: Exception) {
                    warnings.add("No se pudo interpretar $path: ${e.message ?: "error"}")
                }
            }

        // 4. Apply custom product order from `orden-productos.json` if present
        val orderedProducts = if (customOrderIds.isNotEmpty()) {
            val rank = customOrderIds.withIndex().associate { (idx, pid) -> pid to idx }
            products.mapIndexed { idx, p ->
                val customIdx = rank[p.id]
                if (customIdx != null) p.copy(sortOrder = customIdx)
                else p.copy(sortOrder = customOrderIds.size + idx)
            }
        } else {
            products
        }

        return ParsedCatalogBundle(
            products = orderedProducts,
            groups = groupsMap.values.toList(),
            providers = providersMap.values.toList(),
            colors = colorsMap.values.toList(),
            tagsCatalog = tagsCatalog.toList(),
            customProductOrder = customOrderIds.toList(),
            rawSettingsJson = ajustesJson?.stripBom()?.takeIf { it.isNotBlank() },
            warnings = warnings
        )
    }

    fun parseMarkdownProduct(
        fileName: String,
        rawContent: String,
        fallbackOrder: Int = 0,
        groupsMap: MutableMap<String, CatalogGroup> = linkedMapOf(),
        providersMap: MutableMap<String, CatalogProvider> = linkedMapOf(),
        colorsMap: Map<String, ColorDefinition> = emptyMap(),
        knownImagePaths: Set<String> = emptySet()
    ): Product? {
        val normalized = rawContent.stripBom().replace("\r\n", "\n").replace("\r", "\n").trimStart()
        val (frontmatterText, bodyText) = extractFrontmatter(normalized)

        val trimmedFront = frontmatterText.trim()
        if (trimmedFront.startsWith("{")) {
            val obj = JSONObject(trimmedFront)
            obj.put("_androidSourceFile", fileName)
            return parseProductJsonObject(
                obj = obj,
                fallbackOrder = fallbackOrder,
                bodyDescription = bodyText.trim(),
                groupsMap = groupsMap,
                providersMap = providersMap,
                colorsMap = colorsMap,
                knownImagePaths = knownImagePaths
            )
        }

        // Legacy YAML-like fallback for older exported files
        return parseYamlFallback(
            fileName = fileName,
            frontmatterText = frontmatterText,
            bodyText = bodyText,
            fallbackOrder = fallbackOrder,
            groupsMap = groupsMap,
            providersMap = providersMap,
            knownImagePaths = knownImagePaths
        )
    }

    private fun parseProductJsonObject(
        obj: JSONObject,
        fallbackOrder: Int,
        bodyDescription: String,
        groupsMap: MutableMap<String, CatalogGroup>,
        providersMap: MutableMap<String, CatalogProvider>,
        colorsMap: Map<String, ColorDefinition>,
        knownImagePaths: Set<String>
    ): Product? {
        val title = obj.optString("title")
            .ifBlank { obj.optString("name") }
            .ifBlank { obj.optString("nombre") }
            .trim()
        if (title.isBlank()) return null

        val id = obj.optString("id").trim().ifBlank { slugify(title) }

        // Group ID + Name resolution
        val rawGroupRef = obj.optString("group")
            .ifBlank { obj.optString("groupId") }
            .ifBlank { obj.optString("grupo") }
            .trim()
        val rawGroupName = obj.optString("groupName").trim()
        val resolvedGroup: CatalogGroup? = if (rawGroupRef.isNotBlank()) {
            groupsMap[rawGroupRef]
                ?: groupsMap.values.firstOrNull { it.name.equals(rawGroupRef, ignoreCase = true) }
                ?: run {
                    val label = rawGroupName.ifBlank { prettifyGroupId(rawGroupRef) }
                    val g = CatalogGroup(rawGroupRef, label, groupsMap.size)
                    groupsMap[rawGroupRef] = g
                    g
                }
        } else null

        // Tags & bullet-separated features (`"256GB • Libres de fábrica"`)
        val tags = mutableListOf<String>()
        obj.optJSONArray("tags")?.let { arr ->
            for (i in 0 until arr.length()) {
                val t = arr.optString(i).trim()
                if (t.isNotBlank() && tags.none { it.equals(t, ignoreCase = true) }) tags.add(t)
            }
        }
        if (tags.isEmpty()) {
            val featuresStr = obj.optString("features", "")
            if (featuresStr.isNotBlank()) {
                featuresStr.split(Regex("\\s*•\\s*|\\s*\\|\\s*"))
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .forEach { t ->
                        if (tags.none { it.equals(t, ignoreCase = true) }) tags.add(t)
                    }
            }
        }
        obj.optString("shortDescription").trim().takeIf { it.isNotBlank() }?.let { sd ->
            if (tags.none { it.equals(sd, ignoreCase = true) }) tags.add(sd)
        }

        // Providers (from `provider`, `providerIds`, `providers`, `offers`, and legacy `plans[].provider`)
        val providerIds = linkedSetOf<String>()
        val rawMainProvider = obj.optString("provider").trim()
        if (rawMainProvider.isNotBlank() && rawMainProvider != "null") {
            ensureProvider(rawMainProvider, providersMap)?.let(providerIds::add)
        }
        obj.optJSONArray("providerIds")?.let { arr ->
            for (i in 0 until arr.length()) {
                ensureProvider(arr.optString(i).trim(), providersMap)?.let(providerIds::add)
            }
        }
        obj.optJSONArray("providers")?.let { arr ->
            for (i in 0 until arr.length()) {
                ensureProvider(arr.optString(i).trim(), providersMap)?.let(providerIds::add)
            }
        }

        // Offers -> providerPrices (preserves sale price, provider cost, and saved commission)
        val providerPrices = mutableListOf<ProviderPrice>()
        obj.optJSONArray("offers")?.let { arr ->
            for (i in 0 until arr.length()) {
                val offer = arr.optJSONObject(i) ?: continue
                val pRef = offer.optString("provider", offer.optString("providerId", "")).trim()
                val pId = ensureProvider(pRef, providersMap) ?: continue
                providerIds.add(pId)
                val pName = providersMap[pId]?.name ?: prettifyProviderId(pId)
                val offerPrice = parseJsonPositiveDouble(offer.opt("price"))
                val costText = offer.optString("cost", "").trim()
                val commissionText = offer.optString("commission", "").trim()
                if (offerPrice != null || costText.isNotBlank() || commissionText.isNotBlank()) {
                    providerPrices.removeAll { it.providerId == pId }
                    providerPrices.add(
                        ProviderPrice(
                            providerId = pId,
                            providerName = pName,
                            price = offerPrice ?: 0.0,
                            costText = costText,
                            commissionText = commissionText
                        )
                    )
                }
            }
        }
        obj.optJSONArray("providerPrices")?.let { arr ->
            for (i in 0 until arr.length()) {
                val pp = arr.optJSONObject(i) ?: continue
                val pId = ensureProvider(pp.optString("providerId").trim(), providersMap) ?: continue
                providerIds.add(pId)
                val price = parseJsonPositiveDouble(pp.opt("price"))
                val costText = pp.optString("cost", "").trim()
                val commissionText = pp.optString("commission", "").trim()
                if (price != null || costText.isNotBlank() || commissionText.isNotBlank()) {
                    val pName = pp.optString("providerName").ifBlank { providersMap[pId]?.name ?: pId }
                    providerPrices.removeAll { it.providerId == pId }
                    providerPrices.add(
                        ProviderPrice(
                            providerId = pId,
                            providerName = pName,
                            price = price ?: 0.0,
                            costText = costText,
                            commissionText = commissionText
                        )
                    )
                }
            }
        }

        if (!obj.has("offers") && !obj.has("providerPrices")) {
            val price = parseJsonPositiveDouble(obj.opt("price"))
            if (price != null) providerIds.forEach { pid ->
                providerPrices.add(ProviderPrice(pid, providersMap[pid]?.name ?: pid, price, obj.optString("cost"), obj.optString("commission")))
            }
        }

        // Plans / Variants (`planMode` + `plans` or legacy `options`)
        val rawPlanMode = obj.optString("planMode")
            .ifBlank { obj.optString("modality") }
            .ifBlank { obj.optString("modalidad") }
            .trim()
            .lowercase(Locale.ROOT)
        val rawPlansArr = obj.optJSONArray("plans") ?: obj.optJSONArray("options")
        val options = mutableListOf<ProductOption>()
        if (rawPlansArr != null) {
            for (i in 0 until rawPlansArr.length()) {
                val o = rawPlansArr.optJSONObject(i) ?: continue
                val oName = o.optString("name", o.optString("nombre", "")).trim()
                if (oName.isBlank()) continue
                val oPrice = parseJsonPositiveDouble(o.opt("price")) ?: parseJsonPositiveDouble(o.opt("precio")) ?: 0.0
                // Keep unpriced and unavailable options for round-trip fidelity.

                // Legacy rule: promote provider attached to variant up to product general providers
                val legacyOptProv = o.optString("provider", o.optString("proveedor", "")).trim()
                if (legacyOptProv.isNotBlank() && legacyOptProv != "null") {
                    ensureProvider(legacyOptProv, providersMap)?.let(providerIds::add)
                }

                val oFeatures = mutableListOf<String>()
                o.optJSONArray("tags")?.let { ta ->
                    for (j in 0 until ta.length()) ta.optString(j).trim().takeIf { it.isNotBlank() }?.let(oFeatures::add)
                }
                o.optJSONArray("features")?.let { fa ->
                    for (j in 0 until fa.length()) fa.optString(j).trim().takeIf { it.isNotBlank() }?.let { f ->
                        if (oFeatures.none { it.equals(f, ignoreCase = true) }) oFeatures.add(f)
                    }
                }
                val optDesc = o.optString("description", "").trim()
                if (optDesc.isNotBlank() && oFeatures.none { it.equals(optDesc, ignoreCase = true) }) {
                    oFeatures.add(optDesc)
                }

                val optInStock = when {
                    !o.has("inStock") || o.isNull("inStock") -> null
                    o.opt("inStock") is Boolean -> if (o.optBoolean("inStock")) 1 else 0
                    else -> if (o.optString("inStock").equals("out", ignoreCase = true)) 0 else 1
                }
                val stockVal = if (o.has("stock") && !o.isNull("stock")) o.optInt("stock") else optInStock

                val isPlan = rawPlanMode == "profiles" || rawPlanMode == "plans" || rawPlanMode == "planes" || o.optBoolean("isPlan", false)
                options.add(
                    ProductOption(
                        id = o.optString("id").ifBlank { "${id}_opt_$i" },
                        productId = id,
                        name = oName,
                        price = oPrice,
                        stock = stockVal,
                        features = oFeatures,
                        sortOrder = o.optInt("sortOrder", i),
                        isPlan = isPlan,
                        costText = o.optString("cost", "").trim(),
                        commissionText = o.optString("commission", "").trim(),
                        legacyProviderId = legacyOptProv.takeIf { it.isNotBlank() && it != "null" }
                    )
                )
            }
        }

        val modality = when {
            rawPlanMode == "profiles" || rawPlanMode == "plans" || rawPlanMode == "planes" -> CommercialModality.PLANS
            rawPlanMode == "variants" || rawPlanMode == "variantes" -> CommercialModality.VARIANTS
            options.isNotEmpty() -> CommercialModality.VARIANTS
            else -> CommercialModality.SINGLE_PRICE
        }

        // Availability (`inStock` boolean OR `availability` string)
        val availability = when {
            options.isNotEmpty() && options.all { it.stock == 0 } -> AvailabilityStatus.OUT_OF_STOCK
            obj.has("availability") && obj.optString("availability").isNotBlank() ->
                AvailabilityStatus.fromCode(obj.optString("availability"))
            obj.has("inStock") && !obj.isNull("inStock") -> {
                val rawStock = obj.opt("inStock")
                val inStock = when (rawStock) {
                    is Boolean -> rawStock
                    is String -> rawStock.equals("true", ignoreCase = true) || rawStock.equals("in", ignoreCase = true)
                    else -> true
                }
                if (inStock) AvailabilityStatus.AVAILABLE else AvailabilityStatus.OUT_OF_STOCK
            }
            else -> AvailabilityStatus.AVAILABLE
        }

        // Images (array of objects `{ "src": "...", "name": "..." }` OR strings)
        val imageLookupByBase = knownImagePaths.associateBy { it.substringAfterLast('/').lowercase(Locale.ROOT) }
        val images = mutableListOf<ProductImage>()
        obj.optJSONArray("images")?.let { arr ->
            for (i in 0 until arr.length()) {
                val raw = arr.opt(i) ?: continue
                val srcPath = when (raw) {
                    is JSONObject -> raw.optString("src").ifBlank { raw.optString("path") }.ifBlank { raw.optString("name") }
                    is String -> raw
                    else -> ""
                }.trim()
                if (srcPath.isBlank()) continue
                val baseName = srcPath.substringAfterLast('/').substringAfterLast('\\')
                val resolved = imageLookupByBase[baseName.lowercase(Locale.ROOT)] ?: baseName
                images.add(
                    ProductImage(
                        id = "${id}_img_$i",
                        productId = id,
                        relativePath = resolved,
                        linkedOptionId = (raw as? JSONObject)?.optString("linkedOptionId")?.takeIf { it.isNotBlank() },
                        sortOrder = i
                    )
                )
            }
        }

        // Color resolution via `colores.json` (preserving all colorIds for round-trip)
        val parsedColorIds = mutableListOf<String>()
        obj.optJSONArray("colors")?.let { colorsArr ->
            for (i in 0 until colorsArr.length()) {
                val cId = colorsArr.optString(i).trim()
                if (cId.isNotBlank() && !parsedColorIds.contains(cId)) parsedColorIds.add(cId)
            }
        }
        var colorHex = obj.optString("detectedColorHex").takeIf { it.isNotBlank() }
        var colorName = obj.optString("detectedColorName").takeIf { it.isNotBlank() }
        if (colorName == null && parsedColorIds.isNotEmpty()) {
            val firstId = parsedColorIds.first()
            val def = colorsMap[firstId]
            if (def != null) {
                colorHex = def.hex
                colorName = def.name
            } else {
                colorName = firstId.replace("-", " ").replaceFirstChar { it.uppercase() }
            }
        }

        val primaryPrice = parseJsonPositiveDouble(obj.opt("price"))
            ?: parseJsonPositiveDouble(obj.opt("primaryPrice"))
            ?: providerPrices.filter { it.price > 0.0 }.maxOfOrNull { it.price }

        val description = bodyDescription.ifBlank { obj.optString("description", "").trim() }

        val createdAt = parseTimestamp(obj.opt("created"), obj.optLong("createdAt", System.currentTimeMillis()))
        val updatedAt = parseTimestamp(obj.opt("updated"), obj.optLong("updatedAt", createdAt))
        val revision = obj.optInt("revision", 0)

        // Preserve any extra unknown metadata keys for lossless round-trip
        val knownKeys = setOf(
            "id", "title", "name", "nombre", "condition", "inStock", "availability", "features",
            "tags", "shortDescription", "group", "groupId", "grupo", "groupName", "provider",
            "providerIds", "providers", "offers", "providerPrices", "planMode", "modality",
            "modalidad", "plans", "options", "images", "colors", "detectedColorHex",
            "detectedColorName", "price", "primaryPrice", "currency", "description", "created",
            "createdAt", "updated", "updatedAt", "sortOrder", "revision"
        )
        val extraMeta = JSONObject()
        extraMeta.put("_androidOriginalRevision", obj.optString("revision"))
        extraMeta.put("_androidOriginalUpdated", updatedAt)
        extraMeta.put("_androidColors", JSONObject(parsedColorIds.associateWith { colorsMap[it]?.name ?: it }))
        extraMeta.put("_androidOriginalImages", obj.optJSONArray("images") ?: JSONArray())
        extraMeta.put("_androidOriginalPlans", rawPlansArr ?: JSONArray())
        val keysIt = obj.keys()
        while (keysIt.hasNext()) {
            val k = keysIt.next()
            if (k !in knownKeys && !obj.isNull(k)) {
                extraMeta.put(k, obj.opt(k))
            }
        }

        return Product(
            id = id,
            name = title,
            description = description,
            condition = ProductCondition.fromCode(obj.optString("condition", "new")),
            modality = modality,
            primaryPrice = primaryPrice,
            currency = obj.optString("currency", "USD").uppercase(Locale.ROOT),
            availability = availability,
            groupId = resolvedGroup?.id,
            groupName = resolvedGroup?.name,
            providerIds = providerIds.toList(),
            providerPrices = providerPrices,
            options = options,
            tags = tags.distinct(),
            images = images,
            detectedColorHex = colorHex,
            detectedColorName = colorName,
            sortOrder = obj.optInt("sortOrder", fallbackOrder),
            createdAt = createdAt,
            updatedAt = updatedAt,
            revision = revision,
            colorIds = parsedColorIds,
            legacyMetaJson = if (extraMeta.length() > 0) extraMeta.toString() else ""
        )
    }

    private fun parseGroupsArray(raw: String, map: MutableMap<String, CatalogGroup>, warnings: MutableList<String>) {
        runCatching {
            val arr = JSONArray(raw.stripBom())
            parseGroupsFromJsonArray(arr, map)
        }.onFailure { warnings.add("No se pudo leer grupos.json: ${it.message}") }
    }

    private fun parseGroupsFromJsonArray(arr: JSONArray, map: MutableMap<String, CatalogGroup>) {
        for (i in 0 until arr.length()) {
            when (val item = arr.opt(i)) {
                is JSONObject -> {
                    val name = item.optString("name").ifBlank { item.optString("id") }.trim()
                    if (name.isNotBlank()) {
                        val id = item.optString("id").ifBlank { slugify(name) }
                        val rawParent = if (item.isNull("parentId")) null else item.optString("parentId").trim().ifBlank { null }
                        val parentId = rawParent?.takeIf { it != id && !it.equals("null", ignoreCase = true) }
                        val iconName = item.optString("icon", "Folder").trim().ifBlank { "Folder" }
                        map[id] = CatalogGroup(id, name, item.optInt("sortOrder", map.size), parentId, iconName)
                    }
                }
                is String -> if (item.isNotBlank()) {
                    val id = slugify(item)
                    map.putIfAbsent(id, CatalogGroup(id, item.trim(), map.size))
                }
            }
        }
    }

    private fun parseProvidersArray(raw: String, map: MutableMap<String, CatalogProvider>, warnings: MutableList<String>) {
        runCatching {
            val arr = JSONArray(raw.stripBom())
            parseProvidersFromJsonArray(arr, map)
        }.onFailure { warnings.add("No se pudo leer proveedores.json: ${it.message}") }
    }

    private fun parseProvidersFromJsonArray(arr: JSONArray, map: MutableMap<String, CatalogProvider>) {
        for (i in 0 until arr.length()) {
            when (val item = arr.opt(i)) {
                is JSONObject -> {
                    val name = item.optString("name").ifBlank { item.optString("id") }.trim()
                    if (name.isNotBlank()) {
                        val id = item.optString("id").ifBlank { slugify(name) }
                        val iconName = item.optString("icon", "Store").trim().ifBlank { "Store" }
                        val accentHex = item.optString("color", "").trim().takeIf { it.isNotBlank() && it != "null" }
                        map[id] = CatalogProvider(
                            id = id,
                            name = name,
                            contactNote = item.optString("contact", item.optString("note", "")),
                            sortOrder = item.optInt("sortOrder", map.size),
                            iconName = iconName,
                            accentHex = accentHex
                        )
                    }
                }
                is String -> if (item.isNotBlank()) {
                    val id = slugify(item)
                    map.putIfAbsent(id, CatalogProvider(id, item.trim(), sortOrder = map.size))
                }
            }
        }
    }

    private fun parseColorsArray(raw: String, map: MutableMap<String, ColorDefinition>, warnings: MutableList<String>) {
        runCatching {
            val arr = JSONArray(raw.stripBom())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val name = obj.optString("name").trim()
                val hex = obj.optString("hex").trim()
                if (id.isNotBlank() && name.isNotBlank()) {
                    map[id] = ColorDefinition(id, name, hex.ifBlank { "#888888" })
                }
            }
        }.onFailure { warnings.add("No se pudo leer colores.json: ${it.message}") }
    }

    private fun parseTagsCatalog(raw: String, out: MutableSet<String>, warnings: MutableList<String>) {
        runCatching {
            val arr = JSONArray(raw.stripBom())
            for (i in 0 until arr.length()) {
                val t = arr.optString(i).trim()
                if (t.isNotBlank()) out.add(t)
            }
        }.onFailure { warnings.add("No se pudo leer etiquetas.json: ${it.message}") }
    }

    private fun parseProductOrderJson(raw: String, outIds: MutableList<String>, warnings: MutableList<String>) {
        runCatching {
            val cleaned = raw.stripBom().trim()
            if (cleaned.startsWith("[")) {
                val arr = JSONArray(cleaned)
                for (i in 0 until arr.length()) {
                    arr.optString(i).trim().takeIf { it.isNotBlank() }?.let(outIds::add)
                }
                return@runCatching
            }
            val obj = JSONObject(cleaned)
            val custom = obj.opt("custom")
            when (custom) {
                is JSONArray -> {
                    for (i in 0 until custom.length()) {
                        custom.optString(i).trim().takeIf { it.isNotBlank() }?.let(outIds::add)
                    }
                }
                is JSONObject -> {
                    val primaryArr = custom.optJSONArray("all")
                        ?: custom.optJSONArray("global")
                        ?: run {
                            val keys = custom.keys()
                            if (keys.hasNext()) custom.optJSONArray(keys.next()) else null
                        }
                    if (primaryArr != null) {
                        for (i in 0 until primaryArr.length()) {
                            primaryArr.optString(i).trim().takeIf { it.isNotBlank() }?.let(outIds::add)
                        }
                    }
                }
            }
        }.onFailure { warnings.add("No se pudo leer orden-productos.json: ${it.message}") }
    }

    private fun ensureProvider(rawRef: String, providersMap: MutableMap<String, CatalogProvider>): String? {
        if (rawRef.isBlank() || rawRef == "null") return null
        if (providersMap.containsKey(rawRef)) return rawRef
        providersMap.values.firstOrNull { it.name.equals(rawRef, ignoreCase = true) }?.let { return it.id }
        val label = prettifyProviderId(rawRef)
        providersMap[rawRef] = CatalogProvider(rawRef, label, sortOrder = providersMap.size)
        return rawRef
    }

    private fun parseYamlFallback(
        fileName: String,
        frontmatterText: String,
        bodyText: String,
        fallbackOrder: Int,
        groupsMap: MutableMap<String, CatalogGroup>,
        providersMap: MutableMap<String, CatalogProvider>,
        knownImagePaths: Set<String>
    ): Product? {
        val kv = mutableMapOf<String, String>()
        val listFields = mutableMapOf<String, MutableList<String>>()
        var currentListKey: String? = null
        frontmatterText.lines().forEach { rawLine ->
            val line = rawLine.trimEnd()
            if (line.isBlank() || line.trimStart().startsWith("#")) return@forEach
            val listKey = currentListKey
            if (line.trimStart().startsWith("-") && listKey != null) {
                val item = line.trimStart().removePrefix("-").trim().unquote()
                if (item.isNotBlank()) listFields.getOrPut(listKey) { mutableListOf() }.add(item)
                return@forEach
            }
            val sep = line.indexOf(':')
            if (sep > 0) {
                val key = line.substring(0, sep).trim().lowercase(Locale.ROOT)
                val value = line.substring(sep + 1).trim()
                if (value.isEmpty()) currentListKey = key
                else {
                    currentListKey = null
                    kv[key] = value.unquote()
                }
            }
        }
        val name = kv["name"] ?: kv["nombre"] ?: kv["title"]
            ?: fileName.removeSuffix(".md").replace("-", " ").trim()
        if (name.isBlank()) return null
        val id = kv["id"]?.ifBlank { null } ?: slugify(name)
        val groupName = kv["group"] ?: kv["grupo"]
        val groupId = groupName?.let {
            val gId = slugify(it)
            groupsMap.putIfAbsent(gId, CatalogGroup(gId, it, groupsMap.size))
            gId
        }
        val tags = (listFields["tags"].orEmpty() + listFields["features"].orEmpty()).distinct()
        val imgBase = knownImagePaths.associateBy { it.substringAfterLast('/').lowercase(Locale.ROOT) }
        val images = listFields["images"].orEmpty().mapIndexed { idx, ref ->
            val b = ref.substringAfterLast('/')
            ProductImage("${id}_img_$idx", id, imgBase[b.lowercase(Locale.ROOT)] ?: b, sortOrder = idx)
        }
        return Product(
            id = id,
            name = name,
            description = bodyText.trim(),
            condition = ProductCondition.fromCode(kv["condition"]),
            modality = CommercialModality.fromCode(kv["modality"]),
            primaryPrice = PriceFormatter.parsePositiveDouble(kv["price"] ?: ""),
            currency = (kv["currency"] ?: "USD").uppercase(Locale.ROOT),
            availability = AvailabilityStatus.fromCode(kv["availability"]),
            groupId = groupId,
            groupName = groupName,
            tags = tags,
            images = images,
            sortOrder = fallbackOrder
        )
    }

    /**
     * Serializes a product in the EXACT Mi Colección v1.13.3 JSON-frontmatter `.md` format
     * so exported ZIPs and linked phone folders stay 100% compatible with the web app.
     */
    fun toMarkdown(product: Product): String {
        val meta = JSONObject().apply {
            if (product.legacyMetaJson.isNotBlank()) {
                runCatching {
                    val extra = JSONObject(product.legacyMetaJson)
                    val it = extra.keys()
                    while (it.hasNext()) {
                        val k = it.next()
                        if (!k.startsWith("_android")) put(k, extra.opt(k))
                    }
                }
            }
            put("id", product.id)
            val source = runCatching { JSONObject(product.legacyMetaJson) }.getOrDefault(JSONObject())
            val originalRevision = source.optString("_androidOriginalRevision")
            val revision = if (originalRevision.matches(Regex("[0-9a-fA-F]{32}")) &&
                source.optLong("_androidOriginalUpdated", -1) == product.updatedAt) originalRevision
            else UUID.nameUUIDFromBytes("${product.id}:${product.updatedAt}:${product.revision}".toByteArray()).toString().replace("-", "")
            put("revision", revision)
            put("condition", product.condition.code)
            put("inStock", product.availability != AvailabilityStatus.OUT_OF_STOCK)
            put("availability", product.availability.code)
            put("title", product.name)
            put("features", product.tags.joinToString(" • "))
            put("tags", JSONArray(product.tags))
            val exportColors = if (product.colorIds.isNotEmpty()) {
                product.colorIds
            } else {
                listOfNotNull(product.detectedColorName?.let { slugify(it) })
            }
            put("colors", JSONArray(exportColors))
            put("price", product.primaryPrice?.let { formatNumberString(it) } ?: "")
            put("currency", product.currency)
            product.detectedColorHex?.let { put("detectedColorHex", it) }
            product.detectedColorName?.let { put("detectedColorName", it) }
            product.groupId?.let { put("group", it) }
            put("provider", product.providerIds.firstOrNull() ?: JSONObject.NULL)
            put("providerIds", JSONArray(product.providerIds))
            val offersArr = JSONArray()
            product.providerPrices.forEach { pp ->
                offersArr.put(JSONObject().apply {
                    put("provider", pp.providerId)
                    if (pp.price > 0.0) {
                        put("price", formatNumberString(pp.price))
                    }
                    put("cost", pp.costText)
                    put("commission", pp.commissionText)
                })
            }
            product.providerIds.filter { id -> product.providerPrices.none { it.providerId == id } }.forEach { id ->
                offersArr.put(JSONObject().put("provider", id).put("price", "").put("cost", "").put("commission", ""))
            }
            put("offers", offersArr)
            put(
                "planMode",
                when (product.modality) {
                    CommercialModality.SINGLE_PRICE -> "single"
                    CommercialModality.VARIANTS -> "variants"
                    CommercialModality.PLANS -> "profiles"
                }
            )
            val plansArr = JSONArray()
            product.options.forEach { opt ->
                val original = source.optJSONArray("_androidOriginalPlans")
                val previous = (0 until (original?.length() ?: 0)).mapNotNull { original?.optJSONObject(it) }
                    .firstOrNull { it.optString("id") == opt.id || it.optString("name") == opt.name }
                plansArr.put(JSONObject(previous?.toString() ?: "{}").apply {
                    put("id", opt.id)
                    put("name", opt.name)
                    put("price", if (opt.price > 0.0) formatNumberString(opt.price) else "")
                    put("cost", opt.costText)
                    put("commission", opt.commissionText)
                    put("provider", opt.legacyProviderId ?: JSONObject.NULL)
                    put("description", opt.features.joinToString(" • "))
                    put("tags", JSONArray(opt.features))
                    put("inStock", opt.stock != 0)
                    if (opt.stock != null) put("stock", opt.stock) else remove("stock")
                })
            }
            put("plans", plansArr)
            val imgsArr = JSONArray()
            product.images.forEach { img ->
                val original = source.optJSONArray("_androidOriginalImages")
                val existing = (0 until (original?.length() ?: 0)).mapNotNull { original?.optJSONObject(it) }
                    .firstOrNull { it.optString("src").substringAfterLast('/') == img.relativePath.substringAfterLast('/') }
                imgsArr.put(JSONObject(existing?.toString() ?: "{}").apply {
                    put("src", "datos/imagenes/${img.relativePath.substringAfterLast('/')}")
                    if (!has("name")) put("name", img.relativePath.substringAfterLast('/'))
                    img.linkedOptionId?.let { put("linkedOptionId", it) }
                })
            }
            put("images", imgsArr)
            put("sortOrder", product.sortOrder)
            put("created", Instant.ofEpochMilli(product.createdAt).toString())
            put("updated", Instant.ofEpochMilli(product.updatedAt).toString())
        }
        return buildString {
            appendLine("---")
            appendLine(meta.toString(2))
            append("---")
            if (product.description.isNotBlank()) {
                appendLine()
                appendLine()
                append(product.description.trim())
            }
        }
    }

    fun toGroupsJson(groups: List<CatalogGroup>): String {
        val arr = JSONArray()
        groups.forEach { g ->
            arr.put(JSONObject().apply {
                put("id", g.id)
                put("name", g.name)
                put("icon", g.iconName.ifBlank { "Folder" })
                put("parentId", g.parentId ?: JSONObject.NULL)
                put("sortOrder", g.sortOrder)
            })
        }
        return arr.toString(2)
    }

    fun toProvidersJson(providers: List<CatalogProvider>): String {
        val arr = JSONArray()
        providers.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("note", p.contactNote)
                put("contact", p.contactNote)
                put("icon", p.iconName.ifBlank { "Store" })
                p.accentHex?.let { put("color", it) }
                put("sortOrder", p.sortOrder)
            })
        }
        return arr.toString(2)
    }

    fun toTagsJson(products: List<Product>): String {
        val uniqueTags = products.flatMap { it.tags }
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .sortedWith(String.CASE_INSENSITIVE_ORDER)
        return JSONArray(uniqueTags).toString(2)
    }

    fun toProductOrderJson(products: List<Product>): String {
        val orderedIds = products
            .sortedWith(compareBy<Product> { it.sortOrder }.thenByDescending { it.updatedAt })
            .map { it.id }
        return JSONObject().apply {
            put("modes", JSONObject())
            put("custom", JSONObject().put("all", JSONArray(orderedIds)))
        }.toString(2)
    }

    fun toColorsJson(products: List<Product>): String {
        val seen = linkedMapOf<String, JSONObject>()
        products.forEach { p ->
            val name = p.detectedColorName?.trim().orEmpty()
            val hex = p.detectedColorHex?.trim().orEmpty().ifBlank { "#888888" }
            if (name.isNotBlank()) {
                val id = p.colorIds.firstOrNull()?.ifBlank { slugify(name) } ?: slugify(name)
                seen.putIfAbsent(
                    id,
                    JSONObject().apply {
                        put("id", id)
                        put("name", name)
                        put("hex", hex)
                    }
                )
            }
        }
        return JSONArray(seen.values.toList()).toString(2)
    }

    fun toSettingsJson(theme: String = "dark", glass: String = "liquid"): String =
        JSONObject().apply {
            put("columns", 2)
            put("desktopColumns", 4)
            put("mobileColumns", 2)
            put("theme", theme)
            put("glass", glass)
            put("design", "expressive")
        }.toString(2)

    fun toManifestJson(
        products: List<Product>,
        groups: List<CatalogGroup>,
        providers: List<CatalogProvider>
    ): String {
        val root = JSONObject()
        root.put("archivos", JSONArray(listOf("grupos.json", "proveedores.json", "colores.json", "etiquetas.json", "orden-productos.json", "ajustes.json")))
        root.put("productos", JSONArray(products.map(::productFileName)))
        root.put("imagenes", JSONArray(products.flatMap { it.images }.map { it.relativePath.substringAfterLast('/') }.distinct()))
        root.put("papelera", JSONArray())
        root.put("version", "1.13.3")
        root.put("exportedAt", Instant.now().toString())
        return root.toString(2)
    }

    fun productFileName(product: Product): String {
        val name = runCatching { JSONObject(product.legacyMetaJson).optString("_androidSourceFile") }.getOrDefault("")
        return name.takeIf { it.endsWith(".md", true) && '/' !in it && '\\' !in it }
            ?: "${slugify(product.name)}-${product.id.take(8)}.md"
    }

    fun isTrashPath(path: String): Boolean {
        val lower = path.replace('\\', '/').lowercase(Locale.ROOT)
        return lower.split('/').any { it == "papelera" || it == "historial" || it == "logs" }
    }

    private fun extractFrontmatter(content: String): Pair<String, String> {
        if (!content.startsWith("---")) return "" to content
        val start = if (content.startsWith("---\n")) 4 else 3
        val endNewline = content.indexOf("\n---", startIndex = start)
        if (endNewline >= 0) {
            val front = content.substring(start, endNewline).trim()
            val after = endNewline + 4
            val bodyStart = content.indexOf('\n', startIndex = after)
            val body = if (bodyStart >= 0) content.substring(bodyStart + 1) else content.substring(after)
            return front to body
        }
        val endInline = content.indexOf("---", startIndex = start)
        if (endInline >= 0) {
            val front = content.substring(start, endInline).trim()
            val body = content.substring(endInline + 3)
            return front to body
        }
        return "" to content
    }

    private fun parseJsonPositiveDouble(raw: Any?): Double? = when (raw) {
        is Number -> raw.toDouble().takeIf { it.isFinite() && it > 0.0 }
        is String -> PriceFormatter.parsePositiveDouble(raw)
        else -> null
    }

    private fun parseTimestamp(raw: Any?, fallback: Long): Long {
        if (raw is Number && raw.toLong() > 0L) return raw.toLong()
        if (raw is String && raw.isNotBlank()) {
            runCatching { return Instant.parse(raw.trim()).toEpochMilli() }
            raw.toLongOrNull()?.let { return it }
        }
        return fallback
    }

    private fun formatNumberString(v: Double): String =
        if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()

    private fun prettifyGroupId(id: String): String =
        id.removePrefix("group-")
            .replace(Regex("-[0-9a-f]{6,}$"), "")
            .replace(Regex("-\\d+$"), "")
            .replace('-', ' ')
            .replaceFirstChar { it.uppercase() }

    private fun prettifyProviderId(id: String): String =
        id.removePrefix("provider-")
            .replace(Regex("-[0-9a-f]{6,}$"), "")
            .replace('-', ' ')
            .replaceFirstChar { it.uppercase() }

    fun slugify(input: String): String {
        val base = input.lowercase(Locale.ROOT)
            .replace(Regex("[áàäâ]"), "a")
            .replace(Regex("[éèëê]"), "e")
            .replace(Regex("[íìïî]"), "i")
            .replace(Regex("[óòöô]"), "o")
            .replace(Regex("[úùüû]"), "u")
            .replace("ñ", "n")
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
        return base.ifBlank { UUID.randomUUID().toString().take(8) }
    }

    private fun String.stripBom(): String = removePrefix("\uFEFF")

    private fun String.unquote(): String {
        val t = trim()
        return if ((t.startsWith("\"") && t.endsWith("\"")) || (t.startsWith("'") && t.endsWith("'"))) {
            t.substring(1, t.length - 1).replace("\\\"", "\"")
        } else t
    }
}

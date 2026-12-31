package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AvailabilityStatus
import com.example.domain.model.CatalogViewMode
import com.example.domain.model.ClientsViewMode
import com.example.domain.model.CommercialModality
import com.example.domain.model.DEFAULT_TASAS_API_URL
import com.example.domain.model.EditorDraft
import com.example.domain.model.ProductCondition
import com.example.domain.model.ProductOption
import com.example.data.remote.Http3RateClient
import com.example.domain.model.SortOption
import com.example.domain.model.SubscriptionPricing
import com.example.ui.theme.AccentColorVariant
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mi_coleccion_prefs")

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentVariant: AccentColorVariant = AccentColorVariant.OBSIDIANA_AMBAR,
    val dynamicColor: Boolean = false,
    val reduceTransparency: Boolean = false,
    val geminiModel: String = "gemini-2.5-flash",
    val searchHistory: List<String> = emptyList(),
    val defaultSortOption: SortOption = SortOption.UPDATED_DESC,
    val viewMode: CatalogViewMode = CatalogViewMode.GRID,
    val workspaceFolderUri: String? = null,
    val workspaceFolderName: String? = null,
    val gestionGoogleEmail: String = "",
    val gestionCachedEntriesJson: String = "",
    val gestionLastSyncedAtMillis: Long? = null,
    val gestionRateUrl: String = DEFAULT_TASAS_API_URL,
    val gestionBaseRateCup: Double? = null,
    val clientTransferSurchargeCup: Double = SubscriptionPricing.DEFAULT_CLIENT_SURCHARGE_CUP,
    val gestionRateLastProtocol: String = "",
    val gestionRateLastUpdatedMillis: Long? = null,
    val paymentCardNumber: String = "",
    val paymentPhoneNumber: String = "",
    val clientsViewMode: ClientsViewMode = ClientsViewMode.SUMMARY,
    val clientsNotificationsEnabled: Boolean = true,
    val clientsSentAlerts: Set<String> = emptySet(),
    val serviceCostsJson: String = "",
    val hideInternalCosts: Boolean = false,
    val glassProfile: com.example.ui.theme.GlassProfile = com.example.ui.theme.GlassProfile.FROSTED,
    val animationSpeed: Float = 1.0f,
    val reduceMotion: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val hiddenHomeSections: Set<String> = emptySet(),
    val serviceIconOverrides: Map<String, String> = emptyMap()
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_VARIANT = stringPreferencesKey("accent_variant")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val REDUCE_TRANSPARENCY = booleanPreferencesKey("reduce_transparency")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val SEARCH_HISTORY = stringPreferencesKey("search_history_json")
        val DEFAULT_SORT = stringPreferencesKey("default_sort")
        val VIEW_MODE = stringPreferencesKey("view_mode")
        val EDITOR_DRAFT = stringPreferencesKey("active_editor_draft_json")
        val WORKSPACE_FOLDER_URI = stringPreferencesKey("workspace_folder_uri")
        val WORKSPACE_FOLDER_NAME = stringPreferencesKey("workspace_folder_name")
        val GESTION_GOOGLE_EMAIL = stringPreferencesKey("gestion_google_email")
        val GESTION_CACHE_JSON = stringPreferencesKey("gestion_cache_json")
        val GESTION_LAST_SYNC_MILLIS = androidx.datastore.preferences.core.longPreferencesKey("gestion_last_sync_millis")
        val GESTION_RATE_URL = stringPreferencesKey("gestion_rate_url")
        val GESTION_BASE_RATE_CUP = doublePreferencesKey("gestion_base_rate_cup")
        val CLIENT_TRANSFER_SURCHARGE_CUP = doublePreferencesKey("client_transfer_surcharge_cup")
        val GESTION_RATE_LAST_PROTOCOL = stringPreferencesKey("gestion_rate_last_protocol")
        val GESTION_RATE_LAST_UPDATED_MILLIS = androidx.datastore.preferences.core.longPreferencesKey("gestion_rate_last_updated_millis")
        val PAYMENT_CARD_NUMBER = stringPreferencesKey("payment_card_number")
        val PAYMENT_PHONE_NUMBER = stringPreferencesKey("payment_phone_number")
        val CLIENTS_VIEW_MODE = stringPreferencesKey("clients_view_mode")
        val CLIENTS_NOTIFICATIONS_ENABLED = booleanPreferencesKey("clients_notifications_enabled")
        val CLIENTS_SENT_ALERTS_JSON = stringPreferencesKey("clients_sent_alerts_json")
        val SERVICE_COSTS_JSON = stringPreferencesKey("service_costs_json")
        val HIDE_INTERNAL_COSTS = booleanPreferencesKey("hide_internal_costs")
        val GLASS_PROFILE = stringPreferencesKey("glass_profile")
        val ANIMATION_SPEED = androidx.datastore.preferences.core.floatPreferencesKey("animation_speed")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val HIDDEN_HOME_SECTIONS_JSON = stringPreferencesKey("hidden_home_sections_json")
        val SERVICE_ICON_OVERRIDES_JSON = stringPreferencesKey("service_icon_overrides_json")
    }

    private fun readLegacyVisualPrefs(): LegacyVisualDefaults {
        val sp = runCatching {
            context.getSharedPreferences("catalog_visual", Context.MODE_PRIVATE)
        }.getOrNull() ?: return LegacyVisualDefaults()
        if (sp.all.isEmpty()) return LegacyVisualDefaults()
        val blur = sp.getBoolean("blur", true)
        val lighting = sp.getBoolean("lighting", true)
        return LegacyVisualDefaults(
            glassProfile = com.example.ui.theme.GlassProfile.fromLegacyFlags(blur = blur, lighting = lighting),
            animationSpeed = sp.getFloat("speed", 1.0f).coerceIn(0.75f, 1.5f),
            reduceMotion = sp.getBoolean("reduced", false),
            hapticsEnabled = sp.getBoolean("tactile", true),
            hiddenHomeSections = sp.getStringSet("hidden", emptySet()).orEmpty().toSet()
        )
    }

    private data class LegacyVisualDefaults(
        val glassProfile: com.example.ui.theme.GlassProfile = com.example.ui.theme.GlassProfile.FROSTED,
        val animationSpeed: Float = 1.0f,
        val reduceMotion: Boolean = false,
        val hapticsEnabled: Boolean = true,
        val hiddenHomeSections: Set<String> = emptySet()
    )

    val preferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        val mode = runCatching {
            ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM)

        val sort = runCatching {
            SortOption.valueOf(prefs[Keys.DEFAULT_SORT] ?: SortOption.UPDATED_DESC.name)
        }.getOrDefault(SortOption.UPDATED_DESC)

        val viewMode = runCatching {
            CatalogViewMode.valueOf(prefs[Keys.VIEW_MODE] ?: CatalogViewMode.GRID.name)
        }.getOrDefault(CatalogViewMode.GRID)

        val clientsViewMode = runCatching {
            ClientsViewMode.valueOf(prefs[Keys.CLIENTS_VIEW_MODE] ?: ClientsViewMode.SUMMARY.name)
        }.getOrDefault(ClientsViewMode.SUMMARY)

        val accentVariant = AccentColorVariant.fromStoredName(prefs[Keys.ACCENT_VARIANT])

        val history = parseStringList(prefs[Keys.SEARCH_HISTORY])
        val legacy = if (prefs[Keys.GLASS_PROFILE] == null) readLegacyVisualPrefs() else LegacyVisualDefaults()
        val glassProfile = prefs[Keys.GLASS_PROFILE]?.let(com.example.ui.theme.GlassProfile::fromStoredName)
            ?: legacy.glassProfile
        val animationSpeed = (prefs[Keys.ANIMATION_SPEED] ?: legacy.animationSpeed).coerceIn(0.75f, 1.5f)
        val reduceMotion = prefs[Keys.REDUCE_MOTION] ?: legacy.reduceMotion
        val hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: legacy.hapticsEnabled
        val hiddenHomeSections = prefs[Keys.HIDDEN_HOME_SECTIONS_JSON]?.let { parseStringList(it).toSet() }
            ?: legacy.hiddenHomeSections

        AppPreferences(
            themeMode = mode,
            accentVariant = accentVariant,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            reduceTransparency = prefs[Keys.REDUCE_TRANSPARENCY] ?: false,
            geminiModel = prefs[Keys.GEMINI_MODEL] ?: "gemini-2.5-flash",
            searchHistory = history,
            defaultSortOption = sort,
            viewMode = viewMode,
            workspaceFolderUri = prefs[Keys.WORKSPACE_FOLDER_URI],
            workspaceFolderName = prefs[Keys.WORKSPACE_FOLDER_NAME],
            gestionGoogleEmail = prefs[Keys.GESTION_GOOGLE_EMAIL].orEmpty(),
            gestionCachedEntriesJson = prefs[Keys.GESTION_CACHE_JSON].orEmpty(),
            gestionLastSyncedAtMillis = prefs[Keys.GESTION_LAST_SYNC_MILLIS]?.takeIf { it > 0L },
            gestionRateUrl = Http3RateClient.normalizeTasasApiUrl(prefs[Keys.GESTION_RATE_URL]),
            gestionBaseRateCup = prefs[Keys.GESTION_BASE_RATE_CUP]?.takeIf { it.isFinite() && it > 0.0 },
            clientTransferSurchargeCup = prefs[Keys.CLIENT_TRANSFER_SURCHARGE_CUP]
                ?.takeIf { it.isFinite() && it >= 0.0 }
                ?: SubscriptionPricing.DEFAULT_CLIENT_SURCHARGE_CUP,
            gestionRateLastProtocol = prefs[Keys.GESTION_RATE_LAST_PROTOCOL].orEmpty(),
            gestionRateLastUpdatedMillis = prefs[Keys.GESTION_RATE_LAST_UPDATED_MILLIS]?.takeIf { it > 0L },
            paymentCardNumber = prefs[Keys.PAYMENT_CARD_NUMBER].orEmpty(),
            paymentPhoneNumber = prefs[Keys.PAYMENT_PHONE_NUMBER].orEmpty(),
            clientsViewMode = clientsViewMode,
            clientsNotificationsEnabled = prefs[Keys.CLIENTS_NOTIFICATIONS_ENABLED] ?: true,
            clientsSentAlerts = parseStringList(prefs[Keys.CLIENTS_SENT_ALERTS_JSON]).toSet(),
            serviceCostsJson = prefs[Keys.SERVICE_COSTS_JSON].orEmpty(),
            hideInternalCosts = prefs[Keys.HIDE_INTERNAL_COSTS] ?: false,
            glassProfile = glassProfile,
            animationSpeed = animationSpeed,
            reduceMotion = reduceMotion,
            hapticsEnabled = hapticsEnabled,
            hiddenHomeSections = hiddenHomeSections,
            serviceIconOverrides = parseStringMap(prefs[Keys.SERVICE_ICON_OVERRIDES_JSON])
        )
    }

    val editorDraftFlow: Flow<EditorDraft?> = context.dataStore.data.map { prefs ->
        prefs[Keys.EDITOR_DRAFT]?.let { decodeDraft(it) }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentVariant(variant: AccentColorVariant) {
        context.dataStore.edit { it[Keys.ACCENT_VARIANT] = variant.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setReduceTransparency(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REDUCE_TRANSPARENCY] = enabled }
    }

    suspend fun setGlassProfile(profile: com.example.ui.theme.GlassProfile) {
        context.dataStore.edit {
            it[Keys.GLASS_PROFILE] = profile.name
            if (profile != com.example.ui.theme.GlassProfile.FLAT) {
                it[Keys.REDUCE_TRANSPARENCY] = false
            }
        }
    }

    suspend fun setAnimationSpeed(speed: Float) {
        context.dataStore.edit {
            it[Keys.ANIMATION_SPEED] = speed.coerceIn(0.75f, 1.5f)
        }
    }

    suspend fun setReduceMotion(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REDUCE_MOTION] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setHiddenHomeSections(hidden: Set<String>) {
        context.dataStore.edit {
            val arr = JSONArray()
            hidden.toSortedSet().forEach { key -> arr.put(key) }
            it[Keys.HIDDEN_HOME_SECTIONS_JSON] = arr.toString()
        }
    }

    suspend fun setHideInternalCosts(hidden: Boolean) {
        context.dataStore.edit { it[Keys.HIDE_INTERNAL_COSTS] = hidden }
    }

    suspend fun setGeminiModel(model: String) {
        context.dataStore.edit { it[Keys.GEMINI_MODEL] = model.trim() }
    }

    suspend fun setDefaultSort(option: SortOption) {
        context.dataStore.edit { it[Keys.DEFAULT_SORT] = option.name }
    }

    suspend fun setViewMode(mode: CatalogViewMode) {
        context.dataStore.edit { it[Keys.VIEW_MODE] = mode.name }
    }

    suspend fun setClientsViewMode(mode: ClientsViewMode) {
        context.dataStore.edit { it[Keys.CLIENTS_VIEW_MODE] = mode.name }
    }

    suspend fun setGestionConfig(
        rateUrl: String,
        paymentCard: String,
        paymentPhone: String,
        clientSurchargeCup: Double = SubscriptionPricing.DEFAULT_CLIENT_SURCHARGE_CUP
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.GESTION_RATE_URL] = Http3RateClient.normalizeTasasApiUrl(rateUrl)
            prefs[Keys.PAYMENT_CARD_NUMBER] = paymentCard.trim()
            prefs[Keys.PAYMENT_PHONE_NUMBER] = paymentPhone.trim()
            if (clientSurchargeCup.isFinite() && clientSurchargeCup >= 0.0) {
                prefs[Keys.CLIENT_TRANSFER_SURCHARGE_CUP] = clientSurchargeCup
            }
        }
    }

    suspend fun saveServiceCostsJson(json: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SERVICE_COSTS_JSON] = json
        }
    }

    suspend fun setClientTransferSurchargeCup(extraCup: Double) {
        if (!extraCup.isFinite() || extraCup < 0.0) return
        context.dataStore.edit { prefs ->
            prefs[Keys.CLIENT_TRANSFER_SURCHARGE_CUP] = extraCup
        }
    }

    suspend fun setGestionRateMeta(
        rateCup: Double,
        protocol: String,
        updatedAtMillis: Long
    ) {
        if (!rateCup.isFinite() || rateCup <= 0.0) return
        context.dataStore.edit { prefs ->
            prefs[Keys.GESTION_BASE_RATE_CUP] = rateCup
            prefs[Keys.GESTION_RATE_LAST_PROTOCOL] = protocol.trim()
            prefs[Keys.GESTION_RATE_LAST_UPDATED_MILLIS] = updatedAtMillis
        }
    }

    suspend fun setClientsNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CLIENTS_NOTIFICATIONS_ENABLED] = enabled
        }
    }

    suspend fun recordSentClientAlerts(newKeys: Set<String>) {
        if (newKeys.isEmpty()) return
        context.dataStore.edit { prefs ->
            val existing = parseStringList(prefs[Keys.CLIENTS_SENT_ALERTS_JSON])
            val merged = (existing + newKeys).distinct().takeLast(200)
            val arr = JSONArray()
            merged.forEach { arr.put(it) }
            prefs[Keys.CLIENTS_SENT_ALERTS_JSON] = arr.toString()
        }
    }

    suspend fun setGestionGoogleEmail(email: String) {
        context.dataStore.edit { prefs ->
            val clean = email.trim()
            if (clean.isEmpty()) {
                prefs.remove(Keys.GESTION_GOOGLE_EMAIL)
            } else {
                prefs[Keys.GESTION_GOOGLE_EMAIL] = clean
            }
        }
    }

    suspend fun saveGestionCache(entriesJson: String, syncedAtMillis: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.GESTION_CACHE_JSON] = entriesJson
            prefs[Keys.GESTION_LAST_SYNC_MILLIS] = syncedAtMillis
        }
    }

    suspend fun clearGestionCache() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.GESTION_CACHE_JSON)
            prefs.remove(Keys.GESTION_LAST_SYNC_MILLIS)
        }
    }

    suspend fun setGestionBaseRateCup(rate: Double) {
        if (!rate.isFinite() || rate <= 0.0 || rate > 100_000.0) return
        context.dataStore.edit { prefs ->
            prefs[Keys.GESTION_BASE_RATE_CUP] = rate
        }
    }

    suspend fun setWorkspaceFolder(uri: String?, name: String?) {
        context.dataStore.edit { prefs ->
            if (uri.isNullOrBlank()) {
                prefs.remove(Keys.WORKSPACE_FOLDER_URI)
                prefs.remove(Keys.WORKSPACE_FOLDER_NAME)
            } else {
                prefs[Keys.WORKSPACE_FOLDER_URI] = uri
                prefs[Keys.WORKSPACE_FOLDER_NAME] = name?.takeIf { it.isNotBlank() } ?: "Carpeta seleccionada"
            }
        }
    }

    suspend fun addSearchQuery(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        context.dataStore.edit { prefs ->
            val current = parseStringList(prefs[Keys.SEARCH_HISTORY]).toMutableList()
            current.removeAll { it.equals(clean, ignoreCase = true) }
            current.add(0, clean)
            prefs[Keys.SEARCH_HISTORY] = JSONArray(current.take(10)).toString()
        }
    }

    suspend fun clearSearchHistory() {
        context.dataStore.edit { it.remove(Keys.SEARCH_HISTORY) }
    }

    suspend fun saveEditorDraft(draft: EditorDraft) {
        context.dataStore.edit { prefs ->
            prefs[Keys.EDITOR_DRAFT] = encodeDraft(draft)
        }
    }

    suspend fun clearEditorDraft() {
        context.dataStore.edit { it.remove(Keys.EDITOR_DRAFT) }
    }

    suspend fun setServiceIconOverride(key: String, slug: String?) {
        val cleanKey = key.trim()
        if (cleanKey.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = parseStringMap(prefs[Keys.SERVICE_ICON_OVERRIDES_JSON]).toMutableMap()
            if (slug.isNullOrBlank()) {
                current.remove(cleanKey)
            } else {
                current[cleanKey] = slug.trim()
            }
            if (current.isEmpty()) {
                prefs.remove(Keys.SERVICE_ICON_OVERRIDES_JSON)
            } else {
                prefs[Keys.SERVICE_ICON_OVERRIDES_JSON] = JSONObject(current).toString()
            }
        }
    }

    private fun parseStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
        }.getOrDefault(emptyList())
    }

    private fun parseStringMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.optString(k).trim()
                    if (k.isNotBlank() && v.isNotBlank()) put(k, v)
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun encodeDraft(draft: EditorDraft): String {
        val root = JSONObject().apply {
            draft.productId?.let { put("productId", it) }
            put("name", draft.name)
            put("description", draft.description)
            put("condition", draft.condition.code)
            put("modality", draft.modality.code)
            put("primaryPriceText", draft.primaryPriceText)
            put("currency", draft.currency)
            put("availability", draft.availability.code)
            draft.groupId?.let { put("groupId", it) }
            put("selectedProviderIds", JSONArray(draft.selectedProviderIds))
            val ppObj = JSONObject()
            draft.providerPriceTexts.forEach { (k, v) -> ppObj.put(k, v) }
            put("providerPriceTexts", ppObj)
            draft.providerCostTexts?.let { put("providerCostTexts", JSONObject(it)) }
            draft.providerCommissionTexts?.let { put("providerCommissionTexts", JSONObject(it)) }
            val optArr = JSONArray()
            draft.options.forEach { opt ->
                optArr.put(JSONObject().apply {
                    put("id", opt.id)
                    put("productId", opt.productId)
                    put("name", opt.name)
                    put("price", opt.price)
                    opt.stock?.let { put("stock", it) }
                    put("features", JSONArray(opt.features))
                    put("sortOrder", opt.sortOrder)
                    put("isPlan", opt.isPlan)
                    put("costText", opt.costText)
                    put("commissionText", opt.commissionText)
                    opt.legacyProviderId?.let { put("legacyProviderId", it) }
                })
            }
            put("options", optArr)
            put("tags", JSONArray(draft.tags))
            put("imagePaths", JSONArray(draft.imagePaths))
            draft.detectedColorHex?.let { put("detectedColorHex", it) }
            draft.detectedColorName?.let { put("detectedColorName", it) }
            put("savedAt", draft.savedAt)
        }
        return root.toString()
    }

    private fun decodeDraft(raw: String): EditorDraft? = runCatching {
        val obj = JSONObject(raw)
        val ppMap = mutableMapOf<String, String>()
        obj.optJSONObject("providerPriceTexts")?.let { pp ->
            val keys = pp.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                ppMap[k] = pp.optString(k, "")
            }
        }
        val opts = mutableListOf<ProductOption>()
        obj.optJSONArray("options")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val feats = mutableListOf<String>()
                o.optJSONArray("features")?.let { fa ->
                    for (j in 0 until fa.length()) fa.optString(j).takeIf { it.isNotBlank() }?.let(feats::add)
                }
                opts.add(
                    ProductOption(
                        id = o.optString("id"),
                        productId = o.optString("productId"),
                        name = o.optString("name"),
                        price = o.optDouble("price", 0.0),
                        stock = if (o.has("stock") && !o.isNull("stock")) o.optInt("stock") else null,
                        features = feats,
                        sortOrder = o.optInt("sortOrder", i),
                        isPlan = o.optBoolean("isPlan", false),
                        costText = o.optString("costText"),
                        commissionText = o.optString("commissionText"),
                        legacyProviderId = o.optString("legacyProviderId").takeIf { it.isNotBlank() }
                    )
                )
            }
        }
        EditorDraft(
            productId = obj.optString("productId").takeIf { it.isNotBlank() },
            name = obj.optString("name"),
            description = obj.optString("description"),
            condition = ProductCondition.fromCode(obj.optString("condition")),
            modality = CommercialModality.fromCode(obj.optString("modality")),
            primaryPriceText = obj.optString("primaryPriceText"),
            currency = obj.optString("currency", "USD"),
            availability = AvailabilityStatus.fromCode(obj.optString("availability")),
            groupId = obj.optString("groupId").takeIf { it.isNotBlank() },
            selectedProviderIds = parseStringList(obj.optJSONArray("selectedProviderIds")?.toString()),
            providerPriceTexts = ppMap,
            providerCostTexts = obj.optJSONObject("providerCostTexts")?.let { map -> map.keys().asSequence().associateWith { map.optString(it) } },
            providerCommissionTexts = obj.optJSONObject("providerCommissionTexts")?.let { map -> map.keys().asSequence().associateWith { map.optString(it) } },
            options = opts,
            tags = parseStringList(obj.optJSONArray("tags")?.toString()),
            imagePaths = parseStringList(obj.optJSONArray("imagePaths")?.toString()),
            detectedColorHex = obj.optString("detectedColorHex").takeIf { it.isNotBlank() },
            detectedColorName = obj.optString("detectedColorName").takeIf { it.isNotBlank() },
            savedAt = obj.optLong("savedAt", 0L)
        )
    }.getOrNull()
}

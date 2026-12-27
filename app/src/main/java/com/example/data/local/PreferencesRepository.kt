package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AvailabilityStatus
import com.example.domain.model.CatalogViewMode
import com.example.domain.model.CommercialModality
import com.example.domain.model.EditorDraft
import com.example.domain.model.ProductCondition
import com.example.domain.model.ProductOption
import com.example.domain.model.SortOption
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mi_coleccion_prefs")

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dynamicColor: Boolean = false,
    val reduceTransparency: Boolean = false,
    val geminiModel: String = "gemini-2.5-flash",
    val searchHistory: List<String> = emptyList(),
    val defaultSortOption: SortOption = SortOption.UPDATED_DESC,
    val viewMode: CatalogViewMode = CatalogViewMode.GRID,
    val workspaceFolderUri: String? = null,
    val workspaceFolderName: String? = null
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val REDUCE_TRANSPARENCY = booleanPreferencesKey("reduce_transparency")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val SEARCH_HISTORY = stringPreferencesKey("search_history_json")
        val DEFAULT_SORT = stringPreferencesKey("default_sort")
        val VIEW_MODE = stringPreferencesKey("view_mode")
        val EDITOR_DRAFT = stringPreferencesKey("active_editor_draft_json")
        val WORKSPACE_FOLDER_URI = stringPreferencesKey("workspace_folder_uri")
        val WORKSPACE_FOLDER_NAME = stringPreferencesKey("workspace_folder_name")
    }

    val preferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        val mode = runCatching {
            ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name)
        }.getOrDefault(ThemeMode.DARK)

        val sort = runCatching {
            SortOption.valueOf(prefs[Keys.DEFAULT_SORT] ?: SortOption.UPDATED_DESC.name)
        }.getOrDefault(SortOption.UPDATED_DESC)

        val viewMode = runCatching {
            CatalogViewMode.valueOf(prefs[Keys.VIEW_MODE] ?: CatalogViewMode.GRID.name)
        }.getOrDefault(CatalogViewMode.GRID)

        val history = parseStringList(prefs[Keys.SEARCH_HISTORY])

        AppPreferences(
            themeMode = mode,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            reduceTransparency = prefs[Keys.REDUCE_TRANSPARENCY] ?: false,
            geminiModel = prefs[Keys.GEMINI_MODEL] ?: "gemini-2.5-flash",
            searchHistory = history,
            defaultSortOption = sort,
            viewMode = viewMode,
            workspaceFolderUri = prefs[Keys.WORKSPACE_FOLDER_URI],
            workspaceFolderName = prefs[Keys.WORKSPACE_FOLDER_NAME]
        )
    }

    val editorDraftFlow: Flow<EditorDraft?> = context.dataStore.data.map { prefs ->
        prefs[Keys.EDITOR_DRAFT]?.let { decodeDraft(it) }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setReduceTransparency(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REDUCE_TRANSPARENCY] = enabled }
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

    private fun parseStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
        }.getOrDefault(emptyList())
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
                        isPlan = o.optBoolean("isPlan", false)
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
            options = opts,
            tags = parseStringList(obj.optJSONArray("tags")?.toString()),
            imagePaths = parseStringList(obj.optJSONArray("imagePaths")?.toString()),
            detectedColorHex = obj.optString("detectedColorHex").takeIf { it.isNotBlank() },
            detectedColorName = obj.optString("detectedColorName").takeIf { it.isNotBlank() },
            savedAt = obj.optLong("savedAt", 0L)
        )
    }.getOrNull()
}

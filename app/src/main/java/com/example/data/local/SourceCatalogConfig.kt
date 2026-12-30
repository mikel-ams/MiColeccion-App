package com.example.data.local

import android.content.Context
import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject

internal class SourceCatalogConfig(context: Context) {
    private val file = AtomicFile(java.io.File(context.filesDir, "source_catalog_config.json"))
    fun save(vararg values: Pair<String, String?>) {
        val root = JSONObject()
        values.forEach { (key, value) -> if (value != null) root.put(key, value) }
        val out = file.startWrite()
        try { out.write(root.toString().toByteArray(Charsets.UTF_8)); file.finishWrite(out) }
        catch (e: Exception) { file.failWrite(out); throw e }
    }

    fun read(name: String): String? = if (!file.baseFile.exists()) null else
        JSONObject(file.readFully().toString(Charsets.UTF_8)).optString(name).takeIf { it.isNotBlank() }

    fun merge(name: String, generated: String): String {
        val raw = read(name) ?: return generated
        if (name == "ajustes.json") return raw
        if (name == "orden-productos.json") {
            val old = if (raw.trimStart().startsWith("[")) JSONObject() else JSONObject(raw)
            val custom = old.optJSONObject("custom") ?: JSONObject().also { old.put("custom", it) }
            custom.put("all", JSONObject(generated).getJSONObject("custom").getJSONArray("all"))
            return old.toString(2)
        }
        val old = JSONArray(raw)
        val fresh = JSONArray(generated)
        val merged = (0 until old.length()).map { old.get(it) }.toMutableList()
        for (i in 0 until fresh.length()) {
            val value = fresh.get(i)
            val id = (value as? JSONObject)?.optString("id")
            if (merged.none { item -> if (id != null) (item as? JSONObject)?.optString("id") == id else item == value }) merged.add(value)
        }
        return JSONArray(merged).toString(2)
    }
}

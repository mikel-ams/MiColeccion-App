package com.example.data.local

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.example.domain.logic.MarkdownManifestParser
import com.example.domain.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import java.util.UUID

/** Immutable physical journal. No OAuth tokens or API credentials are stored. */
class WorkspaceHistory(private val context: Context, private val preferences: PreferencesRepository) {
    data class Item(val name: String, val uri: Uri)
    private fun children(tree: Uri, id: String): List<Pair<String, String>> {
        val result = mutableListOf<Pair<String, String>>()
        val uri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, id)
        val columns = arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_DOCUMENT_ID)
        (context.contentResolver.query(uri, columns, null, null, null) ?: error("No se pudo leer historial")).use {
            while (it.moveToNext()) result.add(it.getString(0) to it.getString(1))
        }
        return result
    }

    private suspend fun location(): Pair<Uri, String>? {
        val uri = preferences.preferencesFlow.first().workspaceFolderUri ?: return null
        val tree = Uri.parse(uri)
        val root = DocumentsContract.getTreeDocumentId(tree)
        val direct = children(tree, root)
        val data = direct.firstOrNull { it.first.equals("datos", true) }?.second ?: root
        val existing = children(tree, data).firstOrNull { it.first.equals("historial", true) }?.second
        val id = existing ?: DocumentsContract.createDocument(context.contentResolver,
            DocumentsContract.buildDocumentUriUsingTree(tree, data),
            DocumentsContract.Document.MIME_TYPE_DIR, "historial")?.let { DocumentsContract.getDocumentId(it) }
            ?: error("No se pudo crear historial en la carpeta vinculada")
        return tree to id
    }

    suspend fun append(type: String, payload: JSONObject): Boolean = withContext(Dispatchers.IO) {
        val (tree, dir) = location() ?: return@withContext false
        val name = "${System.currentTimeMillis()}-$type-${UUID.randomUUID()}.json"
        payload.put("type", type).put("timestamp", System.currentTimeMillis())
        val uri = DocumentsContract.createDocument(context.contentResolver,
            DocumentsContract.buildDocumentUriUsingTree(tree, dir), "application/json", name)
            ?: error("No se pudo crear el registro de historial")
        val bytes = payload.toString(2).toByteArray(Charsets.UTF_8)
        (context.contentResolver.openOutputStream(uri, "wt") ?: error("No se pudo escribir historial")).use { it.write(bytes) }
        val verified = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        check(verified != null && verified.contentEquals(bytes)) { "No se pudo verificar el historial" }
        true
    }

    suspend fun list(): List<Item> = withContext(Dispatchers.IO) {
        val (tree, dir) = location() ?: return@withContext emptyList()
        children(tree, dir).filter { it.first.endsWith(".json") }.sortedByDescending { it.first }.map {
            Item(it.first, DocumentsContract.buildDocumentUriUsingTree(tree, it.second))
        }
    }

    suspend fun read(item: Item): JSONObject = withContext(Dispatchers.IO) {
        JSONObject(context.contentResolver.openInputStream(item.uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
            ?: error("No se pudo leer el registro"))
    }

    suspend fun catalogSnapshot(action: String, products: List<Product>, groups: List<CatalogGroup>, providers: List<CatalogProvider>, proposed: Product? = null) {
        val files = JSONObject()
        products.forEach { product -> files.put("datos/productos/${MarkdownManifestParser.productFileName(product)}", MarkdownManifestParser.toMarkdown(product)) }
        val record = JSONObject().put("action", action)
        if (proposed != null) {
            val before = products.firstOrNull { it.id == proposed.id }
            fun label(p: Product) = "${p.name} · ${p.displayPrice} ${p.currency} · ${p.availability.code}"
            record.put("priorLabel", before?.let { label(it) } ?: "Producto nuevo")
                .put("proposedLabel", label(proposed))
        }
        append("catalogo", record
            .put("products", files).put("groups", MarkdownManifestParser.toGroupsJson(groups))
            .put("providers", MarkdownManifestParser.toProvidersJson(providers))
            .put("colors", SourceCatalogConfig(context).merge("colores.json", MarkdownManifestParser.toColorsJson(products))))
    }
}

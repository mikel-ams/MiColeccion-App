package com.example.data.remote

import android.util.Base64
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

data class GeminiModelOption(
    val id: String,
    val label: String,
    val description: String
)

val SUPPORTED_GEMINI_MODELS = listOf(
    GeminiModelOption("gemini-2.5-flash", "Gemini 2.5 Flash", "Rápido y equilibrado para fichas y categorías"),
    GeminiModelOption("gemini-2.5-flash-lite", "Gemini 2.5 Flash-Lite", "Ultra rápido para etiquetas y color"),
    GeminiModelOption("gemini-2.5-pro", "Gemini 2.5 Pro", "Mayor calidad editorial en descripciones")
)

/**
 * BYOK REST client for Gemini API using OkHttp.
 * Passes the user's API key strictly via the `x-goog-api-key` header (never logged).
 */
class GeminiApiClient(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun generateDescription(
        apiKey: String,
        model: String,
        productName: String,
        tags: List<String>,
        conditionLabel: String
    ): Result<String> = executePrompt(
        apiKey = apiKey,
        model = model,
        prompt = buildString {
            appendLine("Redacta una descripción comercial breve, natural y atractiva en español (máximo 3 líneas, sin comillas ni emojis excesivos) para un producto de catálogo.")
            appendLine("Producto: $productName")
            appendLine("Condición: $conditionLabel")
            if (tags.isNotEmpty()) appendLine("Características: ${tags.joinToString(", ")}")
        }
    )

    suspend fun suggestGroup(
        apiKey: String,
        model: String,
        productName: String,
        description: String,
        existingGroups: List<String>
    ): Result<String> = executePrompt(
        apiKey = apiKey,
        model = model,
        prompt = buildString {
            appendLine("Responde ÚNICAMENTE con el nombre corto de la categoría/grupo más adecuado (máximo 3 palabras, sin punto final).")
            appendLine("Producto: $productName")
            if (description.isNotBlank()) appendLine("Descripción: $description")
            if (existingGroups.isNotEmpty()) {
                appendLine("Preferir una de estas categorías existentes si encaja: ${existingGroups.joinToString(", ")}")
            }
        }
    )

    suspend fun detectColorNameFromImage(
        apiKey: String,
        model: String,
        imageFile: File
    ): Result<String> = withContext(ioDispatcher) {
        try {
            if (!imageFile.exists() || imageFile.length() > 8 * 1024 * 1024) {
                return@withContext Result.failure(IllegalArgumentException("Imagen no disponible o demasiado grande."))
            }
            val encoded = Base64.encodeToString(imageFile.readBytes(), Base64.NO_WRAP)
            val mimeType = when (imageFile.extension.lowercase()) {
                "png" -> "image/png"
                "jpg", "jpeg" -> "image/jpeg"
                else -> "image/webp"
            }
            val parts = JSONArray().apply {
                put(JSONObject().put("text", "Indica únicamente el color predominante del producto principal en 1 o 2 palabras en español (ej: Negro mate, Terracota, Ámbar, Azul marino)."))
                put(
                    JSONObject().put(
                        "inlineData",
                        JSONObject().put("mimeType", mimeType).put("data", encoded)
                    )
                )
            }
            callGenerateContent(apiKey, model, parts)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun executePrompt(
        apiKey: String,
        model: String,
        prompt: String
    ): Result<String> = withContext(ioDispatcher) {
        try {
            val parts = JSONArray().put(JSONObject().put("text", prompt))
            callGenerateContent(apiKey, model, parts)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun callGenerateContent(
        apiKey: String,
        model: String,
        parts: JSONArray
    ): Result<String> {
        val safeModel = model.replace(Regex("[^a-zA-Z0-9._-]"), "").ifBlank { "gemini-2.5-flash" }
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$safeModel:generateContent"
        val bodyJson = JSONObject().apply {
            put("contents", JSONArray().put(JSONObject().put("parts", parts)))
        }.toString()

        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey.trim())
            .addHeader("Content-Type", "application/json")
            .post(bodyJson.toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val msg = runCatching {
                    JSONObject(rawBody).optJSONObject("error")?.optString("message")
                }.getOrNull().orEmpty()
                return Result.failure(
                    IllegalStateException(
                        if (msg.isNotBlank()) "Error Gemini (${response.code}): $msg"
                        else "Error de red Gemini (HTTP ${response.code})."
                    )
                )
            }
            val text = runCatching {
                val root = JSONObject(rawBody)
                val candidates = root.optJSONArray("candidates") ?: return@runCatching ""
                val first = candidates.optJSONObject(0) ?: return@runCatching ""
                val content = first.optJSONObject("content") ?: return@runCatching ""
                val respParts = content.optJSONArray("parts") ?: return@runCatching ""
                (0 until respParts.length())
                    .mapNotNull { respParts.optJSONObject(it)?.optString("text") }
                    .joinToString("")
                    .trim()
            }.getOrDefault("")

            return if (text.isNotBlank()) Result.success(text)
            else Result.failure(IllegalStateException("Gemini devolvió una respuesta vacía."))
        }
    }
}

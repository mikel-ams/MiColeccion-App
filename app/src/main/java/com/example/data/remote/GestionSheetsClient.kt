package com.example.data.remote

import com.example.domain.model.GESTION_SHEET_ID
import com.example.domain.model.GESTION_SUBSCRIPTORES_TAB
import com.example.domain.model.NewClientRequest
import com.example.domain.model.SheetFormulaHelper
import com.example.domain.model.SubscriptionDateParser
import com.example.domain.model.SubscriptionEntry
import com.example.domain.model.SubscriptionPricing
import com.example.domain.model.SubscriptionSheetParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class SheetsApiException(
    val httpCode: Int,
    override val message: String
) : IllegalStateException(message)

data class SheetSnapshot(
    val entries: List<SubscriptionEntry>,
    val rawRows: List<List<String>>
)

/**
 * OkHttp client for Google Sheets API v4 REST endpoints using an in-memory OAuth bearer token.
 * - Reads tab `Subscriptores` columns A:H preserving blank separator rows.
 * - `registerPayment` checks column A matches the client, then updates ONLY column D (ISO date).
 * - `addNewClient` inserts a row directly BEFORE the first blank separator and preserves column E's formula style.
 * - Never logs bearer tokens, emails, phones, or payment data.
 */
class GestionSheetsClient(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val spreadsheetId: String = GESTION_SHEET_ID,
    private val sheetTitle: String = GESTION_SUBSCRIPTORES_TAB
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun isValidHttpsUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        val parsed = trimmed.toHttpUrlOrNull() ?: return false
        return parsed.isHttps && parsed.host.isNotBlank()
    }

    suspend fun fetchUserEmail(accessToken: String): Result<String?> = withContext(ioDispatcher) {
        try {
            val request = Request.Builder()
                .url("https://www.googleapis.com/oauth2/v3/userinfo")
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errorBody = response.body?.string().orEmpty()
                    return@withContext Result.failure(
                        buildHttpError(response.code, errorBody, "No se pudo consultar el correo de la cuenta.")
                    )
                }
                val body = response.body?.string().orEmpty()
                val email = runCatching { JSONObject(body).optString("email") }
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() }
                Result.success(email)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.failure(IllegalStateException("Sin conexión al verificar la cuenta de Google."))
        }
    }

    suspend fun fetchSubscriptions(accessToken: String): Result<SheetSnapshot> = withContext(ioDispatcher) {
        try {
            val rawRows = fetchValuesMatrix(accessToken, valueRenderOption = "FORMATTED_VALUE")
            val entries = SubscriptionSheetParser.parseMatrix(rawRows, startSheetRow = 1)
            Result.success(SheetSnapshot(entries = entries, rawRows = rawRows))
        } catch (e: CancellationException) {
            throw e
        } catch (e: SheetsApiException) {
            Result.failure(e)
        } catch (_: Exception) {
            Result.failure(IllegalStateException("Sin conexión al leer la hoja de Google Sheets."))
        }
    }

    /**
     * Verifies column A still belongs to [entry], then updates ONLY column D (`Fecha de inicio`)
     * using ISO `YYYY-MM-DD` with `USER_ENTERED` so column E's formula stays untouched.
     */
    suspend fun registerPayment(
        accessToken: String,
        entry: SubscriptionEntry,
        newStartDateDdMmYyyy: String
    ): Result<Unit> = withContext(ioDispatcher) {
        try {
            if (entry.sheetRowNumber < 2) {
                return@withContext Result.failure(
                    IllegalArgumentException("Fila inválida para actualizar en la hoja.")
                )
            }
            val isoDate = SubscriptionDateParser.ddMmYyyyToIso(newStartDateDdMmYyyy)
                ?: return@withContext Result.failure(
                    IllegalArgumentException("Usa una fecha válida DD/MM/YYYY.")
                )

            val current = SubscriptionSheetParser.parseMatrix(fetchValuesMatrix(accessToken, "FORMATTED_VALUE"))
                .singleOrNull { it.sheetRowNumber == entry.sheetRowNumber }
            if (current == null || current.kind != entry.kind ||
                current.clientName.trim() != entry.clientName.trim() ||
                current.service.trim() != entry.service.trim() ||
                current.phone.trim() != entry.phone.trim() ||
                current.accountEmail.trim() != entry.accountEmail.trim() ||
                SubscriptionDateParser.parseFlexibleDate(current.startDateRaw) != SubscriptionDateParser.parseFlexibleDate(entry.startDateRaw)) {
                return@withContext Result.failure(IllegalStateException("La fila cambió; actualiza la hoja antes de registrar o revertir el pago."))
            }
            if (SubscriptionDateParser.parseFlexibleDate(current.startDateRaw) == SubscriptionDateParser.parseFlexibleDate(newStartDateDdMmYyyy)) {
                return@withContext Result.failure(IllegalStateException("Esta fecha ya está registrada."))
            }

            putValues(
                accessToken = accessToken,
                a1Range = "$sheetTitle!D${entry.sheetRowNumber}",
                values = listOf(listOf(isoDate))
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: SheetsApiException) {
            Result.failure(e)
        } catch (_: Exception) {
            Result.failure(IllegalStateException("Error de conexión al registrar el pago."))
        }
    }

    /**
     * Inserts a new client row directly BEFORE the first blank separator row so personal accounts
     * below the separator are never shifted into the clients block or overwritten.
     */
    suspend fun addNewClient(
        accessToken: String,
        request: NewClientRequest
    ): Result<Int> = withContext(ioDispatcher) {
        try {
            val cleanName = request.clientName.trim()
            val cleanService = request.service.trim()
            if (cleanName.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Escribe el nombre del cliente."))
            }
            if (cleanService.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Escribe el servicio contratado."))
            }
            val isoDate = SubscriptionDateParser.ddMmYyyyToIso(request.startDateDdMmYyyy)
                ?: return@withContext Result.failure(IllegalArgumentException("Usa una fecha válida DD/MM/YYYY."))
            if (!request.amountUsd.isFinite() || request.amountUsd <= 0.0 || request.amountUsd > 100_000.0) {
                return@withContext Result.failure(IllegalArgumentException("Ingresa un monto en USD válido."))
            }
            if (request.durationMonths !in 1..120) {
                return@withContext Result.failure(IllegalArgumentException("La duración debe estar entre 1 y 120 meses."))
            }

            val numericSheetId = fetchNumericSheetId(accessToken)
            val currentRows = fetchValuesMatrix(accessToken, valueRenderOption = "FORMATTED_VALUE")
            val insertRow1 = SheetFormulaHelper.findClientInsertRowNumber(currentRows)
            val previousRow1 = (insertRow1 - 1).takeIf { it >= 2 }
            val previousFormula = if (previousRow1 != null) {
                fetchSingleCellValue(
                    accessToken = accessToken,
                    cellRef = "E$previousRow1",
                    valueRenderOption = "FORMULA"
                )
            } else {
                null
            }
            val formulaE = SheetFormulaHelper.buildExpiryFormula(
                targetRowNumber = insertRow1,
                previousFormula = previousFormula,
                previousRowNumber = previousRow1
            )

            insertBlankRow(
                accessToken = accessToken,
                numericSheetId = numericSheetId,
                rowIndexZeroBased = insertRow1 - 1,
                inheritFromBefore = insertRow1 > 2
            )

            putValues(
                accessToken = accessToken,
                a1Range = "$sheetTitle!A$insertRow1:H$insertRow1",
                values = listOf(
                    listOf(
                        cleanName,
                        request.phone.trim(),
                        cleanService,
                        isoDate,
                        formulaE,
                        request.amountUsd,
                        request.durationMonths,
                        request.accountEmail.trim()
                    )
                )
            )
            Result.success(insertRow1)
        } catch (e: CancellationException) {
            throw e
        } catch (e: SheetsApiException) {
            Result.failure(e)
        } catch (_: Exception) {
            Result.failure(IllegalStateException("Error de conexión al crear el cliente."))
        }
    }

    /**
     * Optional reader for an HTTPS endpoint returning the base USD/CUP rate.
     * Supports JSON objects (`usd`, `rate`, `tasas.USD`) or a plain positive number.
     */
    suspend fun fetchOptionalBaseRate(rateUrl: String): Result<Double> = withContext(ioDispatcher) {
        try {
            val url = rateUrl.trim().toHttpUrlOrNull()
            if (url == null || !url.isHttps) {
                return@withContext Result.failure(
                    IllegalArgumentException("La URL de tasa debe usar https://")
                )
            }
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("No se pudo leer la tasa (HTTP ${response.code}).")
                    )
                }
                val body = response.body?.string().orEmpty().trim()
                val extracted = extractRateFromResponse(body)
                    ?: return@withContext Result.failure(
                        IllegalStateException("Respuesta de tasa sin un valor USD/CUP válido.")
                    )
                Result.success(extracted)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.failure(IllegalStateException("Error de conexión al leer la tasa."))
        }
    }

    private fun fetchNumericSheetId(accessToken: String): Int {
        val url = "https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId"
            .toHttpUrl()
            .newBuilder()
            .addQueryParameter("fields", "sheets.properties(sheetId,title)")
            .build()
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw buildHttpError(response.code, body, "No se pudo leer los metadatos de la hoja.")
            }
            val sheets = JSONObject(body).optJSONArray("sheets")
                ?: throw IllegalStateException("La hoja no devolvió pestañas.")
            for (i in 0 until sheets.length()) {
                val props = sheets.optJSONObject(i)?.optJSONObject("properties") ?: continue
                if (props.optString("title").equals(sheetTitle, ignoreCase = true)) {
                    return props.getInt("sheetId")
                }
            }
            throw IllegalStateException("No se encontró la pestaña «$sheetTitle» en el archivo.")
        }
    }

    private fun fetchValuesMatrix(
        accessToken: String,
        valueRenderOption: String
    ): List<List<String>> {
        val encodedRange = "$sheetTitle!A:H"
        val url = "https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId/values"
            .toHttpUrl()
            .newBuilder()
            .addPathSegment(encodedRange)
            .addQueryParameter("valueRenderOption", valueRenderOption)
            .build()
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw buildHttpError(response.code, body, "No se pudo leer la pestaña «$sheetTitle».")
            }
            val valuesArr = JSONObject(body).optJSONArray("values") ?: return emptyList()
            val matrix = mutableListOf<List<String>>()
            for (i in 0 until valuesArr.length()) {
                val rowArr = valuesArr.optJSONArray(i)
                if (rowArr == null) {
                    matrix.add(List(8) { "" })
                    continue
                }
                val cells = MutableList(8) { col ->
                    if (col < rowArr.length() && !rowArr.isNull(col)) {
                        rowArr.opt(col)?.toString().orEmpty().trim()
                    } else {
                        ""
                    }
                }
                matrix.add(cells)
            }
            return matrix
        }
    }

    private fun fetchSingleCellValue(
        accessToken: String,
        cellRef: String,
        valueRenderOption: String = "FORMATTED_VALUE"
    ): String? {
        val url = "https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId/values"
            .toHttpUrl()
            .newBuilder()
            .addPathSegment("$sheetTitle!$cellRef")
            .addQueryParameter("valueRenderOption", valueRenderOption)
            .build()
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw buildHttpError(response.code, body, "No se pudo verificar la fila antes de escribir.")
            }
            val rows = JSONObject(body).optJSONArray("values") ?: return null
            val firstRow = rows.optJSONArray(0) ?: return null
            return if (firstRow.length() > 0 && !firstRow.isNull(0)) {
                firstRow.opt(0)?.toString()
            } else {
                null
            }
        }
    }

    private fun insertBlankRow(
        accessToken: String,
        numericSheetId: Int,
        rowIndexZeroBased: Int,
        inheritFromBefore: Boolean
    ) {
        val url = "https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId:batchUpdate"
        val bodyJson = JSONObject().put(
            "requests",
            JSONArray().put(
                JSONObject().put(
                    "insertDimension",
                    JSONObject().apply {
                        put(
                            "range",
                            JSONObject().apply {
                                put("sheetId", numericSheetId)
                                put("dimension", "ROWS")
                                put("startIndex", rowIndexZeroBased)
                                put("endIndex", rowIndexZeroBased + 1)
                            }
                        )
                        put("inheritFromBefore", inheritFromBefore)
                    }
                )
            )
        ).toString()

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .post(bodyJson.toRequestBody(jsonMediaType))
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val errorBody = response.body?.string().orEmpty()
                throw buildHttpError(response.code, errorBody, "No se pudo insertar la nueva fila antes del separador.")
            }
        }
    }

    private fun putValues(
        accessToken: String,
        a1Range: String,
        values: List<List<Any>>
    ) {
        val url = "https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId/values"
            .toHttpUrl()
            .newBuilder()
            .addPathSegment(a1Range)
            .addQueryParameter("valueInputOption", "USER_ENTERED")
            .build()
        val rowsJson = JSONArray()
        values.forEach { row ->
            val arr = JSONArray()
            row.forEach { cell -> arr.put(cell) }
            rowsJson.put(arr)
        }
        val bodyJson = JSONObject().apply {
            put("range", a1Range)
            put("majorDimension", "ROWS")
            put("values", rowsJson)
        }.toString()

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .put(bodyJson.toRequestBody(jsonMediaType))
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val errorBody = response.body?.string().orEmpty()
                throw buildHttpError(response.code, errorBody, "No se pudo actualizar la hoja de Google Sheets.")
            }
        }
    }

    private fun buildHttpError(code: Int, errorBody: String, fallback: String): SheetsApiException {
        return SheetsApiException(
            httpCode = code,
            message = describeHttpError(code, errorBody, sheetTitle, fallback)
        )
    }

    companion object {
        internal fun describeHttpError(
            code: Int,
            errorBody: String,
            sheetTitle: String,
            fallback: String
        ): String {
            val detail = parseGoogleErrorDetail(errorBody)
            return when (code) {
                401 -> "La sesión de Google expiró. Reconecta tu cuenta."
                403 -> classifyForbiddenError(detail)
                404 -> "No se encontró la hoja o la pestaña «$sheetTitle»."
                429 -> "Demasiadas consultas seguidas a Google Sheets. Intenta en unos segundos."
                else -> {
                    val suffix = detail.displayMessage?.let { " Detalle: $it" }.orEmpty()
                    "$fallback (HTTP $code).$suffix"
                }
            }
        }

        private data class GoogleErrorDetail(
            val status: String,
            val reasons: List<String>,
            val message: String
        ) {
            val displayMessage: String?
                get() = message
                    .replace(Regex("""https?://\S+"""), "")
                    .replace(Regex("""\s+"""), " ")
                    .trim()
                    .take(180)
                    .takeIf { it.isNotBlank() }
        }

        private fun parseGoogleErrorDetail(errorBody: String): GoogleErrorDetail {
            val trimmed = errorBody.trim()
            if (!trimmed.startsWith("{")) {
                return GoogleErrorDetail(status = "", reasons = emptyList(), message = "")
            }
            val errorObj = runCatching { JSONObject(trimmed).optJSONObject("error") }.getOrNull()
                ?: return GoogleErrorDetail(status = "", reasons = emptyList(), message = "")
            val status = errorObj.optString("status").trim()
            val message = errorObj.optString("message").trim()
            val reasons = mutableListOf<String>()
            val detailsArr = errorObj.optJSONArray("details")
            if (detailsArr != null) {
                for (i in 0 until detailsArr.length()) {
                    val reason = detailsArr.optJSONObject(i)?.optString("reason")?.trim().orEmpty()
                    if (reason.isNotBlank()) reasons.add(reason)
                }
            }
            val errorsArr = errorObj.optJSONArray("errors")
            if (errorsArr != null) {
                for (i in 0 until errorsArr.length()) {
                    val reason = errorsArr.optJSONObject(i)?.optString("reason")?.trim().orEmpty()
                    if (reason.isNotBlank()) reasons.add(reason)
                }
            }
            return GoogleErrorDetail(status = status, reasons = reasons, message = message)
        }

        private fun classifyForbiddenError(detail: GoogleErrorDetail): String {
            val msgLower = detail.message.lowercase()
            val reasonsUpper = detail.reasons.map { it.uppercase() }
            val extra = detail.displayMessage?.let { " ($it)" }.orEmpty()

            return when {
                "SERVICE_DISABLED" in reasonsUpper ||
                    "ACCESSNOTCONFIGURED" in reasonsUpper ||
                    "has not been used in project" in msgLower ||
                    "sheets api" in msgLower && "disabled" in msgLower -> {
                    "HTTP 403 — Google Sheets API está deshabilitada en el proyecto de Google Cloud. Actívala en APIs y servicios y espera un par de minutos.$extra"
                }
                "ACCESS_TOKEN_SCOPE_INSUFFICIENT" in reasonsUpper ||
                    "insufficientPermissions" in detail.reasons ||
                    "insufficient authentication scopes" in msgLower -> {
                    "HTTP 403 — El permiso OAuth no incluye edición de Google Sheets. Desconecta y vuelve a conectar tu cuenta.$extra"
                }
                detail.status.equals("PERMISSION_DENIED", ignoreCase = true) ||
                    "does not have permission" in msgLower -> {
                    "HTTP 403 — Esta cuenta de Google no tiene permiso de Editor en la hoja. Verifica que esté compartida como Editor.$extra"
                }
                detail.displayMessage != null -> {
                    "HTTP 403 — Google rechazó el acceso: ${detail.displayMessage}"
                }
                else -> {
                    "HTTP 403 — Acceso denegado por Google Sheets (sin detalle adicional en la respuesta)."
                }
            }
        }
    }

    private fun extractRateFromResponse(body: String): Double? {
        if (body.startsWith("{")) {
            val obj = runCatching { JSONObject(body) }.getOrNull() ?: return null
            val candidates = listOf(
                obj.optString("usd"),
                obj.optString("USD"),
                obj.optString("rate"),
                obj.optString("tasa"),
                obj.optString("tasaBase"),
                obj.optJSONObject("tasas")?.optString("USD").orEmpty(),
                obj.optJSONObject("rates")?.optString("USD").orEmpty()
            )
            candidates.forEach { raw ->
                val parsed = SubscriptionPricing.parseFlexibleNumber(raw)
                if (parsed != null && parsed in 1.0..100_000.0) return parsed
            }
            return null
        }
        val plain = SubscriptionPricing.parseFlexibleNumber(body)
        return plain?.takeIf { it in 1.0..100_000.0 }
    }
}

package com.example.domain.model

import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

const val GESTION_SHEET_ID = "1odJXFyKWYION9XQFJJXX-CmXKm-7qDnHlWYUJ9YnMVU"
const val GESTION_SUBSCRIPTORES_TAB = "Subscriptores"
const val DEFAULT_TASAS_API_URL = "https://tasascup-api.appmovilhabana.workers.dev/api/v1/rates"

enum class SubscriptionKind(val label: String) {
    CLIENT("Clientes Activos"),
    FORMER_CLIENT("Antiguos Clientes"),
    PERSONAL("Mis servicios")
}

enum class SubscriptionStatus(val label: String) {
    OVERDUE_OR_TODAY("Vence hoy / Vencido"),
    DUE_SOON("Vence pronto"),
    ACTIVE("Activo"),
    UNKNOWN("Sin fecha")
}

enum class ClientsViewMode(val label: String) {
    CARDS("Tarjetas"),
    COMPACT("Compacta"),
    SUMMARY("Resumen")
}

data class SubscriptionEntry(
    val sheetRowNumber: Int,
    val clientName: String,
    val phone: String,
    val service: String,
    val startDateRaw: String,
    val dueDateRaw: String,
    val amountUsd: Double?,
    val durationMonths: Int?,
    val accountEmail: String,
    val kind: SubscriptionKind
) {
    val stableKey: String
        get() = "${kind.name}_${sheetRowNumber}_${clientName.lowercase(Locale.ROOT)}_${service.lowercase(Locale.ROOT)}"

    val dueDate: LocalDate?
        get() = SubscriptionDateParser.parseFlexibleDate(dueDateRaw)
            ?: SubscriptionDateParser.parseFlexibleDate(startDateRaw)?.let { start ->
                durationMonths?.takeIf { it > 0 }?.let { start.plusDays(it * 30L) }
            }

    val isDemo: Boolean
        get() {
            val haystack = "${clientName.lowercase(Locale.ROOT)} ${service.lowercase(Locale.ROOT)}"
            return haystack.contains("demo") || haystack.contains("prueba")
        }

    fun daysUntilDue(today: LocalDate = SubscriptionDateParser.todayInHavana()): Long? =
        dueDate?.let { ChronoUnit.DAYS.between(today, it) }

    fun isAdvanceNoticeWindow(today: LocalDate = SubscriptionDateParser.todayInHavana()): Boolean {
        val days = daysUntilDue(today) ?: return false
        return days in 3L..4L
    }

    fun isInvoiceDueWindow(today: LocalDate = SubscriptionDateParser.todayInHavana()): Boolean {
        val days = daysUntilDue(today) ?: return false
        return days in 1L..2L
    }

    fun status(today: LocalDate = SubscriptionDateParser.todayInHavana()): SubscriptionStatus {
        val days = daysUntilDue(today) ?: return SubscriptionStatus.UNKNOWN
        return when {
            days <= 0L -> SubscriptionStatus.OVERDUE_OR_TODAY
            days <= 4L -> SubscriptionStatus.DUE_SOON
            else -> SubscriptionStatus.ACTIVE
        }
    }
}

object SubscriptionPricing {
    const val DEFAULT_CLIENT_SURCHARGE_CUP = 20.0
    const val CLIENT_SURCHARGE_CUP = DEFAULT_CLIENT_SURCHARGE_CUP

    fun applicableRateCup(
        kind: SubscriptionKind,
        baseRateCup: Double?,
        clientSurchargeCup: Double = DEFAULT_CLIENT_SURCHARGE_CUP
    ): Double? {
        val base = baseRateCup?.takeIf { it.isFinite() && it > 0.0 } ?: return null
        val extra = clientSurchargeCup.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
        return when (kind) {
            SubscriptionKind.CLIENT, SubscriptionKind.FORMER_CLIENT -> base + extra
            SubscriptionKind.PERSONAL -> base
        }
    }

    fun totalCup(
        amountUsd: Double?,
        kind: SubscriptionKind,
        baseRateCup: Double?,
        clientSurchargeCup: Double = DEFAULT_CLIENT_SURCHARGE_CUP
    ): Double? {
        val usd = amountUsd?.takeIf { it.isFinite() && it > 0.0 } ?: return null
        val rate = applicableRateCup(kind, baseRateCup, clientSurchargeCup) ?: return null
        val total = usd * rate
        return total.takeIf { it.isFinite() && it > 0.0 }
    }

    fun formatUsd(amount: Double?): String {
        val v = amount?.takeIf { it.isFinite() && it > 0.0 } ?: return "—"
        val nf = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = if (v % 1.0 == 0.0) 0 else 2
            maximumFractionDigits = 2
        }
        return "$${nf.format(v)} USD"
    }

    fun formatCup(amount: Double?): String {
        val v = amount?.takeIf { it.isFinite() && it > 0.0 } ?: return "—"
        val rounded = Math.round(v)
        val nf = NumberFormat.getIntegerInstance(Locale.US)
        return "${nf.format(rounded)} CUP"
    }

    fun formatCupSpaceSeparated(amount: Double?): String {
        val v = amount?.takeIf { it.isFinite() && it > 0.0 } ?: return "—"
        val rounded = Math.round(v)
        val nf = NumberFormat.getIntegerInstance(Locale.US)
        return "${nf.format(rounded).replace(',', ' ')} CUP"
    }

    fun formatRate(rate: Double?): String {
        val v = rate?.takeIf { it.isFinite() && it > 0.0 } ?: return "—"
        val nf = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = if (v % 1.0 == 0.0) 0 else 2
            maximumFractionDigits = 2
        }
        return nf.format(v)
    }

    fun parseFlexibleNumber(raw: String): Double? {
        val cleaned = raw.trim()
            .replace("$", "")
            .replace("USD", "", ignoreCase = true)
            .replace("CUP", "", ignoreCase = true)
            .replace(" ", "")
        if (cleaned.isEmpty()) return null
        val normalized = when {
            cleaned.contains(',') && cleaned.contains('.') -> {
                if (cleaned.lastIndexOf(',') > cleaned.lastIndexOf('.')) {
                    cleaned.replace(".", "").replace(",", ".")
                } else {
                    cleaned.replace(",", "")
                }
            }
            cleaned.contains(',') -> cleaned.replace(',', '.')
            else -> cleaned
        }
        val value = normalized.toDoubleOrNull() ?: return null
        return value.takeIf { it.isFinite() && it > 0.0 && it < 1_000_000.0 }
    }
}

data class NewClientRequest(
    val clientName: String,
    val phone: String,
    val service: String,
    val startDateDdMmYyyy: String,
    val amountUsd: Double,
    val durationMonths: Int,
    val accountEmail: String
)

object SheetFormulaHelper {
    /**
     * Returns the 1-based sheet row number where a new client should be inserted:
     * directly BEFORE the first completely blank separator row (after header/clients).
     * Never overwrites personal accounts below the separator.
     */
    fun findClientInsertRowNumber(rawRows: List<List<String>>): Int {
        if (rawRows.isEmpty()) return 2
        var seenContentRow = false
        rawRows.forEachIndexed { index, row ->
            val cols = List(8) { col -> row.getOrNull(col)?.trim().orEmpty() }
            val isBlank = cols.all { it.isBlank() }
            if (isBlank && seenContentRow) {
                return (index + 1).coerceAtLeast(2)
            }
            if (!isBlank) {
                val isHeader = index == 0 &&
                    (cols[0].lowercase(Locale.ROOT).startsWith("cliente") || cols[0].lowercase(Locale.ROOT) == "nombre") &&
                    (cols[2].lowercase(Locale.ROOT).contains("servicio") || cols[3].lowercase(Locale.ROOT).contains("fecha"))
                if (!isHeader) {
                    seenContentRow = true
                }
            }
        }
        return (rawRows.size + 1).coerceAtLeast(2)
    }

    /**
     * Adapts the previous client row's column-E formula to [targetRowNumber], preserving
     * locale-specific separators (`;` vs `,`). Falls back to comma syntax if absent.
     */
    fun buildExpiryFormula(
        targetRowNumber: Int,
        previousFormula: String?,
        previousRowNumber: Int?
    ): String {
        val clean = previousFormula?.trim().orEmpty()
        if (clean.startsWith("=") && previousRowNumber != null && previousRowNumber >= 2) {
            val rowRegex = Regex("(?<![A-Z0-9_])([A-Z]{1,3})$previousRowNumber(?![0-9])", RegexOption.IGNORE_CASE)
            val adapted = rowRegex.replace(clean) { match ->
                "${match.groupValues[1]}$targetRowNumber"
            }
            if (adapted != clean || !clean.contains(previousRowNumber.toString())) {
                return adapted
            }
        }
        return "=IF(OR(D$targetRowNumber=\"\",G$targetRowNumber=\"\"),\"\",D$targetRowNumber+(G$targetRowNumber*30))"
    }
}

object SubscriptionCacheCodec {
    fun encode(entries: List<SubscriptionEntry>, syncedAtMillis: Long): String {
        val arr = JSONArray()
        entries.forEach { entry ->
            arr.put(JSONObject().apply {
                put("row", entry.sheetRowNumber)
                put("clientName", entry.clientName)
                put("phone", entry.phone)
                put("service", entry.service)
                put("startDateRaw", entry.startDateRaw)
                put("dueDateRaw", entry.dueDateRaw)
                entry.amountUsd?.let { put("amountUsd", it) }
                entry.durationMonths?.let { put("durationMonths", it) }
                put("accountEmail", entry.accountEmail)
                put("kind", entry.kind.name)
            })
        }
        return JSONObject().apply {
            put("version", 1)
            put("syncedAtMillis", syncedAtMillis)
            put("entries", arr)
        }.toString()
    }

    fun decode(rawJson: String): Pair<List<SubscriptionEntry>, Long>? {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return null
        return runCatching {
            val root = JSONObject(trimmed)
            val syncedAt = root.optLong("syncedAtMillis", 0L).takeIf { it > 0L } ?: 0L
            val arr = root.optJSONArray("entries") ?: return@runCatching null
            val list = mutableListOf<SubscriptionEntry>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val kind = runCatching {
                    SubscriptionKind.valueOf(o.optString("kind", SubscriptionKind.CLIENT.name))
                }.getOrDefault(SubscriptionKind.CLIENT)
                val usd = if (o.has("amountUsd") && !o.isNull("amountUsd")) {
                    o.optDouble("amountUsd").takeIf { it.isFinite() && it > 0.0 }
                } else null
                val months = if (o.has("durationMonths") && !o.isNull("durationMonths")) {
                    o.optInt("durationMonths").takeIf { it > 0 && it <= 120 }
                } else null
                list.add(
                    SubscriptionEntry(
                        sheetRowNumber = o.optInt("row", i + 2).coerceAtLeast(2),
                        clientName = o.optString("clientName"),
                        phone = o.optString("phone"),
                        service = o.optString("service"),
                        startDateRaw = o.optString("startDateRaw"),
                        dueDateRaw = o.optString("dueDateRaw"),
                        amountUsd = usd,
                        durationMonths = months,
                        accountEmail = o.optString("accountEmail"),
                        kind = kind
                    )
                )
            }
            list to syncedAt
        }.getOrNull()
    }
}

object SubscriptionDateParser {
    val HAVANA_ZONE: ZoneId = ZoneId.of("America/Havana")
    private val strictDdMmYyyy: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT)
    private val flexDdMmYyyy: DateTimeFormatter =
        DateTimeFormatter.ofPattern("d/M/uuuu").withResolverStyle(ResolverStyle.STRICT)

    fun todayInHavana(): LocalDate = LocalDate.now(HAVANA_ZONE)

    fun formatDdMmYyyy(date: LocalDate): String = date.format(strictDdMmYyyy)

    fun isValidDdMmYyyy(raw: String): Boolean {
        val trimmed = raw.trim()
        if (!Regex("^\\d{2}/\\d{2}/\\d{4}$").matches(trimmed)) return false
        return runCatching { LocalDate.parse(trimmed, strictDdMmYyyy) }.isSuccess
    }

    /** Converts valid DD/MM/YYYY to ISO YYYY-MM-DD so Sheets USER_ENTERED parses dates in any locale. */
    fun ddMmYyyyToIso(raw: String): String? {
        val trimmed = raw.trim()
        if (!isValidDdMmYyyy(trimmed)) return null
        return runCatching { LocalDate.parse(trimmed, strictDdMmYyyy).toString() }.getOrNull()
    }

    fun parseFlexibleDate(raw: String): LocalDate? {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return null
        runCatching { return LocalDate.parse(cleaned, strictDdMmYyyy) }
        runCatching { return LocalDate.parse(cleaned, flexDdMmYyyy) }
        if (cleaned.length >= 10 && cleaned[4] == '-' && cleaned[7] == '-') {
            runCatching { return LocalDate.parse(cleaned.substring(0, 10)) }
        }
        if (cleaned.contains('T')) {
            runCatching {
                return Instant.parse(cleaned).atZone(HAVANA_ZONE).toLocalDate()
            }
        }
        return null
    }
}

object SubscriptionSheetParser {

    /**
     * Parses Apps Script JSON (`{ "rows": [[...]], "startRow": 1 }`) or plain CSV.
     * Strictly preserves columns A–H and splits `CLIENT` (before first completely blank row)
     * from `PERSONAL` (after first completely blank row).
     */
    fun parseResponse(body: String): Result<List<SubscriptionEntry>> {
        val trimmed = body.trim().removePrefix("\uFEFF")
        if (trimmed.isEmpty()) {
            return Result.success(emptyList())
        }
        return if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            parseJsonPayload(trimmed)
        } else {
            runCatching {
                val matrix = parseCsv(trimmed)
                parseMatrix(matrix, startSheetRow = 1)
            }
        }
    }

    private fun parseJsonPayload(jsonText: String): Result<List<SubscriptionEntry>> = runCatching {
        if (jsonText.startsWith("[")) {
            val arr = JSONArray(jsonText)
            val matrix = jsonArrayToMatrix(arr)
            return@runCatching parseMatrix(matrix, startSheetRow = 1)
        }
        val obj = JSONObject(jsonText)
        if (obj.has("ok") && !obj.optBoolean("ok", true)) {
            val msg = obj.optString("error").ifBlank { "Error devuelto por Google Apps Script." }
            throw IllegalStateException(msg)
        }
        if (obj.has("rows")) {
            val startRow = obj.optInt("startRow", 1).coerceAtLeast(1)
            val arr = obj.getJSONArray("rows")
            val matrix = jsonArrayToMatrix(arr)
            return@runCatching parseMatrix(matrix, startSheetRow = startRow)
        }
        // Optional split format: { "clients": [...], "formerClients": [...], "personal": [...] }
        if (obj.has("clients") || obj.has("formerClients") || obj.has("personal")) {
            val out = mutableListOf<SubscriptionEntry>()
            obj.optJSONArray("clients")?.let { arr ->
                out.addAll(parseObjectRows(arr, SubscriptionKind.CLIENT))
            }
            obj.optJSONArray("formerClients")?.let { arr ->
                out.addAll(parseObjectRows(arr, SubscriptionKind.FORMER_CLIENT))
            }
            obj.optJSONArray("personal")?.let { arr ->
                out.addAll(parseObjectRows(arr, SubscriptionKind.PERSONAL))
            }
            return@runCatching out
        }
        throw IllegalArgumentException("Respuesta JSON sin campo 'rows' ni 'clients'.")
    }

    private fun parseObjectRows(arr: JSONArray, kind: SubscriptionKind): List<SubscriptionEntry> {
        val result = mutableListOf<SubscriptionEntry>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val rowNum = o.optInt("row", i + 2).coerceAtLeast(2)
            val name = o.optString("cliente", o.optString("client", "")).trim()
            val service = o.optString("servicio", o.optString("service", "")).trim()
            if (name.isBlank() && service.isBlank()) continue
            val phone = o.optString("telefono", o.optString("phone", "")).trim()
            val startRaw = o.optString("fechaInicio", o.optString("startDate", "")).trim()
            val dueRaw = o.optString("fechaVencimiento", o.optString("dueDate", "")).trim()
            val usd = SubscriptionPricing.parseFlexibleNumber(o.optString("montoUsd", o.optString("amountUsd", "")))
            val months = o.optString("duracionMeses", o.optString("durationMonths", ""))
                .trim().toIntOrNull()?.takeIf { it > 0 }
            val email = o.optString("usuarioCorreo", o.optString("accountEmail", "")).trim()
            result.add(
                SubscriptionEntry(
                    sheetRowNumber = rowNum,
                    clientName = name,
                    phone = phone,
                    service = service,
                    startDateRaw = normalizeDateCell(startRaw),
                    dueDateRaw = normalizeDateCell(dueRaw),
                    amountUsd = usd,
                    durationMonths = months,
                    accountEmail = email,
                    kind = kind
                )
            )
        }
        return result
    }

    private fun jsonArrayToMatrix(arr: JSONArray): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        for (i in 0 until arr.length()) {
            val rowArr = arr.optJSONArray(i) ?: JSONArray()
            val cells = MutableList(8) { colIdx ->
                if (colIdx < rowArr.length() && !rowArr.isNull(colIdx)) {
                    rowArr.opt(colIdx)?.toString().orEmpty().trim()
                } else {
                    ""
                }
            }
            rows.add(cells)
        }
        return rows
    }

    fun parseMatrix(rows: List<List<String>>, startSheetRow: Int = 1): List<SubscriptionEntry> {
        val entries = mutableListOf<SubscriptionEntry>()
        var sectionIndex = 0 // 0 = CLIENT, 1 = FORMER_CLIENT, 2 = PERSONAL
        var seenContentInSection = false
        var seenHeader = false

        rows.forEachIndexed { idx, rawRow ->
            val sheetRow = startSheetRow + idx
            val cols = List(8) { col -> rawRow.getOrNull(col)?.trim().orEmpty() }
            val isCompletelyBlank = cols.all { it.isBlank() }

            if (isCompletelyBlank) {
                if (seenContentInSection && sectionIndex < 2) {
                    sectionIndex += 1
                    seenContentInSection = false
                }
                return@forEachIndexed
            }

            if (!seenHeader && sectionIndex == 0 && isHeaderRow(cols)) {
                seenHeader = true
                return@forEachIndexed
            }

            val currentKind = when (sectionIndex) {
                0 -> SubscriptionKind.CLIENT
                1 -> SubscriptionKind.FORMER_CLIENT
                else -> SubscriptionKind.PERSONAL
            }

            val clientName = cols[0]
            val phone = cols[1]
            val service = cols[2]
            val startRaw = normalizeDateCell(cols[3])
            val dueRaw = normalizeDateCell(cols[4])
            val amountUsd = SubscriptionPricing.parseFlexibleNumber(cols[5])
            val durationMonths = SubscriptionPricing.parseFlexibleNumber(cols[6])
                ?.toInt()?.takeIf { it > 0 && it <= 120 }
            val email = cols[7]

            if (clientName.isBlank() && service.isBlank()) return@forEachIndexed
            seenContentInSection = true
            entries.add(
                SubscriptionEntry(
                    sheetRowNumber = sheetRow,
                    clientName = clientName,
                    phone = phone,
                    service = service,
                    startDateRaw = startRaw,
                    dueDateRaw = dueRaw,
                    amountUsd = amountUsd,
                    durationMonths = durationMonths,
                    accountEmail = email,
                    kind = currentKind
                )
            )
        }
        return entries
    }

    private fun isHeaderRow(cols: List<String>): Boolean {
        val a = cols[0].lowercase(Locale.ROOT)
        val c = cols[2].lowercase(Locale.ROOT)
        return (normalizeServiceKey(a).startsWith("gestion de subscriptores") || normalizeServiceKey(a).startsWith("gestion de suscriptores")) || (a == "cliente" || a.startsWith("cliente") || a == "nombre") &&
            (c.contains("servicio") || cols[3].lowercase(Locale.ROOT).contains("fecha"))
    }

    private fun normalizeDateCell(raw: String): String {
        val parsed = SubscriptionDateParser.parseFlexibleDate(raw)
        return if (parsed != null) SubscriptionDateParser.formatDdMmYyyy(parsed) else raw.trim()
    }

    /** Minimal RFC-4180 CSV parser preserving empty rows and quoted commas/newlines. */
    fun parseCsv(csv: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < csv.length) {
            val ch = csv[i]
            when {
                inQuotes -> {
                    if (ch == '"') {
                        if (i + 1 < csv.length && csv[i + 1] == '"') {
                            field.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        field.append(ch)
                    }
                }
                ch == '"' -> inQuotes = true
                ch == ',' -> {
                    currentRow.add(field.toString())
                    field.setLength(0)
                }
                ch == '\r' || ch == '\n' -> {
                    if (ch == '\r' && i + 1 < csv.length && csv[i + 1] == '\n') i++
                    currentRow.add(field.toString())
                    field.setLength(0)
                    rows.add(currentRow.toList())
                    currentRow.clear()
                }
                else -> field.append(ch)
            }
            i++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString())
            rows.add(currentRow.toList())
        }
        return rows
    }
}

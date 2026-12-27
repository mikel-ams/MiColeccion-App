package com.example.domain.logic

import com.example.domain.model.CommercialModality
import com.example.domain.model.Product
import java.util.Locale

data class ParsedAdVariant(
    val label: String,
    val price: Double,
    val features: List<String>
)

data class ParsedAdProduct(
    val name: String,
    val description: String,
    val primaryPrice: Double?,
    val variants: List<ParsedAdVariant> = emptyList()
)

/**
 * Kotlin port of `scripts/ad-format.js` from Mi Colección v1.13.3.
 * Supports:
 * ```
 * $Precio USD
 * Producto. característica 1, característica 2.
 * ```
 * Multiple blocks separated by blank lines sharing the same title become variants.
 */
object AdFormatCodec {
    private val priceLineRegex = Regex("^\\$\\s*([0-9]+(?:[.,][0-9]{1,2})?)\\s*usd\\s*$", RegexOption.IGNORE_CASE)

    fun parse(rawText: String): Result<ParsedAdProduct> {
        val cleaned = rawText.replace("\r\n", "\n").trim()
        if (cleaned.isBlank()) {
            return Result.failure(IllegalArgumentException("Pega primero el texto del anuncio."))
        }
        val blocks = cleaned.split(Regex("\\n\\s*\\n+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
        if (blocks.isEmpty()) {
            return Result.failure(IllegalArgumentException("No se detectaron bloques válidos."))
        }

        data class RawBlock(val price: Double, val title: String, val detail: String)

        val parsedBlocks = mutableListOf<RawBlock>()
        blocks.forEachIndexed { idx, block ->
            val lines = block.lines().map { it.trim() }.filter { it.isNotBlank() }
            if (lines.size < 2) {
                return Result.failure(
                    IllegalArgumentException("Bloque ${idx + 1}: usa al menos 2 líneas (\$Precio USD y Producto. características.).")
                )
            }
            val priceMatch = priceLineRegex.matchEntire(lines[0])
                ?: return Result.failure(
                    IllegalArgumentException("Bloque ${idx + 1}: la primera línea debe ser como \"\$15 USD\".")
                )
            val price = PriceFormatter.parsePositiveDouble(priceMatch.groupValues[1])
                ?: return Result.failure(
                    IllegalArgumentException("Bloque ${idx + 1}: precio inválido.")
                )
            val second = lines[1]
            val dotIdx = second.indexOf('.')
            val title = (if (dotIdx > 0) second.substring(0, dotIdx) else second).trim()
            if (title.isBlank()) {
                return Result.failure(
                    IllegalArgumentException("Bloque ${idx + 1}: falta el nombre del producto.")
                )
            }
            val afterDot = if (dotIdx > 0) second.substring(dotIdx + 1).trim() else ""
            val extraLines = lines.drop(2).joinToString(". ")
            val detail = listOf(afterDot, extraLines)
                .filter { it.isNotBlank() }
                .joinToString(". ")
                .trim()
                .removeSuffix(".")
                .trim()
            parsedBlocks.add(RawBlock(price = price, title = title, detail = detail))
        }

        if (parsedBlocks.size == 1) {
            val single = parsedBlocks.first()
            return Result.success(
                ParsedAdProduct(
                    name = single.title,
                    description = single.detail,
                    primaryPrice = single.price
                )
            )
        }

        val firstTitle = parsedBlocks.first().title
        val sameTitle = parsedBlocks.all { it.title.equals(firstTitle, ignoreCase = true) }
        if (!sameTitle) {
            return Result.failure(
                IllegalArgumentException("Cuando pegas varios bloques, todos deben compartir el mismo nombre de producto para crearse como variantes.")
            )
        }

        val variants = parsedBlocks.mapIndexed { idx, block ->
            val parts = block.detail
                .split(",", ";", "•")
                .map { it.trim() }
                .filter { it.isNotBlank() }
            val label = parts.firstOrNull()?.take(40) ?: "Opción ${idx + 1}"
            val features = if (parts.size > 1) parts.drop(1) else emptyList()
            ParsedAdVariant(label = label, price = block.price, features = features)
        }
        return Result.success(
            ParsedAdProduct(
                name = firstTitle,
                description = "",
                primaryPrice = null,
                variants = variants
            )
        )
    }

    fun format(product: Product): String {
        if (product.modality != CommercialModality.SINGLE_PRICE && product.options.isNotEmpty()) {
            return product.options.joinToString("\n\n") { opt ->
                val priceStr = formatUsdAmount(opt.price)
                val details = (listOf(opt.name) + opt.features).filter { it.isNotBlank() }.joinToString(", ")
                "$$priceStr USD\n${product.name}. $details."
            }
        }
        val price = product.displayPrice ?: 0.0
        val priceStr = formatUsdAmount(price)
        val details = buildList {
            if (product.description.isNotBlank()) add(product.description.trim().removeSuffix("."))
            if (product.tags.isNotEmpty()) add(product.tags.joinToString(", "))
        }.joinToString(". ")
        return if (details.isNotBlank()) {
            "$$priceStr USD\n${product.name}. $details."
        } else {
            "$$priceStr USD\n${product.name}."
        }
    }

    private fun formatUsdAmount(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString()
        else String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
}

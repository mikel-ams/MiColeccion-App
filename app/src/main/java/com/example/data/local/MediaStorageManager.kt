package com.example.data.local

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.palette.graphics.Palette
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

data class DetectedColorInfo(
    val hex: String,
    val name: String
)

enum class SquarePaddingMode(val label: String) {
    NONE("Original"),
    WHITE("Fondo blanco"),
    BLACK("Fondo negro"),
    AUTO_AVERAGE("Tono medio")
}

data class ImageEditOptions(
    val rotationDegrees: Int = 0,
    val squarePadding: SquarePaddingMode = SquarePaddingMode.NONE,
    val webpQuality: Int = 84
)

data class ImageMeta(
    val width: Int,
    val height: Int,
    val sizeBytes: Long
)

data class ImageEditPreview(
    val tempFile: File,
    val meta: ImageMeta
)

data class ExtractedColorCluster(
    val colorName: String,
    val avgR: Int,
    val avgG: Int,
    val avgB: Int,
    val sampleCount: Int
)

/**
 * Manages internal catalog media (`filesDir/catalog_media/`), WebP optimization,
 * path-traversal-safe resolution, FileProvider URIs, MediaStore saving, and local Palette fallback.
 */
class MediaStorageManager(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    val mediaDir: File by lazy {
        File(context.filesDir, "catalog_media").apply { if (!exists()) mkdirs() }
    }

    val exportsCacheDir: File by lazy {
        File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
    }

    val museCacheDir: File by lazy {
        File(context.cacheDir, "muse").apply { if (!exists()) mkdirs() }
    }

    val imageEditCacheDir: File by lazy {
        File(context.cacheDir, "image_edit").apply { if (!exists()) mkdirs() }
    }

    fun resolveSafeMediaFile(relativePath: String): File? {
        if (relativePath.isBlank() || relativePath.contains('\u0000')) return null
        if (relativePath.matches(Regex("^[a-zA-Z]:.*"))) return null
        val normalized = relativePath.replace('\\', '/').trim()
        val segments = normalized.split('/').filter { it.isNotEmpty() }
        if (segments.isEmpty() || segments.any { it == ".." || it == "." }) return null
        // Catalog media is stored flat in mediaDir by file name.
        val fileName = segments.last()
        if (fileName.isBlank() || fileName == "." || fileName == "..") return null
        val baseCanonical = mediaDir.canonicalFile
        val target = File(baseCanonical, fileName).canonicalFile
        return if (target.path.startsWith(baseCanonical.path + File.separator)) target else null
    }

    suspend fun importImageFromUri(uri: Uri): String? = withContext(ioDispatcher) {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            saveNormalizedWebp(stream, "img_${UUID.randomUUID().toString().take(12)}.webp")
        }
    }

    /**
     * Fast streaming import for ZIPs and SAF folders.
     * Existing `.webp` files are written directly to disk without double lossy re-encoding or loading into RAM.
     */
    suspend fun saveStreamToCatalogMedia(inputStream: InputStream, originalName: String): String? =
        withContext(ioDispatcher) {
            if (originalName.isBlank() || originalName.contains('\u0000')) return@withContext null
            val normalized = originalName.replace('\\', '/').trim()
            val segments = normalized.split('/').filter { it.isNotEmpty() }
            if (segments.isEmpty() || segments.any { it == ".." || it == "." }) return@withContext null
            val base = segments.last()
            val ext = base.substringAfterLast('.', "").lowercase(Locale.ROOT)
            val stem = base.substringBeforeLast('.')
                .replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .ifBlank { "img_${UUID.randomUUID().toString().take(8)}" }

            if (ext == "webp") {
                val fileName = "$stem.webp"
                val target = resolveSafeMediaFile(fileName) ?: return@withContext null
                var total = 0L
                FileOutputStream(target).use { out ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val read = inputStream.read(buf)
                        if (read == -1) break
                        total += read
                        if (total > MAX_IMAGE_BYTES) {
                            target.delete()
                            return@withContext null
                        }
                        out.write(buf, 0, read)
                    }
                }
                if (total == 0L) {
                    target.delete()
                    return@withContext null
                }
                return@withContext fileName
            }

            // Convert PNG/JPG/JPEG to optimized WebP
            val bytes = inputStream.readBytesLimited(MAX_IMAGE_BYTES) ?: return@withContext null
            saveNormalizedWebpBytes(bytes, "$stem.webp")
        }

    suspend fun saveNormalizedWebp(inputStream: InputStream, preferredName: String): String? =
        withContext(ioDispatcher) {
            val bytes = inputStream.readBytesLimited(MAX_IMAGE_BYTES) ?: return@withContext null
            saveNormalizedWebpBytes(bytes, preferredName)
        }

    suspend fun saveNormalizedWebpBytes(rawBytes: ByteArray, preferredName: String): String? =
        withContext(ioDispatcher) {
            val safeStem = preferredName.substringAfterLast('/')
                .substringAfterLast('\\')
                .substringBeforeLast('.')
                .replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .ifBlank { "img_${UUID.randomUUID().toString().take(8)}" }
            val fileName = "$safeStem.webp"
            val target = resolveSafeMediaFile(fileName) ?: return@withContext null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            val maxDim = max(bounds.outWidth, bounds.outHeight)
            val sampleSize = if (maxDim > MAX_DIMENSION_PX) {
                var s = 1
                while (maxDim / (s * 2) >= MAX_DIMENSION_PX) s *= 2
                s
            } else 1

            val decoded = BitmapFactory.decodeByteArray(
                rawBytes,
                0,
                rawBytes.size,
                BitmapFactory.Options().apply { inSampleSize = sampleSize }
            ) ?: return@withContext null

            val scaled = scaleDownIfNeeded(decoded, MAX_DIMENSION_PX)
            FileOutputStream(target).use { out ->
                scaled.compress(webpCompressFormat(), 84, out)
            }
            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()
            fileName
        }

    suspend fun getImageMeta(relativePath: String): ImageMeta? = withContext(ioDispatcher) {
        val file = resolveSafeMediaFile(relativePath) ?: return@withContext null
        if (!file.exists()) return@withContext null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
        ImageMeta(bounds.outWidth, bounds.outHeight, file.length())
    }

    /**
     * Renders an edited preview to `cacheDir/image_edit/` without touching the original file.
     */
    suspend fun renderEditedPreview(
        relativePath: String,
        options: ImageEditOptions
    ): ImageEditPreview? = withContext(ioDispatcher) {
        val source = resolveSafeMediaFile(relativePath) ?: return@withContext null
        if (!source.exists()) return@withContext null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(source.absolutePath, bounds)
        val maxDim = max(bounds.outWidth, bounds.outHeight)
        val sampleSize = if (maxDim > MAX_DIMENSION_PX) {
            var s = 1
            while (maxDim / (s * 2) >= MAX_DIMENSION_PX) s *= 2
            s
        } else 1

        var current = BitmapFactory.decodeFile(
            source.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sampleSize }
        ) ?: return@withContext null

        try {
            val normalizedRot = ((options.rotationDegrees % 360) + 360) % 360
            if (normalizedRot != 0) {
                val matrix = Matrix().apply { postRotate(normalizedRot.toFloat()) }
                val rotated = Bitmap.createBitmap(current, 0, 0, current.width, current.height, matrix, true)
                if (rotated !== current) current.recycle()
                current = rotated
            }

            if (options.squarePadding != SquarePaddingMode.NONE && current.width != current.height) {
                val side = max(current.width, current.height)
                val bgColor = when (options.squarePadding) {
                    SquarePaddingMode.WHITE -> Color.WHITE
                    SquarePaddingMode.BLACK -> Color.BLACK
                    SquarePaddingMode.AUTO_AVERAGE -> computeBorderAverageColor(current)
                    SquarePaddingMode.NONE -> Color.TRANSPARENT
                }
                val squared = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(squared)
                canvas.drawColor(bgColor)
                val left = (side - current.width) / 2f
                val top = (side - current.height) / 2f
                canvas.drawBitmap(current, left, top, null)
                current.recycle()
                current = squared
            }

            val scaled = scaleDownIfNeeded(current, MAX_DIMENSION_PX)
            if (scaled !== current) {
                current.recycle()
                current = scaled
            }

            if (!imageEditCacheDir.exists()) imageEditCacheDir.mkdirs()
            val tempFile = File(imageEditCacheDir, "preview_${UUID.randomUUID().toString().take(10)}.webp")
            val quality = options.webpQuality.coerceIn(70, 92)
            FileOutputStream(tempFile).use { out ->
                current.compress(webpCompressFormat(), quality, out)
            }
            ImageEditPreview(
                tempFile = tempFile,
                meta = ImageMeta(current.width, current.height, tempFile.length())
            )
        } catch (e: CancellationException) {
            throw e
        } finally {
            if (!current.isRecycled) current.recycle()
        }
    }

    /**
     * Copies a verified temp preview into `catalog_media/` as a new WebP filename so the
     * original saved photo remains intact if the user cancels the product editor.
     */
    suspend fun commitEditedTempImage(tempFile: File): String? = withContext(ioDispatcher) {
        if (!tempFile.exists()) return@withContext null
        val editBase = imageEditCacheDir.canonicalFile.path + File.separator
        if (!tempFile.canonicalFile.path.startsWith(editBase)) return@withContext null
        val newName = "img_${UUID.randomUUID().toString().take(12)}.webp"
        val dest = resolveSafeMediaFile(newName) ?: return@withContext null
        return@withContext try {
            tempFile.inputStream().use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            }
            tempFile.delete()
            newName
        } catch (e: CancellationException) {
            dest.delete()
            throw e
        } catch (_: Exception) {
            dest.delete()
            null
        }
    }

    fun deleteSafeMediaFile(relativePath: String): Boolean {
        val target = resolveSafeMediaFile(relativePath) ?: return false
        return if (target.exists() && target.isFile) target.delete() else false
    }

    suspend fun countOrphanMedia(referencedPaths: Set<String>): Int = withContext(ioDispatcher) {
        val allowed = referencedPaths.mapNotNull { resolveSafeMediaFile(it)?.name }.toSet()
        mediaDir.listFiles().orEmpty().count { it.isFile && it.name !in allowed }
    }

    suspend fun cleanupOrphanMedia(referencedPaths: Set<String>): Int = withContext(ioDispatcher) {
        val allowed = referencedPaths.mapNotNull { resolveSafeMediaFile(it)?.name }.toSet()
        var deleted = 0
        mediaDir.listFiles().orEmpty().forEach { file ->
            if (file.isFile && file.name !in allowed && file.delete()) {
                deleted++
            }
        }
        deleted
    }

    suspend fun countMediaFiles(): Int = withContext(ioDispatcher) {
        mediaDir.listFiles().orEmpty().count { it.isFile }
    }

    suspend fun calculateMediaUsageBytes(): Long = withContext(ioDispatcher) {
        dirSize(mediaDir)
    }

    suspend fun calculateCacheUsageBytes(): Long = withContext(ioDispatcher) {
        dirSize(exportsCacheDir) + dirSize(museCacheDir) + dirSize(imageEditCacheDir)
    }

    suspend fun clearTempCaches(): Long = withContext(ioDispatcher) {
        val before = calculateCacheUsageBytes()
        listOf(exportsCacheDir, museCacheDir, imageEditCacheDir).forEach { dir ->
            dir.listFiles().orEmpty().forEach { it.deleteRecursively() }
            if (!dir.exists()) dir.mkdirs()
        }
        before
    }

    suspend fun detectDominantColorOffline(relativePath: String): DetectedColorInfo? =
        withContext(ioDispatcher) {
            val file = resolveSafeMediaFile(relativePath) ?: return@withContext null
            if (!file.exists()) return@withContext null
            val bitmap = BitmapFactory.decodeFile(
                file.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = 4 }
            ) ?: return@withContext null
            try {
                val palette = Palette.from(bitmap).generate()
                val rgb = palette.getVibrantColor(
                    palette.getDominantColor(palette.getMutedColor(Color.GRAY))
                )
                val hex = String.format("#%06X", 0xFFFFFF and rgb)
                DetectedColorInfo(hex = hex, name = approximateColorName(rgb))
            } finally {
                bitmap.recycle()
            }
        }

    /**
     * Extracts compact local RGB clusters (no bitmaps stored) for `color_cache`.
     */
    suspend fun extractColorClusters(relativePath: String): List<ExtractedColorCluster> =
        withContext(ioDispatcher) {
            val file = resolveSafeMediaFile(relativePath) ?: return@withContext emptyList()
            if (!file.exists()) return@withContext emptyList()
            val bitmap = BitmapFactory.decodeFile(
                file.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = 8 }
            ) ?: return@withContext emptyList()
            try {
                val palette = Palette.from(bitmap).maximumColorCount(8).generate()
                val grouped = linkedMapOf<String, MutableList<Palette.Swatch>>()
                palette.swatches.forEach { swatch ->
                    val name = approximateColorName(swatch.rgb)
                    grouped.getOrPut(name) { mutableListOf() }.add(swatch)
                }
                grouped.map { (name, swatches) ->
                    val total = swatches.sumOf { it.population }.coerceAtLeast(1)
                    val avgR = (swatches.sumOf { Color.red(it.rgb) * it.population } / total).coerceIn(0, 255)
                    val avgG = (swatches.sumOf { Color.green(it.rgb) * it.population } / total).coerceIn(0, 255)
                    val avgB = (swatches.sumOf { Color.blue(it.rgb) * it.population } / total).coerceIn(0, 255)
                    ExtractedColorCluster(
                        colorName = name,
                        avgR = avgR,
                        avgG = avgG,
                        avgB = avgB,
                        sampleCount = total
                    )
                }.sortedByDescending { it.sampleCount }
            } finally {
                bitmap.recycle()
            }
        }

    suspend fun writeExportBitmap(bitmap: Bitmap, fileName: String): File = withContext(ioDispatcher) {
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = File(exportsCacheDir, if (safeName.endsWith(".png")) safeName else "$safeName.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 96, out)
        }
        file
    }

    fun getShareUri(file: File): Uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )

    suspend fun saveImageToGallery(bitmap: Bitmap, displayName: String): Uri? = withContext(ioDispatcher) {
        val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, if (safeName.endsWith(".png")) safeName else "$safeName.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/MiColeccion")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return@withContext null
        context.contentResolver.openOutputStream(uri)?.use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 96, out)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
        }
        uri
    }

    suspend fun saveZipToDownloads(sourceFile: File, displayName: String): Boolean = withContext(ioDispatcher) {
        val safeName = if (displayName.endsWith(".zip")) displayName else "$displayName.zip"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                put(MediaStore.Downloads.MIME_TYPE, "application/zip")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/MiColeccion")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext false
            context.contentResolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
            true
        } else {
            val destDir = File(
                context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
                "MiColeccion"
            ).apply { mkdirs() }
            sourceFile.copyTo(File(destDir, safeName), overwrite = true)
            true
        }
    }

    private fun webpCompressFormat(): Bitmap.CompressFormat =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }

    private fun dirSize(dir: File): Long =
        dir.listFiles().orEmpty().sumOf { file ->
            if (file.isDirectory) dirSize(file) else file.length()
        }

    private fun computeBorderAverageColor(bitmap: Bitmap): Int {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return Color.WHITE
        var r = 0L
        var g = 0L
        var b = 0L
        var count = 0L
        val stepX = (w / 16).coerceAtLeast(1)
        val stepY = (h / 16).coerceAtLeast(1)
        for (x in 0 until w step stepX) {
            val top = bitmap.getPixel(x, 0)
            val bot = bitmap.getPixel(x, h - 1)
            r += Color.red(top) + Color.red(bot)
            g += Color.green(top) + Color.green(bot)
            b += Color.blue(top) + Color.blue(bot)
            count += 2
        }
        for (y in 0 until h step stepY) {
            val left = bitmap.getPixel(0, y)
            val right = bitmap.getPixel(w - 1, y)
            r += Color.red(left) + Color.red(right)
            g += Color.green(left) + Color.green(right)
            b += Color.blue(left) + Color.blue(right)
            count += 2
        }
        if (count == 0L) return Color.WHITE
        return Color.rgb((r / count).toInt(), (g / count).toInt(), (b / count).toInt())
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val longest = max(w, h)
        if (longest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / longest.toFloat()
        return Bitmap.createScaledBitmap(
            bitmap,
            (w * ratio).roundToInt().coerceAtLeast(1),
            (h * ratio).roundToInt().coerceAtLeast(1),
            true
        )
    }

    private fun InputStream.readBytesLimited(maxBytes: Int): ByteArray? {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val read = read(buf)
            if (read == -1) break
            total += read
            if (total > maxBytes) return null
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }

    companion object {
        private const val MAX_DIMENSION_PX = 1280
        private const val MAX_IMAGE_BYTES = 18 * 1024 * 1024

        fun approximateColorName(rgb: Int): String {
            val hsv = FloatArray(3)
            Color.colorToHSV(rgb, hsv)
            val hue = hsv[0]
            val sat = hsv[1]
            val v = hsv[2]
            return when {
                v < 0.2f -> "Negro"
                sat < 0.14f && v > 0.82f -> "Blanco"
                sat < 0.16f -> "Gris"
                hue < 18f || hue >= 342f -> "Rojo"
                hue < 42f -> "Terracota / Naranja"
                hue < 65f -> "Ámbar / Amarillo"
                hue < 160f -> "Verde"
                hue < 200f -> "Turquesa"
                hue < 255f -> "Azul"
                hue < 295f -> "Violeta"
                else -> "Rosa"
            }
        }
    }
}

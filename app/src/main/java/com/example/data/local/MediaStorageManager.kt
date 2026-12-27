package com.example.data.local

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.palette.graphics.Palette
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

    fun resolveSafeMediaFile(relativePath: String): File? {
        if (relativePath.isBlank()) return null
        val sanitized = relativePath.substringAfterLast('/').substringAfterLast('\\').trim()
        if (sanitized.isBlank() || sanitized.contains("..")) return null
        val baseCanonical = mediaDir.canonicalFile
        val target = File(baseCanonical, sanitized).canonicalFile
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
            val base = originalName.substringAfterLast('/').substringAfterLast('\\').trim()
            if (base.isBlank() || base.contains("..")) return@withContext null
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
            val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            FileOutputStream(target).use { out ->
                scaled.compress(format, 84, out)
            }
            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()
            fileName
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

package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object ImageUtils {

    suspend fun uriToBase64(
        context: Context,
        uri: Uri,
        maxDimension: Int = 800,
        maxBase64Chars: Int = 350_000
    ): String = withContext(Dispatchers.IO) {
        try {
            val contentResolver = context.contentResolver

            // First decode bounds only
            var options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }

            val originalWidth = options.outWidth
            val originalHeight = options.outHeight
            if (originalWidth <= 0 || originalHeight <= 0) return@withContext ""

            // Calculate sample size
            var sampleSize = 1
            val largestDim = max(originalWidth, originalHeight)
            while (largestDim / (sampleSize * 2) >= maxDimension) {
                sampleSize *= 2
            }

            options = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inJustDecodeBounds = false
            }

            val sampledBitmap = contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            } ?: return@withContext ""

            // Read EXIF orientation if available
            val orientedBitmap = try {
                val exifRotation = contentResolver.openInputStream(uri)?.use { exifStream ->
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                        val exif = android.media.ExifInterface(exifStream)
                        when (exif.getAttributeInt(
                            android.media.ExifInterface.TAG_ORIENTATION,
                            android.media.ExifInterface.ORIENTATION_NORMAL
                        )) {
                            android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                            android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                            android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                            else -> 0f
                        }
                    } else 0f
                } ?: 0f
                if (exifRotation != 0f) rotateBitmap(sampledBitmap, exifRotation) else sampledBitmap
            } catch (_: Exception) {
                sampledBitmap
            }

            // Scale precisely if still larger than maxDimension
            val scale = maxDimension.toFloat() / max(orientedBitmap.width, orientedBitmap.height).toFloat()
            val finalBitmap = if (scale < 1.0f) {
                val targetW = (orientedBitmap.width * scale).roundToInt().coerceAtLeast(1)
                val targetH = (orientedBitmap.height * scale).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(orientedBitmap, targetW, targetH, true)
            } else {
                orientedBitmap
            }

            bitmapToBase64(finalBitmap, quality = 75, maxBase64Chars = maxBase64Chars)
        } catch (e: Exception) {
            e.printStackTrace()
            ""
        }
    }

    fun base64ToBitmap(base64Str: String): Bitmap? {
        if (base64Str.isBlank()) return null
        return try {
            val cleanStr = if (base64Str.contains(",")) {
                base64Str.substringAfter(",")
            } else {
                base64Str
            }
            val decodedBytes = Base64.decode(cleanStr, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
        } catch (e: Exception) {
            null
        }
    }

    fun bitmapToBase64(
        bitmap: Bitmap,
        quality: Int = 80,
        maxBase64Chars: Int = 350_000
    ): String {
        return try {
            var working = bitmap
            val qualities = listOf(quality.coerceIn(25, 95), 65, 50, 35, 25).distinct()

            for (attempt in 0 until 4) {
                for (q in qualities) {
                    val outputStream = ByteArrayOutputStream()
                    working.compress(Bitmap.CompressFormat.JPEG, q, outputStream)
                    val encoded = Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
                    if (encoded.length <= maxBase64Chars || (attempt == 3 && q == qualities.last())) {
                        return encoded
                    }
                }
                val nextW = (working.width * 0.72f).roundToInt().coerceAtLeast(1)
                val nextH = (working.height * 0.72f).roundToInt().coerceAtLeast(1)
                if (nextW == working.width && nextH == working.height) break
                working = Bitmap.createScaledBitmap(working, nextW, nextH, true)
            }

            val fallbackStream = ByteArrayOutputStream()
            working.compress(Bitmap.CompressFormat.JPEG, 25, fallbackStream)
            Base64.encodeToString(fallbackStream.toByteArray(), Base64.NO_WRAP)
        } catch (e: Exception) {
            ""
        }
    }

    fun ensureMaxBase64Size(base64Str: String, maxBase64Chars: Int = 350_000): String {
        if (base64Str.isBlank() || base64Str.length <= maxBase64Chars) return base64Str
        val bmp = base64ToBitmap(base64Str) ?: return base64Str
        val compressed = bitmapToBase64(bmp, quality = 70, maxBase64Chars = maxBase64Chars)
        return compressed.ifBlank { base64Str }
    }

    fun recompressBase64ListForBudget(
        images: List<String>,
        totalMaxChars: Int = 560_000,
        singleMaxChars: Int = 350_000
    ): List<String> {
        val valid = images.filter { it.isNotBlank() }
        if (valid.isEmpty()) return emptyList()
        val totalLen = valid.sumOf { it.length }
        if (totalLen <= totalMaxChars && valid.all { it.length <= singleMaxChars }) {
            return valid
        }
        val perImageBudget = (totalMaxChars / valid.size).coerceIn(40_000, singleMaxChars)
        return valid.map { img ->
            if (img.length <= perImageBudget) img else ensureMaxBase64Size(img, perImageBudget)
        }
    }

    fun rotateBitmap(source: Bitmap, degrees: Float): Bitmap {
        val cleanDegrees = ((degrees % 360f) + 360f) % 360f
        if (cleanDegrees == 0f) return source
        val matrix = android.graphics.Matrix()
        matrix.postRotate(cleanDegrees)
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    fun flipBitmap(source: Bitmap, horizontal: Boolean, vertical: Boolean): Bitmap {
        if (!horizontal && !vertical) return source
        val matrix = android.graphics.Matrix()
        val sx = if (horizontal) -1f else 1f
        val sy = if (vertical) -1f else 1f
        matrix.preScale(sx, sy)
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    /**
     * Crops a bitmap based on normalized coordinates (0f to 1f relative to source dimensions)
     */
    fun cropBitmap(source: Bitmap, leftFrac: Float, topFrac: Float, rightFrac: Float, bottomFrac: Float): Bitmap {
        val l = (leftFrac.coerceIn(0f, 1f) * source.width).roundToInt()
        val t = (topFrac.coerceIn(0f, 1f) * source.height).roundToInt()
        val r = (rightFrac.coerceIn(0f, 1f) * source.width).roundToInt()
        val b = (bottomFrac.coerceIn(0f, 1f) * source.height).roundToInt()

        val width = (r - l).coerceAtLeast(1)
        val height = (b - t).coerceAtLeast(1)

        val safeX = l.coerceIn(0, (source.width - width).coerceAtLeast(0))
        val safeY = t.coerceIn(0, (source.height - height).coerceAtLeast(0))
        val safeW = width.coerceAtMost(source.width - safeX).coerceAtLeast(1)
        val safeH = height.coerceAtMost(source.height - safeY).coerceAtLeast(1)

        return Bitmap.createBitmap(source, safeX, safeY, safeW, safeH)
    }

    enum class ImageFilterType(val label: String) {
        ORIGINAL("Original"),
        BRIGHT("Bright"),
        CONTRAST("Contrast"),
        WARM("Warm"),
        COOL("Cool"),
        GRAYSCALE("B&W")
    }

    fun applyFilter(source: Bitmap, filter: ImageFilterType): Bitmap {
        if (filter == ImageFilterType.ORIGINAL) return source

        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(output)
        val paint = android.graphics.Paint()

        val colorMatrix = android.graphics.ColorMatrix()
        when (filter) {
            ImageFilterType.ORIGINAL -> return source
            ImageFilterType.BRIGHT -> {
                // Increase brightness by +35
                colorMatrix.set(floatArrayOf(
                    1f, 0f, 0f, 0f, 35f,
                    0f, 1f, 0f, 0f, 35f,
                    0f, 0f, 1f, 0f, 35f,
                    0f, 0f, 0f, 1f, 0f
                ))
            }
            ImageFilterType.CONTRAST -> {
                // Boost contrast ~1.35x
                val scale = 1.35f
                val translate = (-0.5f * scale + 0.5f) * 255f
                colorMatrix.set(floatArrayOf(
                    scale, 0f, 0f, 0f, translate,
                    0f, scale, 0f, 0f, translate,
                    0f, 0f, scale, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                ))
            }
            ImageFilterType.WARM -> {
                colorMatrix.set(floatArrayOf(
                    1.15f, 0f, 0f, 0f, 20f,
                    0f, 1.05f, 0f, 0f, 10f,
                    0f, 0f, 0.85f, 0f, -10f,
                    0f, 0f, 0f, 1f, 0f
                ))
            }
            ImageFilterType.COOL -> {
                colorMatrix.set(floatArrayOf(
                    0.88f, 0f, 0f, 0f, -10f,
                    0f, 1.0f, 0f, 0f, 5f,
                    0f, 0f, 1.2f, 0f, 25f,
                    0f, 0f, 0f, 1f, 0f
                ))
            }
            ImageFilterType.GRAYSCALE -> {
                colorMatrix.setSaturation(0f)
            }
        }

        paint.colorFilter = android.graphics.ColorMatrixColorFilter(colorMatrix)
        canvas.drawBitmap(source, 0f, 0f, paint)
        return output
    }

    fun bitmapToCacheUri(context: Context, bitmap: Bitmap, fileName: String = "photo_share.jpg"): Uri? {
        return try {
            val cachePath = java.io.File(context.cacheDir, "images")
            cachePath.mkdirs()
            val file = java.io.File(cachePath, fileName)
            java.io.FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun base64ToCacheUri(context: Context, base64Str: String, fileName: String = "photo_share.jpg"): Uri? {
        val bmp = base64ToBitmap(base64Str) ?: return null
        return bitmapToCacheUri(context, bmp, fileName)
    }
}

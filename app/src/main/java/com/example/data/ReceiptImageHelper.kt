package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object ReceiptImageHelper {
    private const val DEFAULT_MAX_DIMENSION = 720
    private const val MAX_BYTES_TARGET = 90_000

    fun bitmapToReceiptDataUri(
        bitmap: Bitmap,
        maxDimension: Int = DEFAULT_MAX_DIMENSION,
        initialQuality: Int = 74
    ): String {
        val scaled = scaleBitmapDown(bitmap, maxDimension)
        var quality = initialQuality.coerceIn(35, 92)
        var jpegBytes: ByteArray
        do {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            jpegBytes = out.toByteArray()
            quality -= 12
        } while (jpegBytes.size > MAX_BYTES_TARGET && quality >= 38)

        if (scaled !== bitmap) {
            scaled.recycle()
        }
        val base64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
        return "data:image/jpeg;base64,$base64"
    }

    fun uriToReceiptDataUri(
        context: Context,
        uri: Uri,
        maxDimension: Int = DEFAULT_MAX_DIMENSION
    ): String? {
        return runCatching {
            val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    val maxSide = max(info.size.width, info.size.height)
                    if (maxSide > maxDimension) {
                        val sample = (maxSide.toFloat() / maxDimension.toFloat()).roundToInt().coerceAtLeast(1)
                        decoder.setTargetSampleSize(sample)
                    }
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            } else {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            } ?: return@runCatching null

            val dataUri = bitmapToReceiptDataUri(bitmap, maxDimension = maxDimension)
            bitmap.recycle()
            dataUri
        }.getOrNull()
    }

    fun decodeReceiptImageBitmap(dataUri: String?): Bitmap? {
        val raw = dataUri?.trim()?.takeIf { it.isNotBlank() } ?: return null
        return runCatching {
            val base64Part = raw.substringAfter("base64,", raw)
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    private fun scaleBitmapDown(source: Bitmap, maxDimension: Int): Bitmap {
        val width = source.width
        val height = source.height
        if (width <= maxDimension && height <= maxDimension) return source
        val ratio = maxDimension.toFloat() / max(width, height).toFloat()
        val targetW = (width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }
}

package com.telefam.tele.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import com.telefam.tele.app.core.TelefamNativeCore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import kotlin.math.roundToInt

data class TelefamProcessedUploadImage(
    val jpegBytes: ByteArray,
    val sha256Hex: String,
    val width: Int,
    val height: Int
)

object TelefamImageProcessor {
    private const val MAX_DECODE_EDGE = 2048
    private const val AVATAR_TARGET_SIZE = 720
    private const val BG_TARGET_WIDTH = 1440
    private const val BG_TARGET_HEIGHT = 810
    private const val MAX_AVATAR_BYTES = 380_000
    private const val MAX_BG_BYTES = 780_000

    suspend fun loadPreviewBitmap(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth < 16 || bounds.outHeight < 16 || bounds.outWidth > 12_000 || bounds.outHeight > 12_000) {
                return@withContext null
            }

            var sampleSize = 1
            while (bounds.outWidth / sampleSize > MAX_DECODE_EDGE || bounds.outHeight / sampleSize > MAX_DECODE_EDGE) {
                sampleSize *= 2
            }

            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            } ?: return@withContext null

            val rotation = readExifRotationDegrees(context, uri)
            if (rotation == 0f) {
                rawBitmap
            } else {
                val matrix = Matrix().apply { postRotate(rotation) }
                Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true).also {
                    if (it !== rawBitmap) rawBitmap.recycle()
                }
            }
        }.getOrNull()
    }

    /**
     * Crops, draws into a fresh metadata-free RGB bitmap, and compresses under server byte limits.
     * offsetXPct/offsetYPct are normalized pan fractions relative to crop viewport size.
     */
    suspend fun cropAndCompress(
        source: Bitmap,
        isAvatar: Boolean,
        zoom: Float,
        panFractionX: Float,
        panFractionY: Float
    ): TelefamProcessedUploadImage? = withContext(Dispatchers.Default) {
        runCatching {
            val dstW = if (isAvatar) AVATAR_TARGET_SIZE else BG_TARGET_WIDTH
            val dstH = if (isAvatar) AVATAR_TARGET_SIZE else BG_TARGET_HEIGHT
            val maxBytes = if (isAvatar) MAX_AVATAR_BYTES else MAX_BG_BYTES

            val outBitmap = Bitmap.createBitmap(dstW, dstH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(outBitmap)
            canvas.drawColor(android.graphics.Color.WHITE)

            val srcW = source.width.toFloat()
            val srcH = source.height.toFloat()
            val baseScale = maxOf(dstW / srcW, dstH / srcH)
            val totalScale = baseScale * zoom.coerceIn(1f, 4f)

            val scaledW = srcW * totalScale
            val scaledH = srcH * totalScale
            val maxOffsetX = ((scaledW - dstW) / 2f).coerceAtLeast(0f)
            val maxOffsetY = ((scaledH - dstH) / 2f).coerceAtLeast(0f)

            val tx = (dstW - scaledW) / 2f + (panFractionX.coerceIn(-1f, 1f) * maxOffsetX)
            val ty = (dstH - scaledH) / 2f + (panFractionY.coerceIn(-1f, 1f) * maxOffsetY)

            val matrix = Matrix().apply {
                postScale(totalScale, totalScale)
                postTranslate(tx, ty)
            }
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(source, matrix, paint)

            val compressed = compressWithinLimit(outBitmap, maxBytes)
            outBitmap.recycle()
            if (compressed == null) return@withContext null

            val digest = MessageDigest.getInstance("SHA-256").digest(compressed)
            val shaHex = digest.joinToString("") { "%02x".format(it) }
            TelefamProcessedUploadImage(
                jpegBytes = compressed,
                sha256Hex = shaHex,
                width = dstW,
                height = dstH
            )
        }.getOrNull()
    }

    fun compressBitmapDirectly(source: Bitmap, isAvatar: Boolean): TelefamProcessedUploadImage? {
        return runCatching {
            val dstW = if (isAvatar) AVATAR_TARGET_SIZE else BG_TARGET_WIDTH
            val dstH = if (isAvatar) AVATAR_TARGET_SIZE else BG_TARGET_HEIGHT
            val scale = minOf(dstW.toFloat() / source.width, dstH.toFloat() / source.height).coerceAtMost(1f)
            val targetW = (source.width * scale).roundToInt().coerceAtLeast(64)
            val targetH = (source.height * scale).roundToInt().coerceAtLeast(64)
            val scaled = if (targetW != source.width || targetH != source.height) {
                Bitmap.createScaledBitmap(source, targetW, targetH, true)
            } else {
                source
            }
            val bytes = compressWithinLimit(scaled, if (isAvatar) MAX_AVATAR_BYTES else MAX_BG_BYTES)
            if (scaled !== source) scaled.recycle()
            bytes ?: return null
            val sha = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
            TelefamProcessedUploadImage(bytes, sha, targetW, targetH)
        }.getOrNull()
    }

    fun encodeBase64(bytes: ByteArray): String = TelefamNativeCore.encodeBase64(bytes)

    fun decodeBase64(encoded: String): ByteArray? = TelefamNativeCore.decodeBase64(encoded)

    private fun compressWithinLimit(bitmap: Bitmap, maxBytes: Int): ByteArray? {
        var quality = 88
        while (quality >= 38) {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            val bytes = out.toByteArray()
            if (bytes.size <= maxBytes) return bytes
            quality -= 10
        }
        return null
    }

    private fun readExifRotationDegrees(context: Context, uri: Uri): Float {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return 0f
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)
    }
}

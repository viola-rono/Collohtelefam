package com.telefam.tele.backend

import java.awt.Color
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.security.SecureRandom
import java.util.Base64
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam

data class TelefamSanitizedMediaResult(
    val mediaId: String,
    val mediaType: String,
    val slotIndex: Int,
    val byteSize: Int,
    val width: Int,
    val height: Int,
    val sha256Fingerprint: String,
    val sanitizedBytes: ByteArray
)

sealed class MediaValidationOutcome {
    data class Valid(val result: TelefamSanitizedMediaResult) : MediaValidationOutcome()
    data class Rejected(val reason: String) : MediaValidationOutcome()
}

class TelefamMediaSanitizer(
    private val storageDir: Path? = resolveDefaultMediaDir(),
    private val persistentStorage: TelefamMediaPersistence? = null
) {
    private val secureRandom = SecureRandom()
    private val inMemoryObjects = ConcurrentHashMap<String, StoredMediaObject>()

    data class StoredMediaObject(
        val mediaId: String,
        val userId: String,
        val mediaType: String,
        val slotIndex: Int,
        val sha256: String,
        val width: Int,
        val height: Int,
        val bytes: ByteArray
    )

    companion object {
        const val MAX_RAW_UPLOAD_BYTES = 2_200_000
        const val MAX_B64_LENGTH = 3_000_000
        const val MAX_FINAL_AVATAR_BYTES = 512_000
        const val MAX_FINAL_BACKGROUND_BYTES = 1_000_000
        const val MAX_INPUT_DIMENSION = 4096
        const val MAX_INPUT_PIXELS = 16_000_000L
        const val AVATAR_MAX_EDGE = 720
        const val BACKGROUND_MAX_EDGE = 1440

        private val allowedExtensions = setOf("jpg", "jpeg", "png", "webp")
        private val safeMediaIdRegex = Regex("^(av|bg)_[0-9a-f-]{36}_[0-9a-f]{12}\\.jpg$")

        private fun resolveDefaultMediaDir(): Path? {
            val envDir = System.getenv("TELEFAM_MEDIA_SANDBOX_DIR")?.trim()
            if (envDir.isNullOrEmpty()) return null
            return Paths.get(envDir).normalize().toAbsolutePath().also {
                Files.createDirectories(it)
            }
        }
    }

    fun sanitizeAndStore(
        userId: String,
        mediaTypeRaw: String,
        slotIndex: Int,
        fileExtensionRaw: String,
        rawBytesB64: String
    ): MediaValidationOutcome {
        val mediaType = mediaTypeRaw.trim().uppercase(Locale.US)
        if (mediaType != "AVATAR" && mediaType != "BACKGROUND") {
            return MediaValidationOutcome.Rejected("INVALID_MEDIA_TYPE")
        }
        if (mediaType == "BACKGROUND" && (slotIndex < 0 || slotIndex >= 5)) {
            return MediaValidationOutcome.Rejected("INVALID_SLOT_INDEX")
        }
        val cleanSlot = if (mediaType == "AVATAR") 0 else slotIndex

        val cleanExt = fileExtensionRaw.trim().lowercase(Locale.US).removePrefix(".")
        if (cleanExt !in allowedExtensions) {
            return MediaValidationOutcome.Rejected("INVALID_EXTENSION")
        }

        if (rawBytesB64.isBlank() || rawBytesB64.length > MAX_B64_LENGTH) {
            return MediaValidationOutcome.Rejected("PAYLOAD_SIZE_EXCEEDED")
        }

        val rawBytes = runCatching { Base64.getDecoder().decode(rawBytesB64.trim()) }.getOrNull()
            ?: return MediaValidationOutcome.Rejected("INVALID_BASE64")

        if (rawBytes.size < 32 || rawBytes.size > MAX_RAW_UPLOAD_BYTES) {
            return MediaValidationOutcome.Rejected("BYTE_SIZE_OUT_OF_RANGE")
        }

        val detectedFormat = detectMagicFormat(rawBytes)
            ?: return MediaValidationOutcome.Rejected("UNSUPPORTED_MAGIC_HEADER")

        if (!extensionMatchesMagic(cleanExt, detectedFormat)) {
            return MediaValidationOutcome.Rejected("EXTENSION_MAGIC_MISMATCH")
        }

        val decoded = decodeSandboxedImage(rawBytes)
            ?: return MediaValidationOutcome.Rejected("CORRUPT_OR_OVERSIZED_IMAGE")

        val maxEdge = if (mediaType == "AVATAR") AVATAR_MAX_EDGE else BACKGROUND_MAX_EDGE
        val maxOutputBytes = if (mediaType == "AVATAR") MAX_FINAL_AVATAR_BYTES else MAX_FINAL_BACKGROUND_BYTES

        // Re-render onto a fresh RGB buffer without alpha or metadata chunks (EXIF/XMP/GPS/ICC stripped)
        val cleanImage = reRenderWithoutMetadata(decoded, maxEdge)
        val finalJpegBytes = encodeJpegWithinLimit(cleanImage, maxOutputBytes)
            ?: return MediaValidationOutcome.Rejected("REENCODE_SIZE_EXCEEDED")

        val sha256 = sha256Hex(finalJpegBytes)
        val prefix = if (mediaType == "AVATAR") "av" else "bg"
        val randHex = ByteArray(6).also { secureRandom.nextBytes(it) }.joinToString("") { "%02x".format(it) }
        val randomMediaId = "${prefix}_${UUID.randomUUID()}_${randHex}.jpg"
        if (!safeMediaIdRegex.matches(randomMediaId)) {
            return MediaValidationOutcome.Rejected("MEDIA_ID_GENERATION_FAILED")
        }

        if (storageDir != null) {
            val targetPath = storageDir.resolve(randomMediaId).normalize()
            if (!targetPath.startsWith(storageDir)) {
                return MediaValidationOutcome.Rejected("PATH_TRAVERSAL_BLOCKED")
            }
            Files.write(targetPath, finalJpegBytes)
        }

        inMemoryObjects[randomMediaId] = StoredMediaObject(
            mediaId = randomMediaId,
            userId = userId,
            mediaType = mediaType,
            slotIndex = cleanSlot,
            sha256 = sha256,
            width = cleanImage.width,
            height = cleanImage.height,
            bytes = finalJpegBytes
        )
        persistentStorage?.saveMedia(inMemoryObjects.getValue(randomMediaId))

        return MediaValidationOutcome.Valid(
            TelefamSanitizedMediaResult(
                mediaId = randomMediaId,
                mediaType = mediaType,
                slotIndex = cleanSlot,
                byteSize = finalJpegBytes.size,
                width = cleanImage.width,
                height = cleanImage.height,
                sha256Fingerprint = sha256,
                sanitizedBytes = finalJpegBytes
            )
        )
    }

    fun readSanitizedMedia(mediaId: String): StoredMediaObject? {
        if (!safeMediaIdRegex.matches(mediaId)) return null
        inMemoryObjects[mediaId]?.let { return it }
        if (storageDir != null) {
            val candidate = storageDir.resolve(mediaId).normalize()
            if (candidate.startsWith(storageDir) && Files.isRegularFile(candidate)) {
                val bytes = runCatching { Files.readAllBytes(candidate) }.getOrNull() ?: return null
                return StoredMediaObject(
                    mediaId = mediaId,
                    userId = "",
                    mediaType = if (mediaId.startsWith("av_")) "AVATAR" else "BACKGROUND",
                    slotIndex = 0,
                    sha256 = sha256Hex(bytes),
                    width = 0,
                    height = 0,
                    bytes = bytes
                )
            }
        }
        return null
    }

    fun restoreMedia(objects: Iterable<StoredMediaObject>) {
        objects.forEach { obj ->
            if (safeMediaIdRegex.matches(obj.mediaId)) inMemoryObjects[obj.mediaId] = obj
        }
    }

    private fun detectMagicFormat(bytes: ByteArray): String? {
        if (bytes.size >= 3 &&
            (bytes[0].toInt() and 0xFF) == 0xFF &&
            (bytes[1].toInt() and 0xFF) == 0xD8 &&
            (bytes[2].toInt() and 0xFF) == 0xFF
        ) {
            return "JPEG"
        }
        if (bytes.size >= 8 &&
            (bytes[0].toInt() and 0xFF) == 0x89 &&
            bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() &&
            bytes[3] == 0x47.toByte() &&
            bytes[4] == 0x0D.toByte() &&
            bytes[5] == 0x0A.toByte() &&
            bytes[6] == 0x1A.toByte() &&
            bytes[7] == 0x0A.toByte()
        ) {
            return "PNG"
        }
        if (bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() &&
            bytes[9] == 'E'.code.toByte() &&
            bytes[10] == 'B'.code.toByte() &&
            bytes[11] == 'P'.code.toByte()
        ) {
            return "WEBP"
        }
        return null
    }

    private fun extensionMatchesMagic(ext: String, format: String): Boolean = when (format) {
        "JPEG" -> ext == "jpg" || ext == "jpeg"
        "PNG" -> ext == "png"
        "WEBP" -> ext == "webp"
        else -> false
    }

    private fun decodeSandboxedImage(rawBytes: ByteArray): BufferedImage? {
        return runCatching {
            ImageIO.createImageInputStream(ByteArrayInputStream(rawBytes)).use { stream ->
                if (stream == null) return@use null
                val readers = ImageIO.getImageReaders(stream)
                if (!readers.hasNext()) return@use null
                val reader = readers.next()
                try {
                    reader.setInput(stream, true, true)
                    val w = reader.getWidth(0)
                    val h = reader.getHeight(0)
                    if (w < 16 || h < 16 || w > MAX_INPUT_DIMENSION || h > MAX_INPUT_DIMENSION) {
                        return@use null
                    }
                    if (w.toLong() * h.toLong() > MAX_INPUT_PIXELS) {
                        return@use null
                    }
                    reader.read(0)
                } finally {
                    reader.dispose()
                }
            }
        }.getOrNull()
    }

    private fun reRenderWithoutMetadata(source: BufferedImage, maxEdge: Int): BufferedImage {
        val srcW = source.width
        val srcH = source.height
        val scale = if (maxOf(srcW, srcH) > maxEdge) {
            maxEdge.toDouble() / maxOf(srcW, srcH).toDouble()
        } else {
            1.0
        }
        val dstW = (srcW * scale).toInt().coerceAtLeast(16)
        val dstH = (srcH * scale).toInt().coerceAtLeast(16)
        val clean = BufferedImage(dstW, dstH, BufferedImage.TYPE_INT_RGB)
        val g = clean.createGraphics()
        try {
            g.color = Color.WHITE
            g.fillRect(0, 0, dstW, dstH)
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g.drawImage(source, 0, 0, dstW, dstH, null)
        } finally {
            g.dispose()
        }
        return clean
    }

    private fun encodeJpegWithinLimit(image: BufferedImage, maxBytes: Int): ByteArray? {
        var quality = 0.86f
        while (quality >= 0.40f) {
            val out = ByteArrayOutputStream()
            val writers = ImageIO.getImageWritersByFormatName("jpeg")
            if (!writers.hasNext()) return null
            val writer = writers.next()
            try {
                ImageIO.createImageOutputStream(out).use { ios ->
                    writer.output = ios
                    val param = writer.defaultWriteParam
                    if (param.canWriteCompressed()) {
                        param.compressionMode = ImageWriteParam.MODE_EXPLICIT
                        param.compressionQuality = quality
                    }
                    writer.write(null, IIOImage(image, null, null), param)
                }
            } finally {
                writer.dispose()
            }
            val bytes = out.toByteArray()
            if (bytes.size <= maxBytes) return bytes
            quality -= 0.12f
        }
        return null
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}

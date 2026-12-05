package com.telefam.tele.app.data

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.telefam.tele.app.core.TelefamNativeCore
import com.telefam.tele.app.data.local.TelefamCachedStickerEntity
import com.telefam.tele.app.data.local.TelefamEncryptedMediaCache
import com.telefam.tele.app.data.local.TelefamProfileDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.URLEncoder

@JsonClass(generateAdapter = true)
internal data class KlipdropAtlasItemDto(
    val id: String = "",
    val title: String = "",
    val type: String = "",
    val preview: String = "",
    val download: String = "",
    val ext: String = "",
    val width: Int = 512,
    val height: Int = 512
)

@JsonClass(generateAdapter = true)
internal data class KlipdropAtlasSearchResponseDto(
    val type: String = "",
    val page: Int = 1,
    val has_next: Boolean = false,
    val items: List<KlipdropAtlasItemDto> = emptyList()
)

class TelefamStickerRepository(
    private val profileDao: TelefamProfileDao,
    private val mediaCache: TelefamEncryptedMediaCache,
    private val authApi: TelefamAuthApi,
    private val assetDownloader: suspend (String) -> ByteArray?,
    private val isNetworkAvailable: () -> Boolean,
    private val directAtlasFetcher: (suspend (String) -> String?)? = null
) {
    private val atlasAdapter = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
        .adapter(KlipdropAtlasSearchResponseDto::class.java)
    suspend fun prefetchDefaultStickersSilently(
        session: TelefamAuthSessionResponseDto,
        deviceFpHash: String
    ) = withContext(Dispatchers.IO) {
        val categories = listOf("STICKER", "GIF", "CLIP", "EMOJI")
        val existingStickers = profileDao.getStickersOnce("")
        if (existingStickers.isEmpty()) {
            cacheEntitiesFromDtos(fallbackBuiltinStickers())
        }
        if (!isNetworkAvailable()) return@withContext

        for (cat in categories) {
            val catalogResp = fetchBackendOrDirectAtlas(
                session = session,
                deviceFpHash = deviceFpHash,
                category = cat,
                query = "",
                cursor = null,
                limit = 24
            )
            if (catalogResp != null && catalogResp.items.isNotEmpty()) {
                cacheEntitiesFromDtos(catalogResp.items)
                downloadBatchConcurrently(catalogResp.items.take(24))
            }
        }
    }

    suspend fun loadCatalogPage(
        session: TelefamAuthSessionResponseDto?,
        deviceFpHash: String,
        category: String,
        query: String,
        cursor: String?,
        limit: Int = 24
    ): TelefamStickerCatalogResponseDto = withContext(Dispatchers.IO) {
        val cleanCategory = category.trim().uppercase()
        if (isNetworkAvailable()) {
            val remote = fetchBackendOrDirectAtlas(
                session = session,
                deviceFpHash = deviceFpHash,
                category = cleanCategory,
                query = query.trim(),
                cursor = cursor,
                limit = limit
            )
            if (remote != null && (remote.items.isNotEmpty() || query.isNotBlank())) {
                if (query.isBlank() && cursor == null && remote.items.isNotEmpty()) {
                    cacheEntitiesFromDtos(remote.items)
                }
                return@withContext remote
            }
        }

        // Offline / fallback path backed by encrypted Room metadata & fallback atlas catalog
        val cachedRows = profileDao.getStickersOnce(cleanCategory)
        val dtos = if (cachedRows.isNotEmpty()) {
            cachedRows.map { row ->
                TelefamStickerItemDto(
                    stickerId = row.stickerId,
                    category = row.category,
                    title = row.title,
                    mood = row.mood,
                    emoji = row.emoji,
                    mediaUrl = row.mediaUrl,
                    previewUrl = row.previewUrl,
                    animated = true,
                    transparentBg = true,
                    cacheDigest = row.cacheKey.removePrefix("stk_")
                )
            }
        } else {
            fallbackBuiltinStickers().filter { it.category == cleanCategory }
        }

        val cleanQuery = query.trim().lowercase()
        val filtered = if (cleanQuery.isEmpty()) {
            dtos
        } else {
            dtos.filter {
                it.title.lowercase().contains(cleanQuery) ||
                    it.mood.lowercase().contains(cleanQuery) ||
                    it.emoji.contains(cleanQuery)
            }
        }
        val offset = cursor?.toIntOrNull()?.coerceAtLeast(0) ?: 0
        val page = filtered.drop(offset).take(limit)
        val hasMore = offset + page.size < filtered.size
        TelefamStickerCatalogResponseDto(
            items = page,
            nextCursor = if (hasMore) (offset + page.size).toString() else null,
            hasMore = hasMore,
            totalCount = filtered.size
        )
    }

    suspend fun loadOrFetchStickerBytes(item: TelefamStickerItemDto): ByteArray? = withContext(Dispatchers.IO) {
        val key = cacheKeyFor(item)
        mediaCache.readDecrypted(key)?.let { return@withContext it }
        if (!isNetworkAvailable()) return@withContext null
        val bytes = assetDownloader(item.mediaUrl)
            ?: item.previewUrl.takeIf { it.isNotBlank() && it != item.mediaUrl }?.let { assetDownloader(it) }
            ?: return@withContext null
        mediaCache.writeEncrypted(key, bytes)
        bytes
    }

    suspend fun loadOrFetchStickerByIdAndUrl(stickerId: String, mediaUrl: String): ByteArray? = withContext(Dispatchers.IO) {
        val key = cacheKeyForIdAndUrl(stickerId, mediaUrl)
        mediaCache.readDecrypted(key)?.let { return@withContext it }
        if (!isNetworkAvailable() || mediaUrl.isBlank()) return@withContext null
        val bytes = assetDownloader(mediaUrl) ?: return@withContext null
        mediaCache.writeEncrypted(key, bytes)
        bytes
    }

    suspend fun loadCachedBytesForItems(items: List<TelefamStickerItemDto>): Map<String, ByteArray> = withContext(Dispatchers.IO) {
        val out = mutableMapOf<String, ByteArray>()
        for (item in items) {
            val key = cacheKeyFor(item)
            val bytes = mediaCache.readDecrypted(key)
            if (bytes != null) {
                out[item.stickerId] = bytes
            }
        }
        out
    }

    suspend fun loadCachedBytesIfPresent(stickerId: String, mediaUrl: String): ByteArray? = withContext(Dispatchers.IO) {
        val key = cacheKeyForIdAndUrl(stickerId, mediaUrl)
        mediaCache.readDecrypted(key)
    }

    private suspend fun downloadBatchConcurrently(items: List<TelefamStickerItemDto>) = coroutineScope {
        val gate = Semaphore(6)
        items.map { item ->
            async {
                gate.withPermit {
                    val key = cacheKeyFor(item)
                    if (!mediaCache.exists(key)) {
                        val bytes = assetDownloader(item.mediaUrl)
                            ?: item.previewUrl.takeIf { it.isNotBlank() && it != item.mediaUrl }?.let { assetDownloader(it) }
                        if (bytes != null) {
                            mediaCache.writeEncrypted(key, bytes)
                        }
                    }
                }
            }
        }.awaitAll()
    }

    private suspend fun fetchBackendOrDirectAtlas(
        session: TelefamAuthSessionResponseDto?,
        deviceFpHash: String,
        category: String,
        query: String,
        cursor: String?,
        limit: Int
    ): TelefamStickerCatalogResponseDto? {
        if (session != null) {
            val backendRes = authApi.queryStickerCatalog(
                TelefamStickerCatalogRequestDto(
                    sessionToken = session.sessionToken,
                    deviceFingerprintHash = deviceFpHash,
                    category = category,
                    query = query,
                    cursor = cursor,
                    limit = limit
                )
            )
            if (backendRes is TelefamResult.Success &&
                (backendRes.data.items.isNotEmpty() || query.isNotBlank())
            ) {
                return backendRes.data
            }
        }
        val fetcher = directAtlasFetcher ?: return null
        return fetchDirectAtlasCatalog(
            fetcher = fetcher,
            category = category,
            query = query,
            cursor = cursor,
            limit = limit
        )
    }

    private suspend fun fetchDirectAtlasCatalog(
        fetcher: suspend (String) -> String?,
        category: String,
        query: String,
        cursor: String?,
        limit: Int
    ): TelefamStickerCatalogResponseDto? {
        val apiType = when (category.uppercase()) {
            "GIF" -> "gifs"
            "CLIP" -> "clips"
            "EMOJI" -> "emojis"
            else -> "stickers"
        }
        val page = cursor?.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val perPage = limit.coerceIn(1, 50)
        val url = buildString {
            append(ATLAS_BASE)
            append("/api/public/search?type=").append(apiType)
            if (query.isNotBlank()) {
                append("&q=").append(URLEncoder.encode(query, "UTF-8"))
            }
            append("&page=").append(page)
            append("&per_page=").append(perPage)
        }
        val raw = fetcher(url) ?: return null
        return runCatching {
            val root = atlasAdapter.fromJson(raw) ?: return null
            val hasNext = root.has_next
            val respPage = root.page.coerceAtLeast(1)
            val out = mutableListOf<TelefamStickerItemDto>()
            root.items.forEachIndexed { i, obj ->
                val id = obj.id.ifBlank { "atlas_${respPage}_$i" }
                val title = obj.title.ifBlank { "Mood Sticker" }
                val rawType = obj.type.lowercase()
                val mappedCat = when (rawType) {
                    "gifs", "gif" -> "GIF"
                    "clips", "clip" -> "CLIP"
                    "emojis", "emoji" -> "EMOJI"
                    else -> if (category == "ALL") "STICKER" else category
                }
                val preview = obj.preview.trim()
                val download = obj.download.trim()
                val ext = obj.ext.lowercase()
                val resolvedMedia = when {
                    mappedCat == "CLIP" && preview.isNotBlank() -> preview
                    ext == "mp4" && preview.isNotBlank() -> preview
                    download.isNotBlank() && !download.endsWith(".mp4", ignoreCase = true) -> download
                    preview.isNotBlank() -> preview
                    else -> download
                }
                if (resolvedMedia.isBlank()) return@forEachIndexed
                val digest = TelefamNativeCore.computeStickerCacheDigest(id, resolvedMedia)
                val emoji = when (mappedCat) {
                    "GIF" -> "✨"
                    "CLIP" -> "🎬"
                    "EMOJI" -> "😊"
                    else -> "🌟"
                }
                out.add(
                    TelefamStickerItemDto(
                        stickerId = id,
                        category = mappedCat,
                        title = title.take(40),
                        mood = "mood",
                        emoji = emoji,
                        mediaUrl = resolvedMedia,
                        previewUrl = preview.ifBlank { resolvedMedia },
                        animated = true,
                        transparentBg = true,
                        width = obj.width.coerceIn(64, 2048),
                        height = obj.height.coerceIn(64, 2048),
                        packName = "Open Mood Atlas",
                        cacheDigest = digest
                    )
                )
            }
            TelefamStickerCatalogResponseDto(
                items = out,
                nextCursor = if (hasNext && out.isNotEmpty()) (respPage + 1).toString() else null,
                hasMore = hasNext && out.isNotEmpty(),
                totalCount = out.size,
                sourceUrl = ATLAS_BASE
            )
        }.getOrNull()
    }

    private suspend fun cacheEntitiesFromDtos(items: List<TelefamStickerItemDto>) {
        if (items.isEmpty()) return
        val now = System.currentTimeMillis()
        val entities = items.mapIndexed { idx, dto ->
            TelefamCachedStickerEntity(
                stickerId = dto.stickerId,
                category = dto.category,
                title = dto.title,
                mood = dto.mood,
                emoji = dto.emoji,
                mediaUrl = dto.mediaUrl,
                previewUrl = dto.previewUrl,
                cacheKey = cacheKeyFor(dto),
                sortOrder = idx,
                updatedAtMs = now
            )
        }
        profileDao.upsertStickers(entities)
    }

    private fun cacheKeyFor(item: TelefamStickerItemDto): String {
        val digest = item.cacheDigest.takeIf { it.length >= 16 }
            ?: TelefamNativeCore.computeStickerCacheDigest(item.stickerId, item.mediaUrl)
        return "stk_${digest.take(64)}"
    }

    private fun cacheKeyForIdAndUrl(stickerId: String, mediaUrl: String): String {
        val digest = TelefamNativeCore.computeStickerCacheDigest(stickerId, mediaUrl)
        return "stk_${digest.take(64)}"
    }

    companion object {
        private const val ATLAS_BASE = "https://open-mood-sticker-atlas.lovable.app"

        fun fallbackBuiltinStickers(): List<TelefamStickerItemDto> = listOf(
            TelefamStickerItemDto("stk_fox_wave", "STICKER", "Hello Wave", "happy", "🦊", "$ATLAS_BASE/assets/stickers/fox_wave.webp", "", true, true),
            TelefamStickerItemDto("stk_heart_spark", "STICKER", "Warm Heart", "love", "💖", "$ATLAS_BASE/assets/stickers/heart_spark.webp", "", true, true),
            TelefamStickerItemDto("stk_star_cheer", "STICKER", "Star Cheer", "excited", "🌟", "$ATLAS_BASE/assets/stickers/star_cheer.webp", "", true, true),
            TelefamStickerItemDto("stk_cat_cozy", "STICKER", "Cozy Sip", "chill", "☕", "$ATLAS_BASE/assets/stickers/cat_cozy.webp", "", true, true),
            TelefamStickerItemDto("stk_moon_sleepy", "STICKER", "Night Owl", "calm", "🌙", "$ATLAS_BASE/assets/stickers/moon_sleepy.webp", "", true, true),
            TelefamStickerItemDto("stk_party_pop", "STICKER", "Celebrate", "celebration", "🎉", "$ATLAS_BASE/assets/stickers/party_pop.webp", "", true, true),
            TelefamStickerItemDto("stk_laugh_tears", "STICKER", "Big Laugh", "funny", "😂", "$ATLAS_BASE/assets/stickers/laugh_tears.webp", "", true, true),
            TelefamStickerItemDto("stk_thumbs_cool", "STICKER", "All Good", "cool", "😎", "$ATLAS_BASE/assets/stickers/thumbs_cool.webp", "", true, true),

            TelefamStickerItemDto("gif_confetti_burst", "GIF", "Confetti", "excited", "🎊", "$ATLAS_BASE/assets/gifs/confetti.gif", "", true, true),
            TelefamStickerItemDto("gif_applause_wave", "GIF", "Applause", "cheer", "👏", "$ATLAS_BASE/assets/gifs/applause.gif", "", true, true),
            TelefamStickerItemDto("gif_sparkle_nod", "GIF", "Sparkle Yes", "happy", "✨", "$ATLAS_BASE/assets/gifs/sparkle_yes.gif", "", true, true),
            TelefamStickerItemDto("gif_fire_hype", "GIF", "On Fire", "hype", "🔥", "$ATLAS_BASE/assets/gifs/fire_hype.gif", "", true, true),
            TelefamStickerItemDto("gif_hug_warm", "GIF", "Big Hug", "love", "🤗", "$ATLAS_BASE/assets/gifs/big_hug.gif", "", true, true),
            TelefamStickerItemDto("gif_thinking_cloud", "GIF", "Hmm...", "curious", "🤔", "$ATLAS_BASE/assets/gifs/thinking.gif", "", true, true),

            TelefamStickerItemDto("clip_morning_sun", "CLIP", "Morning Glow", "fresh", "🌅", "$ATLAS_BASE/assets/clips/morning_glow.webp", "", true, true),
            TelefamStickerItemDto("clip_rain_window", "CLIP", "Soft Rain", "calm", "🌧️", "$ATLAS_BASE/assets/clips/soft_rain.webp", "", true, true),
            TelefamStickerItemDto("clip_neon_pulse", "CLIP", "Neon Pulse", "energetic", "⚡", "$ATLAS_BASE/assets/clips/neon_pulse.webp", "", true, true),
            TelefamStickerItemDto("clip_ocean_drift", "CLIP", "Ocean Breeze", "chill", "🌊", "$ATLAS_BASE/assets/clips/ocean_breeze.webp", "", true, true),
            TelefamStickerItemDto("clip_rocket_launch", "CLIP", "Liftoff", "excited", "🚀", "$ATLAS_BASE/assets/clips/liftoff.webp", "", true, true),
            TelefamStickerItemDto("clip_galaxy_spin", "CLIP", "Starlight", "dreamy", "🪐", "$ATLAS_BASE/assets/clips/starlight.webp", "", true, true),

            TelefamStickerItemDto("emj_smile_hearts", "EMOJI", "Adore", "love", "🥰", "$ATLAS_BASE/assets/emojis/adore.webp", "", true, true),
            TelefamStickerItemDto("emj_rocket", "EMOJI", "Rocket", "hype", "🚀", "$ATLAS_BASE/assets/emojis/rocket.webp", "", true, true),
            TelefamStickerItemDto("emj_sparkles", "EMOJI", "Sparkles", "happy", "✨", "$ATLAS_BASE/assets/emojis/sparkles.webp", "", true, true),
            TelefamStickerItemDto("emj_laugh", "EMOJI", "Joy", "funny", "😄", "$ATLAS_BASE/assets/emojis/joy.webp", "", true, true),
            TelefamStickerItemDto("emj_hundred", "EMOJI", "Perfect", "agree", "💯", "$ATLAS_BASE/assets/emojis/hundred.webp", "", true, true),
            TelefamStickerItemDto("emj_wave", "EMOJI", "Wave", "greeting", "👋", "$ATLAS_BASE/assets/emojis/wave.webp", "", true, true),
            TelefamStickerItemDto("emj_pray", "EMOJI", "Grateful", "kind", "🙏", "$ATLAS_BASE/assets/emojis/grateful.webp", "", true, true),
            TelefamStickerItemDto("emj_music", "EMOJI", "Vibe", "music", "🎵", "$ATLAS_BASE/assets/emojis/vibe.webp", "", true, true)
        )
    }
}

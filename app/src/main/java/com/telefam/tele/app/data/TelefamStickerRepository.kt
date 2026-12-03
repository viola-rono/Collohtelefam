package com.telefam.tele.app.data

import com.telefam.tele.app.core.TelefamNativeCore
import com.telefam.tele.app.data.local.TelefamCachedStickerEntity
import com.telefam.tele.app.data.local.TelefamEncryptedMediaCache
import com.telefam.tele.app.data.local.TelefamProfileDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class TelefamStickerRepository(
    private val profileDao: TelefamProfileDao,
    private val mediaCache: TelefamEncryptedMediaCache,
    private val authApi: TelefamAuthApi,
    private val assetDownloader: suspend (String) -> ByteArray?,
    private val isNetworkAvailable: () -> Boolean
) {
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
            val res = authApi.queryStickerCatalog(
                TelefamStickerCatalogRequestDto(
                    sessionToken = session.sessionToken,
                    deviceFingerprintHash = deviceFpHash,
                    category = cat,
                    query = "",
                    cursor = null,
                    limit = 20
                )
            )
            if (res is TelefamResult.Success) {
                cacheEntitiesFromDtos(res.data.items)
                res.data.items.take(8).forEach { item ->
                    val key = cacheKeyFor(item)
                    if (!mediaCache.exists(key)) {
                        val bytes = assetDownloader(item.mediaUrl)
                        if (bytes != null) {
                            mediaCache.writeEncrypted(key, bytes)
                        }
                    }
                }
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
        if (session != null && isNetworkAvailable()) {
            val remote = authApi.queryStickerCatalog(
                TelefamStickerCatalogRequestDto(
                    sessionToken = session.sessionToken,
                    deviceFingerprintHash = deviceFpHash,
                    category = cleanCategory,
                    query = query.trim(),
                    cursor = cursor,
                    limit = limit
                )
            )
            if (remote is TelefamResult.Success) {
                if (query.isBlank() && cursor == null && remote.data.items.isNotEmpty()) {
                    cacheEntitiesFromDtos(remote.data.items)
                }
                return@withContext remote.data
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
        val bytes = assetDownloader(item.mediaUrl) ?: return@withContext null
        mediaCache.writeEncrypted(key, bytes)
        bytes
    }

    suspend fun loadCachedBytesIfPresent(stickerId: String, mediaUrl: String): ByteArray? = withContext(Dispatchers.IO) {
        val digest = TelefamNativeCore.computeStickerCacheDigest(stickerId, mediaUrl)
        val key = "stk_$digest"
        mediaCache.readDecrypted(key)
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

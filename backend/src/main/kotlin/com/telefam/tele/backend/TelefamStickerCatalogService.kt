package com.telefam.tele.backend

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class TelefamStickerCatalogService(
    private val atlasBaseUrl: String = System.getenv("TELEFAM_STICKER_ATLAS_URL")
        ?.trim()?.trimEnd('/')?.ifEmpty { "https://open-mood-sticker-atlas.lovable.app" }
        ?: "https://open-mood-sticker-atlas.lovable.app",
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    private val remoteFetcher: (suspend (String) -> String?)? = null
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val refreshMutex = Mutex()
    private val categoryTrendingCache = ConcurrentHashMap<String, CachedCategoryCatalog>()

    private data class CachedCategoryCatalog(
        val items: List<TelefamStickerItemDto>,
        val hasNext: Boolean,
        val fetchedAtMs: Long
    )

    private val defaultHttpClient by lazy {
        HttpClient(CIO) {
            engine {
                requestTimeout = 5_000
            }
        }
    }

    suspend fun queryCatalog(
        categoryRaw: String,
        queryRaw: String,
        cursorRaw: String?,
        limitRaw: Int
    ): TelefamStickerCatalogResponse {
        val category = TelefamProfileSanitizer.sanitizeStickerCategory(categoryRaw)
        val effectiveCategory = if (category == "ALL") "STICKER" else category
        val cleanQuery = TelefamProfileSanitizer.sanitizeSearchQuery(queryRaw)
        val limit = limitRaw.coerceIn(1, 50)
        val page = cursorRaw?.toIntOrNull()?.coerceAtLeast(1) ?: 1

        // 1. Live search/pagination against Open Mood Sticker Atlas (/api/public/search)
        val apiType = apiTypeForCategory(effectiveCategory)
        if (cleanQuery.isBlank() && page == 1) {
            val cached = categoryTrendingCache[effectiveCategory]
            if (cached != null && clockMs() - cached.fetchedAtMs < 15 * 60_000L && cached.items.isNotEmpty()) {
                val pageItems = cached.items.take(limit)
                val hasMore = cached.hasNext || cached.items.size > pageItems.size
                return TelefamStickerCatalogResponse(
                    items = pageItems,
                    nextCursor = if (hasMore) "2" else null,
                    hasMore = hasMore,
                    totalCount = cached.items.size,
                    sourceUrl = atlasBaseUrl
                )
            }
        }

        val liveResult = fetchLivePublicSearch(
            apiType = apiType,
            effectiveCategory = effectiveCategory,
            query = cleanQuery,
            page = page,
            perPage = limit
        )
        if (liveResult != null && (liveResult.items.isNotEmpty() || cleanQuery.isNotBlank())) {
            if (cleanQuery.isBlank() && page == 1 && liveResult.items.isNotEmpty()) {
                categoryTrendingCache[effectiveCategory] = CachedCategoryCatalog(
                    items = liveResult.items,
                    hasNext = liveResult.hasMore,
                    fetchedAtMs = clockMs()
                )
            }
            return liveResult
        }

        // 2. Fallback to cached or built-in offline catalog when upstream atlas is unreachable
        val source = if (category == "ALL") {
            buildDefaultCatalog()
        } else {
            val cached = categoryTrendingCache[effectiveCategory]?.items.orEmpty()
            (cached + buildDefaultCatalog().filter { it.category == effectiveCategory }).distinctBy { it.stickerId }
        }
        val queryLower = cleanQuery.lowercase(Locale.US)
        val filtered = source.filter { item ->
            val catMatch = category == "ALL" || item.category == category
            val queryMatch = queryLower.isEmpty() ||
                item.title.lowercase(Locale.US).contains(queryLower) ||
                item.mood.lowercase(Locale.US).contains(queryLower) ||
                item.packName.lowercase(Locale.US).contains(queryLower) ||
                item.emoji.contains(queryLower)
            catMatch && queryMatch
        }

        val offset = ((page - 1) * limit).coerceAtLeast(0)
        val pageItems = if (offset >= filtered.size) {
            emptyList()
        } else {
            filtered.subList(offset, minOf(offset + limit, filtered.size))
        }
        val hasMore = offset + pageItems.size < filtered.size

        return TelefamStickerCatalogResponse(
            items = pageItems,
            nextCursor = if (hasMore) (page + 1).toString() else null,
            hasMore = hasMore,
            totalCount = filtered.size,
            sourceUrl = atlasBaseUrl
        )
    }

    private suspend fun fetchLivePublicSearch(
        apiType: String,
        effectiveCategory: String,
        query: String,
        page: Int,
        perPage: Int
    ): TelefamStickerCatalogResponse? = refreshMutex.withLock {
        val url = buildString {
            append(atlasBaseUrl)
            append("/api/public/search?type=")
            append(apiType)
            if (query.isNotBlank()) {
                append("&q=")
                append(URLEncoder.encode(query, "UTF-8"))
            }
            append("&page=").append(page)
            append("&per_page=").append(perPage)
        }
        val body = fetchUrlSafe(url) ?: return@withLock null
        return@withLock parsePublicSearchResponse(body, effectiveCategory, page)
    }

    private suspend fun fetchUrlSafe(url: String): String? = runCatching {
        if (remoteFetcher != null) {
            remoteFetcher.invoke(url)
        } else {
            val response = defaultHttpClient.get(url)
            if (response.status.isSuccess()) response.bodyAsText() else null
        }
    }.getOrNull()

    private fun parsePublicSearchResponse(
        raw: String,
        fallbackCategory: String,
        requestedPage: Int
    ): TelefamStickerCatalogResponse? {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("{") && !trimmed.startsWith("[")) return null
        return runCatching {
            val element = json.parseToJsonElement(trimmed)
            val rootObj = element as? JsonObject
            val array = when (element) {
                is JsonArray -> element
                is JsonObject -> (element["items"] as? JsonArray)
                    ?: (element["stickers"] as? JsonArray)
                    ?: (element["data"] as? JsonArray)
                else -> null
            } ?: return null

            val hasNext = rootObj?.get("has_next")?.jsonPrimitive?.booleanOrNull ?: false
            val currentPage = rootObj?.get("page")?.jsonPrimitive?.intOrNull ?: requestedPage

            val out = mutableListOf<TelefamStickerItemDto>()
            array.forEachIndexed { idx, entry ->
                val obj = entry.jsonObject
                val id = obj["id"]?.jsonPrimitive?.contentOrNull
                    ?: obj["stickerId"]?.jsonPrimitive?.contentOrNull
                    ?: "atlas_${currentPage}_$idx"
                val title = obj["title"]?.jsonPrimitive?.contentOrNull
                    ?: obj["name"]?.jsonPrimitive?.contentOrNull
                    ?: "Mood Sticker"
                val rawType = obj["type"]?.jsonPrimitive?.contentOrNull
                    ?: obj["category"]?.jsonPrimitive?.contentOrNull
                    ?: fallbackCategory
                val category = mapApiTypeToCategory(rawType, fallbackCategory)

                val previewUrl = obj["preview"]?.jsonPrimitive?.contentOrNull
                    ?: obj["previewUrl"]?.jsonPrimitive?.contentOrNull
                val downloadUrl = obj["download"]?.jsonPrimitive?.contentOrNull
                    ?: obj["mediaUrl"]?.jsonPrimitive?.contentOrNull
                    ?: obj["url"]?.jsonPrimitive?.contentOrNull
                val ext = obj["ext"]?.jsonPrimitive?.contentOrNull?.lowercase(Locale.US)

                // Clips return .mp4 in `download` and animated .webp in `preview`; use animated .webp
                // so Coil/ImageDecoder & SwiftUI render animated previews directly without video codecs.
                val resolvedMediaUrl = when {
                    category == "CLIP" && !previewUrl.isNullOrBlank() -> previewUrl
                    ext == "mp4" && !previewUrl.isNullOrBlank() -> previewUrl
                    !downloadUrl.isNullOrBlank() && !downloadUrl.endsWith(".mp4", ignoreCase = true) -> downloadUrl
                    !previewUrl.isNullOrBlank() -> previewUrl
                    !downloadUrl.isNullOrBlank() -> downloadUrl
                    else -> "$atlasBaseUrl/assets/$id.webp"
                }
                val resolvedPreviewUrl = previewUrl?.takeIf { it.isNotBlank() } ?: resolvedMediaUrl

                val width = (obj["width"]?.jsonPrimitive?.intOrNull ?: 512).coerceIn(64, 2048)
                val height = (obj["height"]?.jsonPrimitive?.intOrNull ?: 512).coerceIn(64, 2048)
                val mood = obj["mood"]?.jsonPrimitive?.contentOrNull
                    ?: inferMoodFromTitle(title)
                val emoji = obj["emoji"]?.jsonPrimitive?.contentOrNull
                    ?: defaultEmojiForCategory(category, title)
                val packName = obj["packName"]?.jsonPrimitive?.contentOrNull ?: "Open Mood Atlas"

                out.add(
                    TelefamStickerItemDto(
                        stickerId = id,
                        category = category,
                        title = TelefamProfileSanitizer.sanitizeDisplayName(title),
                        mood = mood.take(32),
                        emoji = emoji.take(8),
                        mediaUrl = resolvedMediaUrl,
                        previewUrl = resolvedPreviewUrl,
                        animated = true,
                        transparentBg = true,
                        width = width,
                        height = height,
                        packName = packName.take(40),
                        cacheDigest = sha256Hex("$id|$resolvedMediaUrl")
                    )
                )
            }

            TelefamStickerCatalogResponse(
                items = out,
                nextCursor = if (hasNext && out.isNotEmpty()) (currentPage + 1).toString() else null,
                hasMore = hasNext && out.isNotEmpty(),
                totalCount = out.size,
                sourceUrl = atlasBaseUrl
            )
        }.getOrNull()
    }

    private fun apiTypeForCategory(category: String): String = when (category.uppercase(Locale.US)) {
        "GIF", "GIFS" -> "gifs"
        "CLIP", "CLIPS" -> "clips"
        "EMOJI", "EMOJIS" -> "emojis"
        else -> "stickers"
    }

    private fun mapApiTypeToCategory(rawType: String, fallback: String): String {
        return when (rawType.trim().lowercase(Locale.US)) {
            "stickers", "sticker" -> "STICKER"
            "gifs", "gif" -> "GIF"
            "clips", "clip" -> "CLIP"
            "emojis", "emoji" -> "EMOJI"
            else -> TelefamProfileSanitizer.sanitizeStickerCategory(fallback).let {
                if (it == "ALL") "STICKER" else it
            }
        }
    }

    private fun inferMoodFromTitle(title: String): String {
        val lower = title.lowercase(Locale.US)
        return when {
            lower.contains("love") || lower.contains("heart") -> "love"
            lower.contains("laugh") || lower.contains("lol") -> "funny"
            lower.contains("chill") || lower.contains("relax") -> "chill"
            lower.contains("hi") || lower.contains("greet") || lower.contains("wave") -> "greeting"
            lower.contains("party") || lower.contains("congrat") -> "celebrate"
            lower.contains("happy") || lower.contains("nice") -> "happy"
            else -> "mood"
        }
    }

    private fun defaultEmojiForCategory(category: String, title: String): String {
        val lower = title.lowercase(Locale.US)
        return when {
            lower.contains("fox") -> "🦊"
            lower.contains("cat") || lower.contains("kitty") -> "🐱"
            lower.contains("rabbit") || lower.contains("bunny") -> "🐰"
            lower.contains("penguin") -> "🐧"
            lower.contains("love") || lower.contains("heart") -> "💖"
            lower.contains("laugh") || lower.contains("lol") -> "😂"
            lower.contains("party") || lower.contains("congrat") -> "🎉"
            category == "GIF" -> "✨"
            category == "CLIP" -> "🎬"
            category == "EMOJI" -> "😊"
            else -> "🌟"
        }
    }

    private fun buildDefaultCatalog(): List<TelefamStickerItemDto> {
        val base = listOf(
            Triple("stk_fox_wave", "STICKER", Triple("Happy Fox Wave", "greeting", "🦊")),
            Triple("mood_fox_heart", "STICKER", Triple("Fox Heart", "love", "🧡")),
            Triple("mood_fox_cheer", "STICKER", Triple("Fox Cheer", "celebrate", "🎉")),
            Triple("mood_cat_sip", "STICKER", Triple("Cozy Tea Cat", "chill", "🍵")),
            Triple("mood_cat_laugh", "STICKER", Triple("Laughing Kitty", "joy", "😹")),
            Triple("mood_bear_hug", "STICKER", Triple("Warm Bear Hug", "warm", "🧸")),
            Triple("mood_bunny_hop", "STICKER", Triple("Happy Bunny Hop", "excited", "🐰")),
            Triple("mood_panda_thumbs", "STICKER", Triple("Panda Ok", "approve", "🐼")),
            Triple("gif_confetti_pop", "GIF", Triple("Party Confetti", "celebrate", "🎊")),
            Triple("gif_rocket_launch", "GIF", Triple("Rocket Boost", "hype", "🚀")),
            Triple("gif_neon_wave", "GIF", Triple("Neon Wave", "greeting", "👋")),
            Triple("gif_rainbow_heart", "GIF", Triple("Floating Hearts", "love", "💖")),
            Triple("clip_sunrise_hi", "CLIP", Triple("Morning Hello", "greeting", "🌅")),
            Triple("clip_high_five", "CLIP", Triple("High Five Burst", "friends", "🙌")),
            Triple("clip_chill_clouds", "CLIP", Triple("Drifting Clouds", "chill", "☁️")),
            Triple("clip_disco_glow", "CLIP", Triple("Disco Loop", "party", "🪩")),
            Triple("emoji_joy_tears", "EMOJI", Triple("Tears of Joy", "laugh", "😂")),
            Triple("emoji_heart_eyes", "EMOJI", Triple("Heart Eyes", "love", "😍")),
            Triple("emoji_fire_100", "EMOJI", Triple("Fire Boost", "hype", "🔥")),
            Triple("emoji_sparkles", "EMOJI", Triple("Magic Sparkles", "happy", "✨"))
        )

        return base.map { (id, category, meta) ->
            val (title, mood, emoji) = meta
            val url = "$atlasBaseUrl/assets/${category.lowercase(Locale.US)}/$id.webp"
            TelefamStickerItemDto(
                stickerId = id,
                category = category,
                title = title,
                mood = mood,
                emoji = emoji,
                mediaUrl = url,
                previewUrl = url,
                animated = true,
                transparentBg = true,
                width = 512,
                height = 512,
                packName = "Open Mood Atlas",
                cacheDigest = sha256Hex("$id|$url")
            )
        }
    }

    private fun sha256Hex(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}

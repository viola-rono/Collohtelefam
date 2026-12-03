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
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.security.MessageDigest
import java.util.Locale

class TelefamStickerCatalogService(
    private val atlasBaseUrl: String = System.getenv("TELEFAM_STICKER_ATLAS_URL")
        ?.trim()?.ifEmpty { "https://open-mood-sticker-atlas.lovable.app" }
        ?: "https://open-mood-sticker-atlas.lovable.app",
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    private val remoteFetcher: (suspend (String) -> String?)? = null
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val refreshMutex = Mutex()
    private var cachedItems: List<TelefamStickerItemDto> = buildDefaultCatalog()
    private var lastFetchEpochMs: Long = 0L

    private val defaultHttpClient by lazy {
        HttpClient(CIO) {
            engine {
                requestTimeout = 3_500
            }
        }
    }

    suspend fun queryCatalog(
        categoryRaw: String,
        queryRaw: String,
        cursorRaw: String?,
        limitRaw: Int
    ): TelefamStickerCatalogResponse {
        refreshFromAtlasIfNeeded()

        val category = TelefamProfileSanitizer.sanitizeStickerCategory(categoryRaw)
        val cleanQuery = TelefamProfileSanitizer.sanitizeSearchQuery(queryRaw).lowercase(Locale.US)
        val limit = limitRaw.coerceIn(1, 40)
        val offset = cursorRaw?.toIntOrNull()?.coerceAtLeast(0) ?: 0

        val filtered = cachedItems.filter { item ->
            val catMatch = category == "ALL" || item.category == category
            val queryMatch = cleanQuery.isEmpty() ||
                item.title.lowercase(Locale.US).contains(cleanQuery) ||
                item.mood.lowercase(Locale.US).contains(cleanQuery) ||
                item.packName.lowercase(Locale.US).contains(cleanQuery) ||
                item.emoji.contains(cleanQuery)
            catMatch && queryMatch
        }

        val page = if (offset >= filtered.size) {
            emptyList()
        } else {
            filtered.subList(offset, minOf(offset + limit, filtered.size))
        }
        val nextOffset = offset + page.size
        val hasMore = nextOffset < filtered.size

        return TelefamStickerCatalogResponse(
            items = page,
            nextCursor = if (hasMore) nextOffset.toString() else null,
            hasMore = hasMore,
            totalCount = filtered.size,
            sourceUrl = atlasBaseUrl
        )
    }

    private suspend fun refreshFromAtlasIfNeeded() {
        val now = clockMs()
        if (now - lastFetchEpochMs < 15 * 60_000L && cachedItems.isNotEmpty()) return

        refreshMutex.withLock {
            if (clockMs() - lastFetchEpochMs < 15 * 60_000L && cachedItems.isNotEmpty()) return
            lastFetchEpochMs = clockMs()

            val candidatePaths = listOf(
                "$atlasBaseUrl/api/stickers",
                "$atlasBaseUrl/stickers.json",
                "$atlasBaseUrl/catalog.json",
                "$atlasBaseUrl/manifest.json",
                atlasBaseUrl
            )
            val parsed = mutableListOf<TelefamStickerItemDto>()
            for (url in candidatePaths) {
                val body = fetchUrlSafe(url) ?: continue
                parseAtlasPayload(body, parsed)
                if (parsed.size >= 8) break
            }

            if (parsed.isNotEmpty()) {
                val merged = (parsed + buildDefaultCatalog()).distinctBy { it.stickerId }
                cachedItems = merged
            } else {
                cachedItems = buildDefaultCatalog()
            }
        }
    }

    private suspend fun fetchUrlSafe(url: String): String? = runCatching {
        if (remoteFetcher != null) {
            remoteFetcher.invoke(url)
        } else {
            val response = defaultHttpClient.get(url)
            if (response.status.isSuccess()) response.bodyAsText() else null
        }
    }.getOrNull()

    private fun parseAtlasPayload(raw: String, out: MutableList<TelefamStickerItemDto>) {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("{") && !trimmed.startsWith("[")) return
        runCatching {
            val element = json.parseToJsonElement(trimmed)
            val array = when (element) {
                is JsonArray -> element
                is JsonObject -> (element["items"] as? JsonArray)
                    ?: (element["stickers"] as? JsonArray)
                    ?: (element["data"] as? JsonArray)
                else -> null
            } ?: return

            array.forEachIndexed { idx, entry ->
                val obj = entry.jsonObject
                val id = obj["id"]?.jsonPrimitive?.contentOrNull
                    ?: obj["stickerId"]?.jsonPrimitive?.contentOrNull
                    ?: "atlas_$idx"
                val title = obj["title"]?.jsonPrimitive?.contentOrNull
                    ?: obj["name"]?.jsonPrimitive?.contentOrNull
                    ?: "Mood Sticker"
                val category = TelefamProfileSanitizer.sanitizeStickerCategory(
                    obj["category"]?.jsonPrimitive?.contentOrNull
                        ?: obj["type"]?.jsonPrimitive?.contentOrNull
                        ?: "STICKER"
                )
                val mood = obj["mood"]?.jsonPrimitive?.contentOrNull ?: "happy"
                val emoji = obj["emoji"]?.jsonPrimitive?.contentOrNull ?: "✨"
                val mediaUrl = obj["mediaUrl"]?.jsonPrimitive?.contentOrNull
                    ?: obj["url"]?.jsonPrimitive?.contentOrNull
                    ?: "$atlasBaseUrl/assets/$id.webp"
                val previewUrl = obj["previewUrl"]?.jsonPrimitive?.contentOrNull ?: mediaUrl
                val packName = obj["packName"]?.jsonPrimitive?.contentOrNull ?: "Open Mood Atlas"
                out.add(
                    TelefamStickerItemDto(
                        stickerId = id,
                        category = if (category == "ALL") "STICKER" else category,
                        title = TelefamProfileSanitizer.sanitizeDisplayName(title),
                        mood = mood.take(32),
                        emoji = emoji.take(8),
                        mediaUrl = mediaUrl,
                        previewUrl = previewUrl,
                        animated = true,
                        transparentBg = true,
                        width = 512,
                        height = 512,
                        packName = packName.take(40),
                        cacheDigest = sha256Hex("$id|$mediaUrl")
                    )
                )
            }
        }
    }

    private fun buildDefaultCatalog(): List<TelefamStickerItemDto> {
        val base = listOf(
            // Stickers (transparent animated mood characters matching Open Mood Sticker Atlas)
            Triple("mood_fox_wave", "STICKER", Triple("Happy Fox Wave", "greeting", "🦊")),
            Triple("mood_fox_heart", "STICKER", Triple("Fox Heart", "love", "🧡")),
            Triple("mood_fox_cheer", "STICKER", Triple("Fox Cheer", "celebrate", "🎉")),
            Triple("mood_cat_sip", "STICKER", Triple("Cozy Tea Cat", "chill", "🍵")),
            Triple("mood_cat_laugh", "STICKER", Triple("Laughing Kitty", "joy", "😹")),
            Triple("mood_cat_nap", "STICKER", Triple("Sleepy Cloud Cat", "sleepy", "😴")),
            Triple("mood_bear_hug", "STICKER", Triple("Warm Bear Hug", "warm", "🧸")),
            Triple("mood_bear_cool", "STICKER", Triple("Sunglasses Bear", "cool", "😎")),
            Triple("mood_bunny_hop", "STICKER", Triple("Happy Bunny Hop", "excited", "🐰")),
            Triple("mood_bunny_shy", "STICKER", Triple("Blushing Bunny", "shy", "🌸")),
            Triple("mood_panda_thumbs", "STICKER", Triple("Panda Ok", "approve", "🐼")),
            Triple("mood_duck_sparkle", "STICKER", Triple("Sparkle Duck", "proud", "🦆")),
            Triple("mood_frog_chill", "STICKER", Triple("Vibing Frog", "calm", "🐸")),
            Triple("mood_shiba_wink", "STICKER", Triple("Shiba Wink", "playful", "🐕")),
            Triple("mood_koala_love", "STICKER", Triple("Koala Hearts", "affection", "🐨")),
            Triple("mood_owl_think", "STICKER", Triple("Curious Owl", "thinking", "🦉")),
            // GIFs
            Triple("gif_confetti_pop", "GIF", Triple("Party Confetti", "celebrate", "🎊")),
            Triple("gif_rocket_launch", "GIF", Triple("Rocket Boost", "hype", "🚀")),
            Triple("gif_neon_wave", "GIF", Triple("Neon Wave", "greeting", "👋")),
            Triple("gif_rainbow_heart", "GIF", Triple("Floating Hearts", "love", "💖")),
            Triple("gif_fire_clap", "GIF", Triple("Applause Spark", "clap", "👏")),
            Triple("gif_star_dance", "GIF", Triple("Grooving Star", "happy", "⭐")),
            Triple("gif_mind_blown", "GIF", Triple("Cosmic Mind Blown", "wow", "🤯")),
            Triple("gif_coffee_steam", "GIF", Triple("Morning Brew", "morning", "☕")),
            Triple("gif_rain_vibe", "GIF", Triple("Lofi Rain", "calm", "🌧️")),
            Triple("gif_trophy_shine", "GIF", Triple("Champion Glow", "win", "🏆")),
            // Clips
            Triple("clip_sunrise_hi", "CLIP", Triple("Morning Hello", "greeting", "🌅")),
            Triple("clip_high_five", "CLIP", Triple("High Five Burst", "friends", "🙌")),
            Triple("clip_chill_clouds", "CLIP", Triple("Drifting Clouds", "chill", "☁️")),
            Triple("clip_disco_glow", "CLIP", Triple("Disco Loop", "party", "🪩")),
            Triple("clip_ocean_ripple", "CLIP", Triple("Ocean Pulse", "calm", "🌊")),
            Triple("clip_lightning_bolt", "CLIP", Triple("Electric Yes", "energy", "⚡")),
            Triple("clip_sakura_breeze", "CLIP", Triple("Petal Drift", "peace", "🌺")),
            Triple("clip_moon_goodnight", "CLIP", Triple("Goodnight Moon", "night", "🌙")),
            // Emojis (animated mood reactions)
            Triple("emoji_joy_tears", "EMOJI", Triple("Tears of Joy", "laugh", "😂")),
            Triple("emoji_heart_eyes", "EMOJI", Triple("Heart Eyes", "love", "😍")),
            Triple("emoji_fire_100", "EMOJI", Triple("Fire Boost", "hype", "🔥")),
            Triple("emoji_sparkles", "EMOJI", Triple("Magic Sparkles", "happy", "✨")),
            Triple("emoji_pleading", "EMOJI", Triple("Puppy Eyes", "cute", "🥺")),
            Triple("emoji_salute", "EMOJI", Triple("Salute", "respect", "🫡")),
            Triple("emoji_party_face", "EMOJI", Triple("Party Face", "celebrate", "🥳")),
            Triple("emoji_thumbs_up", "EMOJI", Triple("Big Thumbs Up", "yes", "👍")),
            Triple("emoji_melting", "EMOJI", Triple("Melting Smile", "shy", "🫠")),
            Triple("emoji_handshake", "EMOJI", Triple("Handshake", "friends", "🤝")),
            Triple("emoji_100", "EMOJI", Triple("Hundred", "win", "💯")),
            Triple("emoji_crown", "EMOJI", Triple("Royal Crown", "proud", "👑"))
        )

        return base.map { (id, category, meta) ->
            val (title, mood, emoji) = meta
            val ext = if (category == "CLIP") "mp4" else "webp"
            val url = "$atlasBaseUrl/assets/${category.lowercase(Locale.US)}/$id.$ext"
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

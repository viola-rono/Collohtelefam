package com.telefam.tele.app.data

import android.content.Context
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.telefam.tele.app.core.TelefamFingerprintProvider
import com.telefam.tele.app.data.local.TelefamChatConversationEntity
import com.telefam.tele.app.data.local.TelefamChatMessageEntity
import com.telefam.tele.app.data.local.TelefamPendingSyncEntity
import com.telefam.tele.app.data.local.TelefamProfileDao
import com.telefam.tele.app.data.local.TelefamRoomDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

@JsonClass(generateAdapter = true)
data class TelefamPendingChatSendPayloadDto(
    val messageId: String,
    val conversationId: String,
    val recipientUserId: String,
    val contentKind: String,
    val payloadJson: String,
    val replyToMessageId: String? = null
)

@JsonClass(generateAdapter = true)
data class TelefamPendingChatReceiptPayloadDto(
    val peerUserId: String,
    val messageIds: List<String>,
    val receiptType: String
)

@JsonClass(generateAdapter = true)
data class TelefamPendingChatPrefsPayloadDto(
    val peerUserId: String,
    val muteDurationSeconds: Long? = null,
    val disappearingTtlSeconds: Long? = null
)

class TelefamChatRepository(
    private val profileDao: TelefamProfileDao,
    private val sessionStorage: TelefamSessionStorage,
    private val authApi: TelefamAuthApi,
    private val signalEngine: TelefamSignalEngine,
    private val cipherBox: TelefamCipherBox,
    private val deviceFingerprintProvider: suspend () -> String,
    private val isNetworkAvailable: () -> Boolean,
    private val scheduleBackgroundSync: () -> Unit
) {
    constructor(
        context: Context,
        profileDao: TelefamProfileDao = TelefamRoomDatabase.getInstance(context).profileDao(),
        sessionStorage: TelefamSessionStorage = TelefamEncryptedSessionStore(context),
        authApi: TelefamAuthApi = TelefamEncryptedApiClient(context),
        cipherBox: TelefamCipherBox = TelefamAndroidKeystoreCipherBox(keyAlias = "telefam_profile_room_key_v1"),
        fingerprintProvider: TelefamFingerprintProvider = TelefamFingerprintProvider(context),
        scheduleBackgroundSync: () -> Unit = { TelefamProfileRepository.scheduleWorkManagerSync(context) }
    ) : this(
        profileDao = profileDao,
        sessionStorage = sessionStorage,
        authApi = authApi,
        signalEngine = TelefamSignalEngine(
            profileDao = profileDao,
            authApi = authApi,
            cipherBox = cipherBox,
            isNetworkAvailable = { TelefamErrorMapper.isNetworkAvailable(context) }
        ),
        cipherBox = cipherBox,
        deviceFingerprintProvider = { fingerprintProvider.getDeviceFingerprintHash() },
        isNetworkAvailable = { TelefamErrorMapper.isNetworkAvailable(context) },
        scheduleBackgroundSync = scheduleBackgroundSync
    )

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val convAdapter = moshi.adapter(TelefamConversationUiItem::class.java)
    private val msgAdapter = moshi.adapter(TelefamChatMessageItem::class.java)
    private val payloadAdapter = moshi.adapter(TelefamDecryptedChatPayloadDto::class.java)
    private val pendingSendAdapter = moshi.adapter(TelefamPendingChatSendPayloadDto::class.java)
    private val pendingReceiptAdapter = moshi.adapter(TelefamPendingChatReceiptPayloadDto::class.java)
    private val pendingPrefsAdapter = moshi.adapter(TelefamPendingChatPrefsPayloadDto::class.java)

    fun canonicalConversationId(userA: String, userB: String): String {
        return if (userA <= userB) "$userA::$userB" else "$userB::$userA"
    }

    fun observeConversations(ownerUserId: String): Flow<List<TelefamConversationUiItem>> {
        return profileDao.observeConversations(ownerUserId).map { rows ->
            rows.mapNotNull { decryptConversation(it) }
                .groupBy { it.peerProfile.userId }
                .values
                .mapNotNull { list -> list.maxByOrNull { maxOf(it.updatedAtEpochMs, it.lastMessageTimestampMs) } }
                .sortedByDescending { maxOf(it.updatedAtEpochMs, it.lastMessageTimestampMs) }
        }
    }

    fun observeMessages(ownerUserId: String, peerUserId: String): Flow<List<TelefamChatMessageItem>> {
        val now = System.currentTimeMillis()
        return profileDao.observeMessagesForPeer(ownerUserId, peerUserId, now).map { rows ->
            rows.mapNotNull { decryptMessage(it) }
                .filter { it.expiresAtEpochMs == null || it.expiresAtEpochMs > System.currentTimeMillis() }
        }
    }

    suspend fun refreshConversations(ownerUserId: String) {
        profileDao.deleteExpiredMessages(System.currentTimeMillis())
        if (!isNetworkAvailable()) return
        var session = ensureValidAccessToken() ?: return
        val fpHash = deviceFingerprintProvider()
        var res = authApi.listConversations(
            TelefamListConversationsRequestDto(
                sessionToken = session.sessionToken,
                deviceFingerprintHash = fpHash,
                limit = 40
            )
        )
        if (res is TelefamResult.Failure && res.error is TelefamApiFailure.Unauthorized) {
            val refreshed = forceRefreshSession(session.sessionToken)
            if (refreshed != null) {
                session = refreshed
                res = authApi.listConversations(
                    TelefamListConversationsRequestDto(
                        sessionToken = session.sessionToken,
                        deviceFingerprintHash = fpHash,
                        limit = 40
                    )
                )
            }
        }
        if (res is TelefamResult.Success) {
            for (summary in res.data.items) {
                val existing = (profileDao.getConversationOnce(ownerUserId, summary.conversationId)
                    ?: profileDao.getConversationByPeerOnce(ownerUserId, summary.peerProfile.userId))
                    ?.let { decryptConversation(it) }
                var previewText = existing?.lastMessagePreview.orEmpty()
                var contentKind = existing?.lastMessageContentKind ?: "TEXT"
                var deliveryState = existing?.lastMessageDeliveryState ?: TelefamChatDeliveryState.SENT.name
                var lastSender = existing?.lastMessageSenderId
                var lastTs = existing?.lastMessageTimestampMs ?: summary.updatedAtEpochMs

                summary.lastMessage?.let { wire ->
                    val existingMsg = profileDao.getMessageOnce(ownerUserId, wire.messageId)
                        ?.let { decryptMessage(it) }
                    val resolvedMsg = if (existingMsg != null) {
                        existingMsg.copy(
                            deliveryState = deriveDeliveryState(wire, ownerUserId),
                            deliveredAtEpochMs = wire.deliveredAtEpochMs,
                            readAtEpochMs = wire.readAtEpochMs
                        )
                    } else if (wire.senderId == ownerUserId) {
                        null
                    } else {
                        decryptWireAndPersist(session, fpHash, wire)
                    }
                    if (resolvedMsg != null) {
                        persistMessage(ownerUserId, summary.peerProfile.userId, resolvedMsg)
                        previewText = formatMessagePreview(resolvedMsg)
                        contentKind = resolvedMsg.contentKind
                        deliveryState = resolvedMsg.deliveryState
                        lastSender = resolvedMsg.senderId
                        lastTs = resolvedMsg.createdAtEpochMs
                    } else if (existingMsg == null && wire.senderId == ownerUserId) {
                        lastSender = wire.senderId
                        deliveryState = deriveDeliveryState(wire, ownerUserId)
                        lastTs = wire.createdAtEpochMs
                    }
                }

                val uiItem = TelefamConversationUiItem(
                    conversationId = summary.conversationId,
                    peerProfile = summary.peerProfile,
                    peerOnline = summary.peerOnline,
                    peerLastSeenEpochMs = summary.peerLastSeenEpochMs,
                    unreadCount = summary.unreadCount,
                    mutedUntilEpochMs = summary.mutedUntilEpochMs,
                    disappearingTtlSeconds = summary.disappearingTtlSeconds,
                    lastMessagePreview = previewText,
                    lastMessageContentKind = contentKind,
                    lastMessageSenderId = lastSender,
                    lastMessageDeliveryState = deliveryState,
                    lastMessageTimestampMs = lastTs,
                    peerJoinedNotice = summary.peerJoinedNotice && previewText.isBlank(),
                    updatedAtEpochMs = summary.updatedAtEpochMs
                )
                persistConversation(ownerUserId, uiItem)
            }
        }
    }

    suspend fun refreshConversationMessages(
        ownerUserId: String,
        peerProfile: TelefamContactSummaryDto,
        readReceiptEnabled: Boolean
    ): TelefamListMessagesResponseDto? {
        profileDao.deleteExpiredMessages(System.currentTimeMillis())
        if (!isNetworkAvailable()) return null
        var session = ensureValidAccessToken() ?: return null
        val fpHash = deviceFingerprintProvider()
        var res = authApi.listMessages(
            TelefamListMessagesRequestDto(
                sessionToken = session.sessionToken,
                deviceFingerprintHash = fpHash,
                peerUserId = peerProfile.userId,
                afterEpochMs = 0L,
                limit = 80
            )
        )
        if (res is TelefamResult.Failure && res.error is TelefamApiFailure.Unauthorized) {
            val refreshed = forceRefreshSession(session.sessionToken)
            if (refreshed != null) {
                session = refreshed
                res = authApi.listMessages(
                    TelefamListMessagesRequestDto(
                        sessionToken = session.sessionToken,
                        deviceFingerprintHash = fpHash,
                        peerUserId = peerProfile.userId,
                        afterEpochMs = 0L,
                        limit = 80
                    )
                )
            }
        }
        val resp = (res as? TelefamResult.Success)?.data ?: return null

        val unreadIncomingIds = mutableListOf<String>()
        var latestItem: TelefamChatMessageItem? = null

        for (wire in resp.messages) {
            val cached = profileDao.getMessageOnce(ownerUserId, wire.messageId)?.let { decryptMessage(it) }
            val resolved = if (cached != null) {
                cached.copy(
                    deliveryState = deriveDeliveryState(wire, ownerUserId),
                    deliveredAtEpochMs = wire.deliveredAtEpochMs,
                    readAtEpochMs = wire.readAtEpochMs,
                    expiresAtEpochMs = wire.expiresAtEpochMs ?: cached.expiresAtEpochMs
                )
            } else if (wire.senderId == ownerUserId) {
                null
            } else {
                decryptWireAndPersist(session, fpHash, wire)
            }
            if (resolved != null) {
                persistMessage(ownerUserId, peerProfile.userId, resolved)
                latestItem = resolved
                if (!resolved.isOutgoing && wire.readAtEpochMs == null) {
                    unreadIncomingIds.add(wire.messageId)
                }
            }
        }

        val conv = TelefamConversationUiItem(
            conversationId = resp.conversationId,
            peerProfile = resp.peerProfile,
            peerOnline = resp.peerOnline,
            peerLastSeenEpochMs = resp.peerLastSeenEpochMs,
            unreadCount = 0,
            mutedUntilEpochMs = resp.mutedUntilEpochMs,
            disappearingTtlSeconds = resp.disappearingTtlSeconds,
            lastMessagePreview = latestItem?.let { formatMessagePreview(it) }.orEmpty(),
            lastMessageContentKind = latestItem?.contentKind ?: "TEXT",
            lastMessageSenderId = latestItem?.senderId,
            lastMessageDeliveryState = latestItem?.deliveryState ?: TelefamChatDeliveryState.SENT.name,
            lastMessageTimestampMs = latestItem?.createdAtEpochMs ?: System.currentTimeMillis(),
            peerJoinedNotice = latestItem == null,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        persistConversation(ownerUserId, conv)

        if (unreadIncomingIds.isNotEmpty() && readReceiptEnabled) {
            markMessagesReadOfflineFirst(ownerUserId, peerProfile.userId, unreadIncomingIds)
        }
        return resp
    }

    suspend fun handleIncomingWebSocketEvent(
        ownerUserId: String,
        event: TelefamWsServerEventDto,
        activeChatPeerId: String?,
        readReceiptEnabled: Boolean
    ) {
        when (event.eventType) {
            "MESSAGE" -> {
                val wire = event.message ?: return
                if (wire.senderId == ownerUserId) return
                val session = ensureValidAccessToken() ?: return
                val fpHash = deviceFingerprintProvider()
                val decryptedItem = decryptWireAndPersist(session, fpHash, wire) ?: return
                val existingConv = (profileDao.getConversationOnce(ownerUserId, wire.conversationId)
                    ?: profileDao.getConversationByPeerOnce(ownerUserId, wire.senderId))
                    ?.let { decryptConversation(it) }
                val isViewingNow = activeChatPeerId == wire.senderId
                val nextUnread = if (isViewingNow) 0 else (existingConv?.unreadCount ?: 0) + 1
                val cachedPeer = profileDao.getCachedContact(ownerUserId, wire.senderId)
                    ?.let {
                        cipherBox.decrypt(it.encryptedContactJson)?.let { bytes ->
                            runCatching {
                                moshi.adapter(TelefamContactSummaryDto::class.java).fromJson(bytes.toString(Charsets.UTF_8))
                            }.getOrNull()
                        }
                    } ?: existingConv?.peerProfile ?: TelefamContactSummaryDto(
                    userId = wire.senderId,
                    displayName = "Telefam User",
                    username = "teleuser"
                )

                val nextConv = (existingConv ?: TelefamConversationUiItem(
                    conversationId = wire.conversationId,
                    peerProfile = cachedPeer
                )).copy(
                    peerOnline = true,
                    unreadCount = nextUnread,
                    lastMessagePreview = formatMessagePreview(decryptedItem),
                    lastMessageContentKind = decryptedItem.contentKind,
                    lastMessageSenderId = wire.senderId,
                    lastMessageDeliveryState = decryptedItem.deliveryState,
                    lastMessageTimestampMs = wire.createdAtEpochMs,
                    peerJoinedNotice = false,
                    updatedAtEpochMs = wire.createdAtEpochMs
                )
                persistConversation(ownerUserId, nextConv)
                if (isViewingNow && readReceiptEnabled) {
                    markMessagesReadOfflineFirst(ownerUserId, wire.senderId, listOf(wire.messageId))
                }
            }

            "RECEIPT" -> {
                val convId = event.conversationId ?: return
                val isRead = event.receiptType.equals("READ", ignoreCase = true)
                for (msgId in event.messageIds) {
                    val row = profileDao.getMessageOnce(ownerUserId, msgId) ?: continue
                    val item = decryptMessage(row) ?: continue
                    val updated = item.copy(
                        deliveryState = if (isRead) TelefamChatDeliveryState.READ.name else TelefamChatDeliveryState.DELIVERED.name,
                        deliveredAtEpochMs = item.deliveredAtEpochMs ?: event.timestampEpochMs,
                        readAtEpochMs = if (isRead) event.timestampEpochMs else item.readAtEpochMs
                    )
                    persistMessage(ownerUserId, item.recipientId, updated)
                }
                val conv = profileDao.getConversationOnce(ownerUserId, convId)?.let { decryptConversation(it) }
                if (conv != null && conv.lastMessageSenderId == ownerUserId) {
                    persistConversation(
                        ownerUserId,
                        conv.copy(
                            lastMessageDeliveryState = if (isRead) {
                                TelefamChatDeliveryState.READ.name
                            } else {
                                TelefamChatDeliveryState.DELIVERED.name
                            }
                        )
                    )
                }
            }

            "PRESENCE" -> {
                val peerId = event.senderId ?: return
                val convId = canonicalConversationId(ownerUserId, peerId)
                val conv = profileDao.getConversationOnce(ownerUserId, convId)?.let { decryptConversation(it) } ?: return
                persistConversation(
                    ownerUserId,
                    conv.copy(
                        peerOnline = event.isOnline == true,
                        peerLastSeenEpochMs = event.lastSeenEpochMs ?: conv.peerLastSeenEpochMs
                    )
                )
            }
        }
    }

    suspend fun sendMessageOfflineFirst(
        ownerUserId: String,
        peerProfile: TelefamContactSummaryDto,
        payload: TelefamDecryptedChatPayloadDto
    ): TelefamChatMessageItem {
        val convId = canonicalConversationId(ownerUserId, peerProfile.userId)
        val existingConv = (profileDao.getConversationOnce(ownerUserId, convId)
            ?: profileDao.getConversationByPeerOnce(ownerUserId, peerProfile.userId))
            ?.let { decryptConversation(it) }
        val ttl = existingConv?.disappearingTtlSeconds ?: 0L
        val now = System.currentTimeMillis()
        val expiresAt = if (ttl > 0L) now + ttl * 1000L else null
        val clientMessageId = "msg_${UUID.randomUUID().toString().replace("-", "").take(20)}"

        val detectedUrl = if (payload.contentKind == "TEXT") {
            Regex("https?://\\S+", RegexOption.IGNORE_CASE).find(payload.text)?.value
        } else {
            payload.linkUrl
        }
        val normalizedPayload = payload.copy(linkUrl = detectedUrl)

        val localItem = TelefamChatMessageItem(
            messageId = clientMessageId,
            conversationId = convId,
            senderId = ownerUserId,
            recipientId = peerProfile.userId,
            isOutgoing = true,
            text = normalizedPayload.text,
            contentKind = normalizedPayload.contentKind,
            stickerId = normalizedPayload.stickerId,
            stickerUrl = normalizedPayload.stickerUrl,
            stickerTitle = normalizedPayload.stickerTitle,
            stickerEmoji = normalizedPayload.stickerEmoji,
            linkUrl = normalizedPayload.linkUrl,
            docName = normalizedPayload.docName,
            replyToMessageId = normalizedPayload.replyToMessageId,
            replyPreviewText = normalizedPayload.replyPreviewText,
            replySenderName = normalizedPayload.replySenderName,
            deliveryState = TelefamChatDeliveryState.PENDING.name,
            disappearingTtlSeconds = ttl,
            expiresAtEpochMs = expiresAt,
            createdAtEpochMs = now
        )

        // Instant first-offline write so UI displays immediately
        persistMessage(ownerUserId, peerProfile.userId, localItem)
        val nextConv = (existingConv ?: TelefamConversationUiItem(
            conversationId = convId,
            peerProfile = peerProfile
        )).copy(
            unreadCount = 0,
            lastMessagePreview = formatMessagePreview(localItem),
            lastMessageContentKind = localItem.contentKind,
            lastMessageSenderId = ownerUserId,
            lastMessageDeliveryState = TelefamChatDeliveryState.PENDING.name,
            lastMessageTimestampMs = now,
            peerJoinedNotice = false,
            updatedAtEpochMs = now
        )
        persistConversation(ownerUserId, nextConv)

        val opPayload = TelefamPendingChatSendPayloadDto(
            messageId = clientMessageId,
            conversationId = convId,
            recipientUserId = peerProfile.userId,
            contentKind = normalizedPayload.contentKind,
            payloadJson = payloadAdapter.toJson(normalizedPayload),
            replyToMessageId = normalizedPayload.replyToMessageId
        )
        enqueueChatPendingOp(
            userId = ownerUserId,
            opPrefix = "cmsg",
            opType = OP_SEND_CHAT_MSG,
            json = pendingSendAdapter.toJson(opPayload)
        )

        if (isNetworkAvailable()) {
            syncPendingChatOps()
        }
        return localItem
    }

    suspend fun markMessagesReadOfflineFirst(
        ownerUserId: String,
        peerUserId: String,
        messageIds: List<String>
    ) {
        if (messageIds.isEmpty()) return
        val convId = canonicalConversationId(ownerUserId, peerUserId)
        val conv = profileDao.getConversationOnce(ownerUserId, convId)?.let { decryptConversation(it) }
        if (conv != null && conv.unreadCount > 0) {
            persistConversation(ownerUserId, conv.copy(unreadCount = 0))
        }
        enqueueChatPendingOp(
            userId = ownerUserId,
            opPrefix = "crcpt",
            opType = OP_SEND_CHAT_RECEIPT,
            json = pendingReceiptAdapter.toJson(
                TelefamPendingChatReceiptPayloadDto(
                    peerUserId = peerUserId,
                    messageIds = messageIds.distinct(),
                    receiptType = "READ"
                )
            )
        )
        if (isNetworkAvailable()) {
            syncPendingChatOps()
        }
    }

    suspend fun updateChatPreferencesOfflineFirst(
        ownerUserId: String,
        peerProfile: TelefamContactSummaryDto,
        muteDurationSeconds: Long? = null,
        disappearingTtlSeconds: Long? = null
    ) {
        val convId = canonicalConversationId(ownerUserId, peerProfile.userId)
        val existing = profileDao.getConversationOnce(ownerUserId, convId)?.let { decryptConversation(it) }
            ?: TelefamConversationUiItem(conversationId = convId, peerProfile = peerProfile)

        val now = System.currentTimeMillis()
        val nextMute = when {
            muteDurationSeconds == null -> existing.mutedUntilEpochMs
            muteDurationSeconds <= 0L -> 0L
            muteDurationSeconds >= 315_360_000L -> Long.MAX_VALUE / 2L
            else -> now + muteDurationSeconds * 1000L
        }
        val nextTtl = disappearingTtlSeconds?.let { TelefamClientProfileSanitizer.sanitizeDisappearingTtl(it) }
            ?: existing.disappearingTtlSeconds

        persistConversation(
            ownerUserId,
            existing.copy(
                mutedUntilEpochMs = nextMute,
                disappearingTtlSeconds = nextTtl,
                updatedAtEpochMs = now
            )
        )
        enqueueChatPendingOp(
            userId = ownerUserId,
            opPrefix = "cpref",
            opType = OP_UPDATE_CHAT_PREFS,
            json = pendingPrefsAdapter.toJson(
                TelefamPendingChatPrefsPayloadDto(
                    peerUserId = peerProfile.userId,
                    muteDurationSeconds = muteDurationSeconds,
                    disappearingTtlSeconds = disappearingTtlSeconds
                )
            )
        )
        if (isNetworkAvailable()) {
            syncPendingChatOps()
        }
    }

    suspend fun listMediaLinksDocsLocal(
        ownerUserId: String,
        peerUserId: String
    ): List<TelefamChatMessageItem> {
        val now = System.currentTimeMillis()
        return profileDao.getMessagesForPeerOnce(ownerUserId, peerUserId)
            .mapNotNull { decryptMessage(it) }
            .filter { it.expiresAtEpochMs == null || it.expiresAtEpochMs > now }
            .filter {
                it.contentKind in setOf("STICKER", "GIF", "CLIP", "DOC") || !it.linkUrl.isNullOrBlank()
            }
            .sortedByDescending { it.createdAtEpochMs }
    }

    suspend fun retryFailedMessage(
        ownerUserId: String,
        peerProfile: TelefamContactSummaryDto,
        messageId: String
    ) {
        val existing = profileDao.getMessageOnce(ownerUserId, messageId)?.let { decryptMessage(it) } ?: return
        if (!existing.isOutgoing) return
        val pendingCopy = existing.copy(deliveryState = TelefamChatDeliveryState.PENDING.name)
        persistMessage(ownerUserId, peerProfile.userId, pendingCopy)

        val conv = profileDao.getConversationOnce(ownerUserId, existing.conversationId)
            ?.let { decryptConversation(it) }
        if (conv != null && conv.lastMessageSenderId == ownerUserId &&
            conv.lastMessageTimestampMs <= existing.createdAtEpochMs
        ) {
            persistConversation(
                ownerUserId,
                conv.copy(lastMessageDeliveryState = TelefamChatDeliveryState.PENDING.name)
            )
        }

        val normalizedPayload = TelefamDecryptedChatPayloadDto(
            text = existing.text,
            contentKind = existing.contentKind,
            stickerId = existing.stickerId,
            stickerUrl = existing.stickerUrl,
            stickerTitle = existing.stickerTitle,
            stickerEmoji = existing.stickerEmoji,
            linkUrl = existing.linkUrl,
            docName = existing.docName,
            replyToMessageId = existing.replyToMessageId,
            replyPreviewText = existing.replyPreviewText,
            replySenderName = existing.replySenderName
        )
        val opPayload = TelefamPendingChatSendPayloadDto(
            messageId = existing.messageId,
            conversationId = existing.conversationId,
            recipientUserId = peerProfile.userId,
            contentKind = existing.contentKind,
            payloadJson = payloadAdapter.toJson(normalizedPayload),
            replyToMessageId = existing.replyToMessageId
        )
        enqueueChatPendingOp(
            userId = ownerUserId,
            opPrefix = "cmsg",
            opType = OP_SEND_CHAT_MSG,
            json = pendingSendAdapter.toJson(opPayload)
        )
        if (isNetworkAvailable()) {
            syncPendingChatOps()
        }
    }

    suspend fun syncPendingChatOps(): Boolean = processChatSyncMutex.withLock {
        val allOps = profileDao.getAllPendingOps().filter {
            it.opType == OP_SEND_CHAT_MSG ||
                it.opType == OP_SEND_CHAT_RECEIPT ||
                it.opType == OP_UPDATE_CHAT_PREFS
        }
        if (allOps.isEmpty()) return@withLock true
        if (!isNetworkAvailable()) {
            scheduleBackgroundSync()
            return@withLock false
        }

        var activeSession = ensureValidAccessToken() ?: return@withLock false
        val fpHash = deviceFingerprintProvider()
        signalEngine.ensureInitializedAndBackedUp(activeSession, fpHash)
        var allSucceeded = true

        for (op in allOps) {
            if (op.userId != activeSession.userId) continue
            val decryptedBytes = cipherBox.decrypt(op.encryptedPayloadJson)
            if (decryptedBytes == null) {
                profileDao.deletePendingOp(op.opId)
                continue
            }
            val json = decryptedBytes.toString(Charsets.UTF_8)

            when (op.opType) {
                OP_SEND_CHAT_MSG -> {
                    val sendOp = runCatching { pendingSendAdapter.fromJson(json) }.getOrNull()
                    if (sendOp == null) {
                        profileDao.deletePendingOp(op.opId)
                        continue
                    }

                    var signalRes = signalEngine.encryptPayloadForPeer(
                        session = activeSession,
                        deviceFpHash = fpHash,
                        peerUserId = sendOp.recipientUserId,
                        plaintext = sendOp.payloadJson.toByteArray(Charsets.UTF_8)
                    )
                    if (signalRes is TelefamResult.Failure && signalRes.error is TelefamApiFailure.Unauthorized) {
                        val refreshed = forceRefreshSession(activeSession.sessionToken) ?: return@withLock false
                        activeSession = refreshed
                        signalEngine.ensureInitializedAndBackedUp(activeSession, fpHash)
                        signalRes = signalEngine.encryptPayloadForPeer(
                            session = activeSession,
                            deviceFpHash = fpHash,
                            peerUserId = sendOp.recipientUserId,
                            plaintext = sendOp.payloadJson.toByteArray(Charsets.UTF_8)
                        )
                    }

                    when (signalRes) {
                        is TelefamResult.Failure -> {
                            allSucceeded = false
                            if (signalRes.error is TelefamApiFailure.NoInternet || signalRes.error is TelefamApiFailure.Unauthorized) {
                                return@withLock false
                            }
                            if (op.attemptCount >= 5) {
                                profileDao.deletePendingOp(op.opId)
                                markMessageFailed(activeSession.userId, sendOp)
                            } else {
                                profileDao.upsertPendingOp(op.copy(attemptCount = op.attemptCount + 1))
                            }
                        }

                        is TelefamResult.Success -> {
                            var req = TelefamSendChatMessageRequestDto(
                                sessionToken = activeSession.sessionToken,
                                deviceFingerprintHash = fpHash,
                                clientMessageId = sendOp.messageId,
                                recipientUserId = sendOp.recipientUserId,
                                ciphertextType = signalRes.data.ciphertextType,
                                ciphertextB64 = signalRes.data.ciphertextB64,
                                senderDeviceId = signalRes.data.senderDeviceId,
                                replyToMessageId = sendOp.replyToMessageId,
                                contentKind = sendOp.contentKind
                            )
                            var apiRes = authApi.sendChatMessage(req)
                            if (apiRes is TelefamResult.Failure && apiRes.error is TelefamApiFailure.Unauthorized) {
                                val refreshed = forceRefreshSession(activeSession.sessionToken) ?: return@withLock false
                                activeSession = refreshed
                                req = req.copy(sessionToken = activeSession.sessionToken)
                                apiRes = authApi.sendChatMessage(req)
                            }
                            when (apiRes) {
                                is TelefamResult.Success -> {
                                    profileDao.deletePendingOp(op.opId)
                                    val wire = apiRes.data
                                    val existing = profileDao.getMessageOnce(activeSession.userId, sendOp.messageId)
                                        ?.let { decryptMessage(it) }
                                    if (existing != null) {
                                        val sentItem = existing.copy(
                                            deliveryState = TelefamChatDeliveryState.SENT.name,
                                            expiresAtEpochMs = wire.expiresAtEpochMs ?: existing.expiresAtEpochMs,
                                            createdAtEpochMs = wire.createdAtEpochMs
                                        )
                                        persistMessage(activeSession.userId, sendOp.recipientUserId, sentItem)
                                        val conv = profileDao.getConversationOnce(activeSession.userId, sendOp.conversationId)
                                            ?.let { decryptConversation(it) }
                                        if (conv != null) {
                                            persistConversation(
                                                activeSession.userId,
                                                conv.copy(
                                                    lastMessageDeliveryState = TelefamChatDeliveryState.SENT.name,
                                                    updatedAtEpochMs = wire.createdAtEpochMs
                                                )
                                            )
                                        }
                                    }
                                }

                                is TelefamResult.Failure -> {
                                    allSucceeded = false
                                    if (apiRes.error is TelefamApiFailure.NoInternet || apiRes.error is TelefamApiFailure.Unauthorized) {
                                        return@withLock false
                                    }
                                    if (op.attemptCount >= 5) {
                                        profileDao.deletePendingOp(op.opId)
                                        markMessageFailed(activeSession.userId, sendOp)
                                    } else {
                                        profileDao.upsertPendingOp(op.copy(attemptCount = op.attemptCount + 1))
                                    }
                                }
                            }
                        }
                    }
                }

                OP_SEND_CHAT_RECEIPT -> {
                    val rcpt = runCatching { pendingReceiptAdapter.fromJson(json) }.getOrNull()
                    if (rcpt == null) {
                        profileDao.deletePendingOp(op.opId)
                        continue
                    }
                    var req = TelefamChatReceiptRequestDto(
                        sessionToken = activeSession.sessionToken,
                        deviceFingerprintHash = fpHash,
                        peerUserId = rcpt.peerUserId,
                        messageIds = rcpt.messageIds,
                        receiptType = rcpt.receiptType
                    )
                    var res = authApi.markChatReceipt(req)
                    if (res is TelefamResult.Failure && res.error is TelefamApiFailure.Unauthorized) {
                        val refreshed = forceRefreshSession(activeSession.sessionToken) ?: return@withLock false
                        activeSession = refreshed
                        req = req.copy(sessionToken = activeSession.sessionToken)
                        res = authApi.markChatReceipt(req)
                    }
                    when (res) {
                        is TelefamResult.Success -> profileDao.deletePendingOp(op.opId)
                        is TelefamResult.Failure -> {
                            allSucceeded = false
                            if (res.error is TelefamApiFailure.NoInternet || res.error is TelefamApiFailure.Unauthorized) {
                                return@withLock false
                            }
                            if (op.attemptCount >= 5) {
                                profileDao.deletePendingOp(op.opId)
                            } else {
                                profileDao.upsertPendingOp(op.copy(attemptCount = op.attemptCount + 1))
                            }
                        }
                    }
                }

                OP_UPDATE_CHAT_PREFS -> {
                    val prefOp = runCatching { pendingPrefsAdapter.fromJson(json) }.getOrNull()
                    if (prefOp == null) {
                        profileDao.deletePendingOp(op.opId)
                        continue
                    }
                    var req = TelefamUpdateChatPrefsRequestDto(
                        sessionToken = activeSession.sessionToken,
                        deviceFingerprintHash = fpHash,
                        peerUserId = prefOp.peerUserId,
                        muteDurationSeconds = prefOp.muteDurationSeconds,
                        disappearingTtlSeconds = prefOp.disappearingTtlSeconds
                    )
                    var res = authApi.updateChatPreferences(req)
                    if (res is TelefamResult.Failure && res.error is TelefamApiFailure.Unauthorized) {
                        val refreshed = forceRefreshSession(activeSession.sessionToken) ?: return@withLock false
                        activeSession = refreshed
                        req = req.copy(sessionToken = activeSession.sessionToken)
                        res = authApi.updateChatPreferences(req)
                    }
                    when (res) {
                        is TelefamResult.Success -> {
                            profileDao.deletePendingOp(op.opId)
                            val conv = profileDao.getConversationOnce(activeSession.userId, res.data.conversationId)
                                ?.let { decryptConversation(it) }
                            if (conv != null) {
                                persistConversation(
                                    activeSession.userId,
                                    conv.copy(
                                        mutedUntilEpochMs = res.data.mutedUntilEpochMs,
                                        disappearingTtlSeconds = res.data.disappearingTtlSeconds
                                    )
                                )
                            }
                        }
                        is TelefamResult.Failure -> {
                            allSucceeded = false
                            if (res.error is TelefamApiFailure.NoInternet || res.error is TelefamApiFailure.Unauthorized) {
                                return@withLock false
                            }
                            if (op.attemptCount >= 5) {
                                profileDao.deletePendingOp(op.opId)
                            } else {
                                profileDao.upsertPendingOp(op.copy(attemptCount = op.attemptCount + 1))
                            }
                        }
                    }
                }
            }
        }
        if (!allSucceeded) {
            scheduleBackgroundSync()
        }
        allSucceeded
    }

    private suspend fun markMessageFailed(
        ownerUserId: String,
        sendOp: TelefamPendingChatSendPayloadDto
    ) {
        val existing = profileDao.getMessageOnce(ownerUserId, sendOp.messageId)?.let { decryptMessage(it) }
        if (existing != null) {
            persistMessage(
                ownerUserId,
                sendOp.recipientUserId,
                existing.copy(deliveryState = TelefamChatDeliveryState.FAILED.name)
            )
            val conv = profileDao.getConversationOnce(ownerUserId, sendOp.conversationId)
                ?.let { decryptConversation(it) }
            if (conv != null && conv.lastMessageSenderId == ownerUserId &&
                conv.lastMessageTimestampMs <= existing.createdAtEpochMs
            ) {
                persistConversation(
                    ownerUserId,
                    conv.copy(lastMessageDeliveryState = TelefamChatDeliveryState.FAILED.name)
                )
            }
        }
    }

    suspend fun clearChatDataForUser(userId: String) {
        profileDao.deleteConversationsForUser(userId)
        profileDao.deleteMessagesForUser(userId)
        profileDao.deleteVerifiedSafetyForUser(userId)
        profileDao.deleteE2eeState(userId)
    }

    private suspend fun decryptWireAndPersist(
        session: TelefamAuthSessionResponseDto,
        fpHash: String,
        wire: TelefamChatMessageWireDto
    ): TelefamChatMessageItem? {
        val raw = signalEngine.decryptIncomingWireMessage(session, fpHash, wire) ?: return null
        val payload = runCatching { payloadAdapter.fromJson(raw.toString(Charsets.UTF_8)) }.getOrNull()
            ?: return null
        val item = TelefamChatMessageItem(
            messageId = wire.messageId,
            conversationId = wire.conversationId,
            senderId = wire.senderId,
            recipientId = wire.recipientId,
            isOutgoing = wire.senderId == session.userId,
            text = TelefamClientProfileSanitizer.sanitizeChatMessageText(payload.text),
            contentKind = payload.contentKind,
            stickerId = payload.stickerId,
            stickerUrl = payload.stickerUrl,
            stickerTitle = payload.stickerTitle,
            stickerEmoji = payload.stickerEmoji,
            linkUrl = payload.linkUrl,
            docName = payload.docName,
            replyToMessageId = payload.replyToMessageId ?: wire.replyToMessageId,
            replyPreviewText = payload.replyPreviewText,
            replySenderName = payload.replySenderName,
            deliveryState = deriveDeliveryState(wire, session.userId),
            disappearingTtlSeconds = wire.disappearingTtlSeconds,
            expiresAtEpochMs = wire.expiresAtEpochMs,
            createdAtEpochMs = wire.createdAtEpochMs,
            deliveredAtEpochMs = wire.deliveredAtEpochMs,
            readAtEpochMs = wire.readAtEpochMs
        )
        val peerId = if (wire.senderId == session.userId) wire.recipientId else wire.senderId
        persistMessage(session.userId, peerId, item)
        return item
    }

    private fun deriveDeliveryState(wire: TelefamChatMessageWireDto, ownerUserId: String): String {
        if (wire.senderId != ownerUserId) return TelefamChatDeliveryState.DELIVERED.name
        return when {
            wire.readAtEpochMs != null -> TelefamChatDeliveryState.READ.name
            wire.deliveredAtEpochMs != null -> TelefamChatDeliveryState.DELIVERED.name
            else -> TelefamChatDeliveryState.SENT.name
        }
    }

    private fun formatMessagePreview(item: TelefamChatMessageItem): String {
        return when (item.contentKind) {
            "STICKER" -> "${item.stickerEmoji.orEmpty().ifBlank { "🌟" }} Sticker"
            "GIF" -> "${item.stickerEmoji.orEmpty().ifBlank { "✨" }} GIF"
            "CLIP" -> "${item.stickerEmoji.orEmpty().ifBlank { "🎬" }} Clip"
            "EMOJI" -> item.stickerEmoji.orEmpty().ifBlank { item.text }
            else -> item.text
        }
    }

    private suspend fun persistConversation(ownerUserId: String, item: TelefamConversationUiItem) {
        val enc = cipherBox.encrypt(convAdapter.toJson(item).toByteArray(Charsets.UTF_8))
        profileDao.upsertConversation(
            TelefamChatConversationEntity(
                ownerUserId = ownerUserId,
                conversationId = item.conversationId,
                peerUserId = item.peerProfile.userId,
                encryptedSummaryJson = enc,
                updatedAtMs = maxOf(item.updatedAtEpochMs, item.lastMessageTimestampMs)
            )
        )
    }

    private suspend fun persistMessage(ownerUserId: String, peerUserId: String, item: TelefamChatMessageItem) {
        val enc = cipherBox.encrypt(msgAdapter.toJson(item).toByteArray(Charsets.UTF_8))
        profileDao.upsertMessage(
            TelefamChatMessageEntity(
                ownerUserId = ownerUserId,
                messageId = item.messageId,
                conversationId = item.conversationId,
                peerUserId = peerUserId,
                encryptedMessageJson = enc,
                contentKind = item.contentKind,
                createdAtMs = item.createdAtEpochMs,
                expiresAtMs = item.expiresAtEpochMs
            )
        )
    }

    private fun decryptConversation(entity: TelefamChatConversationEntity): TelefamConversationUiItem? {
        val bytes = cipherBox.decrypt(entity.encryptedSummaryJson) ?: return null
        return runCatching { convAdapter.fromJson(bytes.toString(Charsets.UTF_8)) }.getOrNull()
    }

    private fun decryptMessage(entity: TelefamChatMessageEntity): TelefamChatMessageItem? {
        val bytes = cipherBox.decrypt(entity.encryptedMessageJson) ?: return null
        return runCatching { msgAdapter.fromJson(bytes.toString(Charsets.UTF_8)) }.getOrNull()
    }

    private suspend fun enqueueChatPendingOp(
        userId: String,
        opPrefix: String,
        opType: String,
        json: String
    ) {
        val enc = cipherBox.encrypt(json.toByteArray(Charsets.UTF_8))
        profileDao.upsertPendingOp(
            TelefamPendingSyncEntity(
                opId = "${opPrefix}_${UUID.randomUUID()}",
                userId = userId,
                opType = opType,
                encryptedPayloadJson = enc,
                createdAtMs = System.currentTimeMillis()
            )
        )
        if (!isNetworkAvailable()) {
            scheduleBackgroundSync()
        }
    }

    private suspend fun ensureValidAccessToken(): TelefamAuthSessionResponseDto? {
        return when (
            val outcome = TelefamSessionRefreshCoordinator.ensureValidAccessToken(
                sessionStorage = sessionStorage,
                authApi = authApi,
                deviceFpHashProvider = deviceFingerprintProvider
            )
        ) {
            is TelefamSessionRefreshOutcome.Valid -> outcome.session
            else -> null
        }
    }

    private suspend fun forceRefreshSession(failedAccessToken: String? = null): TelefamAuthSessionResponseDto? {
        return when (
            val outcome = TelefamSessionRefreshCoordinator.forceRefreshSession(
                sessionStorage = sessionStorage,
                authApi = authApi,
                failedAccessToken = failedAccessToken,
                deviceFpHashProvider = deviceFingerprintProvider
            )
        ) {
            is TelefamSessionRefreshOutcome.Valid -> outcome.session
            else -> null
        }
    }

    companion object {
        const val OP_SEND_CHAT_MSG = "SEND_CHAT_MSG"
        const val OP_SEND_CHAT_RECEIPT = "SEND_CHAT_RECEIPT"
        const val OP_UPDATE_CHAT_PREFS = "UPDATE_CHAT_PREFS"
        private val processChatSyncMutex = Mutex()
    }
}

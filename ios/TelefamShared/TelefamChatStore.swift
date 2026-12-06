import CryptoKit
import Foundation
import Security

private struct TelefamPendingChatSendPayloadDto: Codable, Sendable {
    let messageId: String
    let peerUserId: String
    let contentKind: String
    let payloadJson: String
    let replyToMessageId: String?
}

private struct TelefamPendingChatReceiptPayloadDto: Codable, Sendable {
    let peerUserId: String
    let messageIds: [String]
    let receiptType: String
}

private struct TelefamPendingChatPrefsPayloadDto: Codable, Sendable {
    let peerUserId: String
    let muteDurationSeconds: Int64?
    let disappearingTtlSeconds: Int64?
}

private enum TelefamChatPendingOpKind: String, Codable, Sendable {
    case sendMessage = "SEND_CHAT_MSG"
    case sendReceipt = "SEND_CHAT_RECEIPT"
    case updatePrefs = "UPDATE_CHAT_PREFS"
}

private struct TelefamChatPendingOpRecord: Codable, Sendable {
    let opId: String
    let userId: String
    let kind: TelefamChatPendingOpKind
    let payloadData: Data
    let createdAtMs: Int64
    var attemptCount: Int
}

public actor TelefamChatStore {
    private let keychainService = "com.telefam.tele.app.chat.key"
    private let keychainAccount = "telefam_chat_aes_master_v1"

    private let authApi: TelefamAuthApi
    private let sessionStorage: TelefamSessionStorage
    private let cryptoEngine: TelefamCryptoChatEngine
    private let baseDir: URL
    private let encoder = JSONEncoder()
    private let decoder = JSONDecoder()
    private var cachedMasterKey: SymmetricKey?
    private var isSyncing = false

    public init(
        authApi: TelefamAuthApi = TelefamEncryptedApiClient(),
        sessionStorage: TelefamSessionStorage = TelefamEncryptedSessionStore(),
        cryptoEngine: TelefamCryptoChatEngine? = nil
    ) {
        self.authApi = authApi
        self.sessionStorage = sessionStorage
        self.cryptoEngine = cryptoEngine ?? TelefamCryptoChatEngine(authApi: authApi)
        let appSupport = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask).first
            ?? FileManager.default.temporaryDirectory
        let root = appSupport.appendingPathComponent("TelefamEncryptedChat", isDirectory: true)
        self.baseDir = root
        try? FileManager.default.createDirectory(at: root, withIntermediateDirectories: true)
    }

    public func canonicalConversationId(_ userA: String, _ userB: String) -> String {
        userA <= userB ? "\(userA)::\(userB)" : "\(userB)::\(userA)"
    }

    public func loadCachedConversations(ownerUserId: String) async -> [TelefamConversationUiItem] {
        pruneExpiredMessages(ownerUserId: ownerUserId)
        return readConversations(ownerUserId: ownerUserId)
            .sorted { max($0.updatedAtEpochMs, $0.lastMessageTimestampMs) > max($1.updatedAtEpochMs, $1.lastMessageTimestampMs) }
    }

    public func loadCachedMessages(ownerUserId: String, peerUserId: String) async -> [TelefamChatMessageItem] {
        let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
        return readMessages(ownerUserId: ownerUserId, peerUserId: peerUserId)
            .filter { $0.expiresAtEpochMs == nil || ($0.expiresAtEpochMs ?? 0) > nowMs }
            .sorted { $0.createdAtEpochMs < $1.createdAtEpochMs }
    }

    public func refreshConversations(ownerUserId: String) async -> [TelefamConversationUiItem] {
        pruneExpiredMessages(ownerUserId: ownerUserId)
        guard TelefamNetworkMonitor.shared.isConnected,
              let initialSession = await ensureValidAccessToken() else {
            return await loadCachedConversations(ownerUserId: ownerUserId)
        }

        let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
        let (session, res) = await withAuthRetry(initialSession: initialSession) { sess in
            await authApi.listConversations(
                TelefamListConversationsRequestDto(
                    sessionToken: sess.sessionToken,
                    deviceFingerprintHash: fpHash,
                    cursor: nil,
                    limit: 40
                )
            )
        }

        if case .success(let resp) = res {
            var currentConvs = readConversations(ownerUserId: ownerUserId)
            for summary in resp.items {
                let peerId = summary.peerProfile.userId
                let existing = currentConvs.first { $0.peerProfile.userId == peerId || $0.conversationId == summary.conversationId }
                var previewText = existing?.lastMessagePreview ?? ""
                var contentKind = existing?.lastMessageContentKind ?? "TEXT"
                var deliveryState = existing?.lastMessageDeliveryState ?? TelefamChatDeliveryState.sent.rawValue
                var lastSender = existing?.lastMessageSenderId
                var lastTs = existing?.lastMessageTimestampMs ?? summary.updatedAtEpochMs

                if let wire = summary.lastMessage {
                    var peerMsgs = readMessages(ownerUserId: ownerUserId, peerUserId: peerId)
                    let existingIdx = peerMsgs.firstIndex { $0.messageId == wire.messageId }
                    let resolvedMsg: TelefamChatMessageItem?
                    if let existingIdx {
                        var copy = peerMsgs[existingIdx]
                        copy.deliveryState = deriveDeliveryState(wire: wire, ownerUserId: ownerUserId)
                        copy.deliveredAtEpochMs = wire.deliveredAtEpochMs
                        copy.readAtEpochMs = wire.readAtEpochMs
                        peerMsgs[existingIdx] = copy
                        saveMessages(ownerUserId: ownerUserId, peerUserId: peerId, messages: peerMsgs)
                        resolvedMsg = copy
                    } else if wire.senderId == ownerUserId {
                        resolvedMsg = nil
                    } else if let dec = await decryptWireToItem(session: session, fpHash: fpHash, wire: wire) {
                        peerMsgs.append(dec)
                        saveMessages(ownerUserId: ownerUserId, peerUserId: peerId, messages: peerMsgs)
                        resolvedMsg = dec
                    } else {
                        resolvedMsg = nil
                    }

                    if let resolvedMsg {
                        previewText = formatMessagePreview(resolvedMsg)
                        contentKind = resolvedMsg.contentKind
                        deliveryState = resolvedMsg.deliveryState
                        lastSender = resolvedMsg.senderId
                        lastTs = resolvedMsg.createdAtEpochMs
                    } else if existingIdx == nil && wire.senderId == ownerUserId {
                        lastSender = wire.senderId
                        deliveryState = deriveDeliveryState(wire: wire, ownerUserId: ownerUserId)
                        lastTs = wire.createdAtEpochMs
                    }
                }

                let updatedItem = TelefamConversationUiItem(
                    conversationId: summary.conversationId,
                    peerProfile: summary.peerProfile,
                    peerOnline: summary.peerOnline,
                    peerLastSeenEpochMs: summary.peerLastSeenEpochMs,
                    unreadCount: summary.unreadCount,
                    mutedUntilEpochMs: summary.mutedUntilEpochMs,
                    disappearingTtlSeconds: summary.disappearingTtlSeconds,
                    lastMessagePreview: previewText,
                    lastMessageContentKind: contentKind,
                    lastMessageSenderId: lastSender,
                    lastMessageDeliveryState: deliveryState,
                    lastMessageTimestampMs: lastTs,
                    peerJoinedNotice: summary.peerJoinedNotice && previewText.isEmpty,
                    updatedAtEpochMs: summary.updatedAtEpochMs
                )
                if let idx = currentConvs.firstIndex(where: { $0.peerProfile.userId == peerId || $0.conversationId == summary.conversationId }) {
                    currentConvs[idx] = updatedItem
                } else {
                    currentConvs.append(updatedItem)
                }
            }
            saveConversations(ownerUserId: ownerUserId, list: currentConvs)
        }
        return await loadCachedConversations(ownerUserId: ownerUserId)
    }

    public func refreshConversationMessages(
        ownerUserId: String,
        peerProfile: TelefamContactSummaryDto,
        readReceiptEnabled: Bool
    ) async -> [TelefamChatMessageItem] {
        pruneExpiredMessages(ownerUserId: ownerUserId)
        guard TelefamNetworkMonitor.shared.isConnected,
              let initialSession = await ensureValidAccessToken() else {
            return await loadCachedMessages(ownerUserId: ownerUserId, peerUserId: peerProfile.userId)
        }

        let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
        let (session, res) = await withAuthRetry(initialSession: initialSession) { sess in
            await authApi.listMessages(
                TelefamListMessagesRequestDto(
                    sessionToken: sess.sessionToken,
                    deviceFingerprintHash: fpHash,
                    peerUserId: peerProfile.userId,
                    afterEpochMs: 0,
                    limit: 80
                )
            )
        }

        guard case .success(let resp) = res else {
            return await loadCachedMessages(ownerUserId: ownerUserId, peerUserId: peerProfile.userId)
        }

        var localMsgs = readMessages(ownerUserId: ownerUserId, peerUserId: peerProfile.userId)
        var unreadIncomingIds: [String] = []
        var latestItem: TelefamChatMessageItem?

        for wire in resp.messages {
            if let idx = localMsgs.firstIndex(where: { $0.messageId == wire.messageId }) {
                var copy = localMsgs[idx]
                copy.conversationId = wire.conversationId
                copy.deliveryState = deriveDeliveryState(wire: wire, ownerUserId: ownerUserId)
                copy.deliveredAtEpochMs = wire.deliveredAtEpochMs
                copy.readAtEpochMs = wire.readAtEpochMs
                copy.expiresAtEpochMs = wire.expiresAtEpochMs ?? copy.expiresAtEpochMs
                localMsgs[idx] = copy
                latestItem = copy
                if !copy.isOutgoing && wire.readAtEpochMs == nil {
                    unreadIncomingIds.append(wire.messageId)
                }
            } else if wire.senderId != ownerUserId,
                      let dec = await decryptWireToItem(session: session, fpHash: fpHash, wire: wire) {
                localMsgs.append(dec)
                latestItem = dec
                if wire.readAtEpochMs == nil {
                    unreadIncomingIds.append(wire.messageId)
                }
            }
        }
        saveMessages(ownerUserId: ownerUserId, peerUserId: peerProfile.userId, messages: localMsgs)

        let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
        var convs = readConversations(ownerUserId: ownerUserId)
        let conv = TelefamConversationUiItem(
            conversationId: resp.conversationId,
            peerProfile: resp.peerProfile,
            peerOnline: resp.peerOnline,
            peerLastSeenEpochMs: resp.peerLastSeenEpochMs,
            unreadCount: 0,
            mutedUntilEpochMs: resp.mutedUntilEpochMs,
            disappearingTtlSeconds: resp.disappearingTtlSeconds,
            lastMessagePreview: latestItem.map { formatMessagePreview($0) } ?? "",
            lastMessageContentKind: latestItem?.contentKind ?? "TEXT",
            lastMessageSenderId: latestItem?.senderId,
            lastMessageDeliveryState: latestItem?.deliveryState ?? TelefamChatDeliveryState.sent.rawValue,
            lastMessageTimestampMs: latestItem?.createdAtEpochMs ?? nowMs,
            peerJoinedNotice: latestItem == nil,
            updatedAtEpochMs: nowMs
        )
        if let idx = convs.firstIndex(where: { $0.peerProfile.userId == peerProfile.userId || $0.conversationId == resp.conversationId }) {
            convs[idx] = conv
        } else {
            convs.append(conv)
        }
        saveConversations(ownerUserId: ownerUserId, list: convs)

        if !unreadIncomingIds.isEmpty && readReceiptEnabled {
            await markMessagesReadOfflineFirst(
                ownerUserId: ownerUserId,
                peerUserId: peerProfile.userId,
                messageIds: unreadIncomingIds
            )
        }
        return await loadCachedMessages(ownerUserId: ownerUserId, peerUserId: peerProfile.userId)
    }

    public func handleIncomingWebSocketEvent(
        ownerUserId: String,
        event: TelefamWsServerEventDto,
        activeChatPeerId: String?,
        readReceiptEnabled: Bool
    ) async -> String? {
        switch event.eventType.uppercased() {
        case "MESSAGE":
            guard let wire = event.message, wire.senderId != ownerUserId else { return nil }
            guard let session = await ensureValidAccessToken() else { return nil }
            let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
            guard let decrypted = await decryptWireToItem(session: session, fpHash: fpHash, wire: wire) else {
                return nil
            }
            let peerId = wire.senderId
            var msgs = readMessages(ownerUserId: ownerUserId, peerUserId: peerId)
            if !msgs.contains(where: { $0.messageId == decrypted.messageId }) {
                msgs.append(decrypted)
                saveMessages(ownerUserId: ownerUserId, peerUserId: peerId, messages: msgs)
            }

            var convs = readConversations(ownerUserId: ownerUserId)
            let existing = convs.first { $0.peerProfile.userId == peerId || $0.conversationId == wire.conversationId }
            let isViewingNow = (activeChatPeerId == peerId)
            let nextUnread = isViewingNow ? 0 : ((existing?.unreadCount ?? 0) + 1)
            let peerProfile = existing?.peerProfile ?? TelefamContactSummaryDto(
                userId: peerId,
                displayName: "Telefam User",
                username: "teleuser"
            )
            var updated = existing ?? TelefamConversationUiItem(
                conversationId: wire.conversationId,
                peerProfile: peerProfile
            )
            updated.conversationId = wire.conversationId
            updated.peerOnline = true
            updated.unreadCount = nextUnread
            updated.lastMessagePreview = formatMessagePreview(decrypted)
            updated.lastMessageContentKind = decrypted.contentKind
            updated.lastMessageSenderId = wire.senderId
            updated.lastMessageDeliveryState = decrypted.deliveryState
            updated.lastMessageTimestampMs = wire.createdAtEpochMs
            updated.peerJoinedNotice = false
            updated.updatedAtEpochMs = wire.createdAtEpochMs

            if let idx = convs.firstIndex(where: { $0.peerProfile.userId == peerId || $0.conversationId == wire.conversationId }) {
                convs[idx] = updated
            } else {
                convs.append(updated)
            }
            saveConversations(ownerUserId: ownerUserId, list: convs)

            if isViewingNow && readReceiptEnabled {
                await markMessagesReadOfflineFirst(
                    ownerUserId: ownerUserId,
                    peerUserId: peerId,
                    messageIds: [wire.messageId]
                )
            }
            return peerId

        case "RECEIPT":
            guard let convId = event.conversationId else { return nil }
            let isRead = (event.receiptType ?? "").caseInsensitiveCompare("READ") == .orderedSame
            let ids = Set(event.messageIds ?? [])
            guard !ids.isEmpty else { return nil }
            let ts = event.timestampEpochMs ?? Int64(Date().timeIntervalSince1970 * 1000)

            var convs = readConversations(ownerUserId: ownerUserId)
            guard let cIdx = convs.firstIndex(where: { $0.conversationId == convId || canonicalConversationId(ownerUserId, $0.peerProfile.userId) == convId }) else {
                return nil
            }
            let peerId = convs[cIdx].peerProfile.userId
            var msgs = readMessages(ownerUserId: ownerUserId, peerUserId: peerId)
            for idx in msgs.indices where ids.contains(msgs[idx].messageId) {
                msgs[idx].deliveryState = isRead ? TelefamChatDeliveryState.read.rawValue : TelefamChatDeliveryState.delivered.rawValue
                msgs[idx].deliveredAtEpochMs = msgs[idx].deliveredAtEpochMs ?? ts
                if isRead { msgs[idx].readAtEpochMs = ts }
            }
            saveMessages(ownerUserId: ownerUserId, peerUserId: peerId, messages: msgs)

            if convs[cIdx].lastMessageSenderId == ownerUserId {
                convs[cIdx].lastMessageDeliveryState = isRead
                    ? TelefamChatDeliveryState.read.rawValue
                    : TelefamChatDeliveryState.delivered.rawValue
                saveConversations(ownerUserId: ownerUserId, list: convs)
            }
            return peerId

        case "PRESENCE":
            guard let peerId = event.senderId else { return nil }
            var convs = readConversations(ownerUserId: ownerUserId)
            guard let idx = convs.firstIndex(where: { $0.peerProfile.userId == peerId }) else { return nil }
            convs[idx].peerOnline = (event.isOnline == true)
            convs[idx].peerLastSeenEpochMs = event.lastSeenEpochMs ?? convs[idx].peerLastSeenEpochMs
            saveConversations(ownerUserId: ownerUserId, list: convs)
            return peerId

        default:
            return nil
        }
    }

    public func sendMessageOfflineFirst(
        ownerUserId: String,
        peerProfile: TelefamContactSummaryDto,
        payload: TelefamDecryptedChatPayloadDto
    ) async -> TelefamChatMessageItem {
        let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
        var convs = readConversations(ownerUserId: ownerUserId)
        let existingConv = convs.first { $0.peerProfile.userId == peerProfile.userId }
        let convId = existingConv?.conversationId ?? canonicalConversationId(ownerUserId, peerProfile.userId)
        let ttl = existingConv?.disappearingTtlSeconds ?? 0
        let expiresAt: Int64? = ttl > 0 ? (nowMs + ttl * 1000) : nil
        let clientMessageId = "msg_\(UUID().uuidString.replacingOccurrences(of: "-", with: "").prefix(20).lowercased())"

        let detectedUrl: String? = payload.contentKind == "TEXT"
            ? TelefamClientProfileSanitizer.extractFirstHttpUrl(payload.text)
            : payload.linkUrl
        let normalizedPayload = TelefamDecryptedChatPayloadDto(
            text: payload.text,
            contentKind: payload.contentKind,
            stickerId: payload.stickerId,
            stickerUrl: payload.stickerUrl,
            stickerTitle: payload.stickerTitle,
            stickerEmoji: payload.stickerEmoji,
            linkUrl: detectedUrl,
            docName: payload.docName,
            replyToMessageId: payload.replyToMessageId,
            replyPreviewText: payload.replyPreviewText,
            replySenderName: payload.replySenderName
        )

        let localItem = TelefamChatMessageItem(
            messageId: clientMessageId,
            conversationId: convId,
            senderId: ownerUserId,
            recipientId: peerProfile.userId,
            isOutgoing: true,
            text: normalizedPayload.text,
            contentKind: normalizedPayload.contentKind,
            stickerId: normalizedPayload.stickerId,
            stickerUrl: normalizedPayload.stickerUrl,
            stickerTitle: normalizedPayload.stickerTitle,
            stickerEmoji: normalizedPayload.stickerEmoji,
            linkUrl: normalizedPayload.linkUrl,
            docName: normalizedPayload.docName,
            replyToMessageId: normalizedPayload.replyToMessageId,
            replyPreviewText: normalizedPayload.replyPreviewText,
            replySenderName: normalizedPayload.replySenderName,
            deliveryState: TelefamChatDeliveryState.pending.rawValue,
            disappearingTtlSeconds: ttl,
            expiresAtEpochMs: expiresAt,
            createdAtEpochMs: nowMs
        )

        var msgs = readMessages(ownerUserId: ownerUserId, peerUserId: peerProfile.userId)
        msgs.append(localItem)
        saveMessages(ownerUserId: ownerUserId, peerUserId: peerProfile.userId, messages: msgs)

        var updatedConv = existingConv ?? TelefamConversationUiItem(
            conversationId: convId,
            peerProfile: peerProfile
        )
        updatedConv.unreadCount = 0
        updatedConv.lastMessagePreview = formatMessagePreview(localItem)
        updatedConv.lastMessageContentKind = localItem.contentKind
        updatedConv.lastMessageSenderId = ownerUserId
        updatedConv.lastMessageDeliveryState = TelefamChatDeliveryState.pending.rawValue
        updatedConv.lastMessageTimestampMs = nowMs
        updatedConv.peerJoinedNotice = false
        updatedConv.updatedAtEpochMs = nowMs

        if let idx = convs.firstIndex(where: { $0.peerProfile.userId == peerProfile.userId }) {
            convs[idx] = updatedConv
        } else {
            convs.append(updatedConv)
        }
        saveConversations(ownerUserId: ownerUserId, list: convs)

        if let payloadData = try? encoder.encode(normalizedPayload),
           let payloadJson = String(data: payloadData, encoding: .utf8),
           let opData = try? encoder.encode(
               TelefamPendingChatSendPayloadDto(
                   messageId: clientMessageId,
                   peerUserId: peerProfile.userId,
                   contentKind: normalizedPayload.contentKind,
                   payloadJson: payloadJson,
                   replyToMessageId: normalizedPayload.replyToMessageId
               )
           ) {
            appendPendingOp(TelefamChatPendingOpRecord(
                opId: "cmsg_\(clientMessageId)",
                userId: ownerUserId,
                kind: .sendMessage,
                payloadData: opData,
                createdAtMs: nowMs,
                attemptCount: 0
            ))
        }

        if TelefamNetworkMonitor.shared.isConnected {
            _ = await syncPendingChatOps()
        }
        return readMessages(ownerUserId: ownerUserId, peerUserId: peerProfile.userId)
            .first { $0.messageId == clientMessageId } ?? localItem
    }

    public func retryFailedMessage(
        ownerUserId: String,
        peerProfile: TelefamContactSummaryDto,
        messageId: String
    ) async {
        var msgs = readMessages(ownerUserId: ownerUserId, peerUserId: peerProfile.userId)
        guard let idx = msgs.firstIndex(where: { $0.messageId == messageId }),
              msgs[idx].isOutgoing else {
            return
        }
        msgs[idx].deliveryState = TelefamChatDeliveryState.pending.rawValue
        let item = msgs[idx]
        saveMessages(ownerUserId: ownerUserId, peerUserId: peerProfile.userId, messages: msgs)

        var convs = readConversations(ownerUserId: ownerUserId)
        if let cIdx = convs.firstIndex(where: { $0.peerProfile.userId == peerProfile.userId }),
           convs[cIdx].lastMessageSenderId == ownerUserId,
           convs[cIdx].lastMessageTimestampMs <= item.createdAtEpochMs {
            convs[cIdx].lastMessageDeliveryState = TelefamChatDeliveryState.pending.rawValue
            saveConversations(ownerUserId: ownerUserId, list: convs)
        }

        let payload = TelefamDecryptedChatPayloadDto(
            text: item.text,
            contentKind: item.contentKind,
            stickerId: item.stickerId,
            stickerUrl: item.stickerUrl,
            stickerTitle: item.stickerTitle,
            stickerEmoji: item.stickerEmoji,
            linkUrl: item.linkUrl,
            docName: item.docName,
            replyToMessageId: item.replyToMessageId,
            replyPreviewText: item.replyPreviewText,
            replySenderName: item.replySenderName
        )
        if let payloadData = try? encoder.encode(payload),
           let payloadJson = String(data: payloadData, encoding: .utf8),
           let opData = try? encoder.encode(
               TelefamPendingChatSendPayloadDto(
                   messageId: item.messageId,
                   peerUserId: peerProfile.userId,
                   contentKind: item.contentKind,
                   payloadJson: payloadJson,
                   replyToMessageId: item.replyToMessageId
               )
           ) {
            appendPendingOp(TelefamChatPendingOpRecord(
                opId: "cmsg_\(item.messageId)",
                userId: ownerUserId,
                kind: .sendMessage,
                payloadData: opData,
                createdAtMs: Int64(Date().timeIntervalSince1970 * 1000),
                attemptCount: 0
            ))
        }
        if TelefamNetworkMonitor.shared.isConnected {
            _ = await syncPendingChatOps()
        }
    }

    public func markMessagesReadOfflineFirst(
        ownerUserId: String,
        peerUserId: String,
        messageIds: [String]
    ) async {
        let distinct = Array(Set(messageIds))
        guard !distinct.isEmpty else { return }

        var convs = readConversations(ownerUserId: ownerUserId)
        if let idx = convs.firstIndex(where: { $0.peerProfile.userId == peerUserId }), convs[idx].unreadCount > 0 {
            convs[idx].unreadCount = 0
            saveConversations(ownerUserId: ownerUserId, list: convs)
        }
        if let opData = try? encoder.encode(
            TelefamPendingChatReceiptPayloadDto(peerUserId: peerUserId, messageIds: distinct, receiptType: "READ")
        ) {
            appendPendingOp(TelefamChatPendingOpRecord(
                opId: "crcpt_\(UUID().uuidString.prefix(12).lowercased())",
                userId: ownerUserId,
                kind: .sendReceipt,
                payloadData: opData,
                createdAtMs: Int64(Date().timeIntervalSince1970 * 1000),
                attemptCount: 0
            ))
        }
        if TelefamNetworkMonitor.shared.isConnected {
            _ = await syncPendingChatOps()
        }
    }

    public func updateChatPreferencesOfflineFirst(
        ownerUserId: String,
        peerProfile: TelefamContactSummaryDto,
        muteDurationSeconds: Int64? = nil,
        disappearingTtlSeconds: Int64? = nil
    ) async {
        let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
        var convs = readConversations(ownerUserId: ownerUserId)
        let idx = convs.firstIndex { $0.peerProfile.userId == peerProfile.userId }
        var conv = idx.map { convs[$0] } ?? TelefamConversationUiItem(
            conversationId: canonicalConversationId(ownerUserId, peerProfile.userId),
            peerProfile: peerProfile
        )

        if let muteDurationSeconds {
            if muteDurationSeconds <= 0 {
                conv.mutedUntilEpochMs = 0
            } else if muteDurationSeconds >= 315_360_000 {
                conv.mutedUntilEpochMs = Int64.max / 2
            } else {
                conv.mutedUntilEpochMs = nowMs + muteDurationSeconds * 1000
            }
        }
        if let disappearingTtlSeconds {
            conv.disappearingTtlSeconds = TelefamClientProfileSanitizer.sanitizeDisappearingTtl(disappearingTtlSeconds)
        }
        conv.updatedAtEpochMs = nowMs

        if let idx {
            convs[idx] = conv
        } else {
            convs.append(conv)
        }
        saveConversations(ownerUserId: ownerUserId, list: convs)

        if let opData = try? encoder.encode(
            TelefamPendingChatPrefsPayloadDto(
                peerUserId: peerProfile.userId,
                muteDurationSeconds: muteDurationSeconds,
                disappearingTtlSeconds: disappearingTtlSeconds
            )
        ) {
            appendPendingOp(TelefamChatPendingOpRecord(
                opId: "cpref_\(peerProfile.userId)",
                userId: ownerUserId,
                kind: .updatePrefs,
                payloadData: opData,
                createdAtMs: nowMs,
                attemptCount: 0
            ))
        }
        if TelefamNetworkMonitor.shared.isConnected {
            _ = await syncPendingChatOps()
        }
    }

    public func listMediaLinksDocsLocal(ownerUserId: String, peerUserId: String) async -> [TelefamChatMessageItem] {
        let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
        return readMessages(ownerUserId: ownerUserId, peerUserId: peerUserId)
            .filter { $0.expiresAtEpochMs == nil || ($0.expiresAtEpochMs ?? 0) > nowMs }
            .filter {
                ["STICKER", "GIF", "CLIP", "DOC"].contains($0.contentKind)
                || !($0.linkUrl ?? "").isEmpty
            }
            .sorted { $0.createdAtEpochMs > $1.createdAtEpochMs }
    }

    public func syncPendingChatOps() async -> Bool {
        guard !isSyncing else { return true }
        isSyncing = true
        defer { isSyncing = false }

        var ops = loadPendingOps()
        guard !ops.isEmpty else { return true }
        guard TelefamNetworkMonitor.shared.isConnected else { return false }
        guard var activeSession = await ensureValidAccessToken() else { return false }

        let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
        _ = await cryptoEngine.ensureInitializedAndBackedUp(session: activeSession, deviceFpHash: fpHash)
        var allSucceeded = true

        for idx in ops.indices {
            var op = ops[idx]
            if op.userId != activeSession.userId { continue }

            switch op.kind {
            case .sendMessage:
                guard let sendOp = try? decoder.decode(TelefamPendingChatSendPayloadDto.self, from: op.payloadData),
                      let plaintext = sendOp.payloadJson.data(using: .utf8) else {
                    removePendingOp(opId: op.opId)
                    continue
                }
                let (nextSess1, encRes) = await withAuthRetry(initialSession: activeSession) { sess in
                    await cryptoEngine.encryptPayloadForPeer(
                        session: sess,
                        deviceFpHash: fpHash,
                        peerUserId: sendOp.recipientUserIdOrPeer,
                        plaintext: plaintext
                    )
                }
                activeSession = nextSess1

                switch encRes {
                case .failure(let err):
                    allSucceeded = false
                    if case .noInternet = err { return false }
                    if case .unauthorized = err { return false }
                    op.attemptCount += 1
                    if op.attemptCount >= 5 {
                        removePendingOp(opId: op.opId)
                        markMessageFailed(ownerUserId: activeSession.userId, peerUserId: sendOp.peerUserId, messageId: sendOp.messageId)
                    } else {
                        updatePendingOpAttempt(opId: op.opId, attemptCount: op.attemptCount)
                    }

                case .success(let envelope):
                    let (nextSess2, apiRes) = await withAuthRetry(initialSession: activeSession) { sess in
                        await authApi.sendChatMessage(
                            TelefamSendChatMessageRequestDto(
                                sessionToken: sess.sessionToken,
                                deviceFingerprintHash: fpHash,
                                clientMessageId: sendOp.messageId,
                                recipientUserId: sendOp.peerUserId,
                                ciphertextType: envelope.ciphertextType,
                                ciphertextB64: envelope.ciphertextB64,
                                senderDeviceId: envelope.senderDeviceId,
                                replyToMessageId: sendOp.replyToMessageId,
                                contentKind: sendOp.contentKind
                            )
                        )
                    }
                    activeSession = nextSess2

                    switch apiRes {
                    case .success(let wire):
                        removePendingOp(opId: op.opId)
                        var msgs = readMessages(ownerUserId: activeSession.userId, peerUserId: sendOp.peerUserId)
                        if let mIdx = msgs.firstIndex(where: { $0.messageId == sendOp.messageId }) {
                            msgs[mIdx].conversationId = wire.conversationId
                            msgs[mIdx].deliveryState = TelefamChatDeliveryState.sent.rawValue
                            msgs[mIdx].expiresAtEpochMs = wire.expiresAtEpochMs ?? msgs[mIdx].expiresAtEpochMs
                            saveMessages(ownerUserId: activeSession.userId, peerUserId: sendOp.peerUserId, messages: msgs)
                        }
                        var convs = readConversations(ownerUserId: activeSession.userId)
                        if let cIdx = convs.firstIndex(where: { $0.peerProfile.userId == sendOp.peerUserId }) {
                            convs[cIdx].conversationId = wire.conversationId
                            convs[cIdx].lastMessageDeliveryState = TelefamChatDeliveryState.sent.rawValue
                            convs[cIdx].updatedAtEpochMs = wire.createdAtEpochMs
                            saveConversations(ownerUserId: activeSession.userId, list: convs)
                        }

                    case .failure(let err):
                        allSucceeded = false
                        if case .noInternet = err { return false }
                        if case .unauthorized = err { return false }
                        op.attemptCount += 1
                        if op.attemptCount >= 5 {
                            removePendingOp(opId: op.opId)
                            markMessageFailed(ownerUserId: activeSession.userId, peerUserId: sendOp.peerUserId, messageId: sendOp.messageId)
                        } else {
                            updatePendingOpAttempt(opId: op.opId, attemptCount: op.attemptCount)
                        }
                    }
                }

            case .sendReceipt:
                guard let rcpt = try? decoder.decode(TelefamPendingChatReceiptPayloadDto.self, from: op.payloadData) else {
                    removePendingOp(opId: op.opId)
                    continue
                }
                let (nextSess, res) = await withAuthRetry(initialSession: activeSession) { sess in
                    await authApi.sendChatReceipt(
                        TelefamChatReceiptRequestDto(
                            sessionToken: sess.sessionToken,
                            deviceFingerprintHash: fpHash,
                            peerUserId: rcpt.peerUserId,
                            messageIds: rcpt.messageIds,
                            receiptType: rcpt.receiptType
                        )
                    )
                }
                activeSession = nextSess
                switch res {
                case .success:
                    removePendingOp(opId: op.opId)
                case .failure(let err):
                    allSucceeded = false
                    if case .noInternet = err { return false }
                    if case .unauthorized = err { return false }
                    op.attemptCount += 1
                    if op.attemptCount >= 5 {
                        removePendingOp(opId: op.opId)
                    } else {
                        updatePendingOpAttempt(opId: op.opId, attemptCount: op.attemptCount)
                    }
                }

            case .updatePrefs:
                guard let pref = try? decoder.decode(TelefamPendingChatPrefsPayloadDto.self, from: op.payloadData) else {
                    removePendingOp(opId: op.opId)
                    continue
                }
                let (nextSess, res) = await withAuthRetry(initialSession: activeSession) { sess in
                    await authApi.updateChatPreferences(
                        TelefamUpdateChatPrefsRequestDto(
                            sessionToken: sess.sessionToken,
                            deviceFingerprintHash: fpHash,
                            peerUserId: pref.peerUserId,
                            muteDurationSeconds: pref.muteDurationSeconds,
                            disappearingTtlSeconds: pref.disappearingTtlSeconds
                        )
                    )
                }
                activeSession = nextSess
                switch res {
                case .success(let resp):
                    removePendingOp(opId: op.opId)
                    var convs = readConversations(ownerUserId: activeSession.userId)
                    if let cIdx = convs.firstIndex(where: { $0.peerProfile.userId == pref.peerUserId }) {
                        convs[cIdx].mutedUntilEpochMs = resp.mutedUntilEpochMs
                        convs[cIdx].disappearingTtlSeconds = resp.disappearingTtlSeconds
                        saveConversations(ownerUserId: activeSession.userId, list: convs)
                    }
                case .failure(let err):
                    allSucceeded = false
                    if case .noInternet = err { return false }
                    if case .unauthorized = err { return false }
                    op.attemptCount += 1
                    if op.attemptCount >= 5 {
                        removePendingOp(opId: op.opId)
                    } else {
                        updatePendingOpAttempt(opId: op.opId, attemptCount: op.attemptCount)
                    }
                }
            }
        }
        return allSucceeded
    }

    public func clearChatCache(ownerUserId: String) async {
        await cryptoEngine.clearState(userId: ownerUserId)
        let remainingOps = loadPendingOps().filter { $0.userId != ownerUserId }
        savePendingOps(remainingOps)
        guard let key = sanitizeFileKey(ownerUserId) else { return }
        try? FileManager.default.removeItem(at: baseDir.appendingPathComponent("convs_\(key).enc"))
        let prefix = "msgs_\(key)_"
        if let files = try? FileManager.default.contentsOfDirectory(at: baseDir, includingPropertiesForKeys: nil) {
            for f in files where f.lastPathComponent.hasPrefix(prefix) {
                try? FileManager.default.removeItem(at: f)
            }
        }
    }

    // MARK: - Private Helpers

    private func decryptWireToItem(
        session: TelefamAuthSessionResponseDto,
        fpHash: String,
        wire: TelefamChatMessageWireDto
    ) async -> TelefamChatMessageItem? {
        guard let plainData = await cryptoEngine.decryptIncomingWireMessage(
            session: session,
            deviceFpHash: fpHash,
            wire: wire
        ), let payload = try? decoder.decode(TelefamDecryptedChatPayloadDto.self, from: plainData) else {
            return nil
        }
        return TelefamChatMessageItem(
            messageId: wire.messageId,
            conversationId: wire.conversationId,
            senderId: wire.senderId,
            recipientId: wire.recipientId,
            isOutgoing: wire.senderId == session.userId,
            text: payload.text,
            contentKind: payload.contentKind,
            stickerId: payload.stickerId,
            stickerUrl: payload.stickerUrl,
            stickerTitle: payload.stickerTitle,
            stickerEmoji: payload.stickerEmoji,
            linkUrl: payload.linkUrl,
            docName: payload.docName,
            replyToMessageId: payload.replyToMessageId ?? wire.replyToMessageId,
            replyPreviewText: payload.replyPreviewText,
            replySenderName: payload.replySenderName,
            deliveryState: deriveDeliveryState(wire: wire, ownerUserId: session.userId),
            disappearingTtlSeconds: wire.disappearingTtlSeconds,
            expiresAtEpochMs: wire.expiresAtEpochMs,
            createdAtEpochMs: wire.createdAtEpochMs,
            deliveredAtEpochMs: wire.deliveredAtEpochMs,
            readAtEpochMs: wire.readAtEpochMs
        )
    }

    private func deriveDeliveryState(wire: TelefamChatMessageWireDto, ownerUserId: String) -> String {
        if wire.senderId != ownerUserId {
            return wire.readAtEpochMs != nil
                ? TelefamChatDeliveryState.read.rawValue
                : TelefamChatDeliveryState.delivered.rawValue
        }
        if wire.readAtEpochMs != nil { return TelefamChatDeliveryState.read.rawValue }
        if wire.deliveredAtEpochMs != nil { return TelefamChatDeliveryState.delivered.rawValue }
        return TelefamChatDeliveryState.sent.rawValue
    }

    private func formatMessagePreview(_ item: TelefamChatMessageItem) -> String {
        switch item.contentKind {
        case "STICKER": return item.stickerEmoji ?? item.stickerTitle ?? "Sticker"
        case "GIF": return "GIF"
        case "CLIP": return item.stickerTitle ?? "Clip"
        case "EMOJI": return item.stickerEmoji ?? item.text
        case "DOC": return item.docName ?? "Document"
        default: return item.text
        }
    }

    private func markMessageFailed(ownerUserId: String, peerUserId: String, messageId: String) {
        var msgs = readMessages(ownerUserId: ownerUserId, peerUserId: peerUserId)
        if let idx = msgs.firstIndex(where: { $0.messageId == messageId }) {
            msgs[idx].deliveryState = TelefamChatDeliveryState.failed.rawValue
            saveMessages(ownerUserId: ownerUserId, peerUserId: peerUserId, messages: msgs)
        }
        var convs = readConversations(ownerUserId: ownerUserId)
        if let cIdx = convs.firstIndex(where: { $0.peerProfile.userId == peerUserId }),
           convs[cIdx].lastMessageSenderId == ownerUserId {
            convs[cIdx].lastMessageDeliveryState = TelefamChatDeliveryState.failed.rawValue
            saveConversations(ownerUserId: ownerUserId, list: convs)
        }
    }

    private func pruneExpiredMessages(ownerUserId: String) {
        let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
        let convs = readConversations(ownerUserId: ownerUserId)
        for conv in convs {
            let msgs = readMessages(ownerUserId: ownerUserId, peerUserId: conv.peerProfile.userId)
            let filtered = msgs.filter { $0.expiresAtEpochMs == nil || ($0.expiresAtEpochMs ?? 0) > nowMs }
            if filtered.count != msgs.count {
                saveMessages(ownerUserId: ownerUserId, peerUserId: conv.peerProfile.userId, messages: filtered)
            }
        }
    }

    private func withAuthRetry<T>(
        initialSession: TelefamAuthSessionResponseDto,
        execute: (TelefamAuthSessionResponseDto) async -> Result<T, TelefamApiFailure>
    ) async -> (session: TelefamAuthSessionResponseDto, result: Result<T, TelefamApiFailure>) {
        let first = await execute(initialSession)
        if case .failure(.unauthorized) = first,
           let refreshed = await forceRefreshSession(failedAccessToken: initialSession.sessionToken) {
            let second = await execute(refreshed)
            return (refreshed, second)
        }
        return (initialSession, first)
    }

    private func ensureValidAccessToken() async -> TelefamAuthSessionResponseDto? {
        let outcome = await TelefamSessionRefreshCoordinator.shared.ensureValidAccessToken(
            sessionStorage: sessionStorage,
            authApi: authApi
        )
        if case .valid(let active) = outcome {
            return active
        }
        return nil
    }

    private func forceRefreshSession(failedAccessToken: String? = nil) async -> TelefamAuthSessionResponseDto? {
        let outcome = await TelefamSessionRefreshCoordinator.shared.forceRefreshSession(
            sessionStorage: sessionStorage,
            authApi: authApi,
            failedAccessToken: failedAccessToken
        )
        if case .valid(let active) = outcome {
            return active
        }
        return nil
    }

    // MARK: - AES-256-GCM Encrypted Chat Files

    private func getOrCreateMasterKey() -> SymmetricKey {
        if let cachedMasterKey { return cachedMasterKey }
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: keychainService,
            kSecAttrAccount as String: keychainAccount,
            kSecReturnData as String: true,
            kSecMatchLimit as String: kSecMatchLimitOne
        ]
        var item: CFTypeRef?
        if SecItemCopyMatching(query as CFDictionary, &item) == errSecSuccess,
           let raw = item as? Data,
           raw.count == 32 {
            let key = SymmetricKey(data: raw)
            cachedMasterKey = key
            return key
        }
        let fresh = SymmetricKey(size: .bits256)
        let raw = fresh.withUnsafeBytes { Data($0) }
        var addQuery: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: keychainService,
            kSecAttrAccount as String: keychainAccount,
            kSecValueData as String: raw,
            kSecAttrAccessible as String: kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
        ]
        let status = SecItemAdd(addQuery as CFDictionary, nil)
        if status == errSecDuplicateItem {
            _ = SecItemDelete(addQuery as CFDictionary)
            addQuery[kSecValueData as String] = raw
            _ = SecItemAdd(addQuery as CFDictionary, nil)
        }
        cachedMasterKey = fresh
        return fresh
    }

    private func writeEncryptedFile(_ data: Data, to url: URL) {
        let key = getOrCreateMasterKey()
        guard let sealed = try? AES.GCM.seal(data, using: key),
              let combined = sealed.combined else { return }
        try? combined.write(to: url, options: [.atomic, .completeFileProtection])
    }

    private func readDecryptedFile(at url: URL) -> Data? {
        guard let combined = try? Data(contentsOf: url),
              let box = try? AES.GCM.SealedBox(combined: combined) else {
            return nil
        }
        let key = getOrCreateMasterKey()
        return try? AES.GCM.open(box, using: key)
    }

    private func readConversations(ownerUserId: String) -> [TelefamConversationUiItem] {
        guard let key = sanitizeFileKey(ownerUserId),
              let data = readDecryptedFile(at: baseDir.appendingPathComponent("convs_\(key).enc")),
              let list = try? decoder.decode([TelefamConversationUiItem].self, from: data) else {
            return []
        }
        return list
    }

    private func saveConversations(ownerUserId: String, list: [TelefamConversationUiItem]) {
        guard let key = sanitizeFileKey(ownerUserId),
              let data = try? encoder.encode(list) else { return }
        writeEncryptedFile(data, to: baseDir.appendingPathComponent("convs_\(key).enc"))
    }

    private func readMessages(ownerUserId: String, peerUserId: String) -> [TelefamChatMessageItem] {
        guard let k1 = sanitizeFileKey(ownerUserId),
              let k2 = sanitizeFileKey(peerUserId),
              let data = readDecryptedFile(at: baseDir.appendingPathComponent("msgs_\(k1)_\(k2).enc")),
              let list = try? decoder.decode([TelefamChatMessageItem].self, from: data) else {
            return []
        }
        return list
    }

    private func saveMessages(ownerUserId: String, peerUserId: String, messages: [TelefamChatMessageItem]) {
        guard let k1 = sanitizeFileKey(ownerUserId),
              let k2 = sanitizeFileKey(peerUserId),
              let data = try? encoder.encode(messages) else { return }
        writeEncryptedFile(data, to: baseDir.appendingPathComponent("msgs_\(k1)_\(k2).enc"))
    }

    private func loadPendingOps() -> [TelefamChatPendingOpRecord] {
        guard let data = readDecryptedFile(at: baseDir.appendingPathComponent("chat_pending_ops.enc")),
              let ops = try? decoder.decode([TelefamChatPendingOpRecord].self, from: data) else {
            return []
        }
        return ops
    }

    private func savePendingOps(_ ops: [TelefamChatPendingOpRecord]) {
        guard let data = try? encoder.encode(ops) else { return }
        writeEncryptedFile(data, to: baseDir.appendingPathComponent("chat_pending_ops.enc"))
    }

    private func appendPendingOp(_ op: TelefamChatPendingOpRecord) {
        var ops = loadPendingOps()
        ops.removeAll { $0.opId == op.opId }
        ops.append(op)
        savePendingOps(ops)
    }

    private func removePendingOp(opId: String) {
        let filtered = loadPendingOps().filter { $0.opId != opId }
        savePendingOps(filtered)
    }

    private func updatePendingOpAttempt(opId: String, attemptCount: Int) {
        var current = loadPendingOps()
        if let idx = current.firstIndex(where: { $0.opId == opId }) {
            current[idx].attemptCount = attemptCount
            savePendingOps(current)
        }
    }

    private func sanitizeFileKey(_ raw: String) -> String? {
        let trimmed = raw.trimmingCharacters(in: .whitespacesAndNewlines)
        guard trimmed.count >= 3, trimmed.count <= 96,
              trimmed.range(of: "^[a-zA-Z0-9._-]+$", options: .regularExpression) != nil else {
            return nil
        }
        return trimmed
    }
}

private extension TelefamPendingChatSendPayloadDto {
    var recipientUserIdOrPeer: String { peerUserId }
}

public actor TelefamStickerStore {
    private let keychainService = "com.telefam.tele.app.stickers.key"
    private let keychainAccount = "telefam_stickers_aes_master_v1"
    private static let atlasBase = "https://open-mood-sticker-atlas.lovable.app"

    private let authApi: TelefamAuthApi
    private let baseDir: URL
    private let mediaDir: URL
    private let encoder = JSONEncoder()
    private let decoder = JSONDecoder()
    private var cachedMasterKey: SymmetricKey?

    public init(authApi: TelefamAuthApi = TelefamEncryptedApiClient()) {
        self.authApi = authApi
        let appSupport = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask).first
            ?? FileManager.default.temporaryDirectory
        let root = appSupport.appendingPathComponent("TelefamEncryptedStickers", isDirectory: true)
        self.baseDir = root
        self.mediaDir = root.appendingPathComponent("Media", isDirectory: true)
        try? FileManager.default.createDirectory(at: root, withIntermediateDirectories: true)
        try? FileManager.default.createDirectory(at: mediaDir, withIntermediateDirectories: true)
    }

    public func prefetchDefaultStickersSilently(session: TelefamAuthSessionResponseDto, deviceFpHash: String) async {
        let categories = ["STICKER", "GIF", "CLIP", "EMOJI"]
        if readCachedCatalog().isEmpty {
            saveCachedCatalog(Self.fallbackBuiltinStickers())
        }
        guard TelefamNetworkMonitor.shared.isConnected else { return }

        for cat in categories {
            if let catalog = await fetchBackendOrDirectAtlas(
                session: session,
                deviceFpHash: deviceFpHash,
                category: cat,
                query: "",
                cursor: nil,
                limit: 24
            ), !catalog.items.isEmpty {
                upsertCatalogItems(catalog.items)
                await downloadBatchConcurrently(Array(catalog.items.prefix(24)))
            }
        }
    }

    public func loadCatalogPage(
        session: TelefamAuthSessionResponseDto?,
        deviceFpHash: String,
        category: String,
        query: String,
        cursor: String?,
        limit: Int = 24
    ) async -> TelefamStickerCatalogResponseDto {
        let cleanCat = category.trimmingCharacters(in: .whitespacesAndNewlines).uppercased()
        let cleanQuery = query.trimmingCharacters(in: .whitespacesAndNewlines)

        if TelefamNetworkMonitor.shared.isConnected,
           let remote = await fetchBackendOrDirectAtlas(
               session: session,
               deviceFpHash: deviceFpHash,
               category: cleanCat,
               query: cleanQuery,
               cursor: cursor,
               limit: limit
           ),
           (!remote.items.isEmpty || !cleanQuery.isEmpty) {
            if cleanQuery.isEmpty && cursor == nil && !remote.items.isEmpty {
                upsertCatalogItems(remote.items)
            }
            return remote
        }

        let source = readCachedCatalog().isEmpty ? Self.fallbackBuiltinStickers() : readCachedCatalog()
        let byCategory = source.filter { $0.category == cleanCat }
        let qLower = cleanQuery.lowercased()
        let filtered = qLower.isEmpty ? byCategory : byCategory.filter {
            $0.title.lowercased().contains(qLower)
                || $0.mood.lowercased().contains(qLower)
                || $0.emoji.contains(cleanQuery)
        }
        let offset = max(0, Int(cursor ?? "0") ?? 0)
        let page = Array(filtered.dropFirst(offset).prefix(limit))
        let hasMore = (offset + page.count) < filtered.count
        return TelefamStickerCatalogResponseDto(
            items: page,
            nextCursor: hasMore ? String(offset + page.count) : nil,
            hasMore: hasMore,
            totalCount: filtered.count,
            sourceUrl: Self.atlasBase
        )
    }

    public func loadOrFetchStickerBytes(item: TelefamStickerItemDto) async -> Data? {
        let key = cacheKeyFor(item)
        if let local = readEncryptedMedia(key: key) {
            return local
        }
        guard TelefamNetworkMonitor.shared.isConnected else { return nil }
        var bytes = await authApi.downloadAssetBytes(urlString: item.mediaUrl)
        if bytes == nil && !item.previewUrl.isEmpty && item.previewUrl != item.mediaUrl {
            bytes = await authApi.downloadAssetBytes(urlString: item.previewUrl)
        }
        guard let fetched = bytes else { return nil }
        writeEncryptedMedia(key: key, bytes: fetched)
        return fetched
    }

    public func loadCachedBytesIfPresent(stickerId: String, mediaUrl: String) async -> Data? {
        let digest = TelefamNativeBridge.computeStickerCacheDigest(stickerId: stickerId, mediaUrl: mediaUrl)
        return readEncryptedMedia(key: "stk_\(digest)")
    }

    private func downloadBatchConcurrently(_ items: [TelefamStickerItemDto]) async {
        await withTaskGroup(of: Void.self) { group in
            for item in items {
                let key = cacheKeyFor(item)
                let path = mediaDir.appendingPathComponent("\(key).enc").path
                if FileManager.default.fileExists(atPath: path) { continue }
                group.addTask { [authApi] in
                    var data = await authApi.downloadAssetBytes(urlString: item.mediaUrl)
                    if data == nil && !item.previewUrl.isEmpty && item.previewUrl != item.mediaUrl {
                        data = await authApi.downloadAssetBytes(urlString: item.previewUrl)
                    }
                    if let fetched = data {
                        await self.storeDownloadedSticker(key: key, bytes: fetched)
                    }
                }
            }
        }
    }

    private func storeDownloadedSticker(key: String, bytes: Data) {
        writeEncryptedMedia(key: key, bytes: bytes)
    }

    private func fetchBackendOrDirectAtlas(
        session: TelefamAuthSessionResponseDto?,
        deviceFpHash: String,
        category: String,
        query: String,
        cursor: String?,
        limit: Int
    ) async -> TelefamStickerCatalogResponseDto? {
        if let session {
            let res = await authApi.queryStickerCatalog(
                TelefamStickerCatalogRequestDto(
                    sessionToken: session.sessionToken,
                    deviceFingerprintHash: deviceFpHash,
                    category: category,
                    query: query,
                    cursor: cursor,
                    limit: limit
                )
            )
            if case .success(let remote) = res,
               (!remote.items.isEmpty || !query.isEmpty) {
                return remote
            }
        }
        return await fetchDirectAtlasCatalog(category: category, query: query, cursor: cursor, limit: limit)
    }

    private func fetchDirectAtlasCatalog(
        category: String,
        query: String,
        cursor: String?,
        limit: Int
    ) async -> TelefamStickerCatalogResponseDto? {
        let apiType: String
        switch category.uppercased() {
        case "GIF": apiType = "gifs"
        case "CLIP": apiType = "clips"
        case "EMOJI": apiType = "emojis"
        default: apiType = "stickers"
        }
        let page = max(1, Int(cursor ?? "1") ?? 1)
        let perPage = max(1, min(50, limit))
        var comps = URLComponents(string: "\(Self.atlasBase)/api/public/search")
        var queryItems = [
            URLQueryItem(name: "type", value: apiType),
            URLQueryItem(name: "page", value: String(page)),
            URLQueryItem(name: "per_page", value: String(perPage))
        ]
        if !query.isEmpty {
            queryItems.append(URLQueryItem(name: "q", value: query))
        }
        comps?.queryItems = queryItems
        guard let url = comps?.url,
              let data = await authApi.downloadAssetBytes(urlString: url.absoluteString),
              let json = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
              let rawItems = json["items"] as? [[String: Any]] else {
            return nil
        }

        let hasNext = (json["has_next"] as? Bool) ?? false
        let respPage = (json["page"] as? Int) ?? page
        var parsed: [TelefamStickerItemDto] = []
        for (idx, obj) in rawItems.enumerated() {
            let id = (obj["id"] as? String)?.isEmpty == false ? (obj["id"] as! String) : "atlas_\(respPage)_\(idx)"
            let title = (obj["title"] as? String)?.isEmpty == false ? (obj["title"] as! String) : "Mood Sticker"
            let rawType = (obj["type"] as? String)?.lowercased() ?? ""
            let mappedCat: String
            switch rawType {
            case "gifs", "gif": mappedCat = "GIF"
            case "clips", "clip": mappedCat = "CLIP"
            case "emojis", "emoji": mappedCat = "EMOJI"
            default: mappedCat = (category == "ALL") ? "STICKER" : category
            }
            let preview = (obj["preview"] as? String)?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
            let download = (obj["download"] as? String)?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
            let ext = (obj["ext"] as? String)?.lowercased() ?? ""
            let mediaUrl: String
            if mappedCat == "CLIP" && !preview.isEmpty {
                mediaUrl = preview
            } else if ext == "mp4" && !preview.isEmpty {
                mediaUrl = preview
            } else if !download.isEmpty && !download.lowercased().hasSuffix(".mp4") {
                mediaUrl = download
            } else if !preview.isEmpty {
                mediaUrl = preview
            } else {
                mediaUrl = download
            }
            guard !mediaUrl.isEmpty else { continue }
            let emoji = mappedCat == "GIF" ? "✨" : (mappedCat == "CLIP" ? "🎬" : (mappedCat == "EMOJI" ? "😊" : "🌟"))
            let digest = TelefamNativeBridge.computeStickerCacheDigest(stickerId: id, mediaUrl: mediaUrl)
            parsed.append(
                TelefamStickerItemDto(
                    stickerId: id,
                    category: mappedCat,
                    title: String(title.prefix(40)),
                    mood: "mood",
                    emoji: emoji,
                    mediaUrl: mediaUrl,
                    previewUrl: preview.isEmpty ? mediaUrl : preview,
                    animated: true,
                    transparentBg: true,
                    cacheDigest: digest
                )
            )
        }
        return TelefamStickerCatalogResponseDto(
            items: parsed,
            nextCursor: (hasNext && !parsed.isEmpty) ? String(respPage + 1) : nil,
            hasMore: hasNext && !parsed.isEmpty,
            totalCount: parsed.count,
            sourceUrl: Self.atlasBase
        )
    }

    public func clearStickerCache() async {
        if let files = try? FileManager.default.contentsOfDirectory(at: mediaDir, includingPropertiesForKeys: nil) {
            for f in files { try? FileManager.default.removeItem(at: f) }
        }
        try? FileManager.default.removeItem(at: baseDir.appendingPathComponent("catalog.enc"))
    }

    private func cacheKeyFor(_ item: TelefamStickerItemDto) -> String {
        let digest = item.cacheDigest.count >= 16
            ? item.cacheDigest
            : TelefamNativeBridge.computeStickerCacheDigest(stickerId: item.stickerId, mediaUrl: item.mediaUrl)
        return "stk_\(String(digest.prefix(64)))"
    }

    private func readCachedCatalog() -> [TelefamStickerItemDto] {
        guard let data = readDecryptedFile(at: baseDir.appendingPathComponent("catalog.enc")),
              let items = try? decoder.decode([TelefamStickerItemDto].self, from: data) else {
            return []
        }
        return items
    }

    private func saveCachedCatalog(_ items: [TelefamStickerItemDto]) {
        guard let data = try? encoder.encode(items) else { return }
        writeEncryptedFile(data, to: baseDir.appendingPathComponent("catalog.enc"))
    }

    private func upsertCatalogItems(_ incoming: [TelefamStickerItemDto]) {
        guard !incoming.isEmpty else { return }
        var map = Dictionary(uniqueKeysWithValues: readCachedCatalog().map { ($0.stickerId, $0) })
        for item in incoming { map[item.stickerId] = item }
        saveCachedCatalog(Array(map.values))
    }

    private func getOrCreateMasterKey() -> SymmetricKey {
        if let cachedMasterKey { return cachedMasterKey }
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: keychainService,
            kSecAttrAccount as String: keychainAccount,
            kSecReturnData as String: true,
            kSecMatchLimit as String: kSecMatchLimitOne
        ]
        var item: CFTypeRef?
        if SecItemCopyMatching(query as CFDictionary, &item) == errSecSuccess,
           let raw = item as? Data,
           raw.count == 32 {
            let key = SymmetricKey(data: raw)
            cachedMasterKey = key
            return key
        }
        let fresh = SymmetricKey(size: .bits256)
        let raw = fresh.withUnsafeBytes { Data($0) }
        var addQuery: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: keychainService,
            kSecAttrAccount as String: keychainAccount,
            kSecValueData as String: raw,
            kSecAttrAccessible as String: kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
        ]
        let status = SecItemAdd(addQuery as CFDictionary, nil)
        if status == errSecDuplicateItem {
            _ = SecItemDelete(addQuery as CFDictionary)
            addQuery[kSecValueData as String] = raw
            _ = SecItemAdd(addQuery as CFDictionary, nil)
        }
        cachedMasterKey = fresh
        return fresh
    }

    private func writeEncryptedFile(_ data: Data, to url: URL) {
        let key = getOrCreateMasterKey()
        guard let sealed = try? AES.GCM.seal(data, using: key),
              let combined = sealed.combined else { return }
        try? combined.write(to: url, options: [.atomic, .completeFileProtection])
    }

    private func readDecryptedFile(at url: URL) -> Data? {
        guard let combined = try? Data(contentsOf: url),
              let box = try? AES.GCM.SealedBox(combined: combined) else {
            return nil
        }
        let key = getOrCreateMasterKey()
        return try? AES.GCM.open(box, using: key)
    }

    private func writeEncryptedMedia(key: String, bytes: Data) {
        writeEncryptedFile(bytes, to: mediaDir.appendingPathComponent("\(key).enc"))
    }

    private func readEncryptedMedia(key: String) -> Data? {
        readDecryptedFile(at: mediaDir.appendingPathComponent("\(key).enc"))
    }

    public static func fallbackBuiltinStickers() -> [TelefamStickerItemDto] {
        [
            TelefamStickerItemDto(stickerId: "stk_fox_wave", category: "STICKER", title: "Hello Wave", mood: "happy", emoji: "🦊", mediaUrl: "\(atlasBase)/assets/stickers/fox_wave.webp"),
            TelefamStickerItemDto(stickerId: "stk_heart_spark", category: "STICKER", title: "Warm Heart", mood: "love", emoji: "💖", mediaUrl: "\(atlasBase)/assets/stickers/heart_spark.webp"),
            TelefamStickerItemDto(stickerId: "stk_star_cheer", category: "STICKER", title: "Star Cheer", mood: "excited", emoji: "🌟", mediaUrl: "\(atlasBase)/assets/stickers/star_cheer.webp"),
            TelefamStickerItemDto(stickerId: "stk_cat_cozy", category: "STICKER", title: "Cozy Sip", mood: "chill", emoji: "☕", mediaUrl: "\(atlasBase)/assets/stickers/cat_cozy.webp"),
            TelefamStickerItemDto(stickerId: "stk_moon_sleepy", category: "STICKER", title: "Night Owl", mood: "calm", emoji: "🌙", mediaUrl: "\(atlasBase)/assets/stickers/moon_sleepy.webp"),
            TelefamStickerItemDto(stickerId: "stk_party_pop", category: "STICKER", title: "Celebrate", mood: "celebration", emoji: "🎉", mediaUrl: "\(atlasBase)/assets/stickers/party_pop.webp"),
            TelefamStickerItemDto(stickerId: "stk_laugh_tears", category: "STICKER", title: "Big Laugh", mood: "funny", emoji: "😂", mediaUrl: "\(atlasBase)/assets/stickers/laugh_tears.webp"),
            TelefamStickerItemDto(stickerId: "stk_thumbs_cool", category: "STICKER", title: "All Good", mood: "cool", emoji: "😎", mediaUrl: "\(atlasBase)/assets/stickers/thumbs_cool.webp"),

            TelefamStickerItemDto(stickerId: "gif_confetti_burst", category: "GIF", title: "Confetti", mood: "excited", emoji: "🎊", mediaUrl: "\(atlasBase)/assets/gifs/confetti.gif"),
            TelefamStickerItemDto(stickerId: "gif_applause_wave", category: "GIF", title: "Applause", mood: "cheer", emoji: "👏", mediaUrl: "\(atlasBase)/assets/gifs/applause.gif"),
            TelefamStickerItemDto(stickerId: "gif_sparkle_nod", category: "GIF", title: "Sparkle Yes", mood: "happy", emoji: "✨", mediaUrl: "\(atlasBase)/assets/gifs/sparkle_yes.gif"),
            TelefamStickerItemDto(stickerId: "gif_fire_hype", category: "GIF", title: "On Fire", mood: "hype", emoji: "🔥", mediaUrl: "\(atlasBase)/assets/gifs/fire_hype.gif"),
            TelefamStickerItemDto(stickerId: "gif_hug_warm", category: "GIF", title: "Big Hug", mood: "love", emoji: "🤗", mediaUrl: "\(atlasBase)/assets/gifs/big_hug.gif"),
            TelefamStickerItemDto(stickerId: "gif_thinking_cloud", category: "GIF", title: "Hmm...", mood: "curious", emoji: "🤔", mediaUrl: "\(atlasBase)/assets/gifs/thinking.gif"),

            TelefamStickerItemDto(stickerId: "clip_morning_sun", category: "CLIP", title: "Morning Glow", mood: "fresh", emoji: "🌅", mediaUrl: "\(atlasBase)/assets/clips/morning_glow.webp"),
            TelefamStickerItemDto(stickerId: "clip_rain_window", category: "CLIP", title: "Soft Rain", mood: "calm", emoji: "🌧️", mediaUrl: "\(atlasBase)/assets/clips/soft_rain.webp"),
            TelefamStickerItemDto(stickerId: "clip_neon_pulse", category: "CLIP", title: "Neon Pulse", mood: "energetic", emoji: "⚡", mediaUrl: "\(atlasBase)/assets/clips/neon_pulse.webp"),
            TelefamStickerItemDto(stickerId: "clip_ocean_drift", category: "CLIP", title: "Ocean Breeze", mood: "chill", emoji: "🌊", mediaUrl: "\(atlasBase)/assets/clips/ocean_breeze.webp"),
            TelefamStickerItemDto(stickerId: "clip_rocket_launch", category: "CLIP", title: "Liftoff", mood: "excited", emoji: "🚀", mediaUrl: "\(atlasBase)/assets/clips/liftoff.webp"),
            TelefamStickerItemDto(stickerId: "clip_galaxy_spin", category: "CLIP", title: "Starlight", mood: "dreamy", emoji: "🪐", mediaUrl: "\(atlasBase)/assets/clips/starlight.webp"),

            TelefamStickerItemDto(stickerId: "emj_smile_hearts", category: "EMOJI", title: "Adore", mood: "love", emoji: "🥰", mediaUrl: "\(atlasBase)/assets/emojis/adore.webp"),
            TelefamStickerItemDto(stickerId: "emj_rocket", category: "EMOJI", title: "Rocket", mood: "hype", emoji: "🚀", mediaUrl: "\(atlasBase)/assets/emojis/rocket.webp"),
            TelefamStickerItemDto(stickerId: "emj_sparkles", category: "EMOJI", title: "Sparkles", mood: "happy", emoji: "✨", mediaUrl: "\(atlasBase)/assets/emojis/sparkles.webp"),
            TelefamStickerItemDto(stickerId: "emj_laugh", category: "EMOJI", title: "Joy", mood: "funny", emoji: "😄", mediaUrl: "\(atlasBase)/assets/emojis/joy.webp"),
            TelefamStickerItemDto(stickerId: "emj_hundred", category: "EMOJI", title: "Perfect", mood: "agree", emoji: "💯", mediaUrl: "\(atlasBase)/assets/emojis/hundred.webp"),
            TelefamStickerItemDto(stickerId: "emj_wave", category: "EMOJI", title: "Wave", mood: "greeting", emoji: "👋", mediaUrl: "\(atlasBase)/assets/emojis/wave.webp"),
            TelefamStickerItemDto(stickerId: "emj_pray", category: "EMOJI", title: "Grateful", mood: "kind", emoji: "🙏", mediaUrl: "\(atlasBase)/assets/emojis/grateful.webp"),
            TelefamStickerItemDto(stickerId: "emj_music", category: "EMOJI", title: "Vibe", mood: "music", emoji: "🎵", mediaUrl: "\(atlasBase)/assets/emojis/vibe.webp")
        ]
    }
}

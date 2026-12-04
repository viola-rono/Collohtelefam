#if os(iOS)
import AudioToolbox
#endif
import SwiftUI
import TelefamShared
import UIKit

struct TelefamIndividualChatView: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let peer: TelefamContactSummaryDto
    let conversation: TelefamConversationUiItem?
    let isDark: Bool
    let palette: TelefamPalette
    let onComingSoon: () -> Void

    @State private var draftText: String = ""
    @State private var replyTarget: TelefamChatMessageItem? = nil
    @State private var showStickerSheet: Bool = false
    @State private var showMuteSheet: Bool = false
    @State private var showDisappearingSheet: Bool = false
    @State private var showBlockAlert: Bool = false
    @State private var showReportSheet: Bool = false
    @State private var showScrollBottom: Bool = false

    var body: some View {
        let theme = TelefamThemesCatalog.resolveTheme(viewModel.appearanceSettings.themeId)
        let bubbleStyle = TelefamThemesCatalog.resolveBubble(viewModel.appearanceSettings.bubbleColorId)
        let accentColor = Color(hex: bubbleStyle.startHex)
        let ownerUserId = viewModel.profile?.userId ?? viewModel.session?.userId ?? ""

        let isOnlineVisible = (conversation?.peerOnline == true) &&
            viewModel.privacySettings.onlineIndicators != "NOBODY"
        let showTypingVisible = viewModel.isPeerTyping &&
            viewModel.privacySettings.typingIndicators != "NOBODY"
        let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
        let isMuted = (conversation?.mutedUntilEpochMs ?? 0) > nowMs
        let currentTtl = conversation?.disappearingTtlSeconds ?? 0
        let isBlocked = peer.relation.isBlockedByViewer
        let displayPeerName = (peer.relation.nickname?.isEmpty == false)
            ? (peer.relation.nickname ?? peer.displayName)
            : peer.displayName
        let peerAvatarData = peer.avatarMediaId.flatMap { viewModel.contactMediaDataById[$0] }

        let subtitleText: String = {
            if showTypingVisible { return TelefamL10n.string("telefam_chat_typing") }
            if isOnlineVisible { return TelefamL10n.string("telefam_chat_online") }
            if let lastSeen = conversation?.peerLastSeenEpochMs {
                let age = nowMs - lastSeen
                if age < 7 * 86_400_000 {
                    return TelefamL10n.string("telefam_chat_last_seen_recently")
                }
                return TelefamL10n.string("telefam_chat_last_seen_long_ago")
            }
            return TelefamL10n.string("telefam_chat_last_seen_recently")
        }()

        ZStack {
            TelefamThemeWallpaperLayer(theme: theme, isDark: isDark)
                .ignoresSafeArea()

            VStack(spacing: 0) {
                floatingTopHeader(
                    displayName: displayPeerName,
                    subtitle: subtitleText,
                    isOnline: isOnlineVisible,
                    isTyping: showTypingVisible,
                    isMuted: isMuted,
                    disappearingTtlSeconds: currentTtl,
                    isBlocked: isBlocked,
                    avatarData: peerAvatarData,
                    accentColor: accentColor
                )
                .frame(maxWidth: 760)

                ZStack(alignment: .bottomTrailing) {
                    if viewModel.activeChatMessages.isEmpty {
                        VStack(spacing: 18) {
                            Spacer()
                            VStack(spacing: 6) {
                                Text(TelefamL10n.string("telefam_chat_empty_title"))
                                    .font(.system(size: 15.5, weight: .semibold, design: .rounded))
                                    .foregroundStyle(.white)
                                    .multilineTextAlignment(.center)
                                Text(TelefamL10n.string("telefam_chat_empty_subtitle"))
                                    .font(.system(size: 13.5, design: .rounded))
                                    .foregroundStyle(.white.opacity(0.84))
                                    .multilineTextAlignment(.center)
                            }
                            .padding(.horizontal, 20)
                            .padding(.vertical, 16)
                            .frame(maxWidth: 310)
                            .background(
                                RoundedRectangle(cornerRadius: 20, style: .continuous)
                                    .fill(Color(hex: 0x151722).opacity(0.74))
                            )
                            .overlay(
                                RoundedRectangle(cornerRadius: 20, style: .continuous)
                                    .stroke(Color.white.opacity(0.14), lineWidth: 1)
                            )

                            TelefamWavingFoxGreetingStickerView(size: 156) {
                                playSendSound()
                                viewModel.sendGreetingSticker()
                            }
                            Spacer()
                        }
                        .padding(.horizontal, 24)
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                    } else {
                        ScrollViewReader { proxy in
                            ScrollView(showsIndicators: false) {
                                LazyVStack(spacing: 8) {
                                    let msgs = viewModel.activeChatMessages
                                    ForEach(msgs.indices, id: \.self) { idx in
                                        let msg = msgs[idx]
                                        let showDay = idx == 0 || !Self.isSameCalendarDay(msgs[idx - 1].createdAtEpochMs, msg.createdAtEpochMs)
                                        if showDay {
                                            dateSeparatorPill(epochMs: msg.createdAtEpochMs)
                                                .padding(.vertical, 4)
                                        }
                                        TelefamChatBubbleRow(
                                            message: msg,
                                            bubbleStyle: bubbleStyle,
                                            isDark: isDark,
                                            palette: palette,
                                            cachedStickerBytes: msg.stickerId.flatMap { viewModel.stickerCachedBytesById[$0] },
                                            onRequestStickerBytes: {
                                                if let stkId = msg.stickerId, !stkId.isEmpty,
                                                   let stkUrl = msg.stickerUrl, !stkUrl.isEmpty {
                                                    viewModel.requestStickerPreviewBytes(
                                                        TelefamStickerItemDto(
                                                            stickerId: stkId,
                                                            category: msg.contentKind,
                                                            title: msg.stickerTitle ?? "",
                                                            emoji: msg.stickerEmoji ?? "",
                                                            mediaUrl: stkUrl
                                                        )
                                                    )
                                                }
                                            },
                                            onSwipeToReply: {
                                                replyTarget = msg
                                            },
                                            onRetry: {
                                                playSendSound()
                                                viewModel.retryChatMessage(msg.messageId)
                                            }
                                        )
                                        .id(msg.messageId)
                                        .onAppear {
                                            if idx >= msgs.count - 2 {
                                                showScrollBottom = false
                                            }
                                        }
                                        .onDisappear {
                                            if idx == msgs.count - 1 {
                                                showScrollBottom = true
                                            }
                                        }
                                    }
                                }
                                .padding(.horizontal, 12)
                                .padding(.vertical, 10)
                            }
                            .onChange(of: viewModel.activeChatMessages.count) { _ in
                                if let lastId = viewModel.activeChatMessages.last?.messageId {
                                    withAnimation(.easeOut(duration: 0.22)) {
                                        proxy.scrollTo(lastId, anchor: .bottom)
                                    }
                                    showScrollBottom = false
                                }
                            }
                            .onAppear {
                                if let lastId = viewModel.activeChatMessages.last?.messageId {
                                    proxy.scrollTo(lastId, anchor: .bottom)
                                }
                            }

                            if showScrollBottom && !viewModel.activeChatMessages.isEmpty {
                                Button {
                                    if let lastId = viewModel.activeChatMessages.last?.messageId {
                                        withAnimation(.easeOut(duration: 0.25)) {
                                            proxy.scrollTo(lastId, anchor: .bottom)
                                        }
                                        showScrollBottom = false
                                    }
                                } label: {
                                    Circle()
                                        .fill(accentColor)
                                        .frame(width: 42, height: 42)
                                        .shadow(color: Color.black.opacity(0.28), radius: 6, x: 0, y: 3)
                                        .overlay(
                                            TelefamLucideIconView(kind: .chevronDown, color: Color(hex: bubbleStyle.textHex))
                                                .frame(width: 20, height: 20)
                                        )
                                }
                                .buttonStyle(.plain)
                                .padding(.trailing, 14)
                                .padding(.bottom, 12)
                                .accessibilityLabel(TelefamL10n.string("telefam_cd_scroll_bottom"))
                            }
                        }
                    }
                }
                .frame(maxWidth: 760, maxHeight: .infinity)

                if let target = replyTarget {
                    let senderLabel = target.senderId == ownerUserId
                        ? TelefamL10n.string("telefam_nav_profile")
                        : displayPeerName
                    replyBar(senderLabel: senderLabel, preview: Self.formatReplySummary(target), accentColor: accentColor)
                        .frame(maxWidth: 760)
                }

                composerBar(bubbleStyle: bubbleStyle, accentColor: accentColor)
                    .frame(maxWidth: 760)
            }
        }
        .sheet(isPresented: $showStickerSheet) {
            TelefamStickerPickerSheetView(
                viewModel: viewModel,
                bubbleStyle: bubbleStyle,
                palette: palette,
                onSendItem: { item in
                    playSendSound()
                    viewModel.sendChatSticker(item, replyTo: replyTarget)
                    replyTarget = nil
                },
                onDismiss: { showStickerSheet = false }
            )
            .presentationDetents([.medium, .large])
        }
        .sheet(isPresented: $showMuteSheet) {
            TelefamMuteDurationSheetView(
                isCurrentlyMuted: isMuted,
                accentColor: accentColor,
                palette: palette,
                onSelectDurationSeconds: { secs in
                    viewModel.updateChatMuteDuration(secs)
                }
            )
            .presentationDetents([.height(310)])
        }
        .sheet(isPresented: $showDisappearingSheet) {
            TelefamDisappearingTimerSheetView(
                currentTtlSeconds: currentTtl,
                accentColor: accentColor,
                palette: palette,
                onSelectTtlSeconds: { ttl in
                    viewModel.updateChatDisappearingTtl(ttl)
                }
            )
            .presentationDetents([.height(330)])
        }
        .sheet(isPresented: $showReportSheet) {
            TelefamReportUserSheetView(
                palette: palette,
                onSubmit: { reason, details in
                    viewModel.submitUserReport(targetUserId: peer.userId, reasonCode: reason, details: details)
                }
            )
            .presentationDetents([.medium, .large])
        }
        .alert(TelefamL10n.string("telefam_block_confirm_title"), isPresented: $showBlockAlert) {
            Button(TelefamL10n.string("telefam_cancel"), role: .cancel) {}
            Button(
                TelefamL10n.string(isBlocked ? "telefam_menu_unblock" : "telefam_menu_block"),
                role: .destructive
            ) {
                viewModel.blockUser(targetUserId: peer.userId, block: !isBlocked)
            }
        } message: {
            Text(TelefamL10n.string("telefam_block_confirm_body"))
        }
    }

    private func floatingTopHeader(
        displayName: String,
        subtitle: String,
        isOnline: Bool,
        isTyping: Bool,
        isMuted: Bool,
        disappearingTtlSeconds: Int64,
        isBlocked: Bool,
        avatarData: Data?,
        accentColor: Color
    ) -> some View {
        let pillBg = isDark ? Color(hex: 0x181A24).opacity(0.82) : Color.white.opacity(0.88)
        let pillBorder = isDark ? Color.white.opacity(0.14) : Color.black.opacity(0.08)
        let pillFg = isDark ? Color.white : Color(hex: 0x141824)
        let pillSub: Color = {
            if isTyping { return accentColor }
            if isOnline { return Color(hex: 0x10B981) }
            return isDark ? Color(hex: 0xB4B9C9) : Color(hex: 0x5A6275)
        }()

        return HStack(spacing: 8) {
            Button {
                viewModel.closeIndividualChat()
            } label: {
                Circle()
                    .fill(pillBg)
                    .frame(width: 44, height: 44)
                    .overlay(Circle().stroke(pillBorder, lineWidth: 1))
                    .overlay(
                        TelefamLucideIconView(kind: .chevronLeft, color: pillFg)
                            .frame(width: 22, height: 22)
                    )
                    .shadow(color: Color.black.opacity(0.14), radius: 3, x: 0, y: 1.5)
            }
            .buttonStyle(.plain)
            .accessibilityLabel(TelefamL10n.string("telefam_cd_back"))

            Button {
                viewModel.openPeerProfileFromChat()
            } label: {
                HStack(spacing: 10) {
                    ZStack(alignment: .bottomTrailing) {
                        TelefamContactAvatarView(
                            avatarData: avatarData,
                            displayName: displayName,
                            palette: palette,
                            size: 34
                        )
                        if isOnline {
                            Circle()
                                .fill(Color(hex: 0x10C800))
                                .frame(width: 10, height: 10)
                                .overlay(Circle().stroke(pillBg, lineWidth: 1.5))
                        }
                    }

                    VStack(alignment: .leading, spacing: 1) {
                        HStack(spacing: 4) {
                            Text(displayName)
                                .font(.system(size: 14.5, weight: .bold, design: .rounded))
                                .foregroundStyle(pillFg)
                                .lineLimit(1)
                            if isMuted {
                                TelefamLucideIconView(kind: .bellOff, color: pillSub)
                                    .frame(width: 12, height: 12)
                            }
                            if disappearingTtlSeconds > 0 {
                                TelefamLucideIconView(kind: .timer, color: accentColor)
                                    .frame(width: 12, height: 12)
                            }
                        }
                        Text(subtitle)
                            .font(.system(size: 11.5, weight: (isTyping || isOnline) ? .medium : .regular, design: .rounded))
                            .foregroundStyle(pillSub)
                            .lineLimit(1)
                    }
                    Spacer(minLength: 0)
                }
                .padding(.horizontal, 10)
                .frame(maxWidth: .infinity, minHeight: 48, maxHeight: 48)
                .background(Capsule().fill(pillBg))
                .overlay(Capsule().stroke(pillBorder, lineWidth: 1))
                .shadow(color: Color.black.opacity(0.14), radius: 3, x: 0, y: 1.5)
            }
            .buttonStyle(.plain)

            HStack(spacing: 0) {
                Button(action: onComingSoon) {
                    TelefamLucideIconView(kind: .phone, color: pillFg)
                        .frame(width: 19, height: 19)
                        .frame(width: 44, height: 44)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel(TelefamL10n.string("telefam_cd_call"))

                Menu {
                    Button {
                        viewModel.openChatMediaHistory()
                    } label: {
                        lucideMenuLabel(key: "telefam_chat_menu_media_history", icon: .imageIcon, tint: palette.textPrimary)
                    }

                    Button {
                        showMuteSheet = true
                    } label: {
                        lucideMenuLabel(
                            key: isMuted ? "telefam_chat_menu_unmute" : "telefam_chat_menu_mute",
                            icon: isMuted ? .bell : .bellOff,
                            tint: palette.textPrimary
                        )
                    }

                    Button {
                        showDisappearingSheet = true
                    } label: {
                        lucideMenuLabel(key: "telefam_chat_menu_disappearing", icon: .timer, tint: palette.textPrimary)
                    }

                    Button {
                        viewModel.openVerifyE2ee()
                    } label: {
                        lucideMenuLabel(key: "telefam_chat_menu_verify_e2ee", icon: .shieldCheck, tint: Color(hex: 0x10B981))
                    }

                    Divider()

                    Button(role: .destructive) {
                        showBlockAlert = true
                    } label: {
                        lucideMenuLabel(
                            key: isBlocked ? "telefam_menu_unblock" : "telefam_menu_block",
                            icon: .ban,
                            tint: palette.brandCrimson
                        )
                    }

                    Button(role: .destructive) {
                        showReportSheet = true
                    } label: {
                        lucideMenuLabel(key: "telefam_menu_report", icon: .flag, tint: palette.brandCrimson)
                    }
                } label: {
                    TelefamLucideIconView(kind: .ellipsisVertical, color: pillFg)
                        .frame(width: 20, height: 20)
                        .frame(width: 44, height: 44)
                        .contentShape(Rectangle())
                }
                .accessibilityLabel(TelefamL10n.string("telefam_cd_more_options"))
            }
            .frame(height: 44)
            .background(Capsule().fill(pillBg))
            .overlay(Capsule().stroke(pillBorder, lineWidth: 1))
            .shadow(color: Color.black.opacity(0.14), radius: 3, x: 0, y: 1.5)
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 8)
    }

    private func dateSeparatorPill(epochMs: Int64) -> some View {
        HStack {
            Spacer()
            Text(Self.formatDayPill(epochMs))
                .font(.system(size: 11.5, weight: .semibold, design: .rounded))
                .foregroundStyle(.white)
                .padding(.horizontal, 12)
                .padding(.vertical, 5)
                .background(
                    Capsule()
                        .fill(Color(hex: 0x14161F).opacity(0.55))
                )
                .overlay(
                    Capsule()
                        .stroke(Color.white.opacity(0.14), lineWidth: 0.5)
                )
            Spacer()
        }
    }

    private func replyBar(senderLabel: String, preview: String, accentColor: Color) -> some View {
        let barBg = isDark ? Color(hex: 0x1B1D27).opacity(0.88) : Color.white.opacity(0.92)
        return HStack(spacing: 10) {
            RoundedRectangle(cornerRadius: 2, style: .continuous)
                .fill(accentColor)
                .frame(width: 3.5, height: 30)

            VStack(alignment: .leading, spacing: 1) {
                Text(senderLabel)
                    .font(.system(size: 12, weight: .bold, design: .rounded))
                    .foregroundStyle(accentColor)
                    .lineLimit(1)
                Text(preview)
                    .font(.system(size: 12.5, design: .rounded))
                    .foregroundStyle(palette.homeMutedText)
                    .lineLimit(1)
            }
            Spacer()
            Button {
                replyTarget = nil
            } label: {
                TelefamLucideIconView(kind: .x, color: palette.homeMutedText)
                    .frame(width: 16, height: 16)
                    .frame(width: 32, height: 32)
            }
            .buttonStyle(.plain)
            .accessibilityLabel(TelefamL10n.string("telefam_close"))
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 8)
        .background(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .fill(barBg)
        )
        .overlay(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .stroke(accentColor.opacity(0.35), lineWidth: 1)
        )
        .padding(.horizontal, 12)
        .padding(.vertical, 4)
    }

    private func composerBar(bubbleStyle: TelefamBubbleStyle, accentColor: Color) -> some View {
        let barBg = isDark ? Color(hex: 0x181A24).opacity(0.88) : Color.white.opacity(0.92)
        let barBorder = isDark ? Color.white.opacity(0.14) : Color.black.opacity(0.08)
        let barFg = isDark ? Color.white : Color(hex: 0x151923)
        let hintColor = isDark ? Color(hex: 0x9BA1B2) : Color(hex: 0x6B7280)
        let hasText = !draftText.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty

        return HStack(alignment: .bottom, spacing: 8) {
            HStack(spacing: 6) {
                Button {
                    viewModel.selectStickerCategory("GIF")
                    showStickerSheet = true
                } label: {
                    Text(TelefamL10n.string("telefam_chat_gif_badge"))
                        .font(.system(size: 10.5, weight: .bold, design: .rounded))
                        .foregroundStyle(hintColor)
                        .padding(.horizontal, 6)
                        .padding(.vertical, 3)
                        .overlay(
                            RoundedRectangle(cornerRadius: 8, style: .continuous)
                                .stroke(hintColor, lineWidth: 1.3)
                        )
                }
                .buttonStyle(.plain)

                TextField(
                    "",
                    text: $draftText,
                    prompt: Text(TelefamL10n.string("telefam_chat_message_hint"))
                        .foregroundStyle(hintColor),
                    axis: .vertical
                )
                .lineLimit(1...5)
                .font(.system(size: 15, design: .rounded))
                .foregroundStyle(barFg)
                .tint(accentColor)
                .onChange(of: draftText) { next in
                    if next.count > 2000 {
                        draftText = String(next.prefix(2000))
                    }
                    viewModel.onChatTypingChange(!next.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
                }
                .onSubmit {
                    submitTextMessage()
                }

                Button {
                    viewModel.selectStickerCategory("STICKER")
                    showStickerSheet = true
                } label: {
                    TelefamLucideIconView(kind: .smile, color: hintColor)
                        .frame(width: 20, height: 20)
                        .frame(width: 34, height: 34)
                }
                .buttonStyle(.plain)
                .accessibilityLabel(TelefamL10n.string("telefam_cd_stickers"))

                Button(action: onComingSoon) {
                    TelefamLucideIconView(kind: .gift, color: hintColor)
                        .frame(width: 19, height: 19)
                        .frame(width: 34, height: 34)
                }
                .buttonStyle(.plain)
                .accessibilityLabel(TelefamL10n.string("telefam_cd_gift"))

                Button(action: onComingSoon) {
                    TelefamLucideIconView(kind: .paperclip, color: hintColor)
                        .frame(width: 19, height: 19)
                        .frame(width: 34, height: 34)
                }
                .buttonStyle(.plain)
                .accessibilityLabel(TelefamL10n.string("telefam_cd_attach"))
            }
            .padding(.leading, 10)
            .padding(.trailing, 6)
            .padding(.vertical, 6)
            .frame(minHeight: 48)
            .background(
                RoundedRectangle(cornerRadius: 26, style: .continuous)
                    .fill(barBg)
            )
            .overlay(
                RoundedRectangle(cornerRadius: 26, style: .continuous)
                    .stroke(barBorder, lineWidth: 1)
            )

            Button {
                if hasText {
                    submitTextMessage()
                } else {
                    onComingSoon()
                }
            } label: {
                Circle()
                    .fill(
                        LinearGradient(
                            colors: [Color(hex: bubbleStyle.startHex), Color(hex: bubbleStyle.endHex)],
                            startPoint: .topLeading,
                            endPoint: .bottomTrailing
                        )
                    )
                    .frame(width: 48, height: 48)
                    .shadow(color: Color(hex: bubbleStyle.startHex).opacity(0.45), radius: 6, x: 0, y: 3)
                    .overlay(
                        TelefamLucideIconView(
                            kind: hasText ? .sendHorizontal : .mic,
                            color: Color(hex: bubbleStyle.textHex)
                        )
                        .frame(width: 21, height: 21)
                    )
            }
            .buttonStyle(.plain)
            .accessibilityLabel(TelefamL10n.string(hasText ? "telefam_send" : "telefam_cd_voice_note"))
        }
        .padding(.horizontal, 10)
        .padding(.vertical, 8)
    }

    private func submitTextMessage() {
        let trimmed = draftText.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return }
        playSendSound()
        viewModel.sendChatText(trimmed, replyTo: replyTarget)
        draftText = ""
        replyTarget = nil
        viewModel.onChatTypingChange(false)
    }

    private func playSendSound() {
        #if os(iOS)
        AudioServicesPlaySystemSound(1004)
        #endif
    }

    @MainActor
    @ViewBuilder
    private func lucideMenuLabel(key: String, icon: TelefamLucideIconKind, tint: Color) -> some View {
        let renderer = ImageRenderer(
            content: TelefamLucideIconView(kind: icon, color: tint)
                .frame(width: 18, height: 18)
        )
        if let uiImg = renderer.uiImage {
            Label {
                Text(TelefamL10n.string(key))
            } icon: {
                Image(uiImage: uiImg)
            }
        } else {
            Text(TelefamL10n.string(key))
        }
    }

    private static func formatReplySummary(_ msg: TelefamChatMessageItem) -> String {
        switch msg.contentKind {
        case "STICKER": return "\(msg.stickerEmoji ?? "") Sticker".trimmingCharacters(in: .whitespaces)
        case "GIF": return "\(msg.stickerEmoji ?? "") GIF".trimmingCharacters(in: .whitespaces)
        case "CLIP": return "\(msg.stickerEmoji ?? "") Clip".trimmingCharacters(in: .whitespaces)
        case "EMOJI": return (msg.stickerEmoji?.isEmpty == false) ? (msg.stickerEmoji ?? "") : msg.text
        default: return msg.text
        }
    }

    private static func isSameCalendarDay(_ tsA: Int64, _ tsB: Int64) -> Bool {
        let d1 = Date(timeIntervalSince1970: Double(tsA) / 1000.0)
        let d2 = Date(timeIntervalSince1970: Double(tsB) / 1000.0)
        return Calendar.current.isDate(d1, inSameDayAs: d2)
    }

    private static func formatDayPill(_ epochMs: Int64) -> String {
        let formatter = DateFormatter()
        formatter.dateStyle = .medium
        formatter.timeStyle = .none
        return formatter.string(from: Date(timeIntervalSince1970: Double(epochMs) / 1000.0))
    }
}

private struct TelefamChatBubbleRow: View {
    let message: TelefamChatMessageItem
    let bubbleStyle: TelefamBubbleStyle
    let isDark: Bool
    let palette: TelefamPalette
    let cachedStickerBytes: Data?
    let onRequestStickerBytes: () -> Void
    let onSwipeToReply: () -> Void
    let onRetry: () -> Void

    @State private var dragOffset: CGFloat = 0

    var body: some View {
        let isMediaSticker = ["STICKER", "GIF", "CLIP", "EMOJI"].contains(message.contentKind)
        let isFailedOutgoing = message.isOutgoing &&
            message.deliveryState == TelefamChatDeliveryState.failed.rawValue
        let incomingBg = isDark ? Color(hex: 0x1F2330).opacity(0.88) : Color.white.opacity(0.93)
        let incomingFg = isDark ? Color(hex: 0xF3F5FA) : Color(hex: 0x171E2E)
        let timeText = Self.formatTime(message.createdAtEpochMs)

        ZStack(alignment: .leading) {
            if dragOffset > 14 {
                TelefamLucideIconView(kind: .reply, color: Color(hex: bubbleStyle.startHex))
                    .frame(width: 20, height: 20)
                    .padding(.leading, 6)
            }

            HStack(alignment: .bottom, spacing: 6) {
                if message.isOutgoing {
                    Spacer(minLength: 42)
                }

                if isFailedOutgoing {
                    Button(action: onRetry) {
                        TelefamLucideIconView(kind: .alertCircle, color: palette.brandCrimson)
                            .frame(width: 18, height: 18)
                            .frame(width: 34, height: 34)
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(TelefamL10n.string("telefam_chat_tap_to_retry"))
                }

                if isMediaSticker {
                    VStack(alignment: message.isOutgoing ? .trailing : .leading, spacing: 4) {
                        if let replyPreview = message.replyPreviewText, !replyPreview.isEmpty {
                            replyQuote(
                                senderName: message.replySenderName ?? "",
                                preview: replyPreview,
                                stripeColor: message.isOutgoing ? .white : Color(hex: bubbleStyle.startHex),
                                titleColor: message.isOutgoing ? Color(hex: bubbleStyle.textHex) : Color(hex: bubbleStyle.startHex),
                                bodyColor: message.isOutgoing ? Color(hex: bubbleStyle.textHex).opacity(0.88) : incomingFg.opacity(0.8)
                            )
                            .padding(6)
                            .background(
                                RoundedRectangle(cornerRadius: 12, style: .continuous)
                                    .fill(message.isOutgoing ? Color(hex: bubbleStyle.startHex).opacity(0.88) : incomingBg)
                            )
                        }

                        TelefamAnimatedStickerArtworkView(
                            stickerId: message.stickerId,
                            category: message.contentKind,
                            title: message.stickerTitle ?? message.text,
                            emoji: message.stickerEmoji,
                            cachedBytes: cachedStickerBytes,
                            size: 138
                        )

                        HStack(spacing: 4) {
                            Text(timeText)
                                .font(.system(size: 10, design: .rounded))
                                .foregroundStyle(.white.opacity(0.92))
                            if message.isOutgoing {
                                deliveryGlyph(state: message.deliveryState, tint: .white.opacity(0.92))
                            }
                        }
                        .padding(.horizontal, 7)
                        .padding(.vertical, 2)
                        .background(
                            Capsule()
                                .fill(Color(hex: 0x12141E).opacity(0.6))
                        )
                    }
                } else if message.isOutgoing {
                    TelefamDecoratedBubble(style: bubbleStyle, isOutgoing: true) {
                        VStack(alignment: .trailing, spacing: 4) {
                            if let replyPreview = message.replyPreviewText, !replyPreview.isEmpty {
                                replyQuote(
                                    senderName: message.replySenderName ?? "",
                                    preview: replyPreview,
                                    stripeColor: Color(hex: bubbleStyle.textHex),
                                    titleColor: Color(hex: bubbleStyle.textHex),
                                    bodyColor: Color(hex: bubbleStyle.textHex).opacity(0.84)
                                )
                            }

                            Text(message.text)
                                .font(.system(size: 14.5, design: .rounded))
                                .foregroundStyle(Color(hex: bubbleStyle.textHex))
                                .frame(maxWidth: .infinity, alignment: .leading)

                            HStack(spacing: 4) {
                                Text(timeText)
                                    .font(.system(size: 10.5, design: .rounded))
                                    .foregroundStyle(Color(hex: bubbleStyle.textHex).opacity(0.82))
                                deliveryGlyph(
                                    state: message.deliveryState,
                                    tint: Color(hex: bubbleStyle.textHex).opacity(0.92)
                                )
                            }
                        }
                        .padding(.horizontal, 13)
                        .padding(.vertical, 9)
                        .frame(minWidth: 72, maxWidth: 296, alignment: .leading)
                    }
                } else {
                    VStack(alignment: .trailing, spacing: 4) {
                        if let replyPreview = message.replyPreviewText, !replyPreview.isEmpty {
                            replyQuote(
                                senderName: message.replySenderName ?? "",
                                preview: replyPreview,
                                stripeColor: Color(hex: bubbleStyle.startHex),
                                titleColor: Color(hex: bubbleStyle.startHex),
                                bodyColor: incomingFg.opacity(0.78)
                            )
                        }

                        Text(message.text)
                            .font(.system(size: 14.5, design: .rounded))
                            .foregroundStyle(incomingFg)
                            .frame(maxWidth: .infinity, alignment: .leading)

                        Text(timeText)
                            .font(.system(size: 10.5, design: .rounded))
                            .foregroundStyle(incomingFg.opacity(0.62))
                    }
                    .padding(.horizontal, 13)
                    .padding(.vertical, 9)
                    .frame(minWidth: 72, maxWidth: 296, alignment: .leading)
                    .background(
                        TelefamChatBubbleShape(isOutgoing: false)
                            .fill(incomingBg)
                            .shadow(color: Color.black.opacity(0.14), radius: 3, x: 0, y: 1.5)
                    )
                }

                if !message.isOutgoing {
                    Spacer(minLength: 42)
                }
            }
            .offset(x: dragOffset)
        }
        .contentShape(Rectangle())
        .onTapGesture {
            if isFailedOutgoing {
                onRetry()
            }
        }
        .gesture(
            DragGesture(minimumDistance: 16, coordinateSpace: .local)
                .onChanged { value in
                    if value.translation.width > 0 && abs(value.translation.width) > abs(value.translation.height) {
                        dragOffset = min(value.translation.width, 84)
                    }
                }
                .onEnded { _ in
                    if dragOffset > 48 {
                        #if os(iOS)
                        UIImpactFeedbackGenerator(style: .light).impactOccurred()
                        #endif
                        onSwipeToReply()
                    }
                    withAnimation(.spring(response: 0.25, dampingFraction: 0.8)) {
                        dragOffset = 0
                    }
                }
        )
        .onAppear {
            if isMediaSticker && cachedStickerBytes == nil {
                onRequestStickerBytes()
            }
        }
    }

    private func replyQuote(
        senderName: String,
        preview: String,
        stripeColor: Color,
        titleColor: Color,
        bodyColor: Color
    ) -> some View {
        HStack(spacing: 8) {
            RoundedRectangle(cornerRadius: 2, style: .continuous)
                .fill(stripeColor)
                .frame(width: 3, height: 26)
            VStack(alignment: .leading, spacing: 1) {
                if !senderName.isEmpty {
                    Text(senderName)
                        .font(.system(size: 11.5, weight: .bold, design: .rounded))
                        .foregroundStyle(titleColor)
                        .lineLimit(1)
                }
                Text(preview)
                    .font(.system(size: 12, design: .rounded))
                    .foregroundStyle(bodyColor)
                    .lineLimit(1)
            }
            Spacer(minLength: 0)
        }
        .padding(.horizontal, 8)
        .padding(.vertical, 5)
        .background(
            RoundedRectangle(cornerRadius: 8, style: .continuous)
                .fill(stripeColor.opacity(0.14))
        )
    }

    @ViewBuilder
    private func deliveryGlyph(state: String, tint: Color) -> some View {
        switch state {
        case TelefamChatDeliveryState.failed.rawValue:
            TelefamLucideIconView(kind: .alertCircle, color: palette.brandCrimson)
                .frame(width: 13, height: 13)
        case TelefamChatDeliveryState.pending.rawValue:
            TelefamLucideIconView(kind: .clock, color: tint.opacity(0.85))
                .frame(width: 12, height: 12)
        case TelefamChatDeliveryState.sent.rawValue:
            TelefamLucideIconView(kind: .check, color: tint)
                .frame(width: 13, height: 13)
        case TelefamChatDeliveryState.read.rawValue:
            TelefamLucideIconView(kind: .checkCheck, color: Color(hex: 0x38BDF8))
                .frame(width: 14, height: 14)
        default:
            TelefamLucideIconView(kind: .checkCheck, color: tint)
                .frame(width: 14, height: 14)
        }
    }

    private static func formatTime(_ epochMs: Int64) -> String {
        let formatter = DateFormatter()
        formatter.dateFormat = "HH:mm"
        return formatter.string(from: Date(timeIntervalSince1970: Double(epochMs) / 1000.0))
    }
}

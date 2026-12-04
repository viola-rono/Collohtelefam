import SwiftUI
import TelefamShared

private enum TelefamMediaHistoryTab {
    case media
    case links
    case docs
}

struct TelefamMediaHistoryView: View {
    let peer: TelefamContactSummaryDto
    let items: [TelefamChatMessageItem]
    let cachedStickerBytes: [String: Data]
    let bubbleStyle: TelefamBubbleStyle
    let isDark: Bool
    let palette: TelefamPalette
    let onBack: () -> Void

    @State private var activeTab: TelefamMediaHistoryTab = .media

    var body: some View {
        let accent = Color(hex: bubbleStyle.startHex)
        let bubbleFg = Color(hex: bubbleStyle.textHex)
        let pageBg = isDark ? Color(hex: 0x0E0E11) : Color(hex: 0xF6F6F9)

        let mediaItems = items.filter { ["STICKER", "GIF", "CLIP"].contains($0.contentKind) }
        let linkItems = items.filter { !($0.linkUrl ?? "").isEmpty }
        let docItems = items.filter { $0.contentKind == "DOC" || !($0.docName ?? "").isEmpty }

        VStack(spacing: 0) {
            TelefamWaveOverlayHeader(
                title: TelefamL10n.string("telefam_chat_menu_media_history"),
                rightIcon: .imageIcon,
                rightContentDescription: TelefamL10n.string("telefam_chat_menu_media_history"),
                palette: palette,
                onBack: onBack
            )

            HStack(spacing: 8) {
                tabButton(tab: .media, titleKey: "telefam_chat_tab_media", accent: accent, accentFg: bubbleFg)
                tabButton(tab: .links, titleKey: "telefam_chat_tab_links", accent: accent, accentFg: bubbleFg)
                tabButton(tab: .docs, titleKey: "telefam_chat_tab_docs", accent: accent, accentFg: bubbleFg)
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 10)
            .frame(maxWidth: 680)

            Group {
                switch activeTab {
                case .media:
                    if mediaItems.isEmpty {
                        emptyPlaceholder(
                            icon: .imageIcon,
                            label: TelefamL10n.string("telefam_chat_no_media"),
                            accent: accent
                        )
                    } else {
                        ScrollView {
                            let cols = [GridItem(.adaptive(minimum: 96), spacing: 10)]
                            LazyVGrid(columns: cols, spacing: 10) {
                                ForEach(mediaItems) { msg in
                                    BoxStickerCard(msg: msg, cachedBytes: msg.stickerId.flatMap { cachedStickerBytes[$0] }, palette: palette)
                                }
                            }
                            .padding(16)
                            .frame(maxWidth: 680)
                        }
                    }

                case .links:
                    if linkItems.isEmpty {
                        emptyPlaceholder(
                            icon: .link2,
                            label: TelefamL10n.string("telefam_chat_no_links"),
                            accent: accent
                        )
                    } else {
                        ScrollView {
                            LazyVStack(spacing: 10) {
                                ForEach(linkItems) { msg in
                                    HStack(spacing: 12) {
                                        Circle()
                                            .fill(accent.opacity(0.14))
                                            .frame(width: 40, height: 40)
                                            .overlay(
                                                TelefamLucideIconView(kind: .link2, color: accent)
                                                    .frame(width: 18, height: 18)
                                            )
                                        VStack(alignment: .leading, spacing: 2) {
                                            Text(msg.linkUrl ?? "")
                                                .font(.system(size: 14, weight: .semibold, design: .rounded))
                                                .foregroundStyle(accent)
                                                .lineLimit(1)
                                            Text(Self.formatShortDate(msg.createdAtEpochMs))
                                                .font(.system(size: 11.5, design: .rounded))
                                                .foregroundStyle(palette.homeMutedText)
                                        }
                                        Spacer()
                                    }
                                    .padding(14)
                                    .background(
                                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                                            .fill(palette.cardBackground)
                                    )
                                    .overlay(
                                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                                            .stroke(palette.dividerColor.opacity(0.5), lineWidth: 0.8)
                                    )
                                }
                            }
                            .padding(16)
                            .frame(maxWidth: 680)
                        }
                    }

                case .docs:
                    if docItems.isEmpty {
                        emptyPlaceholder(
                            icon: .fileText,
                            label: TelefamL10n.string("telefam_chat_no_docs"),
                            accent: accent
                        )
                    } else {
                        ScrollView {
                            LazyVStack(spacing: 10) {
                                ForEach(docItems) { msg in
                                    HStack(spacing: 12) {
                                        TelefamLucideIconView(kind: .fileText, color: accent)
                                            .frame(width: 22, height: 22)
                                        Text(msg.docName ?? msg.text)
                                            .font(.system(size: 14, weight: .medium, design: .rounded))
                                            .foregroundStyle(palette.textPrimary)
                                            .lineLimit(1)
                                        Spacer()
                                    }
                                    .padding(14)
                                    .background(
                                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                                            .fill(palette.cardBackground)
                                    )
                                    .overlay(
                                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                                            .stroke(palette.dividerColor.opacity(0.5), lineWidth: 0.8)
                                    )
                                }
                            }
                            .padding(16)
                            .frame(maxWidth: 680)
                        }
                    }
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .background(pageBg.ignoresSafeArea())
    }

    private func tabButton(tab: TelefamMediaHistoryTab, titleKey: String, accent: Color, accentFg: Color) -> some View {
        let selected = activeTab == tab
        return Button {
            activeTab = tab
        } label: {
            Text(TelefamL10n.string(titleKey))
                .font(.system(size: 13.5, weight: selected ? .semibold : .medium, design: .rounded))
                .foregroundStyle(selected ? accentFg : palette.textPrimary)
                .frame(maxWidth: .infinity, minHeight: 38)
                .background(
                    Capsule()
                        .fill(selected ? accent : palette.cardBackground)
                )
                .overlay(
                    Capsule()
                        .stroke(selected ? Color.clear : palette.dividerColor, lineWidth: 1)
                )
        }
        .buttonStyle(.plain)
    }

    private func emptyPlaceholder(icon: TelefamLucideIconKind, label: String, accent: Color) -> some View {
        VStack(spacing: 14) {
            Spacer()
            Circle()
                .fill(accent.opacity(0.14))
                .frame(width: 64, height: 64)
                .overlay(
                    TelefamLucideIconView(kind: icon, color: accent)
                        .frame(width: 28, height: 28)
                )
            Text(label)
                .font(.system(size: 15.5, weight: .medium, design: .rounded))
                .foregroundStyle(palette.homeMutedText)
                .multilineTextAlignment(.center)
            Spacer()
        }
        .padding(24)
    }

    private static func formatShortDate(_ epochMs: Int64) -> String {
        let formatter = DateFormatter()
        formatter.dateStyle = .short
        formatter.timeStyle = .short
        return formatter.string(from: Date(timeIntervalSince1970: Double(epochMs) / 1000.0))
    }
}

private struct BoxStickerCard: View {
    let msg: TelefamChatMessageItem
    let cachedBytes: Data?
    let palette: TelefamPalette

    var body: some View {
        TelefamAnimatedStickerArtworkView(
            stickerId: msg.stickerId,
            category: msg.contentKind,
            title: msg.stickerTitle ?? msg.text,
            emoji: msg.stickerEmoji,
            cachedBytes: cachedBytes,
            size: 76
        )
        .padding(10)
        .frame(maxWidth: .infinity)
        .background(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .fill(palette.cardBackground)
        )
        .overlay(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .stroke(palette.dividerColor.opacity(0.5), lineWidth: 0.8)
        )
    }
}

struct TelefamVerifyEncryptionView: View {
    let peer: TelefamContactSummaryDto
    let peerAvatarData: Data?
    let safetyNumber: TelefamSafetyNumberSummary?
    let bubbleStyle: TelefamBubbleStyle
    let isDark: Bool
    let palette: TelefamPalette
    let onToggleVerified: () -> Void
    let onBack: () -> Void

    var body: some View {
        let accent = Color(hex: bubbleStyle.startHex)
        let verified = safetyNumber?.isVerified == true
        let rawDigits = safetyNumber?.digits60 ?? ""
        let paddedDigits = rawDigits.padding(toLength: 60, withPad: "0", startingAt: 0)
        let pageBg = isDark ? Color(hex: 0x0E0E11) : Color(hex: 0xF6F6F9)
        let peerName = (peer.relation.nickname?.isEmpty == false) ? (peer.relation.nickname ?? peer.displayName) : peer.displayName
        let formattedRows = TelefamNativeBridge.formatSafetyNumberBlocks(paddedDigits)
            .split(separator: "\n")
            .map(String.init)

        VStack(spacing: 0) {
            TelefamWaveOverlayHeader(
                title: TelefamL10n.string("telefam_e2ee_safety_number_title"),
                rightIcon: .shieldCheck,
                rightContentDescription: TelefamL10n.string("telefam_e2ee_safety_number_title"),
                palette: palette,
                onBack: onBack
            )

            ScrollView(showsIndicators: false) {
                VStack(spacing: 16) {
                    ZStack(alignment: .bottomTrailing) {
                        TelefamContactAvatarView(
                            avatarData: peerAvatarData,
                            displayName: peer.displayName,
                            palette: palette,
                            size: 76
                        )
                        Circle()
                            .fill(verified ? Color(hex: 0x10B981) : accent)
                            .frame(width: 28, height: 28)
                            .overlay(
                                TelefamLucideIconView(kind: .shieldCheck, color: .white)
                                    .frame(width: 15, height: 15)
                            )
                            .overlay(
                                Circle().stroke(palette.cardBackground, lineWidth: 2)
                            )
                    }

                    VStack(spacing: 3) {
                        Text(peerName)
                            .font(.system(size: 19, weight: .bold, design: .rounded))
                            .foregroundStyle(palette.textPrimary)
                        Text("@\(peer.username)")
                            .font(.system(size: 13.5, design: .rounded))
                            .foregroundStyle(palette.homeMutedText)
                    }

                    // 10x10 Deterministic Verification Grid
                    Canvas { context, size in
                        let grid = 10
                        let cell = size.width / CGFloat(grid)
                        let chars = Array(paddedDigits)
                        for r in 0..<grid {
                            for c in 0..<grid {
                                let ch = chars[(r * grid + c) % chars.count]
                                let digit = Int(String(ch)) ?? 0
                                let isCorner = (r < 2 && c < 2) || (r < 2 && c >= grid - 2) || (r >= grid - 2 && c < 2)
                                if isCorner || (digit + r + c) % 2 == 0 {
                                    let rect = CGRect(
                                        x: CGFloat(c) * cell + 1.5,
                                        y: CGFloat(r) * cell + 1.5,
                                        width: max(1, cell - 3),
                                        height: max(1, cell - 3)
                                    )
                                    context.fill(
                                        Path(rect),
                                        with: .color(isCorner ? accent : Color(hex: 0x111827))
                                    )
                                }
                            }
                        }
                    }
                    .frame(width: 116, height: 116)
                    .padding(14)
                    .background(
                        RoundedRectangle(cornerRadius: 22, style: .continuous)
                            .fill(Color.white)
                    )
                    .overlay(
                        RoundedRectangle(cornerRadius: 22, style: .continuous)
                            .stroke(palette.dividerColor.opacity(0.5), lineWidth: 1)
                    )

                    VStack(spacing: 10) {
                        ForEach(formattedRows.indices, id: \.self) { rIdx in
                            let cols = formattedRows[rIdx].split(separator: " ").map(String.init)
                            HStack {
                                ForEach(cols.indices, id: \.self) { cIdx in
                                    Text(cols[cIdx])
                                        .font(.system(size: 15.5, weight: .semibold, design: .monospaced))
                                        .foregroundStyle(palette.textPrimary)
                                        .frame(maxWidth: .infinity)
                                }
                            }
                        }
                    }
                    .padding(.vertical, 18)
                    .padding(.horizontal, 14)
                    .background(
                        RoundedRectangle(cornerRadius: 18, style: .continuous)
                            .fill(palette.cardBackground)
                    )
                    .overlay(
                        RoundedRectangle(cornerRadius: 18, style: .continuous)
                            .stroke(palette.dividerColor.opacity(0.55), lineWidth: 1)
                    )

                    Text(TelefamL10n.string("telefam_e2ee_safety_number_desc"))
                        .font(.system(size: 13.5, design: .rounded))
                        .foregroundStyle(palette.homeMutedText)
                        .multilineTextAlignment(.center)

                    Button(action: onToggleVerified) {
                        HStack(spacing: 8) {
                            TelefamLucideIconView(kind: .shieldCheck, color: .white)
                                .frame(width: 18, height: 18)
                            Text(TelefamL10n.string(verified ? "telefam_e2ee_verified" : "telefam_e2ee_mark_verified"))
                                .font(.system(size: 15, weight: .semibold, design: .rounded))
                                .foregroundStyle(.white)
                        }
                        .frame(maxWidth: .infinity, minHeight: 50)
                        .background(
                            Capsule()
                                .fill(verified ? Color(hex: 0x10B981) : accent)
                        )
                    }
                    .buttonStyle(.plain)
                }
                .padding(.horizontal, 20)
                .padding(.vertical, 18)
                .frame(maxWidth: 520)
                .frame(maxWidth: .infinity)
            }
        }
        .background(pageBg.ignoresSafeArea())
    }
}

struct TelefamMuteDurationSheetView: View {
    let isCurrentlyMuted: Bool
    let accentColor: Color
    let palette: TelefamPalette
    let onSelectDurationSeconds: (Int64) -> Void

    @Environment(\.dismiss) private var dismiss

    var body: some View {
        let options: [(seconds: Int64, titleKey: String)] = {
            var list: [(Int64, String)] = [
                (3_600, "telefam_chat_mute_1h"),
                (28_800, "telefam_chat_mute_8h"),
                (315_360_000, "telefam_chat_mute_always")
            ]
            if isCurrentlyMuted {
                list.append((0, "telefam_chat_menu_unmute"))
            }
            return list
        }()

        NavigationStack {
            VStack(spacing: 10) {
                ForEach(options, id: \.seconds) { option in
                    Button {
                        onSelectDurationSeconds(option.seconds)
                        dismiss()
                    } label: {
                        HStack {
                            Text(TelefamL10n.string(option.titleKey))
                                .font(.system(size: 15.5, weight: .medium, design: .rounded))
                                .foregroundStyle(option.seconds == 0 ? accentColor : palette.textPrimary)
                            Spacer()
                        }
                        .padding(.horizontal, 16)
                        .frame(minHeight: 48)
                        .background(
                            RoundedRectangle(cornerRadius: 14, style: .continuous)
                                .fill(palette.inputSurface)
                        )
                    }
                    .buttonStyle(.plain)
                }
                Spacer()
            }
            .padding(20)
            .background(palette.cardBackground.ignoresSafeArea())
            .navigationTitle(TelefamL10n.string("telefam_chat_menu_mute"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(TelefamL10n.string("telefam_cancel")) { dismiss() }
                }
            }
        }
    }
}

struct TelefamDisappearingTimerSheetView: View {
    let currentTtlSeconds: Int64
    let accentColor: Color
    let palette: TelefamPalette
    let onSelectTtlSeconds: (Int64) -> Void

    @Environment(\.dismiss) private var dismiss

    private let options: [(ttl: Int64, titleKey: String)] = [
        (0, "telefam_chat_disappearing_off"),
        (86_400, "telefam_chat_disappearing_24h"),
        (604_800, "telefam_chat_disappearing_7d"),
        (2_592_000, "telefam_chat_disappearing_30d")
    ]

    var body: some View {
        NavigationStack {
            VStack(spacing: 10) {
                ForEach(options, id: \.ttl) { option in
                    let selected = currentTtlSeconds == option.ttl
                    Button {
                        onSelectTtlSeconds(option.ttl)
                        dismiss()
                    } label: {
                        HStack {
                            Text(TelefamL10n.string(option.titleKey))
                                .font(.system(size: 15.5, weight: selected ? .semibold : .medium, design: .rounded))
                                .foregroundStyle(selected ? accentColor : palette.textPrimary)
                            Spacer()
                            if selected {
                                TelefamLucideIconView(kind: .check, color: accentColor, lineWidth: 2.3)
                                    .frame(width: 17, height: 17)
                            }
                        }
                        .padding(.horizontal, 16)
                        .frame(minHeight: 48)
                        .background(
                            RoundedRectangle(cornerRadius: 14, style: .continuous)
                                .fill(selected ? accentColor.opacity(0.14) : palette.inputSurface)
                        )
                        .overlay(
                            RoundedRectangle(cornerRadius: 14, style: .continuous)
                                .stroke(selected ? accentColor : Color.clear, lineWidth: 1)
                        )
                    }
                    .buttonStyle(.plain)
                }
                Spacer()
            }
            .padding(20)
            .background(palette.cardBackground.ignoresSafeArea())
            .navigationTitle(TelefamL10n.string("telefam_chat_menu_disappearing"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(TelefamL10n.string("telefam_cancel")) { dismiss() }
                }
            }
        }
    }
}

import Combine
import SwiftUI
import TelefamShared
import UIKit

private enum TelefamPublicProfileTab {
    case posts
    case reposts
}

struct TelefamUserProfileView: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let user: TelefamContactSummaryDto
    let palette: TelefamPalette
    let onShowMessage: (String) -> Void
    let onComingSoon: () -> Void

    @State private var activeFeedTab: TelefamPublicProfileTab = .posts
    @State private var activeBgIndex: Int = 0
    @State private var showAvatarLightbox: Bool = false
    @State private var showNicknameSheet: Bool = false
    @State private var showBlockAlert: Bool = false
    @State private var showReportSheet: Bool = false

    private let bgTimer = Timer.publish(every: 5.0, on: .main, in: .common).autoconnect()

    var body: some View {
        ScrollView {
            VStack(spacing: 0) {
                coverBannerSection
                identityAndStatsSection
                Spacer().frame(height: 16)
                segmentedTabsRow
                Spacer().frame(height: 24)
                futurePostsCard
                    .padding(.horizontal, 16)
                Spacer().frame(height: 36)
            }
            .frame(maxWidth: 720)
            .frame(maxWidth: .infinity)
        }
        .background(palette.homeBodySurface.ignoresSafeArea())
        .refreshable {
            await viewModel.refreshSelectedUserProfile()
        }
        .onReceive(bgTimer) { _ in
            let count = user.backgroundMediaIds.count
            if count > 1 {
                withAnimation(.easeInOut(duration: 0.65)) {
                    activeBgIndex = (activeBgIndex + 1) % count
                }
            } else {
                activeBgIndex = 0
            }
        }
        .onChange(of: user.backgroundMediaIds) { newIds in
            if activeBgIndex >= newIds.count {
                activeBgIndex = 0
            }
        }
        .fullScreenCover(isPresented: $showAvatarLightbox) {
            TelefamUserAvatarLightboxView(
                avatarData: user.avatarMediaId.flatMap { viewModel.contactMediaDataById[$0] },
                displayName: user.displayName,
                palette: palette,
                onDismiss: { showAvatarLightbox = false }
            )
        }
        .sheet(item: $viewModel.connectionsSheetType) { sheetType in
            TelefamConnectionsSheetView(
                viewModel: viewModel,
                sheetType: sheetType,
                palette: palette
            )
            .presentationDetents([.medium, .large])
        }
        .sheet(isPresented: $showNicknameSheet) {
            TelefamNicknameSheetView(
                initialNickname: user.relation.nickname ?? "",
                palette: palette,
                onSave: { nick in
                    viewModel.setContactNickname(targetUserId: user.userId, rawNickname: nick)
                }
            )
            .presentationDetents([.height(260)])
        }
        .sheet(isPresented: $showReportSheet) {
            TelefamReportUserSheetView(
                palette: palette,
                onSubmit: { reason, details in
                    viewModel.submitUserReport(targetUserId: user.userId, reasonCode: reason, details: details)
                }
            )
            .presentationDetents([.medium, .large])
        }
        .alert(TelefamL10n.string("telefam_block_confirm_title"), isPresented: $showBlockAlert) {
            Button(TelefamL10n.string("telefam_cancel"), role: .cancel) {}
            Button(
                TelefamL10n.string(user.relation.isBlockedByViewer ? "telefam_menu_unblock" : "telefam_menu_block"),
                role: .destructive
            ) {
                viewModel.blockUser(targetUserId: user.userId, block: !user.relation.isBlockedByViewer)
            }
        } message: {
            Text(TelefamL10n.string("telefam_block_confirm_body"))
        }
    }

    private var coverBannerSection: some View {
        let bannerHeight: CGFloat = 212
        let bgIds = user.backgroundMediaIds
        let currentKey = activeBgIndex < bgIds.count ? bgIds[activeBgIndex] : nil
        let bgUiImage = currentKey
            .flatMap { viewModel.contactMediaDataById[$0] }
            .flatMap { UIImage(data: $0) }
        let avatarData = user.avatarMediaId.flatMap { viewModel.contactMediaDataById[$0] }

        return ZStack(alignment: .topLeading) {
            ZStack(alignment: .top) {
                Group {
                    if let bgUiImage {
                        Image(uiImage: bgUiImage)
                            .resizable()
                            .scaledToFill()
                            .id(currentKey)
                            .transition(.opacity)
                    } else {
                        LinearGradient(
                            colors: [palette.waveTopStart, palette.waveTopEnd, Color(hex: 0x3D0C14)],
                            startPoint: .topLeading,
                            endPoint: .bottomTrailing
                        )
                    }
                }
                .frame(maxWidth: .infinity)
                .frame(height: bannerHeight)
                .clipped()
            }
            .frame(height: bannerHeight)
            .overlay(alignment: .top) {
                HStack {
                    Button {
                        viewModel.closeUserProfile()
                    } label: {
                        Circle()
                            .fill(Color.black.opacity(0.42))
                            .frame(width: 40, height: 40)
                            .overlay(
                                TelefamLucideIconView(kind: .chevronLeft, color: .white)
                                    .frame(width: 22, height: 22)
                            )
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(TelefamL10n.string("telefam_cd_back"))

                    Spacer()

                    Menu {
                        Button {
                            showNicknameSheet = true
                        } label: {
                            lucideMenuLabel(key: "telefam_menu_give_nickname", icon: .tag, tint: palette.textPrimary)
                        }

                        Button {
                            let link = user.profileLink.isEmpty ? "https://telefam.app/@\(user.username)" : user.profileLink
                            UIPasteboard.general.string = link
                            onShowMessage(TelefamL10n.string("telefam_link_copied"))
                        } label: {
                            lucideMenuLabel(key: "telefam_menu_copy_link", icon: .link2, tint: palette.textPrimary)
                        }

                        Button(role: .destructive) {
                            showBlockAlert = true
                        } label: {
                            lucideMenuLabel(
                                key: user.relation.isBlockedByViewer ? "telefam_menu_unblock" : "telefam_menu_block",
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
                        Circle()
                            .fill(Color.black.opacity(0.42))
                            .frame(width: 40, height: 40)
                            .overlay(
                                TelefamLucideIconView(kind: .ellipsisVertical, color: .white)
                                    .frame(width: 20, height: 20)
                            )
                    }
                    .accessibilityLabel(TelefamL10n.string("telefam_cd_more_options"))
                }
                .padding(.horizontal, 14)
                .padding(.top, 12)
            }
            .overlay(alignment: .bottom) {
                if bgIds.count > 1 {
                    HStack(spacing: 6) {
                        ForEach(bgIds.indices, id: \.self) { idx in
                            Circle()
                                .fill(idx == activeBgIndex ? Color.white : Color.white.opacity(0.45))
                                .frame(width: idx == activeBgIndex ? 8 : 6, height: idx == activeBgIndex ? 8 : 6)
                        }
                    }
                    .padding(.bottom, 14)
                }
            }

            HStack(alignment: .bottom, spacing: 14) {
                Button {
                    showAvatarLightbox = true
                } label: {
                    ZStack {
                        Circle()
                            .fill(palette.homeBodySurface)
                            .frame(width: 108, height: 108)
                        TelefamContactAvatarView(
                            avatarData: avatarData,
                            displayName: user.displayName,
                            palette: palette,
                            size: 100
                        )
                    }
                    .shadow(color: Color.black.opacity(0.22), radius: 8, x: 0, y: 3)
                }
                .buttonStyle(.plain)
                .accessibilityLabel(TelefamL10n.string("telefam_cd_user_avatar"))

                VStack(alignment: .leading, spacing: 3) {
                    Text(user.displayName)
                        .font(.system(size: 20, weight: .bold, design: .rounded))
                        .foregroundStyle(palette.textPrimary)
                        .lineLimit(2)

                    Text("@\(user.username)")
                        .font(.system(size: 13.5, weight: .medium, design: .rounded))
                        .foregroundStyle(palette.homeMutedText)

                    if let nick = user.relation.nickname, !nick.isEmpty {
                        Text(nick)
                            .font(.system(size: 12.5, weight: .semibold, design: .rounded))
                            .foregroundStyle(palette.brandCrimson)
                    }

                    if let country = TelefamCountries.findByIso(user.countryIso) {
                        Text("\(country.flagEmoji) \(country.name)")
                            .font(.system(size: 12.5, weight: .medium, design: .rounded))
                            .foregroundStyle(palette.homeMutedText)
                    }
                }
                .padding(.bottom, 6)

                Spacer()
            }
            .padding(.horizontal, 16)
            .padding(.top, bannerHeight - 50)
        }
    }

    private var identityAndStatsSection: some View {
        VStack(alignment: .leading, spacing: 14) {
            if !user.bio.isEmpty {
                Text(user.bio)
                    .font(.system(size: 14, weight: .regular, design: .rounded))
                    .foregroundStyle(palette.textPrimary)
                    .lineSpacing(3)
            }

            HStack(spacing: 0) {
                statCell(count: user.followersCount, titleKey: "telefam_profile_followers") {
                    viewModel.openConnectionsSheet(targetUserId: user.userId, type: .followers)
                }
                Divider().frame(height: 28)
                statCell(count: user.followingCount, titleKey: "telefam_profile_following") {
                    viewModel.openConnectionsSheet(targetUserId: user.userId, type: .following)
                }
                Divider().frame(height: 28)
                statCell(count: user.subscribersCount, titleKey: "telefam_profile_subscribers") {
                    viewModel.openConnectionsSheet(targetUserId: user.userId, type: .subscribers)
                }
            }
            .padding(.vertical, 8)
            .background(
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .fill(palette.cardBackground)
            )
            .overlay(
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .stroke(palette.dividerColor.opacity(0.45), lineWidth: 0.8)
            )

            HStack(spacing: 10) {
                TelefamRelationshipPillButton(
                    relation: user.relation,
                    palette: palette,
                    action: {
                        viewModel.toggleFollowUser(
                            targetUserId: user.userId,
                            follow: !user.relation.followingByViewer
                        )
                    }
                )
                .frame(maxWidth: .infinity)

                Button {
                    viewModel.openChatWithUser(user)
                } label: {
                    HStack(spacing: 6) {
                        TelefamLucideIconView(kind: .messageCircle, color: palette.textPrimary)
                            .frame(width: 15, height: 15)
                        Text(TelefamL10n.string("telefam_message"))
                            .font(.system(size: 13, weight: .semibold, design: .rounded))
                            .foregroundStyle(palette.textPrimary)
                    }
                    .frame(maxWidth: .infinity, minHeight: 40)
                    .background(Capsule().fill(palette.cardBackground))
                    .overlay(Capsule().stroke(palette.dividerColor, lineWidth: 1))
                }
                .buttonStyle(.plain)

                Button(action: onComingSoon) {
                    HStack(spacing: 6) {
                        TelefamLucideIconView(kind: .crown, color: palette.brandCrimson)
                            .frame(width: 15, height: 15)
                        Text(TelefamL10n.string("telefam_subscribe"))
                            .font(.system(size: 13, weight: .semibold, design: .rounded))
                            .foregroundStyle(palette.brandCrimson)
                    }
                    .frame(maxWidth: .infinity, minHeight: 40)
                    .background(Capsule().fill(palette.homeIconBadgeBg))
                    .overlay(Capsule().stroke(palette.brandCrimson.opacity(0.4), lineWidth: 1))
                }
                .buttonStyle(.plain)
            }
        }
        .padding(.horizontal, 16)
        .padding(.top, 12)
    }

    private func statCell(count: Int, titleKey: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            VStack(spacing: 2) {
                Text(formatCompactCount(count))
                    .font(.system(size: 16, weight: .bold, design: .rounded))
                    .foregroundStyle(palette.textPrimary)
                Text(TelefamL10n.string(titleKey))
                    .font(.system(size: 12, weight: .medium, design: .rounded))
                    .foregroundStyle(palette.homeMutedText)
            }
            .frame(maxWidth: .infinity, minHeight: 48)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }

    private var segmentedTabsRow: some View {
        HStack(spacing: 10) {
            tabPill(tab: .posts, icon: .layoutGrid, titleKey: "telefam_profile_tab_posts")
            tabPill(tab: .reposts, icon: .repeat2, titleKey: "telefam_profile_tab_reposts")
        }
        .padding(.horizontal, 16)
    }

    private func tabPill(tab: TelefamPublicProfileTab, icon: TelefamLucideIconKind, titleKey: String) -> some View {
        let selected = activeFeedTab == tab
        return Button {
            activeFeedTab = tab
        } label: {
            HStack(spacing: 6) {
                TelefamLucideIconView(kind: icon, color: selected ? .white : palette.textPrimary)
                    .frame(width: 15, height: 15)
                Text(TelefamL10n.string(titleKey))
                    .font(.system(size: 13.5, weight: .semibold, design: .rounded))
                    .foregroundStyle(selected ? .white : palette.textPrimary)
            }
            .frame(maxWidth: .infinity, minHeight: 40)
            .background(
                Capsule()
                    .fill(selected ? palette.brandCrimson : palette.cardBackground)
            )
            .overlay(
                Capsule()
                    .stroke(selected ? Color.clear : palette.dividerColor, lineWidth: 1)
            )
        }
        .buttonStyle(.plain)
    }

    private var futurePostsCard: some View {
        VStack(spacing: 10) {
            ZStack {
                Circle()
                    .fill(palette.homeIconBadgeBg)
                    .frame(width: 56, height: 56)
                TelefamLucideIconView(
                    kind: activeFeedTab == .posts ? .layoutGrid : .repeat2,
                    color: palette.brandCrimson
                )
                .frame(width: 24, height: 24)
            }
            Text(TelefamL10n.string(activeFeedTab == .posts ? "telefam_profile_tab_posts" : "telefam_profile_tab_reposts"))
                .font(.system(size: 16, weight: .semibold, design: .rounded))
                .foregroundStyle(palette.textPrimary)
            Text(TelefamL10n.string("telefam_coming_soon"))
                .font(.system(size: 13.5, weight: .regular, design: .rounded))
                .foregroundStyle(palette.homeMutedText)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 36)
        .background(
            RoundedRectangle(cornerRadius: 20, style: .continuous)
                .fill(palette.cardBackground)
        )
        .overlay(
            RoundedRectangle(cornerRadius: 20, style: .continuous)
                .stroke(palette.dividerColor.opacity(0.45), lineWidth: 0.8)
        )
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

    private func formatCompactCount(_ value: Int) -> String {
        if value >= 1_000_000 { return String(format: "%.1fM", Double(value) / 1_000_000.0) }
        if value >= 1_000 { return String(format: "%.1fK", Double(value) / 1_000.0) }
        return "\(value)"
    }
}

private struct TelefamUserAvatarLightboxView: View {
    let avatarData: Data?
    let displayName: String
    let palette: TelefamPalette
    let onDismiss: () -> Void

    var body: some View {
        ZStack(alignment: .topTrailing) {
            Color.black.ignoresSafeArea()
            VStack {
                Spacer()
                if let avatarData, let uiImg = UIImage(data: avatarData) {
                    Image(uiImage: uiImg)
                        .resizable()
                        .scaledToFit()
                        .padding(20)
                } else {
                    TelefamContactAvatarView(
                        avatarData: nil,
                        displayName: displayName,
                        palette: palette,
                        size: 200
                    )
                }
                Spacer()
            }
            .frame(maxWidth: .infinity)

            Button(action: onDismiss) {
                Circle()
                    .fill(Color.white.opacity(0.18))
                    .frame(width: 44, height: 44)
                    .overlay(
                        TelefamLucideIconView(kind: .x, color: .white)
                            .frame(width: 22, height: 22)
                    )
            }
            .buttonStyle(.plain)
            .padding(20)
            .accessibilityLabel(TelefamL10n.string("telefam_close"))
        }
    }
}

private struct TelefamConnectionsSheetView: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let sheetType: TelefamConnectionsListType
    let palette: TelefamPalette

    var body: some View {
        NavigationStack {
            Group {
                if viewModel.isConnectionsLoading {
                    VStack {
                        Spacer()
                        ProgressView().tint(palette.brandCrimson)
                        Spacer()
                    }
                } else if viewModel.connectionsItems.isEmpty {
                    VStack(spacing: 12) {
                        Spacer()
                        TelefamLucideIconView(kind: .users, color: palette.brandCrimson)
                            .frame(width: 34, height: 34)
                        Text(TelefamL10n.string("telefam_contacts_empty"))
                            .font(.system(size: 15, weight: .medium, design: .rounded))
                            .foregroundStyle(palette.homeMutedText)
                        Spacer()
                    }
                } else {
                    ScrollView {
                        LazyVStack(spacing: 10) {
                            ForEach(viewModel.connectionsItems) { item in
                                TelefamContactDirectoryRowView(
                                    contact: item,
                                    avatarData: item.avatarMediaId.flatMap { viewModel.contactMediaDataById[$0] },
                                    palette: palette,
                                    onOpenProfile: {
                                        viewModel.dismissConnectionsSheet()
                                        viewModel.openUserProfile(item)
                                    },
                                    onToggleFollow: {
                                        viewModel.toggleFollowUser(
                                            targetUserId: item.userId,
                                            follow: !item.relation.followingByViewer
                                        )
                                    }
                                )
                                .onAppear {
                                    if item.userId == viewModel.connectionsItems.last?.userId &&
                                        viewModel.hasMoreConnections &&
                                        !viewModel.isConnectionsLoadingMore {
                                        viewModel.loadMoreConnections()
                                    }
                                }
                            }
                            if viewModel.isConnectionsLoadingMore {
                                ProgressView().tint(palette.brandCrimson).padding(.vertical, 12)
                            }
                        }
                        .padding(16)
                    }
                }
            }
            .background(palette.homeBodySurface.ignoresSafeArea())
            .navigationTitle(sheetTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(TelefamL10n.string("telefam_close")) {
                        viewModel.dismissConnectionsSheet()
                    }
                    .foregroundStyle(palette.brandCrimson)
                }
            }
        }
    }

    private var sheetTitle: String {
        switch sheetType {
        case .followers: return TelefamL10n.string("telefam_profile_followers")
        case .following: return TelefamL10n.string("telefam_profile_following")
        case .subscribers: return TelefamL10n.string("telefam_profile_subscribers")
        }
    }
}

private struct TelefamNicknameSheetView: View {
    let initialNickname: String
    let palette: TelefamPalette
    let onSave: (String) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var text: String = ""

    var body: some View {
        NavigationStack {
            VStack(spacing: 16) {
                TextField(TelefamL10n.string("telefam_nickname_hint"), text: $text)
                    .padding(12)
                    .background(
                        RoundedRectangle(cornerRadius: 12, style: .continuous)
                            .fill(palette.inputSurface)
                    )
                    .overlay(
                        RoundedRectangle(cornerRadius: 12, style: .continuous)
                            .stroke(palette.dividerColor, lineWidth: 1)
                    )
                    .onChange(of: text) { next in
                        if next.count > 40 {
                            text = String(next.prefix(40))
                        }
                    }

                Spacer()
            }
            .padding(20)
            .background(palette.homeBodySurface.ignoresSafeArea())
            .navigationTitle(TelefamL10n.string("telefam_menu_give_nickname"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(TelefamL10n.string("telefam_cancel")) { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(TelefamL10n.string("telefam_save")) {
                        onSave(TelefamClientProfileSanitizer.sanitizeNickname(text))
                        dismiss()
                    }
                    .foregroundStyle(palette.brandCrimson)
                }
            }
        }
        .onAppear {
            text = initialNickname
        }
    }
}

struct TelefamReportUserSheetView: View {
    let palette: TelefamPalette
    let onSubmit: (String, String) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var step: Int = 1
    @State private var selectedReason: String = "SPAM_BOT"
    @State private var details: String = ""

    private let reasons: [(code: String, key: String)] = [
        ("SPAM_BOT", "telefam_report_reason_spam"),
        ("HARASSMENT", "telefam_report_reason_harassment"),
        ("IMPERSONATION", "telefam_report_reason_impersonation"),
        ("SCAM_FRAUD", "telefam_report_reason_scam"),
        ("INAPPROPRIATE", "telefam_report_reason_inappropriate"),
        ("OTHER", "telefam_report_reason_other")
    ]

    var body: some View {
        NavigationStack {
            VStack(spacing: 16) {
                if step == 1 {
                    Text(TelefamL10n.string("telefam_report_step_reason"))
                        .font(.system(size: 15, weight: .semibold, design: .rounded))
                        .foregroundStyle(palette.textPrimary)
                        .frame(maxWidth: .infinity, alignment: .leading)

                    ScrollView {
                        VStack(spacing: 8) {
                            ForEach(reasons, id: \.code) { item in
                                let selected = selectedReason == item.code
                                Button {
                                    selectedReason = item.code
                                } label: {
                                    HStack {
                                        Text(TelefamL10n.string(item.key))
                                            .font(.system(size: 14.5, weight: .medium, design: .rounded))
                                            .foregroundStyle(palette.textPrimary)
                                        Spacer()
                                        Circle()
                                            .strokeBorder(selected ? palette.brandCrimson : palette.dividerColor, lineWidth: selected ? 6 : 1.5)
                                            .frame(width: 20, height: 20)
                                    }
                                    .padding(14)
                                    .background(
                                        RoundedRectangle(cornerRadius: 12, style: .continuous)
                                            .fill(palette.cardBackground)
                                    )
                                }
                                .buttonStyle(.plain)
                            }
                        }
                    }

                    Button {
                        step = 2
                    } label: {
                        Text(TelefamL10n.string("telefam_next"))
                            .font(.system(size: 15, weight: .bold, design: .rounded))
                            .foregroundStyle(.white)
                            .frame(maxWidth: .infinity, minHeight: 48)
                            .background(Capsule().fill(palette.brandCrimson))
                    }
                    .buttonStyle(.plain)

                } else if step == 2 {
                    Text(TelefamL10n.string("telefam_report_step_details"))
                        .font(.system(size: 15, weight: .semibold, design: .rounded))
                        .foregroundStyle(palette.textPrimary)
                        .frame(maxWidth: .infinity, alignment: .leading)

                    TextEditor(text: $details)
                        .frame(minHeight: 130)
                        .padding(10)
                        .background(
                            RoundedRectangle(cornerRadius: 14, style: .continuous)
                                .fill(palette.inputSurface)
                        )
                        .overlay(
                            RoundedRectangle(cornerRadius: 14, style: .continuous)
                                .stroke(palette.dividerColor, lineWidth: 1)
                        )
                        .onChange(of: details) { next in
                            if next.count > 400 {
                                details = String(next.prefix(400))
                            }
                        }

                    Spacer()

                    HStack(spacing: 12) {
                        Button {
                            step = 1
                        } label: {
                            Text(TelefamL10n.string("telefam_back"))
                                .font(.system(size: 15, weight: .semibold, design: .rounded))
                                .foregroundStyle(palette.textPrimary)
                                .frame(maxWidth: .infinity, minHeight: 48)
                                .background(Capsule().stroke(palette.dividerColor, lineWidth: 1))
                        }
                        .buttonStyle(.plain)

                        Button {
                            onSubmit(selectedReason, TelefamClientProfileSanitizer.sanitizeReportDetails(details))
                            step = 3
                        } label: {
                            Text(TelefamL10n.string("telefam_submit"))
                                .font(.system(size: 15, weight: .bold, design: .rounded))
                                .foregroundStyle(.white)
                                .frame(maxWidth: .infinity, minHeight: 48)
                                .background(Capsule().fill(palette.brandCrimson))
                        }
                        .buttonStyle(.plain)
                    }
                } else {
                    Spacer()
                    TelefamLucideIconView(kind: .checkCircle2, color: palette.emeraldBezelMid)
                        .frame(width: 56, height: 56)
                    Text(TelefamL10n.string("telefam_report_submitted_title"))
                        .font(.system(size: 19, weight: .bold, design: .rounded))
                        .foregroundStyle(palette.textPrimary)
                    Text(TelefamL10n.string("telefam_report_submitted_body"))
                        .font(.system(size: 14, weight: .regular, design: .rounded))
                        .foregroundStyle(palette.homeMutedText)
                        .multilineTextAlignment(.center)
                    Spacer()
                    Button {
                        dismiss()
                    } label: {
                        Text(TelefamL10n.string("telefam_done"))
                            .font(.system(size: 15, weight: .bold, design: .rounded))
                            .foregroundStyle(.white)
                            .frame(maxWidth: .infinity, minHeight: 48)
                            .background(Capsule().fill(palette.brandCrimson))
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(20)
            .background(palette.homeBodySurface.ignoresSafeArea())
            .navigationTitle(TelefamL10n.string("telefam_report_title"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(TelefamL10n.string("telefam_close")) { dismiss() }
                }
            }
        }
    }
}

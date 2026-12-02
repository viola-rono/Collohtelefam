import SwiftUI
import TelefamShared
import UIKit

struct TelefamHomeView: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    @Environment(\.colorScheme) private var colorScheme
    @Environment(\.horizontalSizeClass) private var horizontalSizeClass
    @State private var toastMessage: String?
    @State private var toastHideTask: Task<Void, Never>?

    var body: some View {
        let palette = TelefamPalette.resolve(for: colorScheme)
        let isDark = (colorScheme == .dark)
        let isWide = (horizontalSizeClass == .regular)
        let isProfile = (viewModel.activeHomeTab == .profile)
        let selectedProfile = viewModel.selectedUserProfile
        let useBodyContainerColor = (viewModel.activeHomeOverlay != .none || selectedProfile != nil || isProfile)

        ZStack(alignment: .bottom) {
            (useBodyContainerColor ? palette.homeBodySurface : palette.homeHeaderCrimson)
                .ignoresSafeArea()

            if isWide {
                HStack(spacing: 0) {
                    TelefamAdaptiveRail(
                        activeTab: viewModel.activeHomeTab,
                        avatarData: viewModel.avatarData,
                        ownerName: viewModel.profile?.displayName ?? "",
                        palette: palette,
                        onSelectTab: { next in
                            if viewModel.activeHomeOverlay != .none {
                                viewModel.closeHomeOverlay()
                            }
                            if viewModel.selectedUserProfile != nil {
                                viewModel.closeUserProfile()
                            }
                            viewModel.selectHomeTab(next)
                        },
                        onPostTap: {
                            if viewModel.activeHomeOverlay != .none {
                                viewModel.closeHomeOverlay()
                            }
                            if viewModel.selectedUserProfile != nil {
                                viewModel.closeUserProfile()
                            }
                            viewModel.selectHomeTab(.post)
                            triggerComingSoon()
                        }
                    )

                    if viewModel.activeHomeOverlay == .privacySettings {
                        TelefamPrivacySettingsView(
                            settings: viewModel.privacySettings,
                            isDark: isDark,
                            palette: palette,
                            onBack: { viewModel.closeHomeOverlay() },
                            onUpdateSettings: { viewModel.updatePrivacySettings($0) }
                        )
                    } else if viewModel.activeHomeOverlay == .themesAndBubbles {
                        TelefamThemesView(
                            appearance: viewModel.appearanceSettings,
                            isDark: isDark,
                            palette: palette,
                            onBack: { viewModel.closeHomeOverlay() },
                            onSelectTheme: { viewModel.selectWallpaperTheme($0) },
                            onSelectBubbleColor: { viewModel.selectBubbleColor($0) }
                        )
                    } else if let selectedProfile {
                        TelefamUserProfileView(
                            viewModel: viewModel,
                            user: selectedProfile,
                            palette: palette,
                            onShowMessage: showToast,
                            onComingSoon: triggerComingSoon
                        )
                    } else if isProfile {
                        TelefamProfileView(
                            viewModel: viewModel,
                            palette: palette,
                            onComingSoon: triggerComingSoon
                        )
                    } else if viewModel.activeHomeTab == .contacts {
                        TelefamContactsView(
                            viewModel: viewModel,
                            isDark: isDark,
                            palette: palette,
                            onToggleTheme: { viewModel.toggleThemeMode(currentlyDark: isDark) }
                        )
                    } else {
                        VStack(spacing: 0) {
                            TelefamHomeTopBar(
                                isDark: isDark,
                                palette: palette,
                                onSearchTap: triggerComingSoon,
                                onToggleTheme: { viewModel.toggleThemeMode(currentlyDark: isDark) },
                                onNotificationsTap: triggerComingSoon,
                                onOpenPrivacySettings: { viewModel.openHomeOverlay(.privacySettings) },
                                onOpenThemes: { viewModel.openHomeOverlay(.themesAndBubbles) },
                                onComingSoon: triggerComingSoon
                            )

                            TelefamHomeSheetBody(
                                activeTab: viewModel.activeHomeTab,
                                appearanceThemeId: viewModel.appearanceSettings.themeId,
                                isDark: isDark,
                                palette: palette,
                                onStartChatTap: triggerComingSoon
                            )
                        }
                        .background(palette.homeHeaderCrimson)
                    }
                }
            } else {
                VStack(spacing: 0) {
                    if viewModel.activeHomeOverlay == .privacySettings {
                        TelefamPrivacySettingsView(
                            settings: viewModel.privacySettings,
                            isDark: isDark,
                            palette: palette,
                            onBack: { viewModel.closeHomeOverlay() },
                            onUpdateSettings: { viewModel.updatePrivacySettings($0) }
                        )
                    } else if viewModel.activeHomeOverlay == .themesAndBubbles {
                        TelefamThemesView(
                            appearance: viewModel.appearanceSettings,
                            isDark: isDark,
                            palette: palette,
                            onBack: { viewModel.closeHomeOverlay() },
                            onSelectTheme: { viewModel.selectWallpaperTheme($0) },
                            onSelectBubbleColor: { viewModel.selectBubbleColor($0) }
                        )
                    } else if let selectedProfile {
                        TelefamUserProfileView(
                            viewModel: viewModel,
                            user: selectedProfile,
                            palette: palette,
                            onShowMessage: showToast,
                            onComingSoon: triggerComingSoon
                        )
                    } else if isProfile {
                        TelefamProfileView(
                            viewModel: viewModel,
                            palette: palette,
                            onComingSoon: triggerComingSoon
                        )
                    } else if viewModel.activeHomeTab == .contacts {
                        TelefamContactsView(
                            viewModel: viewModel,
                            isDark: isDark,
                            palette: palette,
                            onToggleTheme: { viewModel.toggleThemeMode(currentlyDark: isDark) }
                        )
                    } else {
                        TelefamHomeTopBar(
                            isDark: isDark,
                            palette: palette,
                            onSearchTap: triggerComingSoon,
                            onToggleTheme: { viewModel.toggleThemeMode(currentlyDark: isDark) },
                            onNotificationsTap: triggerComingSoon,
                            onOpenPrivacySettings: { viewModel.openHomeOverlay(.privacySettings) },
                            onOpenThemes: { viewModel.openHomeOverlay(.themesAndBubbles) },
                            onComingSoon: triggerComingSoon
                        )

                        TelefamHomeSheetBody(
                            activeTab: viewModel.activeHomeTab,
                            appearanceThemeId: viewModel.appearanceSettings.themeId,
                            isDark: isDark,
                            palette: palette,
                            onStartChatTap: triggerComingSoon
                        )
                    }

                    if selectedProfile == nil && viewModel.activeHomeOverlay == .none {
                        TelefamHomeBottomBar(
                            activeTab: viewModel.activeHomeTab,
                            avatarData: viewModel.avatarData,
                            ownerName: viewModel.profile?.displayName ?? "",
                            isDark: isDark,
                            palette: palette,
                            onSelectTab: { viewModel.selectHomeTab($0) },
                            onPostTap: {
                                viewModel.selectHomeTab(.post)
                                triggerComingSoon()
                            }
                        )
                    }
                }
            }

            if let toastMessage {
                Text(toastMessage)
                    .font(.system(size: 14, weight: .semibold, design: .rounded))
                    .foregroundStyle(.white)
                    .multilineTextAlignment(.center)
                    .padding(.horizontal, 18)
                    .padding(.vertical, 10)
                    .background(
                        Capsule()
                            .fill(Color.black.opacity(0.86))
                    )
                    .padding(.horizontal, 24)
                    .padding(.bottom, isWide ? 24 : 92)
                    .transition(.move(edge: .bottom).combined(with: .opacity))
            }
        }
        .animation(.easeInOut(duration: 0.2), value: toastMessage)
        .onChange(of: viewModel.profileMessage) { nextMsg in
            guard let nextMsg, !nextMsg.isEmpty else { return }
            showToast(nextMsg)
            viewModel.clearProfileMessage()
        }
    }

    private func triggerComingSoon() {
        showToast(TelefamL10n.string("telefam_coming_soon"))
    }

    private func showToast(_ message: String) {
        toastHideTask?.cancel()
        toastMessage = message
        toastHideTask = Task {
            try? await Task.sleep(nanoseconds: 2_000_000_000)
            if !Task.isCancelled {
                toastMessage = nil
            }
        }
    }
}

private struct TelefamHomeTopBar: View {
    let isDark: Bool
    let palette: TelefamPalette
    let onSearchTap: () -> Void
    let onToggleTheme: () -> Void
    let onNotificationsTap: () -> Void
    let onOpenPrivacySettings: () -> Void
    let onOpenThemes: () -> Void
    let onComingSoon: () -> Void

    var body: some View {
        HStack(spacing: 8) {
            Button(action: onSearchTap) {
                HStack(spacing: 10) {
                    TelefamLucideIconView(kind: .search, color: palette.homeSearchText)
                        .frame(width: 18, height: 18)
                    Text(TelefamL10n.string("telefam_home_search_placeholder"))
                        .font(.system(size: 14, weight: .regular, design: .rounded))
                        .foregroundStyle(palette.homeSearchText)
                        .lineLimit(1)
                    Spacer(minLength: 0)
                }
                .padding(.horizontal, 14)
                .frame(height: 44)
                .background(
                    Capsule()
                        .fill(palette.homeSearchPillSurface)
                )
            }
            .buttonStyle(.plain)
            .accessibilityLabel(TelefamL10n.string("telefam_cd_search"))

            Button(action: onToggleTheme) {
                HStack(spacing: 6) {
                    TelefamLucideIconView(
                        kind: isDark ? .moon : .sun,
                        color: palette.homeThemePillIcon
                    )
                    .frame(width: 15, height: 15)
                    Text(TelefamL10n.string(isDark ? "telefam_theme_dark" : "telefam_theme_light"))
                        .font(.system(size: 12.5, weight: .medium, design: .rounded))
                        .foregroundStyle(palette.homeThemePillText)
                        .lineLimit(1)
                }
                .padding(.horizontal, 11)
                .frame(minHeight: 36)
                .background(
                    Capsule()
                        .fill(palette.homeThemePillSurface)
                )
                .overlay(
                    Capsule()
                        .stroke(palette.homeThemePillBorder, lineWidth: 1)
                )
            }
            .buttonStyle(.plain)
            .accessibilityLabel(TelefamL10n.string("telefam_cd_theme_toggle"))

            Button(action: onNotificationsTap) {
                TelefamLucideIconView(kind: .bell, color: .white)
                    .frame(width: 22, height: 22)
                    .frame(width: 42, height: 42)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(TelefamL10n.string("telefam_cd_notifications"))

            Menu {
                Button(action: onOpenPrivacySettings) {
                    lucideMenuLabel(key: "telefam_menu_privacy_settings", icon: .shield, tint: palette.brandCrimson)
                }
                Button(action: onOpenThemes) {
                    lucideMenuLabel(key: "telefam_menu_themes_bubbles", icon: .palette, tint: palette.brandCrimson)
                }
                Divider()
                Button(action: onComingSoon) {
                    lucideMenuLabel(key: "telefam_menu_archived", icon: .archive, tint: palette.textSecondary)
                }
                Button(action: onComingSoon) {
                    lucideMenuLabel(key: "telefam_menu_message_requests", icon: .mail, tint: palette.textSecondary)
                }
                Button(action: onComingSoon) {
                    lucideMenuLabel(key: "telefam_menu_locked_chats", icon: .lock, tint: palette.textSecondary)
                }
            } label: {
                TelefamLucideIconView(kind: .ellipsisVertical, color: .white)
                    .frame(width: 22, height: 22)
                    .frame(width: 42, height: 42)
                    .contentShape(Rectangle())
            }
            .accessibilityLabel(TelefamL10n.string("telefam_cd_more_options"))
        }
        .padding(.leading, 14)
        .padding(.trailing, 8)
        .padding(.top, 8)
        .padding(.bottom, 14)
    }

    @MainActor
    @ViewBuilder
    private func lucideMenuLabel(key: String, icon: TelefamLucideIconKind, tint: Color) -> some View {
        if let uiImg = ImageRenderer(
            content: TelefamLucideIconView(kind: icon, color: tint)
                .frame(width: 18, height: 18)
        ).uiImage {
            Label {
                Text(TelefamL10n.string(key))
            } icon: {
                Image(uiImage: uiImg)
            }
        } else {
            Text(TelefamL10n.string(key))
        }
    }
}

private struct TelefamHomeSheetBody: View {
    let activeTab: TelefamHomeTab
    let appearanceThemeId: String
    let isDark: Bool
    let palette: TelefamPalette
    let onStartChatTap: () -> Void

    var body: some View {
        let customWallpaper = appearanceThemeId != "classic_crimson"
        let resolvedTheme = TelefamThemesCatalog.resolveTheme(appearanceThemeId)

        ZStack {
            TopRoundedShape(radius: 24)
                .fill(palette.homeBodySurface)

            if customWallpaper {
                TelefamThemeWallpaperLayer(theme: resolvedTheme, isDark: isDark)
                    .clipShape(TopRoundedShape(radius: 24))
            }

            VStack(spacing: 0) {
                switch activeTab {
                case .chats:
                    ZStack {
                        Circle()
                            .fill(palette.homeIconBadgeBg)
                            .frame(width: 68, height: 68)
                        TelefamLucideIconView(kind: .messagesSquare, color: palette.brandCrimson)
                            .frame(width: 28, height: 28)
                    }
                    .accessibilityLabel(TelefamL10n.string("telefam_cd_chats_empty"))

                    Spacer().frame(height: 18)

                    Text(TelefamL10n.string("telefam_home_empty_title"))
                        .font(.system(size: 19, weight: .semibold, design: .rounded))
                        .foregroundStyle(palette.textPrimary)
                        .multilineTextAlignment(.center)

                    Spacer().frame(height: 8)

                    Text(TelefamL10n.string("telefam_home_empty_subtitle"))
                        .font(.system(size: 13.5, weight: .regular, design: .rounded))
                        .foregroundStyle(palette.homeMutedText)
                        .multilineTextAlignment(.center)

                    Spacer().frame(height: 22)

                    Button(action: onStartChatTap) {
                        HStack(spacing: 10) {
                            TelefamLucideIconView(kind: .messageSquarePlus, color: .white)
                                .frame(width: 19, height: 19)
                            Text(TelefamL10n.string("telefam_home_start_chat"))
                                .font(.system(size: 14.5, weight: .semibold, design: .rounded))
                                .foregroundStyle(.white)
                        }
                        .padding(.horizontal, 24)
                        .frame(height: 48)
                        .background(
                            Capsule()
                                .fill(
                                    LinearGradient(
                                        colors: [palette.buttonGradientTop, palette.buttonGradientBottom],
                                        startPoint: .top,
                                        endPoint: .bottom
                                    )
                                )
                                .shadow(color: palette.brandCrimson.opacity(0.45), radius: 10, x: 0, y: 4)
                        )
                    }
                    .buttonStyle(.plain)

                case .contacts:
                    ComingSoonTabBlock(
                        icon: .users,
                        title: TelefamL10n.string("telefam_nav_contacts"),
                        palette: palette
                    )

                case .post:
                    ComingSoonTabBlock(
                        icon: .plus,
                        title: TelefamL10n.string("telefam_nav_post"),
                        palette: palette
                    )

                case .feeds:
                    ComingSoonTabBlock(
                        icon: .feedsStack,
                        title: TelefamL10n.string("telefam_nav_feeds"),
                        palette: palette
                    )

                case .profile:
                    EmptyView()
                }
            }
            .padding(.horizontal, 24)
            .padding(.vertical, customWallpaper ? 28 : 0)
            .frame(maxWidth: 420)
            .background {
                if customWallpaper {
                    RoundedRectangle(cornerRadius: 24, style: .continuous)
                        .fill(palette.homeBodySurface.opacity(isDark ? 0.78 : 0.86))
                }
            }
            .padding(.horizontal, customWallpaper ? 20 : 0)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}

private struct ComingSoonTabBlock: View {
    let icon: TelefamLucideIconKind
    let title: String
    let palette: TelefamPalette

    var body: some View {
        VStack(spacing: 0) {
            ZStack {
                Circle()
                    .fill(palette.homeIconBadgeBg)
                    .frame(width: 68, height: 68)
                TelefamLucideIconView(kind: icon, color: palette.brandCrimson)
                    .frame(width: 28, height: 28)
            }

            Spacer().frame(height: 16)

            Text(title)
                .font(.system(size: 19, weight: .semibold, design: .rounded))
                .foregroundStyle(palette.textPrimary)

            Spacer().frame(height: 6)

            Text(TelefamL10n.string("telefam_coming_soon"))
                .font(.system(size: 13.5, weight: .regular, design: .rounded))
                .foregroundStyle(palette.homeMutedText)
        }
    }
}

private struct TelefamSmallOwnerAvatarView: View {
    let avatarData: Data?
    let ownerName: String
    let selected: Bool
    let palette: TelefamPalette

    var body: some View {
        let tint = selected ? palette.homeHeaderCrimson : palette.homeNavInactive
        let uiImg = avatarData.flatMap { UIImage(data: $0) }
        let initial = ownerName.first(where: { !$0.isWhitespace }).map { String($0).uppercased() } ?? "T"

        ZStack {
            if let uiImg {
                Image(uiImage: uiImg)
                    .resizable()
                    .scaledToFill()
                    .frame(width: 20, height: 20)
                    .clipShape(Circle())
            } else {
                Circle()
                    .fill(palette.homeHeaderCrimson.opacity(0.85))
                    .frame(width: 20, height: 20)
                    .overlay(
                        Text(initial)
                            .font(.system(size: 10, weight: .bold, design: .rounded))
                            .foregroundStyle(.white)
                    )
            }
        }
        .frame(width: 24, height: 24)
        .overlay(
            Circle()
                .stroke(tint, lineWidth: selected ? 2.0 : 1.2)
        )
    }
}

private struct TelefamHomeBottomBar: View {
    let activeTab: TelefamHomeTab
    let avatarData: Data?
    let ownerName: String
    let isDark: Bool
    let palette: TelefamPalette
    let onSelectTab: (TelefamHomeTab) -> Void
    let onPostTap: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            if !isDark {
                Rectangle()
                    .fill(palette.dividerColor.opacity(0.6))
                    .frame(height: 0.7)
            }
            HStack(spacing: 0) {
                navButton(
                    tab: .chats,
                    label: TelefamL10n.string("telefam_nav_chats"),
                    icon: activeTab == .chats ? .messageSquareFilled : .messageSquare
                )
                navButton(
                    tab: .contacts,
                    label: TelefamL10n.string("telefam_nav_contacts"),
                    icon: .users
                )

                Button(action: onPostTap) {
                    VStack(spacing: 3) {
                        ZStack {
                            Circle()
                                .fill(palette.homeHeaderCrimson)
                                .frame(width: 44, height: 44)
                                .shadow(color: palette.brandCrimson.opacity(0.45), radius: 8, x: 0, y: 3)
                            TelefamLucideIconView(kind: .plus, color: .white, lineWidth: 2.4)
                                .frame(width: 22, height: 22)
                        }
                        Text(TelefamL10n.string("telefam_nav_post"))
                            .font(.system(size: 11, weight: activeTab == .post ? .semibold : .medium, design: .rounded))
                            .foregroundStyle(activeTab == .post ? palette.homeHeaderCrimson : palette.homeNavInactive)
                    }
                    .frame(maxWidth: .infinity, minHeight: 58)
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)

                navButton(
                    tab: .feeds,
                    label: TelefamL10n.string("telefam_nav_feeds"),
                    icon: .feedsStack
                )

                avatarNavButton(
                    tab: .profile,
                    label: TelefamL10n.string("telefam_nav_profile")
                )
            }
            .padding(.horizontal, 6)
            .padding(.top, 8)
            .padding(.bottom, 6)
        }
        .background(palette.homeBottomBarSurface.ignoresSafeArea(edges: .bottom))
    }

    private func navButton(tab: TelefamHomeTab, label: String, icon: TelefamLucideIconKind) -> some View {
        let selected = activeTab == tab
        let tint = selected ? palette.homeHeaderCrimson : palette.homeNavInactive
        return Button {
            onSelectTab(tab)
        } label: {
            VStack(spacing: 4) {
                TelefamLucideIconView(kind: icon, color: tint)
                    .frame(width: 21, height: 21)
                Text(label)
                    .font(.system(size: 11, weight: selected ? .semibold : .medium, design: .rounded))
                    .foregroundStyle(tint)
            }
            .frame(maxWidth: .infinity, minHeight: 48)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }

    private func avatarNavButton(tab: TelefamHomeTab, label: String) -> some View {
        let selected = activeTab == tab
        let tint = selected ? palette.homeHeaderCrimson : palette.homeNavInactive
        return Button {
            onSelectTab(tab)
        } label: {
            VStack(spacing: 3) {
                TelefamSmallOwnerAvatarView(
                    avatarData: avatarData,
                    ownerName: ownerName,
                    selected: selected,
                    palette: palette
                )
                Text(label)
                    .font(.system(size: 11, weight: selected ? .semibold : .medium, design: .rounded))
                    .foregroundStyle(tint)
            }
            .frame(maxWidth: .infinity, minHeight: 48)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}

private struct TelefamAdaptiveRail: View {
    let activeTab: TelefamHomeTab
    let avatarData: Data?
    let ownerName: String
    let palette: TelefamPalette
    let onSelectTab: (TelefamHomeTab) -> Void
    let onPostTap: () -> Void

    var body: some View {
        VStack(spacing: 16) {
            Button(action: onPostTap) {
                ZStack {
                    Circle()
                        .fill(palette.homeHeaderCrimson)
                        .frame(width: 48, height: 48)
                        .shadow(color: palette.brandCrimson.opacity(0.45), radius: 8, x: 0, y: 3)
                    TelefamLucideIconView(kind: .plus, color: .white, lineWidth: 2.4)
                        .frame(width: 22, height: 22)
                }
            }
            .buttonStyle(.plain)
            .accessibilityLabel(TelefamL10n.string("telefam_nav_post"))

            railButton(.chats, label: TelefamL10n.string("telefam_nav_chats"), icon: activeTab == .chats ? .messageSquareFilled : .messageSquare)
            railButton(.contacts, label: TelefamL10n.string("telefam_nav_contacts"), icon: .users)
            railButton(.feeds, label: TelefamL10n.string("telefam_nav_feeds"), icon: .feedsStack)
            Spacer()
            Button {
                onSelectTab(.profile)
            } label: {
                let selected = activeTab == .profile
                let tint = selected ? palette.homeHeaderCrimson : palette.homeNavInactive
                VStack(spacing: 4) {
                    TelefamSmallOwnerAvatarView(
                        avatarData: avatarData,
                        ownerName: ownerName,
                        selected: selected,
                        palette: palette
                    )
                    Text(TelefamL10n.string("telefam_nav_profile"))
                        .font(.system(size: 11, weight: selected ? .semibold : .medium, design: .rounded))
                        .foregroundStyle(tint)
                }
                .frame(maxWidth: .infinity, minHeight: 52)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
        }
        .padding(.vertical, 18)
        .frame(width: 86)
        .background(palette.homeBottomBarSurface.ignoresSafeArea())
    }

    private func railButton(_ tab: TelefamHomeTab, label: String, icon: TelefamLucideIconKind) -> some View {
        let selected = activeTab == tab
        let tint = selected ? palette.homeHeaderCrimson : palette.homeNavInactive
        return Button {
            onSelectTab(tab)
        } label: {
            VStack(spacing: 4) {
                TelefamLucideIconView(kind: icon, color: tint)
                    .frame(width: 21, height: 21)
                Text(label)
                    .font(.system(size: 11, weight: selected ? .semibold : .medium, design: .rounded))
                    .foregroundStyle(tint)
            }
            .frame(maxWidth: .infinity, minHeight: 52)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}

private struct TopRoundedShape: Shape {
    let radius: CGFloat

    func path(in rect: CGRect) -> Path {
        var path = Path()
        let r = min(radius, min(rect.width, rect.height) / 2)
        path.move(to: CGPoint(x: 0, y: rect.height))
        path.addLine(to: CGPoint(x: 0, y: r))
        path.addQuadCurve(to: CGPoint(x: r, y: 0), control: CGPoint(x: 0, y: 0))
        path.addLine(to: CGPoint(x: rect.width - r, y: 0))
        path.addQuadCurve(to: CGPoint(x: rect.width, y: r), control: CGPoint(x: rect.width, y: 0))
        path.addLine(to: CGPoint(x: rect.width, y: rect.height))
        path.closeSubpath()
        return path
    }
}

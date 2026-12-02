import SwiftUI
import TelefamShared
import UIKit

struct TelefamContactsView: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let isDark: Bool
    let palette: TelefamPalette
    let onToggleTheme: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            contactsCrimsonHeader
            contactsDirectorySheet
        }
        .background(palette.homeHeaderCrimson)
        .onAppear {
            if viewModel.contactsItems.isEmpty && !viewModel.isContactsInitialLoading {
                viewModel.selectContactsTab(viewModel.contactsTab)
            }
        }
    }

    private var contactsCrimsonHeader: some View {
        VStack(spacing: 12) {
            HStack(spacing: 8) {
                HStack(spacing: 10) {
                    TelefamLucideIconView(kind: .search, color: palette.homeSearchText)
                        .frame(width: 18, height: 18)

                    TextField(
                        TelefamL10n.string("telefam_contacts_search_placeholder"),
                        text: Binding(
                            get: { viewModel.contactsSearchQuery },
                            set: { viewModel.updateContactsSearchQuery($0) }
                        )
                    )
                    .font(.system(size: 14, weight: .regular, design: .rounded))
                    .foregroundStyle(palette.textPrimary)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()

                    if !viewModel.contactsSearchQuery.isEmpty {
                        Button {
                            viewModel.updateContactsSearchQuery("")
                        } label: {
                            TelefamLucideIconView(kind: .x, color: palette.homeSearchText)
                                .frame(width: 15, height: 15)
                                .frame(width: 28, height: 28)
                        }
                        .buttonStyle(.plain)
                        .accessibilityLabel(TelefamL10n.string("telefam_close"))
                    }
                }
                .padding(.horizontal, 14)
                .frame(height: 44)
                .background(
                    Capsule()
                        .fill(palette.homeSearchPillSurface)
                )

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
            }
            .padding(.horizontal, 14)

            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(TelefamContactsTab.allCases, id: \.self) { tab in
                        let selected = viewModel.contactsTab == tab
                        Button {
                            viewModel.selectContactsTab(tab)
                        } label: {
                            Text(tabLabel(tab))
                                .font(.system(size: 13, weight: .semibold, design: .rounded))
                                .foregroundStyle(selected ? palette.brandCrimson : .white)
                                .padding(.horizontal, 16)
                                .frame(minHeight: 36)
                                .background(
                                    Capsule()
                                        .fill(selected ? Color.white : Color.white.opacity(0.14))
                                )
                                .overlay(
                                    Capsule()
                                        .stroke(selected ? Color.white : Color.white.opacity(0.28), lineWidth: 1)
                                )
                        }
                        .buttonStyle(.plain)
                    }
                }
                .padding(.horizontal, 14)
            }
        }
        .padding(.top, 8)
        .padding(.bottom, 14)
    }

    private var contactsDirectorySheet: some View {
        ZStack(alignment: .top) {
            ContactsTopRoundedShape(radius: 24)
                .fill(palette.homeBodySurface)

            ScrollView {
                LazyVStack(alignment: .leading, spacing: 10) {
                    Text(tabLabel(viewModel.contactsTab))
                        .font(.system(size: 15, weight: .bold, design: .rounded))
                        .foregroundStyle(palette.textPrimary)
                        .padding(.horizontal, 4)
                        .padding(.bottom, 4)

                    if viewModel.isContactsInitialLoading {
                        ForEach(0..<6, id: \.self) { _ in
                            TelefamContactSkeletonRowView(palette: palette)
                        }
                    } else if viewModel.contactsItems.isEmpty {
                        VStack(spacing: 12) {
                            ZStack {
                                Circle()
                                    .fill(palette.homeIconBadgeBg)
                                    .frame(width: 60, height: 60)
                                TelefamLucideIconView(kind: .users, color: palette.brandCrimson)
                                    .frame(width: 26, height: 26)
                            }
                            Text(TelefamL10n.string("telefam_contacts_empty"))
                                .font(.system(size: 15, weight: .semibold, design: .rounded))
                                .foregroundStyle(palette.homeMutedText)
                        }
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 56)
                    } else {
                        ForEach(viewModel.contactsItems) { contact in
                            TelefamContactDirectoryRowView(
                                contact: contact,
                                avatarData: contact.avatarMediaId.flatMap { viewModel.contactMediaDataById[$0] },
                                palette: palette,
                                onOpenProfile: {
                                    viewModel.openUserProfile(contact)
                                },
                                onToggleFollow: {
                                    viewModel.toggleFollowUser(
                                        targetUserId: contact.userId,
                                        follow: !contact.relation.followingByViewer
                                    )
                                }
                            )
                            .onAppear {
                                if contact.userId == viewModel.contactsItems.last?.userId &&
                                    viewModel.hasMoreContacts &&
                                    !viewModel.isContactsLoadingMore {
                                    viewModel.loadMoreContacts()
                                }
                            }
                        }

                        if viewModel.isContactsLoadingMore {
                            HStack {
                                Spacer()
                                ProgressView()
                                    .tint(palette.brandCrimson)
                                Spacer()
                            }
                            .padding(.vertical, 12)
                        }
                    }
                }
                .padding(.horizontal, 16)
                .padding(.top, 18)
                .padding(.bottom, 24)
                .frame(maxWidth: 720)
                .frame(maxWidth: .infinity)
            }
            .refreshable {
                await viewModel.refreshContacts()
            }
            .clipShape(ContactsTopRoundedShape(radius: 24))
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }

    private func tabLabel(_ tab: TelefamContactsTab) -> String {
        switch tab {
        case .all: return TelefamL10n.string("telefam_contacts_tab_all")
        case .suggestions: return TelefamL10n.string("telefam_contacts_tab_suggestions")
        case .followers: return TelefamL10n.string("telefam_contacts_tab_followers")
        case .following: return TelefamL10n.string("telefam_contacts_tab_following")
        }
    }
}

struct TelefamContactDirectoryRowView: View {
    let contact: TelefamContactSummaryDto
    let avatarData: Data?
    let palette: TelefamPalette
    let onOpenProfile: () -> Unit
    let onToggleFollow: () -> Unit

    var body: some View {
        let country = TelefamCountries.findByIso(contact.countryIso)
        let primaryName = (contact.relation.nickname?.isEmpty == false)
            ? "\(contact.relation.nickname!) (\(contact.displayName))"
            : contact.displayName

        HStack(spacing: 12) {
            Button(action: onOpenProfile) {
                HStack(spacing: 12) {
                    TelefamContactAvatarView(
                        avatarData: avatarData,
                        displayName: contact.displayName,
                        palette: palette,
                        size: 50
                    )

                    VStack(alignment: .leading, spacing: 3) {
                        Text(primaryName)
                            .font(.system(size: 15, weight: .bold, design: .rounded))
                            .foregroundStyle(palette.textPrimary)
                            .lineLimit(1)

                        HStack(spacing: 4) {
                            Text("@\(contact.username)")
                                .font(.system(size: 12.5, weight: .medium, design: .rounded))
                                .foregroundStyle(palette.homeMutedText)
                                .lineLimit(1)
                            if let country {
                                Text("• \(country.flagEmoji) \(country.name)")
                                    .font(.system(size: 12, weight: .regular, design: .rounded))
                                    .foregroundStyle(palette.homeMutedText)
                                    .lineLimit(1)
                            }
                        }
                    }
                    Spacer(minLength: 4)
                }
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)

            TelefamRelationshipPillButton(
                relation: contact.relation,
                palette: palette,
                action: onToggleFollow
            )
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 10)
        .background(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .fill(palette.cardBackground)
        )
        .overlay(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .stroke(palette.dividerColor.opacity(0.45), lineWidth: 0.8)
        )
    }
}

struct TelefamRelationshipPillButton: View {
    let relation: TelefamContactRelationDto
    let palette: TelefamPalette
    let action: () -> Unit

    var body: some View {
        let isFilled = !relation.followingByViewer
        let labelKey: String = {
            if relation.isFriends { return "telefam_friends" }
            if relation.followingByViewer { return "telefam_following" }
            if relation.followedByTarget { return "telefam_follow_back" }
            return "telefam_follow"
        }()
        let icon: TelefamLucideIconKind = relation.followingByViewer ? .userCheck : .userPlus

        Button(action: action) {
            HStack(spacing: 5) {
                TelefamLucideIconView(kind: icon, color: isFilled ? .white : palette.textPrimary)
                    .frame(width: 14, height: 14)
                Text(TelefamL10n.string(labelKey))
                    .font(.system(size: 12.5, weight: .semibold, design: .rounded))
                    .foregroundStyle(isFilled ? .white : palette.textPrimary)
                    .lineLimit(1)
            }
            .padding(.horizontal, 14)
            .frame(minHeight: 36)
            .background(
                Capsule()
                    .fill(
                        isFilled
                        ? AnyShapeStyle(LinearGradient(
                            colors: [palette.buttonGradientTop, palette.buttonGradientBottom],
                            startPoint: .top,
                            endPoint: .bottom
                        ))
                        : AnyShapeStyle(palette.inputSurface)
                    )
            )
            .overlay(
                Capsule()
                    .stroke(isFilled ? Color.clear : palette.dividerColor, lineWidth: 1)
            )
        }
        .buttonStyle(.plain)
    }
}

struct TelefamContactAvatarView: View {
    let avatarData: Data?
    let displayName: String
    let palette: TelefamPalette
    let size: CGFloat

    var body: some View {
        let uiImg = avatarData.flatMap { UIImage(data: $0) }
        let initial = displayName.first(where: { !$0.isWhitespace }).map { String($0).uppercased() } ?? "T"

        Group {
            if let uiImg {
                Image(uiImage: uiImg)
                    .resizable()
                    .scaledToFill()
            } else {
                Circle()
                    .fill(
                        LinearGradient(
                            colors: [palette.buttonGradientTop, palette.buttonGradientBottom],
                            startPoint: .topLeading,
                            endPoint: .bottomTrailing
                        )
                    )
                    .overlay(
                        Text(initial)
                            .font(.system(size: size * 0.4, weight: .bold, design: .rounded))
                            .foregroundStyle(.white)
                    )
            }
        }
        .frame(width: size, height: size)
        .clipShape(Circle())
    }
}

private struct TelefamContactSkeletonRowView: View {
    let palette: TelefamPalette
    @State private var pulse = false

    var body: some View {
        HStack(spacing: 12) {
            Circle()
                .fill(palette.dividerColor.opacity(pulse ? 0.5 : 0.25))
                .frame(width: 50, height: 50)

            VStack(alignment: .leading, spacing: 6) {
                RoundedRectangle(cornerRadius: 6)
                    .fill(palette.dividerColor.opacity(pulse ? 0.5 : 0.25))
                    .frame(width: 140, height: 14)
                RoundedRectangle(cornerRadius: 5)
                    .fill(palette.dividerColor.opacity(pulse ? 0.4 : 0.2))
                    .frame(width: 100, height: 11)
            }

            Spacer()

            Capsule()
                .fill(palette.dividerColor.opacity(pulse ? 0.5 : 0.25))
                .frame(width: 84, height: 34)
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 10)
        .background(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .fill(palette.cardBackground)
        )
        .onAppear {
            withAnimation(.easeInOut(duration: 0.9).repeatForever(autoreverses: true)) {
                pulse = true
            }
        }
    }
}

private struct ContactsTopRoundedShape: Shape {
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

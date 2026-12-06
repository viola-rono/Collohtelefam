import Combine
import PhotosUI
import SwiftUI
import TelefamShared
import UIKit

private enum TelefamProfileFeedTab: CaseIterable {
    case posts
    case reposts
    case locked
    case saved

    var icon: TelefamLucideIconKind {
        switch self {
        case .posts: return .layoutGrid
        case .reposts: return .repeat2
        case .locked: return .lock
        case .saved: return .bookmark
        }
    }

    var titleKey: String {
        switch self {
        case .posts: return "telefam_profile_tab_posts"
        case .reposts: return "telefam_profile_tab_reposts"
        case .locked: return "telefam_profile_tab_locked"
        case .saved: return "telefam_profile_tab_saved"
        }
    }
}

private struct TelefamPendingCropItem: Identifiable {
    let id = UUID()
    let cgImage: CGImage
    let isAvatar: Bool
    let slotIndex: Int
}

struct TelefamProfileView: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let palette: TelefamPalette
    let onComingSoon: () -> Void

    @State private var activeFeedTab: TelefamProfileFeedTab = .posts
    @State private var activeBgIndex: Int = 0
    @State private var showEditSheet: Bool = false
    @State private var showBackgroundManager: Bool = false
    @State private var showPhotoPicker: Bool = false
    @State private var pickedPhotoItem: PhotosPickerItem?
    @State private var targetIsAvatar: Bool = true
    @State private var targetBgSlot: Int = 0
    @State private var pendingCrop: TelefamPendingCropItem?

    private let bgTimer = Timer.publish(every: 5.0, on: .main, in: .common).autoconnect()

    private var effectiveProfile: TelefamUserProfileDto {
        viewModel.profile ?? TelefamUserProfileDto(
            userId: viewModel.session?.userId ?? "",
            displayName: "Telefam User",
            username: "telefam"
        )
    }

    var body: some View {
        ScrollView {
            VStack(spacing: 0) {
                profileHeaderSection
                profileIdentityAndStatsSection
                Spacer().frame(height: 16)
                segmentedTabsRow
                Spacer().frame(height: 24)
                emptyFeedStateCard
                    .padding(.horizontal, 16)
                Spacer().frame(height: 36)
            }
            .frame(maxWidth: 720)
            .frame(maxWidth: .infinity)
        }
        .background(palette.homeBodySurface.ignoresSafeArea())
        .refreshable {
            await viewModel.pullToRefreshProfile()
        }
        .onReceive(bgTimer) { _ in
            let count = effectiveProfile.backgroundMediaIds.count
            if count > 1 {
                withAnimation(.easeInOut(duration: 0.65)) {
                    activeBgIndex = (activeBgIndex + 1) % count
                }
            } else {
                activeBgIndex = 0
            }
        }
        .onChange(of: effectiveProfile.backgroundMediaIds) { newIds in
            if activeBgIndex >= newIds.count {
                activeBgIndex = 0
            }
        }
        .photosPicker(isPresented: $showPhotoPicker, selection: $pickedPhotoItem, matching: .images)
        .onChange(of: pickedPhotoItem) { newItem in
            guard let newItem else { return }
            let isAv = targetIsAvatar
            let slot = targetBgSlot
            Task {
                if let data = try? await newItem.loadTransferable(type: Data.self),
                   let cgImg = TelefamImageProcessor.loadBoundedCGImage(from: data) {
                    await MainActor.run {
                        pendingCrop = TelefamPendingCropItem(
                            cgImage: cgImg,
                            isAvatar: isAv,
                            slotIndex: slot
                        )
                        pickedPhotoItem = nil
                    }
                } else {
                    await MainActor.run {
                        pickedPhotoItem = nil
                    }
                }
            }
        }
        .fullScreenCover(item: $pendingCrop) { cropItem in
            TelefamImageCropperView(
                sourceImage: cropItem.cgImage,
                isAvatar: cropItem.isAvatar,
                onCropped: { processed in
                    if cropItem.isAvatar {
                        viewModel.stageCroppedAvatar(processed)
                    } else {
                        viewModel.stageCroppedBackground(slotIndex: cropItem.slotIndex, processed: processed)
                    }
                    pendingCrop = nil
                },
                onDismiss: {
                    pendingCrop = nil
                }
            )
        }
        .sheet(isPresented: $showEditSheet) {
            TelefamEditProfileSheet(
                profile: effectiveProfile,
                suggestedCountry: viewModel.suggestedCountry,
                palette: palette,
                onSave: { name, username, bio, gender, countryIso in
                    viewModel.saveProfileEdits(
                        displayName: name,
                        username: username,
                        bio: bio,
                        gender: gender,
                        countryIso: countryIso
                    )
                },
                onSignOut: { viewModel.signOut() }
            )
            .presentationDetents([.large])
        }
        .sheet(isPresented: $showBackgroundManager) {
            TelefamBackgroundManagerSheet(
                backgroundIds: effectiveProfile.backgroundMediaIds,
                backgroundDataByKey: viewModel.backgroundDataByKey,
                palette: palette,
                onPickForSlot: { slot in
                    showBackgroundManager = false
                    targetIsAvatar = false
                    targetBgSlot = min(max(slot, 0), 4)
                    showPhotoPicker = true
                },
                onRemoveAt: { index in
                    viewModel.removeBackgroundAt(index)
                }
            )
            .presentationDetents([.medium])
        }
    }

    private var profileHeaderSection: some View {
        let bannerHeight: CGFloat = 216
        let bgIds = effectiveProfile.backgroundMediaIds
        let currentKey = activeBgIndex < bgIds.count ? bgIds[activeBgIndex] : nil
        let bgUiImage = currentKey
            .flatMap { viewModel.backgroundDataByKey[$0] }
            .flatMap { UIImage(data: $0) }
        let avatarUiImage = viewModel.avatarData.flatMap { UIImage(data: $0) }

        return ZStack(alignment: .topLeading) {
            // Cover banner + top crimson wave
            ZStack(alignment: .top) {
                Group {
                    if let bgUiImage {
                        Image(uiImage: bgUiImage)
                            .resizable()
                            .scaledToFill()
                            .id(currentKey)
                            .transition(.opacity)
                    } else {
                        DefaultScenicCoverView()
                    }
                }
                .frame(maxWidth: .infinity)
                .frame(height: bannerHeight)
                .clipped()

                TelefamTopWaveShape()
                    .fill(
                        LinearGradient(
                            colors: [palette.waveTopStart, palette.waveTopEnd],
                            startPoint: .leading,
                            endPoint: .trailing
                        )
                    )
                    .frame(height: 56)
                    .ignoresSafeArea(edges: .top)
            }
            .frame(height: bannerHeight)
            .clipShape(
                UnevenRoundedRectangle(
                    topLeadingRadius: 0,
                    bottomLeadingRadius: 24,
                    bottomTrailingRadius: 0,
                    topTrailingRadius: 0
                )
            )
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
            .overlay(alignment: .bottomTrailing) {
                Button {
                    showBackgroundManager = true
                } label: {
                    HStack(spacing: 8) {
                        TelefamLucideIconView(kind: .camera, color: .white)
                            .frame(width: 18, height: 18)
                        Text(TelefamL10n.string("telefam_profile_change_background"))
                            .font(.system(size: 11.5, weight: .medium, design: .rounded))
                            .foregroundStyle(.white)
                            .multilineTextAlignment(.leading)
                    }
                    .padding(.horizontal, 13)
                    .padding(.vertical, 8)
                    .frame(minHeight: 44)
                    .background(Capsule().fill(Color.black.opacity(0.56)))
                }
                .buttonStyle(.plain)
                .padding(.trailing, 14)
                .padding(.bottom, 14)
                .accessibilityLabel(TelefamL10n.string("telefam_cd_change_background"))
            }

            // Action pills beside avatar
            HStack(spacing: 10) {
                Spacer().frame(width: 122)

                profileActionPill(
                    icon: .pencil,
                    title: TelefamL10n.string("telefam_profile_edit")
                ) {
                    showEditSheet = true
                }

                profileActionPill(
                    icon: .settings,
                    title: TelefamL10n.string("telefam_profile_settings")
                ) {
                    viewModel.openHomeOverlay(.settingsHome)
                }
            }
            .padding(.top, bannerHeight + 12)
            .padding(.horizontal, 16)

            // Overlapping circular owner avatar + camera badge
            ZStack(alignment: .bottomTrailing) {
                Button {
                    targetIsAvatar = true
                    targetBgSlot = 0
                    showPhotoPicker = true
                } label: {
                    ZStack {
                        Circle()
                            .fill(palette.homeBodySurface)
                            .frame(width: 112, height: 112)
                            .shadow(color: Color.black.opacity(0.18), radius: 6, x: 0, y: 2)

                        if let avatarUiImage {
                            Image(uiImage: avatarUiImage)
                                .resizable()
                                .scaledToFill()
                                .frame(width: 104, height: 104)
                                .clipShape(Circle())
                        } else {
                            let initial = effectiveProfile.displayName
                                .first(where: { !$0.isWhitespace })
                                .map { String($0).uppercased() } ?? "T"
                            Circle()
                                .fill(
                                    LinearGradient(
                                        colors: [palette.buttonGradientTop, palette.buttonGradientBottom],
                                        startPoint: .topLeading,
                                        endPoint: .bottomTrailing
                                    )
                                )
                                .frame(width: 104, height: 104)
                                .overlay(
                                    Text(initial)
                                        .font(.system(size: 38, weight: .bold, design: .rounded))
                                        .foregroundStyle(.white)
                                )
                        }
                    }
                }
                .buttonStyle(.plain)
                .accessibilityLabel(TelefamL10n.string("telefam_cd_owner_avatar"))

                Button {
                    targetIsAvatar = true
                    targetBgSlot = 0
                    showPhotoPicker = true
                } label: {
                    Circle()
                        .fill(palette.cardBackground)
                        .frame(width: 34, height: 34)
                        .shadow(color: Color.black.opacity(0.16), radius: 3, x: 0, y: 1)
                        .overlay(Circle().stroke(palette.dividerColor.opacity(0.5), lineWidth: 1))
                        .overlay(
                            TelefamLucideIconView(kind: .camera, color: palette.textPrimary)
                                .frame(width: 16, height: 16)
                        )
                }
                .buttonStyle(.plain)
                .offset(x: 2, y: -2)
                .accessibilityLabel(TelefamL10n.string("telefam_cd_change_avatar"))
            }
            .padding(.top, bannerHeight - 54)
            .padding(.leading, 16)
        }
    }

    private func profileActionPill(
        icon: TelefamLucideIconKind,
        title: String,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            HStack(spacing: 6) {
                TelefamLucideIconView(kind: icon, color: palette.textPrimary)
                    .frame(width: 15, height: 15)
                Text(title)
                    .font(.system(size: 13, weight: .medium, design: .rounded))
                    .foregroundStyle(palette.textPrimary)
                    .lineLimit(1)
            }
            .padding(.horizontal, 10)
            .frame(maxWidth: .infinity)
            .frame(minHeight: 42)
            .background(Capsule().fill(palette.cardBackground))
            .overlay(Capsule().stroke(palette.dividerColor, lineWidth: 1))
        }
        .buttonStyle(.plain)
    }

    private var profileIdentityAndStatsSection: some View {
        let country = TelefamCountries.findByIso(effectiveProfile.countryIso)
        let flag = country?.flagEmoji ?? ""
        let trimmedBio = effectiveProfile.bio.trimmingCharacters(in: .whitespacesAndNewlines)
        let displayBio: String = {
            if trimmedBio.isEmpty && !flag.isEmpty { return flag }
            if !trimmedBio.isEmpty && !flag.isEmpty && !trimmedBio.contains(flag) { return "\(trimmedBio) \(flag)" }
            return trimmedBio
        }()

        return VStack(alignment: .leading, spacing: 0) {
            Spacer().frame(height: 14)

            // Display name without any verification badge
            Text(effectiveProfile.displayName)
                .font(.system(size: 22, weight: .bold, design: .rounded))
                .foregroundStyle(palette.textPrimary)
                .lineLimit(2)

            Spacer().frame(height: 2)

            Text("@\(effectiveProfile.username)")
                .font(.system(size: 14.5, weight: .regular, design: .rounded))
                .foregroundStyle(palette.homeMutedText)

            if !displayBio.isEmpty {
                Spacer().frame(height: 10)
                HStack(alignment: .top, spacing: 8) {
                    Text("“")
                        .font(.system(size: 28, weight: .black, design: .rounded))
                        .foregroundStyle(palette.textPrimary)
                        .padding(.top, -4)
                    Text(displayBio)
                        .font(.system(size: 14, weight: .regular, design: .rounded))
                        .foregroundStyle(palette.textSecondary)
                }
            }

            Spacer().frame(height: 16)

            HStack(spacing: 12) {
                HStack(spacing: 16) {
                    statButton(
                        count: Self.formatCompact(effectiveProfile.followersCount),
                        label: TelefamL10n.string("telefam_profile_followers"),
                        action: onComingSoon
                    )

                    Rectangle()
                        .fill(palette.dividerColor)
                        .frame(width: 1, height: 30)

                    statButton(
                        count: Self.formatCompact(effectiveProfile.followingCount),
                        label: TelefamL10n.string("telefam_profile_following"),
                        action: onComingSoon
                    )
                }
                Spacer(minLength: 8)

                Button {
                    viewModel.openHomeOverlay(.settingsShareProfile)
                } label: {
                    HStack(spacing: 8) {
                        TelefamLucideIconView(kind: .share2, color: .white)
                            .frame(width: 17, height: 17)
                        Text(TelefamL10n.string("telefam_profile_share"))
                            .font(.system(size: 14, weight: .semibold, design: .rounded))
                            .foregroundStyle(.white)
                            .lineLimit(1)
                    }
                    .padding(.horizontal, 18)
                    .frame(height: 44)
                    .background(
                        Capsule()
                            .fill(
                                LinearGradient(
                                    colors: [palette.buttonGradientTop, palette.buttonGradientBottom],
                                    startPoint: .top,
                                    endPoint: .bottom
                                )
                            )
                            .shadow(color: palette.brandCrimson.opacity(0.45), radius: 8, x: 0, y: 3)
                    )
                }
                .buttonStyle(.plain)
            }
        }
        .padding(.horizontal, 16)
    }

    private func statButton(count: String, label: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            VStack(spacing: 2) {
                Text(count)
                    .font(.system(size: 18, weight: .bold, design: .rounded))
                    .foregroundStyle(palette.textPrimary)
                Text(label)
                    .font(.system(size: 13, weight: .regular, design: .rounded))
                    .foregroundStyle(palette.homeMutedText)
            }
            .padding(.horizontal, 6)
            .padding(.vertical, 4)
        }
        .buttonStyle(.plain)
    }

    private var segmentedTabsRow: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(TelefamProfileFeedTab.allCases, id: \.titleKey) { tab in
                    let selected = activeFeedTab == tab
                    Button {
                        activeFeedTab = tab
                    } label: {
                        HStack(spacing: 6) {
                            TelefamLucideIconView(
                                kind: tab.icon,
                                color: selected ? .white : palette.textPrimary
                            )
                            .frame(width: 16, height: 16)
                            Text(TelefamL10n.string(tab.titleKey))
                                .font(.system(size: 13, weight: selected ? .semibold : .medium, design: .rounded))
                                .foregroundStyle(selected ? .white : palette.textPrimary)
                                .lineLimit(1)
                        }
                        .padding(.horizontal, 13)
                        .frame(minHeight: 40)
                        .background(Capsule().fill(selected ? palette.brandCrimson : palette.cardBackground))
                        .overlay(
                            Capsule()
                                .stroke(selected ? Color.clear : palette.dividerColor, lineWidth: 1)
                        )
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(.horizontal, 16)
        }
    }

    private var emptyFeedStateCard: some View {
        VStack(spacing: 10) {
            ZStack {
                Circle()
                    .fill(palette.homeIconBadgeBg)
                    .frame(width: 54, height: 54)
                TelefamLucideIconView(kind: activeFeedTab.icon, color: palette.brandCrimson)
                    .frame(width: 24, height: 24)
            }
            Text(TelefamL10n.string(activeFeedTab.titleKey))
                .font(.system(size: 16, weight: .semibold, design: .rounded))
                .foregroundStyle(palette.textPrimary)
            Text(TelefamL10n.string("telefam_coming_soon"))
                .font(.system(size: 13.5, weight: .regular, design: .rounded))
                .foregroundStyle(palette.homeMutedText)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 30)
        .padding(.horizontal, 20)
        .background(
            RoundedRectangle(cornerRadius: 20, style: .continuous)
                .fill(palette.inputSurface.opacity(0.6))
        )
        .overlay(
            RoundedRectangle(cornerRadius: 20, style: .continuous)
                .stroke(palette.dividerColor.opacity(0.5), lineWidth: 1)
        )
    }

    private static func formatCompact(_ count: Int) -> String {
        if count >= 1_000_000 {
            return String(format: "%.1fM", Double(count) / 1_000_000.0).replacingOccurrences(of: ".0M", with: "M")
        }
        if count >= 1_000 {
            return String(format: "%.1fK", Double(count) / 1_000.0).replacingOccurrences(of: ".0K", with: "K")
        }
        return "\(count)"
    }
}

private struct DefaultScenicCoverView: View {
    var body: some View {
        Canvas { ctx, size in
            let w = size.width
            let h = size.height
            ctx.fill(
                Path(CGRect(origin: .zero, size: size)),
                with: .linearGradient(
                    Gradient(colors: [
                        Color(hex: 0x4A1942),
                        Color(hex: 0xD94F26),
                        Color(hex: 0xFFB347),
                        Color(hex: 0x1F3B4D)
                    ]),
                    startPoint: .top,
                    endPoint: .bottom
                )
            )
            var back = Path()
            back.move(to: CGPoint(x: 0, y: h * 0.72))
            back.addLine(to: CGPoint(x: w * 0.25, y: h * 0.48))
            back.addLine(to: CGPoint(x: w * 0.55, y: h * 0.66))
            back.addLine(to: CGPoint(x: w * 0.80, y: h * 0.38))
            back.addLine(to: CGPoint(x: w, y: h * 0.58))
            back.addLine(to: CGPoint(x: w, y: h))
            back.addLine(to: CGPoint(x: 0, y: h))
            back.closeSubpath()
            ctx.fill(back, with: .color(Color(hex: 0x28203B).opacity(0.72)))

            var front = Path()
            front.move(to: CGPoint(x: 0, y: h * 0.84))
            front.addLine(to: CGPoint(x: w * 0.18, y: h * 0.66))
            front.addLine(to: CGPoint(x: w * 0.45, y: h * 0.88))
            front.addLine(to: CGPoint(x: w * 0.76, y: h * 0.64))
            front.addLine(to: CGPoint(x: w, y: h * 0.80))
            front.addLine(to: CGPoint(x: w, y: h))
            front.addLine(to: CGPoint(x: 0, y: h))
            front.closeSubpath()
            ctx.fill(front, with: .color(Color(hex: 0x151926).opacity(0.86)))
        }
    }
}

import SwiftUI
import TelefamShared

struct TelefamWatchAuthView: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    @State private var showCountryPicker = false

    private let crimson = Color(red: 0.85, green: 0.02, blue: 0.09)
    private let emerald = Color(red: 0.18, green: 0.75, blue: 0.29)

    var body: some View {
        ScrollView {
            VStack(spacing: 8) {
                HStack(spacing: 6) {
                    ZStack {
                        Circle()
                            .fill(crimson)
                            .frame(width: 26, height: 26)
                        Image(systemName: "paperplane.fill")
                            .font(.system(size: 12, weight: .bold))
                            .foregroundStyle(.white)
                    }
                    Text(TelefamL10n.string("telefam_brand_title"))
                        .font(.system(size: 17, weight: .heavy, design: .rounded))
                        .foregroundStyle(crimson)
                    Image(systemName: "checkmark.shield.fill")
                        .font(.system(size: 14))
                        .foregroundStyle(emerald)
                }
                .padding(.top, 2)

                VStack(spacing: 8) {
                    switch viewModel.step {
                    case .phoneEntry:
                        watchPhoneEntry
                    case .otpEntry:
                        watchOtpEntry
                    case .authenticated:
                        watchAuthenticated
                    }
                }
                .padding(10)
                .background(
                    RoundedRectangle(cornerRadius: 16, style: .continuous)
                        .fill(Color.secondary.opacity(0.14))
                )
                .overlay(
                    RoundedRectangle(cornerRadius: 16, style: .continuous)
                        .stroke(emerald, lineWidth: 1.5)
                )
            }
            .padding(.horizontal, 4)
        }
        .sheet(isPresented: $showCountryPicker) {
            TelefamWatchCountryPicker(
                selectedCountry: viewModel.selectedCountry,
                suggestedCountry: viewModel.suggestedCountry,
                crimson: crimson,
                emerald: emerald,
                onSelect: { country in
                    viewModel.selectCountry(country)
                }
            )
        }
    }

    @ViewBuilder
    private var watchPhoneEntry: some View {
        Text(TelefamL10n.string("telefam_phone_heading"))
            .font(.system(size: 13.5, weight: .bold, design: .rounded))
            .foregroundStyle(crimson)
            .multilineTextAlignment(.center)

        Button {
            showCountryPicker = true
        } label: {
            HStack(spacing: 6) {
                Text(viewModel.selectedCountry.flagEmoji)
                Text(viewModel.selectedCountry.dialCode)
                    .font(.system(size: 14, weight: .semibold))
                Spacer()
                Image(systemName: "chevron.down")
                    .font(.system(size: 11))
            }
            .padding(.horizontal, 10)
            .padding(.vertical, 8)
            .background(
                RoundedRectangle(cornerRadius: 10, style: .continuous)
                    .stroke(emerald, lineWidth: 1.1)
            )
        }
        .buttonStyle(.plain)

        TextField(
            TelefamL10n.string("telefam_phone_hint"),
            text: Binding(
                get: { viewModel.phoneInput },
                set: { viewModel.updatePhoneInput($0) }
            )
        )
        .textContentType(.telephoneNumber)

        if let error = viewModel.errorMessage, !error.isEmpty {
            Text(error)
                .font(.caption2)
                .foregroundStyle(.red)
                .multilineTextAlignment(.center)
        }

        Button {
            viewModel.sendOtp()
        } label: {
            HStack(spacing: 6) {
                if viewModel.isLoading {
                    ProgressView()
                } else {
                    Text(TelefamL10n.string("telefam_send_otp"))
                        .font(.system(size: 14, weight: .bold, design: .rounded))
                    Image(systemName: "paperplane.fill")
                        .font(.system(size: 12))
                }
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 9)
            .foregroundStyle(.white)
            .background(
                RoundedRectangle(cornerRadius: 12, style: .continuous)
                    .fill(crimson.opacity(viewModel.phoneInput.isEmpty ? 0.5 : 1.0))
            )
        }
        .buttonStyle(.plain)
        .disabled(viewModel.phoneInput.isEmpty || viewModel.isLoading)

        Text(TelefamL10n.string("telefam_or"))
            .font(.caption2.bold())
            .foregroundStyle(.secondary)

        Button {
            viewModel.continueWithApple()
        } label: {
            HStack(spacing: 6) {
                Image(systemName: "apple.logo")
                    .font(.system(size: 13))
                Text(TelefamL10n.string("telefam_continue_apple"))
                    .font(.system(size: 12.5, weight: .semibold, design: .rounded))
                    .lineLimit(1)
                    .minimumScaleFactor(0.8)
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 8)
            .background(
                RoundedRectangle(cornerRadius: 12, style: .continuous)
                    .stroke(Color.gray.opacity(0.45), lineWidth: 1)
            )
        }
        .buttonStyle(.plain)
        .disabled(viewModel.isLoading)
    }

    @ViewBuilder
    private var watchOtpEntry: some View {
        let remainingFormatted = TelefamAuthViewModel.formatDuration(viewModel.cooldownRemainingSeconds)
        let tierFormatted = TelefamAuthViewModel.formatDuration(viewModel.currentTierSeconds)
        let canResend = viewModel.cooldownRemainingSeconds <= 0 && !viewModel.isLoading

        Text(TelefamL10n.string("telefam_otp_heading"))
            .font(.system(size: 14, weight: .bold, design: .rounded))
            .foregroundStyle(crimson)

        Text(viewModel.formattedDisplayPhone)
            .font(.caption2.bold())
            .multilineTextAlignment(.center)

        TextField(
            "000000",
            text: Binding(
                get: { viewModel.otpCode },
                set: { viewModel.updateOtpCode($0) }
            )
        )
        .textContentType(.oneTimeCode)
        .multilineTextAlignment(.center)

        if let error = viewModel.errorMessage, !error.isEmpty {
            Text(error)
                .font(.caption2)
                .foregroundStyle(.red)
                .multilineTextAlignment(.center)
        }

        Button {
            viewModel.verifyOtp()
        } label: {
            HStack(spacing: 6) {
                if viewModel.isLoading {
                    ProgressView()
                } else {
                    Text(TelefamL10n.string("telefam_verify_otp"))
                        .font(.system(size: 14, weight: .bold, design: .rounded))
                    Image(systemName: "paperplane.fill")
                        .font(.system(size: 12))
                }
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 9)
            .foregroundStyle(.white)
            .background(
                RoundedRectangle(cornerRadius: 12, style: .continuous)
                    .fill(crimson.opacity(viewModel.otpCode.count == 6 ? 1.0 : 0.5))
            )
        }
        .buttonStyle(.plain)
        .disabled(viewModel.otpCode.count != 6 || viewModel.isLoading)

        (
            Text(TelefamL10n.string("telefam_resend_in_prefix"))
            + Text(remainingFormatted).foregroundStyle(crimson).bold()
        )
        .font(.caption2)
        .multilineTextAlignment(.center)

        Button {
            viewModel.resendOtp()
        } label: {
            Text("\(TelefamL10n.string("telefam_after_prefix"))\(tierFormatted)\(TelefamL10n.string("telefam_you_can_prefix"))\(TelefamL10n.string("telefam_resend_code"))")
                .font(.caption2.bold())
                .foregroundStyle(canResend ? crimson : .secondary)
                .multilineTextAlignment(.center)
        }
        .buttonStyle(.plain)
        .disabled(!canResend)

        Button {
            viewModel.returnToPhoneEntry()
        } label: {
            Text(TelefamL10n.string("telefam_change_phone"))
                .font(.caption2.bold())
                .foregroundStyle(crimson)
        }
        .buttonStyle(.plain)
    }

    @ViewBuilder
    private var watchAuthenticated: some View {
        let isDark = viewModel.themeMode == .dark
        let activeTheme = TelefamThemesCatalog.resolveTheme(viewModel.appearanceSettings.themeId)
        let activeBubble = TelefamThemesCatalog.resolveBubble(viewModel.appearanceSettings.bubbleColorId)
        let themeAccent = Color(
            red: Double((activeTheme.accentHex >> 16) & 0xFF) / 255.0,
            green: Double((activeTheme.accentHex >> 8) & 0xFF) / 255.0,
            blue: Double(activeTheme.accentHex & 0xFF) / 255.0
        )

        VStack(spacing: 8) {
            HStack(spacing: 6) {
                Button {
                    viewModel.toggleThemeMode(currentlyDark: isDark)
                } label: {
                    HStack(spacing: 4) {
                        Image(systemName: isDark ? "moon.fill" : "sun.max.fill")
                            .font(.system(size: 11))
                            .foregroundStyle(themeAccent)
                        Text(TelefamL10n.string(isDark ? "telefam_theme_dark" : "telefam_theme_light"))
                            .font(.caption2.bold())
                    }
                    .padding(.horizontal, 8)
                    .padding(.vertical, 5)
                    .background(Capsule().stroke(Color.gray.opacity(0.45), lineWidth: 1))
                }
                .buttonStyle(.plain)

                Spacer()

                NavigationLink {
                    TelefamWatchComingSoonList(viewModel: viewModel, crimson: crimson)
                } label: {
                    Image(systemName: "ellipsis.circle")
                        .font(.system(size: 15))
                        .foregroundStyle(themeAccent)
                }
                .buttonStyle(.plain)
            }

            Image(systemName: "bubble.left.and.bubble.right.fill")
                .font(.system(size: 24))
                .foregroundStyle(themeAccent)
                .padding(8)
                .background(Circle().fill(themeAccent.opacity(0.16)))

            Text(TelefamL10n.string("telefam_home_empty_title"))
                .font(.system(size: 13.5, weight: .bold, design: .rounded))
                .multilineTextAlignment(.center)

            Text(TelefamL10n.string("telefam_home_empty_subtitle"))
                .font(.caption2)
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.center)

            NavigationLink {
                Text(TelefamL10n.string("telefam_coming_soon"))
                    .font(.headline)
            } label: {
                HStack(spacing: 6) {
                    Image(systemName: "plus.bubble.fill")
                        .font(.system(size: 12))
                    Text(TelefamL10n.string("telefam_home_start_chat"))
                        .font(.system(size: 13, weight: .bold, design: .rounded))
                }
                .frame(maxWidth: .infinity)
                .padding(.vertical, 8)
                .foregroundStyle(.white)
                .background(
                    RoundedRectangle(cornerRadius: 14, style: .continuous)
                        .fill(
                            LinearGradient(
                                colors: [
                                    Color(
                                        red: Double((activeBubble.startHex >> 16) & 0xFF) / 255.0,
                                        green: Double((activeBubble.startHex >> 8) & 0xFF) / 255.0,
                                        blue: Double(activeBubble.startHex & 0xFF) / 255.0
                                    ),
                                    Color(
                                        red: Double((activeBubble.endHex >> 16) & 0xFF) / 255.0,
                                        green: Double((activeBubble.endHex >> 8) & 0xFF) / 255.0,
                                        blue: Double(activeBubble.endHex & 0xFF) / 255.0
                                    )
                                ],
                                startPoint: .topLeading,
                                endPoint: .bottomTrailing
                            )
                        )
                )
            }
            .buttonStyle(.plain)
        }
    }
}

private struct TelefamWatchComingSoonList: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let crimson: Color

    var body: some View {
        List {
            NavigationLink(TelefamL10n.string("telefam_menu_privacy_settings")) {
                TelefamWatchPrivacySummaryView(viewModel: viewModel, crimson: crimson)
            }
            NavigationLink(TelefamL10n.string("telefam_menu_themes_bubbles")) {
                TelefamWatchThemesSummaryView(viewModel: viewModel, crimson: crimson)
            }
            NavigationLink(TelefamL10n.string("telefam_nav_contacts")) {
                TelefamWatchContactsListView(viewModel: viewModel, crimson: crimson)
            }
            NavigationLink(TelefamL10n.string("telefam_nav_post")) {
                Text(TelefamL10n.string("telefam_coming_soon"))
            }
            NavigationLink(TelefamL10n.string("telefam_nav_feeds")) {
                Text(TelefamL10n.string("telefam_coming_soon"))
            }
            NavigationLink(TelefamL10n.string("telefam_menu_archived")) {
                Text(TelefamL10n.string("telefam_coming_soon"))
            }
            NavigationLink(TelefamL10n.string("telefam_menu_message_requests")) {
                Text(TelefamL10n.string("telefam_coming_soon"))
            }
            NavigationLink(TelefamL10n.string("telefam_menu_locked_chats")) {
                Text(TelefamL10n.string("telefam_coming_soon"))
            }
            NavigationLink {
                TelefamWatchProfileView(viewModel: viewModel, crimson: crimson)
            } label: {
                HStack(spacing: 8) {
                    TelefamWatchOwnerAvatar(
                        avatarData: viewModel.avatarData,
                        displayName: viewModel.profile?.displayName ?? "",
                        crimson: crimson,
                        size: 20
                    )
                    Text(TelefamL10n.string("telefam_nav_profile"))
                }
            }
            Button(role: .destructive) {
                viewModel.signOut()
            } label: {
                Text(TelefamL10n.string("telefam_sign_out"))
                    .foregroundStyle(crimson)
            }
        }
        .navigationTitle(TelefamL10n.string("telefam_brand_title"))
    }
}

private struct TelefamWatchPrivacySummaryView: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let crimson: Color

    var body: some View {
        let s = viewModel.privacySettings
        List {
            audienceToggleRow(
                titleKey: "telefam_privacy_screenshot_title",
                value: s.whoCanScreenshot
            ) { next in
                var copy = s
                copy.whoCanScreenshot = next
                viewModel.updatePrivacySettings(copy)
            }
            audienceToggleRow(
                titleKey: "telefam_privacy_online_title",
                value: s.onlineIndicators
            ) { next in
                var copy = s
                copy.onlineIndicators = next
                viewModel.updatePrivacySettings(copy)
            }
            audienceToggleRow(
                titleKey: "telefam_privacy_typing_title",
                value: s.typingIndicators
            ) { next in
                var copy = s
                copy.typingIndicators = next
                viewModel.updatePrivacySettings(copy)
            }
            Toggle(
                TelefamL10n.string("telefam_privacy_read_receipt_title"),
                isOn: Binding(
                    get: { s.readReceipt },
                    set: { checked in
                        var copy = s
                        copy.readReceipt = checked
                        viewModel.updatePrivacySettings(copy)
                    }
                )
            )
            .tint(crimson)
            audienceToggleRow(
                titleKey: "telefam_privacy_forward_title",
                value: s.forwardMessage
            ) { next in
                var copy = s
                copy.forwardMessage = next
                viewModel.updatePrivacySettings(copy)
            }
            audienceToggleRow(
                titleKey: "telefam_privacy_copy_title",
                value: s.copyMessage
            ) { next in
                var copy = s
                copy.copyMessage = next
                viewModel.updatePrivacySettings(copy)
            }
            audienceToggleRow(
                titleKey: "telefam_privacy_save_media_title",
                value: s.saveMedia
            ) { next in
                var copy = s
                copy.saveMedia = next
                viewModel.updatePrivacySettings(copy)
            }
            Toggle(
                TelefamL10n.string("telefam_privacy_message_request_title"),
                isOn: Binding(
                    get: { s.messageRequest },
                    set: { checked in
                        var copy = s
                        copy.messageRequest = checked
                        viewModel.updatePrivacySettings(copy)
                    }
                )
            )
            .tint(crimson)
            audienceToggleRow(
                titleKey: "telefam_privacy_call_title",
                value: s.allowCalls
            ) { next in
                var copy = s
                copy.allowCalls = next
                viewModel.updatePrivacySettings(copy)
            }
        }
        .navigationTitle(TelefamL10n.string("telefam_menu_privacy_settings"))
    }

    private func audienceToggleRow(
        titleKey: String,
        value: String,
        onChange: @escaping (String) -> Void
    ) -> some View {
        let isNobody = value.caseInsensitiveCompare("NOBODY") == .orderedSame
        return Button {
            onChange(isNobody ? "ANYONE" : "NOBODY")
        } label: {
            HStack {
                Text(TelefamL10n.string(titleKey))
                    .font(.caption2.bold())
                    .lineLimit(1)
                Spacer()
                Text(TelefamL10n.string(isNobody ? "telefam_privacy_nobody" : "telefam_privacy_anyone"))
                    .font(.caption2)
                    .foregroundStyle(isNobody ? .secondary : crimson)
            }
        }
    }
}

private struct TelefamWatchThemesSummaryView: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let crimson: Color

    var body: some View {
        List {
            Section(TelefamL10n.string("telefam_themes_bubble_colours")) {
                ForEach(TelefamThemesCatalog.bubbles) { bubble in
                    Button {
                        viewModel.selectBubbleColor(bubble.id)
                    } label: {
                        HStack(spacing: 8) {
                            Circle()
                                .fill(
                                    Color(
                                        red: Double((bubble.startHex >> 16) & 0xFF) / 255.0,
                                        green: Double((bubble.startHex >> 8) & 0xFF) / 255.0,
                                        blue: Double(bubble.startHex & 0xFF) / 255.0
                                    )
                                )
                                .frame(width: 14, height: 14)
                            Text(bubble.name)
                                .font(.caption2.bold())
                            Spacer()
                            if bubble.id == viewModel.appearanceSettings.bubbleColorId {
                                Image(systemName: "checkmark.circle.fill")
                                    .foregroundStyle(crimson)
                            }
                        }
                    }
                }
            }

            Section(TelefamL10n.string("telefam_themes_wallpapers")) {
                ForEach(TelefamThemesCatalog.themes) { theme in
                    Button {
                        viewModel.selectWallpaperTheme(theme.id)
                    } label: {
                        HStack(spacing: 8) {
                            RoundedRectangle(cornerRadius: 4, style: .continuous)
                                .fill(
                                    Color(
                                        red: Double((theme.accentHex >> 16) & 0xFF) / 255.0,
                                        green: Double((theme.accentHex >> 8) & 0xFF) / 255.0,
                                        blue: Double(theme.accentHex & 0xFF) / 255.0
                                    )
                                )
                                .frame(width: 14, height: 14)
                            Text(theme.title)
                                .font(.caption2)
                                .lineLimit(1)
                            Spacer()
                            if theme.id == viewModel.appearanceSettings.themeId {
                                Image(systemName: "checkmark.circle.fill")
                                    .foregroundStyle(crimson)
                            }
                        }
                    }
                }
            }
        }
        .navigationTitle(TelefamL10n.string("telefam_themes_title"))
    }
}

private struct TelefamWatchContactsListView: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let crimson: Color

    var body: some View {
        List {
            if viewModel.isContactsInitialLoading {
                HStack {
                    Spacer()
                    ProgressView()
                    Spacer()
                }
            } else if viewModel.contactsItems.isEmpty {
                Text(TelefamL10n.string("telefam_contacts_empty"))
                    .font(.caption2)
                    .foregroundStyle(.secondary)
            } else {
                ForEach(viewModel.contactsItems) { contact in
                    NavigationLink {
                        TelefamWatchUserDetailView(viewModel: viewModel, contactId: contact.userId, crimson: crimson)
                    } label: {
                        HStack(spacing: 8) {
                            TelefamWatchOwnerAvatar(
                                avatarData: contact.avatarMediaId.flatMap { viewModel.contactMediaDataById[$0] },
                                displayName: contact.displayName,
                                crimson: crimson,
                                size: 28
                            )
                            VStack(alignment: .leading, spacing: 2) {
                                Text(contact.displayName)
                                    .font(.system(size: 13, weight: .semibold, design: .rounded))
                                    .lineLimit(1)
                                Text("@\(contact.username)")
                                    .font(.caption2)
                                    .foregroundStyle(.secondary)
                                    .lineLimit(1)
                            }
                        }
                    }
                }
            }
        }
        .searchable(
            text: Binding(
                get: { viewModel.contactsSearchQuery },
                set: { viewModel.updateContactsSearchQuery($0) }
            )
        )
        .navigationTitle(TelefamL10n.string("telefam_nav_contacts"))
        .onAppear {
            if viewModel.contactsItems.isEmpty {
                viewModel.selectContactsTab(.all)
            }
        }
    }
}

private struct TelefamWatchUserDetailView: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let contactId: String
    let crimson: Color

    var body: some View {
        let contact = viewModel.contactsItems.first(where: { $0.userId == contactId })
            ?? TelefamContactSummaryDto(userId: contactId, displayName: "Telefam User", username: "telefam")
        let flag = TelefamCountries.findByIso(contact.countryIso)?.flagEmoji ?? ""
        let relationLabelKey: String = {
            if contact.relation.isFriends { return "telefam_friends" }
            if contact.relation.followingByViewer { return "telefam_following" }
            if contact.relation.followedByTarget { return "telefam_follow_back" }
            return "telefam_follow"
        }()

        ScrollView {
            VStack(spacing: 6) {
                TelefamWatchOwnerAvatar(
                    avatarData: contact.avatarMediaId.flatMap { viewModel.contactMediaDataById[$0] },
                    displayName: contact.displayName,
                    crimson: crimson,
                    size: 52
                )

                Text(contact.displayName)
                    .font(.system(size: 14, weight: .bold, design: .rounded))
                    .multilineTextAlignment(.center)

                Text("@\(contact.username) \(flag)")
                    .font(.caption2)
                    .foregroundStyle(.secondary)

                if !contact.bio.isEmpty {
                    Text(contact.bio)
                        .font(.caption2)
                        .multilineTextAlignment(.center)
                }

                HStack(spacing: 10) {
                    VStack(spacing: 1) {
                        Text("\(contact.followersCount)").font(.caption.bold())
                        Text(TelefamL10n.string("telefam_profile_followers")).font(.system(size: 8.5)).foregroundStyle(.secondary)
                    }
                    VStack(spacing: 1) {
                        Text("\(contact.followingCount)").font(.caption.bold())
                        Text(TelefamL10n.string("telefam_profile_following")).font(.system(size: 8.5)).foregroundStyle(.secondary)
                    }
                    VStack(spacing: 1) {
                        Text("\(contact.subscribersCount)").font(.caption.bold())
                        Text(TelefamL10n.string("telefam_profile_subscribers")).font(.system(size: 8.5)).foregroundStyle(.secondary)
                    }
                }

                Button {
                    viewModel.toggleFollowUser(targetUserId: contact.userId, follow: !contact.relation.followingByViewer)
                } label: {
                    Text(TelefamL10n.string(relationLabelKey))
                        .font(.system(size: 13, weight: .bold, design: .rounded))
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 8)
                        .foregroundStyle(contact.relation.followingByViewer ? .primary : .white)
                        .background(
                            Capsule()
                                .fill(contact.relation.followingByViewer ? Color.gray.opacity(0.25) : crimson)
                        )
                }
                .buttonStyle(.plain)
                .padding(.top, 4)
            }
            .padding(.horizontal, 6)
        }
        .navigationTitle(contact.displayName)
    }
}

private struct TelefamWatchOwnerAvatar: View {
    let avatarData: Data?
    let displayName: String
    let crimson: Color
    let size: CGFloat

    var body: some View {
        let cgImg = avatarData.flatMap { TelefamImageProcessor.loadBoundedCGImage(from: $0) }
        let initial = displayName.first(where: { !$0.isWhitespace }).map { String($0).uppercased() } ?? "T"
        Group {
            if let cgImg {
                Image(decorative: cgImg, scale: 1.0)
                    .resizable()
                    .scaledToFill()
            } else {
                Circle()
                    .fill(crimson.opacity(0.85))
                    .overlay(
                        Text(initial)
                            .font(.system(size: size * 0.45, weight: .bold, design: .rounded))
                            .foregroundStyle(.white)
                    )
            }
        }
        .frame(width: size, height: size)
        .clipShape(Circle())
    }
}

private struct TelefamWatchProfileView: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let crimson: Color

    var body: some View {
        let prof = viewModel.profile ?? TelefamUserProfileDto(
            userId: viewModel.session?.userId ?? "",
            displayName: "Telefam User",
            username: "telefam"
        )
        let country = TelefamCountries.findByIso(prof.countryIso)
        let flag = country?.flagEmoji ?? ""

        ScrollView {
            VStack(spacing: 6) {
                TelefamWatchOwnerAvatar(
                    avatarData: viewModel.avatarData,
                    displayName: prof.displayName,
                    crimson: crimson,
                    size: 56
                )

                Text(prof.displayName)
                    .font(.system(size: 14.5, weight: .bold, design: .rounded))
                    .multilineTextAlignment(.center)

                Text("@\(prof.username)")
                    .font(.caption2)
                    .foregroundStyle(.secondary)

                if !prof.bio.isEmpty || !flag.isEmpty {
                    Text("\(prof.bio) \(flag)".trimmingCharacters(in: .whitespaces))
                        .font(.caption2)
                        .multilineTextAlignment(.center)
                }

                HStack(spacing: 12) {
                    VStack(spacing: 1) {
                        Text("\(prof.followersCount)")
                            .font(.caption.bold())
                        Text(TelefamL10n.string("telefam_profile_followers"))
                            .font(.system(size: 9))
                            .foregroundStyle(.secondary)
                    }
                    VStack(spacing: 1) {
                        Text("\(prof.followingCount)")
                            .font(.caption.bold())
                        Text(TelefamL10n.string("telefam_profile_following"))
                            .font(.system(size: 9))
                            .foregroundStyle(.secondary)
                    }
                }
                .padding(.top, 2)

                Button {
                    Task {
                        await viewModel.pullToRefreshProfile()
                    }
                } label: {
                    if viewModel.isProfileRefreshing {
                        ProgressView()
                    } else {
                        Image(systemName: "arrow.clockwise")
                            .font(.system(size: 12, weight: .semibold))
                    }
                }
                .padding(.top, 4)

                if let msg = viewModel.profileMessage, !msg.isEmpty {
                    Text(msg)
                        .font(.caption2)
                        .foregroundStyle(crimson)
                        .multilineTextAlignment(.center)
                }
            }
            .padding(.horizontal, 6)
        }
        .navigationTitle(TelefamL10n.string("telefam_nav_profile"))
    }
}

private struct TelefamWatchCountryPicker: View {
    let selectedCountry: TelefamCountry
    let suggestedCountry: TelefamCountry?
    let crimson: Color
    let emerald: Color
    let onSelect: (TelefamCountry) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var searchQuery = ""

    var body: some View {
        NavigationStack {
            List {
                if searchQuery.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty,
                   let suggested = suggestedCountry {
                    Button {
                        onSelect(suggested)
                        dismiss()
                    } label: {
                        HStack {
                            Text(suggested.flagEmoji)
                            Text(suggested.dialCode)
                                .fontWeight(.bold)
                                .foregroundStyle(crimson)
                            Spacer()
                            Text(TelefamL10n.string("telefam_suggested_country"))
                                .font(.caption2)
                                .foregroundStyle(emerald)
                        }
                    }
                }

                ForEach(TelefamCountries.filter(searchQuery)) { country in
                    Button {
                        onSelect(country)
                        dismiss()
                    } label: {
                        HStack {
                            Text(country.flagEmoji)
                            Text(country.name)
                                .lineLimit(1)
                            Spacer()
                            Text(country.dialCode)
                                .foregroundStyle(country.iso2 == selectedCountry.iso2 ? crimson : .secondary)
                        }
                    }
                }
            }
            .searchable(text: $searchQuery)
            .navigationTitle(TelefamL10n.string("telefam_select_country"))
        }
    }
}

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
                        TelefamLucideIconView(kind: .sendHorizontal, color: .white)
                            .frame(width: 12, height: 12)
                    }
                    Text(TelefamL10n.string("telefam_brand_title"))
                        .font(.system(size: 17, weight: .heavy, design: .rounded))
                        .foregroundStyle(crimson)
                    TelefamLucideIconView(kind: .shieldCheck, color: emerald)
                        .frame(width: 14, height: 14)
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
                TelefamLucideIconView(kind: .chevronDown, color: .secondary)
                    .frame(width: 12, height: 12)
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
                    TelefamLucideIconView(kind: .sendHorizontal, color: .white)
                        .frame(width: 12, height: 12)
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
                TelefamAppleMarkView(color: .primary)
                    .frame(width: 13, height: 14)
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
                    TelefamLucideIconView(kind: .sendHorizontal, color: .white)
                        .frame(width: 12, height: 12)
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
                        TelefamLucideIconView(kind: isDark ? .moon : .sun, color: themeAccent)
                            .frame(width: 12, height: 12)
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
                    TelefamLucideIconView(kind: .ellipsisVertical, color: themeAccent)
                        .frame(width: 15, height: 15)
                }
                .buttonStyle(.plain)
            }

            if !viewModel.conversations.isEmpty {
                VStack(spacing: 6) {
                    ForEach(viewModel.conversations) { conv in
                        let peer = conv.peerProfile
                        let displayName = (peer.relation.nickname?.isEmpty == false)
                            ? (peer.relation.nickname ?? peer.displayName)
                            : peer.displayName
                        let previewText: String = {
                            if !conv.lastMessagePreview.isEmpty {
                                return conv.lastMessagePreview
                            }
                            if conv.peerJoinedNotice {
                                return String(format: TelefamL10n.string("telefam_chat_joined_notice"), displayName)
                            }
                            return ""
                        }()
                        NavigationLink {
                            TelefamWatchQuickChatView(viewModel: viewModel, peer: peer, crimson: crimson)
                        } label: {
                            HStack(spacing: 8) {
                                TelefamWatchOwnerAvatar(
                                    avatarData: peer.avatarMediaId.flatMap { viewModel.contactMediaDataById[$0] },
                                    displayName: peer.displayName,
                                    crimson: crimson,
                                    size: 28
                                )
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(displayName)
                                        .font(.system(size: 12.5, weight: .semibold, design: .rounded))
                                        .lineLimit(1)
                                    if !previewText.isEmpty {
                                        Text(previewText)
                                            .font(.caption2)
                                            .foregroundStyle(.secondary)
                                            .lineLimit(1)
                                    }
                                }
                                Spacer(minLength: 4)
                                if conv.unreadCount > 0 {
                                    Text(conv.unreadCount > 99 ? "99+" : "\(conv.unreadCount)")
                                        .font(.system(size: 9.5, weight: .bold, design: .rounded))
                                        .foregroundStyle(.white)
                                        .padding(.horizontal, 5)
                                        .frame(minWidth: 18, minHeight: 18)
                                        .background(Capsule().fill(crimson))
                                }
                            }
                            .padding(.horizontal, 8)
                            .padding(.vertical, 6)
                            .background(
                                RoundedRectangle(cornerRadius: 12, style: .continuous)
                                    .fill(Color.secondary.opacity(0.16))
                            )
                        }
                        .buttonStyle(.plain)
                    }
                }
            } else {
                TelefamLucideIconView(kind: .messagesSquare, color: themeAccent)
                    .frame(width: 24, height: 24)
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
                    TelefamWatchContactsListView(viewModel: viewModel, crimson: crimson)
                } label: {
                    HStack(spacing: 6) {
                        TelefamLucideIconView(kind: .messageSquarePlus, color: .white)
                            .frame(width: 12, height: 12)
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
}

private struct TelefamWatchComingSoonList: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let crimson: Color

    var body: some View {
        List {
            NavigationLink(TelefamL10n.string("telefam_settings_add_account")) {
                TelefamWatchAccountsView(viewModel: viewModel, crimson: crimson)
            }
            NavigationLink(TelefamL10n.string("telefam_settings_share_profile")) {
                TelefamWatchShareProfileView(viewModel: viewModel, crimson: crimson)
            }
            NavigationLink(TelefamL10n.string("telefam_settings_delete_account")) {
                TelefamWatchDeleteAccountView(viewModel: viewModel, crimson: crimson)
            }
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

private struct TelefamWatchAccountsView: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let crimson: Color

    var body: some View {
        let activeId = viewModel.session?.userId ?? ""
        List {
            ForEach(viewModel.savedAccounts) { account in
                let isActive = account.userId == activeId
                VStack(alignment: .leading, spacing: 4) {
                    Text(account.displayName)
                        .font(.caption.bold())
                        .lineLimit(1)
                    Text("@\(account.username)")
                        .font(.caption2)
                        .foregroundStyle(.secondary)
                    if isActive {
                        Text(TelefamL10n.string("telefam_accounts_active_badge"))
                            .font(.caption2.bold())
                            .foregroundStyle(.green)
                    } else {
                        HStack(spacing: 8) {
                            Button(TelefamL10n.string("telefam_accounts_switch")) {
                                viewModel.requestSwitchAccount(account)
                            }
                            .font(.caption2.bold())
                            .foregroundStyle(crimson)

                            Button(TelefamL10n.string("telefam_remove"), role: .destructive) {
                                viewModel.removeSavedAccount(userId: account.userId)
                            }
                            .font(.caption2)
                        }
                    }
                }
            }

            Button {
                viewModel.requestAddAnotherAccount()
            } label: {
                HStack(spacing: 6) {
                    TelefamLucideIconView(kind: .plus, color: crimson)
                        .frame(width: 12, height: 12)
                    Text(TelefamL10n.string("telefam_accounts_add_button"))
                        .font(.caption2.bold())
                }
            }
        }
        .navigationTitle(TelefamL10n.string("telefam_accounts_saved_title"))
        .alert(
            TelefamL10n.string("telefam_accounts_logout_preview_title"),
            isPresented: $viewModel.showAddAccountLogoutPreview
        ) {
            Button(TelefamL10n.string("telefam_cancel"), role: .cancel) {
                viewModel.dismissAddAccountLogoutPreview()
            }
            Button(TelefamL10n.string("telefam_accounts_continue_logout"), role: .destructive) {
                viewModel.confirmAddAnotherAccount()
            }
        } message: {
            Text(TelefamL10n.string("telefam_accounts_logout_preview_add_body"))
        }
        .alert(
            TelefamL10n.string("telefam_accounts_logout_preview_title"),
            isPresented: Binding(
                get: { viewModel.switchAccountPreviewTarget != nil },
                set: { if !$0 { viewModel.dismissSwitchAccountPreview() } }
            )
        ) {
            Button(TelefamL10n.string("telefam_cancel"), role: .cancel) {
                viewModel.dismissSwitchAccountPreview()
            }
            Button(TelefamL10n.string("telefam_accounts_continue_logout"), role: .destructive) {
                viewModel.confirmSwitchAccount()
            }
        } message: {
            Text(
                String(
                    format: TelefamL10n.string("telefam_accounts_logout_preview_switch_body"),
                    viewModel.switchAccountPreviewTarget?.displayName ?? ""
                )
            )
        }
    }
}

private struct TelefamWatchShareProfileView: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let crimson: Color

    var body: some View {
        let username = viewModel.profile?.username.isEmpty == false ? (viewModel.profile?.username ?? "telefam") : "telefam"
        let displayName = viewModel.profile?.displayName.isEmpty == false ? (viewModel.profile?.displayName ?? "Telefam User") : "Telefam User"

        ScrollView {
            VStack(spacing: 6) {
                TelefamWatchOwnerAvatar(
                    avatarData: viewModel.avatarData,
                    displayName: displayName,
                    crimson: crimson,
                    size: 46
                )
                Text(displayName)
                    .font(.caption.bold())
                    .multilineTextAlignment(.center)
                Text("@\(username)")
                    .font(.caption2.bold())
                    .foregroundStyle(crimson)
                Text("https://telefam.app/@\(username)")
                    .font(.system(size: 10, design: .rounded))
                    .foregroundStyle(.secondary)
                    .multilineTextAlignment(.center)
            }
            .padding(.horizontal, 6)
        }
        .navigationTitle(TelefamL10n.string("telefam_settings_share_profile"))
    }
}

private struct TelefamWatchDeleteAccountView: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let crimson: Color
    @State private var otpInput: String = ""
    @State private var showConfirm: Bool = false

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 8) {
                Text(TelefamL10n.string("telefam_delete_notice_title"))
                    .font(.caption.bold())
                    .foregroundStyle(crimson)
                Text(TelefamL10n.string("telefam_delete_notice_body"))
                    .font(.system(size: 10.5))
                    .foregroundStyle(.secondary)

                if viewModel.session?.authMethod == "APPLE" {
                    Text(TelefamL10n.string("telefam_delete_verify_apple_sub"))
                        .font(.system(size: 10))
                } else {
                    Button {
                        viewModel.sendDeleteAccountOtp()
                    } label: {
                        Text(TelefamL10n.string("telefam_delete_send_otp_btn"))
                            .font(.caption2.bold())
                            .frame(maxWidth: .infinity)
                    }
                    .disabled(viewModel.isDeleteAccountLoading)

                    if !viewModel.deleteOtpChallengeId.isEmpty {
                        TextField(
                            "000000",
                            text: Binding(
                                get: { otpInput },
                                set: { otpInput = String($0.filter(\.isNumber).prefix(6)) }
                            )
                        )
                        .multilineTextAlignment(.center)

                        Button(role: .destructive) {
                            showConfirm = true
                        } label: {
                            Text(TelefamL10n.string("telefam_delete_confirm_btn"))
                                .font(.caption2.bold())
                        }
                        .disabled(otpInput.count != 6 || viewModel.isDeleteAccountLoading)
                    }
                }
            }
            .padding(.horizontal, 6)
        }
        .navigationTitle(TelefamL10n.string("telefam_settings_delete_account"))
        .alert(TelefamL10n.string("telefam_settings_delete_account"), isPresented: $showConfirm) {
            Button(TelefamL10n.string("telefam_cancel"), role: .cancel) {}
            Button(TelefamL10n.string("telefam_delete_confirm_btn"), role: .destructive) {
                viewModel.confirmDeleteAccountWithOtp(otpInput)
            }
        } message: {
            Text(TelefamL10n.string("telefam_delete_notice_body"))
        }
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
                                TelefamLucideIconView(kind: .checkCircle2, color: crimson)
                                    .frame(width: 14, height: 14)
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
                                TelefamLucideIconView(kind: .checkCircle2, color: crimson)
                                    .frame(width: 14, height: 14)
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

                NavigationLink {
                    TelefamWatchQuickChatView(viewModel: viewModel, peer: contact, crimson: crimson)
                } label: {
                    HStack(spacing: 6) {
                        TelefamLucideIconView(kind: .messageCircle, color: crimson)
                            .frame(width: 13, height: 13)
                        Text(TelefamL10n.string("telefam_message"))
                            .font(.system(size: 13, weight: .bold, design: .rounded))
                    }
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 8)
                    .background(
                        Capsule()
                            .stroke(crimson.opacity(0.6), lineWidth: 1)
                    )
                }
                .buttonStyle(.plain)
            }
            .padding(.horizontal, 6)
        }
        .navigationTitle(contact.displayName)
    }
}

private struct TelefamWatchQuickChatView: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let peer: TelefamContactSummaryDto
    let crimson: Color
    @State private var draftText: String = ""

    var body: some View {
        let activeBubble = TelefamThemesCatalog.resolveBubble(viewModel.appearanceSettings.bubbleColorId)
        let bubbleGradient = LinearGradient(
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
        let bubbleFg = Color(
            red: Double((activeBubble.textHex >> 16) & 0xFF) / 255.0,
            green: Double((activeBubble.textHex >> 8) & 0xFF) / 255.0,
            blue: Double(activeBubble.textHex & 0xFF) / 255.0
        )

        VStack(spacing: 6) {
            if viewModel.activeChatMessages.isEmpty {
                Spacer(minLength: 4)
                Text(TelefamL10n.string("telefam_chat_empty_title"))
                    .font(.caption2.bold())
                    .multilineTextAlignment(.center)
                Button {
                    viewModel.sendGreetingSticker()
                } label: {
                    Text("🦊 👋")
                        .font(.system(size: 32))
                        .padding(.vertical, 6)
                        .padding(.horizontal, 14)
                        .background(Capsule().fill(crimson.opacity(0.16)))
                }
                .buttonStyle(.plain)
                .accessibilityLabel(TelefamL10n.string("telefam_cd_greeting_sticker"))
                Spacer(minLength: 4)
            } else {
                ScrollViewReader { proxy in
                    ScrollView {
                        LazyVStack(spacing: 6) {
                            ForEach(viewModel.activeChatMessages) { msg in
                                let isSticker = ["STICKER", "GIF", "CLIP", "EMOJI"].contains(msg.contentKind)
                                HStack {
                                    if msg.isOutgoing { Spacer(minLength: 18) }
                                    if isSticker {
                                        Text(msg.stickerEmoji?.isEmpty == false ? (msg.stickerEmoji ?? "✨") : msg.text)
                                            .font(.system(size: 26))
                                    } else {
                                        Text(msg.text)
                                            .font(.caption2)
                                            .foregroundStyle(msg.isOutgoing ? bubbleFg : .primary)
                                            .padding(.horizontal, 10)
                                            .padding(.vertical, 6)
                                            .background(
                                                RoundedRectangle(cornerRadius: 12, style: .continuous)
                                                    .fill(msg.isOutgoing ? AnyShapeStyle(bubbleGradient) : AnyShapeStyle(Color.secondary.opacity(0.24)))
                                            )
                                    }
                                    if !msg.isOutgoing { Spacer(minLength: 18) }
                                }
                                .id(msg.messageId)
                            }
                        }
                    }
                    .onChange(of: viewModel.activeChatMessages.count) { _ in
                        if let lastId = viewModel.activeChatMessages.last?.messageId {
                            withAnimation {
                                proxy.scrollTo(lastId, anchor: .bottom)
                            }
                        }
                    }
                }
            }

            HStack(spacing: 6) {
                TextField(TelefamL10n.string("telefam_chat_message_hint"), text: $draftText)
                    .font(.caption2)
                Button {
                    let clean = draftText.trimmingCharacters(in: .whitespacesAndNewlines)
                    guard !clean.isEmpty else { return }
                    viewModel.sendChatText(clean)
                    draftText = ""
                } label: {
                    Circle()
                        .fill(crimson)
                        .frame(width: 28, height: 28)
                        .overlay(
                            TelefamLucideIconView(kind: .sendHorizontal, color: .white)
                                .frame(width: 13, height: 13)
                        )
                }
                .buttonStyle(.plain)
                .disabled(draftText.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
            }
        }
        .padding(.horizontal, 4)
        .navigationTitle(peer.displayName)
        .onAppear {
            viewModel.openChatWithUser(peer)
        }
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
                        TelefamLucideIconView(kind: .refreshCw, color: crimson)
                            .frame(width: 13, height: 13)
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

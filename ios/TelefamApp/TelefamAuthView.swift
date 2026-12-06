import SwiftUI
import TelefamShared

struct TelefamAuthView: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    @Environment(\.colorScheme) private var colorScheme
    @State private var showCountryPicker = false

    var body: some View {
        let palette = TelefamPalette.resolve(for: colorScheme)

        ZStack {
            palette.canvasBackground
                .ignoresSafeArea()

            VStack {
                TelefamTopWaveShape()
                    .fill(
                        LinearGradient(
                            colors: [palette.waveTopStart, palette.waveTopEnd],
                            startPoint: .leading,
                            endPoint: .trailing
                        )
                    )
                    .frame(height: 82)
                    .ignoresSafeArea(edges: .top)
                Spacer()
            }
            .ignoresSafeArea()

            VStack {
                Spacer()
                TelefamBottomWaveShape()
                    .fill(
                        LinearGradient(
                            colors: [palette.waveTopStart, palette.waveTopEnd],
                            startPoint: .leading,
                            endPoint: .trailing
                        )
                    )
                    .frame(height: 126)
                    .ignoresSafeArea(edges: .bottom)
            }
            .ignoresSafeArea()

            ScrollView(showsIndicators: false) {
                VStack(spacing: 0) {
                    Spacer().frame(height: 22)

                    TelefamPaperPlaneLogo(palette: palette)

                    Spacer().frame(height: 10)

                    Text(TelefamL10n.string("telefam_brand_title"))
                        .font(.system(size: 33, weight: .heavy, design: .rounded))
                        .foregroundStyle(palette.headingCrimson)

                    Spacer().frame(height: 2)

                    Text(TelefamL10n.string("telefam_tagline"))
                        .font(.system(size: 14.5, weight: .medium, design: .rounded))
                        .foregroundStyle(palette.textPrimary)
                        .multilineTextAlignment(.center)

                    Spacer().frame(height: 10)

                    TelefamEmeraldFrameCard(palette: palette) {
                        Group {
                            switch viewModel.step {
                            case .phoneEntry:
                                PhoneEntryCardBody(
                                    viewModel: viewModel,
                                    palette: palette,
                                    onOpenCountryPicker: { showCountryPicker = true }
                                )
                            case .otpEntry:
                                OtpEntryCardBody(
                                    viewModel: viewModel,
                                    palette: palette
                                )
                            case .authenticated:
                                AuthenticatedCardBody(
                                    session: viewModel.session,
                                    palette: palette,
                                    onSignOut: { viewModel.signOut() }
                                )
                            }
                        }
                        .animation(.easeInOut(duration: 0.22), value: viewModel.step)
                    }
                    .frame(maxWidth: 460)

                    Spacer().frame(height: 100)
                }
                .padding(.horizontal, 18)
                .frame(maxWidth: .infinity)
            }
            .scrollDismissesKeyboard(.interactively)
        }
        .sheet(isPresented: $showCountryPicker) {
            TelefamCountryPickerSheet(
                selectedCountry: viewModel.selectedCountry,
                suggestedCountry: viewModel.suggestedCountry,
                palette: palette,
                onSelect: { country in
                    viewModel.selectCountry(country)
                }
            )
            .presentationDetents([.medium, .large])
        }
    }
}

private struct PhoneEntryCardBody: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let palette: TelefamPalette
    let onOpenCountryPicker: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            if let notice = viewModel.profileMessage, !notice.isEmpty {
                Text(notice)
                    .font(.system(size: 12.5, weight: .medium, design: .rounded))
                    .foregroundStyle(palette.textPrimary)
                    .multilineTextAlignment(.center)
                    .padding(.horizontal, 12)
                    .padding(.vertical, 9)
                    .frame(maxWidth: .infinity)
                    .background(
                        RoundedRectangle(cornerRadius: 12, style: .continuous)
                            .fill(palette.homeIconBadgeBg)
                    )
                    .padding(.bottom, 12)
            }

            Text(TelefamL10n.string("telefam_phone_heading"))
                .font(.system(size: 21, weight: .bold, design: .rounded))
                .foregroundStyle(palette.headingCrimson)
                .multilineTextAlignment(.center)

            Spacer().frame(height: 6)

            Text(TelefamL10n.string("telefam_phone_subtitle"))
                .font(.system(size: 13.5, weight: .medium, design: .rounded))
                .foregroundStyle(palette.textSecondary)
                .multilineTextAlignment(.center)

            Spacer().frame(height: 22)

            HStack(spacing: 0) {
                Button(action: onOpenCountryPicker) {
                    HStack(spacing: 6) {
                        Text(viewModel.selectedCountry.flagEmoji)
                            .font(.system(size: 21))
                        Text(viewModel.selectedCountry.dialCode)
                            .font(.system(size: 15.5, weight: .semibold, design: .rounded))
                            .foregroundStyle(palette.textPrimary)
                        TelefamLucideIconView(kind: .chevronDown, color: palette.textPrimary)
                            .frame(width: 14, height: 14)
                    }
                    .padding(.horizontal, 6)
                    .frame(minHeight: 48)
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel(TelefamL10n.string("telefam_cd_country_selector"))

                Rectangle()
                    .fill(palette.dividerColor)
                    .frame(width: 1, height: 26)
                    .padding(.horizontal, 8)

                TextField(
                    "",
                    text: Binding(
                        get: { viewModel.phoneInput },
                        set: { viewModel.updatePhoneInput($0) }
                    ),
                    prompt: Text(TelefamL10n.string("telefam_phone_hint"))
                        .foregroundStyle(palette.textHint)
                )
                .keyboardType(.phonePad)
                .textContentType(.telephoneNumber)
                .submitLabel(.done)
                .onSubmit { viewModel.sendOtp() }
                .font(.system(size: 15.5, weight: .medium, design: .rounded))
                .foregroundStyle(palette.textPrimary)
                .tint(palette.brandCrimson)
                .frame(minHeight: 48)
            }
            .padding(.horizontal, 10)
            .frame(minHeight: 54)
            .background(
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .fill(palette.inputSurface)
            )
            .overlay(
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .stroke(palette.inputGreenBorder, lineWidth: 1.4)
            )

            SanitizedErrorBanner(message: viewModel.errorMessage, palette: palette)

            Spacer().frame(height: 18)

            TelefamPrimaryButton(
                title: TelefamL10n.string("telefam_send_otp"),
                isLoading: viewModel.isLoading,
                isEnabled: !viewModel.phoneInput.isEmpty,
                palette: palette,
                action: { viewModel.sendOtp() }
            )

            Spacer().frame(height: 16)

            HStack(spacing: 12) {
                Rectangle()
                    .fill(palette.dividerColor)
                    .frame(height: 1)
                Text(TelefamL10n.string("telefam_or"))
                    .font(.system(size: 13.5, weight: .bold, design: .rounded))
                    .foregroundStyle(palette.textPrimary)
                Rectangle()
                    .fill(palette.dividerColor)
                    .frame(height: 1)
            }

            Spacer().frame(height: 16)

            TelefamAppleButton(
                title: TelefamL10n.string("telefam_continue_apple"),
                isLoading: viewModel.isLoading,
                palette: palette,
                action: { viewModel.continueWithApple() }
            )

            if !viewModel.savedAccounts.isEmpty {
                Spacer().frame(height: 18)

                VStack(alignment: .leading, spacing: 8) {
                    Text(TelefamL10n.string("telefam_accounts_saved_title"))
                        .font(.system(size: 12.5, weight: .bold, design: .rounded))
                        .foregroundStyle(palette.homeMutedText)

                    ForEach(viewModel.savedAccounts) { account in
                        Button {
                            viewModel.requestSwitchAccount(account)
                        } label: {
                            HStack(spacing: 10) {
                                TelefamContactAvatarView(
                                    avatarData: account.avatarMediaId.flatMap { viewModel.contactMediaDataById[$0] },
                                    displayName: account.displayName,
                                    palette: palette,
                                    size: 36
                                )
                                VStack(alignment: .leading, spacing: 1) {
                                    Text(account.displayName)
                                        .font(.system(size: 13.5, weight: .bold, design: .rounded))
                                        .foregroundStyle(palette.textPrimary)
                                        .lineLimit(1)
                                    Text("@\(account.username)")
                                        .font(.system(size: 11.5, weight: .regular, design: .rounded))
                                        .foregroundStyle(palette.homeMutedText)
                                        .lineLimit(1)
                                }
                                Spacer(minLength: 4)
                                Text(TelefamL10n.string("telefam_accounts_switch"))
                                    .font(.system(size: 12, weight: .semibold, design: .rounded))
                                    .foregroundStyle(palette.headingCrimson)
                            }
                            .padding(.horizontal, 10)
                            .padding(.vertical, 8)
                            .background(RoundedRectangle(cornerRadius: 12, style: .continuous).fill(palette.inputSurface))
                            .overlay(RoundedRectangle(cornerRadius: 12, style: .continuous).stroke(palette.dividerColor, lineWidth: 1))
                        }
                        .buttonStyle(.plain)
                    }
                }

                if viewModel.isAddingAccountFlow {
                    Button {
                        viewModel.cancelAddAccountFlow()
                    } label: {
                        Text(TelefamL10n.string("telefam_cancel"))
                            .font(.system(size: 14, weight: .bold, design: .rounded))
                            .foregroundStyle(palette.headingCrimson)
                            .frame(minHeight: 44)
                    }
                    .buttonStyle(.plain)
                    .padding(.top, 6)
                }
            }
        }
        .padding(.top, 8)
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

private struct OtpEntryCardBody: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let palette: TelefamPalette
    @FocusState private var isOtpFieldFocused: Bool

    var body: some View {
        let remainingFormatted = TelefamAuthViewModel.formatDuration(viewModel.cooldownRemainingSeconds)
        let tierFormatted = TelefamAuthViewModel.formatDuration(viewModel.currentTierSeconds)
        let canResend = viewModel.cooldownRemainingSeconds <= 0 && !viewModel.isLoading

        VStack(spacing: 0) {
            Text(TelefamL10n.string("telefam_otp_heading"))
                .font(.system(size: 23, weight: .bold, design: .rounded))
                .foregroundStyle(palette.headingCrimson)
                .multilineTextAlignment(.center)

            Spacer().frame(height: 6)

            Text(TelefamL10n.string("telefam_otp_subtitle"))
                .font(.system(size: 14, weight: .medium, design: .rounded))
                .foregroundStyle(palette.textSecondary)
                .multilineTextAlignment(.center)

            Spacer().frame(height: 2)

            Text(viewModel.formattedDisplayPhone)
                .font(.system(size: 15.5, weight: .bold, design: .rounded))
                .foregroundStyle(palette.textPrimary)
                .multilineTextAlignment(.center)

            Spacer().frame(height: 18)

            ZStack {
                TextField(
                    "",
                    text: Binding(
                        get: { viewModel.otpCode },
                        set: { viewModel.updateOtpCode($0) }
                    )
                )
                .keyboardType(.numberPad)
                .textContentType(.oneTimeCode)
                .focused($isOtpFieldFocused)
                .tint(.clear)
                .foregroundStyle(.clear)
                .frame(width: 1, height: 1)
                .opacity(0.01)

                GeometryReader { proxy in
                    let spacing: CGFloat = 7
                    let rawWidth = (proxy.size.width - spacing * 5) / 6
                    let boxWidth = min(max(rawWidth, 38), 50)

                    HStack(spacing: spacing) {
                        ForEach(0..<6, id: \.self) { index in
                            let chars = Array(viewModel.otpCode)
                            let digit = index < chars.count ? String(chars[index]) : nil
                            let isFocused = viewModel.otpCode.count == index && isOtpFieldFocused

                            ZStack {
                                RoundedRectangle(cornerRadius: 12, style: .continuous)
                                    .fill(palette.inputSurface)
                                RoundedRectangle(cornerRadius: 12, style: .continuous)
                                    .stroke(palette.inputGreenBorder, lineWidth: isFocused ? 2 : 1.3)

                                if let digit {
                                    Text(digit)
                                        .font(.system(size: 20, weight: .bold, design: .rounded))
                                        .foregroundStyle(palette.textPrimary)
                                } else {
                                    Text("•")
                                        .font(.system(size: 20, weight: .bold, design: .rounded))
                                        .foregroundStyle(palette.textHint.opacity(0.45))
                                }
                            }
                            .frame(width: boxWidth, height: 52)
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .center)
                }
                .frame(height: 52)
            }
            .contentShape(Rectangle())
            .onTapGesture {
                isOtpFieldFocused = true
            }
            .onAppear {
                isOtpFieldFocused = true
            }

            SanitizedErrorBanner(message: viewModel.errorMessage, palette: palette)

            Spacer().frame(height: 18)

            TelefamPrimaryButton(
                title: TelefamL10n.string("telefam_verify_otp"),
                isLoading: viewModel.isLoading,
                isEnabled: viewModel.otpCode.count == 6,
                palette: palette,
                action: { viewModel.verifyOtp() }
            )

            Spacer().frame(height: 16)

            (
                Text(TelefamL10n.string("telefam_resend_in_prefix"))
                    .foregroundStyle(palette.textSecondary)
                + Text(remainingFormatted)
                    .fontWeight(.bold)
                    .foregroundStyle(palette.headingCrimson)
            )
            .font(.system(size: 14, weight: .medium, design: .rounded))
            .multilineTextAlignment(.center)

            Spacer().frame(height: 4)

            HStack(spacing: 0) {
                Text("\(TelefamL10n.string("telefam_after_prefix"))\(tierFormatted)\(TelefamL10n.string("telefam_you_can_prefix"))")
                    .font(.system(size: 13.5, weight: .medium, design: .rounded))
                    .foregroundStyle(palette.textSecondary)

                Button {
                    viewModel.resendOtp()
                } label: {
                    Text(TelefamL10n.string("telefam_resend_code"))
                        .font(.system(size: 13.5, weight: .bold, design: .rounded))
                        .foregroundStyle(
                            canResend
                                ? palette.headingCrimson
                                : palette.headingCrimson.opacity(0.55)
                        )
                        .padding(.horizontal, 4)
                        .frame(minHeight: 48)
                }
                .buttonStyle(.plain)
                .disabled(!canResend)
            }

            Button {
                viewModel.returnToPhoneEntry()
            } label: {
                Text(TelefamL10n.string("telefam_change_phone"))
                    .font(.system(size: 14.5, weight: .bold, design: .rounded))
                    .foregroundStyle(palette.headingCrimson)
                    .padding(.horizontal, 12)
                    .frame(minHeight: 48)
            }
            .buttonStyle(.plain)
        }
        .padding(.top, 8)
    }
}

private struct AuthenticatedCardBody: View {
    let session: TelefamAuthSessionResponseDto?
    let palette: TelefamPalette
    let onSignOut: () -> Void

    var body: some View {
        VStack(spacing: 10) {
            TelefamLucideIconView(kind: .shieldCheck, color: palette.inputGreenBorder)
                .frame(width: 44, height: 44)
                .accessibilityLabel(TelefamL10n.string("telefam_cd_shield"))

            Text(TelefamL10n.string("telefam_verified_title"))
                .font(.system(size: 21, weight: .bold, design: .rounded))
                .foregroundStyle(palette.headingCrimson)
                .multilineTextAlignment(.center)

            Text(TelefamL10n.string("telefam_verified_subtitle"))
                .font(.system(size: 14, weight: .medium, design: .rounded))
                .foregroundStyle(palette.textSecondary)
                .multilineTextAlignment(.center)

            if let session {
                Text("\(session.authMethod) • \(session.displayIdentifier)")
                    .font(.system(size: 14, weight: .semibold, design: .rounded))
                    .foregroundStyle(palette.textPrimary)
                    .padding(.horizontal, 14)
                    .padding(.vertical, 10)
                    .background(
                        RoundedRectangle(cornerRadius: 12, style: .continuous)
                            .fill(palette.inputSurface)
                    )
                    .overlay(
                        RoundedRectangle(cornerRadius: 12, style: .continuous)
                            .stroke(palette.inputGreenBorder.opacity(0.6), lineWidth: 1)
                    )
                    .padding(.top, 4)
            }

            Button(action: onSignOut) {
                Text(TelefamL10n.string("telefam_sign_out"))
                    .font(.system(size: 15, weight: .bold, design: .rounded))
                    .foregroundStyle(palette.headingCrimson)
                    .frame(maxWidth: .infinity)
                    .frame(minHeight: 48)
                    .overlay(
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .stroke(palette.headingCrimson, lineWidth: 1.2)
                    )
            }
            .buttonStyle(.plain)
            .padding(.top, 10)
        }
        .padding(.top, 10)
    }
}

private struct SanitizedErrorBanner: View {
    let message: String?
    let palette: TelefamPalette

    var body: some View {
        if let message, !message.isEmpty {
            Text(message)
                .font(.system(size: 13, weight: .medium, design: .rounded))
                .foregroundStyle(palette.errorText)
                .multilineTextAlignment(.center)
                .frame(maxWidth: .infinity)
                .padding(.horizontal, 12)
                .padding(.vertical, 8)
                .background(
                    RoundedRectangle(cornerRadius: 10, style: .continuous)
                        .fill(palette.errorSurface)
                )
                .padding(.top, 12)
        }
    }
}

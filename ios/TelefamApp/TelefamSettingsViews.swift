import CoreImage
import CoreImage.CIFilterBuiltins
import SwiftUI
import TelefamShared
import UIKit
import UniformTypeIdentifiers

// MARK: - Shared Settings Top Bar & Cards

struct TelefamCrimsonSettingsTopBar: View {
    let title: String
    let palette: TelefamPalette
    let onBack: () -> Void

    var body: some View {
        HStack(spacing: 8) {
            Button(action: onBack) {
                TelefamLucideIconView(kind: .chevronLeft, color: .white)
                    .frame(width: 24, height: 24)
                    .frame(width: 48, height: 48)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(TelefamL10n.string("telefam_cd_back"))

            Text(title)
                .font(.system(size: 19, weight: .semibold, design: .rounded))
                .foregroundStyle(.white)
                .lineLimit(1)
                .frame(maxWidth: .infinity)

            Spacer()
                .frame(width: 48, height: 48)
        }
        .padding(.horizontal, 6)
        .padding(.top, 4)
        .padding(.bottom, 6)
        .background(palette.homeHeaderCrimson.ignoresSafeArea(edges: .top))
    }
}

private struct TelefamSettingsSearchBar: View {
    @Binding var query: String
    let placeholder: String
    let isDark: Bool
    let palette: TelefamPalette

    var body: some View {
        let fill = isDark ? Color(hex: 0x1F212B) : Color(hex: 0xEBECEF)
        HStack(spacing: 10) {
            TelefamLucideIconView(kind: .search, color: palette.homeMutedText)
                .frame(width: 17, height: 17)

            TextField(placeholder, text: $query)
                .font(.system(size: 14.5, weight: .regular, design: .rounded))
                .foregroundStyle(palette.textPrimary)
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()

            if !query.isEmpty {
                Button {
                    query = ""
                } label: {
                    TelefamLucideIconView(kind: .x, color: palette.homeMutedText)
                        .frame(width: 16, height: 16)
                        .frame(width: 32, height: 32)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel(TelefamL10n.string("telefam_close"))
            }
        }
        .padding(.horizontal, 14)
        .frame(height: 44)
        .background(Capsule().fill(fill))
    }
}

private struct TelefamSettingsSwitchControl: View {
    let isOn: Bool
    let isDark: Bool
    let title: String
    let onToggle: (Bool) -> Void

    var body: some View {
        let trackColor: Color = isOn
            ? Color(hex: 0xE00717)
            : (isDark ? Color(hex: 0x343846) : Color(hex: 0xD1D5DF))

        Button {
            withAnimation(.spring(response: 0.22, dampingFraction: 0.8)) {
                onToggle(!isOn)
            }
        } label: {
            ZStack(alignment: isOn ? .trailing : .leading) {
                RoundedRectangle(cornerRadius: 17, style: .continuous)
                    .fill(trackColor)
                    .frame(width: 54, height: 32)
                Circle()
                    .fill(Color.white)
                    .frame(width: 26, height: 26)
                    .padding(3)
                    .shadow(color: Color.black.opacity(0.14), radius: 1.5, x: 0, y: 1)
            }
            .frame(minWidth: 54, minHeight: 48)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(title)
        .accessibilityValue(isOn ? "On" : "Off")
    }
}

private struct TelefamSettingsToggleCard: View {
    let title: String
    let subtitle: String
    let isOn: Bool
    let icon: TelefamLucideIconKind
    let iconColor: Color
    let isDark: Bool
    let palette: TelefamPalette
    let onToggle: (Bool) -> Void

    var body: some View {
        let cardBg = isDark ? Color(hex: 0x17181E) : Color.white
        let border = isDark ? Color(hex: 0x282B36) : Color(hex: 0xE7E8EC)

        HStack(spacing: 12) {
            TelefamLucideIconView(kind: icon, color: iconColor)
                .frame(width: 22, height: 22)
                .frame(width: 34, height: 34)

            VStack(alignment: .leading, spacing: 2) {
                Text(title)
                    .font(.system(size: 14.5, weight: .bold, design: .rounded))
                    .foregroundStyle(palette.textPrimary)
                Text(subtitle)
                    .font(.system(size: 12, weight: .regular, design: .rounded))
                    .foregroundStyle(palette.homeMutedText)
                    .fixedSize(horizontal: false, vertical: true)
            }

            Spacer(minLength: 8)

            TelefamSettingsSwitchControl(
                isOn: isOn,
                isDark: isDark,
                title: title,
                onToggle: onToggle
            )
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 10)
        .background(RoundedRectangle(cornerRadius: 14, style: .continuous).fill(cardBg))
        .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).stroke(border, lineWidth: 1))
    }
}

private struct TelefamAudienceSelectCard: View {
    let title: String
    let subtitle: String
    let value: String
    let icon: TelefamLucideIconKind
    let iconColor: Color
    let isDark: Bool
    let palette: TelefamPalette
    let onSelect: (String) -> Void

    var body: some View {
        let cardBg = isDark ? Color(hex: 0x17181E) : Color.white
        let border = isDark ? Color(hex: 0x282B36) : Color(hex: 0xE7E8EC)
        let norm = value.uppercased()
        let labelKey: String = {
            switch norm {
            case "CONTACTS": return "telefam_privacy_contacts"
            case "NOBODY": return "telefam_privacy_nobody"
            default: return "telefam_privacy_anyone"
            }
        }()
        let pillBg: Color = norm == "NOBODY"
            ? (isDark ? Color(hex: 0x282B36) : Color(hex: 0xECEEF3))
            : (isDark ? Color(hex: 0x3A161D) : Color(hex: 0xFDECEF))
        let pillTint: Color = norm == "NOBODY"
            ? palette.textSecondary
            : (isDark ? Color(hex: 0xFF6B76) : Color(hex: 0xE00717))

        HStack(spacing: 12) {
            TelefamLucideIconView(kind: icon, color: iconColor)
                .frame(width: 22, height: 22)
                .frame(width: 34, height: 34)

            VStack(alignment: .leading, spacing: 2) {
                Text(title)
                    .font(.system(size: 14.5, weight: .bold, design: .rounded))
                    .foregroundStyle(palette.textPrimary)
                Text(subtitle)
                    .font(.system(size: 12, weight: .regular, design: .rounded))
                    .foregroundStyle(palette.homeMutedText)
                    .fixedSize(horizontal: false, vertical: true)
            }

            Spacer(minLength: 8)

            Menu {
                ForEach(["ANYONE", "CONTACTS", "NOBODY"], id: \.self) { opt in
                    let optKey = opt == "CONTACTS"
                        ? "telefam_privacy_contacts"
                        : (opt == "NOBODY" ? "telefam_privacy_nobody" : "telefam_privacy_anyone")
                    Button {
                        onSelect(opt)
                    } label: {
                        menuCheckLabel(title: TelefamL10n.string(optKey), selected: norm == opt, tint: palette.brandCrimson)
                    }
                }
            } label: {
                HStack(spacing: 5) {
                    Text(TelefamL10n.string(labelKey))
                        .font(.system(size: 13, weight: .semibold, design: .rounded))
                        .foregroundStyle(pillTint)
                    TelefamLucideIconView(kind: .chevronDown, color: pillTint)
                        .frame(width: 13, height: 13)
                }
                .padding(.horizontal, 12)
                .padding(.vertical, 7)
                .frame(minHeight: 34)
                .background(Capsule().fill(pillBg))
            }
            .frame(minHeight: 48)
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 10)
        .background(RoundedRectangle(cornerRadius: 14, style: .continuous).fill(cardBg))
        .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).stroke(border, lineWidth: 1))
    }

    @MainActor
    @ViewBuilder
    private func menuCheckLabel(title: String, selected: Bool, tint: Color) -> some View {
        if selected,
           let img = ImageRenderer(
               content: TelefamLucideIconView(kind: .check, color: tint)
                   .frame(width: 16, height: 16)
           ).uiImage {
            Label {
                Text(title)
            } icon: {
                Image(uiImage: img)
            }
        } else {
            Text(title)
        }
    }
}

private struct TelefamChipPill: View {
    let label: String
    let selected: Bool
    let isDark: Bool
    let palette: TelefamPalette
    let action: () -> Void

    var body: some View {
        let bg = selected
            ? Color(hex: 0xE00717)
            : (isDark ? Color(hex: 0x1F212B) : Color(hex: 0xF1F2F6))
        let fg = selected ? Color.white : palette.textPrimary

        Button(action: action) {
            Text(label)
                .font(.system(size: 12.5, weight: selected ? .semibold : .medium, design: .rounded))
                .foregroundStyle(fg)
                .lineLimit(1)
                .padding(.horizontal, 13)
                .frame(minHeight: 36)
                .frame(maxWidth: .infinity)
                .background(Capsule().fill(bg))
        }
        .buttonStyle(.plain)
    }
}

private struct TelefamJsonExportDocument: FileDocument {
    static var readableContentTypes: [UTType] { [.json] }
    var text: String

    init(text: String) {
        self.text = text
    }

    init(configuration: ReadConfiguration) throws {
        if let data = configuration.file.regularFileContents,
           let str = String(data: data, encoding: .utf8) {
            text = str
        } else {
            text = "{}"
        }
    }

    func fileWrapper(configuration: WriteConfiguration) throws -> FileWrapper {
        FileWrapper(regularFileWithContents: Data(text.utf8))
    }
}

// MARK: - 1. Settings & Privacy Home

struct TelefamSettingsHomeView: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let isDark: Bool
    let palette: TelefamPalette
    let onOpenOverlay: (TelefamHomeOverlay) -> Void
    let onBack: () -> Void

    private struct SettingsEntry: Identifiable {
        let id: String
        let icon: TelefamLucideIconKind
        let title: String
        let subtitle: String
        let keywords: String
        let destination: TelefamHomeOverlay
    }

    private struct SettingsSectionGroup: Identifiable {
        let id: String
        let title: String
        let rows: [SettingsEntry]
    }

    private var allSections: [SettingsSectionGroup] {
        [
            SettingsSectionGroup(
                id: "account",
                title: TelefamL10n.string("telefam_settings_sec_account"),
                rows: [
                    SettingsEntry(
                        id: "add_account",
                        icon: .plus,
                        title: TelefamL10n.string("telefam_settings_add_account"),
                        subtitle: TelefamL10n.string("telefam_settings_add_account_sub"),
                        keywords: "switch multiple profile login",
                        destination: .settingsAddAccount
                    ),
                    SettingsEntry(
                        id: "delete_account",
                        icon: .trash2,
                        title: TelefamL10n.string("telefam_settings_delete_account"),
                        subtitle: TelefamL10n.string("telefam_settings_delete_account_sub"),
                        keywords: "remove erase 30 days download export data",
                        destination: .settingsDeleteAccount
                    ),
                    SettingsEntry(
                        id: "account_privacy",
                        icon: .shieldCheck,
                        title: TelefamL10n.string("telefam_settings_account_privacy"),
                        subtitle: TelefamL10n.string("telefam_settings_account_privacy_sub"),
                        keywords: "private account activity status calls contacts blocked",
                        destination: .settingsAccountPrivacy
                    ),
                    SettingsEntry(
                        id: "share_profile",
                        icon: .share2,
                        title: TelefamL10n.string("telefam_settings_share_profile"),
                        subtitle: TelefamL10n.string("telefam_settings_share_profile_sub"),
                        keywords: "qr code url copy link username",
                        destination: .settingsShareProfile
                    )
                ]
            ),
            SettingsSectionGroup(
                id: "content",
                title: TelefamL10n.string("telefam_settings_sec_content"),
                rows: [
                    SettingsEntry(
                        id: "notifications",
                        icon: .bell,
                        title: TelefamL10n.string("telefam_settings_notifications"),
                        subtitle: TelefamL10n.string("telefam_settings_notifications_sub"),
                        keywords: "push email sms alerts sound previews",
                        destination: .settingsNotifications
                    ),
                    SettingsEntry(
                        id: "content_prefs",
                        icon: .heart,
                        title: TelefamL10n.string("telefam_settings_content_prefs"),
                        subtitle: TelefamL10n.string("telefam_settings_content_prefs_sub"),
                        keywords: "suggested language video quality autoplay data saver",
                        destination: .settingsContentPrefs
                    )
                ]
            ),
            SettingsSectionGroup(
                id: "privacy_safety",
                title: TelefamL10n.string("telefam_settings_sec_privacy_safety"),
                rows: [
                    SettingsEntry(
                        id: "interaction_privacy",
                        icon: .lock,
                        title: TelefamL10n.string("telefam_settings_interaction_privacy"),
                        subtitle: TelefamL10n.string("telefam_settings_interaction_privacy_sub"),
                        keywords: "videos likes comments following mentions",
                        destination: .settingsInteractionPrivacy
                    ),
                    SettingsEntry(
                        id: "blocked_accounts",
                        icon: .ban,
                        title: TelefamL10n.string("telefam_settings_blocked_accounts"),
                        subtitle: TelefamL10n.string("telefam_settings_blocked_accounts_sub"),
                        keywords: "unblock restrict users",
                        destination: .settingsBlockedAccounts
                    ),
                    SettingsEntry(
                        id: "report_problem",
                        icon: .flag,
                        title: TelefamL10n.string("telefam_settings_report_problem"),
                        subtitle: TelefamL10n.string("telefam_settings_report_problem_sub"),
                        keywords: "feedback bug ticket abuse",
                        destination: .settingsReportProblem
                    ),
                    SettingsEntry(
                        id: "safety_center",
                        icon: .shieldCheck,
                        title: TelefamL10n.string("telefam_settings_safety_center"),
                        subtitle: TelefamL10n.string("telefam_settings_safety_center_sub"),
                        keywords: "tips tools safety scams encryption",
                        destination: .settingsSafetyCenter
                    )
                ]
            ),
            SettingsSectionGroup(
                id: "support_about",
                title: TelefamL10n.string("telefam_settings_sec_support_about"),
                rows: [
                    SettingsEntry(
                        id: "help_support",
                        icon: .circleHelp,
                        title: TelefamL10n.string("telefam_settings_help_support"),
                        subtitle: TelefamL10n.string("telefam_settings_help_support_sub"),
                        keywords: "faq questions contact help",
                        destination: .settingsHelpSupport
                    ),
                    SettingsEntry(
                        id: "terms_policies",
                        icon: .fileText,
                        title: TelefamL10n.string("telefam_settings_terms_policies"),
                        subtitle: TelefamL10n.string("telefam_settings_terms_policies_sub"),
                        keywords: "terms service privacy policy community guidelines agree",
                        destination: .settingsTermsPolicies
                    ),
                    SettingsEntry(
                        id: "about",
                        icon: .info,
                        title: TelefamL10n.string("telefam_settings_about"),
                        subtitle: TelefamL10n.string("telefam_settings_about_sub"),
                        keywords: "version copyright open source licenses",
                        destination: .settingsAbout
                    )
                ]
            )
        ]
    }

    private var filteredSections: [SettingsSectionGroup] {
        let needle = viewModel.settingsSearchQuery.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        if needle.isEmpty { return allSections }
        return allSections.compactMap { section in
            let sectionMatches = section.title.lowercased().contains(needle)
            let matchedRows = section.rows.filter { row in
                sectionMatches ||
                row.title.lowercased().contains(needle) ||
                row.subtitle.lowercased().contains(needle) ||
                row.keywords.lowercased().contains(needle)
            }
            return matchedRows.isEmpty ? nil : SettingsSectionGroup(id: section.id, title: section.title, rows: matchedRows)
        }
    }

    var body: some View {
        let pageBg = isDark ? Color(hex: 0x0E0E11) : Color(hex: 0xF5F5F7)
        let cardBg = isDark ? Color(hex: 0x17181E) : Color.white
        let border = isDark ? Color(hex: 0x262832) : Color(hex: 0xECEEF2)
        let divider = isDark ? Color(hex: 0x262832) : Color(hex: 0xF0F1F5)

        VStack(spacing: 0) {
            TelefamCrimsonSettingsTopBar(
                title: TelefamL10n.string("telefam_settings_title"),
                palette: palette,
                onBack: onBack
            )

            ScrollView(showsIndicators: false) {
                VStack(alignment: .leading, spacing: 14) {
                    TelefamSettingsSearchBar(
                        query: $viewModel.settingsSearchQuery,
                        placeholder: TelefamL10n.string("telefam_settings_search_hint"),
                        isDark: isDark,
                        palette: palette
                    )

                    if filteredSections.isEmpty {
                        Text(TelefamL10n.string("telefam_settings_no_results"))
                            .font(.system(size: 14.5, weight: .medium, design: .rounded))
                            .foregroundStyle(palette.homeMutedText)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 36)
                    } else {
                        ForEach(filteredSections) { section in
                            VStack(alignment: .leading, spacing: 8) {
                                Text(section.title)
                                    .font(.system(size: 14.5, weight: .semibold, design: .rounded))
                                    .foregroundStyle(palette.homeMutedText)
                                    .padding(.horizontal, 4)

                                VStack(spacing: 0) {
                                    ForEach(Array(section.rows.enumerated()), id: \.element.id) { idx, row in
                                        Button {
                                            onOpenOverlay(row.destination)
                                        } label: {
                                            HStack(spacing: 14) {
                                                Circle()
                                                    .fill(Color(hex: 0xE00717))
                                                    .frame(width: 40, height: 40)
                                                    .overlay(
                                                        TelefamLucideIconView(kind: row.icon, color: .white)
                                                            .frame(width: 20, height: 20)
                                                    )

                                                VStack(alignment: .leading, spacing: 2) {
                                                    Text(row.title)
                                                        .font(.system(size: 15.5, weight: .semibold, design: .rounded))
                                                        .foregroundStyle(palette.textPrimary)
                                                        .lineLimit(1)
                                                    Text(row.subtitle)
                                                        .font(.system(size: 12.5, weight: .regular, design: .rounded))
                                                        .foregroundStyle(palette.homeMutedText)
                                                        .lineLimit(2)
                                                }

                                                Spacer(minLength: 8)

                                                TelefamLucideIconView(kind: .chevronRight, color: Color(hex: 0xE00717))
                                                    .frame(width: 17, height: 17)
                                            }
                                            .padding(.horizontal, 14)
                                            .padding(.vertical, 12)
                                            .frame(minHeight: 62)
                                            .contentShape(Rectangle())
                                        }
                                        .buttonStyle(.plain)

                                        if idx < section.rows.count - 1 {
                                            Rectangle()
                                                .fill(divider)
                                                .frame(height: 1)
                                                .padding(.leading, 68)
                                        }
                                    }
                                }
                                .background(RoundedRectangle(cornerRadius: 16, style: .continuous).fill(cardBg))
                                .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).stroke(border, lineWidth: 1))
                            }
                        }
                    }
                }
                .padding(.horizontal, 14)
                .padding(.top, 14)
                .padding(.bottom, 28)
                .frame(maxWidth: 720)
                .frame(maxWidth: .infinity)
            }
        }
        .background(pageBg.ignoresSafeArea())
    }
}

// MARK: - 2. Add & Switch Account

struct TelefamAddAccountView: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let isDark: Bool
    let palette: TelefamPalette
    let onBack: () -> Void

    @State private var pendingRemoveTarget: TelefamSavedAccountSummaryDto?

    var body: some View {
        let pageBg = isDark ? Color(hex: 0x0E0E11) : Color(hex: 0xF5F5F7)
        let cardBg = isDark ? Color(hex: 0x17181E) : Color.white
        let border = isDark ? Color(hex: 0x282B36) : Color(hex: 0xE7E8EC)
        let activeUserId = viewModel.session?.userId ?? ""

        VStack(spacing: 0) {
            TelefamCrimsonSettingsTopBar(
                title: TelefamL10n.string("telefam_settings_add_account"),
                palette: palette,
                onBack: onBack
            )

            ScrollView(showsIndicators: false) {
                VStack(alignment: .leading, spacing: 12) {
                    HStack(spacing: 12) {
                        Circle()
                            .fill(Color(hex: 0xE00717))
                            .frame(width: 36, height: 36)
                            .overlay(
                                TelefamLucideIconView(kind: .shieldCheck, color: .white)
                                    .frame(width: 18, height: 18)
                            )
                        Text(TelefamL10n.string("telefam_accounts_isolation_note"))
                            .font(.system(size: 12.5, weight: .regular, design: .rounded))
                            .foregroundStyle(palette.textSecondary)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                    .padding(14)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .fill(isDark ? Color(hex: 0x231317) : Color(hex: 0xFDF0F2))
                    )
                    .overlay(
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .stroke(isDark ? Color(hex: 0x472329) : Color(hex: 0xF6D9DD), lineWidth: 1)
                    )

                    Text(TelefamL10n.string("telefam_accounts_saved_title"))
                        .font(.system(size: 14, weight: .semibold, design: .rounded))
                        .foregroundStyle(palette.homeMutedText)
                        .padding(.horizontal, 4)

                    ForEach(viewModel.savedAccounts) { account in
                        let isActive = account.userId == activeUserId
                        let avData: Data? = {
                            if isActive, let own = viewModel.avatarData { return own }
                            return account.avatarMediaId.flatMap { viewModel.contactMediaDataById[$0] }
                        }()

                        HStack(spacing: 12) {
                            TelefamContactAvatarView(
                                avatarData: avData,
                                displayName: account.displayName,
                                palette: palette,
                                size: 48
                            )

                            VStack(alignment: .leading, spacing: 2) {
                                HStack(spacing: 6) {
                                    Text(account.displayName)
                                        .font(.system(size: 15, weight: .bold, design: .rounded))
                                        .foregroundStyle(palette.textPrimary)
                                        .lineLimit(1)
                                    if isActive {
                                        Text(TelefamL10n.string("telefam_accounts_active_badge"))
                                            .font(.system(size: 10.5, weight: .semibold, design: .rounded))
                                            .foregroundStyle(isDark ? Color(hex: 0x4ADE80) : Color(hex: 0x0E8A47))
                                            .padding(.horizontal, 8)
                                            .padding(.vertical, 3)
                                            .background(Capsule().fill(isDark ? Color(hex: 0x172C24) : Color(hex: 0xEAF7F0)))
                                    }
                                }
                                Text("@\(account.username) • \(account.displayIdentifier)")
                                    .font(.system(size: 12, weight: .regular, design: .rounded))
                                    .foregroundStyle(palette.homeMutedText)
                                    .lineLimit(1)
                            }

                            Spacer(minLength: 6)

                            if !isActive {
                                Button {
                                    viewModel.requestSwitchAccount(account)
                                } label: {
                                    HStack(spacing: 5) {
                                        TelefamLucideIconView(kind: .arrowRightLeft, color: .white)
                                            .frame(width: 13, height: 13)
                                        Text(TelefamL10n.string("telefam_accounts_switch"))
                                            .font(.system(size: 12.5, weight: .semibold, design: .rounded))
                                            .foregroundStyle(.white)
                                    }
                                    .padding(.horizontal, 12)
                                    .frame(minHeight: 36)
                                    .background(Capsule().fill(Color(hex: 0xE00717)))
                                }
                                .buttonStyle(.plain)
                            }

                            Button {
                                pendingRemoveTarget = account
                            } label: {
                                TelefamLucideIconView(kind: .userMinus, color: palette.homeMutedText)
                                    .frame(width: 18, height: 18)
                                    .frame(width: 44, height: 44)
                                    .contentShape(Rectangle())
                            }
                            .buttonStyle(.plain)
                            .accessibilityLabel(TelefamL10n.string("telefam_remove"))
                        }
                        .padding(.horizontal, 14)
                        .padding(.vertical, 12)
                        .background(RoundedRectangle(cornerRadius: 16, style: .continuous).fill(cardBg))
                        .overlay(
                            RoundedRectangle(cornerRadius: 16, style: .continuous)
                                .stroke(isActive ? Color(hex: 0xE00717) : border, lineWidth: isActive ? 1.5 : 1)
                        )
                    }

                    Button {
                        viewModel.requestAddAnotherAccount()
                    } label: {
                        HStack(spacing: 8) {
                            TelefamLucideIconView(kind: .plus, color: .white)
                                .frame(width: 18, height: 18)
                            Text(TelefamL10n.string("telefam_accounts_add_button"))
                                .font(.system(size: 15, weight: .semibold, design: .rounded))
                                .foregroundStyle(.white)
                        }
                        .frame(maxWidth: .infinity)
                        .frame(minHeight: 50)
                        .background(Capsule().fill(Color(hex: 0xE00717)))
                    }
                    .buttonStyle(.plain)
                    .padding(.top, 4)
                }
                .padding(14)
                .frame(maxWidth: 720)
                .frame(maxWidth: .infinity)
            }
        }
        .background(pageBg.ignoresSafeArea())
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
        .alert(
            TelefamL10n.string("telefam_accounts_remove_title"),
            isPresented: Binding(
                get: { pendingRemoveTarget != nil },
                set: { if !$0 { pendingRemoveTarget = nil } }
            )
        ) {
            Button(TelefamL10n.string("telefam_cancel"), role: .cancel) {
                pendingRemoveTarget = nil
            }
            Button(TelefamL10n.string("telefam_remove"), role: .destructive) {
                if let target = pendingRemoveTarget {
                    pendingRemoveTarget = nil
                    viewModel.removeSavedAccount(userId: target.userId)
                }
            }
        } message: {
            Text(
                String(
                    format: TelefamL10n.string("telefam_accounts_remove_body"),
                    pendingRemoveTarget?.displayName ?? ""
                )
            )
        }
    }
}

// MARK: - 3. Delete Account & Data Export

struct TelefamDeleteAccountView: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let isDark: Bool
    let palette: TelefamPalette
    let onBack: () -> Void

    @State private var otpInput: String = ""
    @State private var usePhoneOtpFallback: Bool = false
    @State private var showFinalConfirmDialog: Bool = false
    @State private var showFileExporter: Bool = false

    private var authMethod: String { viewModel.session?.authMethod ?? "" }
    private var displayIdentifier: String { viewModel.session?.displayIdentifier ?? "" }

    private var exportJsonString: String? {
        guard let dto = viewModel.accountDataExport else { return nil }
        let encoder = JSONEncoder()
        encoder.outputFormatting = [.prettyPrinted, .sortedKeys]
        guard let data = try? encoder.encode(dto) else { return nil }
        return String(data: data, encoding: .utf8)
    }

    var body: some View {
        let pageBg = isDark ? Color(hex: 0x0E0E11) : Color(hex: 0xF5F5F7)
        let cardBg = isDark ? Color(hex: 0x17181E) : Color.white
        let border = isDark ? Color(hex: 0x282B36) : Color(hex: 0xE7E8EC)
        let isAppleFlow = (authMethod == "APPLE") && !usePhoneOtpFallback

        VStack(spacing: 0) {
            TelefamCrimsonSettingsTopBar(
                title: TelefamL10n.string("telefam_settings_delete_account"),
                palette: palette,
                onBack: onBack
            )

            ScrollView(showsIndicators: false) {
                VStack(spacing: 12) {
                    // 30-day recovery notice
                    HStack(alignment: .top, spacing: 12) {
                        Circle()
                            .fill(Color(hex: 0xE00717))
                            .frame(width: 38, height: 38)
                            .overlay(
                                TelefamLucideIconView(kind: .clock, color: .white)
                                    .frame(width: 19, height: 19)
                            )
                        VStack(alignment: .leading, spacing: 4) {
                            Text(TelefamL10n.string("telefam_delete_notice_title"))
                                .font(.system(size: 15, weight: .bold, design: .rounded))
                                .foregroundStyle(palette.textPrimary)
                            Text(TelefamL10n.string("telefam_delete_notice_body"))
                                .font(.system(size: 13, weight: .regular, design: .rounded))
                                .foregroundStyle(palette.textSecondary)
                                .fixedSize(horizontal: false, vertical: true)
                        }
                    }
                    .padding(14)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(
                        RoundedRectangle(cornerRadius: 16, style: .continuous)
                            .fill(isDark ? Color(hex: 0x261216) : Color(hex: 0xFDF0F2))
                    )
                    .overlay(
                        RoundedRectangle(cornerRadius: 16, style: .continuous)
                            .stroke(isDark ? Color(hex: 0x4F222A) : Color(hex: 0xF6D5DA), lineWidth: 1)
                    )

                    // Download my data card
                    VStack(alignment: .leading, spacing: 12) {
                        HStack(spacing: 12) {
                            Circle()
                                .fill(Color(hex: 0xE00717))
                                .frame(width: 36, height: 36)
                                .overlay(
                                    TelefamLucideIconView(kind: .download, color: .white)
                                        .frame(width: 18, height: 18)
                                )
                            VStack(alignment: .leading, spacing: 2) {
                                Text(TelefamL10n.string("telefam_delete_export_title"))
                                    .font(.system(size: 15, weight: .bold, design: .rounded))
                                    .foregroundStyle(palette.textPrimary)
                                Text(TelefamL10n.string("telefam_delete_export_sub"))
                                    .font(.system(size: 12.5, weight: .regular, design: .rounded))
                                    .foregroundStyle(palette.homeMutedText)
                                    .fixedSize(horizontal: false, vertical: true)
                            }
                        }

                        Button {
                            viewModel.exportAccountData()
                        } label: {
                            HStack(spacing: 8) {
                                if viewModel.isExportingData {
                                    ProgressView().tint(Color(hex: 0xE00717))
                                }
                                Text(TelefamL10n.string("telefam_delete_export_btn"))
                                    .font(.system(size: 14, weight: .semibold, design: .rounded))
                                    .foregroundStyle(Color(hex: 0xE00717))
                            }
                            .frame(maxWidth: .infinity)
                            .frame(minHeight: 46)
                            .background(
                                Capsule().stroke(Color(hex: 0xE00717), lineWidth: 1)
                            )
                        }
                        .buttonStyle(.plain)
                        .disabled(viewModel.isExportingData)

                        if let exportDto = viewModel.accountDataExport, let jsonStr = exportJsonString {
                            VStack(alignment: .leading, spacing: 8) {
                                Text("\(TelefamL10n.string("telefam_delete_export_ready")) • @\(exportDto.profile.username)")
                                    .font(.system(size: 13.5, weight: .bold, design: .rounded))
                                    .foregroundStyle(isDark ? Color(hex: 0x4ADE80) : Color(hex: 0x0E8A47))
                                Text("\(exportDto.profile.followersCount) followers • \(exportDto.profile.followingCount) following • \(exportDto.conversationsCount) conversations")
                                    .font(.system(size: 12, weight: .regular, design: .rounded))
                                    .foregroundStyle(palette.textSecondary)

                                HStack(spacing: 10) {
                                    Button {
                                        showFileExporter = true
                                    } label: {
                                        Text(TelefamL10n.string("telefam_delete_save_json"))
                                            .font(.system(size: 13.5, weight: .semibold, design: .rounded))
                                            .foregroundStyle(.white)
                                            .frame(maxWidth: .infinity)
                                            .frame(minHeight: 42)
                                            .background(Capsule().fill(Color(hex: 0x0E8A47)))
                                    }
                                    .buttonStyle(.plain)

                                    ShareLink(
                                        item: jsonStr,
                                        subject: Text("Telefam Data Export")
                                    ) {
                                        Text(TelefamL10n.string("telefam_delete_share_json"))
                                            .font(.system(size: 13.5, weight: .semibold, design: .rounded))
                                            .foregroundStyle(palette.textPrimary)
                                            .frame(maxWidth: .infinity)
                                            .frame(minHeight: 42)
                                            .background(Capsule().stroke(border, lineWidth: 1))
                                    }
                                }
                            }
                            .padding(12)
                            .background(
                                RoundedRectangle(cornerRadius: 12, style: .continuous)
                                    .fill(isDark ? Color(hex: 0x172C24) : Color(hex: 0xEAF7F0))
                            )
                        }
                    }
                    .padding(16)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(RoundedRectangle(cornerRadius: 16, style: .continuous).fill(cardBg))
                    .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).stroke(border, lineWidth: 1))

                    // Ownership verification card
                    VStack(alignment: .leading, spacing: 12) {
                        HStack(spacing: 12) {
                            Circle()
                                .fill(Color(hex: 0xE00717))
                                .frame(width: 36, height: 36)
                                .overlay(
                                    TelefamLucideIconView(kind: .keyRound, color: .white)
                                        .frame(width: 18, height: 18)
                                )
                            VStack(alignment: .leading, spacing: 2) {
                                Text(TelefamL10n.string("telefam_delete_verify_title"))
                                    .font(.system(size: 15, weight: .bold, design: .rounded))
                                    .foregroundStyle(palette.textPrimary)
                                if !displayIdentifier.isEmpty {
                                    Text(displayIdentifier)
                                        .font(.system(size: 12.5, weight: .regular, design: .rounded))
                                        .foregroundStyle(palette.homeMutedText)
                                }
                            }
                        }

                        if authMethod == "APPLE" && viewModel.profile?.phoneVerified == true {
                            HStack(spacing: 8) {
                                TelefamChipPill(
                                    label: "Apple ID",
                                    selected: !usePhoneOtpFallback,
                                    isDark: isDark,
                                    palette: palette
                                ) {
                                    usePhoneOtpFallback = false
                                }
                                TelefamChipPill(
                                    label: "Phone OTP",
                                    selected: usePhoneOtpFallback,
                                    isDark: isDark,
                                    palette: palette
                                ) {
                                    usePhoneOtpFallback = true
                                }
                            }
                        }

                        if isAppleFlow {
                            Text(TelefamL10n.string("telefam_delete_verify_apple_sub"))
                                .font(.system(size: 13, weight: .regular, design: .rounded))
                                .foregroundStyle(palette.textSecondary)

                            Button {
                                showFinalConfirmDialog = true
                            } label: {
                                HStack(spacing: 8) {
                                    if viewModel.isDeleteAccountLoading {
                                        ProgressView().tint(.white)
                                    }
                                    Text(TelefamL10n.string("telefam_delete_verify_apple_btn"))
                                        .font(.system(size: 14.5, weight: .semibold, design: .rounded))
                                        .foregroundStyle(.white)
                                }
                                .frame(maxWidth: .infinity)
                                .frame(minHeight: 50)
                                .background(Capsule().fill(Color(hex: 0xE00717)))
                            }
                            .buttonStyle(.plain)
                            .disabled(viewModel.isDeleteAccountLoading)
                        } else {
                            Text(TelefamL10n.string("telefam_delete_verify_otp_sub"))
                                .font(.system(size: 13, weight: .regular, design: .rounded))
                                .foregroundStyle(palette.textSecondary)

                            Button {
                                viewModel.sendDeleteAccountOtp()
                            } label: {
                                let label = viewModel.deleteOtpMaskedPhone.isEmpty
                                    ? TelefamL10n.string("telefam_delete_send_otp_btn")
                                    : "\(TelefamL10n.string("telefam_delete_send_otp_btn")) (\(viewModel.deleteOtpMaskedPhone))"
                                Text(label)
                                    .font(.system(size: 14, weight: .semibold, design: .rounded))
                                    .foregroundStyle(palette.textPrimary)
                                    .frame(maxWidth: .infinity)
                                    .frame(minHeight: 46)
                                    .background(Capsule().stroke(border, lineWidth: 1))
                            }
                            .buttonStyle(.plain)
                            .disabled(viewModel.isDeleteAccountLoading)

                            if !viewModel.deleteOtpChallengeId.isEmpty {
                                TextField(
                                    TelefamL10n.string("telefam_otp_code_label"),
                                    text: Binding(
                                        get: { otpInput },
                                        set: { otpInput = String($0.filter(\.isNumber).prefix(6)) }
                                    )
                                )
                                .keyboardType(.numberPad)
                                .textContentType(.oneTimeCode)
                                .padding(.horizontal, 14)
                                .frame(minHeight: 48)
                                .background(RoundedRectangle(cornerRadius: 14, style: .continuous).fill(palette.inputSurface))
                                .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).stroke(Color(hex: 0xE00717), lineWidth: 1))

                                Button {
                                    showFinalConfirmDialog = true
                                } label: {
                                    HStack(spacing: 8) {
                                        if viewModel.isDeleteAccountLoading {
                                            ProgressView().tint(.white)
                                        }
                                        Text(TelefamL10n.string("telefam_delete_confirm_btn"))
                                            .font(.system(size: 14.5, weight: .semibold, design: .rounded))
                                            .foregroundStyle(.white)
                                    }
                                    .frame(maxWidth: .infinity)
                                    .frame(minHeight: 50)
                                    .background(
                                        Capsule().fill(Color(hex: 0xE00717).opacity(otpInput.count == 6 ? 1.0 : 0.45))
                                    )
                                }
                                .buttonStyle(.plain)
                                .disabled(viewModel.isDeleteAccountLoading || otpInput.count != 6)
                            }
                        }

                        if let err = viewModel.deleteAccountError, !err.isEmpty {
                            Text(err)
                                .font(.system(size: 12.5, weight: .medium, design: .rounded))
                                .foregroundStyle(palette.errorText)
                                .padding(10)
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .background(RoundedRectangle(cornerRadius: 10, style: .continuous).fill(palette.errorSurface))
                        }
                    }
                    .padding(16)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(RoundedRectangle(cornerRadius: 16, style: .continuous).fill(cardBg))
                    .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).stroke(border, lineWidth: 1))
                }
                .padding(14)
                .frame(maxWidth: 720)
                .frame(maxWidth: .infinity)
            }
        }
        .background(pageBg.ignoresSafeArea())
        .onAppear {
            usePhoneOtpFallback = (authMethod != "APPLE")
        }
        .alert(TelefamL10n.string("telefam_settings_delete_account"), isPresented: $showFinalConfirmDialog) {
            Button(TelefamL10n.string("telefam_cancel"), role: .cancel) {}
            Button(TelefamL10n.string("telefam_delete_confirm_btn"), role: .destructive) {
                if isAppleFlow {
                    viewModel.confirmDeleteAccountWithApple()
                } else {
                    viewModel.confirmDeleteAccountWithOtp(otpInput)
                }
            }
        } message: {
            Text(TelefamL10n.string("telefam_delete_notice_body"))
        }
        .fileExporter(
            isPresented: $showFileExporter,
            document: TelefamJsonExportDocument(text: exportJsonString ?? "{}"),
            contentType: .json,
            defaultFilename: "telefam_\(viewModel.profile?.username ?? "account")_data.json"
        ) { _ in }
    }
}

// MARK: - 4. Account Privacy, Interaction Privacy & Phone Verification Gate

struct TelefamAccountPrivacyView: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let isDark: Bool
    let palette: TelefamPalette
    let onOpenBlockedAccounts: () -> Void
    let onBack: () -> Void

    var body: some View {
        let pageBg = isDark ? Color(hex: 0x0E0E11) : Color(hex: 0xF5F5F7)
        let cardBg = isDark ? Color(hex: 0x17181E) : Color.white
        let border = isDark ? Color(hex: 0x282B36) : Color(hex: 0xE7E8EC)
        let s = viewModel.privacySettings

        VStack(spacing: 0) {
            TelefamCrimsonSettingsTopBar(
                title: TelefamL10n.string("telefam_settings_account_privacy"),
                palette: palette,
                onBack: onBack
            )

            ScrollView(showsIndicators: false) {
                VStack(spacing: 10) {
                    TelefamSettingsToggleCard(
                        title: TelefamL10n.string("telefam_privacy_private_account_title"),
                        subtitle: TelefamL10n.string("telefam_privacy_private_account_desc"),
                        isOn: s.privateAccount,
                        icon: .lock,
                        iconColor: Color(hex: 0xE00717),
                        isDark: isDark,
                        palette: palette
                    ) { checked in
                        var copy = s
                        copy.privateAccount = checked
                        viewModel.updatePrivacySettings(copy)
                    }

                    TelefamSettingsToggleCard(
                        title: TelefamL10n.string("telefam_privacy_activity_status_title"),
                        subtitle: TelefamL10n.string("telefam_privacy_activity_status_desc"),
                        isOn: s.activityStatus,
                        icon: .eye,
                        iconColor: Color(hex: 0x10A844),
                        isDark: isDark,
                        palette: palette
                    ) { checked in
                        var copy = s
                        copy.activityStatus = checked
                        viewModel.updatePrivacySettings(copy)
                    }

                    Button(action: onOpenBlockedAccounts) {
                        HStack(spacing: 12) {
                            TelefamLucideIconView(kind: .ban, color: Color(hex: 0xE00717))
                                .frame(width: 22, height: 22)
                                .frame(width: 34, height: 34)
                            VStack(alignment: .leading, spacing: 2) {
                                Text(TelefamL10n.string("telefam_settings_blocked_accounts"))
                                    .font(.system(size: 14.5, weight: .bold, design: .rounded))
                                    .foregroundStyle(palette.textPrimary)
                                Text(TelefamL10n.string("telefam_settings_blocked_accounts_sub"))
                                    .font(.system(size: 12, weight: .regular, design: .rounded))
                                    .foregroundStyle(palette.homeMutedText)
                            }
                            Spacer()
                            TelefamLucideIconView(kind: .chevronRight, color: Color(hex: 0xE00717))
                                .frame(width: 17, height: 17)
                        }
                        .padding(.horizontal, 14)
                        .padding(.vertical, 14)
                        .background(RoundedRectangle(cornerRadius: 14, style: .continuous).fill(cardBg))
                        .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).stroke(border, lineWidth: 1))
                    }
                    .buttonStyle(.plain)

                    if viewModel.profile?.phoneVerified != true {
                        Text(TelefamL10n.string("telefam_phone_verify_contacts_body"))
                            .font(.system(size: 12, weight: .regular, design: .rounded))
                            .foregroundStyle(palette.textSecondary)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .padding(12)
                            .background(
                                RoundedRectangle(cornerRadius: 12, style: .continuous)
                                    .fill(isDark ? Color(hex: 0x23161B) : Color(hex: 0xFDF0F2))
                            )
                    }

                    TelefamAudienceSelectCard(
                        title: TelefamL10n.string("telefam_privacy_call_title"),
                        subtitle: TelefamL10n.string("telefam_privacy_call_desc"),
                        value: s.allowCalls,
                        icon: .phone,
                        iconColor: Color(hex: 0x10A844),
                        isDark: isDark,
                        palette: palette
                    ) { next in
                        var copy = s
                        copy.allowCalls = next
                        viewModel.updatePrivacySettings(copy)
                    }

                    TelefamAudienceSelectCard(
                        title: TelefamL10n.string("telefam_privacy_online_title"),
                        subtitle: TelefamL10n.string("telefam_privacy_online_desc"),
                        value: s.onlineIndicators,
                        icon: .users,
                        iconColor: Color(hex: 0x10C800),
                        isDark: isDark,
                        palette: palette
                    ) { next in
                        var copy = s
                        copy.onlineIndicators = next
                        viewModel.updatePrivacySettings(copy)
                    }

                    TelefamAudienceSelectCard(
                        title: TelefamL10n.string("telefam_privacy_screenshot_title"),
                        subtitle: TelefamL10n.string("telefam_privacy_screenshot_desc"),
                        value: s.whoCanScreenshot,
                        icon: .camera,
                        iconColor: Color(hex: 0xE00717),
                        isDark: isDark,
                        palette: palette
                    ) { next in
                        var copy = s
                        copy.whoCanScreenshot = next
                        viewModel.updatePrivacySettings(copy)
                    }

                    TelefamSettingsToggleCard(
                        title: TelefamL10n.string("telefam_privacy_read_receipt_title"),
                        subtitle: TelefamL10n.string("telefam_privacy_read_receipt_desc"),
                        isOn: s.readReceipt,
                        icon: .checkCheck,
                        iconColor: Color(hex: 0x0A7AFF),
                        isDark: isDark,
                        palette: palette
                    ) { checked in
                        var copy = s
                        copy.readReceipt = checked
                        viewModel.updatePrivacySettings(copy)
                    }

                    TelefamSettingsToggleCard(
                        title: TelefamL10n.string("telefam_privacy_message_request_title"),
                        subtitle: TelefamL10n.string("telefam_privacy_message_request_desc"),
                        isOn: s.messageRequest,
                        icon: .mail,
                        iconColor: Color(hex: 0xFF7A00),
                        isDark: isDark,
                        palette: palette
                    ) { checked in
                        var copy = s
                        copy.messageRequest = checked
                        viewModel.updatePrivacySettings(copy)
                    }
                }
                .padding(14)
                .frame(maxWidth: 720)
                .frame(maxWidth: .infinity)
            }
        }
        .background(pageBg.ignoresSafeArea())
    }
}

struct TelefamInteractionPrivacyView: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let isDark: Bool
    let palette: TelefamPalette
    let onBack: () -> Void

    var body: some View {
        let pageBg = isDark ? Color(hex: 0x0E0E11) : Color(hex: 0xF5F5F7)
        let s = viewModel.privacySettings

        VStack(spacing: 0) {
            TelefamCrimsonSettingsTopBar(
                title: TelefamL10n.string("telefam_settings_interaction_privacy"),
                palette: palette,
                onBack: onBack
            )

            ScrollView(showsIndicators: false) {
                VStack(spacing: 10) {
                    if viewModel.profile?.phoneVerified != true {
                        Text(TelefamL10n.string("telefam_phone_verify_contacts_body"))
                            .font(.system(size: 12, weight: .regular, design: .rounded))
                            .foregroundStyle(palette.textSecondary)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .padding(12)
                            .background(
                                RoundedRectangle(cornerRadius: 12, style: .continuous)
                                    .fill(isDark ? Color(hex: 0x23161B) : Color(hex: 0xFDF0F2))
                            )
                    }

                    TelefamAudienceSelectCard(
                        title: TelefamL10n.string("telefam_privacy_see_videos_title"),
                        subtitle: TelefamL10n.string("telefam_privacy_see_videos_desc"),
                        value: s.whoCanSeeVideos,
                        icon: .eye,
                        iconColor: Color(hex: 0xE00717),
                        isDark: isDark,
                        palette: palette
                    ) { next in
                        var copy = s
                        copy.whoCanSeeVideos = next
                        viewModel.updatePrivacySettings(copy)
                    }

                    TelefamAudienceSelectCard(
                        title: TelefamL10n.string("telefam_privacy_see_likes_title"),
                        subtitle: TelefamL10n.string("telefam_privacy_see_likes_desc"),
                        value: s.whoCanSeeLikes,
                        icon: .heart,
                        iconColor: Color(hex: 0xE00717),
                        isDark: isDark,
                        palette: palette
                    ) { next in
                        var copy = s
                        copy.whoCanSeeLikes = next
                        viewModel.updatePrivacySettings(copy)
                    }

                    TelefamAudienceSelectCard(
                        title: TelefamL10n.string("telefam_privacy_comment_title"),
                        subtitle: TelefamL10n.string("telefam_privacy_comment_desc"),
                        value: s.whoCanComment,
                        icon: .messageCircle,
                        iconColor: Color(hex: 0x0A7AFF),
                        isDark: isDark,
                        palette: palette
                    ) { next in
                        var copy = s
                        copy.whoCanComment = next
                        viewModel.updatePrivacySettings(copy)
                    }

                    TelefamAudienceSelectCard(
                        title: TelefamL10n.string("telefam_privacy_see_following_title"),
                        subtitle: TelefamL10n.string("telefam_privacy_see_following_desc"),
                        value: s.whoCanSeeFollowing,
                        icon: .users,
                        iconColor: Color(hex: 0x10A844),
                        isDark: isDark,
                        palette: palette
                    ) { next in
                        var copy = s
                        copy.whoCanSeeFollowing = next
                        viewModel.updatePrivacySettings(copy)
                    }

                    TelefamAudienceSelectCard(
                        title: TelefamL10n.string("telefam_privacy_mention_title"),
                        subtitle: TelefamL10n.string("telefam_privacy_mention_desc"),
                        value: s.whoCanMention,
                        icon: .userCheck,
                        iconColor: Color(hex: 0x8B00E8),
                        isDark: isDark,
                        palette: palette
                    ) { next in
                        var copy = s
                        copy.whoCanMention = next
                        viewModel.updatePrivacySettings(copy)
                    }
                }
                .padding(14)
                .frame(maxWidth: 720)
                .frame(maxWidth: .infinity)
            }
        }
        .background(pageBg.ignoresSafeArea())
    }
}

struct TelefamPhoneVerificationGateSheet: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let palette: TelefamPalette
    let isDark: Bool

    @State private var selectedCountry: TelefamCountry = TelefamCountries.all.first ?? TelefamCountry(iso2: "US", dialCode: "+1", name: "United States", flagEmoji: "🇺🇸")
    @State private var showCountryPicker: Bool = false
    @State private var phoneDigits: String = ""
    @State private var otpCode: String = ""

    var body: some View {
        NavigationStack {
            VStack(alignment: .leading, spacing: 14) {
                Text(TelefamL10n.string("telefam_phone_verify_contacts_body"))
                    .font(.system(size: 14, weight: .regular, design: .rounded))
                    .foregroundStyle(palette.textSecondary)

                HStack(spacing: 8) {
                    Button {
                        showCountryPicker = true
                    } label: {
                        HStack(spacing: 4) {
                            Text(selectedCountry.flagEmoji)
                                .font(.system(size: 18))
                            Text(selectedCountry.dialCode)
                                .font(.system(size: 15, weight: .semibold, design: .rounded))
                                .foregroundStyle(palette.textPrimary)
                        }
                        .padding(.horizontal, 12)
                        .frame(minHeight: 48)
                        .background(RoundedRectangle(cornerRadius: 12, style: .continuous).fill(palette.inputSurface))
                        .overlay(RoundedRectangle(cornerRadius: 12, style: .continuous).stroke(palette.dividerColor, lineWidth: 1))
                    }
                    .buttonStyle(.plain)

                    TextField(
                        TelefamL10n.string("telefam_phone_verify_hint"),
                        text: Binding(
                            get: { phoneDigits },
                            set: { phoneDigits = String($0.filter(\.isNumber).prefix(15)) }
                        )
                    )
                    .keyboardType(.phonePad)
                    .textContentType(.telephoneNumber)
                    .padding(.horizontal, 12)
                    .frame(minHeight: 48)
                    .background(RoundedRectangle(cornerRadius: 12, style: .continuous).fill(palette.inputSurface))
                    .overlay(RoundedRectangle(cornerRadius: 12, style: .continuous).stroke(palette.dividerColor, lineWidth: 1))
                }

                if !viewModel.phoneVerifyChallengeId.isEmpty {
                    TextField(
                        TelefamL10n.string("telefam_otp_code_label"),
                        text: Binding(
                            get: { otpCode },
                            set: { otpCode = String($0.filter(\.isNumber).prefix(6)) }
                        )
                    )
                    .keyboardType(.numberPad)
                    .textContentType(.oneTimeCode)
                    .padding(.horizontal, 12)
                    .frame(minHeight: 48)
                    .background(RoundedRectangle(cornerRadius: 12, style: .continuous).fill(palette.inputSurface))
                    .overlay(RoundedRectangle(cornerRadius: 12, style: .continuous).stroke(Color(hex: 0xE00717), lineWidth: 1))
                }

                if let err = viewModel.phoneVerifyError, !err.isEmpty {
                    Text(err)
                        .font(.system(size: 13, weight: .medium, design: .rounded))
                        .foregroundStyle(palette.errorText)
                }

                if viewModel.phoneVerifyChallengeId.isEmpty {
                    Button {
                        viewModel.sendPhoneVerifyOtp(rawDigits: phoneDigits, country: selectedCountry)
                    } label: {
                        HStack(spacing: 8) {
                            if viewModel.isPhoneVerifyLoading { ProgressView().tint(.white) }
                            Text(TelefamL10n.string("telefam_phone_verify_send"))
                                .font(.system(size: 15, weight: .semibold, design: .rounded))
                                .foregroundStyle(.white)
                        }
                        .frame(maxWidth: .infinity)
                        .frame(minHeight: 48)
                        .background(Capsule().fill(Color(hex: 0xE00717).opacity(phoneDigits.count >= 7 ? 1.0 : 0.45)))
                    }
                    .buttonStyle(.plain)
                    .disabled(viewModel.isPhoneVerifyLoading || phoneDigits.count < 7)
                } else {
                    Button {
                        viewModel.confirmPhoneVerifyOtp(code: otpCode)
                    } label: {
                        HStack(spacing: 8) {
                            if viewModel.isPhoneVerifyLoading { ProgressView().tint(.white) }
                            Text(TelefamL10n.string("telefam_phone_verify_confirm"))
                                .font(.system(size: 15, weight: .semibold, design: .rounded))
                                .foregroundStyle(.white)
                        }
                        .frame(maxWidth: .infinity)
                        .frame(minHeight: 48)
                        .background(Capsule().fill(Color(hex: 0xE00717).opacity(otpCode.count == 6 ? 1.0 : 0.45)))
                    }
                    .buttonStyle(.plain)
                    .disabled(viewModel.isPhoneVerifyLoading || otpCode.count != 6)
                }

                Spacer()
            }
            .padding(18)
            .background(palette.homeBodySurface.ignoresSafeArea())
            .navigationTitle(TelefamL10n.string("telefam_phone_verify_contacts_title"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(TelefamL10n.string("telefam_cancel")) {
                        viewModel.dismissPhoneVerifyGate()
                    }
                }
            }
            .onAppear {
                if let suggested = viewModel.suggestedCountry {
                    selectedCountry = suggested
                }
            }
            .sheet(isPresented: $showCountryPicker) {
                TelefamCountryPickerSheet(
                    selectedCountry: selectedCountry,
                    suggestedCountry: viewModel.suggestedCountry,
                    palette: palette,
                    onSelect: { selectedCountry = $0 }
                )
            }
        }
    }
}

// MARK: - 5. Share Profile QR

struct TelefamShareProfileView: View {
    let profile: TelefamUserProfileDto?
    let avatarData: Data?
    let isDark: Bool
    let palette: TelefamPalette
    let onMessageToast: (String) -> Void
    let onBack: () -> Void

    private static let ciContext = CIContext()

    var body: some View {
        let pageBg = isDark ? Color(hex: 0x0E0E11) : Color(hex: 0xF5F5F7)
        let cardBg = isDark ? Color(hex: 0x17181E) : Color.white
        let border = isDark ? Color(hex: 0x282B36) : Color(hex: 0xE7E8EC)
        let username = (profile?.username.isEmpty == false) ? (profile?.username ?? "telefam") : "telefam"
        let displayName = (profile?.displayName.isEmpty == false) ? (profile?.displayName ?? "Telefam User") : "Telefam User"
        let profileUrl = "https://telefam.app/@\(username)"
        let shareUrl = URL(string: profileUrl) ?? URL(string: "https://telefam.app")!
        let qrUiImage = Self.generateHighCorrectionQrImage(content: profileUrl)

        VStack(spacing: 0) {
            TelefamCrimsonSettingsTopBar(
                title: TelefamL10n.string("telefam_settings_share_profile"),
                palette: palette,
                onBack: onBack
            )

            ScrollView(showsIndicators: false) {
                VStack(spacing: 16) {
                    VStack(spacing: 6) {
                        Text(displayName)
                            .font(.system(size: 20, weight: .bold, design: .rounded))
                            .foregroundStyle(palette.textPrimary)
                            .lineLimit(1)

                        Text("@\(username)")
                            .font(.system(size: 14, weight: .semibold, design: .rounded))
                            .foregroundStyle(Color(hex: 0xE00717))

                        ZStack {
                            RoundedRectangle(cornerRadius: 20, style: .continuous)
                                .fill(Color.white)
                                .overlay(
                                    RoundedRectangle(cornerRadius: 20, style: .continuous)
                                        .stroke(Color(hex: 0xF2D4D8), lineWidth: 1.5)
                                )

                            if let qrUiImage {
                                Image(uiImage: qrUiImage)
                                    .interpolation(.none)
                                    .resizable()
                                    .scaledToFit()
                                    .padding(16)
                            }

                            Circle()
                                .fill(Color.white)
                                .frame(width: 58, height: 58)
                                .overlay(
                                    TelefamContactAvatarView(
                                        avatarData: avatarData,
                                        displayName: displayName,
                                        palette: palette,
                                        size: 48
                                    )
                                )
                        }
                        .frame(width: 252, height: 252)
                        .padding(.top, 12)

                        Text(TelefamL10n.string("telefam_share_scan_caption"))
                            .font(.system(size: 12.5, weight: .regular, design: .rounded))
                            .foregroundStyle(palette.homeMutedText)
                            .multilineTextAlignment(.center)
                            .padding(.top, 10)

                        Text(profileUrl)
                            .font(.system(size: 13, weight: .medium, design: .rounded))
                            .foregroundStyle(palette.textPrimary)
                            .lineLimit(1)
                            .frame(maxWidth: .infinity)
                            .padding(.horizontal, 12)
                            .padding(.vertical, 10)
                            .background(
                                RoundedRectangle(cornerRadius: 12, style: .continuous)
                                    .fill(isDark ? Color(hex: 0x1F212B) : Color(hex: 0xF3F4F6))
                            )
                            .padding(.top, 6)

                        HStack(spacing: 10) {
                            Button {
                                UIPasteboard.general.string = profileUrl
                                onMessageToast(TelefamL10n.string("telefam_link_copied"))
                            } label: {
                                HStack(spacing: 6) {
                                    TelefamLucideIconView(kind: .copy, color: Color(hex: 0xE00717))
                                        .frame(width: 16, height: 16)
                                    Text(TelefamL10n.string("telefam_share_copy_url"))
                                        .font(.system(size: 14, weight: .semibold, design: .rounded))
                                        .foregroundStyle(Color(hex: 0xE00717))
                                }
                                .frame(maxWidth: .infinity)
                                .frame(minHeight: 48)
                                .background(Capsule().stroke(Color(hex: 0xE00717), lineWidth: 1))
                            }
                            .buttonStyle(.plain)

                            ShareLink(item: shareUrl) {
                                HStack(spacing: 6) {
                                    TelefamLucideIconView(kind: .share2, color: .white)
                                        .frame(width: 16, height: 16)
                                    Text(TelefamL10n.string("telefam_share_btn"))
                                        .font(.system(size: 14, weight: .semibold, design: .rounded))
                                        .foregroundStyle(.white)
                                }
                                .frame(maxWidth: .infinity)
                                .frame(minHeight: 48)
                                .background(Capsule().fill(Color(hex: 0xE00717)))
                            }
                        }
                        .padding(.top, 10)
                    }
                    .padding(22)
                    .frame(maxWidth: .infinity)
                    .background(RoundedRectangle(cornerRadius: 24, style: .continuous).fill(cardBg))
                    .overlay(RoundedRectangle(cornerRadius: 24, style: .continuous).stroke(border, lineWidth: 1))
                }
                .padding(18)
                .frame(maxWidth: 640)
                .frame(maxWidth: .infinity)
            }
        }
        .background(pageBg.ignoresSafeArea())
    }

    private static func generateHighCorrectionQrImage(content: String) -> UIImage? {
        let filter = CIFilter.qrCodeGenerator()
        filter.message = Data(content.utf8)
        filter.correctionLevel = "H"
        guard let outputImage = filter.outputImage else { return nil }

        let colorFilter = CIFilter.falseColor()
        colorFilter.inputImage = outputImage
        colorFilter.color0 = CIColor(red: 158.0 / 255.0, green: 0.0, blue: 16.0 / 255.0)
        colorFilter.color1 = CIColor.white
        guard let colored = colorFilter.outputImage else { return nil }

        let scaled = colored.transformed(by: CGAffineTransform(scaleX: 12, y: 12))
        guard let cgImg = ciContext.createCGImage(scaled, from: scaled.extent) else { return nil }
        return UIImage(cgImage: cgImg)
    }
}

// MARK: - 6. Notifications & Content Preferences

struct TelefamNotificationsSettingsView: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let isDark: Bool
    let palette: TelefamPalette
    let onBack: () -> Void

    var body: some View {
        let pageBg = isDark ? Color(hex: 0x0E0E11) : Color(hex: 0xF5F5F7)
        let s = viewModel.notificationSettings

        VStack(spacing: 0) {
            TelefamCrimsonSettingsTopBar(
                title: TelefamL10n.string("telefam_settings_notifications"),
                palette: palette,
                onBack: onBack
            )

            ScrollView(showsIndicators: false) {
                VStack(spacing: 10) {
                    TelefamSettingsToggleCard(
                        title: TelefamL10n.string("telefam_notif_push"),
                        subtitle: TelefamL10n.string("telefam_notif_push_desc"),
                        isOn: s.pushEnabled,
                        icon: .bell,
                        iconColor: Color(hex: 0xE00717),
                        isDark: isDark,
                        palette: palette
                    ) { v in
                        var copy = s
                        copy.pushEnabled = v
                        viewModel.updateNotificationSettings(copy)
                    }

                    TelefamSettingsToggleCard(
                        title: TelefamL10n.string("telefam_notif_previews"),
                        subtitle: TelefamL10n.string("telefam_notif_previews_desc"),
                        isOn: s.messagePreviews,
                        icon: .messageCircle,
                        iconColor: Color(hex: 0x0A7AFF),
                        isDark: isDark,
                        palette: palette
                    ) { v in
                        var copy = s
                        copy.messagePreviews = v
                        viewModel.updateNotificationSettings(copy)
                    }

                    TelefamSettingsToggleCard(
                        title: TelefamL10n.string("telefam_notif_activity"),
                        subtitle: TelefamL10n.string("telefam_notif_activity_desc"),
                        isOn: s.activityAlerts,
                        icon: .users,
                        iconColor: Color(hex: 0x10A844),
                        isDark: isDark,
                        palette: palette
                    ) { v in
                        var copy = s
                        copy.activityAlerts = v
                        viewModel.updateNotificationSettings(copy)
                    }

                    TelefamSettingsToggleCard(
                        title: TelefamL10n.string("telefam_notif_email"),
                        subtitle: TelefamL10n.string("telefam_notif_email_desc"),
                        isOn: s.emailEnabled,
                        icon: .mail,
                        iconColor: Color(hex: 0xFF7A00),
                        isDark: isDark,
                        palette: palette
                    ) { v in
                        var copy = s
                        copy.emailEnabled = v
                        viewModel.updateNotificationSettings(copy)
                    }

                    TelefamSettingsToggleCard(
                        title: TelefamL10n.string("telefam_notif_sms"),
                        subtitle: TelefamL10n.string("telefam_notif_sms_desc"),
                        isOn: s.smsEnabled,
                        icon: .phone,
                        iconColor: Color(hex: 0x10A844),
                        isDark: isDark,
                        palette: palette
                    ) { v in
                        var copy = s
                        copy.smsEnabled = v
                        viewModel.updateNotificationSettings(copy)
                    }

                    TelefamSettingsToggleCard(
                        title: TelefamL10n.string("telefam_notif_sound"),
                        subtitle: TelefamL10n.string("telefam_notif_sound_desc"),
                        isOn: s.soundEnabled,
                        icon: .sparkles,
                        iconColor: Color(hex: 0xE00717),
                        isDark: isDark,
                        palette: palette
                    ) { v in
                        var copy = s
                        copy.soundEnabled = v
                        viewModel.updateNotificationSettings(copy)
                    }
                }
                .padding(14)
                .frame(maxWidth: 720)
                .frame(maxWidth: .infinity)
            }
        }
        .background(pageBg.ignoresSafeArea())
    }
}

struct TelefamContentPreferencesView: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let isDark: Bool
    let palette: TelefamPalette
    let onBack: () -> Void

    private let languages: [(code: String, label: String)] = [
        ("en", "English"),
        ("es", "Español"),
        ("fr", "Français"),
        ("de", "Deutsch"),
        ("pt", "Português"),
        ("ar", "العربية"),
        ("hi", "हिन्दी"),
        ("sw", "Kiswahili"),
        ("ja", "日本語"),
        ("ko", "한국어"),
        ("zh", "中文"),
        ("it", "Italiano")
    ]

    var body: some View {
        let pageBg = isDark ? Color(hex: 0x0E0E11) : Color(hex: 0xF5F5F7)
        let cardBg = isDark ? Color(hex: 0x17181E) : Color.white
        let border = isDark ? Color(hex: 0x282B36) : Color(hex: 0xE7E8EC)
        let p = viewModel.contentPreferences
        let activeLang = languages.first(where: { $0.code == p.preferredLanguage })?.label ?? "English"

        VStack(spacing: 0) {
            TelefamCrimsonSettingsTopBar(
                title: TelefamL10n.string("telefam_settings_content_prefs"),
                palette: palette,
                onBack: onBack
            )

            ScrollView(showsIndicators: false) {
                VStack(spacing: 10) {
                    TelefamSettingsToggleCard(
                        title: TelefamL10n.string("telefam_cprefs_suggestions"),
                        subtitle: TelefamL10n.string("telefam_cprefs_suggestions_desc"),
                        isOn: p.suggestedContent,
                        icon: .sparkles,
                        iconColor: Color(hex: 0xE00717),
                        isDark: isDark,
                        palette: palette
                    ) { v in
                        var copy = p
                        copy.suggestedContent = v
                        viewModel.updateContentPreferences(copy)
                    }

                    TelefamSettingsToggleCard(
                        title: TelefamL10n.string("telefam_cprefs_autoplay"),
                        subtitle: TelefamL10n.string("telefam_cprefs_autoplay_desc"),
                        isOn: p.autoplayMedia,
                        icon: .heart,
                        iconColor: Color(hex: 0xE00717),
                        isDark: isDark,
                        palette: palette
                    ) { v in
                        var copy = p
                        copy.autoplayMedia = v
                        viewModel.updateContentPreferences(copy)
                    }

                    TelefamSettingsToggleCard(
                        title: TelefamL10n.string("telefam_cprefs_datasaver"),
                        subtitle: TelefamL10n.string("telefam_cprefs_datasaver_desc"),
                        isOn: p.dataSaver,
                        icon: .eyeOff,
                        iconColor: Color(hex: 0x8B00E8),
                        isDark: isDark,
                        palette: palette
                    ) { v in
                        var copy = p
                        copy.dataSaver = v
                        viewModel.updateContentPreferences(copy)
                    }

                    HStack(spacing: 12) {
                        TelefamLucideIconView(kind: .globe, color: Color(hex: 0x0A7AFF))
                            .frame(width: 22, height: 22)
                            .frame(width: 34, height: 34)
                        Text(TelefamL10n.string("telefam_cprefs_language"))
                            .font(.system(size: 14.5, weight: .bold, design: .rounded))
                            .foregroundStyle(palette.textPrimary)
                        Spacer()
                        Menu {
                            ForEach(languages, id: \.code) { item in
                                Button {
                                    var copy = p
                                    copy.preferredLanguage = item.code
                                    viewModel.updateContentPreferences(copy)
                                } label: {
                                    Text(item.label)
                                }
                            }
                        } label: {
                            HStack(spacing: 4) {
                                Text(activeLang)
                                    .font(.system(size: 13, weight: .semibold, design: .rounded))
                                    .foregroundStyle(Color(hex: 0xE00717))
                                TelefamLucideIconView(kind: .chevronDown, color: Color(hex: 0xE00717))
                                    .frame(width: 13, height: 13)
                            }
                            .padding(.horizontal, 12)
                            .padding(.vertical, 7)
                            .background(Capsule().fill(isDark ? Color(hex: 0x3A161D) : Color(hex: 0xFDECEF)))
                        }
                    }
                    .padding(.horizontal, 14)
                    .padding(.vertical, 12)
                    .background(RoundedRectangle(cornerRadius: 14, style: .continuous).fill(cardBg))
                    .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).stroke(border, lineWidth: 1))

                    VStack(alignment: .leading, spacing: 10) {
                        HStack(spacing: 12) {
                            TelefamLucideIconView(kind: .slidersHorizontal, color: Color(hex: 0x10A844))
                                .frame(width: 22, height: 22)
                                .frame(width: 34, height: 34)
                            Text(TelefamL10n.string("telefam_cprefs_quality"))
                                .font(.system(size: 14.5, weight: .bold, design: .rounded))
                                .foregroundStyle(palette.textPrimary)
                        }
                        HStack(spacing: 8) {
                            ForEach([("AUTO", "Auto"), ("HIGH", "High"), ("DATA_SAVER", "Data saver")], id: \.0) { wire, label in
                                TelefamChipPill(
                                    label: label,
                                    selected: p.videoQuality == wire,
                                    isDark: isDark,
                                    palette: palette
                                ) {
                                    var copy = p
                                    copy.videoQuality = wire
                                    viewModel.updateContentPreferences(copy)
                                }
                            }
                        }
                    }
                    .padding(14)
                    .background(RoundedRectangle(cornerRadius: 14, style: .continuous).fill(cardBg))
                    .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).stroke(border, lineWidth: 1))
                }
                .padding(14)
                .frame(maxWidth: 720)
                .frame(maxWidth: .infinity)
            }
        }
        .background(pageBg.ignoresSafeArea())
    }
}

// MARK: - 7. Blocked Accounts & Report a Problem

struct TelefamBlockedAccountsView: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let isDark: Bool
    let palette: TelefamPalette
    let onBack: () -> Void

    var body: some View {
        let pageBg = isDark ? Color(hex: 0x0E0E11) : Color(hex: 0xF5F5F7)
        let cardBg = isDark ? Color(hex: 0x17181E) : Color.white
        let border = isDark ? Color(hex: 0x282B36) : Color(hex: 0xE7E8EC)

        VStack(spacing: 0) {
            TelefamCrimsonSettingsTopBar(
                title: TelefamL10n.string("telefam_settings_blocked_accounts"),
                palette: palette,
                onBack: onBack
            )

            if viewModel.isBlockedUsersLoading && viewModel.blockedUsers.isEmpty {
                Spacer()
                ProgressView().tint(Color(hex: 0xE00717))
                Spacer()
            } else if viewModel.blockedUsers.isEmpty {
                VStack(spacing: 14) {
                    Circle()
                        .fill(Color(hex: 0xE00717).opacity(0.12))
                        .frame(width: 60, height: 60)
                        .overlay(
                            TelefamLucideIconView(kind: .ban, color: Color(hex: 0xE00717))
                                .frame(width: 26, height: 26)
                        )
                    Text(TelefamL10n.string("telefam_blocked_empty"))
                        .font(.system(size: 14.5, weight: .medium, design: .rounded))
                        .foregroundStyle(palette.homeMutedText)
                        .multilineTextAlignment(.center)
                }
                .padding(32)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
            } else {
                ScrollView(showsIndicators: false) {
                    VStack(spacing: 10) {
                        ForEach(viewModel.blockedUsers) { user in
                            HStack(spacing: 12) {
                                TelefamContactAvatarView(
                                    avatarData: user.avatarMediaId.flatMap { viewModel.contactMediaDataById[$0] },
                                    displayName: user.displayName,
                                    palette: palette,
                                    size: 46
                                )
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(user.displayName)
                                        .font(.system(size: 14.5, weight: .bold, design: .rounded))
                                        .foregroundStyle(palette.textPrimary)
                                        .lineLimit(1)
                                    Text("@\(user.username)")
                                        .font(.system(size: 12, weight: .regular, design: .rounded))
                                        .foregroundStyle(palette.homeMutedText)
                                }
                                Spacer(minLength: 8)
                                Button {
                                    viewModel.blockUser(targetUserId: user.userId, block: false)
                                } label: {
                                    Text(TelefamL10n.string("telefam_blocked_unblock"))
                                        .font(.system(size: 13, weight: .semibold, design: .rounded))
                                        .foregroundStyle(Color(hex: 0xE00717))
                                        .padding(.horizontal, 14)
                                        .frame(minHeight: 38)
                                        .background(Capsule().stroke(Color(hex: 0xE00717), lineWidth: 1))
                                }
                                .buttonStyle(.plain)
                            }
                            .padding(.horizontal, 14)
                            .padding(.vertical, 12)
                            .background(RoundedRectangle(cornerRadius: 14, style: .continuous).fill(cardBg))
                            .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).stroke(border, lineWidth: 1))
                        }
                    }
                    .padding(14)
                    .frame(maxWidth: 720)
                    .frame(maxWidth: .infinity)
                }
            }
        }
        .background(pageBg.ignoresSafeArea())
    }
}

struct TelefamReportProblemView: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let isDark: Bool
    let palette: TelefamPalette
    let onBack: () -> Void

    @State private var selectedCategory: String = "BUG"
    @State private var subject: String = ""
    @State private var details: String = ""

    private let categories = ["BUG", "ABUSE", "ACCOUNT", "PRIVACY", "OTHER"]

    var body: some View {
        let pageBg = isDark ? Color(hex: 0x0E0E11) : Color(hex: 0xF5F5F7)
        let cardBg = isDark ? Color(hex: 0x17181E) : Color.white
        let border = isDark ? Color(hex: 0x282B36) : Color(hex: 0xE7E8EC)
        let cleanSubject = subject.trimmingCharacters(in: .whitespacesAndNewlines)
        let cleanDetails = details.trimmingCharacters(in: .whitespacesAndNewlines)

        VStack(spacing: 0) {
            TelefamCrimsonSettingsTopBar(
                title: TelefamL10n.string("telefam_settings_report_problem"),
                palette: palette,
                onBack: onBack
            )

            ScrollView(showsIndicators: false) {
                VStack(alignment: .leading, spacing: 12) {
                    if let submitted = viewModel.latestSubmittedTicket {
                        HStack(spacing: 12) {
                            TelefamLucideIconView(kind: .checkCircle2, color: Color(hex: 0x0E8A47))
                                .frame(width: 26, height: 26)
                            VStack(alignment: .leading, spacing: 2) {
                                Text(TelefamL10n.string("telefam_ticket_success_title"))
                                    .font(.system(size: 14.5, weight: .bold, design: .rounded))
                                    .foregroundStyle(isDark ? Color(hex: 0x4ADE80) : Color(hex: 0x0E8A47))
                                Text("#\(String(submitted.ticketId.prefix(8))) • \(submitted.subject)")
                                    .font(.system(size: 12.5, weight: .regular, design: .rounded))
                                    .foregroundStyle(palette.textSecondary)
                            }
                            Spacer()
                            Button {
                                viewModel.dismissLatestTicketBanner()
                            } label: {
                                TelefamLucideIconView(kind: .x, color: palette.homeMutedText)
                                    .frame(width: 18, height: 18)
                                    .frame(width: 36, height: 36)
                            }
                            .buttonStyle(.plain)
                            .accessibilityLabel(TelefamL10n.string("telefam_close"))
                        }
                        .padding(14)
                        .background(RoundedRectangle(cornerRadius: 16, style: .continuous).fill(isDark ? Color(hex: 0x172C24) : Color(hex: 0xEAF7F0)))
                        .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).stroke(Color(hex: 0x0E8A47).opacity(0.45), lineWidth: 1))
                    }

                    VStack(alignment: .leading, spacing: 10) {
                        Text(TelefamL10n.string("telefam_ticket_category"))
                            .font(.system(size: 14.5, weight: .bold, design: .rounded))
                            .foregroundStyle(palette.textPrimary)

                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 8) {
                                ForEach(categories, id: \.self) { cat in
                                    let selected = selectedCategory == cat
                                    Button {
                                        selectedCategory = cat
                                    } label: {
                                        Text(cat.prefix(1) + cat.dropFirst().lowercased())
                                            .font(.system(size: 12.5, weight: .semibold, design: .rounded))
                                            .foregroundStyle(selected ? .white : palette.textPrimary)
                                            .padding(.horizontal, 14)
                                            .frame(minHeight: 36)
                                            .background(Capsule().fill(selected ? Color(hex: 0xE00717) : (isDark ? Color(hex: 0x1F212B) : Color(hex: 0xF1F2F6))))
                                    }
                                    .buttonStyle(.plain)
                                }
                            }
                        }

                        TextField(
                            TelefamL10n.string("telefam_ticket_subject_hint"),
                            text: Binding(
                                get: { subject },
                                set: { subject = String($0.prefix(120)) }
                            )
                        )
                        .padding(.horizontal, 14)
                        .frame(minHeight: 46)
                        .background(RoundedRectangle(cornerRadius: 14, style: .continuous).fill(palette.inputSurface))
                        .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).stroke(border, lineWidth: 1))

                        TextField(
                            TelefamL10n.string("telefam_ticket_details_hint"),
                            text: Binding(
                                get: { details },
                                set: { details = String($0.prefix(1200)) }
                            ),
                            axis: .vertical
                        )
                        .lineLimit(3...6)
                        .padding(14)
                        .background(RoundedRectangle(cornerRadius: 14, style: .continuous).fill(palette.inputSurface))
                        .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).stroke(border, lineWidth: 1))

                        Button {
                            viewModel.submitProblemTicket(category: selectedCategory, subject: cleanSubject, description: cleanDetails)
                            subject = ""
                            details = ""
                        } label: {
                            HStack(spacing: 8) {
                                if viewModel.isSubmittingTicket { ProgressView().tint(.white) }
                                Text(TelefamL10n.string("telefam_ticket_submit_btn"))
                                    .font(.system(size: 14.5, weight: .semibold, design: .rounded))
                                    .foregroundStyle(.white)
                            }
                            .frame(maxWidth: .infinity)
                            .frame(minHeight: 48)
                            .background(
                                Capsule().fill(Color(hex: 0xE00717).opacity((cleanSubject.count >= 3 && cleanDetails.count >= 5) ? 1.0 : 0.45))
                            )
                        }
                        .buttonStyle(.plain)
                        .disabled(viewModel.isSubmittingTicket || cleanSubject.count < 3 || cleanDetails.count < 5)
                    }
                    .padding(16)
                    .background(RoundedRectangle(cornerRadius: 16, style: .continuous).fill(cardBg))
                    .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).stroke(border, lineWidth: 1))

                    Text(TelefamL10n.string("telefam_ticket_your_tickets"))
                        .font(.system(size: 14, weight: .semibold, design: .rounded))
                        .foregroundStyle(palette.homeMutedText)
                        .padding(.horizontal, 4)

                    if viewModel.problemTickets.isEmpty {
                        Text(TelefamL10n.string("telefam_ticket_empty"))
                            .font(.system(size: 13.5, weight: .regular, design: .rounded))
                            .foregroundStyle(palette.homeMutedText)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .padding(16)
                            .background(RoundedRectangle(cornerRadius: 14, style: .continuous).fill(cardBg))
                            .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).stroke(border, lineWidth: 1))
                    } else {
                        ForEach(viewModel.problemTickets) { ticket in
                            VStack(alignment: .leading, spacing: 5) {
                                HStack {
                                    Text(ticket.subject)
                                        .font(.system(size: 14.5, weight: .bold, design: .rounded))
                                        .foregroundStyle(palette.textPrimary)
                                        .lineLimit(1)
                                    Spacer()
                                    let isPending = ticket.status == "PENDING_SYNC"
                                    Text(ticket.status.replacingOccurrences(of: "_", with: " "))
                                        .font(.system(size: 11, weight: .semibold, design: .rounded))
                                        .foregroundStyle(isPending ? Color(hex: 0xB45309) : Color(hex: 0x0E8A47))
                                        .padding(.horizontal, 8)
                                        .padding(.vertical, 3)
                                        .background(Capsule().fill(isPending ? Color(hex: 0xFFF4E5) : Color(hex: 0xEAF7F0)))
                                }
                                Text(ticket.description)
                                    .font(.system(size: 13, weight: .regular, design: .rounded))
                                    .foregroundStyle(palette.textSecondary)
                                    .lineLimit(3)
                                Text("\(ticket.category) • \(Self.formatDate(ticket.createdAtEpochMs))")
                                    .font(.system(size: 11.5, weight: .regular, design: .rounded))
                                    .foregroundStyle(palette.homeMutedText)
                            }
                            .padding(14)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .background(RoundedRectangle(cornerRadius: 14, style: .continuous).fill(cardBg))
                            .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).stroke(border, lineWidth: 1))
                        }
                    }
                }
                .padding(14)
                .frame(maxWidth: 720)
                .frame(maxWidth: .infinity)
            }
        }
        .background(pageBg.ignoresSafeArea())
    }

    private static func formatDate(_ epochMs: Int64) -> String {
        guard epochMs > 0 else { return "" }
        let df = DateFormatter()
        df.dateStyle = .medium
        return df.string(from: Date(timeIntervalSince1970: Double(epochMs) / 1000.0))
    }
}

// MARK: - 8. Safety Center, Help & Support, Terms & Policies, About

struct TelefamSafetyCenterView: View {
    let isDark: Bool
    let palette: TelefamPalette
    let onOpenPrivacy: () -> Void
    let onOpenReport: () -> Void
    let onBack: () -> Void

    private struct Guide: Identifiable {
        let id: String
        let icon: TelefamLucideIconKind
        let title: String
        let subtitle: String
        let steps: [String]
    }

    private let guides: [Guide] = [
        Guide(
            id: "access",
            icon: .shieldCheck,
            title: "Protect your account access",
            subtitle: "Keep sign-in verification and contact checks up to date.",
            steps: [
                "Verify a phone number you control before enabling Contacts-only rules.",
                "Review saved accounts regularly and remove devices you no longer use.",
                "Never share 6-digit verification codes with anyone, including people claiming to be support."
            ]
        ),
        Guide(
            id: "e2ee",
            icon: .lock,
            title: "Private messaging & safety numbers",
            subtitle: "Confirm who you are chatting with and control message sharing.",
            steps: [
                "Open any chat menu and choose Verify Encryption to compare your 60-digit code in person or over video.",
                "Turn on Disappearing Messages when discussing sensitive topics.",
                "Restrict screenshots, media saving, and forwarding to Contacts or Nobody."
            ]
        ),
        Guide(
            id: "interactions",
            icon: .users,
            title: "Manage unwanted interactions",
            subtitle: "Decide who can view your profile, reply, or reach out.",
            steps: [
                "Switch to a Private Account so only approved followers can view your activity.",
                "Enable Message Requests to review messages from people outside your contacts before replying.",
                "Adjust video, comment, and mention permissions anytime under Privacy."
            ]
        ),
        Guide(
            id: "block",
            icon: .ban,
            title: "Block or report abusive behavior",
            subtitle: "Take immediate action if someone makes you feel unsafe.",
            steps: [
                "Use Block from a user's profile or chat menu to stop all messages and calls immediately.",
                "Submit a report with clear context so our safety team can review policy violations.",
                "You can manage or unblock accounts anytime in Blocked accounts."
            ]
        ),
        Guide(
            id: "scams",
            icon: .alertCircle,
            title: "Spot scams and impersonation",
            subtitle: "Stay alert for phishing links, urgent requests, and fake profiles.",
            steps: [
                "Avoid opening unfamiliar external links or sending money to strangers.",
                "Be cautious of accounts rushing conversations off Telefam or asking for personal details.",
                "Report impersonation immediately through Report a problem."
            ]
        ),
        Guide(
            id: "deletion",
            icon: .clock,
            title: "Account deletion & 30-day recovery",
            subtitle: "Understand what happens if you decide to leave Telefam.",
            steps: [
                "Download a copy of your account data before starting deletion.",
                "Accounts enter a 30-day grace window where signing back in restores your profile."
            ]
        )
    ]

    var body: some View {
        let pageBg = isDark ? Color(hex: 0x0E0E11) : Color(hex: 0xF5F5F7)
        let cardBg = isDark ? Color(hex: 0x17181E) : Color.white
        let border = isDark ? Color(hex: 0x282B36) : Color(hex: 0xE7E8EC)

        VStack(spacing: 0) {
            TelefamCrimsonSettingsTopBar(
                title: TelefamL10n.string("telefam_settings_safety_center"),
                palette: palette,
                onBack: onBack
            )

            ScrollView(showsIndicators: false) {
                VStack(spacing: 10) {
                    ForEach(guides) { guide in
                        VStack(alignment: .leading, spacing: 10) {
                            HStack(spacing: 12) {
                                Circle()
                                    .fill(Color(hex: 0xE00717))
                                    .frame(width: 36, height: 36)
                                    .overlay(
                                        TelefamLucideIconView(kind: guide.icon, color: .white)
                                            .frame(width: 18, height: 18)
                                    )
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(guide.title)
                                        .font(.system(size: 15, weight: .bold, design: .rounded))
                                        .foregroundStyle(palette.textPrimary)
                                    Text(guide.subtitle)
                                        .font(.system(size: 12.5, weight: .regular, design: .rounded))
                                        .foregroundStyle(palette.homeMutedText)
                                }
                            }
                            ForEach(guide.steps, id: \.self) { step in
                                HStack(alignment: .top, spacing: 8) {
                                    Text("•")
                                        .font(.system(size: 14, weight: .bold))
                                        .foregroundStyle(Color(hex: 0xE00717))
                                    Text(step)
                                        .font(.system(size: 13, weight: .regular, design: .rounded))
                                        .foregroundStyle(palette.textSecondary)
                                        .fixedSize(horizontal: false, vertical: true)
                                }
                            }
                        }
                        .padding(16)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .background(RoundedRectangle(cornerRadius: 16, style: .continuous).fill(cardBg))
                        .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).stroke(border, lineWidth: 1))
                    }

                    HStack(spacing: 10) {
                        Button(action: onOpenPrivacy) {
                            Text(TelefamL10n.string("telefam_settings_account_privacy"))
                                .font(.system(size: 14, weight: .semibold, design: .rounded))
                                .foregroundStyle(palette.textPrimary)
                                .frame(maxWidth: .infinity)
                                .frame(minHeight: 46)
                                .background(Capsule().stroke(border, lineWidth: 1))
                        }
                        .buttonStyle(.plain)

                        Button(action: onOpenReport) {
                            Text(TelefamL10n.string("telefam_settings_report_problem"))
                                .font(.system(size: 14, weight: .semibold, design: .rounded))
                                .foregroundStyle(.white)
                                .frame(maxWidth: .infinity)
                                .frame(minHeight: 46)
                                .background(Capsule().fill(Color(hex: 0xE00717)))
                        }
                        .buttonStyle(.plain)
                    }
                    .padding(.top, 4)
                }
                .padding(14)
                .frame(maxWidth: 720)
                .frame(maxWidth: .infinity)
            }
        }
        .background(pageBg.ignoresSafeArea())
    }
}

struct TelefamHelpSupportView: View {
    let isDark: Bool
    let palette: TelefamPalette
    let onOpenReportProblem: () -> Void
    let onBack: () -> Void

    @State private var query: String = ""
    @State private var expandedId: String? = "add_account"

    private struct Faq: Identifiable {
        let id: String
        let question: String
        let answer: String
    }

    private let faqs: [Faq] = [
        Faq(
            id: "add_account",
            question: "How do I add or switch between accounts?",
            answer: "Open Settings and privacy > Add account. Each saved account stays isolated with its own messages, contacts, and preferences. Switching accounts previews logging out of the current session view before opening the next one."
        ),
        Faq(
            id: "contacts_privacy",
            question: "Why does Contacts privacy ask me to verify my phone number?",
            answer: "Setting interactions, calls, or media controls to Contacts requires a verified phone number on your profile so your contact circle can be matched reliably. You can verify directly from the prompt with a 6-digit SMS code."
        ),
        Faq(
            id: "offline",
            question: "Can I update my privacy or preferences while offline?",
            answer: "Yes. Changes to privacy, notifications, and content preferences apply right away on your device and sync silently in the background as soon as you reconnect."
        ),
        Faq(
            id: "delete_recover",
            question: "Can I recover my account after requesting deletion?",
            answer: "Yes. You can download a copy of your data first, and once deletion is confirmed you are signed out immediately. Logging back into Telefam within 30 days cancels the deletion request and restores your account."
        ),
        Faq(
            id: "verify_e2ee",
            question: "How do I verify end-to-end encryption in a chat?",
            answer: "Open any conversation, tap the top-right menu, and select Verify End-to-End Encryption. Compare the 60-digit safety code with your contact and mark them as verified."
        ),
        Faq(
            id: "share_qr",
            question: "How does Share profile QR code work?",
            answer: "Your Share profile screen creates a scannable QR code with your photo in the center along with a direct link you can copy or share to any app."
        )
    ]

    var body: some View {
        let pageBg = isDark ? Color(hex: 0x0E0E11) : Color(hex: 0xF5F5F7)
        let cardBg = isDark ? Color(hex: 0x17181E) : Color.white
        let border = isDark ? Color(hex: 0x282B36) : Color(hex: 0xE7E8EC)
        let needle = query.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        let filtered = needle.isEmpty
            ? faqs
            : faqs.filter { $0.question.lowercased().contains(needle) || $0.answer.lowercased().contains(needle) }

        VStack(spacing: 0) {
            TelefamCrimsonSettingsTopBar(
                title: TelefamL10n.string("telefam_settings_help_support"),
                palette: palette,
                onBack: onBack
            )

            ScrollView(showsIndicators: false) {
                VStack(spacing: 10) {
                    TelefamSettingsSearchBar(
                        query: $query,
                        placeholder: TelefamL10n.string("telefam_help_search_hint"),
                        isDark: isDark,
                        palette: palette
                    )

                    ForEach(filtered) { faq in
                        let expanded = expandedId == faq.id
                        Button {
                            withAnimation(.easeInOut(duration: 0.2)) {
                                expandedId = expanded ? nil : faq.id
                            }
                        } label: {
                            VStack(alignment: .leading, spacing: 8) {
                                HStack {
                                    Text(faq.question)
                                        .font(.system(size: 14.5, weight: .bold, design: .rounded))
                                        .foregroundStyle(palette.textPrimary)
                                        .multilineTextAlignment(.leading)
                                    Spacer(minLength: 8)
                                    TelefamLucideIconView(kind: expanded ? .chevronDown : .chevronRight, color: Color(hex: 0xE00717))
                                        .frame(width: 17, height: 17)
                                }
                                if expanded {
                                    Text(faq.answer)
                                        .font(.system(size: 13, weight: .regular, design: .rounded))
                                        .foregroundStyle(palette.textSecondary)
                                        .multilineTextAlignment(.leading)
                                        .fixedSize(horizontal: false, vertical: true)
                                }
                            }
                            .padding(14)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .background(RoundedRectangle(cornerRadius: 14, style: .continuous).fill(cardBg))
                            .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).stroke(border, lineWidth: 1))
                        }
                        .buttonStyle(.plain)
                    }

                    Button(action: onOpenReportProblem) {
                        HStack(spacing: 8) {
                            TelefamLucideIconView(kind: .flag, color: .white)
                                .frame(width: 17, height: 17)
                            Text(TelefamL10n.string("telefam_help_contact_btn"))
                                .font(.system(size: 14.5, weight: .semibold, design: .rounded))
                                .foregroundStyle(.white)
                        }
                        .frame(maxWidth: .infinity)
                        .frame(minHeight: 48)
                        .background(Capsule().fill(Color(hex: 0xE00717)))
                    }
                    .buttonStyle(.plain)
                    .padding(.top, 4)
                }
                .padding(14)
                .frame(maxWidth: 720)
                .frame(maxWidth: .infinity)
            }
        }
        .background(pageBg.ignoresSafeArea())
    }
}

struct TelefamTermsAndPoliciesView: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let isDark: Bool
    let palette: TelefamPalette
    let onBack: () -> Void

    @State private var selectedTab: Int = 0

    private var sections: [(String, String)] {
        switch selectedTab {
        case 0:
            return [
                ("1. Acceptance of Terms", "By creating or using a Telefam account, you agree to follow these Terms of Service, our Privacy Policy, and our Community Guidelines across all devices linked to your account."),
                ("2. Eligibility & Account Accuracy", "You must provide accurate sign-in details, protect your access credentials, and be legally permitted to use messaging services in your region. One person may maintain separate saved accounts on a device, each subject to these terms."),
                ("3. User Content & Licensing", "You retain ownership of messages, profile photos, and media you share on Telefam. You grant Telefam only the limited license needed to deliver, display, and store your shared content according to your privacy selections."),
                ("4. Acceptable Conduct", "You may not distribute unlawful content, automate spam, impersonate others, attempt unauthorized access to another user's account or device, or interfere with service availability."),
                ("5. Account Suspension & 30-Day Deletion", "You may request account deletion anytime from Settings and privacy. Your account is signed out immediately and enters a 30-day recovery period, after which your profile and records are permanently removed.")
            ]
        case 1:
            return [
                ("1. Information You Provide", "Telefam processes the profile information you choose to enter—such as your display name, username, bio, profile photos, and verified phone number or sign-in identifier—to power your account and contacts directory."),
                ("2. Private Messaging & Controls", "Private chats use end-to-end encryption keys between participants. Privacy settings—including Private Account, Activity Status, Read Receipts, Message Requests, and Contacts-only permissions—are enforced across your devices."),
                ("3. Offline Storage & Account Separation", "Preferences and recent conversations are cached locally so the app works smoothly offline and syncs silently when connected. Saved accounts on a shared device remain isolated from one another."),
                ("4. Your Data Rights & Exports", "You can download a portable copy of your account summary using Download my data, update or remove profile media anytime, or initiate a 30-day permanent deletion."),
                ("5. Support Tickets & Safety Reports", "When you submit a problem ticket or safety report, we process the category, description, and relevant report metadata solely to investigate and resolve the issue.")
            ]
        default:
            return [
                ("1. Respect Every Community Member", "Treat people with dignity. Harassment, hate speech, threats of violence, doxxing, and targeted intimidation have no place on Telefam."),
                ("2. Keep Conversations Authentic", "Do not impersonate individuals, brands, or support teams. Avoid deceptive spam, mass unsolicited messaging, or misleading links."),
                ("3. Respect Consent & Boundaries", "Honor privacy settings, disappearing messages, and blocks. Do not attempt to bypass screenshot, forwarding, or media-saving restrictions set by others."),
                ("4. Safety Reporting & Enforcement", "If you encounter harmful behavior, block the account and submit a report. Confirmed violations may result in content removal or permanent account restriction.")
            ]
        }
    }

    var body: some View {
        let pageBg = isDark ? Color(hex: 0x0E0E11) : Color(hex: 0xF5F5F7)
        let cardBg = isDark ? Color(hex: 0x17181E) : Color.white
        let border = isDark ? Color(hex: 0x282B36) : Color(hex: 0xE7E8EC)
        let status = viewModel.policyStatus
        let hasAgreed = status.agreed

        VStack(spacing: 0) {
            TelefamCrimsonSettingsTopBar(
                title: TelefamL10n.string("telefam_settings_terms_policies"),
                palette: palette,
                onBack: onBack
            )

            VStack(spacing: 0) {
                HStack(spacing: 8) {
                    TelefamChipPill(label: TelefamL10n.string("telefam_policy_terms_tab"), selected: selectedTab == 0, isDark: isDark, palette: palette) { selectedTab = 0 }
                    TelefamChipPill(label: TelefamL10n.string("telefam_policy_privacy_tab"), selected: selectedTab == 1, isDark: isDark, palette: palette) { selectedTab = 1 }
                    TelefamChipPill(label: TelefamL10n.string("telefam_policy_guidelines_tab"), selected: selectedTab == 2, isDark: isDark, palette: palette) { selectedTab = 2 }
                }
                .padding(.horizontal, 14)
                .padding(.vertical, 10)

                ScrollView(showsIndicators: false) {
                    VStack(spacing: 10) {
                        HStack(spacing: 8) {
                            TelefamLucideIconView(kind: .fileCheck2, color: hasAgreed ? Color(hex: 0x0E8A47) : Color(hex: 0xE00717))
                                .frame(width: 18, height: 18)
                            Text("Version \(status.tosVersion)")
                                .font(.system(size: 13.5, weight: .semibold, design: .rounded))
                                .foregroundStyle(palette.textPrimary)
                            Spacer()
                            if hasAgreed {
                                Text(TelefamL10n.string("telefam_policy_agreed_badge"))
                                    .font(.system(size: 12, weight: .bold, design: .rounded))
                                    .foregroundStyle(Color(hex: 0x0E8A47))
                            }
                        }
                        .padding(.horizontal, 14)
                        .padding(.vertical, 10)
                        .background(RoundedRectangle(cornerRadius: 12, style: .continuous).fill(cardBg))
                        .overlay(RoundedRectangle(cornerRadius: 12, style: .continuous).stroke(border, lineWidth: 1))

                        ForEach(sections, id: \.0) { heading, bodyText in
                            VStack(alignment: .leading, spacing: 6) {
                                Text(heading)
                                    .font(.system(size: 14.5, weight: .bold, design: .rounded))
                                    .foregroundStyle(palette.textPrimary)
                                Text(bodyText)
                                    .font(.system(size: 13, weight: .regular, design: .rounded))
                                    .foregroundStyle(palette.textSecondary)
                                    .fixedSize(horizontal: false, vertical: true)
                            }
                            .padding(14)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .background(RoundedRectangle(cornerRadius: 14, style: .continuous).fill(cardBg))
                            .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).stroke(border, lineWidth: 1))
                        }
                    }
                    .padding(.horizontal, 14)
                    .padding(.bottom, 16)
                }

                VStack {
                    Button {
                        viewModel.agreePolicies(
                            tosVersion: status.tosVersion,
                            privacyVersion: status.privacyVersion,
                            guidelinesVersion: status.guidelinesVersion
                        )
                    } label: {
                        HStack(spacing: 6) {
                            if hasAgreed {
                                TelefamLucideIconView(kind: .check, color: Color(hex: 0x0E8A47))
                                    .frame(width: 17, height: 17)
                            }
                            Text(TelefamL10n.string(hasAgreed ? "telefam_policy_agreed_badge" : "telefam_policy_agree_btn"))
                                .font(.system(size: 15, weight: .semibold, design: .rounded))
                                .foregroundStyle(hasAgreed ? Color(hex: 0x0E8A47) : .white)
                        }
                        .frame(maxWidth: .infinity)
                        .frame(minHeight: 48)
                        .background(
                            Capsule().fill(hasAgreed ? Color(hex: 0x0E8A47).opacity(0.16) : Color(hex: 0xE00717))
                        )
                    }
                    .buttonStyle(.plain)
                    .disabled(hasAgreed)
                    .padding(.horizontal, 14)
                    .padding(.vertical, 12)
                }
                .background(cardBg)
                .overlay(Rectangle().fill(border).frame(height: 1), alignment: .top)
            }
            .frame(maxWidth: 720)
            .frame(maxWidth: .infinity)
        }
        .background(pageBg.ignoresSafeArea())
    }
}

struct TelefamAboutView: View {
    let isDark: Bool
    let palette: TelefamPalette
    let onOpenTerms: () -> Void
    let onBack: () -> Void

    private let licenses: [(String, String)] = [
        ("SwiftUI & Apple Security", "Apple SDK"),
        ("Apple CryptoKit", "Apple SDK"),
        ("libsignal Protocol", "GNU AGPLv3"),
        ("CoreImage QR Engine", "Apple SDK")
    ]

    var body: some View {
        let pageBg = isDark ? Color(hex: 0x0E0E11) : Color(hex: 0xF5F5F7)
        let cardBg = isDark ? Color(hex: 0x17181E) : Color.white
        let border = isDark ? Color(hex: 0x282B36) : Color(hex: 0xE7E8EC)
        let version = (Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String) ?? "1.0"

        VStack(spacing: 0) {
            TelefamCrimsonSettingsTopBar(
                title: TelefamL10n.string("telefam_settings_about"),
                palette: palette,
                onBack: onBack
            )

            ScrollView(showsIndicators: false) {
                VStack(spacing: 12) {
                    VStack(spacing: 8) {
                        Circle()
                            .fill(Color(hex: 0xE00717))
                            .frame(width: 56, height: 56)
                            .overlay(
                                TelefamLucideIconView(kind: .sendHorizontal, color: .white)
                                    .frame(width: 24, height: 24)
                            )
                        Text(TelefamL10n.string("telefam_brand_title"))
                            .font(.system(size: 20, weight: .bold, design: .rounded))
                            .foregroundStyle(palette.textPrimary)
                        Text("Version \(version)")
                            .font(.system(size: 13, weight: .regular, design: .rounded))
                            .foregroundStyle(palette.homeMutedText)
                        Text(TelefamL10n.string("telefam_about_copyright"))
                            .font(.system(size: 12.5, weight: .regular, design: .rounded))
                            .foregroundStyle(palette.textSecondary)
                    }
                    .padding(20)
                    .frame(maxWidth: .infinity)
                    .background(RoundedRectangle(cornerRadius: 18, style: .continuous).fill(cardBg))
                    .overlay(RoundedRectangle(cornerRadius: 18, style: .continuous).stroke(border, lineWidth: 1))

                    VStack(alignment: .leading, spacing: 8) {
                        Text(TelefamL10n.string("telefam_about_open_source"))
                            .font(.system(size: 14.5, weight: .bold, design: .rounded))
                            .foregroundStyle(palette.textPrimary)

                        ForEach(Array(licenses.enumerated()), id: \.offset) { idx, entry in
                            HStack {
                                Text(entry.0)
                                    .font(.system(size: 13, weight: .semibold, design: .rounded))
                                    .foregroundStyle(palette.textPrimary)
                                Spacer()
                                Text(entry.1)
                                    .font(.system(size: 12, weight: .regular, design: .rounded))
                                    .foregroundStyle(palette.homeMutedText)
                            }
                            .padding(.vertical, 6)

                            if idx < licenses.count - 1 {
                                Rectangle().fill(border).frame(height: 1)
                            }
                        }
                    }
                    .padding(16)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(RoundedRectangle(cornerRadius: 16, style: .continuous).fill(cardBg))
                    .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).stroke(border, lineWidth: 1))

                    Button(action: onOpenTerms) {
                        Text(TelefamL10n.string("telefam_settings_terms_policies"))
                            .font(.system(size: 14, weight: .semibold, design: .rounded))
                            .foregroundStyle(palette.textPrimary)
                            .frame(maxWidth: .infinity)
                            .frame(minHeight: 48)
                            .background(Capsule().stroke(border, lineWidth: 1))
                    }
                    .buttonStyle(.plain)
                }
                .padding(14)
                .frame(maxWidth: 720)
                .frame(maxWidth: .infinity)
            }
        }
        .background(pageBg.ignoresSafeArea())
    }
}

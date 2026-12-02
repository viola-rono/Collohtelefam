import PhotosUI
import SwiftUI
import TelefamShared
import UIKit

struct TelefamEditProfileSheet: View {
    let profile: TelefamUserProfileDto
    let suggestedCountry: TelefamCountry?
    let palette: TelefamPalette
    let onSave: (_ displayName: String, _ username: String, _ bio: String, _ gender: String, _ countryIso: String?) -> Void
    let onSignOut: () -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var displayName: String
    @State private var username: String
    @State private var bio: String
    @State private var selectedGender: TelefamGenderOption
    @State private var selectedCountry: TelefamCountry
    @State private var showCountryPicker = false

    init(
        profile: TelefamUserProfileDto,
        suggestedCountry: TelefamCountry?,
        palette: TelefamPalette,
        onSave: @escaping (_ displayName: String, _ username: String, _ bio: String, _ gender: String, _ countryIso: String?) -> Void,
        onSignOut: @escaping () -> Void
    ) {
        self.profile = profile
        self.suggestedCountry = suggestedCountry
        self.palette = palette
        self.onSave = onSave
        self.onSignOut = onSignOut
        _displayName = State(initialValue: profile.displayName)
        _username = State(initialValue: profile.username)
        _bio = State(initialValue: profile.bio)
        _selectedGender = State(initialValue: TelefamGenderOption.fromWire(profile.gender))
        _selectedCountry = State(
            initialValue: TelefamCountries.findByIso(profile.countryIso)
                ?? suggestedCountry
                ?? TelefamCountries.all.first!
        )
    }

    private var cleanUsername: String {
        TelefamClientProfileSanitizer.sanitizeUsernameDraft(username)
    }

    private var isUsernameValid: Bool {
        TelefamClientProfileSanitizer.isValidUsername(cleanUsername)
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    VStack(alignment: .leading, spacing: 6) {
                        Text(TelefamL10n.string("telefam_field_name"))
                            .font(.system(size: 13, weight: .semibold, design: .rounded))
                            .foregroundStyle(palette.textSecondary)
                        TextField(TelefamL10n.string("telefam_field_name"), text: $displayName)
                            .onChange(of: displayName) { newValue in
                                if newValue.unicodeScalars.count > 60 {
                                    displayName = String(newValue.prefix(60))
                                }
                            }
                            .padding(.horizontal, 14)
                            .frame(minHeight: 48)
                            .background(RoundedRectangle(cornerRadius: 14).fill(palette.inputSurface))
                            .overlay(RoundedRectangle(cornerRadius: 14).stroke(palette.dividerColor, lineWidth: 1))
                            .foregroundStyle(palette.textPrimary)
                    }

                    VStack(alignment: .leading, spacing: 6) {
                        Text(TelefamL10n.string("telefam_field_username"))
                            .font(.system(size: 13, weight: .semibold, design: .rounded))
                            .foregroundStyle(palette.textSecondary)
                        HStack(spacing: 4) {
                            Text("@")
                                .font(.system(size: 15, weight: .semibold, design: .rounded))
                                .foregroundStyle(palette.textSecondary)
                            TextField(
                                TelefamL10n.string("telefam_field_username"),
                                text: Binding(
                                    get: { cleanUsername },
                                    set: { username = TelefamClientProfileSanitizer.sanitizeUsernameDraft($0) }
                                )
                            )
                            .textInputAutocapitalization(.never)
                            .autocorrectionDisabled()
                            .foregroundStyle(palette.textPrimary)
                        }
                        .padding(.horizontal, 14)
                        .frame(minHeight: 48)
                        .background(RoundedRectangle(cornerRadius: 14).fill(palette.inputSurface))
                        .overlay(
                            RoundedRectangle(cornerRadius: 14)
                                .stroke(!cleanUsername.isEmpty && !isUsernameValid ? palette.errorText : palette.dividerColor, lineWidth: 1)
                        )

                        if !cleanUsername.isEmpty && !isUsernameValid {
                            Text(TelefamL10n.string("telefam_error_invalid_username"))
                                .font(.caption)
                                .foregroundStyle(palette.errorText)
                        }
                    }

                    VStack(alignment: .leading, spacing: 6) {
                        Text(TelefamL10n.string("telefam_field_bio"))
                            .font(.system(size: 13, weight: .semibold, design: .rounded))
                            .foregroundStyle(palette.textSecondary)
                        TextField(TelefamL10n.string("telefam_field_bio"), text: $bio, axis: .vertical)
                            .lineLimit(2...4)
                            .onChange(of: bio) { newValue in
                                if newValue.unicodeScalars.count > 160 {
                                    bio = String(newValue.prefix(160))
                                }
                            }
                            .padding(.horizontal, 14)
                            .padding(.vertical, 12)
                            .frame(minHeight: 72, alignment: .topLeading)
                            .background(RoundedRectangle(cornerRadius: 14).fill(palette.inputSurface))
                            .overlay(RoundedRectangle(cornerRadius: 14).stroke(palette.dividerColor, lineWidth: 1))
                            .foregroundStyle(palette.textPrimary)
                    }

                    VStack(alignment: .leading, spacing: 8) {
                        Text(TelefamL10n.string("telefam_field_gender"))
                            .font(.system(size: 13, weight: .semibold, design: .rounded))
                            .foregroundStyle(palette.textSecondary)
                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 8) {
                                ForEach(TelefamGenderOption.allCases) { option in
                                    let selected = option == selectedGender
                                    Button {
                                        selectedGender = option
                                    } label: {
                                        Text(TelefamL10n.string(option.localizationKey))
                                            .font(.system(size: 13, weight: .medium, design: .rounded))
                                            .foregroundStyle(selected ? .white : palette.textPrimary)
                                            .padding(.horizontal, 14)
                                            .frame(minHeight: 38)
                                            .background(
                                                Capsule()
                                                    .fill(selected ? palette.brandCrimson : palette.inputSurface)
                                            )
                                            .overlay(
                                                Capsule()
                                                    .stroke(selected ? palette.brandCrimson : palette.dividerColor, lineWidth: 1)
                                            )
                                    }
                                    .buttonStyle(.plain)
                                }
                            }
                        }
                    }

                    VStack(alignment: .leading, spacing: 6) {
                        Text(TelefamL10n.string("telefam_field_country"))
                            .font(.system(size: 13, weight: .semibold, design: .rounded))
                            .foregroundStyle(palette.textSecondary)
                        Button {
                            showCountryPicker = true
                        } label: {
                            HStack(spacing: 12) {
                                Text(selectedCountry.flagEmoji)
                                    .font(.system(size: 20))
                                Text(selectedCountry.name)
                                    .font(.system(size: 15, weight: .medium, design: .rounded))
                                    .foregroundStyle(palette.textPrimary)
                                Spacer()
                                TelefamLucideIconView(kind: .pencil, color: palette.textHint)
                                    .frame(width: 16, height: 16)
                            }
                            .padding(.horizontal, 14)
                            .frame(minHeight: 50)
                            .background(RoundedRectangle(cornerRadius: 14).fill(palette.inputSurface))
                            .overlay(RoundedRectangle(cornerRadius: 14).stroke(palette.dividerColor, lineWidth: 1))
                        }
                        .buttonStyle(.plain)
                    }

                    HStack(spacing: 12) {
                        Button {
                            dismiss()
                        } label: {
                            Text(TelefamL10n.string("telefam_cancel"))
                                .font(.system(size: 15, weight: .medium, design: .rounded))
                                .foregroundStyle(palette.textPrimary)
                                .frame(maxWidth: .infinity)
                                .frame(height: 48)
                                .overlay(Capsule().stroke(palette.dividerColor, lineWidth: 1))
                        }
                        .buttonStyle(.plain)

                        Button {
                            onSave(
                                displayName,
                                cleanUsername,
                                bio,
                                selectedGender.rawValue,
                                selectedCountry.iso2
                            )
                            dismiss()
                        } label: {
                            Text(TelefamL10n.string("telefam_save"))
                                .font(.system(size: 15, weight: .semibold, design: .rounded))
                                .foregroundStyle(.white)
                                .frame(maxWidth: .infinity)
                                .frame(height: 48)
                                .background(Capsule().fill(palette.brandCrimson.opacity(isUsernameValid ? 1.0 : 0.45)))
                        }
                        .buttonStyle(.plain)
                        .disabled(!isUsernameValid)
                    }
                    .padding(.top, 8)
                }
                .padding(20)
            }
            .background(palette.cardBackground.ignoresSafeArea())
            .navigationTitle(TelefamL10n.string("telefam_edit_profile_title"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button {
                        dismiss()
                        onSignOut()
                    } label: {
                        TelefamLucideIconView(kind: .logOut, color: palette.brandCrimson)
                            .frame(width: 18, height: 18)
                    }
                    .accessibilityLabel(TelefamL10n.string("telefam_sign_out"))
                }
                ToolbarItem(placement: .topBarTrailing) {
                    Button {
                        dismiss()
                    } label: {
                        TelefamLucideIconView(kind: .x, color: palette.textSecondary)
                            .frame(width: 18, height: 18)
                    }
                    .accessibilityLabel(TelefamL10n.string("telefam_close"))
                }
            }
            .sheet(isPresented: $showCountryPicker) {
                TelefamCountryPickerSheet(
                    selectedCountry: selectedCountry,
                    suggestedCountry: suggestedCountry,
                    palette: palette,
                    onSelect: { country in
                        selectedCountry = country
                        showCountryPicker = false
                    }
                )
            }
        }
    }
}

struct TelefamBackgroundManagerSheet: View {
    let backgroundIds: [String]
    let backgroundDataByKey: [String: Data]
    let palette: TelefamPalette
    let onPickForSlot: (Int) -> Void
    let onRemoveAt: (Int) -> Void

    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            VStack(spacing: 16) {
                HStack(spacing: 10) {
                    ForEach(0..<5, id: \.self) { slot in
                        let mediaId = slot < backgroundIds.count ? backgroundIds[slot] : nil
                        let data = mediaId.flatMap { backgroundDataByKey[$0] }
                        ZStack(alignment: .topTrailing) {
                            Button {
                                onPickForSlot(slot)
                            } label: {
                                ZStack {
                                    RoundedRectangle(cornerRadius: 12, style: .continuous)
                                        .fill(palette.inputSurface)
                                    if let data, let uiImage = UIImage(data: data) {
                                        Image(uiImage: uiImage)
                                            .resizable()
                                            .scaledToFill()
                                            .frame(height: 74)
                                            .clipped()
                                    } else if mediaId != nil {
                                        TelefamLucideIconView(kind: .camera, color: palette.brandCrimson)
                                            .frame(width: 20, height: 20)
                                    } else {
                                        TelefamLucideIconView(kind: .plus, color: palette.textHint)
                                            .frame(width: 20, height: 20)
                                    }
                                }
                                .frame(height: 74)
                                .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                            }
                            .buttonStyle(.plain)
                            .disabled(mediaId == nil && backgroundIds.count >= 5)

                            if mediaId != nil {
                                Button {
                                    onRemoveAt(slot)
                                } label: {
                                    Circle()
                                        .fill(Color.black.opacity(0.68))
                                        .frame(width: 22, height: 22)
                                        .overlay(
                                            TelefamLucideIconView(kind: .x, color: .white, lineWidth: 2.2)
                                                .frame(width: 12, height: 12)
                                        )
                                }
                                .padding(4)
                                .accessibilityLabel(TelefamL10n.string("telefam_remove"))
                            }
                        }
                        .frame(maxWidth: .infinity)
                    }
                }

                if backgroundIds.count < 5 {
                    Button {
                        onPickForSlot(backgroundIds.count)
                    } label: {
                        HStack(spacing: 8) {
                            TelefamLucideIconView(kind: .camera, color: .white)
                                .frame(width: 18, height: 18)
                            Text(TelefamL10n.string("telefam_add_photo"))
                                .font(.system(size: 15, weight: .semibold, design: .rounded))
                                .foregroundStyle(.white)
                        }
                        .frame(maxWidth: .infinity)
                        .frame(height: 48)
                        .background(Capsule().fill(palette.brandCrimson))
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(20)
            .frame(maxHeight: .infinity, alignment: .top)
            .background(palette.cardBackground.ignoresSafeArea())
            .navigationTitle("\(TelefamL10n.string("telefam_backgrounds_title")) (\(backgroundIds.count)/5)")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button {
                        dismiss()
                    } label: {
                        TelefamLucideIconView(kind: .x, color: palette.textSecondary)
                            .frame(width: 18, height: 18)
                    }
                }
            }
        }
    }
}

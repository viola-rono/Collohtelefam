import SwiftUI
import TelefamShared

struct TelefamCountryPickerSheet: View {
    let selectedCountry: TelefamCountry
    let suggestedCountry: TelefamCountry?
    let palette: TelefamPalette
    let onSelect: (TelefamCountry) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var searchQuery: String = ""

    private var filteredCountries: [TelefamCountry] {
        TelefamCountries.filter(searchQuery)
    }

    var body: some View {
        NavigationStack {
            VStack(spacing: 12) {
                HStack(spacing: 10) {
                    TelefamLucideIconView(kind: .search, color: palette.inputGreenBorder)
                        .frame(width: 17, height: 17)
                    TextField(
                        TelefamL10n.string("telefam_search_country_hint"),
                        text: $searchQuery
                    )
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
                    .foregroundStyle(palette.textPrimary)

                    if !searchQuery.isEmpty {
                        Button {
                            searchQuery = ""
                        } label: {
                            TelefamLucideIconView(kind: .x, color: palette.textHint)
                                .frame(width: 15, height: 15)
                        }
                        .accessibilityLabel(TelefamL10n.string("telefam_close"))
                    }
                }
                .padding(.horizontal, 14)
                .frame(minHeight: 48)
                .background(
                    RoundedRectangle(cornerRadius: 14, style: .continuous)
                        .fill(palette.inputSurface)
                )
                .overlay(
                    RoundedRectangle(cornerRadius: 14, style: .continuous)
                        .stroke(palette.inputGreenBorder, lineWidth: 1.2)
                )
                .padding(.horizontal, 20)

                if searchQuery.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty,
                   let suggested = suggestedCountry {
                    Button {
                        onSelect(suggested)
                        dismiss()
                    } label: {
                        HStack(spacing: 10) {
                            Text(suggested.flagEmoji)
                                .font(.system(size: 22))
                            Text(suggested.name)
                                .font(.system(size: 15, weight: .semibold))
                                .foregroundStyle(palette.textPrimary)
                                .lineLimit(1)
                            Spacer()
                            Text(suggested.dialCode)
                                .font(.system(size: 15, weight: .bold))
                                .foregroundStyle(palette.headingCrimson)
                            Text(TelefamL10n.string("telefam_suggested_country"))
                                .font(.system(size: 12.5, weight: .semibold))
                                .foregroundStyle(palette.inputGreenBorder)
                        }
                        .padding(.horizontal, 12)
                        .padding(.vertical, 10)
                        .frame(minHeight: 48)
                        .background(
                            RoundedRectangle(cornerRadius: 12, style: .continuous)
                                .fill(palette.inputSurface)
                        )
                        .overlay(
                            RoundedRectangle(cornerRadius: 12, style: .continuous)
                                .stroke(palette.inputGreenBorder.opacity(0.55), lineWidth: 1)
                        )
                    }
                    .buttonStyle(.plain)
                    .padding(.horizontal, 20)
                }

                if filteredCountries.isEmpty {
                    Spacer()
                    Text(TelefamL10n.string("telefam_no_countries_found"))
                        .font(.system(size: 15, weight: .medium))
                        .foregroundStyle(palette.textHint)
                        .padding(.vertical, 28)
                    Spacer()
                } else {
                    List(filteredCountries) { country in
                        let isSelected = country.iso2 == selectedCountry.iso2
                        Button {
                            onSelect(country)
                            dismiss()
                        } label: {
                            HStack(spacing: 12) {
                                Text(country.flagEmoji)
                                    .font(.system(size: 22))
                                Text(country.name)
                                    .font(.system(size: 15.5, weight: isSelected ? .bold : .medium))
                                    .foregroundStyle(palette.textPrimary)
                                    .lineLimit(1)
                                Spacer()
                                Text(country.dialCode)
                                    .font(.system(size: 15, weight: .bold))
                                    .foregroundStyle(isSelected ? palette.headingCrimson : palette.textSecondary)
                                if isSelected {
                                    TelefamLucideIconView(kind: .check, color: palette.inputGreenBorder, lineWidth: 2.4)
                                        .frame(width: 16, height: 16)
                                }
                            }
                            .frame(minHeight: 48)
                            .contentShape(Rectangle())
                        }
                        .buttonStyle(.plain)
                        .listRowBackground(palette.cardBackground)
                    }
                    .listStyle(.plain)
                    .scrollContentBackground(.hidden)
                }
            }
            .padding(.top, 10)
            .background(palette.cardBackground.ignoresSafeArea())
            .navigationTitle(TelefamL10n.string("telefam_select_country"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(TelefamL10n.string("telefam_close")) {
                        dismiss()
                    }
                    .foregroundStyle(palette.headingCrimson)
                }
            }
        }
    }
}

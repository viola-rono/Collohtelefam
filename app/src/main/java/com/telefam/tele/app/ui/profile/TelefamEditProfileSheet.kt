package com.telefam.tele.app.ui.profile

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.telefam.tele.app.R
import com.telefam.tele.app.data.TelefamClientProfileSanitizer
import com.telefam.tele.app.data.TelefamCountries
import com.telefam.tele.app.data.TelefamCountry
import com.telefam.tele.app.data.TelefamGenderOption
import com.telefam.tele.app.data.TelefamUserProfileDto
import com.telefam.tele.app.ui.components.TelefamCountryPickerSheet
import com.telefam.tele.app.ui.components.TelefamLucideIcons
import com.telefam.tele.app.ui.theme.LocalTelefamColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TelefamEditProfileSheet(
    profile: TelefamUserProfileDto,
    suggestedCountry: TelefamCountry?,
    onSave: (
        displayName: String,
        username: String,
        bio: String,
        gender: String,
        countryIso: String?
    ) -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalTelefamColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var displayName by remember(profile.userId, profile.displayName) {
        mutableStateOf(profile.displayName)
    }
    var username by remember(profile.userId, profile.username) {
        mutableStateOf(profile.username)
    }
    var bio by remember(profile.userId, profile.bio) {
        mutableStateOf(profile.bio)
    }
    var selectedGender by remember(profile.userId, profile.gender) {
        mutableStateOf(TelefamGenderOption.fromWire(profile.gender))
    }
    var selectedCountry by remember(profile.userId, profile.countryIso) {
        mutableStateOf(
            TelefamCountries.findByIso(profile.countryIso)
                ?: suggestedCountry
                ?: TelefamCountries.all.first()
        )
    }
    var showCountryPicker by remember { mutableStateOf(false) }

    val cleanUsername = TelefamClientProfileSanitizer.sanitizeUsernameDraft(username)
    val isUsernameValid = TelefamClientProfileSanitizer.isValidUsername(cleanUsername)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardBackground,
        contentColor = colors.textPrimary,
        modifier = Modifier.testTag("telefam_edit_profile_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.telefam_edit_profile_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            onDismiss()
                            onSignOut()
                        },
                        modifier = Modifier.testTag("edit_profile_sign_out_button")
                    ) {
                        Icon(
                            imageVector = TelefamLucideIcons.LogOut,
                            contentDescription = stringResource(R.string.telefam_sign_out),
                            tint = colors.brandCrimson
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("edit_profile_close_button")
                    ) {
                        Icon(
                            imageVector = TelefamLucideIcons.X,
                            contentDescription = stringResource(R.string.telefam_close),
                            tint = colors.textSecondary
                        )
                    }
                }
            }

            OutlinedTextField(
                value = displayName,
                onValueChange = { if (it.codePointCount(0, it.length) <= 60) displayName = it },
                label = { Text(stringResource(R.string.telefam_field_name)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.brandCrimson,
                    unfocusedBorderColor = colors.dividerColor,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_profile_name_input")
            )

            OutlinedTextField(
                value = cleanUsername,
                onValueChange = { username = TelefamClientProfileSanitizer.sanitizeUsernameDraft(it) },
                label = { Text(stringResource(R.string.telefam_field_username)) },
                prefix = { Text("@", color = colors.textSecondary) },
                singleLine = true,
                isError = cleanUsername.isNotEmpty() && !isUsernameValid,
                supportingText = if (cleanUsername.isNotEmpty() && !isUsernameValid) {
                    {
                        Text(
                            text = stringResource(R.string.telefam_error_invalid_username),
                            color = colors.errorText
                        )
                    }
                } else {
                    null
                },
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.brandCrimson,
                    unfocusedBorderColor = colors.dividerColor,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_profile_username_input")
            )

            OutlinedTextField(
                value = bio,
                onValueChange = { if (it.codePointCount(0, it.length) <= 160) bio = it },
                label = { Text(stringResource(R.string.telefam_field_bio)) },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.brandCrimson,
                    unfocusedBorderColor = colors.dividerColor,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_profile_bio_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.telefam_field_gender),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TelefamGenderOption.entries.forEach { option ->
                        val selected = option == selectedGender
                        FilterChip(
                            selected = selected,
                            onClick = { selectedGender = option },
                            label = {
                                Text(
                                    text = stringResource(genderLabelRes(option)),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.brandCrimson,
                                selectedLabelColor = Color.White,
                                containerColor = colors.inputSurface,
                                labelColor = colors.textPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = colors.dividerColor,
                                selectedBorderColor = colors.brandCrimson
                            ),
                            modifier = Modifier.testTag("gender_chip_${option.wireValue.lowercase()}")
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.telefam_field_country),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
                Surface(
                    onClick = { showCountryPicker = true },
                    shape = RoundedCornerShape(14.dp),
                    color = colors.inputSurface,
                    border = BorderStroke(1.dp, colors.dividerColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("edit_profile_country_selector")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = selectedCountry.flagEmoji, fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = selectedCountry.name,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = TelefamLucideIcons.Pencil,
                            contentDescription = stringResource(R.string.telefam_select_country),
                            tint = colors.textHint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("edit_profile_cancel_button"),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, colors.dividerColor)
                ) {
                    Text(
                        text = stringResource(R.string.telefam_cancel),
                        color = colors.textPrimary
                    )
                }

                Button(
                    enabled = isUsernameValid,
                    onClick = {
                        onSave(
                            displayName,
                            cleanUsername,
                            bio,
                            selectedGender.wireValue,
                            selectedCountry.iso2
                        )
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("edit_profile_save_button"),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.brandCrimson,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = stringResource(R.string.telefam_save),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    if (showCountryPicker) {
        TelefamCountryPickerSheet(
            selectedCountry = selectedCountry,
            suggestedCountry = suggestedCountry,
            onSelect = { country ->
                selectedCountry = country
                showCountryPicker = false
            },
            onDismiss = { showCountryPicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelefamBackgroundManagerSheet(
    backgroundIds: List<String>,
    backgroundBytesByKey: Map<String, ByteArray>,
    onAddBackground: (slotIndex: Int) -> Unit,
    onRemoveBackgroundAt: (index: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalTelefamColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardBackground,
        contentColor = colors.textPrimary,
        modifier = Modifier.testTag("telefam_background_manager_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${stringResource(R.string.telefam_backgrounds_title)} (${backgroundIds.size}/5)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = TelefamLucideIcons.X,
                        contentDescription = stringResource(R.string.telefam_close),
                        tint = colors.textSecondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                for (slot in 0 until 5) {
                    val mediaId = backgroundIds.getOrNull(slot)
                    val bytes = mediaId?.let { backgroundBytesByKey[it] }
                    val decoded = remember(mediaId, bytes) {
                        bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(72.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.inputSurface)
                            .clickable(
                                enabled = mediaId != null || backgroundIds.size < 5
                            ) {
                                onAddBackground(slot)
                            }
                            .testTag("bg_slot_$slot"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (decoded != null) {
                            Image(
                                bitmap = decoded,
                                contentDescription = stringResource(R.string.telefam_cd_cover_banner),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.65f))
                                    .clickable { onRemoveBackgroundAt(slot) }
                                    .testTag("bg_remove_$slot"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = TelefamLucideIcons.X,
                                    contentDescription = stringResource(R.string.telefam_remove),
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        } else if (mediaId != null) {
                            Icon(
                                imageVector = TelefamLucideIcons.Camera,
                                contentDescription = stringResource(R.string.telefam_cd_cover_banner),
                                tint = colors.brandCrimson,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = TelefamLucideIcons.Plus,
                                contentDescription = stringResource(R.string.telefam_add_photo),
                                tint = colors.textHint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (backgroundIds.size < 5) {
                Button(
                    onClick = { onAddBackground(backgroundIds.size) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("bg_add_photo_button"),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.brandCrimson,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = TelefamLucideIcons.Camera,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.telefam_add_photo),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

private fun genderLabelRes(option: TelefamGenderOption): Int = when (option) {
    TelefamGenderOption.UNSPECIFIED -> R.string.telefam_gender_unspecified
    TelefamGenderOption.FEMALE -> R.string.telefam_gender_female
    TelefamGenderOption.MALE -> R.string.telefam_gender_male
    TelefamGenderOption.NON_BINARY -> R.string.telefam_gender_non_binary
    TelefamGenderOption.OTHER -> R.string.telefam_gender_other
}

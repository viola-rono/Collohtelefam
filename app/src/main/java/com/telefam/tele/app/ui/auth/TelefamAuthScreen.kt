package com.telefam.tele.app.ui.auth

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.telefam.tele.app.R
import com.telefam.tele.app.data.TelefamAuthSessionResponseDto
import com.telefam.tele.app.data.TelefamCountry
import com.telefam.tele.app.data.TelefamSavedAccountSummaryDto
import com.telefam.tele.app.ui.components.TelefamBottomWave
import com.telefam.tele.app.ui.components.TelefamCountryPickerSheet
import com.telefam.tele.app.ui.components.TelefamEmeraldFrameCard
import com.telefam.tele.app.ui.components.TelefamGoogleButton
import com.telefam.tele.app.ui.components.TelefamLucideIcons
import com.telefam.tele.app.ui.components.TelefamPaperPlaneLogo
import com.telefam.tele.app.ui.components.TelefamPrimaryButton
import com.telefam.tele.app.ui.components.TelefamTopWave
import com.telefam.tele.app.ui.theme.LocalTelefamColors

@Composable
fun TelefamAuthRoute(
    viewModel: TelefamAuthViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    TelefamAuthScreen(
        uiState = uiState,
        onSelectCountry = viewModel::selectCountry,
        onPhoneChanged = viewModel::updatePhoneInput,
        onSendOtp = viewModel::sendOtp,
        onContinueWithGoogle = {
            (context as? Activity)?.let { viewModel.continueWithGoogle(it) }
        },
        onOtpChanged = viewModel::updateOtpCode,
        onVerifyOtp = viewModel::verifyOtp,
        onResendOtp = viewModel::resendOtp,
        onChangePhoneNumber = viewModel::returnToPhoneEntry,
        onSignOut = viewModel::signOut,
        onSwitchToSavedAccount = viewModel::switchToSavedAccountDirectly,
        onCancelAddAccount = viewModel::cancelAddAnotherAccount,
        onDismissAccountNotices = viewModel::dismissAccountNotices
    )
}

@Composable
fun TelefamAuthScreen(
    uiState: TelefamAuthUiState,
    onSelectCountry: (TelefamCountry) -> Unit,
    onPhoneChanged: (String) -> Unit,
    onSendOtp: () -> Unit,
    onContinueWithGoogle: () -> Unit,
    onOtpChanged: (String) -> Unit,
    onVerifyOtp: () -> Unit,
    onResendOtp: () -> Unit,
    onChangePhoneNumber: () -> Unit,
    onSignOut: () -> Unit,
    onSwitchToSavedAccount: (TelefamSavedAccountSummaryDto) -> Unit = {},
    onCancelAddAccount: () -> Unit = {},
    onDismissAccountNotices: () -> Unit = {}
) {
    val colors = LocalTelefamColors.current
    var showCountryPicker by remember { mutableStateOf(false) }

    if (uiState.step == TelefamAuthStep.OTP_ENTRY) {
        BackHandler(onBack = onChangePhoneNumber)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.canvasBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(colors.canvasBackground)
        ) {
            // Top red curved wave matching reference image
            TelefamTopWave(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .height(82.dp)
            )

            // Bottom red curved wave matching reference image
            TelefamBottomWave(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .height(126.dp)
            )

            // Main centered responsive column
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(22.dp))

                TelefamPaperPlaneLogo(
                    contentDescriptionText = stringResource(R.string.telefam_cd_logo)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = stringResource(R.string.telefam_brand_title),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 33.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = colors.headingCrimson
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = stringResource(R.string.telefam_tagline),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                ) {
                    TelefamEmeraldFrameCard(
                        shieldContentDescription = stringResource(R.string.telefam_cd_shield)
                    ) {
                        AnimatedContent(
                            targetState = uiState.step,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "telefam_auth_step_transition"
                        ) { step ->
                            when (step) {
                                TelefamAuthStep.PHONE_ENTRY -> {
                                    PhoneEntryCardBody(
                                        uiState = uiState,
                                        onOpenCountryPicker = { showCountryPicker = true },
                                        onPhoneChanged = onPhoneChanged,
                                        onSendOtp = onSendOtp,
                                        onContinueWithGoogle = onContinueWithGoogle,
                                        onSwitchToSavedAccount = onSwitchToSavedAccount,
                                        onCancelAddAccount = onCancelAddAccount,
                                        onDismissAccountNotices = onDismissAccountNotices
                                    )
                                }

                                TelefamAuthStep.OTP_ENTRY -> {
                                    OtpEntryCardBody(
                                        uiState = uiState,
                                        onOtpChanged = onOtpChanged,
                                        onVerifyOtp = onVerifyOtp,
                                        onResendOtp = onResendOtp,
                                        onChangePhoneNumber = onChangePhoneNumber
                                    )
                                }

                                TelefamAuthStep.AUTHENTICATED -> {
                                    AuthenticatedCardBody(
                                        session = uiState.session,
                                        onSignOut = onSignOut
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(100.dp))
            }
        }
    }

    if (showCountryPicker) {
        TelefamCountryPickerSheet(
            selectedCountry = uiState.selectedCountry,
            suggestedCountry = uiState.suggestedCountry,
            onSelect = onSelectCountry,
            onDismiss = { showCountryPicker = false }
        )
    }
}

@Composable
private fun PhoneEntryCardBody(
    uiState: TelefamAuthUiState,
    onOpenCountryPicker: () -> Unit,
    onPhoneChanged: (String) -> Unit,
    onSendOtp: () -> Unit,
    onContinueWithGoogle: () -> Unit,
    onSwitchToSavedAccount: (TelefamSavedAccountSummaryDto) -> Unit,
    onCancelAddAccount: () -> Unit,
    onDismissAccountNotices: () -> Unit
) {
    val colors = LocalTelefamColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (uiState.isAddingAccountMode && uiState.savedAccounts.isNotEmpty()) {
            OutlinedButton(
                onClick = onCancelAddAccount,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, colors.dividerColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .testTag("cancel_add_account_button")
            ) {
                Icon(
                    imageVector = TelefamLucideIcons.ChevronLeft,
                    contentDescription = null,
                    tint = colors.headingCrimson,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.telefam_accounts_saved_title),
                    color = colors.headingCrimson
                )
            }
        }

        if (uiState.accountDeletionScheduledUntilMs != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .clickable(onClick = onDismissAccountNotices)
                    .testTag("deletion_scheduled_banner"),
                shape = RoundedCornerShape(12.dp),
                color = colors.errorSurface
            ) {
                Text(
                    text = stringResource(R.string.telefam_account_deletion_scheduled_notice),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.errorText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
        Text(
            text = stringResource(R.string.telefam_phone_heading),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            ),
            color = colors.headingCrimson,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = stringResource(R.string.telefam_phone_subtitle),
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium
            ),
            color = colors.textSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(22.dp))

        // Combined Country Picker + Phone Number input matching reference image
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.inputSurface)
                .border(
                    width = 1.4.dp,
                    color = colors.inputGreenBorder,
                    shape = RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(
                        role = Role.DropdownList,
                        onClickLabel = stringResource(R.string.telefam_cd_country_selector),
                        onClick = onOpenCountryPicker
                    )
                    .padding(horizontal = 6.dp)
                    .testTag("country_selector_button"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = uiState.selectedCountry.flagEmoji,
                    fontSize = 21.sp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = uiState.selectedCountry.dialCode,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.textPrimary
                )
                Icon(
                    imageVector = TelefamLucideIcons.ChevronDown,
                    contentDescription = stringResource(R.string.telefam_cd_country_selector),
                    tint = colors.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Box(
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .width(1.dp)
                    .height(26.dp)
                    .background(colors.dividerColor)
            )

            BasicTextField(
                value = uiState.phoneInput,
                onValueChange = onPhoneChanged,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .padding(vertical = 14.dp)
                    .testTag("phone_number_input"),
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary
                ),
                cursorBrush = SolidColor(colors.brandCrimson),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { onSendOtp() }),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (uiState.phoneInput.isEmpty()) {
                            Text(
                                text = stringResource(R.string.telefam_phone_hint),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Normal
                                ),
                                color = colors.textHint
                            )
                        }
                        innerTextField()
                    }
                }
            )
        }

        SanitizedErrorBanner(errorMessage = uiState.errorMessage)

        Spacer(modifier = Modifier.height(18.dp))

        TelefamPrimaryButton(
            text = stringResource(R.string.telefam_send_otp),
            isLoading = uiState.isLoading,
            enabled = uiState.phoneInput.isNotEmpty(),
            testTag = "send_otp_button",
            sendIconDescription = stringResource(R.string.telefam_cd_send_icon),
            onClick = onSendOtp
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = colors.dividerColor
            )
            Text(
                text = stringResource(R.string.telefam_or),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp
                ),
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = colors.dividerColor
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        TelefamGoogleButton(
            text = stringResource(R.string.telefam_continue_google),
            isLoading = uiState.isLoading,
            googleIconDescription = stringResource(R.string.telefam_cd_google_icon),
            onClick = onContinueWithGoogle
        )

        if (uiState.savedAccounts.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = colors.dividerColor)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.telefam_accounts_saved_title),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                uiState.savedAccounts.forEach { acct ->
                    Surface(
                        onClick = { onSwitchToSavedAccount(acct) },
                        shape = RoundedCornerShape(12.dp),
                        color = colors.inputSurface,
                        border = BorderStroke(1.dp, colors.dividerColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_saved_account_${acct.userId}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = acct.displayName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "@${acct.username} • ${acct.displayIdentifier}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textHint
                                )
                            }
                            Icon(
                                imageVector = TelefamLucideIcons.ChevronRight,
                                contentDescription = null,
                                tint = colors.headingCrimson,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OtpEntryCardBody(
    uiState: TelefamAuthUiState,
    onOtpChanged: (String) -> Unit,
    onVerifyOtp: () -> Unit,
    onResendOtp: () -> Unit,
    onChangePhoneNumber: () -> Unit
) {
    val colors = LocalTelefamColors.current
    val otpFocusRequester = remember { FocusRequester() }
    val remainingFormatted = remember(uiState.cooldownRemainingSeconds) {
        TelefamAuthViewModel.formatDuration(uiState.cooldownRemainingSeconds)
    }
    val tierFormatted = remember(uiState.currentTierSeconds) {
        TelefamAuthViewModel.formatDuration(uiState.currentTierSeconds)
    }
    val canResend = uiState.cooldownRemainingSeconds <= 0L && !uiState.isLoading

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.telefam_otp_heading),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold
            ),
            color = colors.headingCrimson,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = stringResource(R.string.telefam_otp_subtitle),
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            ),
            color = colors.textSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = uiState.formattedDisplayPhone,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold
            ),
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("otp_target_phone_text")
        )

        Spacer(modifier = Modifier.height(18.dp))

        // 6 Individual Green-Bordered OTP Digit Boxes matching reference image
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { otpFocusRequester.requestFocus() }
        ) {
            val spacing = 7.dp
            val boxWidth = ((maxWidth - spacing * 5) / 6).coerceIn(38.dp, 50.dp)

            Box(contentAlignment = Alignment.Center) {
                BasicTextField(
                    value = uiState.otpCode,
                    onValueChange = onOtpChanged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .focusRequester(otpFocusRequester)
                        .testTag("otp_code_input"),
                    singleLine = true,
                    textStyle = TextStyle(color = Color.Transparent, fontSize = 1.sp),
                    cursorBrush = SolidColor(Color.Transparent),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { onVerifyOtp() }),
                    decorationBox = { _ ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(6) { index ->
                                val charAtIndex = uiState.otpCode.getOrNull(index)
                                val isFocused = uiState.otpCode.length == index
                                Box(
                                    modifier = Modifier
                                        .size(width = boxWidth, height = 52.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.inputSurface)
                                        .border(
                                            width = if (isFocused) 2.dp else 1.3.dp,
                                            color = colors.inputGreenBorder,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .testTag("otp_box_$index"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (charAtIndex != null) {
                                        Text(
                                            text = charAtIndex.toString(),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = colors.textPrimary
                                        )
                                    } else {
                                        Text(
                                            text = "\u2022",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = colors.textHint.copy(alpha = 0.45f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                )
            }
        }

        SanitizedErrorBanner(errorMessage = uiState.errorMessage)

        Spacer(modifier = Modifier.height(18.dp))

        TelefamPrimaryButton(
            text = stringResource(R.string.telefam_verify_otp),
            isLoading = uiState.isLoading,
            enabled = uiState.otpCode.length == 6,
            testTag = "verify_otp_button",
            sendIconDescription = stringResource(R.string.telefam_cd_send_icon),
            onClick = onVerifyOtp
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Line 1: "Resend code in 00:60"
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = colors.textSecondary, fontWeight = FontWeight.Medium)) {
                    append(stringResource(R.string.telefam_resend_in_prefix))
                }
                withStyle(SpanStyle(color = colors.headingCrimson, fontWeight = FontWeight.Bold)) {
                    append(remainingFormatted)
                }
            },
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("otp_cooldown_timer_text")
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Line 2: "After 01:00 you can Resend code"
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "${stringResource(R.string.telefam_after_prefix)}$tierFormatted${stringResource(R.string.telefam_you_can_prefix)}",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = colors.textSecondary
            )
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = canResend, role = Role.Button, onClick = onResendOtp)
                    .padding(horizontal = 4.dp)
                    .testTag("resend_otp_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.telefam_resend_code),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (canResend) colors.headingCrimson else colors.headingCrimson.copy(alpha = 0.55f)
                )
            }
        }

        // Line 3: "Change phone number"
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(role = Role.Button, onClick = onChangePhoneNumber)
                .padding(horizontal = 12.dp)
                .testTag("change_phone_number_button"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.telefam_change_phone),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = colors.headingCrimson
            )
        }
    }
}

@Composable
private fun AuthenticatedCardBody(
    session: TelefamAuthSessionResponseDto?,
    onSignOut: () -> Unit
) {
    val colors = LocalTelefamColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = TelefamLucideIcons.ShieldCheck,
            contentDescription = stringResource(R.string.telefam_cd_shield),
            tint = colors.inputGreenBorder,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.telefam_verified_title),
            style = MaterialTheme.typography.headlineSmall,
            color = colors.headingCrimson,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.telefam_verified_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            textAlign = TextAlign.Center
        )
        if (session != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.inputSurface,
                border = BorderStroke(1.dp, colors.inputGreenBorder.copy(alpha = 0.6f))
            ) {
                Text(
                    text = "${session.authMethod} • ${session.displayIdentifier}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("sign_out_button"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.2.dp, colors.headingCrimson),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.headingCrimson)
        ) {
            Text(
                text = stringResource(R.string.telefam_sign_out),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun SanitizedErrorBanner(errorMessage: String?) {
    val colors = LocalTelefamColors.current
    AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .testTag("auth_error_banner"),
            shape = RoundedCornerShape(10.dp),
            color = colors.errorSurface
        ) {
            Text(
                text = errorMessage.orEmpty(),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = colors.errorText,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

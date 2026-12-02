package com.telefam.tele.app.data

import android.content.Context
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.telefam.tele.app.BuildConfig
import com.telefam.tele.app.core.TelefamNativeCore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

sealed class TelefamResult<out T> {
    data class Success<T>(val data: T) : TelefamResult<T>()
    data class Failure(val error: TelefamApiFailure) : TelefamResult<Nothing>()
}

interface TelefamAuthApi {
    suspend fun sendOtp(
        phoneE164: String,
        countryIso: String,
        deviceFpHash: String
    ): TelefamResult<TelefamSendOtpResponseDto>

    suspend fun verifyOtp(
        challengeId: String,
        phoneE164: String,
        otpCode: String,
        deviceFpHash: String
    ): TelefamResult<TelefamAuthSessionResponseDto>

    suspend fun authenticateWithGoogle(
        idToken: String,
        deviceFpHash: String
    ): TelefamResult<TelefamAuthSessionResponseDto>

    suspend fun refreshSession(
        refreshToken: String,
        deviceFpHash: String
    ): TelefamResult<TelefamAuthSessionResponseDto>

    suspend fun logout(
        sessionToken: String,
        deviceFpHash: String,
        refreshToken: String? = null
    ): TelefamResult<Unit>

    suspend fun fetchProfile(
        sessionToken: String,
        deviceFpHash: String
    ): TelefamResult<TelefamUserProfileDto>

    suspend fun updateProfile(
        request: TelefamUpdateProfileRequestDto
    ): TelefamResult<TelefamUserProfileDto>

    suspend fun uploadSanitizedMedia(
        request: TelefamUploadMediaRequestDto
    ): TelefamResult<TelefamMediaUploadResponseDto>

    suspend fun downloadSanitizedMedia(
        sessionToken: String,
        deviceFpHash: String,
        mediaId: String
    ): TelefamResult<TelefamDownloadMediaResponseDto>

    suspend fun listContactsDirectory(
        request: TelefamContactsDirectoryRequestDto
    ): TelefamResult<TelefamContactsDirectoryResponseDto>

    suspend fun fetchContactProfile(
        request: TelefamViewUserProfileRequestDto
    ): TelefamResult<TelefamContactSummaryDto>

    suspend fun mutateFollow(
        request: TelefamFollowActionRequestDto
    ): TelefamResult<TelefamFollowActionResponseDto>

    suspend fun setContactNickname(
        request: TelefamSetNicknameRequestDto
    ): TelefamResult<TelefamContactSummaryDto>

    suspend fun setUserBlockState(
        request: TelefamBlockUserRequestDto
    ): TelefamResult<TelefamBlockUserResponseDto>

    suspend fun submitUserReport(
        request: TelefamReportUserRequestDto
    ): TelefamResult<TelefamReportUserResponseDto>

    suspend fun fetchPrivacySettings(
        request: TelefamGetSettingsRequestDto
    ): TelefamResult<TelefamPrivacySettingsDto>

    suspend fun updatePrivacySettings(
        request: TelefamUpdatePrivacyRequestDto
    ): TelefamResult<TelefamPrivacySettingsDto>

    suspend fun fetchAppearanceSettings(
        request: TelefamGetSettingsRequestDto
    ): TelefamResult<TelefamAppearanceSettingsDto>

    suspend fun updateAppearanceSettings(
        request: TelefamUpdateAppearanceRequestDto
    ): TelefamResult<TelefamAppearanceSettingsDto>
}

class TelefamEncryptedApiClient(
    private val context: Context,
    private val baseUrlProvider: () -> String = { BuildConfig.TELEFAM_API_BASE_URL },
    private val pskProvider: () -> ByteArray? = { resolveTransportPsk() }
) : TelefamAuthApi {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val envelopeAdapter = moshi.adapter(TelefamEncryptedEnvelopeDto::class.java)
    private val errorAdapter = moshi.adapter(TelefamServerErrorDto::class.java)

    override suspend fun sendOtp(
        phoneE164: String,
        countryIso: String,
        deviceFpHash: String
    ): TelefamResult<TelefamSendOtpResponseDto> = executeEncryptedPost(
        route = "/api/v1/auth/otp/send",
        requestObj = TelefamSendOtpRequestDto(phoneE164, countryIso, deviceFpHash),
        requestClass = TelefamSendOtpRequestDto::class.java,
        responseClass = TelefamSendOtpResponseDto::class.java,
        deviceFpHash = deviceFpHash
    )

    override suspend fun verifyOtp(
        challengeId: String,
        phoneE164: String,
        otpCode: String,
        deviceFpHash: String
    ): TelefamResult<TelefamAuthSessionResponseDto> = executeEncryptedPost(
        route = "/api/v1/auth/otp/verify",
        requestObj = TelefamVerifyOtpRequestDto(challengeId, phoneE164, otpCode, deviceFpHash),
        requestClass = TelefamVerifyOtpRequestDto::class.java,
        responseClass = TelefamAuthSessionResponseDto::class.java,
        deviceFpHash = deviceFpHash
    )

    override suspend fun authenticateWithGoogle(
        idToken: String,
        deviceFpHash: String
    ): TelefamResult<TelefamAuthSessionResponseDto> = executeEncryptedPost(
        route = "/api/v1/auth/google",
        requestObj = TelefamGoogleAuthRequestDto(idToken, deviceFpHash),
        requestClass = TelefamGoogleAuthRequestDto::class.java,
        responseClass = TelefamAuthSessionResponseDto::class.java,
        deviceFpHash = deviceFpHash
    )

    override suspend fun refreshSession(
        refreshToken: String,
        deviceFpHash: String
    ): TelefamResult<TelefamAuthSessionResponseDto> = executeEncryptedPost(
        route = "/api/v1/auth/token/refresh",
        requestObj = TelefamRefreshTokenRequestDto(refreshToken, deviceFpHash),
        requestClass = TelefamRefreshTokenRequestDto::class.java,
        responseClass = TelefamAuthSessionResponseDto::class.java,
        deviceFpHash = deviceFpHash
    )

    override suspend fun fetchProfile(
        sessionToken: String,
        deviceFpHash: String
    ): TelefamResult<TelefamUserProfileDto> = executeEncryptedPost(
        route = "/api/v1/profile/me",
        requestObj = TelefamGetProfileRequestDto(sessionToken, deviceFpHash),
        requestClass = TelefamGetProfileRequestDto::class.java,
        responseClass = TelefamUserProfileDto::class.java,
        deviceFpHash = deviceFpHash
    )

    override suspend fun updateProfile(
        request: TelefamUpdateProfileRequestDto
    ): TelefamResult<TelefamUserProfileDto> = executeEncryptedPost(
        route = "/api/v1/profile/update",
        requestObj = request,
        requestClass = TelefamUpdateProfileRequestDto::class.java,
        responseClass = TelefamUserProfileDto::class.java,
        deviceFpHash = request.deviceFingerprintHash
    )

    override suspend fun uploadSanitizedMedia(
        request: TelefamUploadMediaRequestDto
    ): TelefamResult<TelefamMediaUploadResponseDto> = executeEncryptedPost(
        route = "/api/v1/profile/media/upload",
        requestObj = request,
        requestClass = TelefamUploadMediaRequestDto::class.java,
        responseClass = TelefamMediaUploadResponseDto::class.java,
        deviceFpHash = request.deviceFingerprintHash
    )

    override suspend fun downloadSanitizedMedia(
        sessionToken: String,
        deviceFpHash: String,
        mediaId: String
    ): TelefamResult<TelefamDownloadMediaResponseDto> = executeEncryptedPost(
        route = "/api/v1/profile/media/download",
        requestObj = TelefamDownloadMediaRequestDto(sessionToken, deviceFpHash, mediaId),
        requestClass = TelefamDownloadMediaRequestDto::class.java,
        responseClass = TelefamDownloadMediaResponseDto::class.java,
        deviceFpHash = deviceFpHash
    )

    override suspend fun listContactsDirectory(
        request: TelefamContactsDirectoryRequestDto
    ): TelefamResult<TelefamContactsDirectoryResponseDto> = executeEncryptedPost(
        route = "/api/v1/contacts/list",
        requestObj = request,
        requestClass = TelefamContactsDirectoryRequestDto::class.java,
        responseClass = TelefamContactsDirectoryResponseDto::class.java,
        deviceFpHash = request.deviceFingerprintHash
    )

    override suspend fun fetchContactProfile(
        request: TelefamViewUserProfileRequestDto
    ): TelefamResult<TelefamContactSummaryDto> = executeEncryptedPost(
        route = "/api/v1/contacts/profile",
        requestObj = request,
        requestClass = TelefamViewUserProfileRequestDto::class.java,
        responseClass = TelefamContactSummaryDto::class.java,
        deviceFpHash = request.deviceFingerprintHash
    )

    override suspend fun mutateFollow(
        request: TelefamFollowActionRequestDto
    ): TelefamResult<TelefamFollowActionResponseDto> = executeEncryptedPost(
        route = "/api/v1/contacts/follow",
        requestObj = request,
        requestClass = TelefamFollowActionRequestDto::class.java,
        responseClass = TelefamFollowActionResponseDto::class.java,
        deviceFpHash = request.deviceFingerprintHash
    )

    override suspend fun setContactNickname(
        request: TelefamSetNicknameRequestDto
    ): TelefamResult<TelefamContactSummaryDto> = executeEncryptedPost(
        route = "/api/v1/contacts/nickname",
        requestObj = request,
        requestClass = TelefamSetNicknameRequestDto::class.java,
        responseClass = TelefamContactSummaryDto::class.java,
        deviceFpHash = request.deviceFingerprintHash
    )

    override suspend fun setUserBlockState(
        request: TelefamBlockUserRequestDto
    ): TelefamResult<TelefamBlockUserResponseDto> = executeEncryptedPost(
        route = "/api/v1/contacts/block",
        requestObj = request,
        requestClass = TelefamBlockUserRequestDto::class.java,
        responseClass = TelefamBlockUserResponseDto::class.java,
        deviceFpHash = request.deviceFingerprintHash
    )

    override suspend fun submitUserReport(
        request: TelefamReportUserRequestDto
    ): TelefamResult<TelefamReportUserResponseDto> = executeEncryptedPost(
        route = "/api/v1/contacts/report",
        requestObj = request,
        requestClass = TelefamReportUserRequestDto::class.java,
        responseClass = TelefamReportUserResponseDto::class.java,
        deviceFpHash = request.deviceFingerprintHash
    )

    override suspend fun fetchPrivacySettings(
        request: TelefamGetSettingsRequestDto
    ): TelefamResult<TelefamPrivacySettingsDto> = executeEncryptedPost(
        route = "/api/v1/settings/privacy/get",
        requestObj = request,
        requestClass = TelefamGetSettingsRequestDto::class.java,
        responseClass = TelefamPrivacySettingsDto::class.java,
        deviceFpHash = request.deviceFingerprintHash
    )

    override suspend fun updatePrivacySettings(
        request: TelefamUpdatePrivacyRequestDto
    ): TelefamResult<TelefamPrivacySettingsDto> = executeEncryptedPost(
        route = "/api/v1/settings/privacy/update",
        requestObj = request,
        requestClass = TelefamUpdatePrivacyRequestDto::class.java,
        responseClass = TelefamPrivacySettingsDto::class.java,
        deviceFpHash = request.deviceFingerprintHash
    )

    override suspend fun fetchAppearanceSettings(
        request: TelefamGetSettingsRequestDto
    ): TelefamResult<TelefamAppearanceSettingsDto> = executeEncryptedPost(
        route = "/api/v1/settings/appearance/get",
        requestObj = request,
        requestClass = TelefamGetSettingsRequestDto::class.java,
        responseClass = TelefamAppearanceSettingsDto::class.java,
        deviceFpHash = request.deviceFingerprintHash
    )

    override suspend fun updateAppearanceSettings(
        request: TelefamUpdateAppearanceRequestDto
    ): TelefamResult<TelefamAppearanceSettingsDto> = executeEncryptedPost(
        route = "/api/v1/settings/appearance/update",
        requestObj = request,
        requestClass = TelefamUpdateAppearanceRequestDto::class.java,
        responseClass = TelefamAppearanceSettingsDto::class.java,
        deviceFpHash = request.deviceFingerprintHash
    )

    override suspend fun logout(
        sessionToken: String,
        deviceFpHash: String,
        refreshToken: String?
    ): TelefamResult<Unit> = withContext(Dispatchers.IO) {
        val rawBaseUrl = baseUrlProvider().trim().trimEnd('/')
        val baseUrl = if (rawBaseUrl.startsWith("YOUR_")) "" else rawBaseUrl
        val psk = pskProvider()
        if (baseUrl.isBlank() || psk == null) {
            return@withContext TelefamResult.Success(Unit)
        }
        runCatching {
            val timestampMs = System.currentTimeMillis()
            val route = "/api/v1/auth/session/logout"
            val reqJson = moshi.adapter(TelefamLogoutRequestDto::class.java)
                .toJson(TelefamLogoutRequestDto(sessionToken, deviceFpHash, refreshToken))
            val encrypted = TelefamNativeCore.encryptEnvelope(
                psk32 = psk,
                aad = "$route|$timestampMs|$deviceFpHash",
                plaintext = reqJson
            )
            val env = TelefamEncryptedEnvelopeDto(
                keyId = "v1",
                nonceB64 = encrypted.nonceB64,
                ciphertextB64 = encrypted.ciphertextB64,
                tagB64 = encrypted.tagB64,
                timestampMs = timestampMs,
                deviceFingerprintHash = deviceFpHash
            )
            val request = Request.Builder()
                .url("$baseUrl$route")
                .post(envelopeAdapter.toJson(env).toRequestBody(jsonMediaType))
                .build()
            okHttp.newCall(request).execute().close()
            TelefamResult.Success(Unit)
        }.getOrElse {
            TelefamResult.Success(Unit)
        }
    }

    private suspend fun <Req, Resp> executeEncryptedPost(
        route: String,
        requestObj: Req,
        requestClass: Class<Req>,
        responseClass: Class<Resp>,
        deviceFpHash: String
    ): TelefamResult<Resp> = withContext(Dispatchers.IO) {
        if (!TelefamErrorMapper.isNetworkAvailable(context)) {
            return@withContext TelefamResult.Failure(
                TelefamApiFailure.NoInternet(TelefamErrorMapper.noInternetMessage(context))
            )
        }
        val rawBaseUrl = baseUrlProvider().trim().trimEnd('/')
        val baseUrl = if (rawBaseUrl.startsWith("YOUR_")) "" else rawBaseUrl
        val psk = pskProvider()
        if (baseUrl.isBlank() || psk == null) {
            return@withContext TelefamResult.Failure(
                TelefamApiFailure.GenericError(TelefamErrorMapper.genericErrorMessage(context))
            )
        }

        return@withContext try {
            val timestampMs = System.currentTimeMillis()
            val plaintext = moshi.adapter(requestClass).toJson(requestObj)
            val aad = "$route|$timestampMs|$deviceFpHash"
            val parts = TelefamNativeCore.encryptEnvelope(psk, aad, plaintext)
            val envelope = TelefamEncryptedEnvelopeDto(
                keyId = "v1",
                nonceB64 = parts.nonceB64,
                ciphertextB64 = parts.ciphertextB64,
                tagB64 = parts.tagB64,
                timestampMs = timestampMs,
                deviceFingerprintHash = deviceFpHash
            )
            val req = Request.Builder()
                .url("$baseUrl$route")
                .header("X-Telefam-Device-Fingerprint", deviceFpHash)
                .post(envelopeAdapter.toJson(envelope).toRequestBody(jsonMediaType))
                .build()

            okHttp.newCall(req).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val serverErr = runCatching { errorAdapter.fromJson(rawBody) }.getOrNull()
                    if (serverErr?.code == "COOLDOWN_ACTIVE" && serverErr.cooldownRemainingSeconds != null) {
                        return@withContext TelefamResult.Failure(
                            TelefamApiFailure.CooldownActive(
                                remainingSeconds = serverErr.cooldownRemainingSeconds,
                                nextCooldownSeconds = serverErr.nextCooldownSeconds ?: 60L,
                                attemptCount = serverErr.sendAttemptCount ?: 1,
                                message = TelefamErrorMapper.genericErrorMessage(context)
                            )
                        )
                    }
                    if (response.code == 401) {
                        return@withContext TelefamResult.Failure(
                            TelefamApiFailure.Unauthorized(TelefamErrorMapper.genericErrorMessage(context))
                        )
                    }
                    return@withContext TelefamResult.Failure(
                        TelefamApiFailure.GenericError(TelefamErrorMapper.genericErrorMessage(context))
                    )
                }

                val respEnv = envelopeAdapter.fromJson(rawBody)
                    ?: return@withContext TelefamResult.Failure(
                        TelefamApiFailure.GenericError(TelefamErrorMapper.genericErrorMessage(context))
                    )
                val decrypted = TelefamNativeCore.decryptEnvelope(
                    psk32 = psk,
                    nonceB64 = respEnv.nonceB64,
                    aad = "$route|response|$deviceFpHash",
                    ciphertextB64 = respEnv.ciphertextB64,
                    tagB64 = respEnv.tagB64
                ) ?: return@withContext TelefamResult.Failure(
                    TelefamApiFailure.GenericError(TelefamErrorMapper.genericErrorMessage(context))
                )

                val parsed = moshi.adapter(responseClass).fromJson(decrypted)
                    ?: return@withContext TelefamResult.Failure(
                        TelefamApiFailure.GenericError(TelefamErrorMapper.genericErrorMessage(context))
                    )
                TelefamResult.Success(parsed)
            }
        } catch (t: Throwable) {
            TelefamResult.Failure(TelefamErrorMapper.sanitizeThrowable(context, t))
        }
    }

    companion object {
        private fun resolveTransportPsk(): ByteArray? {
            val hex = BuildConfig.TELEFAM_TRANSPORT_PSK_HEX.trim()
            return if (hex.length == 64 && hex.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
                TelefamNativeCore.hexToBytes(hex)
            } else {
                null
            }
        }
    }
}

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

    suspend fun registerE2eeKeys(
        request: TelefamRegisterE2eeKeysRequestDto
    ): TelefamResult<TelefamRegisterE2eeKeysResponseDto>

    suspend fun fetchE2eeBundle(
        request: TelefamFetchE2eeBundleRequestDto
    ): TelefamResult<TelefamE2eePreKeyBundleDto>

    suspend fun saveE2eeBackup(
        request: TelefamSaveE2eeBackupRequestDto
    ): TelefamResult<TelefamE2eeBackupDto>

    suspend fun restoreE2eeBackup(
        request: TelefamRestoreE2eeBackupRequestDto
    ): TelefamResult<TelefamE2eeBackupDto>

    suspend fun listConversations(
        request: TelefamListConversationsRequestDto
    ): TelefamResult<TelefamListConversationsResponseDto>

    suspend fun listMessages(
        request: TelefamListMessagesRequestDto
    ): TelefamResult<TelefamListMessagesResponseDto>

    suspend fun sendChatMessage(
        request: TelefamSendChatMessageRequestDto
    ): TelefamResult<TelefamChatMessageWireDto>

    suspend fun markChatReceipt(
        request: TelefamChatReceiptRequestDto
    ): TelefamResult<TelefamChatReceiptResponseDto>

    suspend fun updateChatPreferences(
        request: TelefamUpdateChatPrefsRequestDto
    ): TelefamResult<TelefamChatPrefsResponseDto>

    suspend fun listChatMediaHistory(
        request: TelefamChatMediaHistoryRequestDto
    ): TelefamResult<TelefamChatMediaHistoryResponseDto>

    suspend fun queryStickerCatalog(
        request: TelefamStickerCatalogRequestDto
    ): TelefamResult<TelefamStickerCatalogResponseDto>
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

    override suspend fun registerE2eeKeys(
        request: TelefamRegisterE2eeKeysRequestDto
    ): TelefamResult<TelefamRegisterE2eeKeysResponseDto> = executeEncryptedPost(
        route = "/api/v1/e2ee/keys/register",
        requestObj = request,
        requestClass = TelefamRegisterE2eeKeysRequestDto::class.java,
        responseClass = TelefamRegisterE2eeKeysResponseDto::class.java,
        deviceFpHash = request.deviceFingerprintHash
    )

    override suspend fun fetchE2eeBundle(
        request: TelefamFetchE2eeBundleRequestDto
    ): TelefamResult<TelefamE2eePreKeyBundleDto> = executeEncryptedPost(
        route = "/api/v1/e2ee/keys/bundle",
        requestObj = request,
        requestClass = TelefamFetchE2eeBundleRequestDto::class.java,
        responseClass = TelefamE2eePreKeyBundleDto::class.java,
        deviceFpHash = request.deviceFingerprintHash
    )

    override suspend fun saveE2eeBackup(
        request: TelefamSaveE2eeBackupRequestDto
    ): TelefamResult<TelefamE2eeBackupDto> = executeEncryptedPost(
        route = "/api/v1/e2ee/backup/save",
        requestObj = request,
        requestClass = TelefamSaveE2eeBackupRequestDto::class.java,
        responseClass = TelefamE2eeBackupDto::class.java,
        deviceFpHash = request.deviceFingerprintHash
    )

    override suspend fun restoreE2eeBackup(
        request: TelefamRestoreE2eeBackupRequestDto
    ): TelefamResult<TelefamE2eeBackupDto> = executeEncryptedPost(
        route = "/api/v1/e2ee/backup/restore",
        requestObj = request,
        requestClass = TelefamRestoreE2eeBackupRequestDto::class.java,
        responseClass = TelefamE2eeBackupDto::class.java,
        deviceFpHash = request.deviceFingerprintHash
    )

    override suspend fun listConversations(
        request: TelefamListConversationsRequestDto
    ): TelefamResult<TelefamListConversationsResponseDto> = executeEncryptedPost(
        route = "/api/v1/chat/conversations/list",
        requestObj = request,
        requestClass = TelefamListConversationsRequestDto::class.java,
        responseClass = TelefamListConversationsResponseDto::class.java,
        deviceFpHash = request.deviceFingerprintHash
    )

    override suspend fun listMessages(
        request: TelefamListMessagesRequestDto
    ): TelefamResult<TelefamListMessagesResponseDto> = executeEncryptedPost(
        route = "/api/v1/chat/messages/list",
        requestObj = request,
        requestClass = TelefamListMessagesRequestDto::class.java,
        responseClass = TelefamListMessagesResponseDto::class.java,
        deviceFpHash = request.deviceFingerprintHash
    )

    override suspend fun sendChatMessage(
        request: TelefamSendChatMessageRequestDto
    ): TelefamResult<TelefamChatMessageWireDto> = executeEncryptedPost(
        route = "/api/v1/chat/messages/send",
        requestObj = request,
        requestClass = TelefamSendChatMessageRequestDto::class.java,
        responseClass = TelefamChatMessageWireDto::class.java,
        deviceFpHash = request.deviceFingerprintHash
    )

    override suspend fun markChatReceipt(
        request: TelefamChatReceiptRequestDto
    ): TelefamResult<TelefamChatReceiptResponseDto> = executeEncryptedPost(
        route = "/api/v1/chat/messages/receipt",
        requestObj = request,
        requestClass = TelefamChatReceiptRequestDto::class.java,
        responseClass = TelefamChatReceiptResponseDto::class.java,
        deviceFpHash = request.deviceFingerprintHash
    )

    override suspend fun updateChatPreferences(
        request: TelefamUpdateChatPrefsRequestDto
    ): TelefamResult<TelefamChatPrefsResponseDto> = executeEncryptedPost(
        route = "/api/v1/chat/preferences/update",
        requestObj = request,
        requestClass = TelefamUpdateChatPrefsRequestDto::class.java,
        responseClass = TelefamChatPrefsResponseDto::class.java,
        deviceFpHash = request.deviceFingerprintHash
    )

    override suspend fun listChatMediaHistory(
        request: TelefamChatMediaHistoryRequestDto
    ): TelefamResult<TelefamChatMediaHistoryResponseDto> = executeEncryptedPost(
        route = "/api/v1/chat/history/media",
        requestObj = request,
        requestClass = TelefamChatMediaHistoryRequestDto::class.java,
        responseClass = TelefamChatMediaHistoryResponseDto::class.java,
        deviceFpHash = request.deviceFingerprintHash
    )

    override suspend fun queryStickerCatalog(
        request: TelefamStickerCatalogRequestDto
    ): TelefamResult<TelefamStickerCatalogResponseDto> = executeEncryptedPost(
        route = "/api/v1/stickers/catalog",
        requestObj = request,
        requestClass = TelefamStickerCatalogRequestDto::class.java,
        responseClass = TelefamStickerCatalogResponseDto::class.java,
        deviceFpHash = request.deviceFingerprintHash
    )

    fun sharedOkHttpClient(): OkHttpClient = okHttp

    fun buildWebSocketUrl(): String? {
        val raw = baseUrlProvider().trim().trimEnd('/')
        if (raw.isBlank() || raw.startsWith("YOUR_")) return null
        val wsBase = when {
            raw.startsWith("https://", ignoreCase = true) -> "wss://" + raw.removePrefix("https://")
            raw.startsWith("http://", ignoreCase = true) -> "ws://" + raw.removePrefix("http://")
            raw.startsWith("wss://", ignoreCase = true) || raw.startsWith("ws://", ignoreCase = true) -> raw
            else -> return null
        }
        return "$wsBase/ws/v1/chat"
    }

    suspend fun downloadStickerAsset(url: String): ByteArray? = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("https://", ignoreCase = true) && !cleanUrl.startsWith("http://", ignoreCase = true)) {
            return@withContext null
        }
        if (!TelefamErrorMapper.isNetworkAvailable(context)) return@withContext null
        runCatching {
            val req = Request.Builder().url(cleanUrl).get().build()
            okHttp.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val bytes = resp.body?.bytes() ?: return@use null
                if (bytes.isEmpty() || bytes.size > 4_194_304) return@use null
                bytes
            }
        }.getOrNull()
    }

    suspend fun fetchPlainTextUrl(url: String): String? = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("https://", ignoreCase = true) && !cleanUrl.startsWith("http://", ignoreCase = true)) {
            return@withContext null
        }
        if (!TelefamErrorMapper.isNetworkAvailable(context)) return@withContext null
        runCatching {
            val req = Request.Builder().url(cleanUrl).get().build()
            okHttp.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                resp.body?.string()
            }
        }.getOrNull()
    }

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

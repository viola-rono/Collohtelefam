package com.telefam.tele.backend

import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TelefamSettingsAndAccountTest {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val psk = ByteArray(32) { (it + 7).toByte() }
    private var nowMs = 1_750_000_000_000L
    private val security = TelefamBackendSecurityEngine(
        transportPsk = psk,
        otpHmacKey = ByteArray(32) { (it + 11).toByte() },
        fieldEncryptionKey = ByteArray(32) { (it + 13).toByte() },
        clockMs = { nowMs }
    )

    @Test
    fun `enforces verified phone for CONTACTS privacy and persists tickets notifications content and policies`() = testApplication {
        nowMs = 1_750_000_000_000L
        val auditSink = InMemoryTelefamAuditSink()
        val store = TelefamAuthStoreAndRateLimiter(security, auditSink) { nowMs }
        var lastOtp = ""

        application {
            configureTelefamBackend(
                security = security,
                auditSink = auditSink,
                store = store,
                googleVerifier = object : GoogleIdTokenVerifier {
                    override suspend fun verify(idToken: String): Pair<String, String>? {
                        return when (idToken) {
                            "tok-owner" -> "google-sub-owner" to "owner@telefam.app"
                            else -> null
                        }
                    }
                },
                otpDeliveryHook = { _, otp -> lastOtp = otp }
            )
        }

        val fp = TelefamBackendSecurityEngine.sha256Hex("android-settings-dev-1")
        suspend fun callEncrypted(route: String, bodyJson: String): Pair<HttpStatusCode, String> {
            val env = encryptClientEnvelope(route, fp, nowMs, bodyJson)
            val resp = client.post(route) {
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(env))
            }
            val raw = resp.bodyAsText()
            if (resp.status == HttpStatusCode.OK) {
                val respEnv = json.decodeFromString<TelefamEncryptedEnvelope>(raw)
                return resp.status to decryptClientEnvelope("$route|response|$fp", respEnv)
            }
            return resp.status to raw
        }

        // Google sign-in creates unverified phone profile
        val (_, authRaw) = callEncrypted(
            "/api/v1/auth/google",
            json.encodeToString(TelefamGoogleAuthPayload("tok-owner", fp))
        )
        val session = json.decodeFromString<TelefamAuthSessionResponse>(authRaw)
        assertFalse(session.profile?.phoneVerified ?: true)

        // Attempt CONTACTS privacy before phone verification -> rejected
        val (failStatus, failRaw) = callEncrypted(
            "/api/v1/settings/privacy/update",
            json.encodeToString(
                TelefamUpdatePrivacyPayload(
                    sessionToken = session.sessionToken,
                    deviceFingerprintHash = fp,
                    whoCanScreenshot = "CONTACTS",
                    onlineIndicators = "ANYONE",
                    typingIndicators = "ANYONE",
                    readReceipt = true,
                    forwardMessage = "ANYONE",
                    copyMessage = "ANYONE",
                    saveMedia = "ANYONE",
                    messageRequest = true,
                    allowCalls = "CONTACTS",
                    privateAccount = true,
                    activityStatus = false,
                    whoCanSeeVideos = "CONTACTS",
                    whoCanSeeLikes = "NOBODY",
                    whoCanComment = "CONTACTS",
                    whoCanSeeFollowing = "CONTACTS",
                    whoCanMention = "NOBODY"
                )
            )
        )
        assertEquals(HttpStatusCode.Forbidden, failStatus)
        val err = json.decodeFromString<TelefamSanitizedErrorResponse>(failRaw)
        assertEquals("PHONE_VERIFICATION_REQUIRED", err.code)

        // Verify phone via OTP
        val (sendStatus, sendRaw) = callEncrypted(
            "/api/v1/account/phone/verify/send",
            json.encodeToString(TelefamPhoneVerifySendPayload(session.sessionToken, fp, "+254712340001", "KE"))
        )
        assertEquals(HttpStatusCode.OK, sendStatus)
        val challenge = json.decodeFromString<TelefamSendOtpResponse>(sendRaw)
        val (confStatus, confRaw) = callEncrypted(
            "/api/v1/account/phone/verify/confirm",
            json.encodeToString(
                TelefamPhoneVerifyConfirmPayload(session.sessionToken, fp, challenge.challengeId, "+254712340001", lastOtp)
            )
        )
        assertEquals(HttpStatusCode.OK, confStatus)
        val verifiedProfile = json.decodeFromString<TelefamUserProfileResponse>(confRaw)
        assertTrue(verifiedProfile.phoneVerified)

        // Retry CONTACTS privacy -> allowed
        val (okPrivStatus, okPrivRaw) = callEncrypted(
            "/api/v1/settings/privacy/update",
            json.encodeToString(
                TelefamUpdatePrivacyPayload(
                    sessionToken = session.sessionToken,
                    deviceFingerprintHash = fp,
                    whoCanScreenshot = "CONTACTS",
                    onlineIndicators = "CONTACTS",
                    typingIndicators = "CONTACTS",
                    readReceipt = true,
                    forwardMessage = "ANYONE",
                    copyMessage = "ANYONE",
                    saveMedia = "ANYONE",
                    messageRequest = true,
                    allowCalls = "CONTACTS",
                    privateAccount = true,
                    activityStatus = false,
                    whoCanSeeVideos = "CONTACTS",
                    whoCanSeeLikes = "NOBODY",
                    whoCanComment = "CONTACTS",
                    whoCanSeeFollowing = "CONTACTS",
                    whoCanMention = "NOBODY"
                )
            )
        )
        assertEquals(HttpStatusCode.OK, okPrivStatus)
        val privDto = json.decodeFromString<TelefamPrivacySettingsDto>(okPrivRaw)
        assertEquals("CONTACTS", privDto.whoCanComment)
        assertTrue(privDto.privateAccount)

        // Notifications, Content Prefs, Policies, Tickets, Blocked list
        val (nStatus, nRaw) = callEncrypted(
            "/api/v1/settings/notifications/update",
            json.encodeToString(
                TelefamUpdateNotificationsPayload(
                    sessionToken = session.sessionToken,
                    deviceFingerprintHash = fp,
                    pushEnabled = true,
                    messagePreviews = true,
                    emailEnabled = true,
                    smsEnabled = false,
                    activityAlerts = true,
                    soundEnabled = false
                )
            )
        )
        assertEquals(HttpStatusCode.OK, nStatus)
        assertTrue(json.decodeFromString<TelefamNotificationSettingsDto>(nRaw).emailEnabled)

        val (cStatus, cRaw) = callEncrypted(
            "/api/v1/settings/content/update",
            json.encodeToString(
                TelefamUpdateContentPrefsPayload(
                    sessionToken = session.sessionToken,
                    deviceFingerprintHash = fp,
                    suggestedContent = false,
                    preferredLanguage = "sw",
                    videoQuality = "HIGH",
                    autoplayMedia = false,
                    dataSaver = true
                )
            )
        )
        assertEquals(HttpStatusCode.OK, cStatus)
        val contentDto = json.decodeFromString<TelefamContentPreferencesDto>(cRaw)
        assertEquals("HIGH", contentDto.videoQuality)
        assertEquals("sw", contentDto.preferredLanguage)

        val (pStatus, pRaw) = callEncrypted(
            "/api/v1/settings/policies/agree",
            json.encodeToString(TelefamAgreePoliciesPayload(session.sessionToken, fp, "2026.12", "2026.12", "2026.12"))
        )
        assertEquals(HttpStatusCode.OK, pStatus)
        val policyDto = json.decodeFromString<TelefamPolicyStatusDto>(pRaw)
        assertEquals("2026.12", policyDto.tosVersion)
        assertTrue(policyDto.agreed)

        val (tSubStatus, tSubRaw) = callEncrypted(
            "/api/v1/tickets/submit",
            json.encodeToString(
                TelefamSubmitProblemTicketPayload(
                    sessionToken = session.sessionToken,
                    deviceFingerprintHash = fp,
                    category = "BUG",
                    subject = "Notification badge delay",
                    description = "Unread badge clears a couple seconds late after opening a chat."
                )
            )
        )
        assertEquals(HttpStatusCode.OK, tSubStatus)
        assertEquals("OPEN", json.decodeFromString<TelefamProblemTicketDto>(tSubRaw).status)

        val (tListStatus, tListRaw) = callEncrypted(
            "/api/v1/tickets/list",
            json.encodeToString(TelefamGetSettingsPayload(session.sessionToken, fp))
        )
        assertEquals(HttpStatusCode.OK, tListStatus)
        assertEquals(1, json.decodeFromString<TelefamListProblemTicketsResponse>(tListRaw).items.size)

        val (blkStatus, blkRaw) = callEncrypted(
            "/api/v1/contacts/blocked/list",
            json.encodeToString(TelefamGetSettingsPayload(session.sessionToken, fp))
        )
        assertEquals(HttpStatusCode.OK, blkStatus)
        assertEquals(0, json.decodeFromString<TelefamBlockedUsersResponse>(blkRaw).items.size)
    }

    @Test
    fun `deletes account with ownership verification, immediate logout, data export, 30d recovery, and purge lock`() = testApplication {
        nowMs = 1_750_000_000_000L
        val auditSink = InMemoryTelefamAuditSink()
        val store = TelefamAuthStoreAndRateLimiter(security, auditSink) { nowMs }
        var lastOtp = ""

        application {
            configureTelefamBackend(
                security = security,
                auditSink = auditSink,
                store = store,
                googleVerifier = object : GoogleIdTokenVerifier {
                    override suspend fun verify(idToken: String): Pair<String, String>? {
                        return when (idToken) {
                            "tok-google-owner" -> "sub-owner-1" to "alpha@telefam.app"
                            "tok-google-other" -> "sub-other-2" to "other@telefam.app"
                            else -> null
                        }
                    }
                },
                otpDeliveryHook = { _, otp -> lastOtp = otp }
            )
        }

        val fp = TelefamBackendSecurityEngine.sha256Hex("android-delete-dev-1")
        suspend fun callEncrypted(route: String, bodyJson: String): Pair<HttpStatusCode, String> {
            val env = encryptClientEnvelope(route, fp, nowMs, bodyJson)
            val resp = client.post(route) {
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(env))
            }
            val raw = resp.bodyAsText()
            if (resp.status == HttpStatusCode.OK) {
                val respEnv = json.decodeFromString<TelefamEncryptedEnvelope>(raw)
                return resp.status to decryptClientEnvelope("$route|response|$fp", respEnv)
            }
            return resp.status to raw
        }

        // 1. Google account deletion requires matching Google sub
        val (_, gAuthRaw) = callEncrypted(
            "/api/v1/auth/google",
            json.encodeToString(TelefamGoogleAuthPayload("tok-google-owner", fp))
        )
        val gSession = json.decodeFromString<TelefamAuthSessionResponse>(gAuthRaw)

        // Export data works before deletion
        val (expStatus, expRaw) = callEncrypted(
            "/api/v1/account/data/export",
            json.encodeToString(TelefamGetSettingsPayload(gSession.sessionToken, fp))
        )
        assertEquals(HttpStatusCode.OK, expStatus)
        val exported = json.decodeFromString<TelefamAccountDataExportDto>(expRaw)
        assertEquals(gSession.userId, exported.profile.userId)

        // Different Google account cannot delete owner's account
        val (wrongStatus, _) = callEncrypted(
            "/api/v1/account/delete/confirm",
            json.encodeToString(
                TelefamDeleteAccountConfirmPayload(
                    sessionToken = gSession.sessionToken,
                    deviceFingerprintHash = fp,
                    verificationMethod = "GOOGLE",
                    googleIdToken = "tok-google-other"
                )
            )
        )
        assertEquals(HttpStatusCode.Forbidden, wrongStatus)

        // Owner Google account schedules 30-day deletion & logs out immediately
        val (delStatus, delRaw) = callEncrypted(
            "/api/v1/account/delete/confirm",
            json.encodeToString(
                TelefamDeleteAccountConfirmPayload(
                    sessionToken = gSession.sessionToken,
                    deviceFingerprintHash = fp,
                    verificationMethod = "GOOGLE",
                    googleIdToken = "tok-google-owner"
                )
            )
        )
        assertEquals(HttpStatusCode.OK, delStatus)
        val delResp = json.decodeFromString<TelefamDeleteAccountResponse>(delRaw)
        assertEquals("PENDING_DELETION", delResp.status)
        assertEquals(nowMs + 30L * 24L * 60L * 60L * 1000L, delResp.scheduledPurgeAtEpochMs)

        // Immediate logout verification -> existing token now unauthorized
        val (afterLogoutStatus, _) = callEncrypted(
            "/api/v1/profile/me",
            json.encodeToString(TelefamGetProfilePayload(gSession.sessionToken, fp))
        )
        assertEquals(HttpStatusCode.Unauthorized, afterLogoutStatus)

        // Logging back in 5 days later recovers account automatically
        nowMs += 5L * 24 * 60 * 60 * 1000L
        val (recStatus, recRaw) = callEncrypted(
            "/api/v1/auth/google",
            json.encodeToString(TelefamGoogleAuthPayload("tok-google-owner", fp))
        )
        assertEquals(HttpStatusCode.OK, recStatus)
        val recoveredSession = json.decodeFromString<TelefamAuthSessionResponse>(recRaw)
        assertTrue(recoveredSession.recoveredFromDeletion)

        // 2. Phone-OTP account deletion & permanent purge after 30 days
        val (_, otpSendRaw) = callEncrypted(
            "/api/v1/auth/otp/send",
            json.encodeToString(TelefamSendOtpPayload("+254700001122", "KE", fp))
        )
        val loginChal = json.decodeFromString<TelefamSendOtpResponse>(otpSendRaw)
        val (_, pAuthRaw) = callEncrypted(
            "/api/v1/auth/otp/verify",
            json.encodeToString(TelefamVerifyOtpPayload(loginChal.challengeId, "+254700001122", lastOtp, fp))
        )
        val pSession = json.decodeFromString<TelefamAuthSessionResponse>(pAuthRaw)

        nowMs += 65_000L
        val (delOtpStatus, delOtpRaw) = callEncrypted(
            "/api/v1/account/delete/otp/send",
            json.encodeToString(TelefamDeleteOtpSendPayload(pSession.sessionToken, fp))
        )
        assertEquals(HttpStatusCode.OK, delOtpStatus)
        val delChal = json.decodeFromString<TelefamSendOtpResponse>(delOtpRaw)

        val (pDelStatus, _) = callEncrypted(
            "/api/v1/account/delete/confirm",
            json.encodeToString(
                TelefamDeleteAccountConfirmPayload(
                    sessionToken = pSession.sessionToken,
                    deviceFingerprintHash = fp,
                    verificationMethod = "PHONE_OTP",
                    challengeId = delChal.challengeId,
                    otpCode = lastOtp
                )
            )
        )
        assertEquals(HttpStatusCode.OK, pDelStatus)

        // Advance past 30 days -> OTP login is blocked because account is permanently purged
        nowMs += 31L * 24 * 60 * 60 * 1000L
        val (_, lateSendRaw) = callEncrypted(
            "/api/v1/auth/otp/send",
            json.encodeToString(TelefamSendOtpPayload("+254700001122", "KE", fp))
        )
        val lateChal = json.decodeFromString<TelefamSendOtpResponse>(lateSendRaw)
        val (lateVerifyStatus, _) = callEncrypted(
            "/api/v1/auth/otp/verify",
            json.encodeToString(TelefamVerifyOtpPayload(lateChal.challengeId, "+254700001122", lastOtp, fp))
        )
        assertEquals(HttpStatusCode.Forbidden, lateVerifyStatus)
    }

    private fun encryptClientEnvelope(
        route: String,
        deviceFp: String,
        tsMs: Long,
        plaintext: String
    ): TelefamEncryptedEnvelope {
        val aad = "$route|$tsMs|$deviceFp"
        val env = security.encryptEnvelope(aad, plaintext)
        return env.copy(timestampMs = tsMs, deviceFingerprintHash = deviceFp)
    }

    private fun decryptClientEnvelope(aad: String, env: TelefamEncryptedEnvelope): String {
        val nonce = Base64.getDecoder().decode(env.nonceB64)
        val ct = Base64.getDecoder().decode(env.ciphertextB64)
        val encKey = hkdf(psk, nonce, "telefam-enc-v1")
        val macKey = hkdf(psk, nonce, "telefam-mac-v1")
        val macInput = aad.toByteArray() + byteArrayOf(0x1f) + nonce + ct
        val expectedTag = hmac(macKey, macInput)
        assertEquals(Base64.getEncoder().encodeToString(expectedTag), env.tagB64)
        return String(chacha20Xor(encKey, nonce, ct), Charsets.UTF_8)
    }

    private fun hmac(key: ByteArray, data: ByteArray): ByteArray =
        Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(key, "HmacSHA256")) }.doFinal(data)

    private fun hkdf(ikm: ByteArray, salt: ByteArray, info: String): ByteArray =
        hmac(hmac(salt, ikm), info.toByteArray() + byteArrayOf(0x01))

    private fun chacha20Xor(key: ByteArray, nonce: ByteArray, input: ByteArray): ByteArray {
        val method = TelefamBackendSecurityEngine::class.java.getDeclaredMethod(
            "chacha20Xor", ByteArray::class.java, ByteArray::class.java, ByteArray::class.java
        )
        method.isAccessible = true
        return method.invoke(security, key, nonce, input) as ByteArray
    }
}

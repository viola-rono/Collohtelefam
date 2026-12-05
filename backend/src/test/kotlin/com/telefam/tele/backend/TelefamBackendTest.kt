package com.telefam.tele.backend

import io.ktor.client.plugins.websocket.WebSockets as ClientWebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.serialization.json.Json
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class TelefamBackendTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val psk = ByteArray(32) { (it + 1).toByte() }
    private var nowMs = 1_700_000_000_000L
    private val security = TelefamBackendSecurityEngine(
        transportPsk = psk,
        otpHmacKey = ByteArray(32) { (it + 2).toByte() },
        fieldEncryptionKey = ByteArray(32) { (it + 3).toByte() },
        clockMs = { nowMs }
    )

    @Test
    fun `enforces escalating cooldowns 60s 60s 120s 3600s 86400s and verifies otp`() = testApplication {
        nowMs = 1_700_000_000_000L
        val auditSink = InMemoryTelefamAuditSink()
        val store = TelefamAuthStoreAndRateLimiter(security, auditSink) { nowMs }
        var lastOtp = ""

        application {
            configureTelefamBackend(
                security = security,
                auditSink = auditSink,
                store = store,
                googleVerifier = object : GoogleIdTokenVerifier {
                    override suspend fun verify(idToken: String) = "sub-1" to "user@telefam.app"
                },
                otpDeliveryHook = { _, otp -> lastOtp = otp }
            )
        }

        val fp = TelefamBackendSecurityEngine.sha256Hex("device-1")
        suspend fun sendOtpRequest(): Pair<HttpStatusCode, String> {
            val payloadJson = json.encodeToString(TelefamSendOtpPayload("+254712345678", "KE", fp))
            val env = encryptClientEnvelope("/api/v1/auth/otp/send", fp, nowMs, payloadJson)
            val resp = client.post("/api/v1/auth/otp/send") {
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(env))
            }
            return resp.status to resp.bodyAsText()
        }

        // 1st send -> 60s cooldown
        val (s1, b1) = sendOtpRequest()
        assertEquals(HttpStatusCode.OK, s1)
        val env1 = json.decodeFromString<TelefamEncryptedEnvelope>(b1)
        val r1 = json.decodeFromString<TelefamSendOtpResponse>(decryptClientEnvelope("/api/v1/auth/otp/send|response|$fp", env1))
        assertEquals(60L, r1.cooldownSeconds)

        // Immediate resend blocked
        val (blockedStatus, blockedBody) = sendOtpRequest()
        assertEquals(HttpStatusCode.TooManyRequests, blockedStatus)
        val err = json.decodeFromString<TelefamSanitizedErrorResponse>(blockedBody)
        assertEquals("An error has occurred. Please try again.", err.message)

        // Advance 61s -> 2nd send -> 60s cooldown
        nowMs += 61_000L
        val (s2, b2) = sendOtpRequest()
        assertEquals(HttpStatusCode.OK, s2)
        val r2 = json.decodeFromString<TelefamSendOtpResponse>(
            decryptClientEnvelope("/api/v1/auth/otp/send|response|$fp", json.decodeFromString(b2))
        )
        assertEquals(60L, r2.cooldownSeconds)

        // Advance 61s -> 3rd send -> 120s (2 minutes)
        nowMs += 61_000L
        val (s3, b3) = sendOtpRequest()
        assertEquals(HttpStatusCode.OK, s3)
        val r3 = json.decodeFromString<TelefamSendOtpResponse>(
            decryptClientEnvelope("/api/v1/auth/otp/send|response|$fp", json.decodeFromString(b3))
        )
        assertEquals(120L, r3.cooldownSeconds)

        // Advance 121s -> 4th send -> 3600s (1 hour)
        nowMs += 121_000L
        val (s4, b4) = sendOtpRequest()
        assertEquals(HttpStatusCode.OK, s4)
        val r4 = json.decodeFromString<TelefamSendOtpResponse>(
            decryptClientEnvelope("/api/v1/auth/otp/send|response|$fp", json.decodeFromString(b4))
        )
        assertEquals(3600L, r4.cooldownSeconds)

        // Advance 3601s -> 5th send -> 86400s (24 hours)
        nowMs += 3601_000L
        val (s5, b5) = sendOtpRequest()
        assertEquals(HttpStatusCode.OK, s5)
        val r5 = json.decodeFromString<TelefamSendOtpResponse>(
            decryptClientEnvelope("/api/v1/auth/otp/send|response|$fp", json.decodeFromString(b5))
        )
        assertEquals(86400L, r5.cooldownSeconds)

        // Verify latest OTP
        val verifyPayload = json.encodeToString(TelefamVerifyOtpPayload(r5.challengeId, "+254712345678", lastOtp, fp))
        val verifyEnv = encryptClientEnvelope("/api/v1/auth/otp/verify", fp, nowMs, verifyPayload)
        val verifyResp = client.post("/api/v1/auth/otp/verify") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(verifyEnv))
        }
        assertEquals(HttpStatusCode.OK, verifyResp.status)
        val session = json.decodeFromString<TelefamAuthSessionResponse>(
            decryptClientEnvelope("/api/v1/auth/otp/verify|response|$fp", json.decodeFromString(verifyResp.bodyAsText()))
        )
        assertEquals("PHONE_OTP", session.authMethod)
        assertNotNull(session.sessionToken)
        assertTrue(auditSink.snapshot().any { it.action == "OTP_VERIFY_SUCCESS" })
    }

    @Test
    fun `authenticates apple sign in over encrypted envelope and records audit log`() = testApplication {
        nowMs = 1_700_000_000_000L
        val auditSink = InMemoryTelefamAuditSink()
        val store = TelefamAuthStoreAndRateLimiter(security, auditSink) { nowMs }

        application {
            configureTelefamBackend(
                security = security,
                auditSink = auditSink,
                store = store,
                googleVerifier = object : GoogleIdTokenVerifier {
                    override suspend fun verify(idToken: String): Pair<String, String>? = null
                },
                appleVerifier = object : AppleIdentityTokenVerifier {
                    override suspend fun verify(identityToken: String) =
                        if (identityToken == "valid-apple-jwt") "apple-sub-42" to "ios@telefam.app" else null
                }
            )
        }

        val fp = TelefamBackendSecurityEngine.sha256Hex("apple-device-1")
        val payload = json.encodeToString(TelefamAppleAuthPayload("valid-apple-jwt", fp))
        val env = encryptClientEnvelope("/api/v1/auth/apple", fp, nowMs, payload)

        val resp = client.post("/api/v1/auth/apple") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(env))
        }
        assertEquals(HttpStatusCode.OK, resp.status)
        val session = json.decodeFromString<TelefamAuthSessionResponse>(
            decryptClientEnvelope("/api/v1/auth/apple|response|$fp", json.decodeFromString(resp.bodyAsText()))
        )
        assertEquals("APPLE", session.authMethod)
        assertEquals("ios@telefam.app", session.displayIdentifier)
        assertNotNull(session.sessionToken)
        assertTrue(session.refreshToken.isNotBlank())
        assertTrue(auditSink.snapshot().any { it.action == "APPLE_AUTH_SUCCESS" })

        // Rotate refresh token
        val refreshPayload = json.encodeToString(TelefamRefreshTokenPayload(session.refreshToken, fp))
        val refreshEnv = encryptClientEnvelope("/api/v1/auth/token/refresh", fp, nowMs, refreshPayload)
        val refreshResp = client.post("/api/v1/auth/token/refresh") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(refreshEnv))
        }
        assertEquals(HttpStatusCode.OK, refreshResp.status)
        val rotatedSession = json.decodeFromString<TelefamAuthSessionResponse>(
            decryptClientEnvelope("/api/v1/auth/token/refresh|response|$fp", json.decodeFromString(refreshResp.bodyAsText()))
        )
        assertTrue(rotatedSession.sessionToken != session.sessionToken)
        assertTrue(rotatedSession.refreshToken != session.refreshToken)
        assertTrue(auditSink.snapshot().any { it.action == "TOKEN_REFRESH_SUCCESS" })

        // Same-device retry within 15s grace window idempotently returns the rotated session without revoking family
        nowMs += 5_000L
        val graceRetryEnv = encryptClientEnvelope("/api/v1/auth/token/refresh", fp, nowMs, refreshPayload)
        val graceRetryResp = client.post("/api/v1/auth/token/refresh") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(graceRetryEnv))
        }
        assertEquals(HttpStatusCode.OK, graceRetryResp.status)
        val graceSession = json.decodeFromString<TelefamAuthSessionResponse>(
            decryptClientEnvelope("/api/v1/auth/token/refresh|response|$fp", json.decodeFromString(graceRetryResp.bodyAsText()))
        )
        assertEquals(rotatedSession.sessionToken, graceSession.sessionToken)
        assertEquals(rotatedSession.refreshToken, graceSession.refreshToken)

        // Replay of old refresh token outside the 15s grace window triggers family revocation & 401
        nowMs += 16_000L
        val replayEnv = encryptClientEnvelope("/api/v1/auth/token/refresh", fp, nowMs, refreshPayload)
        val replayResp = client.post("/api/v1/auth/token/refresh") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(replayEnv))
        }
        assertEquals(HttpStatusCode.Unauthorized, replayResp.status)
        assertTrue(auditSink.snapshot().any { it.action == "REFRESH_TOKEN_REUSE_DETECTED" })
    }

    @Test
    fun `autogenerates phone profile, sanitizes fields, keeps unverified country untrusted, and sandboxes media uploads`() = testApplication {
        nowMs = 1_700_000_000_000L
        val auditSink = InMemoryTelefamAuditSink()
        val store = TelefamAuthStoreAndRateLimiter(security, auditSink) { nowMs }
        var lastOtp = ""

        application {
            configureTelefamBackend(
                security = security,
                auditSink = auditSink,
                store = store,
                googleVerifier = object : GoogleIdTokenVerifier {
                    override suspend fun verify(idToken: String) =
                        if (idToken == "valid-google") "google-sub-77" to "alice@telefam.app" else null
                },
                otpDeliveryHook = { _, otp -> lastOtp = otp }
            )
        }

        val fp = TelefamBackendSecurityEngine.sha256Hex("profile-device-1")
        // 1. Phone OTP user gets autogenerated Telefam User + @teleXXXX + verified phone country
        val sendEnv = encryptClientEnvelope(
            "/api/v1/auth/otp/send",
            fp,
            nowMs,
            json.encodeToString(TelefamSendOtpPayload("+254712345678", "KE", fp))
        )
        val sendResp = client.post("/api/v1/auth/otp/send") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(sendEnv))
        }
        val sendData = json.decodeFromString<TelefamSendOtpResponse>(
            decryptClientEnvelope("/api/v1/auth/otp/send|response|$fp", json.decodeFromString(sendResp.bodyAsText()))
        )
        val verifyEnv = encryptClientEnvelope(
            "/api/v1/auth/otp/verify",
            fp,
            nowMs,
            json.encodeToString(TelefamVerifyOtpPayload(sendData.challengeId, "+254712345678", lastOtp, fp))
        )
        val verifyResp = client.post("/api/v1/auth/otp/verify") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(verifyEnv))
        }
        val phoneSession = json.decodeFromString<TelefamAuthSessionResponse>(
            decryptClientEnvelope("/api/v1/auth/otp/verify|response|$fp", json.decodeFromString(verifyResp.bodyAsText()))
        )
        assertNotNull(phoneSession.profile)
        assertEquals("Telefam User", phoneSession.profile!!.displayName)
        assertTrue(phoneSession.profile!!.username.startsWith("tele"))
        assertTrue(phoneSession.profile!!.phoneVerified)
        assertEquals("KE", phoneSession.profile!!.countryIso)
        assertEquals("VERIFIED_PHONE", phoneSession.profile!!.countryTrustLevel)

        // 2. Google user edits profile with emoji name + script tags + country -> untrusted country stays UNVERIFIED
        val gEnv = encryptClientEnvelope(
            "/api/v1/auth/google",
            fp,
            nowMs,
            json.encodeToString(TelefamGoogleAuthPayload("valid-google", fp))
        )
        val gResp = client.post("/api/v1/auth/google") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(gEnv))
        }
        val googleSession = json.decodeFromString<TelefamAuthSessionResponse>(
            decryptClientEnvelope("/api/v1/auth/google|response|$fp", json.decodeFromString(gResp.bodyAsText()))
        )
        assertEquals(false, googleSession.profile!!.phoneVerified)
        assertEquals("UNVERIFIED", googleSession.profile!!.countryTrustLevel)

        val updateEnv = encryptClientEnvelope(
            "/api/v1/profile/update",
            fp,
            nowMs,
            json.encodeToString(
                TelefamUpdateProfilePayload(
                    sessionToken = googleSession.sessionToken,
                    deviceFingerprintHash = fp,
                    displayName = "<b>Collins</b> 🚀",
                    username = "@Collins_Dev",
                    bio = "<script>evil()</script>Software Developer",
                    gender = "MALE",
                    countryIso = "ke"
                )
            )
        )
        val updResp = client.post("/api/v1/profile/update") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(updateEnv))
        }
        assertEquals(HttpStatusCode.OK, updResp.status)
        val updated = json.decodeFromString<TelefamUserProfileResponse>(
            decryptClientEnvelope("/api/v1/profile/update|response|$fp", json.decodeFromString(updResp.bodyAsText()))
        )
        assertEquals("Collins 🚀", updated.displayName)
        assertEquals("collins_dev", updated.username)
        assertEquals("evil()Software Developer", updated.bio)
        assertEquals("MALE", updated.gender)
        assertEquals("KE", updated.countryIso)
        assertEquals("UNVERIFIED", updated.countryTrustLevel)

        // 3. Reject disguised HTML uploaded as .png
        val maliciousEnv = encryptClientEnvelope(
            "/api/v1/profile/media/upload",
            fp,
            nowMs,
            json.encodeToString(
                TelefamUploadMediaPayload(
                    sessionToken = googleSession.sessionToken,
                    deviceFingerprintHash = fp,
                    mediaType = "AVATAR",
                    slotIndex = 0,
                    fileExtension = "png",
                    rawBytesB64 = Base64.getEncoder().encodeToString("<html><script>alert(1)</script></html>".toByteArray())
                )
            )
        )
        val malResp = client.post("/api/v1/profile/media/upload") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(maliciousEnv))
        }
        assertEquals(HttpStatusCode.BadRequest, malResp.status)
        assertTrue(auditSink.snapshot().any { it.action == "MEDIA_UPLOAD_REJECTED" })

        // 4. Valid PNG image is decoded, stripped, re-encoded to random .jpg ID with SHA-256 fingerprint
        val img = java.awt.image.BufferedImage(64, 64, java.awt.image.BufferedImage.TYPE_INT_ARGB)
        val pngOut = java.io.ByteArrayOutputStream()
        javax.imageio.ImageIO.write(img, "png", pngOut)
        val validMediaEnv = encryptClientEnvelope(
            "/api/v1/profile/media/upload",
            fp,
            nowMs,
            json.encodeToString(
                TelefamUploadMediaPayload(
                    sessionToken = googleSession.sessionToken,
                    deviceFingerprintHash = fp,
                    mediaType = "AVATAR",
                    slotIndex = 0,
                    fileExtension = "png",
                    rawBytesB64 = Base64.getEncoder().encodeToString(pngOut.toByteArray())
                )
            )
        )
        val okMediaResp = client.post("/api/v1/profile/media/upload") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(validMediaEnv))
        }
        assertEquals(HttpStatusCode.OK, okMediaResp.status)
        val mediaRes = json.decodeFromString<TelefamMediaUploadResponse>(
            decryptClientEnvelope("/api/v1/profile/media/upload|response|$fp", json.decodeFromString(okMediaResp.bodyAsText()))
        )
        assertTrue(mediaRes.mediaId.startsWith("av_") && mediaRes.mediaId.endsWith(".jpg"))
        assertEquals(64, mediaRes.sha256Fingerprint.length)
        assertEquals(mediaRes.mediaId, mediaRes.profile.avatarMediaId)
    }

    @Test
    fun `contacts directory search, follow-friends graph, media access, block, report, and 20-per-min rate limit & bot detection work`() = testApplication {
        nowMs = 1_700_000_000_000L
        val auditSink = InMemoryTelefamAuditSink()
        val store = TelefamAuthStoreAndRateLimiter(security, auditSink) { nowMs }
        var lastOtp = ""

        application {
            configureTelefamBackend(
                security = security,
                auditSink = auditSink,
                store = store,
                googleVerifier = object : GoogleIdTokenVerifier {
                    override suspend fun verify(idToken: String): Pair<String, String>? = when (idToken) {
                        "google-a" -> "g-sub-a" to "alice@telefam.app"
                        "google-b" -> "g-sub-b" to "bob@telefam.app"
                        else -> null
                    }
                },
                otpDeliveryHook = { _, otp -> lastOtp = otp }
            )
        }

        val fpA = TelefamBackendSecurityEngine.sha256Hex("device-a")
        val fpB = TelefamBackendSecurityEngine.sha256Hex("device-b")
        val fpC = TelefamBackendSecurityEngine.sha256Hex("device-c")

        suspend fun signInGoogle(idToken: String, fp: String): TelefamAuthSessionResponse {
            val env = encryptClientEnvelope(
                "/api/v1/auth/google",
                fp,
                nowMs,
                json.encodeToString(TelefamGoogleAuthPayload(idToken, fp))
            )
            val resp = client.post("/api/v1/auth/google") {
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(env))
            }
            assertEquals(HttpStatusCode.OK, resp.status)
            return json.decodeFromString(
                decryptClientEnvelope("/api/v1/auth/google|response|$fp", json.decodeFromString(resp.bodyAsText()))
            )
        }

        val alice = signInGoogle("google-a", fpA)
        val bob = signInGoogle("google-b", fpB)

        // User C signs in via Phone OTP (+254 Kenya)
        val sendEnv = encryptClientEnvelope(
            "/api/v1/auth/otp/send",
            fpC,
            nowMs,
            json.encodeToString(TelefamSendOtpPayload("+254711000111", "KE", fpC))
        )
        val sendResp = client.post("/api/v1/auth/otp/send") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(sendEnv))
        }
        val sendData = json.decodeFromString<TelefamSendOtpResponse>(
            decryptClientEnvelope("/api/v1/auth/otp/send|response|$fpC", json.decodeFromString(sendResp.bodyAsText()))
        )
        val verifyEnv = encryptClientEnvelope(
            "/api/v1/auth/otp/verify",
            fpC,
            nowMs,
            json.encodeToString(TelefamVerifyOtpPayload(sendData.challengeId, "+254711000111", lastOtp, fpC))
        )
        val verifyResp = client.post("/api/v1/auth/otp/verify") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(verifyEnv))
        }
        val charlie = json.decodeFromString<TelefamAuthSessionResponse>(
            decryptClientEnvelope("/api/v1/auth/otp/verify|response|$fpC", json.decodeFromString(verifyResp.bodyAsText()))
        )

        // Update Bob's display name/username/country & upload an avatar
        val bobUpdateEnv = encryptClientEnvelope(
            "/api/v1/profile/update",
            fpB,
            nowMs,
            json.encodeToString(
                TelefamUpdateProfilePayload(
                    sessionToken = bob.sessionToken,
                    deviceFingerprintHash = fpB,
                    displayName = "Bob Builder",
                    username = "bob_builder",
                    bio = "Building safe apps",
                    gender = "MALE",
                    countryIso = "US"
                )
            )
        )
        assertEquals(
            HttpStatusCode.OK,
            client.post("/api/v1/profile/update") {
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(bobUpdateEnv))
            }.status
        )

        val img = java.awt.image.BufferedImage(48, 48, java.awt.image.BufferedImage.TYPE_INT_ARGB)
        val pngOut = java.io.ByteArrayOutputStream()
        javax.imageio.ImageIO.write(img, "png", pngOut)
        val bobAvatarEnv = encryptClientEnvelope(
            "/api/v1/profile/media/upload",
            fpB,
            nowMs,
            json.encodeToString(
                TelefamUploadMediaPayload(
                    sessionToken = bob.sessionToken,
                    deviceFingerprintHash = fpB,
                    mediaType = "AVATAR",
                    slotIndex = 0,
                    fileExtension = "png",
                    rawBytesB64 = Base64.getEncoder().encodeToString(pngOut.toByteArray())
                )
            )
        )
        val bobAvatarResp = client.post("/api/v1/profile/media/upload") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(bobAvatarEnv))
        }
        val bobAvatar = json.decodeFromString<TelefamMediaUploadResponse>(
            decryptClientEnvelope("/api/v1/profile/media/upload|response|$fpB", json.decodeFromString(bobAvatarResp.bodyAsText()))
        )

        // Alice lists contacts with cursor pagination (limit = 1)
        suspend fun listContacts(
            session: TelefamAuthSessionResponse,
            fp: String,
            tab: String = "ALL",
            query: String = "",
            cursor: String? = null,
            limit: Int = 20
        ): TelefamContactsDirectoryResponse {
            val env = encryptClientEnvelope(
                "/api/v1/contacts/list",
                fp,
                nowMs,
                json.encodeToString(TelefamContactsDirectoryPayload(session.sessionToken, fp, tab, null, query, cursor, limit))
            )
            val resp = client.post("/api/v1/contacts/list") {
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(env))
            }
            assertEquals(HttpStatusCode.OK, resp.status)
            return json.decodeFromString(
                decryptClientEnvelope("/api/v1/contacts/list|response|$fp", json.decodeFromString(resp.bodyAsText()))
            )
        }

        val page1 = listContacts(alice, fpA, limit = 1)
        assertEquals(1, page1.items.size)
        assertTrue(page1.hasMore)
        assertNotNull(page1.nextCursor)
        val page2 = listContacts(alice, fpA, cursor = page1.nextCursor, limit = 1)
        assertEquals(1, page2.items.size)
        assertEquals(2, page2.totalCount)

        // Search by country name ("Kenya") finds Charlie
        val kenyaMatches = listContacts(alice, fpA, query = "Kenya")
        assertEquals(1, kenyaMatches.items.size)
        assertEquals(charlie.userId, kenyaMatches.items.first().userId)

        // Alice downloads Bob's avatar (cross-user allowed when not blocked)
        val dlBobAvatarEnv = encryptClientEnvelope(
            "/api/v1/profile/media/download",
            fpA,
            nowMs,
            json.encodeToString(TelefamDownloadMediaPayload(alice.sessionToken, fpA, bobAvatar.mediaId))
        )
        assertEquals(
            HttpStatusCode.OK,
            client.post("/api/v1/profile/media/download") {
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(dlBobAvatarEnv))
            }.status
        )

        // Follow -> Follow Back -> Friends transition
        suspend fun follow(
            session: TelefamAuthSessionResponse,
            fp: String,
            targetUserId: String,
            followFlag: Boolean
        ): Pair<HttpStatusCode, String> {
            val env = encryptClientEnvelope(
                "/api/v1/contacts/follow",
                fp,
                nowMs,
                json.encodeToString(TelefamFollowActionPayload(session.sessionToken, fp, targetUserId, followFlag))
            )
            val resp = client.post("/api/v1/contacts/follow") {
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(env))
            }
            return resp.status to resp.bodyAsText()
        }

        val (fStatus1, fBody1) = follow(alice, fpA, bob.userId, true)
        assertEquals(HttpStatusCode.OK, fStatus1)
        val fRes1 = json.decodeFromString<TelefamFollowActionResponse>(
            decryptClientEnvelope("/api/v1/contacts/follow|response|$fpA", json.decodeFromString(fBody1))
        )
        assertTrue(fRes1.targetProfile.relation.followingByViewer)
        assertEquals(false, fRes1.targetProfile.relation.isFriends)
        assertEquals(1, fRes1.ownerProfile.followingCount)
        assertEquals(1, fRes1.targetProfile.followersCount)

        // Bob sees followedByTarget = true (Follow Back)
        val bobViewAliceEnv = encryptClientEnvelope(
            "/api/v1/contacts/profile",
            fpB,
            nowMs,
            json.encodeToString(TelefamViewUserProfilePayload(bob.sessionToken, fpB, alice.userId))
        )
        val bobViewAlice = json.decodeFromString<TelefamContactSummaryDto>(
            decryptClientEnvelope(
                "/api/v1/contacts/profile|response|$fpB",
                json.decodeFromString(
                    client.post("/api/v1/contacts/profile") {
                        contentType(ContentType.Application.Json)
                        setBody(json.encodeToString(bobViewAliceEnv))
                    }.bodyAsText()
                )
            )
        )
        assertTrue(bobViewAlice.relation.followedByTarget)
        assertEquals(false, bobViewAlice.relation.followingByViewer)

        // Bob follows back -> Friends!
        val (fStatus2, fBody2) = follow(bob, fpB, alice.userId, true)
        assertEquals(HttpStatusCode.OK, fStatus2)
        val fRes2 = json.decodeFromString<TelefamFollowActionResponse>(
            decryptClientEnvelope("/api/v1/contacts/follow|response|$fpB", json.decodeFromString(fBody2))
        )
        assertTrue(fRes2.targetProfile.relation.isFriends)

        // Alice sets a sanitized nickname on Bob and searches by nickname
        val nickEnv = encryptClientEnvelope(
            "/api/v1/contacts/nickname",
            fpA,
            nowMs,
            json.encodeToString(TelefamSetNicknamePayload(alice.sessionToken, fpA, bob.userId, "<b>Bestie</b> 🛠️"))
        )
        val nickResp = client.post("/api/v1/contacts/nickname") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(nickEnv))
        }
        assertEquals(HttpStatusCode.OK, nickResp.status)
        val nickProfile = json.decodeFromString<TelefamContactSummaryDto>(
            decryptClientEnvelope("/api/v1/contacts/nickname|response|$fpA", json.decodeFromString(nickResp.bodyAsText()))
        )
        assertEquals("Bestie 🛠️", nickProfile.relation.nickname)
        assertEquals(1, listContacts(alice, fpA, query = "Bestie").items.size)

        // Alice submits multi-step report against Charlie
        val reportEnv = encryptClientEnvelope(
            "/api/v1/contacts/report",
            fpA,
            nowMs,
            json.encodeToString(TelefamReportUserPayload(alice.sessionToken, fpA, charlie.userId, "spam", "<script>bad</script> Repeated links"))
        )
        val reportResp = client.post("/api/v1/contacts/report") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(reportEnv))
        }
        assertEquals(HttpStatusCode.OK, reportResp.status)
        val reportResult = json.decodeFromString<TelefamReportUserResponse>(
            decryptClientEnvelope("/api/v1/contacts/report|response|$fpA", json.decodeFromString(reportResp.bodyAsText()))
        )
        assertEquals("SUBMITTED", reportResult.status)

        // Alice blocks Bob -> Bob vanishes from directory and media download is denied
        val blockEnv = encryptClientEnvelope(
            "/api/v1/contacts/block",
            fpA,
            nowMs,
            json.encodeToString(TelefamBlockUserPayload(alice.sessionToken, fpA, bob.userId, true))
        )
        val blockResp = client.post("/api/v1/contacts/block") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(blockEnv))
        }
        assertEquals(HttpStatusCode.OK, blockResp.status)
        val afterBlockList = listContacts(alice, fpA)
        assertEquals(1, afterBlockList.items.size)
        assertEquals(charlie.userId, afterBlockList.items.first().userId)

        val blockedMediaEnv = encryptClientEnvelope(
            "/api/v1/profile/media/download",
            fpA,
            nowMs,
            json.encodeToString(TelefamDownloadMediaPayload(alice.sessionToken, fpA, bobAvatar.mediaId))
        )
        assertEquals(
            HttpStatusCode.NotFound,
            client.post("/api/v1/profile/media/download") {
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(blockedMediaEnv))
            }.status
        )

        // Bot detection + 20/min follow rate limit enforcement with sanitized error
        var hitSanitizedLimit = false
        for (i in 1..25) {
            nowMs += 400L // avoid immediate 250ms trigger first, then hit churn/20-per-min
            val (st, body) = follow(alice, fpA, charlie.userId, i % 2 == 1)
            if (st == HttpStatusCode.TooManyRequests) {
                val err = json.decodeFromString<TelefamSanitizedErrorResponse>(body)
                assertEquals("An error has occurred. Please try again.", err.message)
                hitSanitizedLimit = true
                break
            }
        }
        assertTrue(hitSanitizedLimit)
        assertTrue(auditSink.snapshot().any { it.action == "SOCIAL_BOT_DETECTED" || it.action == "FOLLOW_RATE_LIMITED" })
    }

    @Test
    fun `privacy and appearance settings validate server side and persist`() = testApplication {
        nowMs = 1_700_000_000_000L
        val auditSink = InMemoryTelefamAuditSink()
        val store = TelefamAuthStoreAndRateLimiter(security, auditSink) { nowMs }
        application {
            configureTelefamBackend(
                security = security,
                auditSink = auditSink,
                store = store,
                googleVerifier = object : GoogleIdTokenVerifier {
                    override suspend fun verify(idToken: String): Pair<String, String> = "sub_priv_1" to "priv@telefam.test"
                },
                appleVerifier = object : AppleIdentityTokenVerifier {
                    override suspend fun verify(identityToken: String): Pair<String, String>? = null
                }
            )
        }

        val fp = "e".repeat(64)
        val authEnv = encryptClientEnvelope(
            "/api/v1/auth/google",
            fp,
            nowMs,
            json.encodeToString(TelefamGoogleAuthPayload("tok_priv", fp))
        )
        val authResp = client.post("/api/v1/auth/google") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(authEnv))
        }
        val session = json.decodeFromString<TelefamAuthSessionResponse>(
            decryptClientEnvelope("/api/v1/auth/google|response|$fp", json.decodeFromString(authResp.bodyAsText()))
        )

        // Default privacy fetch
        val getPrivEnv = encryptClientEnvelope(
            "/api/v1/settings/privacy/get",
            fp,
            nowMs,
            json.encodeToString(TelefamGetSettingsPayload(session.sessionToken, fp))
        )
        val getPrivResp = client.post("/api/v1/settings/privacy/get") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(getPrivEnv))
        }
        assertEquals(HttpStatusCode.OK, getPrivResp.status)
        val defaultPriv = json.decodeFromString<TelefamPrivacySettingsDto>(
            decryptClientEnvelope("/api/v1/settings/privacy/get|response|$fp", json.decodeFromString(getPrivResp.bodyAsText()))
        )
        assertEquals("ANYONE", defaultPriv.whoCanScreenshot)
        assertTrue(defaultPriv.readReceipt)
        assertTrue(defaultPriv.messageRequest)

        // Tampered audience rejected with sanitized generic error
        val badPrivEnv = encryptClientEnvelope(
            "/api/v1/settings/privacy/update",
            fp,
            nowMs,
            json.encodeToString(
                TelefamUpdatePrivacyPayload(
                    sessionToken = session.sessionToken,
                    deviceFingerprintHash = fp,
                    whoCanScreenshot = "HACKER_MODE",
                    onlineIndicators = "NOBODY",
                    typingIndicators = "ANYONE",
                    readReceipt = false,
                    forwardMessage = "NOBODY",
                    copyMessage = "NOBODY",
                    saveMedia = "NOBODY",
                    messageRequest = false,
                    allowCalls = "NOBODY"
                )
            )
        )
        val badPrivResp = client.post("/api/v1/settings/privacy/update") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(badPrivEnv))
        }
        assertEquals(HttpStatusCode.BadRequest, badPrivResp.status)
        assertEquals(
            "An error has occurred. Please try again.",
            json.decodeFromString<TelefamSanitizedErrorResponse>(badPrivResp.bodyAsText()).message
        )

        // Valid privacy update persists
        val goodPrivEnv = encryptClientEnvelope(
            "/api/v1/settings/privacy/update",
            fp,
            nowMs,
            json.encodeToString(
                TelefamUpdatePrivacyPayload(
                    sessionToken = session.sessionToken,
                    deviceFingerprintHash = fp,
                    whoCanScreenshot = "nobody",
                    onlineIndicators = "NOBODY",
                    typingIndicators = "ANYONE",
                    readReceipt = false,
                    forwardMessage = "NOBODY",
                    copyMessage = "NOBODY",
                    saveMedia = "NOBODY",
                    messageRequest = false,
                    allowCalls = "NOBODY"
                )
            )
        )
        val goodPrivResp = client.post("/api/v1/settings/privacy/update") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(goodPrivEnv))
        }
        assertEquals(HttpStatusCode.OK, goodPrivResp.status)
        val savedPriv = json.decodeFromString<TelefamPrivacySettingsDto>(
            decryptClientEnvelope("/api/v1/settings/privacy/update|response|$fp", json.decodeFromString(goodPrivResp.bodyAsText()))
        )
        assertEquals("NOBODY", savedPriv.whoCanScreenshot)
        assertEquals("NOBODY", savedPriv.allowCalls)
        assertEquals(false, savedPriv.readReceipt)
        assertEquals(false, savedPriv.messageRequest)

        // Invalid theme/bubble rejected, valid theme/bubble accepted
        val badAppearEnv = encryptClientEnvelope(
            "/api/v1/settings/appearance/update",
            fp,
            nowMs,
            json.encodeToString(TelefamUpdateAppearancePayload(session.sessionToken, fp, "evil_theme", "crimson_classic"))
        )
        assertEquals(
            HttpStatusCode.BadRequest,
            client.post("/api/v1/settings/appearance/update") {
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(badAppearEnv))
            }.status
        )

        val goodAppearEnv = encryptClientEnvelope(
            "/api/v1/settings/appearance/update",
            fp,
            nowMs,
            json.encodeToString(TelefamUpdateAppearancePayload(session.sessionToken, fp, "arch_vaulted_stair", "aurora_teal"))
        )
        val goodAppearResp = client.post("/api/v1/settings/appearance/update") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(goodAppearEnv))
        }
        assertEquals(HttpStatusCode.OK, goodAppearResp.status)
        val savedAppear = json.decodeFromString<TelefamAppearanceSettingsDto>(
            decryptClientEnvelope("/api/v1/settings/appearance/update|response|$fp", json.decodeFromString(goodAppearResp.bodyAsText()))
        )
        assertEquals("arch_vaulted_stair", savedAppear.themeId)
        assertEquals("aurora_teal", savedAppear.bubbleColorId)
    }

    @Test
    fun `e2ee key exchange, zero-knowledge backup, chat messaging, disappearing preferences, stickers, and websocket live push work`() = testApplication {
        nowMs = 1_700_000_000_000L
        val auditSink = InMemoryTelefamAuditSink()
        val store = TelefamAuthStoreAndRateLimiter(security, auditSink) { nowMs }
        val stickerSvc = TelefamStickerCatalogService(clockMs = { nowMs }, remoteFetcher = { null })
        application {
            configureTelefamBackend(
                security = security,
                auditSink = auditSink,
                store = store,
                stickerCatalogService = stickerSvc,
                googleVerifier = object : GoogleIdTokenVerifier {
                    override suspend fun verify(idToken: String): Pair<String, String>? = when (idToken) {
                        "tok_alice" -> "sub_chat_alice" to "alice_chat@telefam.test"
                        "tok_bob" -> "sub_chat_bob" to "bob_chat@telefam.test"
                        else -> null
                    }
                },
                appleVerifier = object : AppleIdentityTokenVerifier {
                    override suspend fun verify(identityToken: String): Pair<String, String>? = null
                }
            )
        }

        val fpAlice = "a".repeat(64)
        val fpBob = "b".repeat(64)

        suspend fun signIn(tok: String, fp: String): TelefamAuthSessionResponse {
            val env = encryptClientEnvelope("/api/v1/auth/google", fp, nowMs, json.encodeToString(TelefamGoogleAuthPayload(tok, fp)))
            val resp = client.post("/api/v1/auth/google") {
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(env))
            }
            assertEquals(HttpStatusCode.OK, resp.status)
            return json.decodeFromString(decryptClientEnvelope("/api/v1/auth/google|response|$fp", json.decodeFromString(resp.bodyAsText())))
        }

        val alice = signIn("tok_alice", fpAlice)
        val bob = signIn("tok_bob", fpBob)

        // Register Bob's Signal prekey bundle + 2 one-time prekeys
        val regEnv = encryptClientEnvelope(
            "/api/v1/e2ee/keys/register",
            fpBob,
            nowMs,
            json.encodeToString(
                TelefamRegisterE2eeKeysPayload(
                    sessionToken = bob.sessionToken,
                    deviceFingerprintHash = fpBob,
                    registrationId = 14421,
                    deviceId = 1,
                    identityKeyB64 = "BOB_ID_KEY",
                    signedPreKeyId = 7,
                    signedPreKeyB64 = "BOB_SPK",
                    signedPreKeySignatureB64 = "BOB_SPK_SIG",
                    kyberPreKeyId = 9,
                    kyberPreKeyB64 = "BOB_KYBER",
                    kyberPreKeySignatureB64 = "BOB_KYBER_SIG",
                    oneTimePreKeys = listOf(TelefamPreKeyDto(101, "OTPK_101"), TelefamPreKeyDto(102, "OTPK_102"))
                )
            )
        )
        val regResp = client.post("/api/v1/e2ee/keys/register") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(regEnv))
        }
        assertEquals(HttpStatusCode.OK, regResp.status)
        val regDto = json.decodeFromString<TelefamRegisterE2eeKeysResponse>(
            decryptClientEnvelope("/api/v1/e2ee/keys/register|response|$fpBob", json.decodeFromString(regResp.bodyAsText()))
        )
        assertTrue(regDto.registered)
        assertEquals(2, regDto.remainingPreKeys)

        // Alice fetches Bob's bundle -> pops OTPK_101 atomically
        val bundleEnv = encryptClientEnvelope(
            "/api/v1/e2ee/keys/bundle",
            fpAlice,
            nowMs,
            json.encodeToString(TelefamFetchE2eeBundlePayload(alice.sessionToken, fpAlice, bob.userId))
        )
        val bundleResp = client.post("/api/v1/e2ee/keys/bundle") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(bundleEnv))
        }
        assertEquals(HttpStatusCode.OK, bundleResp.status)
        val bundle = json.decodeFromString<TelefamE2eePreKeyBundleDto>(
            decryptClientEnvelope("/api/v1/e2ee/keys/bundle|response|$fpAlice", json.decodeFromString(bundleResp.bodyAsText()))
        )
        assertEquals("BOB_ID_KEY", bundle.identityKeyB64)
        assertEquals(101, bundle.oneTimePreKeyId)

        // Bob saves & restores encrypted key backup (for reinstall/phone swap)
        val saveBkpEnv = encryptClientEnvelope(
            "/api/v1/e2ee/backup/save",
            fpBob,
            nowMs,
            json.encodeToString(
                TelefamSaveE2eeBackupPayload(
                    sessionToken = bob.sessionToken,
                    deviceFingerprintHash = fpBob,
                    wrappedPayloadB64 = "WRAPPED_KEYS_CIPHER",
                    nonceB64 = "NONCE12B",
                    tagB64 = "TAG32B",
                    saltB64 = "SALT16B",
                    kdfIterations = 12000
                )
            )
        )
        assertEquals(
            HttpStatusCode.OK,
            client.post("/api/v1/e2ee/backup/save") {
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(saveBkpEnv))
            }.status
        )
        val restBkpEnv = encryptClientEnvelope(
            "/api/v1/e2ee/backup/restore",
            fpBob,
            nowMs,
            json.encodeToString(TelefamRestoreE2eeBackupPayload(bob.sessionToken, fpBob))
        )
        val restBkpResp = client.post("/api/v1/e2ee/backup/restore") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(restBkpEnv))
        }
        val restored = json.decodeFromString<TelefamE2eeBackupDto>(
            decryptClientEnvelope("/api/v1/e2ee/backup/restore|response|$fpBob", json.decodeFromString(restBkpResp.bodyAsText()))
        )
        assertTrue(restored.exists)
        assertEquals("WRAPPED_KEYS_CIPHER", restored.wrappedPayloadB64)

        // Bob connects to WebSocket and receives live message pushed when Alice sends
        val wsClient = createClient {
            install(ClientWebSockets)
        }
        wsClient.webSocket("/ws/v1/chat") {
            send(Frame.Text(json.encodeToString(TelefamWsAuthHello(sessionToken = bob.sessionToken, deviceFingerprintHash = fpBob))))
            val authOk = json.decodeFromString<TelefamWsServerEvent>((incoming.receive() as Frame.Text).readText())
            assertEquals("AUTH_OK", authOk.eventType)

            // Alice sends encrypted Signal message via REST
            val sendMsgEnv = encryptClientEnvelope(
                "/api/v1/chat/messages/send",
                fpAlice,
                nowMs,
                json.encodeToString(
                    TelefamSendChatMessagePayload(
                        sessionToken = alice.sessionToken,
                        deviceFingerprintHash = fpAlice,
                        clientMessageId = "msg-uuid-1",
                        recipientUserId = bob.userId,
                        ciphertextType = 3,
                        ciphertextB64 = "SIGNAL_CIPHER_1",
                        contentKind = "TEXT"
                    )
                )
            )
            val sendResp = client.post("/api/v1/chat/messages/send") {
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(sendMsgEnv))
            }
            assertEquals(HttpStatusCode.OK, sendResp.status)

            val wsEvent = json.decodeFromString<TelefamWsServerEvent>((incoming.receive() as Frame.Text).readText())
            assertEquals("MESSAGE", wsEvent.eventType)
            assertEquals("msg-uuid-1", wsEvent.message?.messageId)
            assertEquals("SIGNAL_CIPHER_1", wsEvent.message?.ciphertextB64)
        }

        // Conversation list, disappearing messages TTL (24h), and sticker catalog search/pagination
        val convsEnv = encryptClientEnvelope(
            "/api/v1/chat/conversations/list",
            fpBob,
            nowMs,
            json.encodeToString(TelefamListConversationsPayload(bob.sessionToken, fpBob))
        )
        val convs = json.decodeFromString<TelefamListConversationsResponse>(
            decryptClientEnvelope(
                "/api/v1/chat/conversations/list|response|$fpBob",
                json.decodeFromString(
                    client.post("/api/v1/chat/conversations/list") {
                        contentType(ContentType.Application.Json)
                        setBody(json.encodeToString(convsEnv))
                    }.bodyAsText()
                )
            )
        )
        assertEquals(1, convs.items.size)
        assertEquals(1, convs.items.first().unreadCount)

        // Update disappearing messages to 24h & mute for 1h
        val prefsEnv = encryptClientEnvelope(
            "/api/v1/chat/preferences/update",
            fpBob,
            nowMs,
            json.encodeToString(
                TelefamUpdateChatPrefsPayload(
                    sessionToken = bob.sessionToken,
                    deviceFingerprintHash = fpBob,
                    peerUserId = alice.userId,
                    muteDurationSeconds = 3600L,
                    disappearingTtlSeconds = 86400L
                )
            )
        )
        val prefsResp = json.decodeFromString<TelefamChatPrefsResponse>(
            decryptClientEnvelope(
                "/api/v1/chat/preferences/update|response|$fpBob",
                json.decodeFromString(
                    client.post("/api/v1/chat/preferences/update") {
                        contentType(ContentType.Application.Json)
                        setBody(json.encodeToString(prefsEnv))
                    }.bodyAsText()
                )
            )
        )
        assertEquals(86400L, prefsResp.disappearingTtlSeconds)
        assertTrue(prefsResp.mutedUntilEpochMs > nowMs)

        // Query Stickers catalog with category + pagination + search
        val stickersEnv = encryptClientEnvelope(
            "/api/v1/stickers/catalog",
            fpAlice,
            nowMs,
            json.encodeToString(TelefamStickerCatalogPayload(alice.sessionToken, fpAlice, category = "STICKER", query = "fox", limit = 10))
        )
        val stickersResp = json.decodeFromString<TelefamStickerCatalogResponse>(
            decryptClientEnvelope(
                "/api/v1/stickers/catalog|response|$fpAlice",
                json.decodeFromString(
                    client.post("/api/v1/stickers/catalog") {
                        contentType(ContentType.Application.Json)
                        setBody(json.encodeToString(stickersEnv))
                    }.bodyAsText()
                )
            )
        )
        assertTrue(
            stickersResp.items.any {
                (it.stickerId.contains("fox") || it.title.contains("Fox", ignoreCase = true)) &&
                    it.transparentBg &&
                    it.animated
            }
        )
    }

    @Test
    fun `sticker catalog service queries real klipdrop search schema across stickers gifs clips and emojis`() = kotlinx.coroutines.test.runTest {
        val fetchedUrls = mutableListOf<String>()
        val service = TelefamStickerCatalogService(
            atlasBaseUrl = "https://open-mood-sticker-atlas.lovable.app",
            remoteFetcher = { url ->
                fetchedUrls.add(url)
                when {
                    url.contains("type=stickers") -> """
                        {"type":"stickers","q":"happy","page":1,"has_next":true,"items":[{"id":"st1","title":"Happy Penguin Sticker","type":"stickers","preview":"https://static.klipy.com/p1.webp","download":"https://static.klipy.com/d1.gif","ext":"gif","width":300,"height":300}]}
                    """.trimIndent()
                    url.contains("type=clips") -> """
                        {"type":"clips","q":null,"page":1,"has_next":false,"items":[{"id":"cl1","title":"Congrats Clip","type":"clips","preview":"https://static.klipy.com/c1.webp","download":"https://static.klipy.com/c1.mp4","ext":"mp4","width":832,"height":448}]}
                    """.trimIndent()
                    else -> null
                }
            }
        )

        val stickers = service.queryCatalog("STICKER", "happy", cursorRaw = "1", limitRaw = 24)
        assertTrue(fetchedUrls.any { it.contains("/api/public/search?type=stickers&q=happy&page=1&per_page=24") })
        assertEquals(1, stickers.items.size)
        assertEquals("https://static.klipy.com/d1.gif", stickers.items.first().mediaUrl)
        assertEquals("https://static.klipy.com/p1.webp", stickers.items.first().previewUrl)
        assertEquals("2", stickers.nextCursor)
        assertTrue(stickers.hasMore)

        // Clips must map mediaUrl to animated .webp preview instead of .mp4 video
        val clips = service.queryCatalog("CLIP", "", cursorRaw = null, limitRaw = 24)
        assertEquals(1, clips.items.size)
        assertEquals("CLIP", clips.items.first().category)
        assertEquals("https://static.klipy.com/c1.webp", clips.items.first().mediaUrl)
    }

    @Test
    fun `sliding window velocity assessment permits normal sustained activity and resets every minute`() {
        nowMs = 1_700_000_000_000L
        val auditSink = InMemoryTelefamAuditSink()
        val store = TelefamAuthStoreAndRateLimiter(security, auditSink) { nowMs }
        val fp = TelefamBackendSecurityEngine.sha256Hex("legit-active-device")

        // 100 requests in minute 0 stays riskScore = 0 (well below 180/min threshold)
        repeat(100) {
            val assessment = store.assessFingerprints("198.51.100.10", fp)
            assertEquals(0, assessment.riskScore)
            assertEquals(false, assessment.isBlocked)
        }

        // Advance 61 seconds into next minute bucket; cumulative lifetime total > 180 does NOT trigger false blocks
        nowMs += 61_000L
        repeat(100) {
            val assessment = store.assessFingerprints("198.51.100.10", fp)
            assertEquals(0, assessment.riskScore)
            assertEquals(false, assessment.isBlocked)
        }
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

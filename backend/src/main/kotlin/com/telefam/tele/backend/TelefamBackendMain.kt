package com.telefam.tele.backend

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation as ClientContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.defaultheaders.DefaultHeaders
import io.ktor.server.plugins.forwardedheaders.XForwardedHeaders
import io.ktor.server.plugins.origin
import io.ktor.server.plugins.ratelimit.RateLimit
import io.ktor.server.plugins.ratelimit.RateLimitName
import io.ktor.server.plugins.ratelimit.rateLimit
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.receive
import io.ktor.server.response.ApplicationSendPipeline
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import io.ktor.server.websocket.DefaultWebSocketServerSession
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.pingPeriod
import io.ktor.server.websocket.timeout
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.CloseReason
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readText
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@Serializable
private data class GoogleTokenInfo(
    val sub: String? = null,
    val email: String? = null,
    val aud: String? = null,
    val email_verified: String? = null
)

interface GoogleIdTokenVerifier {
    suspend fun verify(idToken: String): Pair<String, String>?
}

class RemoteGoogleIdTokenVerifier(
    private val expectedClientId: String = System.getenv("GOOGLE_WEB_CLIENT_ID").orEmpty()
) : GoogleIdTokenVerifier {
    private val client = HttpClient(CIO) {
        install(ClientContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    override suspend fun verify(idToken: String): Pair<String, String>? {
        if (idToken.isBlank()) return null
        val info: GoogleTokenInfo = runCatching {
            client.get("https://oauth2.googleapis.com/tokeninfo") {
                parameter("id_token", idToken)
            }.body<GoogleTokenInfo>()
        }.getOrNull() ?: return null

        val sub = info.sub ?: return null
        val email = info.email ?: return null
        if (info.email_verified != "true") return null
        if (expectedClientId.isNotBlank() && info.aud != expectedClientId) return null
        return sub to email
    }
}

@Serializable
private data class AppleJwksResponse(val keys: List<AppleJwk> = emptyList())

@Serializable
private data class AppleJwk(
    val kid: String = "",
    val n: String = "",
    val e: String = "",
    val kty: String = ""
)

@Serializable
private data class AppleJwtHeader(val kid: String? = null, val alg: String? = null)

@Serializable
private data class AppleJwtClaims(
    val iss: String? = null,
    val aud: String? = null,
    val sub: String? = null,
    val email: String? = null,
    val exp: Long? = null
)

interface AppleIdentityTokenVerifier {
    suspend fun verify(identityToken: String): Pair<String, String>?
}

class RemoteAppleIdentityTokenVerifier(
    private val expectedBundleId: String = System.getenv("APPLE_BUNDLE_ID") ?: "com.telefam.tele.app"
) : AppleIdentityTokenVerifier {
    private val json = Json { ignoreUnknownKeys = true }
    private val client = HttpClient(CIO) {
        install(ClientContentNegotiation) { json(json) }
    }

    override suspend fun verify(identityToken: String): Pair<String, String>? {
        val parts = identityToken.split('.')
        if (parts.size != 3) return null
        val headerJson = runCatching { String(java.util.Base64.getUrlDecoder().decode(parts[0])) }.getOrNull() ?: return null
        val claimsJson = runCatching { String(java.util.Base64.getUrlDecoder().decode(parts[1])) }.getOrNull() ?: return null
        val signatureBytes = runCatching { java.util.Base64.getUrlDecoder().decode(parts[2]) }.getOrNull() ?: return null

        val header = runCatching { json.decodeFromString<AppleJwtHeader>(headerJson) }.getOrNull() ?: return null
        val claims = runCatching { json.decodeFromString<AppleJwtClaims>(claimsJson) }.getOrNull() ?: return null
        if (header.alg != "RS256" || header.kid.isNullOrBlank()) return null
        if (claims.iss != "https://appleid.apple.com") return null
        if (claims.aud != expectedBundleId) return null
        val expSec = claims.exp ?: return null
        if (System.currentTimeMillis() / 1000L >= expSec) return null
        val sub = claims.sub ?: return null

        val jwks = runCatching {
            client.get("https://appleid.apple.com/auth/keys").body<AppleJwksResponse>()
        }.getOrNull() ?: return null
        val jwk = jwks.keys.firstOrNull { it.kid == header.kid && it.kty == "RSA" } ?: return null

        val modulus = java.math.BigInteger(1, java.util.Base64.getUrlDecoder().decode(jwk.n))
        val exponent = java.math.BigInteger(1, java.util.Base64.getUrlDecoder().decode(jwk.e))
        val pubKey = java.security.KeyFactory.getInstance("RSA")
            .generatePublic(java.security.spec.RSAPublicKeySpec(modulus, exponent))
        val sig = java.security.Signature.getInstance("SHA256withRSA")
        sig.initVerify(pubKey)
        sig.update("${parts[0]}.${parts[1]}".toByteArray(Charsets.US_ASCII))
        if (!sig.verify(signatureBytes)) return null

        return sub to (claims.email ?: sub)
    }
}

fun Application.configureTelefamBackend(
    security: TelefamBackendSecurityEngine = TelefamBackendSecurityEngine.fromEnv(),
    auditSink: TelefamAuditSink = InMemoryTelefamAuditSink(),
    store: TelefamAuthStoreAndRateLimiter = TelefamAuthStoreAndRateLimiter(security, auditSink),
    mediaSanitizer: TelefamMediaSanitizer = TelefamMediaSanitizer(),
    stickerCatalogService: TelefamStickerCatalogService = TelefamStickerCatalogService(),
    googleVerifier: GoogleIdTokenVerifier = RemoteGoogleIdTokenVerifier(),
    appleVerifier: AppleIdentityTokenVerifier = RemoteAppleIdentityTokenVerifier(),
    otpDeliveryHook: (phoneE164: String, otpCode: String) -> Unit = { _, _ -> }
) {
    sendPipeline.intercept(ApplicationSendPipeline.Before) {
        store.persistPendingState()
        proceed()
    }

    val sanitizedErrorMsg: String = run {
        val envMsg = System.getenv("TELEFAM_SANITIZED_ERROR_MSG")?.trim()
        if (!envMsg.isNullOrEmpty()) {
            envMsg
        } else {
            val props = java.util.Properties()
            this::class.java.classLoader.getResourceAsStream("telefam-messages.properties")?.use {
                props.load(it)
            }
            props.getProperty("error.generic") ?: ""
        }
    }

    val jsonCodec = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val wsConnectionsByUser = ConcurrentHashMap<String, CopyOnWriteArrayList<DefaultWebSocketServerSession>>()

    suspend fun pushWsEventToUser(targetUserId: String, event: TelefamWsServerEvent) {
        val sockets = wsConnectionsByUser[targetUserId] ?: return
        val payload = jsonCodec.encodeToString(event)
        for (ws in sockets) {
            runCatching { ws.send(Frame.Text(payload)) }.onFailure {
                sockets.remove(ws)
            }
        }
    }

    install(DefaultHeaders) {
        header("X-Content-Type-Options", "nosniff")
        header("X-Frame-Options", "DENY")
        header("Cache-Control", "no-store")
    }
    install(XForwardedHeaders)
    install(CallLogging)
    install(ContentNegotiation) {
        json(jsonCodec)
    }
    install(WebSockets) {
        pingPeriod = 20.seconds
        timeout = 30.seconds
        maxFrameSize = 256L * 1024L
        masking = false
    }
    install(RateLimit) {
        register(RateLimitName("telefam_auth")) {
            rateLimiter(limit = 60, refillPeriod = 1.minutes)
        }
    }
    install(StatusPages) {
        exception<Throwable> { call, cause ->
            auditSink.record(
                TelefamAuditRecord(
                    action = "UNHANDLED_EXCEPTION",
                    outcome = "ERROR",
                    detail = cause::class.simpleName ?: "UnknownError"
                )
            )
            call.respond(
                HttpStatusCode.InternalServerError,
                TelefamSanitizedErrorResponse(
                    code = "GENERIC_ERROR",
                    message = sanitizedErrorMsg
                )
            )
        }
    }

    routing {
        get("/api/v1/health") {
            val databaseReady = store.persistenceHealthCheck()
            call.respond(
                if (databaseReady) HttpStatusCode.OK else HttpStatusCode.ServiceUnavailable,
                mapOf("status" to if (databaseReady) "ok" else "degraded", "database" to if (databaseReady) "connected" else "unavailable")
            )
        }

        rateLimit(RateLimitName("telefam_auth")) {
            post("/api/v1/auth/otp/send") {
                val routePath = "/api/v1/auth/otp/send"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)

                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:send", 25, 60_000L)) {
                    auditSink.record(
                        TelefamAuditRecord(
                            action = "OTP_SEND_RATE_LIMITED",
                            outcome = "RATE_LIMITED",
                            deviceFpHash = fp.deviceFpHash,
                            ipFpHash = fp.ipHash,
                            riskScore = fp.riskScore
                        )
                    )
                    call.respond(
                        HttpStatusCode.TooManyRequests,
                        TelefamSanitizedErrorResponse(
                            code = "GENERIC_ERROR",
                            message = sanitizedErrorMsg
                        )
                    )
                    return@post
                }

                val decrypted = security.decryptEnvelope(envelope, routePath)
                if (decrypted == null) {
                    auditSink.record(
                        TelefamAuditRecord(
                            action = "OTP_SEND_DECRYPT_FAILED",
                            outcome = "DENIED",
                            deviceFpHash = fp.deviceFpHash,
                            ipFpHash = fp.ipHash,
                            riskScore = fp.riskScore
                        )
                    )
                    call.respond(
                        HttpStatusCode.BadRequest,
                        TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg)
                    )
                    return@post
                }

                val payload = runCatching { jsonCodec.decodeFromString<TelefamSendOtpPayload>(decrypted) }.getOrNull()
                if (payload == null || !payload.phoneE164.matches(Regex("^\\+[1-9]\\d{6,14}$"))) {
                    auditSink.record(
                        TelefamAuditRecord(
                            action = "OTP_SEND_INVALID_INPUT",
                            outcome = "DENIED",
                            deviceFpHash = fp.deviceFpHash,
                            ipFpHash = fp.ipHash,
                            riskScore = fp.riskScore
                        )
                    )
                    call.respond(
                        HttpStatusCode.BadRequest,
                        TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg)
                    )
                    return@post
                }

                val phoneHash = TelefamBackendSecurityEngine.sha256Hex("phone:${payload.phoneE164}")
                val cooldown = store.acquireOtpSendSlot(phoneHash, fp.deviceFpHash, fp.ipHash)
                if (!cooldown.allowed) {
                    auditSink.record(
                        TelefamAuditRecord(
                            action = "OTP_SEND_COOLDOWN_ACTIVE",
                            outcome = "RATE_LIMITED",
                            phoneHash = phoneHash,
                            deviceFpHash = fp.deviceFpHash,
                            ipFpHash = fp.ipHash,
                            riskScore = fp.riskScore
                        )
                    )
                    call.respond(
                        HttpStatusCode.TooManyRequests,
                        TelefamSanitizedErrorResponse(
                            code = "COOLDOWN_ACTIVE",
                            message = sanitizedErrorMsg,
                            cooldownRemainingSeconds = cooldown.remainingSeconds,
                            nextCooldownSeconds = cooldown.nextCooldownSeconds,
                            sendAttemptCount = cooldown.attemptCount
                        )
                    )
                    return@post
                }

                val (challenge, otpCode) = store.createChallenge(
                    phoneHash = phoneHash,
                    attemptCount = cooldown.attemptCount,
                    cooldownUntilMs = cooldown.cooldownUntilEpochMs,
                    deviceFpHash = fp.deviceFpHash,
                    ipHash = fp.ipHash
                )
                otpDeliveryHook(payload.phoneE164, otpCode)

                auditSink.record(
                    TelefamAuditRecord(
                        action = "OTP_SENT",
                        outcome = "SUCCESS",
                        phoneHash = phoneHash,
                        deviceFpHash = fp.deviceFpHash,
                        ipFpHash = fp.ipHash,
                        riskScore = fp.riskScore
                    )
                )

                val responseObj = TelefamSendOtpResponse(
                    challengeId = challenge.challengeId,
                    maskedPhone = store.maskPhone(payload.phoneE164),
                    sendAttemptCount = cooldown.attemptCount,
                    cooldownSeconds = cooldown.cooldownSeconds,
                    nextCooldownSeconds = cooldown.nextCooldownSeconds,
                    cooldownUntilEpochMs = cooldown.cooldownUntilEpochMs,
                    expiresAtEpochMs = challenge.expiresAtMs
                )
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(responseObj)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/auth/otp/verify") {
                val routePath = "/api/v1/auth/otp/verify"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)

                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:verify", 30, 60_000L)) {
                    auditSink.record(
                        TelefamAuditRecord(
                            action = "OTP_VERIFY_RATE_LIMITED",
                            outcome = "RATE_LIMITED",
                            deviceFpHash = fp.deviceFpHash,
                            ipFpHash = fp.ipHash,
                            riskScore = fp.riskScore
                        )
                    )
                    call.respond(
                        HttpStatusCode.TooManyRequests,
                        TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg)
                    )
                    return@post
                }

                val decrypted = security.decryptEnvelope(envelope, routePath)
                if (decrypted == null) {
                    call.respond(
                        HttpStatusCode.BadRequest,
                        TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg)
                    )
                    return@post
                }

                val payload = runCatching { jsonCodec.decodeFromString<TelefamVerifyOtpPayload>(decrypted) }.getOrNull()
                if (payload == null || !payload.otpCode.matches(Regex("^\\d{6}$"))) {
                    call.respond(
                        HttpStatusCode.BadRequest,
                        TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg)
                    )
                    return@post
                }

                when (val outcome = store.tryVerifyChallengeAndIssueSession(
                    challengeId = payload.challengeId,
                    phoneE164 = payload.phoneE164,
                    otpCode = payload.otpCode,
                    fp = fp
                )) {
                    is TelefamAuthStoreAndRateLimiter.AuthLoginOutcome.AccountPurged -> {
                        call.respond(
                            HttpStatusCode.Forbidden,
                            TelefamSanitizedErrorResponse("ACCOUNT_PURGED", sanitizedErrorMsg)
                        )
                        return@post
                    }
                    is TelefamAuthStoreAndRateLimiter.AuthLoginOutcome.InvalidCredentials -> {
                        auditSink.record(
                            TelefamAuditRecord(
                                action = "OTP_VERIFY_FAILED",
                                outcome = "DENIED",
                                phoneHash = TelefamBackendSecurityEngine.sha256Hex("phone:${payload.phoneE164}"),
                                deviceFpHash = fp.deviceFpHash,
                                ipFpHash = fp.ipHash,
                                riskScore = fp.riskScore
                            )
                        )
                        call.respond(
                            HttpStatusCode.Unauthorized,
                            TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg)
                        )
                        return@post
                    }
                    is TelefamAuthStoreAndRateLimiter.AuthLoginOutcome.Success -> {
                        val encryptedResp = security.encryptEnvelope(
                            aad = "$routePath|response|${fp.deviceFpHash}",
                            plaintext = jsonCodec.encodeToString(outcome.session)
                        )
                        call.respond(HttpStatusCode.OK, encryptedResp)
                    }
                }
            }

            post("/api/v1/auth/google") {
                val routePath = "/api/v1/auth/google"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)

                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:google", 20, 60_000L)) {
                    call.respond(
                        HttpStatusCode.TooManyRequests,
                        TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg)
                    )
                    return@post
                }

                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(
                        HttpStatusCode.BadRequest,
                        TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg)
                    )
                    return@post
                }

                val payload = runCatching { jsonCodec.decodeFromString<TelefamGoogleAuthPayload>(decrypted) }.getOrNull()
                if (payload == null) {
                    call.respond(
                        HttpStatusCode.BadRequest,
                        TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg)
                    )
                    return@post
                }

                val verified = googleVerifier.verify(payload.idToken)
                if (verified == null) {
                    auditSink.record(
                        TelefamAuditRecord(
                            action = "GOOGLE_AUTH_FAILED",
                            outcome = "DENIED",
                            deviceFpHash = fp.deviceFpHash,
                            ipFpHash = fp.ipHash,
                            riskScore = fp.riskScore
                        )
                    )
                    call.respond(
                        HttpStatusCode.Unauthorized,
                        TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg)
                    )
                    return@post
                }

                when (val outcome = store.tryIssueGoogleSession(verified.first, verified.second, fp)) {
                    is TelefamAuthStoreAndRateLimiter.AuthLoginOutcome.AccountPurged -> {
                        call.respond(
                            HttpStatusCode.Forbidden,
                            TelefamSanitizedErrorResponse("ACCOUNT_PURGED", sanitizedErrorMsg)
                        )
                    }
                    is TelefamAuthStoreAndRateLimiter.AuthLoginOutcome.InvalidCredentials -> {
                        call.respond(
                            HttpStatusCode.Unauthorized,
                            TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg)
                        )
                    }
                    is TelefamAuthStoreAndRateLimiter.AuthLoginOutcome.Success -> {
                        val encryptedResp = security.encryptEnvelope(
                            aad = "$routePath|response|${fp.deviceFpHash}",
                            plaintext = jsonCodec.encodeToString(outcome.session)
                        )
                        call.respond(HttpStatusCode.OK, encryptedResp)
                    }
                }
            }

            post("/api/v1/auth/apple") {
                val routePath = "/api/v1/auth/apple"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)

                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:apple", 20, 60_000L)) {
                    call.respond(
                        HttpStatusCode.TooManyRequests,
                        TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg)
                    )
                    return@post
                }

                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(
                        HttpStatusCode.BadRequest,
                        TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg)
                    )
                    return@post
                }

                val payload = runCatching { jsonCodec.decodeFromString<TelefamAppleAuthPayload>(decrypted) }.getOrNull()
                if (payload == null) {
                    call.respond(
                        HttpStatusCode.BadRequest,
                        TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg)
                    )
                    return@post
                }

                val verified = appleVerifier.verify(payload.identityToken)
                if (verified == null) {
                    auditSink.record(
                        TelefamAuditRecord(
                            action = "APPLE_AUTH_FAILED",
                            outcome = "DENIED",
                            deviceFpHash = fp.deviceFpHash,
                            ipFpHash = fp.ipHash,
                            riskScore = fp.riskScore
                        )
                    )
                    call.respond(
                        HttpStatusCode.Unauthorized,
                        TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg)
                    )
                    return@post
                }

                when (val outcome = store.tryIssueAppleSession(verified.first, verified.second, fp)) {
                    is TelefamAuthStoreAndRateLimiter.AuthLoginOutcome.AccountPurged -> {
                        call.respond(
                            HttpStatusCode.Forbidden,
                            TelefamSanitizedErrorResponse("ACCOUNT_PURGED", sanitizedErrorMsg)
                        )
                    }
                    is TelefamAuthStoreAndRateLimiter.AuthLoginOutcome.InvalidCredentials -> {
                        call.respond(
                            HttpStatusCode.Unauthorized,
                            TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg)
                        )
                    }
                    is TelefamAuthStoreAndRateLimiter.AuthLoginOutcome.Success -> {
                        val encryptedResp = security.encryptEnvelope(
                            aad = "$routePath|response|${fp.deviceFpHash}",
                            plaintext = jsonCodec.encodeToString(outcome.session)
                        )
                        call.respond(HttpStatusCode.OK, encryptedResp)
                    }
                }
            }

            post("/api/v1/auth/token/refresh") {
                val routePath = "/api/v1/auth/token/refresh"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)

                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:refresh", 40, 60_000L)) {
                    auditSink.record(
                        TelefamAuditRecord(
                            action = "TOKEN_REFRESH_RATE_LIMITED",
                            outcome = "RATE_LIMITED",
                            deviceFpHash = fp.deviceFpHash,
                            ipFpHash = fp.ipHash,
                            riskScore = fp.riskScore
                        )
                    )
                    call.respond(
                        HttpStatusCode.TooManyRequests,
                        TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg)
                    )
                    return@post
                }

                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(
                        HttpStatusCode.BadRequest,
                        TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg)
                    )
                    return@post
                }

                val payload = runCatching { jsonCodec.decodeFromString<TelefamRefreshTokenPayload>(decrypted) }.getOrNull()
                if (payload == null || payload.refreshToken.isBlank()) {
                    call.respond(
                        HttpStatusCode.BadRequest,
                        TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg)
                    )
                    return@post
                }

                when (val result = store.rotateRefreshSession(payload.refreshToken, fp)) {
                    is TelefamAuthStoreAndRateLimiter.RefreshSessionResult.Success -> {
                        val encryptedResp = security.encryptEnvelope(
                            aad = "$routePath|response|${fp.deviceFpHash}",
                            plaintext = jsonCodec.encodeToString(result.session)
                        )
                        call.respond(HttpStatusCode.OK, encryptedResp)
                    }

                    is TelefamAuthStoreAndRateLimiter.RefreshSessionResult.Denied -> {
                        call.respond(
                            HttpStatusCode.Unauthorized,
                            TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg)
                        )
                    }
                }
            }

            post("/api/v1/auth/session/logout") {
                val routePath = "/api/v1/auth/session/logout"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(
                        HttpStatusCode.BadRequest,
                        TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg)
                    )
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamLogoutPayload>(decrypted) }.getOrNull()
                if (payload != null) {
                    store.revokeSession(
                        sessionToken = payload.sessionToken,
                        refreshToken = payload.refreshToken,
                        fp = fp
                    )
                }
                call.respond(HttpStatusCode.OK, mapOf("revoked" to true))
            }

            post("/api/v1/profile/me") {
                val routePath = "/api/v1/profile/me"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:profile_me", 90, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamGetProfilePayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val profile = store.getProfileForUser(active.userId) ?: run {
                    call.respond(HttpStatusCode.NotFound, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(profile)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/profile/update") {
                val routePath = "/api/v1/profile/update"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:profile_upd", 30, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamUpdateProfilePayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                when (val result = store.updateProfileForUser(active.userId, payload, fp)) {
                    is TelefamAuthStoreAndRateLimiter.ProfileUpdateResult.Success -> {
                        val encryptedResp = security.encryptEnvelope(
                            aad = "$routePath|response|${fp.deviceFpHash}",
                            plaintext = jsonCodec.encodeToString(result.profile)
                        )
                        call.respond(HttpStatusCode.OK, encryptedResp)
                    }
                    is TelefamAuthStoreAndRateLimiter.ProfileUpdateResult.Rejected -> {
                        val status = if (result.code == "USERNAME_TAKEN") HttpStatusCode.Conflict else HttpStatusCode.BadRequest
                        call.respond(status, TelefamSanitizedErrorResponse(result.code, sanitizedErrorMsg))
                    }
                }
            }

            post("/api/v1/profile/media/upload") {
                val routePath = "/api/v1/profile/media/upload"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:media_up", 25, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamUploadMediaPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                when (
                    val outcome = mediaSanitizer.sanitizeAndStore(
                        userId = active.userId,
                        mediaTypeRaw = payload.mediaType,
                        slotIndex = payload.slotIndex,
                        fileExtensionRaw = payload.fileExtension,
                        rawBytesB64 = payload.rawBytesB64
                    )
                ) {
                    is MediaValidationOutcome.Valid -> {
                        val updatedProfile = store.attachSanitizedMediaForUser(active.userId, outcome.result, fp)
                            ?: run {
                                call.respond(HttpStatusCode.NotFound, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                                return@post
                            }
                        val resp = TelefamMediaUploadResponse(
                            mediaId = outcome.result.mediaId,
                            mediaType = outcome.result.mediaType,
                            slotIndex = outcome.result.slotIndex,
                            sha256Fingerprint = outcome.result.sha256Fingerprint,
                            byteSize = outcome.result.byteSize,
                            width = outcome.result.width,
                            height = outcome.result.height,
                            profile = updatedProfile
                        )
                        val encryptedResp = security.encryptEnvelope(
                            aad = "$routePath|response|${fp.deviceFpHash}",
                            plaintext = jsonCodec.encodeToString(resp)
                        )
                        call.respond(HttpStatusCode.OK, encryptedResp)
                    }
                    is MediaValidationOutcome.Rejected -> {
                        auditSink.record(
                            TelefamAuditRecord(
                                userId = active.userId,
                                action = "MEDIA_UPLOAD_REJECTED",
                                outcome = "DENIED",
                                deviceFpHash = fp.deviceFpHash,
                                ipFpHash = fp.ipHash,
                                riskScore = maxOf(fp.riskScore, 40),
                                detail = outcome.reason
                            )
                        )
                        call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    }
                }
            }

            post("/api/v1/profile/media/download") {
                val routePath = "/api/v1/profile/media/download"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:media_dl", 120, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamDownloadMediaPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val mediaObj = mediaSanitizer.readSanitizedMedia(payload.mediaId)
                if (mediaObj == null || !store.canAccessMedia(active.userId, mediaObj.userId)) {
                    call.respond(HttpStatusCode.NotFound, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val resp = TelefamDownloadMediaResponse(
                    mediaId = mediaObj.mediaId,
                    mimeType = "image/jpeg",
                    sha256Fingerprint = mediaObj.sha256,
                    bytesB64 = java.util.Base64.getEncoder().encodeToString(mediaObj.bytes)
                )
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(resp)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/contacts/list") {
                val routePath = "/api/v1/contacts/list"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:contacts_list", 90, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamContactsDirectoryPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val resp = store.listContactsDirectory(
                    viewerUserId = active.userId,
                    tab = payload.tab,
                    targetUserId = payload.targetUserId,
                    query = payload.query,
                    cursor = payload.cursor,
                    limit = payload.limit,
                    fp = fp
                )
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(resp)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/contacts/profile") {
                val routePath = "/api/v1/contacts/profile"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:contacts_prof", 90, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamViewUserProfilePayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val profile = store.getContactProfile(active.userId, payload.targetUserId, fp) ?: run {
                    call.respond(HttpStatusCode.NotFound, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(profile)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/contacts/follow") {
                val routePath = "/api/v1/contacts/follow"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:contacts_follow", 35, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamFollowActionPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                when (val outcome = store.mutateFollow(active.userId, payload.targetUserId, payload.follow, fp)) {
                    is TelefamAuthStoreAndRateLimiter.FollowMutationResult.Success -> {
                        val encryptedResp = security.encryptEnvelope(
                            aad = "$routePath|response|${fp.deviceFpHash}",
                            plaintext = jsonCodec.encodeToString(outcome.response)
                        )
                        call.respond(HttpStatusCode.OK, encryptedResp)
                    }
                    is TelefamAuthStoreAndRateLimiter.FollowMutationResult.RateLimitedOrBot -> {
                        call.respond(
                            HttpStatusCode.TooManyRequests,
                            TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg)
                        )
                    }
                    is TelefamAuthStoreAndRateLimiter.FollowMutationResult.Rejected -> {
                        call.respond(
                            HttpStatusCode.BadRequest,
                            TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg)
                        )
                    }
                }
            }

            post("/api/v1/contacts/nickname") {
                val routePath = "/api/v1/contacts/nickname"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:contacts_nick", 30, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamSetNicknamePayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val updated = store.setContactNickname(active.userId, payload.targetUserId, payload.nickname, fp) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(updated)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/contacts/block") {
                val routePath = "/api/v1/contacts/block"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:contacts_block", 25, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamBlockUserPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val updated = store.setUserBlockState(active.userId, payload.targetUserId, payload.block, fp) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(updated)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/contacts/report") {
                val routePath = "/api/v1/contacts/report"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:contacts_report", 15, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamReportUserPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val report = store.submitUserReport(
                    reporterUserId = active.userId,
                    targetUserId = payload.targetUserId,
                    reasonCodeRaw = payload.reasonCode,
                    detailsRaw = payload.details,
                    fp = fp
                ) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(report)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/settings/privacy/get") {
                val routePath = "/api/v1/settings/privacy/get"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:privacy_get", 60, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamGetSettingsPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val settings = store.getPrivacySettings(active.userId)
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(settings)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/settings/privacy/update") {
                val routePath = "/api/v1/settings/privacy/update"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:privacy_upd", 30, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamUpdatePrivacyPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                when (val outcome = store.updatePrivacySettingsValidated(active.userId, payload, fp)) {
                    is TelefamAuthStoreAndRateLimiter.PrivacyUpdateResult.Success -> {
                        val encryptedResp = security.encryptEnvelope(
                            aad = "$routePath|response|${fp.deviceFpHash}",
                            plaintext = jsonCodec.encodeToString(outcome.settings)
                        )
                        call.respond(HttpStatusCode.OK, encryptedResp)
                    }
                    is TelefamAuthStoreAndRateLimiter.PrivacyUpdateResult.PhoneVerificationRequired -> {
                        call.respond(
                            HttpStatusCode.Forbidden,
                            TelefamSanitizedErrorResponse("PHONE_VERIFICATION_REQUIRED", sanitizedErrorMsg)
                        )
                    }
                    is TelefamAuthStoreAndRateLimiter.PrivacyUpdateResult.InvalidInput -> {
                        call.respond(
                            HttpStatusCode.BadRequest,
                            TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg)
                        )
                    }
                }
            }

            post("/api/v1/settings/notifications/get") {
                val routePath = "/api/v1/settings/notifications/get"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:notif_get", 60, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamGetSettingsPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val settings = store.getNotificationSettings(active.userId)
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(settings)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/settings/notifications/update") {
                val routePath = "/api/v1/settings/notifications/update"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:notif_upd", 30, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamUpdateNotificationsPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val updated = store.updateNotificationSettings(active.userId, payload, fp) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(updated)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/settings/content/get") {
                val routePath = "/api/v1/settings/content/get"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:content_get", 60, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamGetSettingsPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val prefs = store.getContentPreferences(active.userId)
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(prefs)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/settings/content/update") {
                val routePath = "/api/v1/settings/content/update"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:content_upd", 30, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamUpdateContentPrefsPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val updated = store.updateContentPreferences(active.userId, payload, fp) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(updated)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/settings/policies/get") {
                val routePath = "/api/v1/settings/policies/get"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:pol_get", 60, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamGetSettingsPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val status = store.getPolicyStatus(active.userId)
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(status)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/settings/policies/agree") {
                val routePath = "/api/v1/settings/policies/agree"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:pol_agree", 20, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamAgreePoliciesPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val updated = store.agreePolicies(active.userId, payload, fp) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(updated)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/contacts/blocked/list") {
                val routePath = "/api/v1/contacts/blocked/list"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:blocked_list", 60, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamGetSettingsPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val resp = store.listBlockedUsers(active.userId)
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(resp)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/tickets/submit") {
                val routePath = "/api/v1/tickets/submit"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:ticket_sub", 15, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamSubmitProblemTicketPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val created = store.submitProblemTicket(active.userId, payload, fp) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(created)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/tickets/list") {
                val routePath = "/api/v1/tickets/list"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:ticket_list", 60, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamGetSettingsPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val tickets = store.listProblemTickets(active.userId)
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(tickets)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/account/phone/verify/send") {
                val routePath = "/api/v1/account/phone/verify/send"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:acc_phone_send", 15, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamPhoneVerifySendPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                if (!payload.phoneE164.matches(Regex("^\\+[1-9]\\d{6,14}$"))) {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val phoneHash = TelefamBackendSecurityEngine.sha256Hex("phone:${payload.phoneE164}")
                val cooldown = store.acquireOtpSendSlot(phoneHash, fp.deviceFpHash, fp.ipHash)
                if (!cooldown.allowed) {
                    call.respond(
                        HttpStatusCode.TooManyRequests,
                        TelefamSanitizedErrorResponse(
                            code = "COOLDOWN_ACTIVE",
                            message = sanitizedErrorMsg,
                            cooldownRemainingSeconds = cooldown.remainingSeconds,
                            nextCooldownSeconds = cooldown.nextCooldownSeconds,
                            sendAttemptCount = cooldown.attemptCount
                        )
                    )
                    return@post
                }
                val (challenge, otpCode) = store.createChallenge(
                    phoneHash = phoneHash,
                    attemptCount = cooldown.attemptCount,
                    cooldownUntilMs = cooldown.cooldownUntilEpochMs,
                    deviceFpHash = fp.deviceFpHash,
                    ipHash = fp.ipHash
                )
                otpDeliveryHook(payload.phoneE164, otpCode)
                val responseObj = TelefamSendOtpResponse(
                    challengeId = challenge.challengeId,
                    maskedPhone = store.maskPhone(payload.phoneE164),
                    sendAttemptCount = cooldown.attemptCount,
                    cooldownSeconds = cooldown.cooldownSeconds,
                    nextCooldownSeconds = cooldown.nextCooldownSeconds,
                    cooldownUntilEpochMs = cooldown.cooldownUntilEpochMs,
                    expiresAtEpochMs = challenge.expiresAtMs
                )
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(responseObj)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/account/phone/verify/confirm") {
                val routePath = "/api/v1/account/phone/verify/confirm"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:acc_phone_conf", 20, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamPhoneVerifyConfirmPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                if (!payload.otpCode.matches(Regex("^\\d{6}$"))) {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val updated = store.confirmPhoneVerificationForUser(
                    userId = active.userId,
                    challengeId = payload.challengeId,
                    phoneE164 = payload.phoneE164,
                    otpCode = payload.otpCode,
                    fp = fp
                ) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(updated)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/account/data/export") {
                val routePath = "/api/v1/account/data/export"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:acc_export", 10, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamGetSettingsPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val exportDto = store.exportAccountData(active.userId) ?: run {
                    call.respond(HttpStatusCode.NotFound, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(exportDto)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/account/delete/otp/send") {
                val routePath = "/api/v1/account/delete/otp/send"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:del_otp", 10, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamDeleteOtpSendPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val phoneE164 = store.resolvePhoneForDeleteOtp(active.userId) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val phoneHash = TelefamBackendSecurityEngine.sha256Hex("phone:$phoneE164")
                val cooldown = store.acquireOtpSendSlot(phoneHash, fp.deviceFpHash, fp.ipHash)
                if (!cooldown.allowed) {
                    call.respond(
                        HttpStatusCode.TooManyRequests,
                        TelefamSanitizedErrorResponse(
                            code = "COOLDOWN_ACTIVE",
                            message = sanitizedErrorMsg,
                            cooldownRemainingSeconds = cooldown.remainingSeconds,
                            nextCooldownSeconds = cooldown.nextCooldownSeconds,
                            sendAttemptCount = cooldown.attemptCount
                        )
                    )
                    return@post
                }
                val (challenge, otpCode) = store.createChallenge(
                    phoneHash = phoneHash,
                    attemptCount = cooldown.attemptCount,
                    cooldownUntilMs = cooldown.cooldownUntilEpochMs,
                    deviceFpHash = fp.deviceFpHash,
                    ipHash = fp.ipHash
                )
                otpDeliveryHook(phoneE164, otpCode)
                val responseObj = TelefamSendOtpResponse(
                    challengeId = challenge.challengeId,
                    maskedPhone = store.maskPhone(phoneE164),
                    sendAttemptCount = cooldown.attemptCount,
                    cooldownSeconds = cooldown.cooldownSeconds,
                    nextCooldownSeconds = cooldown.nextCooldownSeconds,
                    cooldownUntilEpochMs = cooldown.cooldownUntilEpochMs,
                    expiresAtEpochMs = challenge.expiresAtMs
                )
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(responseObj)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/account/delete/confirm") {
                val routePath = "/api/v1/account/delete/confirm"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:del_conf", 10, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamDeleteAccountConfirmPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                when (val result = store.confirmDeleteAccount(active.userId, payload, fp, googleVerifier, appleVerifier)) {
                    is TelefamAuthStoreAndRateLimiter.DeleteAccountResult.Scheduled -> {
                        val encryptedResp = security.encryptEnvelope(
                            aad = "$routePath|response|${fp.deviceFpHash}",
                            plaintext = jsonCodec.encodeToString(result.response)
                        )
                        call.respond(HttpStatusCode.OK, encryptedResp)
                    }
                    is TelefamAuthStoreAndRateLimiter.DeleteAccountResult.OwnershipVerificationFailed -> {
                        call.respond(
                            HttpStatusCode.Forbidden,
                            TelefamSanitizedErrorResponse("OWNERSHIP_VERIFICATION_FAILED", sanitizedErrorMsg)
                        )
                    }
                    is TelefamAuthStoreAndRateLimiter.DeleteAccountResult.InvalidRequest -> {
                        call.respond(
                            HttpStatusCode.BadRequest,
                            TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg)
                        )
                    }
                }
            }

            post("/api/v1/settings/appearance/get") {
                val routePath = "/api/v1/settings/appearance/get"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:appear_get", 60, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamGetSettingsPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val settings = store.getAppearanceSettings(active.userId)
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(settings)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/settings/appearance/update") {
                val routePath = "/api/v1/settings/appearance/update"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:appear_upd", 30, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamUpdateAppearancePayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val updated = store.updateAppearanceSettings(active.userId, payload, fp) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(updated)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            // ==================== E2EE (libsignal) & Chat Routes ====================

            post("/api/v1/e2ee/keys/register") {
                val routePath = "/api/v1/e2ee/keys/register"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:e2ee_reg", 30, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamRegisterE2eeKeysPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val result = store.registerE2eeKeys(active.userId, payload, fp) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(result)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/e2ee/keys/bundle") {
                val routePath = "/api/v1/e2ee/keys/bundle"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:e2ee_bundle", 90, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamFetchE2eeBundlePayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val bundle = store.fetchE2eeBundle(active.userId, payload.targetUserId, fp) ?: run {
                    call.respond(HttpStatusCode.NotFound, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(bundle)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/e2ee/backup/save") {
                val routePath = "/api/v1/e2ee/backup/save"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:e2ee_bkp_save", 20, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamSaveE2eeBackupPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val saved = store.saveE2eeBackup(active.userId, payload, fp) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(saved)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/e2ee/backup/restore") {
                val routePath = "/api/v1/e2ee/backup/restore"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:e2ee_bkp_rest", 20, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamRestoreE2eeBackupPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val backup = store.restoreE2eeBackup(active.userId, fp)
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(backup)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/chat/conversations/list") {
                val routePath = "/api/v1/chat/conversations/list"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:chat_convs", 120, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamListConversationsPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val res = store.listConversationsForUser(active.userId, payload.cursor, payload.limit)
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(res)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/chat/messages/list") {
                val routePath = "/api/v1/chat/messages/list"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:chat_msgs", 150, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamListMessagesPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val res = store.listMessagesForConversation(active.userId, payload.peerUserId, payload.afterEpochMs, payload.limit) ?: run {
                    call.respond(HttpStatusCode.NotFound, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(res)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/chat/messages/send") {
                val routePath = "/api/v1/chat/messages/send"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:chat_send", 180, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamSendChatMessagePayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                when (val outcome = store.sendEncryptedChatMessage(active.userId, payload, fp)) {
                    is TelefamAuthStoreAndRateLimiter.SendChatResult.Success -> {
                        val wire = outcome.message
                        pushWsEventToUser(
                            wire.recipientId,
                            TelefamWsServerEvent(
                                eventType = "MESSAGE",
                                conversationId = wire.conversationId,
                                senderId = wire.senderId,
                                timestampEpochMs = wire.createdAtEpochMs,
                                message = wire
                            )
                        )
                        val encryptedResp = security.encryptEnvelope(
                            aad = "$routePath|response|${fp.deviceFpHash}",
                            plaintext = jsonCodec.encodeToString(wire)
                        )
                        call.respond(HttpStatusCode.OK, encryptedResp)
                    }
                    is TelefamAuthStoreAndRateLimiter.SendChatResult.Rejected -> {
                        call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    }
                }
            }

            post("/api/v1/chat/messages/receipt") {
                val routePath = "/api/v1/chat/messages/receipt"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:chat_rcpt", 180, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamChatReceiptPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val res = store.markMessageReceipts(active.userId, payload.peerUserId, payload.messageIds, payload.receiptType)
                if (res.updatedCount > 0) {
                    pushWsEventToUser(
                        payload.peerUserId,
                        TelefamWsServerEvent(
                            eventType = "RECEIPT",
                            conversationId = store.canonicalConversationId(active.userId, payload.peerUserId),
                            senderId = active.userId,
                            receiptType = res.receiptType,
                            messageIds = payload.messageIds,
                            timestampEpochMs = res.timestampEpochMs
                        )
                    )
                }
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(res)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/chat/preferences/update") {
                val routePath = "/api/v1/chat/preferences/update"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:chat_prefs", 45, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamUpdateChatPrefsPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val updatedPrefs = store.updateConversationPreferences(active.userId, payload, fp) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(updatedPrefs)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/chat/history/media") {
                val routePath = "/api/v1/chat/history/media"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:chat_hist", 60, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamChatMediaHistoryPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val active = store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val history = store.listChatMediaHistory(active.userId, payload.peerUserId, payload.filterKind) ?: run {
                    call.respond(HttpStatusCode.NotFound, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(history)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }

            post("/api/v1/stickers/catalog") {
                val routePath = "/api/v1/stickers/catalog"
                val envelope = call.receive<TelefamEncryptedEnvelope>()
                val fp = store.assessFingerprints(call.request.origin.remoteAddress, envelope.deviceFingerprintHash)
                if (fp.isBlocked || !store.checkSlidingWindowRateLimit("ip:${fp.ipHash}:stickers", 120, 60_000L)) {
                    call.respond(HttpStatusCode.TooManyRequests, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val decrypted = security.decryptEnvelope(envelope, routePath) ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val payload = runCatching { jsonCodec.decodeFromString<TelefamStickerCatalogPayload>(decrypted) }.getOrNull() ?: run {
                    call.respond(HttpStatusCode.BadRequest, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                store.resolveActiveSession(payload.sessionToken, fp) ?: run {
                    call.respond(HttpStatusCode.Unauthorized, TelefamSanitizedErrorResponse("GENERIC_ERROR", sanitizedErrorMsg))
                    return@post
                }
                val catalog = stickerCatalogService.queryCatalog(
                    categoryRaw = payload.category,
                    queryRaw = payload.query,
                    cursorRaw = payload.cursor,
                    limitRaw = payload.limit
                )
                val encryptedResp = security.encryptEnvelope(
                    aad = "$routePath|response|${fp.deviceFpHash}",
                    plaintext = jsonCodec.encodeToString(catalog)
                )
                call.respond(HttpStatusCode.OK, encryptedResp)
            }
        }

        // ==================== Real-Time WebSocket Channel ====================
        webSocket("/ws/v1/chat") {
            var authedUserId: String? = null
            var authedFp: TelefamFingerprintAssessment? = null
            try {
                for (frame in incoming) {
                    if (frame !is Frame.Text) continue
                    val raw = frame.readText()
                    if (authedUserId == null) {
                        val hello = runCatching { jsonCodec.decodeFromString<TelefamWsAuthHello>(raw) }.getOrNull()
                        if (hello == null || hello.type != "AUTH") {
                            close(CloseReason(CloseReason.Codes.VIOLATED_POLICY, "AUTH_REQUIRED"))
                            break
                        }
                        val fp = store.assessFingerprints(call.request.origin.remoteAddress, hello.deviceFingerprintHash)
                        val active = store.resolveActiveSession(hello.sessionToken, fp)
                        if (fp.isBlocked || active == null) {
                            send(Frame.Text(jsonCodec.encodeToString(TelefamWsServerEvent(eventType = "ERROR"))))
                            close(CloseReason(CloseReason.Codes.VIOLATED_POLICY, "UNAUTHORIZED"))
                            break
                        }
                        authedUserId = active.userId
                        authedFp = fp
                        wsConnectionsByUser.computeIfAbsent(active.userId) { CopyOnWriteArrayList() }.add(this)
                        store.markUserOnline(active.userId, true)
                        send(
                            Frame.Text(
                                jsonCodec.encodeToString(
                                    TelefamWsServerEvent(
                                        eventType = "AUTH_OK",
                                        senderId = active.userId,
                                        timestampEpochMs = System.currentTimeMillis()
                                    )
                                )
                            )
                        )
                        continue
                    }

                    val userId = authedUserId ?: continue
                    val fp = authedFp ?: continue
                    val action = runCatching { jsonCodec.decodeFromString<TelefamWsClientAction>(raw) }.getOrNull() ?: continue
                    when (action.type.uppercase()) {
                        "TYPING" -> {
                            val peerId = action.peerUserId ?: continue
                            if (store.canTransmitTypingIndicator(userId, peerId)) {
                                pushWsEventToUser(
                                    peerId,
                                    TelefamWsServerEvent(
                                        eventType = "TYPING",
                                        conversationId = store.canonicalConversationId(userId, peerId),
                                        senderId = userId,
                                        isTyping = action.isTyping ?: true,
                                        timestampEpochMs = System.currentTimeMillis()
                                    )
                                )
                            }
                        }
                        "RECEIPT" -> {
                            val peerId = action.peerUserId ?: continue
                            val ids = action.messageIds.orEmpty()
                            val res = store.markMessageReceipts(userId, peerId, ids, action.receiptType ?: "READ")
                            if (res.updatedCount > 0) {
                                store.persistPendingState()
                                pushWsEventToUser(
                                    peerId,
                                    TelefamWsServerEvent(
                                        eventType = "RECEIPT",
                                        conversationId = store.canonicalConversationId(userId, peerId),
                                        senderId = userId,
                                        receiptType = res.receiptType,
                                        messageIds = ids,
                                        timestampEpochMs = res.timestampEpochMs
                                    )
                                )
                            }
                        }
                        "SEND_MESSAGE" -> {
                            val peerId = action.peerUserId ?: continue
                            val ct = action.ciphertextB64 ?: continue
                            val payload = TelefamSendChatMessagePayload(
                                sessionToken = "",
                                deviceFingerprintHash = fp.deviceFpHash,
                                clientMessageId = action.clientMessageId.orEmpty(),
                                recipientUserId = peerId,
                                ciphertextType = action.ciphertextType ?: 3,
                                ciphertextB64 = ct,
                                senderDeviceId = 1,
                                replyToMessageId = action.replyToMessageId,
                                contentKind = action.contentKind ?: "TEXT"
                            )
                            val outcome = store.sendEncryptedChatMessage(userId, payload, fp)
                            if (outcome is TelefamAuthStoreAndRateLimiter.SendChatResult.Success) {
                                store.persistPendingState()
                                val wire = outcome.message
                                val event = TelefamWsServerEvent(
                                    eventType = "MESSAGE",
                                    conversationId = wire.conversationId,
                                    senderId = wire.senderId,
                                    timestampEpochMs = wire.createdAtEpochMs,
                                    message = wire
                                )
                                pushWsEventToUser(wire.recipientId, event)
                                pushWsEventToUser(wire.senderId, event)
                            }
                        }
                        "PING" -> {
                            send(
                                Frame.Text(
                                    jsonCodec.encodeToString(
                                        TelefamWsServerEvent(
                                            eventType = "PRESENCE",
                                            senderId = userId,
                                            isOnline = true,
                                            timestampEpochMs = System.currentTimeMillis()
                                        )
                                    )
                                )
                            )
                        }
                    }
                }
            } finally {
                val uid = authedUserId
                if (uid != null) {
                    wsConnectionsByUser[uid]?.remove(this)
                    store.markUserOnline(uid, false)
                }
            }
        }
    }
}

fun main() {
    val port = System.getenv("PORT")?.toIntOrNull() ?: 8080
    val postgres = TelefamPostgresRepository.fromEnvironment()
    val security = TelefamBackendSecurityEngine.fromEnv()
    val store = TelefamAuthStoreAndRateLimiter(
        security = security,
        auditSink = postgres,
        statePersistence = postgres
    )
    val mediaSanitizer = TelefamMediaSanitizer(persistentStorage = postgres).also {
        it.restoreMedia(postgres.loadAllMedia())
    }
    val server = embeddedServer(Netty, port = port, host = "0.0.0.0") {
        configureTelefamBackend(
            security = security,
            auditSink = postgres,
            store = store,
            mediaSanitizer = mediaSanitizer
        )
    }
    try {
        server.start(wait = true)
    } finally {
        postgres.close()
    }
}

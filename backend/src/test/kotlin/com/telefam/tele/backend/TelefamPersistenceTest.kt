package com.telefam.tele.backend

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull

class TelefamPersistenceTest {
    private class MemoryStatePersistence : TelefamStatePersistence {
        var serializedState: String? = null
        override fun loadState(): String? = serializedState
        override fun saveState(snapshotJson: String) {
            serializedState = snapshotJson
        }
        override fun healthCheck(): Boolean = true
    }

    @Test
    fun `restores account profile and session after restart without persisting raw token`() {
        val security = TelefamBackendSecurityEngine(
            transportPsk = ByteArray(32) { (it + 1).toByte() },
            otpHmacKey = ByteArray(32) { (it + 2).toByte() },
            fieldEncryptionKey = ByteArray(32) { (it + 3).toByte() }
        )
        val persistence = MemoryStatePersistence()
        val fingerprint = TelefamFingerprintAssessment(
            deviceFpHash = "a".repeat(64),
            ipHash = "ip-hash",
            ipSubnetHash = "subnet-hash",
            riskScore = 0,
            isBlocked = false
        )
        val initialStore = TelefamAuthStoreAndRateLimiter(
            security = security,
            auditSink = InMemoryTelefamAuditSink(),
            statePersistence = persistence
        )

        val session = initialStore.issueGoogleSession("google-subject-hash", "persist@example.test", fingerprint)
        initialStore.persistPendingState()
        val persisted = assertNotNull(persistence.serializedState)
        assertFalse(persisted.contains(session.sessionToken))

        val restoredStore = TelefamAuthStoreAndRateLimiter(
            security = security,
            auditSink = InMemoryTelefamAuditSink(),
            statePersistence = persistence
        )
        val restoredSession = assertNotNull(restoredStore.resolveActiveSession(session.sessionToken, fingerprint))
        assertEquals(session.userId, restoredSession.userId)
        assertNotNull(restoredStore.getProfileForUser(session.userId))
    }
}

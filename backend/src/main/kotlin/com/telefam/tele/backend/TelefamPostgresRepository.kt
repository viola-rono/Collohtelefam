package com.telefam.tele.backend

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import java.sql.Connection
import java.sql.Timestamp
import java.util.UUID

class TelefamPostgresRepository(
    jdbcUrl: String,
    username: String,
    password: String
) : TelefamAuditSink {

    private val dataSource: HikariDataSource

    init {
        val config = HikariConfig().apply {
            this.jdbcUrl = jdbcUrl
            this.username = username
            this.password = password
            maximumPoolSize = 50
            minimumIdle = 5
            connectionTimeout = 5_000
            idleTimeout = 300_000
            maxLifetime = 900_000
            isAutoCommit = false
        }
        dataSource = HikariDataSource(config)
    }

    private fun <T> withServiceRole(block: (Connection) -> T): T {
        dataSource.connection.use { conn ->
            conn.prepareStatement("SET LOCAL app.service_role = 'telefam_backend'").use { it.execute() }
            return try {
                val result = block(conn)
                conn.commit()
                result
            } catch (t: Throwable) {
                runCatching { conn.rollback() }
                throw t
            }
        }
    }

    override fun record(entry: TelefamAuditRecord) {
        runCatching {
            withServiceRole { conn ->
                conn.prepareStatement(
                    """
                    INSERT INTO telefam_audit_logs
                        (event_id, user_id, action, outcome, phone_hash, device_fp_hash, ip_fp_hash, risk_score, metadata_json, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?)
                    """.trimIndent()
                ).use { stmt ->
                    stmt.setObject(1, UUID.fromString(entry.eventId))
                    stmt.setObject(2, entry.userId?.let(UUID::fromString))
                    stmt.setString(3, entry.action)
                    stmt.setString(4, entry.outcome)
                    stmt.setString(5, entry.phoneHash)
                    stmt.setString(6, entry.deviceFpHash)
                    stmt.setString(7, entry.ipFpHash)
                    stmt.setInt(8, entry.riskScore)
                    stmt.setString(9, """{"detail":"${entry.detail.replace("\"", "'")}"}""")
                    stmt.setTimestamp(10, Timestamp.from(entry.createdAt))
                    stmt.executeUpdate()
                }
            }
        }
    }

    override fun snapshot(): List<TelefamAuditRecord> = emptyList()
}

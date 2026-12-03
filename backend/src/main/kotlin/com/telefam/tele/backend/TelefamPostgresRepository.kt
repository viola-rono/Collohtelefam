package com.telefam.tele.backend

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.sql.Connection
import java.sql.Timestamp
import java.util.UUID

interface TelefamStatePersistence {
    fun loadState(): String?
    fun saveState(snapshotJson: String)
    fun healthCheck(): Boolean
}

interface TelefamMediaPersistence {
    fun saveMedia(media: TelefamMediaSanitizer.StoredMediaObject)
    fun loadAllMedia(): List<TelefamMediaSanitizer.StoredMediaObject>
}

class TelefamPostgresRepository(
    jdbcUrl: String,
    username: String,
    password: String
) : TelefamAuditSink, TelefamStatePersistence, TelefamMediaPersistence, AutoCloseable {

    private val dataSource: HikariDataSource

    init {
        val config = HikariConfig().apply {
            this.jdbcUrl = jdbcUrl
            this.username = username
            this.password = password
            maximumPoolSize = 12
            minimumIdle = 1
            connectionTimeout = 5_000
            validationTimeout = 3_000
            idleTimeout = 300_000
            maxLifetime = 900_000
            isAutoCommit = false
            poolName = "telefam-postgres"
        }
        dataSource = HikariDataSource(config)
    }

    private fun <T> inTransaction(block: (Connection) -> T): T {
        dataSource.connection.use { conn ->
            return try {
                val value = block(conn)
                conn.commit()
                value
            } catch (t: Throwable) {
                runCatching { conn.rollback() }
                throw t
            }
        }
    }

    override fun loadState(): String? = inTransaction { conn ->
        conn.prepareStatement(
            "SELECT state_json::text FROM telefam_backend.state WHERE state_key = 'primary'"
        ).use { stmt ->
            stmt.executeQuery().use { rs -> if (rs.next()) rs.getString(1) else null }
        }
    }

    override fun saveState(snapshotJson: String) {
        inTransaction { conn ->
            conn.prepareStatement(
                """
                INSERT INTO telefam_backend.state AS stored (state_key, state_json, revision, updated_at)
                VALUES ('primary', ?::jsonb, 1, NOW())
                ON CONFLICT (state_key) DO UPDATE
                    SET state_json = EXCLUDED.state_json,
                        revision = stored.revision + 1,
                        updated_at = NOW()
                """.trimIndent()
            ).use { stmt ->
                stmt.setString(1, snapshotJson)
                stmt.executeUpdate()
            }
        }
    }

    override fun healthCheck(): Boolean = runCatching {
        inTransaction { conn ->
            conn.prepareStatement("SELECT 1").use { stmt ->
                stmt.executeQuery().use { rs -> rs.next() && rs.getInt(1) == 1 }
            }
        }
    }.getOrDefault(false)

    override fun saveMedia(media: TelefamMediaSanitizer.StoredMediaObject) {
        inTransaction { conn ->
            conn.prepareStatement(
                """
                INSERT INTO telefam_backend.media
                    (media_id, owner_user_id, media_type, slot_index, sha256, width, height, content, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, NOW())
                ON CONFLICT (media_id) DO UPDATE SET
                    owner_user_id = EXCLUDED.owner_user_id,
                    media_type = EXCLUDED.media_type,
                    slot_index = EXCLUDED.slot_index,
                    sha256 = EXCLUDED.sha256,
                    width = EXCLUDED.width,
                    height = EXCLUDED.height,
                    content = EXCLUDED.content
                """.trimIndent()
            ).use { stmt ->
                stmt.setString(1, media.mediaId)
                stmt.setString(2, media.userId)
                stmt.setString(3, media.mediaType)
                stmt.setInt(4, media.slotIndex)
                stmt.setString(5, media.sha256)
                stmt.setInt(6, media.width)
                stmt.setInt(7, media.height)
                stmt.setBytes(8, media.bytes)
                stmt.executeUpdate()
            }
        }
    }

    override fun loadAllMedia(): List<TelefamMediaSanitizer.StoredMediaObject> = inTransaction { conn ->
        conn.prepareStatement(
            """
            SELECT media_id, owner_user_id, media_type, slot_index, sha256, width, height, content
            FROM telefam_backend.media
            ORDER BY created_at
            """.trimIndent()
        ).use { stmt ->
            stmt.executeQuery().use { rs ->
                buildList {
                    while (rs.next()) {
                        add(
                            TelefamMediaSanitizer.StoredMediaObject(
                                mediaId = rs.getString("media_id"),
                                userId = rs.getString("owner_user_id"),
                                mediaType = rs.getString("media_type"),
                                slotIndex = rs.getInt("slot_index"),
                                sha256 = rs.getString("sha256"),
                                width = rs.getInt("width"),
                                height = rs.getInt("height"),
                                bytes = rs.getBytes("content")
                            )
                        )
                    }
                }
            }
        }
    }

    override fun record(entry: TelefamAuditRecord) {
        // Audit logging is best-effort; durable application state writes are fail-closed.
        runCatching {
            inTransaction { conn ->
                conn.prepareStatement(
                    """
                    INSERT INTO telefam_backend.audit_logs
                        (event_id, user_id, action, outcome, phone_hash, device_fp_hash,
                         ip_fp_hash, risk_score, metadata_json, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?)
                    """.trimIndent()
                ).use { stmt ->
                    stmt.setObject(1, UUID.fromString(entry.eventId))
                    stmt.setString(2, entry.userId)
                    stmt.setString(3, entry.action)
                    stmt.setString(4, entry.outcome)
                    stmt.setString(5, entry.phoneHash)
                    stmt.setString(6, entry.deviceFpHash)
                    stmt.setString(7, entry.ipFpHash)
                    stmt.setInt(8, entry.riskScore)
                    stmt.setString(9, Json.encodeToString(mapOf("detail" to entry.detail)))
                    stmt.setTimestamp(10, Timestamp.from(entry.createdAt))
                    stmt.executeUpdate()
                }
            }
        }.onFailure { System.err.println("Telefam audit write failed: ${it::class.simpleName}") }
    }

    override fun snapshot(): List<TelefamAuditRecord> = emptyList()

    override fun close() {
        dataSource.close()
    }

    companion object {
        fun fromEnvironment(): TelefamPostgresRepository {
            val raw = System.getenv("TELEFAM_DATABASE_URL")?.takeIf { it.isNotBlank() }
                ?: System.getenv("DATABASE_URL")?.takeIf { it.isNotBlank() }
                ?: error("TELEFAM_DATABASE_URL or DATABASE_URL must be configured")
            val parsed = parsePostgresUrl(raw)
            return TelefamPostgresRepository(parsed.jdbcUrl, parsed.username, parsed.password)
        }

        private data class ParsedPostgresUrl(val jdbcUrl: String, val username: String, val password: String)

        private fun parsePostgresUrl(raw: String): ParsedPostgresUrl {
            if (raw.startsWith("jdbc:postgresql://")) {
                error("Configure TELEFAM_DATABASE_URL as a postgres:// or postgresql:// URI")
            }
            val uri = URI(raw)
            require(uri.scheme == "postgres" || uri.scheme == "postgresql") {
                "Database URL must use postgres:// or postgresql://"
            }
            val userInfo = uri.rawUserInfo ?: error("Database URL is missing credentials")
            val split = userInfo.indexOf(':')
            require(split > 0) { "Database URL is missing username or password" }
            val username = decodeComponent(userInfo.substring(0, split))
            val password = decodeComponent(userInfo.substring(split + 1))
            val authority = uri.rawAuthority.substringAfter('@')
            val path = uri.rawPath.takeIf { !it.isNullOrBlank() } ?: "/railway"
            val query = uri.rawQuery?.let { "?$it" }.orEmpty()
            return ParsedPostgresUrl("jdbc:postgresql://$authority$path$query", username, password)
        }

        private fun decodeComponent(value: String): String =
            URLDecoder.decode(value.replace("+", "%2B"), StandardCharsets.UTF_8)
    }
}

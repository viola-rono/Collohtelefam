package com.telefam.tele.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TelefamProfileDao {
    @Query("SELECT * FROM telefam_cached_profiles WHERE userId = :userId LIMIT 1")
    fun observeProfile(userId: String): Flow<TelefamProfileEntity?>

    @Query("SELECT * FROM telefam_cached_profiles WHERE userId = :userId LIMIT 1")
    suspend fun getProfileOnce(userId: String): TelefamProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(entity: TelefamProfileEntity)

    @Query("SELECT * FROM telefam_pending_sync_ops WHERE userId = :userId ORDER BY createdAtMs ASC")
    suspend fun getPendingOps(userId: String): List<TelefamPendingSyncEntity>

    @Query("SELECT * FROM telefam_pending_sync_ops ORDER BY createdAtMs ASC")
    suspend fun getAllPendingOps(): List<TelefamPendingSyncEntity>

    @Query("SELECT COUNT(*) FROM telefam_pending_sync_ops WHERE userId = :userId")
    fun observePendingCount(userId: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPendingOp(op: TelefamPendingSyncEntity)

    @Query("DELETE FROM telefam_pending_sync_ops WHERE opId = :opId")
    suspend fun deletePendingOp(opId: String)

    @Query("DELETE FROM telefam_cached_profiles WHERE userId = :userId")
    suspend fun deleteProfile(userId: String)

    @Query("DELETE FROM telefam_pending_sync_ops WHERE userId = :userId")
    suspend fun deletePendingOpsForUser(userId: String)

    @Query("SELECT * FROM telefam_cached_contacts WHERE viewerUserId = :viewerUserId ORDER BY displayOrder ASC, updatedAtMs DESC")
    fun observeCachedContacts(viewerUserId: String): Flow<List<TelefamCachedContactEntity>>

    @Query("SELECT * FROM telefam_cached_contacts WHERE viewerUserId = :viewerUserId ORDER BY displayOrder ASC, updatedAtMs DESC")
    suspend fun getCachedContactsOnce(viewerUserId: String): List<TelefamCachedContactEntity>

    @Query("SELECT * FROM telefam_cached_contacts WHERE viewerUserId = :viewerUserId AND userId = :targetUserId LIMIT 1")
    suspend fun getCachedContact(viewerUserId: String, targetUserId: String): TelefamCachedContactEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedContacts(entities: List<TelefamCachedContactEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedContact(entity: TelefamCachedContactEntity)

    @Query("DELETE FROM telefam_cached_contacts WHERE viewerUserId = :viewerUserId AND userId = :targetUserId")
    suspend fun deleteCachedContact(viewerUserId: String, targetUserId: String)

    @Query("DELETE FROM telefam_cached_contacts WHERE viewerUserId = :viewerUserId")
    suspend fun deleteCachedContactsForViewer(viewerUserId: String)

    @Query("SELECT * FROM telefam_cached_settings WHERE userId = :userId LIMIT 1")
    fun observeSettings(userId: String): Flow<TelefamUserSettingsEntity?>

    @Query("SELECT * FROM telefam_cached_settings WHERE userId = :userId LIMIT 1")
    suspend fun getSettingsOnce(userId: String): TelefamUserSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(entity: TelefamUserSettingsEntity)

    @Query("DELETE FROM telefam_cached_settings WHERE userId = :userId")
    suspend fun deleteSettings(userId: String)
}

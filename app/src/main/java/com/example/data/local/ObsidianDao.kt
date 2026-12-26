package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ObsidianDao {
    @Query("SELECT * FROM detected_apps ORDER BY label COLLATE NOCASE ASC")
    fun observeAllApps(): Flow<List<DetectedAppEntity>>

    @Query("SELECT * FROM detected_apps")
    suspend fun getAllAppsOnce(): List<DetectedAppEntity>

    @Query("SELECT * FROM detected_apps WHERE packageName = :pkg LIMIT 1")
    suspend fun getAppByPackage(pkg: String): DetectedAppEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertApps(apps: List<DetectedAppEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertApp(app: DetectedAppEntity)

    @Query("DELETE FROM detected_apps WHERE packageName IN (:packages)")
    suspend fun deleteApps(packages: List<String>)

    @Query("UPDATE detected_apps SET customThemeId = :themeId, keepOriginal = :keepOriginal WHERE packageName = :pkg")
    suspend fun updateAppOverride(pkg: String, themeId: String?, keepOriginal: Boolean)

    @Query("UPDATE detected_apps SET isPinned = :pinned WHERE packageName = :pkg")
    suspend fun setAppPinned(pkg: String, pinned: Boolean)

    @Query("UPDATE detected_apps SET isNewAutoDetected = 0 WHERE packageName = :pkg")
    suspend fun acknowledgeNewApp(pkg: String)

    @Query("UPDATE detected_apps SET isNewAutoDetected = 0")
    suspend fun acknowledgeAllNewApps()

    @Query("SELECT * FROM detection_events ORDER BY timestamp DESC LIMIT 80")
    fun observeDetectionEvents(): Flow<List<DetectionEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: DetectionEventEntity)

    @Query("DELETE FROM detection_events")
    suspend fun clearEvents()
}

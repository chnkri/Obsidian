package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "detected_apps")
data class DetectedAppEntity(
    @PrimaryKey val packageName: String,
    val label: String,
    val versionName: String,
    val firstSeenAt: Long,
    val lastUpdatedAt: Long,
    val isNewAutoDetected: Boolean = false,
    val customThemeId: String? = null,
    val keepOriginal: Boolean = false,
    val isPinned: Boolean = false,
)

@Entity(tableName = "detection_events")
data class DetectionEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val appLabel: String,
    val eventType: String, // "INSTALLED", "UPDATED", "REMOVED"
    val appliedThemeId: String,
    val timestamp: Long,
)

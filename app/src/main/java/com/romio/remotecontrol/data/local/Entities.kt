// language: Kotlin, file: data/local/Entities.kt, target: Android Room
package com.romio.remotecontrol.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "dialogs")
data class DialogEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String = "ROMIO MODZ",
    val message: String = "",
    val imageUrl: String = "",
    val background: String = "",
    val buttonsJson: String = "[]",
    val enabled: Boolean = true,
    val visible: Boolean = true,
    val priority: Int = 0,
    val expiresAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "features")
data class FeatureEntity(
    @PrimaryKey val key: String,
    val label: String,
    val enabled: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * A saved project folder shown on Home. Content can be JSON, C++, DEX or any
 * plain text payload. Raw URL is filled in after a successful GitHub publish.
 * A locked project cannot be edited, republished or deleted until unlocked.
 */
@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: String = "JSON",
    val content: String = "",
    val rawUrl: String = "",
    val publishedPath: String = "",
    /** GitHub repository owned by this project; keeps the raw link stable. */
    @ColumnInfo(defaultValue = "")
    val repoName: String = "",
    val locked: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "json_docs")
data class JsonDocEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val content: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_urls")
data class SavedUrlEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val project: String,
    val url: String,
    val lastSync: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "publish_history")
data class PublishHistoryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val project: String,
    val rawUrl: String,
    val version: Int,
    val status: String,
    val json: String,
    val timestamp: Long = System.currentTimeMillis()
)

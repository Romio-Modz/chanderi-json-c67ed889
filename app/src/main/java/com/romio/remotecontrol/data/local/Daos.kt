// language: Kotlin, file: data/local/Daos.kt, target: Android Room
package com.romio.remotecontrol.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface DialogDao {
    @Query("SELECT * FROM dialogs ORDER BY priority DESC, updatedAt DESC")
    fun observeAll(): Flow<List<DialogEntity>>

    @Query("SELECT * FROM dialogs WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): DialogEntity?

    @Upsert
    suspend fun upsert(dialog: DialogEntity)

    @Delete
    suspend fun delete(dialog: DialogEntity)

    @Query("DELETE FROM dialogs WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface FeatureDao {
    @Query("SELECT * FROM features ORDER BY key ASC")
    fun observeAll(): Flow<List<FeatureEntity>>

    @Upsert
    suspend fun upsert(feature: FeatureEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(features: List<FeatureEntity>)

    @Query("DELETE FROM features WHERE `key` = :key")
    suspend fun deleteByKey(key: String)
}

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): ProjectEntity?

    @Query("SELECT * FROM projects")
    suspend fun allOnce(): List<ProjectEntity>

    @Upsert
    suspend fun upsert(project: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface JsonDocDao {
    @Query("SELECT * FROM json_docs ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<JsonDocEntity>>

    @Query("SELECT * FROM json_docs WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): JsonDocEntity?

    @Upsert
    suspend fun upsert(doc: JsonDocEntity)

    @Query("DELETE FROM json_docs WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface SavedUrlDao {
    @Query("SELECT * FROM saved_urls ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SavedUrlEntity>>

    @Query("SELECT * FROM saved_urls WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): SavedUrlEntity?

    @Upsert
    suspend fun upsert(row: SavedUrlEntity)

    @Delete
    suspend fun delete(row: SavedUrlEntity)
}

@Dao
interface PublishHistoryDao {
    @Query("SELECT * FROM publish_history ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<PublishHistoryEntity>>

    @Query("SELECT * FROM publish_history ORDER BY timestamp DESC LIMIT 1")
    suspend fun latest(): PublishHistoryEntity?

    @Query("SELECT * FROM publish_history WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): PublishHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(row: PublishHistoryEntity)

    @Query("DELETE FROM publish_history")
    suspend fun clear()
}

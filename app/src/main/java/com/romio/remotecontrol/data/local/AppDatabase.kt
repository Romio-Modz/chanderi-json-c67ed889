// language: Kotlin, file: data/local/AppDatabase.kt, target: Android Room
package com.romio.remotecontrol.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        DialogEntity::class,
        FeatureEntity::class,
        JsonDocEntity::class,
        SavedUrlEntity::class,
        PublishHistoryEntity::class,
        ProjectEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dialogDao(): DialogDao
    abstract fun featureDao(): FeatureDao
    abstract fun jsonDocDao(): JsonDocDao
    abstract fun savedUrlDao(): SavedUrlDao
    abstract fun historyDao(): PublishHistoryDao
    abstract fun projectDao(): ProjectDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        /** v2 adds the project folders table; existing local data is preserved. */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `projects` (" +
                        "`id` TEXT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`type` TEXT NOT NULL, " +
                        "`content` TEXT NOT NULL, " +
                        "`rawUrl` TEXT NOT NULL, " +
                        "`publishedPath` TEXT NOT NULL, " +
                        "`locked` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
            }
        }

        /** v3 stores each project's own GitHub repository name so its link never changes. */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `projects` ADD COLUMN `repoName` TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "romio_remote.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { instance = it }
            }
    }
}

package com.example.myrhythm

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.security.MessageDigest

@Database(
    entities = [
        SettingsEntity::class,
        PlanEntity::class,
        PlanExerciseEntity::class,
        WorkoutEntity::class,
        WorkoutExerciseEntity::class,
        WorkoutSetEntity::class,
        SyncStateEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class RhythmDatabase : RoomDatabase() {

    abstract fun rhythmDao(): RhythmDao

    companion object {

        private val instances =
            mutableMapOf<String, RhythmDatabase>()

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sync_state` (
                        `id` INTEGER NOT NULL,
                        `baseRevision` TEXT,
                        `localRevision` TEXT NOT NULL,
                        `dirty` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        @Synchronized
        fun get(
            context: Context,
            ownerKey: String
        ): RhythmDatabase {
            val ownerHash = MessageDigest
                .getInstance("SHA-256")
                .digest(ownerKey.toByteArray(Charsets.UTF_8))
                .joinToString("") {
                    "%02x".format(it.toInt() and 0xff)
                }

            val databaseName = "myrhythm_$ownerHash.db"

            return instances.getOrPut(databaseName) {
                Room.databaseBuilder(
                    context.applicationContext,
                    RhythmDatabase::class.java,
                    databaseName
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
            }
        }
    }
}
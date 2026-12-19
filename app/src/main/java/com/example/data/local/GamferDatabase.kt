package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CoupleSpaceEntity::class,
        WheelSliceEntity::class,
        SpinHistoryEntity::class,
        LoveNoteEntity::class,
        CoupleMemoryEntity::class,
        BucketItemEntity::class,
        CountdownEventEntity::class,
        CoupleQuestionEntity::class,
        LoveJarNoteEntity::class,
        ChatMessageEntity::class,
        LocationLogEntity::class,
        StepLogEntity::class,
        StepMinuteLogEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class GamferDatabase : RoomDatabase() {
    abstract fun gamferDao(): GamferDao

    companion object {
        @Volatile
        private var INSTANCE: GamferDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE couple_profile ADD COLUMN lastTouchEmoji TEXT NOT NULL DEFAULT '💓'")
                db.execSQL("ALTER TABLE couple_profile ADD COLUMN lastTouchLabel TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE couple_profile ADD COLUMN lastTouchAtMillis INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE couple_profile ADD COLUMN spicyWheelPinLocked INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE couple_profile ADD COLUMN v2Seeded INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE wheel_slices ADD COLUMN wheelMode TEXT NOT NULL DEFAULT 'CLASSIC'")
                db.execSQL("ALTER TABLE spin_history ADD COLUMN wheelMode TEXT NOT NULL DEFAULT 'CLASSIC'")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS couple_questions (
                        id TEXT NOT NULL PRIMARY KEY,
                        question TEXT NOT NULL,
                        ownerAnswer TEXT NOT NULL,
                        partnerAnswer TEXT NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS love_jar_notes (
                        id TEXT NOT NULL PRIMARY KEY,
                        authorName TEXT NOT NULL,
                        message TEXT NOT NULL,
                        category TEXT NOT NULL,
                        openedCount INTEGER NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS love_coupons")
                db.execSQL("ALTER TABLE couple_profile ADD COLUMN appLockEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE couple_profile ADD COLUMN appLockPinHash TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE couple_profile ADD COLUMN appLockSalt TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE memories ADD COLUMN photoPathsRaw TEXT NOT NULL DEFAULT '[]'")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS chat_messages (
                        id TEXT NOT NULL PRIMARY KEY,
                        senderRole TEXT NOT NULL,
                        senderName TEXT NOT NULL,
                        text TEXT NOT NULL,
                        photoPath TEXT NOT NULL DEFAULT '',
                        liked INTEGER NOT NULL DEFAULT 0,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS location_logs (
                        id TEXT NOT NULL PRIMARY KEY,
                        userName TEXT NOT NULL,
                        activeRole TEXT NOT NULL,
                        latitude REAL NOT NULL,
                        longitude REAL NOT NULL,
                        accuracyMeters REAL NOT NULL,
                        provider TEXT NOT NULL,
                        addressLabel TEXT NOT NULL,
                        recordedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS step_logs (
                        id TEXT NOT NULL PRIMARY KEY,
                        dateKey TEXT NOT NULL,
                        userName TEXT NOT NULL,
                        activeRole TEXT NOT NULL,
                        stepCount INTEGER NOT NULL,
                        sensorType TEXT NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS step_minute_logs (
                        id TEXT NOT NULL PRIMARY KEY,
                        dateKey TEXT NOT NULL,
                        minuteKey TEXT NOT NULL,
                        minuteStartMillis INTEGER NOT NULL,
                        userName TEXT NOT NULL,
                        activeRole TEXT NOT NULL,
                        stepCount INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE location_logs ADD COLUMN speedMps REAL NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE location_logs ADD COLUMN bearingDeg REAL NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE couple_profile ADD COLUMN ownerPasswordHash TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE couple_profile ADD COLUMN ownerPasswordSalt TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE couple_profile ADD COLUMN partnerPasswordHash TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE couple_profile ADD COLUMN partnerPasswordSalt TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE couple_profile ADD COLUMN loggedInRole TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): GamferDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GamferDatabase::class.java,
                    "gamfer_database"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7
                    )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

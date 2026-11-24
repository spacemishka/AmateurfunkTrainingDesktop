package com.spacemishka.app.amateurfunktraining.feature.morse.data.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.spacemishka.app.amateurfunktraining.feature.morse.data.AchievementDao
import com.spacemishka.app.amateurfunktraining.feature.morse.data.MorseInvalidationTracker
import com.spacemishka.app.amateurfunktraining.feature.morse.data.UserProfileDao
import com.spacemishka.app.amateurfunktraining.feature.morse.data.UserStatisticDao

/**
 * MORSE-DESKTOP: sqlite-jdbc stand-in for the Room database. Table names and columns match the
 * Android schema (version 4); the destructive-migration behaviour of the Android build is kept.
 */
class MorseDatabase private constructor(context: Context) {
    private val tracker = MorseInvalidationTracker()

    private val helper =
        object : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {
            override fun onConfigure(db: SQLiteDatabase) {
                db.setForeignKeyConstraintsEnabled(true)
            }

            override fun onCreate(db: SQLiteDatabase) {
                db.beginTransaction()
                try {
                    db.execSQL(SCHEMA_PROFILES)
                    db.execSQL(SCHEMA_STATISTICS)
                    db.execSQL(SCHEMA_ACHIEVEMENTS)
                    db.setTransactionSuccessful()
                } finally {
                    db.endTransaction()
                }
            }

            override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
                db.execSQL("DROP TABLE IF EXISTS achievements")
                db.execSQL("DROP TABLE IF EXISTS user_statistics")
                db.execSQL("DROP TABLE IF EXISTS user_profiles")
                onCreate(db)
            }
        }

    private val database: SQLiteDatabase get() = helper.writableDatabase

    fun userProfileDao() = UserProfileDao(::database, tracker)

    fun userStatisticDao() = UserStatisticDao(::database, tracker)

    fun achievementDao() = AchievementDao(::database, tracker)

    fun close() {
        helper.close()
    }

    companion object {
        private const val DATABASE_NAME = "morse_trainer_database"
        private const val DATABASE_VERSION = 4

        private const val SCHEMA_PROFILES =
            "CREATE TABLE IF NOT EXISTS user_profiles (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT NOT NULL UNIQUE, " +
                "currentKochLevel INTEGER NOT NULL DEFAULT 1, " +
                "speedWpm INTEGER NOT NULL DEFAULT 20, " +
                "effectiveSpeedWpm INTEGER NOT NULL DEFAULT 10, " +
                "toneFrequencyHz INTEGER NOT NULL DEFAULT 600, " +
                "volume INTEGER NOT NULL DEFAULT 80, " +
                "customSequence TEXT NOT NULL, " +
                "audioProfile TEXT NOT NULL DEFAULT 'SINE', " +
                "preferredLanguage TEXT NOT NULL DEFAULT 'SYSTEM', " +
                "kochWindowSize INTEGER NOT NULL DEFAULT 20)"

        private const val SCHEMA_STATISTICS =
            "CREATE TABLE IF NOT EXISTS user_statistics (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "profileId INTEGER NOT NULL, " +
                "character TEXT NOT NULL, " +
                "attempts INTEGER NOT NULL DEFAULT 0, " +
                "correct INTEGER NOT NULL DEFAULT 0, " +
                "lastAccuracy REAL NOT NULL DEFAULT 0, " +
                "UNIQUE(profileId, character), " +
                "FOREIGN KEY(profileId) REFERENCES user_profiles(id) ON DELETE CASCADE)"

        private const val SCHEMA_ACHIEVEMENTS =
            "CREATE TABLE IF NOT EXISTS achievements (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "profileId INTEGER NOT NULL, " +
                "achievementKey TEXT NOT NULL, " +
                "unlockedTimestamp INTEGER NOT NULL, " +
                "UNIQUE(profileId, achievementKey), " +
                "FOREIGN KEY(profileId) REFERENCES user_profiles(id) ON DELETE CASCADE)"

        @Volatile
        private var instance: MorseDatabase? = null

        fun getDatabase(context: Context): MorseDatabase =
            instance ?: synchronized(this) {
                instance ?: MorseDatabase(context.applicationContext).also { instance = it }
            }
    }
}

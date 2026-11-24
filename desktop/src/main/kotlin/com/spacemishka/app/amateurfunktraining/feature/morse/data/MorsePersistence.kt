package com.spacemishka.app.amateurfunktraining.feature.morse.data

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.spacemishka.app.amateurfunktraining.feature.morse.data.entity.Achievement
import com.spacemishka.app.amateurfunktraining.feature.morse.data.entity.UserProfile
import com.spacemishka.app.amateurfunktraining.feature.morse.data.entity.UserStatistic
import android.content.ContentValues
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow

/** MORSE-DESKTOP: replaces Room's invalidation tracker; writes bump a counter and queries re-run. */
@OptIn(ExperimentalCoroutinesApi::class)
class MorseInvalidationTracker {
    private val version = MutableStateFlow(0L)

    fun notifyChanged() {
        version.value += 1
    }

    fun <T> queryFlow(query: () -> List<T>): Flow<List<T>> =
        version.flatMapLatest { flow { emit(query()) } }
}

private inline fun <T> Cursor.useRows(block: (Cursor) -> T): T {
    try {
        return block(this)
    } finally {
        close()
    }
}

private fun Cursor.string(name: String): String = getString(getColumnIndexOrThrow(name))
private fun Cursor.int(name: String): Int = getInt(getColumnIndexOrThrow(name))
private fun Cursor.long(name: String): Long = getLong(getColumnIndexOrThrow(name))
private fun Cursor.float(name: String): Float = getFloat(getColumnIndexOrThrow(name))

class UserProfileDao(
    private val database: () -> SQLiteDatabase,
    private val tracker: MorseInvalidationTracker,
) {
    fun getAllProfiles(): Flow<List<UserProfile>> = tracker.queryFlow {
        database().rawQuery("SELECT * FROM user_profiles ORDER BY name ASC", null).useRows { cursor ->
            val profiles = mutableListOf<UserProfile>()
            while (cursor.moveToNext()) profiles.add(cursor.toProfile())
            profiles
        }
    }

    fun getProfileById(id: Long): UserProfile? =
        database()
            .rawQuery("SELECT * FROM user_profiles WHERE id = ? LIMIT 1", arrayOf(id.toString()))
            .useRows { cursor -> if (cursor.moveToFirst()) cursor.toProfile() else null }

    fun insertProfile(profile: UserProfile): Long {
        val id = database().insertWithOnConflict(
            "user_profiles",
            null,
            profile.toValues(),
            SQLiteDatabase.CONFLICT_REPLACE,
        )
        tracker.notifyChanged()
        return id
    }

    fun updateProfile(profile: UserProfile) {
        database().update("user_profiles", profile.toValues(), "id = ?", arrayOf(profile.id.toString()))
        tracker.notifyChanged()
    }

    fun deleteProfile(profile: UserProfile) {
        database().delete("user_profiles", "id = ?", arrayOf(profile.id.toString()))
        tracker.notifyChanged()
    }

    private fun Cursor.toProfile() = UserProfile(
        id = long("id"),
        name = string("name"),
        currentKochLevel = int("currentKochLevel"),
        speedWpm = int("speedWpm"),
        effectiveSpeedWpm = int("effectiveSpeedWpm"),
        toneFrequencyHz = int("toneFrequencyHz"),
        volume = int("volume"),
        customSequence = string("customSequence"),
        audioProfile = string("audioProfile"),
        preferredLanguage = string("preferredLanguage"),
        kochWindowSize = int("kochWindowSize"),
    )

    private fun UserProfile.toValues() = ContentValues().apply {
        put("name", name)
        put("currentKochLevel", currentKochLevel)
        put("speedWpm", speedWpm)
        put("effectiveSpeedWpm", effectiveSpeedWpm)
        put("toneFrequencyHz", toneFrequencyHz)
        put("volume", volume)
        put("customSequence", customSequence)
        put("audioProfile", audioProfile)
        put("preferredLanguage", preferredLanguage)
        put("kochWindowSize", kochWindowSize)
    }
}

class UserStatisticDao(
    private val database: () -> SQLiteDatabase,
    private val tracker: MorseInvalidationTracker,
) {
    fun getStatisticsForProfile(profileId: Long): Flow<List<UserStatistic>> = tracker.queryFlow {
        database()
            .rawQuery("SELECT * FROM user_statistics WHERE profileId = ?", arrayOf(profileId.toString()))
            .useRows { cursor ->
                val statistics = mutableListOf<UserStatistic>()
                while (cursor.moveToNext()) statistics.add(cursor.toStatistic())
                statistics
            }
    }

    fun getStatisticForCharacter(profileId: Long, character: String): UserStatistic? =
        database()
            .rawQuery(
                "SELECT * FROM user_statistics WHERE profileId = ? AND character = ? LIMIT 1",
                arrayOf(profileId.toString(), character),
            )
            .useRows { cursor -> if (cursor.moveToFirst()) cursor.toStatistic() else null }

    fun insertStatistic(statistic: UserStatistic): Long {
        val id = database().insertWithOnConflict(
            "user_statistics",
            null,
            statistic.toValues(),
            SQLiteDatabase.CONFLICT_REPLACE,
        )
        tracker.notifyChanged()
        return id
    }

    fun updateStatistic(statistic: UserStatistic) {
        database().update(
            "user_statistics",
            statistic.toValues(),
            "id = ?",
            arrayOf(statistic.id.toString()),
        )
        tracker.notifyChanged()
    }

    fun deleteStatisticsForProfile(profileId: Long) {
        database().delete("user_statistics", "profileId = ?", arrayOf(profileId.toString()))
        tracker.notifyChanged()
    }

    private fun Cursor.toStatistic() = UserStatistic(
        id = long("id"),
        profileId = long("profileId"),
        character = string("character"),
        attempts = int("attempts"),
        correct = int("correct"),
        lastAccuracy = float("lastAccuracy"),
    )

    private fun UserStatistic.toValues() = ContentValues().apply {
        put("profileId", profileId)
        put("character", character)
        put("attempts", attempts)
        put("correct", correct)
        put("lastAccuracy", lastAccuracy)
    }
}

class AchievementDao(
    private val database: () -> SQLiteDatabase,
    private val tracker: MorseInvalidationTracker,
) {
    fun getAchievementsForProfile(profileId: Long): Flow<List<Achievement>> = tracker.queryFlow {
        database()
            .rawQuery("SELECT * FROM achievements WHERE profileId = ?", arrayOf(profileId.toString()))
            .useRows { cursor ->
                val achievements = mutableListOf<Achievement>()
                while (cursor.moveToNext()) achievements.add(cursor.toAchievement())
                achievements
            }
    }

    fun hasAchievement(profileId: Long, key: String): Boolean =
        database()
            .rawQuery(
                "SELECT COUNT(*) FROM achievements WHERE profileId = ? AND achievementKey = ?",
                arrayOf(profileId.toString(), key),
            )
            .useRows { cursor -> cursor.moveToFirst() && cursor.getInt(0) > 0 }

    fun insertAchievement(achievement: Achievement): Long {
        val id = database().insertWithOnConflict(
            "achievements",
            null,
            ContentValues().apply {
                put("profileId", achievement.profileId)
                put("achievementKey", achievement.achievementKey)
                put("unlockedTimestamp", achievement.unlockedTimestamp)
            },
            SQLiteDatabase.CONFLICT_IGNORE,
        )
        tracker.notifyChanged()
        return id
    }

    fun deleteAchievementsForProfile(profileId: Long) {
        database().delete("achievements", "profileId = ?", arrayOf(profileId.toString()))
        tracker.notifyChanged()
    }

    private fun Cursor.toAchievement() = Achievement(
        id = long("id"),
        profileId = long("profileId"),
        achievementKey = string("achievementKey"),
        unlockedTimestamp = long("unlockedTimestamp"),
    )
}

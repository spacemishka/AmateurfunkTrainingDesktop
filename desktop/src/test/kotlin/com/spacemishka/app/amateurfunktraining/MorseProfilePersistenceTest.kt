package com.spacemishka.app.amateurfunktraining

import android.app.desktopApplication
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.spacemishka.app.amateurfunktraining.desktop.DesktopRuntime
import com.spacemishka.app.amateurfunktraining.feature.morse.data.database.MorseDatabase
import com.spacemishka.app.amateurfunktraining.feature.morse.data.entity.UserProfile
import java.io.File
import java.sql.DriverManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The Android `MorseDatabase` wraps its schema creation in a transaction. The JVM SQLite shim used
 * to answer `beginTransaction()` with an explicit `BEGIN` on top of the transaction sqlite-jdbc
 * already opens when auto-commit is turned off, so the schema never materialised: the app created a
 * zero-byte `morse_trainer_database` file and every profile query failed with "no such table",
 * which the UI surfaced as "clicking Profil erstellen does nothing".
 *
 * The second half of the bug: `UserProfileDao.getProfileById` reads through `Cursor.moveToFirst()`,
 * which the shim implemented with `ResultSet.absolute()`. sqlite-jdbc cursors are forward-only
 * (scroll-sensitive result sets are unsupported), so the call failed and every profile lookup
 * returned null — the create-profile flow never selected the profile it had just inserted.
 */
class MorseProfilePersistenceTest {

    @Test
    fun `schema survives onCreate wrapped in a transaction`() {
        val helper = object : SQLiteOpenHelper(null, null, null, 1) {
            override fun onCreate(db: SQLiteDatabase) {
                db.beginTransaction()
                try {
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS marker (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL)",
                    )
                    db.setTransactionSuccessful()
                } finally {
                    db.endTransaction()
                }
            }

            override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }

        val cursor = helper.writableDatabase.rawQuery(
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'marker'",
            null,
        )
        val tables = mutableListOf<String>()
        while (cursor.moveToNext()) tables.add(cursor.getString(0))
        cursor.close()

        assertEquals(listOf("marker"), tables)
    }

    @Test
    fun `created profile is readable and stored in the morse sqlite file`() {
        val dao = MorseDatabase.getDatabase(desktopApplication()).userProfileDao()
        val name = "persist-test-${System.nanoTime()}"

        val id = dao.insertProfile(UserProfile(name = name))
        assertTrue("insert must return the new row id", id > 0L)
        assertEquals(name, dao.getProfileById(id)?.name)
        assertTrue(
            "profile list flow must contain the new profile",
            runBlocking { dao.getAllProfiles().first() }.any { it.id == id },
        )

        val dbFile = File(DesktopRuntime.filesDir, MORSE_DB_NAME)
        assertTrue("morse database file missing: ${dbFile.absolutePath}", dbFile.length() > 0L)
        DriverManager.getConnection("jdbc:sqlite:${dbFile.absolutePath}").use { connection ->
            connection.createStatement().executeQuery(
                "SELECT name FROM user_profiles WHERE id = $id",
            ).use { rs ->
                assertTrue("profile is not stored in the sqlite file", rs.next())
                assertEquals(name, rs.getString(1))
            }
        }

        dao.deleteProfile(UserProfile(id = id, name = name))
        assertNull("deleted profile must be gone", dao.getProfileById(id))
        assertFalse(
            "deleted profile must leave the flow",
            runBlocking { dao.getAllProfiles().first() }.any { it.id == id },
        )
    }

    private companion object {
        const val MORSE_DB_NAME = "morse_trainer_database"
    }
}

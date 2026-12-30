package android.database.sqlite

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.SQLiteCursor
import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import java.sql.Statement

class SQLiteDatabase internal constructor(internal val connection: Connection) {
    var isOpen: Boolean = true
        private set

    val isReadOnly: Boolean get() = connection.isReadOnly

    private var transactionDepth: Int = 0
    private var savepointCounter: Int = 0
    private var currentSavepoint: String? = null
    private var markedSuccessful: Boolean = false

    fun rawQuery(sql: String, selectionArgs: Array<out String>?): Cursor =
        query(sql, selectionArgs)

    fun rawQuery(sql: String, selectionArgs: Array<out String>?, factory: Any?): Cursor =
        query(sql, selectionArgs)

    private fun query(sql: String, selectionArgs: Array<out String>?): Cursor {
        val statement = connection.prepareStatement(sql)
        selectionArgs?.forEachIndexed { index, arg -> statement.setString(index + 1, arg) }
        return SQLiteCursor(statement, statement.executeQuery())
    }

    fun execSQL(sql: String) {
        connection.createStatement().use { statement -> statement.execute(sql) }
    }

    fun execSQL(sql: String, bindArgs: Array<out Any?>) {
        connection.prepareStatement(sql).use { statement ->
            bindArgs.forEachIndexed { index, arg -> statement.setObject(index + 1, arg) }
            statement.executeUpdate()
        }
    }

    fun insertWithOnConflict(
        table: String,
        nullColumnHack: String?,
        initialValues: ContentValues?,
        conflictAlgorithm: Int,
    ): Long {
        val values = initialValues?.valueSet()?.toList().orEmpty()
        if (values.isEmpty()) {
            execSQL("INSERT INTO $table VALUES ()")
            return lastInsertId()
        }
        val columns = values.joinToString(", ") { it.key }
        val placeholders = values.joinToString(", ") { "?" }
        val sql = buildString {
            append("INSERT ")
            append(conflictClause(conflictAlgorithm))
            append("INTO $table ($columns) VALUES ($placeholders)")
        }
        connection.prepareStatement(sql).use { statement ->
            values.forEachIndexed { index, entry -> statement.setObject(index + 1, entry.value) }
            statement.executeUpdate()
        }
        return lastInsertId()
    }

    fun update(
        table: String,
        values: ContentValues?,
        whereClause: String?,
        whereArgs: Array<out String>?,
    ): Int {
        val entries = values?.valueSet()?.toList().orEmpty()
        if (entries.isEmpty()) return 0
        val assignments = entries.joinToString(", ") { "${it.key} = ?" }
        val sql = buildString {
            append("UPDATE $table SET $assignments")
            if (!whereClause.isNullOrBlank()) append(" WHERE $whereClause")
        }
        connection.prepareStatement(sql).use { statement ->
            var index = 1
            entries.forEach { entry -> statement.setObject(index++, entry.value) }
            whereArgs?.forEach { arg -> statement.setString(index++, arg) }
            return statement.executeUpdate()
        }
    }

    fun delete(table: String, whereClause: String?, whereArgs: Array<out String>?): Int {
        val sql = buildString {
            append("DELETE FROM $table")
            if (!whereClause.isNullOrBlank()) append(" WHERE $whereClause")
        }
        connection.prepareStatement(sql).use { statement ->
            whereArgs?.forEachIndexed { index, arg -> statement.setString(index + 1, arg) }
            return statement.executeUpdate()
        }
    }

    fun setForeignKeyConstraintsEnabled(enabled: Boolean) {
        execSQL("PRAGMA foreign_keys = ${if (enabled) "ON" else "OFF"}")
    }

    fun setJournalMode(mode: String): String = mode

    fun beginTransaction() {
        if (transactionDepth == 0) {
            // sqlite-jdbc starts its transaction as soon as auto-commit is turned off, so an
            // explicit BEGIN afterwards fails with
            // "cannot start a transaction within a transaction" and aborts every schema creation
            // and write batch that the copied repository code wraps in a transaction.
            connection.autoCommit = false
            markedSuccessful = false
        } else {
            currentSavepoint = "sp_${++savepointCounter}"
            connection.createStatement().use { it.execute("SAVEPOINT $currentSavepoint") }
        }
        transactionDepth++
    }

    fun setTransactionSuccessful() {
        markedSuccessful = true
    }

    fun endTransaction() {
        if (transactionDepth <= 0) return
        transactionDepth--
        if (transactionDepth > 0) {
            val savepoint = currentSavepoint ?: return
            connection.createStatement().use { statement ->
                if (markedSuccessful) {
                    statement.execute("RELEASE SAVEPOINT $savepoint")
                } else {
                    statement.execute("ROLLBACK TO SAVEPOINT $savepoint")
                }
                statement.execute("RELEASE SAVEPOINT $savepoint")
            }
            currentSavepoint = savepoint.substringBeforeLast('_').ifEmpty { savepoint }
            return
        }
        try {
            if (markedSuccessful) connection.commit() else connection.rollback()
        } finally {
            markedSuccessful = false
            currentSavepoint = null
            runCatching { connection.autoCommit = true }
        }
    }

    fun compileStatement(sql: String): Statement = connection.prepareStatement(sql)

    fun close() {
        if (!isOpen) return
        isOpen = false
        runCatching { connection.close() }
    }

    private fun lastInsertId(): Long {
        connection.createStatement().use { statement ->
            statement.executeQuery("SELECT last_insert_rowid()").use { rs ->
                return if (rs.next()) rs.getLong(1) else -1L
            }
        }
    }

    private fun conflictClause(algorithm: Int): String = when (algorithm) {
        CONFLICT_REPLACE -> "OR REPLACE "
        CONFLICT_ABORT -> "OR ABORT "
        CONFLICT_FAIL -> "OR FAIL "
        CONFLICT_IGNORE -> "OR IGNORE "
        CONFLICT_ROLLBACK -> "OR ROLLBACK "
        else -> ""
    }

    companion object {
        const val CONFLICT_ROLLBACK = 1
        const val CONFLICT_ABORT = 2
        const val CONFLICT_FAIL = 3
        const val CONFLICT_IGNORE = 4
        const val CONFLICT_REPLACE = 5
    }
}

abstract class SQLiteOpenHelper(
    private val context: Context?,
    private val name: String?,
    private val factory: Any?,
    private val version: Int,
) {
    private var connection: Connection? = null
    private var initialized = false

    val readableDatabase: SQLiteDatabase get() = openDatabase()
    val writableDatabase: SQLiteDatabase get() = openDatabase()

    private fun openDatabase(): SQLiteDatabase {
        connection?.let { existing ->
            if (existing.isValid(0)) return SQLiteDatabase(existing)
        }
        val file = databaseFile()
        file.parentFile?.mkdirs()
        val newConnection = DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}")
        newConnection.autoCommit = true
        newConnection.createStatement().use { it.execute("PRAGMA foreign_keys = ON") }
        if (!initialized) {
            try {
                onConfigure(SQLiteDatabase(newConnection))
                onCreate(SQLiteDatabase(newConnection))
                initialized = true
            } catch (e: Exception) {
                // A half-built database must not be cached: every later query would fail with
                // "no such table" while the real cause (this failure) stays invisible.
                runCatching { newConnection.close() }
                throw e
            }
        }
        connection = newConnection
        return SQLiteDatabase(newConnection)
    }

    fun close() {
        runCatching { connection?.close() }
        connection = null
    }

    private fun databaseFile(): File =
        if (name.isNullOrBlank()) {
            File.createTempFile("sqlite-memory", ".db").apply { deleteOnExit() }
        } else {
            context?.getDatabasePath(name) ?: File(System.getProperty("java.io.tmpdir"), name)
        }

    open fun onConfigure(db: SQLiteDatabase) = Unit
    abstract fun onCreate(db: SQLiteDatabase)
    abstract fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int)
    open fun onOpen(db: SQLiteDatabase) = Unit
}

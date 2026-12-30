package android.database

import java.io.Closeable
import java.sql.ResultSet
import java.sql.Statement

/** Android-shaped cursor over a JDBC result set. */
interface Cursor : Closeable {
    fun getCount(): Int
    fun moveToFirst(): Boolean
    fun moveToLast(): Boolean
    fun moveToPrevious(): Boolean
    fun moveToNext(): Boolean
    fun moveToPosition(position: Int): Boolean
    fun isFirst(): Boolean
    fun isLast(): Boolean
    fun isBeforeFirst(): Boolean
    fun isAfterLast(): Boolean
    fun getColumnIndex(columnName: String): Int
    fun getColumnIndexOrThrow(columnName: String): Int
    fun getColumnName(column: Int): String
    fun getColumnNames(): Array<String>
    fun isNull(column: Int): Boolean
    fun getString(column: Int): String
    fun getInt(column: Int): Int
    fun getLong(column: Int): Long
    fun getShort(column: Int): Short
    fun getFloat(column: Int): Float
    fun getDouble(column: Int): Double
    override fun close()
}

class SQLiteCursor(
    private val statement: Statement,
    private val resultSet: ResultSet,
) : Cursor {
    private val columns: Array<String> = run {
        val meta = resultSet.metaData
        Array(meta.columnCount) { i -> meta.getColumnLabel(i + 1) }
    }
    private val indexByName: Map<String, Int> =
        columns.withIndex().associate { (index, name) -> name to index }

    // sqlite-jdbc result sets are forward-only, so Android's random-access cursor semantics
    // (moveToFirst, getCount, moveToPosition, moveToPrevious) cannot be delegated to
    // ResultSet.absolute/last/relative. The rows are buffered once, like an Android CursorWindow.
    private val rows: List<Array<Any?>> = buildList {
        while (resultSet.next()) {
            add(Array(columns.size) { i -> resultSet.getObject(i + 1) })
        }
    }

    private var position: Int = -1
    private var closedFlag: Boolean = false

    private fun ensureOpen() {
        if (closedFlag) throw IllegalStateException("Cursor is closed.")
    }

    private fun value(column: Int): Any? {
        ensureOpen()
        if (position < 0 || position >= rows.size) {
            throw IndexOutOfBoundsException("Cursor is not positioned on a row ($position).")
        }
        return rows[position][column]
    }

    override fun getCount(): Int = rows.size

    override fun moveToFirst(): Boolean {
        ensureOpen()
        if (rows.isEmpty()) return false
        position = 0
        return true
    }

    override fun moveToLast(): Boolean {
        ensureOpen()
        if (rows.isEmpty()) return false
        position = rows.size - 1
        return true
    }

    override fun moveToPosition(position: Int): Boolean {
        ensureOpen()
        if (position < -1 || position > rows.size) return false
        this.position = position
        return position in 0 until rows.size
    }

    override fun moveToNext(): Boolean {
        ensureOpen()
        if (position + 1 >= rows.size) {
            position = rows.size
            return false
        }
        position++
        return true
    }

    override fun moveToPrevious(): Boolean {
        ensureOpen()
        if (position - 1 < 0) {
            position = -1
            return false
        }
        position--
        return true
    }

    override fun isFirst(): Boolean = position == 0
    override fun isLast(): Boolean = position == rows.size - 1
    override fun isBeforeFirst(): Boolean = position < 0
    override fun isAfterLast(): Boolean = position >= rows.size

    override fun getColumnIndex(columnName: String): Int = indexByName[columnName] ?: -1

    override fun getColumnIndexOrThrow(columnName: String): Int =
        indexByName[columnName] ?: throw IllegalArgumentException(
            "The column '$columnName' does not exist in the cursor.",
        )

    override fun getColumnName(column: Int): String = columns[column]

    override fun getColumnNames(): Array<String> = columns

    override fun isNull(column: Int): Boolean = value(column) == null

    override fun getString(column: Int): String = value(column)?.toString() ?: ""

    override fun getInt(column: Int): Int {
        val value = value(column) ?: return 0
        return when (value) {
            is Number -> value.toInt()
            is Boolean -> if (value) 1 else 0
            else -> value.toString().toDoubleOrNull()?.toInt() ?: 0
        }
    }

    override fun getLong(column: Int): Long {
        val value = value(column) ?: return 0L
        return when (value) {
            is Number -> value.toLong()
            is Boolean -> if (value) 1L else 0L
            else -> value.toString().toDoubleOrNull()?.toLong() ?: 0L
        }
    }

    override fun getShort(column: Int): Short = getInt(column).toShort()
    override fun getFloat(column: Int): Float = getDouble(column).toFloat()

    override fun getDouble(column: Int): Double {
        val value = value(column) ?: return 0.0
        return when (value) {
            is Number -> value.toDouble()
            else -> value.toString().toDoubleOrNull() ?: 0.0
        }
    }

    override fun close() {
        if (closedFlag) return
        closedFlag = true
        runCatching { resultSet.close() }
        runCatching { statement.close() }
    }
}

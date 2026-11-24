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
    private var position: Int = -1
    private var closedFlag: Boolean = false

    private fun ensureOpen() {
        if (closedFlag) throw IllegalStateException("Cursor is closed.")
    }

    private fun moveTo(index: Int): Boolean = try {
        ensureOpen()
        val ok = resultSet.absolute(index)
        position = if (ok) index - 1 else -1
        ok
    } catch (e: Exception) {
        false
    }

    override fun getCount(): Int = try {
        ensureOpen()
        val current = resultSet.row
        resultSet.last()
        val count = resultSet.row
        if (current > 0) resultSet.absolute(current) else resultSet.beforeFirst()
        count
    } catch (e: Exception) {
        0
    }

    override fun moveToFirst(): Boolean = moveTo(1)
    override fun moveToLast(): Boolean = moveTo(Int.MAX_VALUE / 2)
    override fun moveToPosition(position: Int): Boolean = moveTo(position + 1)

    override fun moveToNext(): Boolean = try {
        ensureOpen()
        val ok = resultSet.next()
        position = if (ok) position + 1 else -1
        ok
    } catch (e: Exception) {
        false
    }

    override fun moveToPrevious(): Boolean = try {
        ensureOpen()
        val ok = resultSet.previous()
        position = if (ok) position - 1 else -1
        ok
    } catch (e: Exception) {
        false
    }

    override fun isFirst(): Boolean = position == 0
    override fun isLast(): Boolean = try {
        ensureOpen()
        val at = resultSet.row
        at > 0 && !resultSet.relative(1)
    } catch (e: Exception) {
        false
    }

    override fun isBeforeFirst(): Boolean = try {
        ensureOpen()
        resultSet.row == 0
    } catch (e: Exception) {
        true
    }

    override fun isAfterLast(): Boolean = try {
        ensureOpen()
        resultSet.isAfterLast
    } catch (e: Exception) {
        true
    }

    override fun getColumnIndex(columnName: String): Int = indexByName[columnName] ?: -1

    override fun getColumnIndexOrThrow(columnName: String): Int =
        indexByName[columnName] ?: throw IllegalArgumentException(
            "The column '$columnName' does not exist in the cursor.",
        )

    override fun getColumnName(column: Int): String = columns[column]

    override fun getColumnNames(): Array<String> = columns

    override fun isNull(column: Int): Boolean = resultSet.getObject(column + 1) == null

    override fun getString(column: Int): String =
        resultSet.getObject(column + 1)?.toString() ?: ""

    override fun getInt(column: Int): Int {
        val value = resultSet.getObject(column + 1) ?: return 0
        return when (value) {
            is Number -> value.toInt()
            is Boolean -> if (value) 1 else 0
            else -> value.toString().toDoubleOrNull()?.toInt() ?: 0
        }
    }

    override fun getLong(column: Int): Long {
        val value = resultSet.getObject(column + 1) ?: return 0L
        return when (value) {
            is Number -> value.toLong()
            is Boolean -> if (value) 1L else 0L
            else -> value.toString().toDoubleOrNull()?.toLong() ?: 0L
        }
    }

    override fun getShort(column: Int): Short = getInt(column).toShort()
    override fun getFloat(column: Int): Float = getDouble(column).toFloat()

    override fun getDouble(column: Int): Double {
        val value = resultSet.getObject(column + 1) ?: return 0.0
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

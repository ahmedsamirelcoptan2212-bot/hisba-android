package com.hisba.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.hisba.app.model.Expense

class HisbaDatabase(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_EXPENSES (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_AMOUNT REAL NOT NULL,
                $COL_CATEGORY TEXT NOT NULL,
                $COL_DATE_EPOCH_DAY INTEGER NOT NULL,
                $COL_NOTE TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Future migrations
    }

    fun insertExpense(expense: Expense): Long {
        val cv = ContentValues().apply {
            put(COL_AMOUNT, expense.amount)
            put(COL_CATEGORY, expense.category)
            put(COL_DATE_EPOCH_DAY, expense.dateEpochDay)
            put(COL_NOTE, expense.note)
        }
        return writableDatabase.insert(TABLE_EXPENSES, null, cv)
    }

    fun deleteExpense(id: Long) {
        writableDatabase.delete(TABLE_EXPENSES, "$COL_ID = ?", arrayOf(id.toString()))
    }

    fun getExpensesBetween(startEpochDay: Long, endEpochDay: Long): List<Expense> {
        val list = mutableListOf<Expense>()
        val cursor = readableDatabase.query(
            TABLE_EXPENSES,
            null,
            "$COL_DATE_EPOCH_DAY >= ? AND $COL_DATE_EPOCH_DAY <= ?",
            arrayOf(startEpochDay.toString(), endEpochDay.toString()),
            null,
            null,
            "$COL_DATE_EPOCH_DAY DESC, $COL_ID DESC"
        )
        cursor.use { c ->
            val idxId = c.getColumnIndexOrThrow(COL_ID)
            val idxAmount = c.getColumnIndexOrThrow(COL_AMOUNT)
            val idxCat = c.getColumnIndexOrThrow(COL_CATEGORY)
            val idxDate = c.getColumnIndexOrThrow(COL_DATE_EPOCH_DAY)
            val idxNote = c.getColumnIndexOrThrow(COL_NOTE)
            while (c.moveToNext()) {
                list.add(
                    Expense(
                        id = c.getLong(idxId),
                        amount = c.getDouble(idxAmount),
                        category = c.getString(idxCat),
                        dateEpochDay = c.getLong(idxDate),
                        note = c.getString(idxNote)
                    )
                )
            }
        }
        return list
    }

    companion object {
        private const val DB_NAME = "hisba.db"
        private const val DB_VERSION = 1
        private const val TABLE_EXPENSES = "expenses"
        private const val COL_ID = "id"
        private const val COL_AMOUNT = "amount"
        private const val COL_CATEGORY = "category"
        private const val COL_DATE_EPOCH_DAY = "date_epoch_day"
        private const val COL_NOTE = "note"
    }
}

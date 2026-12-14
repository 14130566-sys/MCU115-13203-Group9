package com.example.campusbudgetapp.db

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.campusbudgetapp.model.TransactionItem

class TransactionDbHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        const val DATABASE_NAME = "campus_budget.db"
        const val DATABASE_VERSION = 1

        const val TABLE_TRANSACTIONS = "transactions"
        const val COLUMN_ID = "_id"
        const val COLUMN_TYPE = "type"
        const val COLUMN_TITLE = "title"
        const val COLUMN_AMOUNT = "amount"
        const val COLUMN_CATEGORY = "category"
        const val COLUMN_CURRENCY = "currency"
        const val COLUMN_DATE = "date"
        const val COLUMN_TIMESTAMP = "timestamp"

        const val TYPE_EXPENSE = "EXPENSE"
        const val TYPE_INCOME = "INCOME"

        @Volatile
        private var INSTANCE: TransactionDbHelper? = null

        fun getInstance(context: Context): TransactionDbHelper {
            return INSTANCE ?: synchronized(this) {
                val instance = TransactionDbHelper(context.applicationContext)
                INSTANCE = instance
                instance
            }
        }
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createTableQuery = """
            CREATE TABLE $TABLE_TRANSACTIONS (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_TYPE TEXT NOT NULL,
                $COLUMN_TITLE TEXT NOT NULL,
                $COLUMN_AMOUNT REAL NOT NULL,
                $COLUMN_CATEGORY TEXT NOT NULL,
                $COLUMN_CURRENCY TEXT NOT NULL,
                $COLUMN_DATE TEXT NOT NULL,
                $COLUMN_TIMESTAMP INTEGER NOT NULL
            )
        """.trimIndent()
        db.execSQL(createTableQuery)

        // 插入一些預設範例資料方便初次展示
        insertSampleData(db)
    }

    private fun insertSampleData(db: SQLiteDatabase) {
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
        
        val cv1 = ContentValues().apply {
            put(COLUMN_TYPE, TYPE_EXPENSE)
            put(COLUMN_TITLE, "學測參考書")
            put(COLUMN_AMOUNT, 350.0)
            put(COLUMN_CATEGORY, "學習")
            put(COLUMN_CURRENCY, "TWD (NT$)")
            put(COLUMN_DATE, today)
            put(COLUMN_TIMESTAMP, System.currentTimeMillis() - 86400000)
        }
        db.insert(TABLE_TRANSACTIONS, null, cv1)

        val cv2 = ContentValues().apply {
            put(COLUMN_TYPE, TYPE_EXPENSE)
            put(COLUMN_TITLE, "學生食堂午餐")
            put(COLUMN_AMOUNT, 110.0)
            put(COLUMN_CATEGORY, "餐飲")
            put(COLUMN_CURRENCY, "TWD (NT$)")
            put(COLUMN_DATE, today)
            put(COLUMN_TIMESTAMP, System.currentTimeMillis() - 43200000)
        }
        db.insert(TABLE_TRANSACTIONS, null, cv2)

        val cv3 = ContentValues().apply {
            put(COLUMN_TYPE, TYPE_INCOME)
            put(COLUMN_TITLE, "兼職家教薪資")
            put(COLUMN_AMOUNT, 4500.0)
            put(COLUMN_CATEGORY, "薪資/打工")
            put(COLUMN_CURRENCY, "TWD (NT$)")
            put(COLUMN_DATE, today)
            put(COLUMN_TIMESTAMP, System.currentTimeMillis())
        }
        db.insert(TABLE_TRANSACTIONS, null, cv3)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_TRANSACTIONS")
        onCreate(db)
    }

    fun insertTransaction(item: TransactionItem): Long {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put(COLUMN_TYPE, item.type)
            put(COLUMN_TITLE, item.title)
            put(COLUMN_AMOUNT, item.amount)
            put(COLUMN_CATEGORY, item.category)
            put(COLUMN_CURRENCY, item.currency)
            put(COLUMN_DATE, item.date)
            put(COLUMN_TIMESTAMP, item.timestamp)
        }
        return db.insert(TABLE_TRANSACTIONS, null, cv)
    }

    fun deleteTransaction(id: Long): Int {
        val db = writableDatabase
        return db.delete(TABLE_TRANSACTIONS, "$COLUMN_ID = ?", arrayOf(id.toString()))
    }

    fun getAllTransactions(typeFilter: String? = null, categoryFilter: String? = null): List<TransactionItem> {
        val list = mutableListOf<TransactionItem>()
        val db = readableDatabase
        
        var selection: String? = null
        val selectionArgs = mutableListOf<String>()

        if (!typeFilter.isNullOrEmpty() && typeFilter != "ALL") {
            selection = "$COLUMN_TYPE = ?"
            selectionArgs.add(typeFilter)
        }

        if (!categoryFilter.isNullOrEmpty() && categoryFilter != "全部類別") {
            if (selection == null) {
                selection = "$COLUMN_CATEGORY = ?"
            } else {
                selection += " AND $COLUMN_CATEGORY = ?"
            }
            selectionArgs.add(categoryFilter)
        }

        val cursor = db.query(
            TABLE_TRANSACTIONS,
            null,
            selection,
            if (selectionArgs.isNotEmpty()) selectionArgs.toTypedArray() else null,
            null,
            null,
            "$COLUMN_TIMESTAMP DESC"
        )

        cursor.use {
            if (it.moveToFirst()) {
                do {
                    val item = cursorToItem(it)
                    list.add(item)
                } while (it.moveToNext())
            }
        }
        return list
    }

    fun getTotalExpenseForMonth(yearMonth: String? = null): Double {
        val db = readableDatabase
        var query = "SELECT SUM($COLUMN_AMOUNT) FROM $TABLE_TRANSACTIONS WHERE $COLUMN_TYPE = '$TYPE_EXPENSE'"
        val args = mutableListOf<String>()
        if (!yearMonth.isNullOrEmpty()) {
            query += " AND $COLUMN_DATE LIKE ?"
            args.add("$yearMonth%")
        }
        val cursor = db.rawQuery(query, if (args.isNotEmpty()) args.toTypedArray() else null)
        var total = 0.0
        cursor.use {
            if (it.moveToFirst()) {
                total = it.getDouble(0)
            }
        }
        return total
    }

    fun getTotalIncomeForMonth(yearMonth: String? = null): Double {
        val db = readableDatabase
        var query = "SELECT SUM($COLUMN_AMOUNT) FROM $TABLE_TRANSACTIONS WHERE $COLUMN_TYPE = '$TYPE_INCOME'"
        val args = mutableListOf<String>()
        if (!yearMonth.isNullOrEmpty()) {
            query += " AND $COLUMN_DATE LIKE ?"
            args.add("$yearMonth%")
        }
        val cursor = db.rawQuery(query, if (args.isNotEmpty()) args.toTypedArray() else null)
        var total = 0.0
        cursor.use {
            if (it.moveToFirst()) {
                total = it.getDouble(0)
            }
        }
        return total
    }

    private fun cursorToItem(cursor: Cursor): TransactionItem {
        val idIndex = cursor.getColumnIndexOrThrow(COLUMN_ID)
        val typeIndex = cursor.getColumnIndexOrThrow(COLUMN_TYPE)
        val titleIndex = cursor.getColumnIndexOrThrow(COLUMN_TITLE)
        val amountIndex = cursor.getColumnIndexOrThrow(COLUMN_AMOUNT)
        val categoryIndex = cursor.getColumnIndexOrThrow(COLUMN_CATEGORY)
        val currencyIndex = cursor.getColumnIndexOrThrow(COLUMN_CURRENCY)
        val dateIndex = cursor.getColumnIndexOrThrow(COLUMN_DATE)
        val timestampIndex = cursor.getColumnIndexOrThrow(COLUMN_TIMESTAMP)

        return TransactionItem(
            id = cursor.getLong(idIndex),
            type = cursor.getString(typeIndex),
            title = cursor.getString(titleIndex),
            amount = cursor.getDouble(amountIndex),
            category = cursor.getString(categoryIndex),
            currency = cursor.getString(currencyIndex),
            date = cursor.getString(dateIndex),
            timestamp = cursor.getLong(timestampIndex)
        )
    }
}

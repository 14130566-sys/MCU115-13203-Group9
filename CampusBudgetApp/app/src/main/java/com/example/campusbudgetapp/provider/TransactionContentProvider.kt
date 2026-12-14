package com.example.campusbudgetapp.provider

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.net.Uri
import com.example.campusbudgetapp.db.TransactionDbHelper

class TransactionContentProvider : ContentProvider() {

    companion object {
        const val AUTHORITY = "com.example.campusbudgetapp.provider"
        val CONTENT_URI: Uri = Uri.parse("content://$AUTHORITY/transactions")

        private const val CODE_TRANSACTIONS = 100
        private const val CODE_TRANSACTION_ID = 101

        private val uriMatcher = UriMatcher(UriMatcher.NO_MATCH).apply {
            addURI(AUTHORITY, "transactions", CODE_TRANSACTIONS)
            addURI(AUTHORITY, "transactions/#", CODE_TRANSACTION_ID)
        }
    }

    private lateinit var dbHelper: TransactionDbHelper

    override fun onCreate(): Boolean {
        context?.let {
            dbHelper = TransactionDbHelper.getInstance(it)
            return true
        }
        return false
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? {
        val db = dbHelper.readableDatabase
        val cursor: Cursor

        when (uriMatcher.match(uri)) {
            CODE_TRANSACTIONS -> {
                cursor = db.query(
                    TransactionDbHelper.TABLE_TRANSACTIONS,
                    projection,
                    selection,
                    selectionArgs,
                    null,
                    null,
                    sortOrder ?: "${TransactionDbHelper.COLUMN_TIMESTAMP} DESC"
                )
            }
            CODE_TRANSACTION_ID -> {
                val id = uri.lastPathSegment
                cursor = db.query(
                    TransactionDbHelper.TABLE_TRANSACTIONS,
                    projection,
                    "${TransactionDbHelper.COLUMN_ID} = ?",
                    arrayOf(id),
                    null,
                    null,
                    sortOrder
                )
            }
            else -> throw IllegalArgumentException("Unknown URI: $uri")
        }

        cursor.setNotificationUri(context?.contentResolver, uri)
        return cursor
    }

    override fun getType(uri: Uri): String? {
        return when (uriMatcher.match(uri)) {
            CODE_TRANSACTIONS -> "vnd.android.cursor.dir/vnd.$AUTHORITY.transactions"
            CODE_TRANSACTION_ID -> "vnd.android.cursor.item/vnd.$AUTHORITY.transactions"
            else -> throw IllegalArgumentException("Unknown URI: $uri")
        }
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        if (uriMatcher.match(uri) != CODE_TRANSACTIONS) {
            throw IllegalArgumentException("Unknown URI: $uri")
        }
        val db = dbHelper.writableDatabase
        val id = db.insert(TransactionDbHelper.TABLE_TRANSACTIONS, null, values)
        if (id > 0) {
            val returnUri = ContentUris.withAppendedId(CONTENT_URI, id)
            context?.contentResolver?.notifyChange(returnUri, null)
            return returnUri
        }
        return null
    }

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int {
        val db = dbHelper.writableDatabase
        val rowsDeleted: Int
        when (uriMatcher.match(uri)) {
            CODE_TRANSACTIONS -> {
                rowsDeleted = db.delete(TransactionDbHelper.TABLE_TRANSACTIONS, selection, selectionArgs)
            }
            CODE_TRANSACTION_ID -> {
                val id = uri.lastPathSegment
                rowsDeleted = db.delete(
                    TransactionDbHelper.TABLE_TRANSACTIONS,
                    "${TransactionDbHelper.COLUMN_ID} = ?",
                    arrayOf(id)
                )
            }
            else -> throw IllegalArgumentException("Unknown URI: $uri")
        }
        if (rowsDeleted > 0) {
            context?.contentResolver?.notifyChange(uri, null)
        }
        return rowsDeleted
    }

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int {
        val db = dbHelper.writableDatabase
        val rowsUpdated: Int
        when (uriMatcher.match(uri)) {
            CODE_TRANSACTIONS -> {
                rowsUpdated = db.update(TransactionDbHelper.TABLE_TRANSACTIONS, values, selection, selectionArgs)
            }
            CODE_TRANSACTION_ID -> {
                val id = uri.lastPathSegment
                rowsUpdated = db.update(
                    TransactionDbHelper.TABLE_TRANSACTIONS,
                    values,
                    "${TransactionDbHelper.COLUMN_ID} = ?",
                    arrayOf(id)
                )
            }
            else -> throw IllegalArgumentException("Unknown URI: $uri")
        }
        if (rowsUpdated > 0) {
            context?.contentResolver?.notifyChange(uri, null)
        }
        return rowsUpdated
    }
}

package com.example.campusbudgetapp

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.database.Cursor
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.campusbudgetapp.adapter.TransactionAdapter
import com.example.campusbudgetapp.db.TransactionDbHelper
import com.example.campusbudgetapp.model.TransactionItem
import com.example.campusbudgetapp.provider.TransactionContentProvider

class HistoryActivity : AppCompatActivity() {

    private lateinit var rvTransactions: RecyclerView
    private lateinit var spFilterType: Spinner
    private lateinit var spFilterCategory: Spinner
    private lateinit var tvSummaryCount: TextView
    private lateinit var tvEmptyState: TextView
    private lateinit var btnBack: Button
    private lateinit var btnExportContentProvider: Button

    private lateinit var adapter: TransactionAdapter
    private lateinit var dbHelper: TransactionDbHelper

    private val filterTypes = arrayOf("全部紀錄", "僅顯示支出", "僅顯示收入")
    private val filterCategories = arrayOf(
        "全部類別", "餐飲", "交通", "購物", "娛樂", "學習", "居住", "醫療", "薪資/打工", "零用錢", "獎學金", "其他"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)

        dbHelper = TransactionDbHelper.getInstance(this)

        initViews()
        setupRecyclerView()
        setupFilters()
        setupListeners()
    }

    override fun onResume() {
        super.onResume()
        loadTransactionData()
    }

    private fun initViews() {
        rvTransactions = findViewById(R.id.rvTransactions)
        spFilterType = findViewById(R.id.spFilterType)
        spFilterCategory = findViewById(R.id.spFilterCategory)
        tvSummaryCount = findViewById(R.id.tvSummaryCount)
        tvEmptyState = findViewById(R.id.tvEmptyState)
        btnBack = findViewById(R.id.btnBack)
        btnExportContentProvider = findViewById(R.id.btnExportContentProvider)
    }

    private fun setupRecyclerView() {
        rvTransactions.layoutManager = LinearLayoutManager(this)
        adapter = TransactionAdapter(emptyList()) { itemToDelete ->
            confirmDeleteTransaction(itemToDelete)
        }
        rvTransactions.adapter = adapter
    }

    private fun setupFilters() {
        val typeAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, filterTypes)
        typeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spFilterType.adapter = typeAdapter

        val categoryAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, filterCategories)
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spFilterCategory.adapter = categoryAdapter

        val spinnerListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                loadTransactionData()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        spFilterType.onItemSelectedListener = spinnerListener
        spFilterCategory.onItemSelectedListener = spinnerListener
    }

    private fun setupListeners() {
        btnBack.setOnClickListener {
            finish()
        }

        btnExportContentProvider.setOnClickListener {
            exportDataViaContentProvider()
        }
    }

    private fun loadTransactionData() {
        val typePos = spFilterType.selectedItemPosition
        val typeFilter = when (typePos) {
            1 -> TransactionDbHelper.TYPE_EXPENSE
            2 -> TransactionDbHelper.TYPE_INCOME
            else -> "ALL"
        }

        val categoryFilter = spFilterCategory.selectedItem?.toString() ?: "全部類別"

        val list = dbHelper.getAllTransactions(typeFilter, categoryFilter)
        adapter.updateData(list)

        tvSummaryCount.text = "共 ${list.size} 筆帳務紀錄"

        if (list.isEmpty()) {
            tvEmptyState.visibility = View.VISIBLE
            rvTransactions.visibility = View.GONE
        } else {
            tvEmptyState.visibility = View.GONE
            rvTransactions.visibility = View.VISIBLE
        }
    }

    private fun confirmDeleteTransaction(item: TransactionItem) {
        AlertDialog.Builder(this)
            .setTitle("刪除紀錄確認")
            .setMessage("您確定要刪除「${item.title}」這筆金額 $${item.amount} 的紀錄嗎？")
            .setPositiveButton("確定刪除") { _, _ ->
                // 透過 ContentResolver (ContentProvider) 執行刪除
                val count = contentResolver.delete(
                    TransactionContentProvider.CONTENT_URI,
                    "${TransactionDbHelper.COLUMN_ID} = ?",
                    arrayOf(item.id.toString())
                )
                if (count > 0) {
                    Toast.makeText(this, "紀錄已順利刪除", Toast.LENGTH_SHORT).show()
                    loadTransactionData()
                } else {
                    Toast.makeText(this, "刪除失敗", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    /**
     * 使用 ContentProvider 匯出與讀取介面 (ContentResolver Query)
     */
    private fun exportDataViaContentProvider() {
        val cursor: Cursor? = contentResolver.query(
            TransactionContentProvider.CONTENT_URI,
            null,
            null,
            null,
            "${TransactionDbHelper.COLUMN_TIMESTAMP} DESC"
        )

        if (cursor == null || cursor.count == 0) {
            Toast.makeText(this, "目前尚無資料可供匯出", Toast.LENGTH_SHORT).show()
            cursor?.close()
            return
        }

        val sb = StringBuilder()
        sb.append("日期,類型,類別,說明,金額,幣別\n")

        val dateIdx = cursor.getColumnIndexOrThrow(TransactionDbHelper.COLUMN_DATE)
        val typeIdx = cursor.getColumnIndexOrThrow(TransactionDbHelper.COLUMN_TYPE)
        val catIdx = cursor.getColumnIndexOrThrow(TransactionDbHelper.COLUMN_CATEGORY)
        val titleIdx = cursor.getColumnIndexOrThrow(TransactionDbHelper.COLUMN_TITLE)
        val amountIdx = cursor.getColumnIndexOrThrow(TransactionDbHelper.COLUMN_AMOUNT)
        val currIdx = cursor.getColumnIndexOrThrow(TransactionDbHelper.COLUMN_CURRENCY)

        while (cursor.moveToNext()) {
            val date = cursor.getString(dateIdx)
            val type = if (cursor.getString(typeIdx) == TransactionDbHelper.TYPE_EXPENSE) "支出" else "收入"
            val category = cursor.getString(catIdx)
            val title = cursor.getString(titleIdx)
            val amount = cursor.getDouble(amountIdx)
            val currency = cursor.getString(currIdx)

            sb.append("$date,$type,$category,$title,$amount,$currency\n")
        }
        cursor.close()

        val exportedCsvText = sb.toString()

        AlertDialog.Builder(this)
            .setTitle("帳務資料 ContentProvider 匯出成功 🎉")
            .setMessage("已從 ContentProvider 介面成功讀取 ${cursor.count} 筆明細：\n\n$exportedCsvText")
            .setPositiveButton("複製到剪貼簿") { _, _ ->
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("TransactionExport", exportedCsvText)
                clipboard.setPrimaryClip(clip)
                Toast.makeText(this, "匯出 CSV 文字已複製到剪貼簿！", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("關閉", null)
            .show()
    }
}

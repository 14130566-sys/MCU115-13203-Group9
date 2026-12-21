package com.example.campusbudgetapp

import android.app.DatePickerDialog
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.campusbudgetapp.db.TransactionDbHelper
import com.example.campusbudgetapp.provider.TransactionContentProvider
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class AddExpenseActivity : AppCompatActivity() {

    private lateinit var rgType: RadioGroup
    private lateinit var rbExpense: RadioButton
    private lateinit var rbIncome: RadioButton
    private lateinit var etAmount: EditText
    private lateinit var spCategory: Spinner
    private lateinit var spCurrency: Spinner
    private lateinit var etDate: EditText
    private lateinit var etTitle: EditText
    private lateinit var btnSaveTransaction: Button
    private lateinit var btnBack: Button

    private val calendar = Calendar.getInstance()

    private val expenseCategories = arrayOf("餐飲", "交通", "購物", "娛樂", "學習", "居住", "醫療", "其他")
    private val incomeCategories = arrayOf("薪資/打工", "零用錢", "獎學金", "投資", "其他收入")
    private val currencies = arrayOf("TWD (NT$)", "USD ($)", "JPY (¥)", "EUR (€)", "HKD (HK$)", "RMB (¥)")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_expense)

        initViews()
        setupSpinners()
        setupDatePicker()
        setupListeners()
    }

    private fun initViews() {
        rgType = findViewById(R.id.rgType)
        rbExpense = findViewById(R.id.rbExpense)
        rbIncome = findViewById(R.id.rbIncome)
        etAmount = findViewById(R.id.etAmount)
        spCategory = findViewById(R.id.spCategory)
        spCurrency = findViewById(R.id.spCurrency)
        etDate = findViewById(R.id.etDate)
        etTitle = findViewById(R.id.etTitle)
        btnSaveTransaction = findViewById(R.id.btnSaveTransaction)
        btnBack = findViewById(R.id.btnBack)

        // 預設日期為今天
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        etDate.setText(sdf.format(Date()))
    }

    private fun setupSpinners() {
        // 設定幣別選單
        val currencyAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, currencies)
        currencyAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spCurrency.adapter = currencyAdapter

        // 設定類別選單 (預設為支出類別)
        updateCategorySpinner(expenseCategories)

        // 切換支出/收入 RadioGroup 時動態變更類別選單
        rgType.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId == R.id.rbExpense) {
                updateCategorySpinner(expenseCategories)
            } else {
                updateCategorySpinner(incomeCategories)
            }
        }
    }

    private fun updateCategorySpinner(categories: Array<String>) {
        val categoryAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, categories)
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spCategory.adapter = categoryAdapter
    }

    private fun setupDatePicker() {
        val dateSetListener = DatePickerDialog.OnDateSetListener { _, year, month, dayOfMonth ->
            calendar.set(Calendar.YEAR, year)
            calendar.set(Calendar.MONTH, month)
            calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)

            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            etDate.setText(sdf.format(calendar.time))
        }

        etDate.setOnClickListener {
            DatePickerDialog(
                this,
                dateSetListener,
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }
    }

    private fun setupListeners() {
        btnBack.setOnClickListener {
            finish()
        }

        btnSaveTransaction.setOnClickListener {
            saveTransaction()
        }
    }

    private fun saveTransaction() {
        val amountStr = etAmount.text.toString().trim()
        val title = etTitle.text.toString().trim()
        val date = etDate.text.toString().trim()
        val category = spCategory.selectedItem?.toString() ?: "其他"
        val currency = spCurrency.selectedItem?.toString() ?: "TWD (NT$)"
        val type = if (rbExpense.isChecked) TransactionDbHelper.TYPE_EXPENSE else TransactionDbHelper.TYPE_INCOME

        if (amountStr.isEmpty()) {
            Toast.makeText(this, "請輸入金額！", Toast.LENGTH_SHORT).show()
            return
        }

        val amount = amountStr.toDoubleOrNull()
        if (amount == null || amount <= 0) {
            Toast.makeText(this, "請輸入大於 0 的有效金額！", Toast.LENGTH_SHORT).show()
            return
        }

        val itemTitle = if (title.isEmpty()) category else title

        // 透過 ContentProvider (ContentResolver) 寫入資料庫，驗證 Content Provider 介面運作！
        val values = ContentValues().apply {
            put(TransactionDbHelper.COLUMN_TYPE, type)
            put(TransactionDbHelper.COLUMN_TITLE, itemTitle)
            put(TransactionDbHelper.COLUMN_AMOUNT, amount)
            put(TransactionDbHelper.COLUMN_CATEGORY, category)
            put(TransactionDbHelper.COLUMN_CURRENCY, currency)
            put(TransactionDbHelper.COLUMN_DATE, date)
            put(TransactionDbHelper.COLUMN_TIMESTAMP, System.currentTimeMillis())
        }

        val insertedUri = contentResolver.insert(TransactionContentProvider.CONTENT_URI, values)

        if (insertedUri != null) {
            val typeName = if (type == TransactionDbHelper.TYPE_EXPENSE) "支出" else "收入"
            Toast.makeText(this, "[$typeName] 紀錄已成功新增！", Toast.LENGTH_SHORT).show()

            // 新增支出紀錄後，發送 Intent 啟動 Background Service 檢查預算使用率
            if (type == TransactionDbHelper.TYPE_EXPENSE) {
                val sharedPref = getSharedPreferences("BudgetPrefs", MODE_PRIVATE)
                val monthlyBudget = sharedPref.getInt("monthly_budget", 15000).toDouble()
                val currentYearMonth = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())
                val dbHelper = TransactionDbHelper.getInstance(this)
                val totalExpense = dbHelper.getTotalExpenseForMonth(currentYearMonth)

                val serviceIntent = Intent(this, BudgetMonitorService::class.java).apply {
                    putExtra(BudgetMonitorService.EXTRA_SPENT, totalExpense)
                    putExtra(BudgetMonitorService.EXTRA_BUDGET, monthlyBudget)
                }
                startService(serviceIntent)
            }

            finish()
        } else {
            Toast.makeText(this, "新增紀錄失敗，請重試", Toast.LENGTH_SHORT).show()
        }
    }
}

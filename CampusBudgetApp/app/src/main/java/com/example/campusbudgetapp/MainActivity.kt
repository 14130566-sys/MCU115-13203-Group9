package com.example.campusbudgetapp

import android.animation.ObjectAnimator
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.animation.DecelerateInterpolator
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.campusbudgetapp.db.TransactionDbHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var tvCurrentDate: TextView
    private lateinit var tvRemainingBudget: TextView
    private lateinit var pbBudgetProgress: ProgressBar
    private lateinit var tvProgressDetails: TextView
    private lateinit var tvProgressPercentage: TextView
    private lateinit var tvTotalBudget: TextView
    private lateinit var tvTotalIncome: TextView
    private lateinit var tvTotalExpense: TextView
    private lateinit var etBudgetInput: EditText
    private lateinit var btnSaveBudget: Button

    private lateinit var dbHelper: TransactionDbHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        dbHelper = TransactionDbHelper.getInstance(this)

        initViews()
        setupListeners()
    }

    override fun onResume() {
        super.onResume()
        updateDashboardData()
    }

    private fun initViews() {
        tvCurrentDate = findViewById(R.id.tvCurrentDate)
        tvRemainingBudget = findViewById(R.id.tvRemainingBudget)
        pbBudgetProgress = findViewById(R.id.pbBudgetProgress)
        tvProgressDetails = findViewById(R.id.tvProgressDetails)
        tvProgressPercentage = findViewById(R.id.tvProgressPercentage)
        tvTotalBudget = findViewById(R.id.tvTotalBudget)
        tvTotalIncome = findViewById(R.id.tvTotalIncome)
        tvTotalExpense = findViewById(R.id.tvTotalExpense)
        etBudgetInput = findViewById(R.id.etBudgetInput)
        btnSaveBudget = findViewById(R.id.btnSaveBudget)

        val monthFormat = SimpleDateFormat("yyyy年MM月", Locale.getDefault())
        tvCurrentDate.text = monthFormat.format(Date())
    }

    private fun updateDashboardData() {
        val sharedPref = getSharedPreferences("BudgetPrefs", Context.MODE_PRIVATE)
        val monthlyBudget = sharedPref.getInt("monthly_budget", 15000)

        val currentYearMonth = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())
        val totalExpense = dbHelper.getTotalExpenseForMonth(currentYearMonth)
        val totalIncome = dbHelper.getTotalIncomeForMonth(currentYearMonth)

        val effectiveBudget = monthlyBudget + totalIncome
        val remainingBudget = effectiveBudget - totalExpense

        tvTotalBudget.text = "$${String.format(Locale.getDefault(), "%,d", monthlyBudget)}"
        tvTotalIncome.text = "+$${String.format(Locale.getDefault(), "%,.0f", totalIncome)}"
        tvTotalExpense.text = "-$${String.format(Locale.getDefault(), "%,.0f", totalExpense)}"
        tvRemainingBudget.text = "剩餘可用：$${String.format(Locale.getDefault(), "%,.0f", remainingBudget)}"

        val usedRatio = if (effectiveBudget > 0) (totalExpense / effectiveBudget) else 0.0
        val usedPercentage = (usedRatio * 100).toInt().coerceIn(0, 100)
        val remainingPercentage = 100 - usedPercentage

        tvProgressDetails.text = "預算已使用：$usedPercentage%"
        tvProgressPercentage.text = "剩餘 $remainingPercentage%"

        // 剩餘預算進度條動畫
        animateProgressBar(usedPercentage)
    }

    private fun animateProgressBar(targetProgress: Int) {
        val animator = ObjectAnimator.ofInt(pbBudgetProgress, "progress", 0, targetProgress)
        animator.duration = 800 // 動畫持續 800 ms
        animator.interpolator = DecelerateInterpolator()
        animator.start()
    }

    private fun setupListeners() {
        btnSaveBudget.setOnClickListener {
            val inputStr = etBudgetInput.text.toString().trim()
            if (inputStr.isEmpty()) {
                Toast.makeText(this, "請輸入預算金額", Toast.LENGTH_SHORT).show()
            } else {
                val newBudget = inputStr.toIntOrNull()
                if (newBudget == null || newBudget < 0) {
                    Toast.makeText(this, "請輸入有效的預算金額", Toast.LENGTH_SHORT).show()
                } else {
                    val sharedPref = getSharedPreferences("BudgetPrefs", Context.MODE_PRIVATE)
                    sharedPref.edit().putInt("monthly_budget", newBudget).apply()
                    etBudgetInput.text.clear()
                    Toast.makeText(this, "本月預算已成功更新為 $$newBudget", Toast.LENGTH_SHORT).show()
                    updateDashboardData()
                }
            }
        }

        findViewById<Button>(R.id.btnGoAdd).setOnClickListener {
            startActivity(Intent(this, AddExpenseActivity::class.java))
        }

        findViewById<Button>(R.id.btnGoHistory).setOnClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }

        findViewById<Button>(R.id.btnGoAnalytics).setOnClickListener {
            startActivity(Intent(this, AnalyticsActivity::class.java))
        }

        findViewById<Button>(R.id.btnGoSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
    }
}

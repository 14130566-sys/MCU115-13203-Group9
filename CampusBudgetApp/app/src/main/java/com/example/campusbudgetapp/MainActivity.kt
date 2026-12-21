package com.example.campusbudgetapp

import android.Manifest
import android.animation.ObjectAnimator
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.animation.DecelerateInterpolator
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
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
    private lateinit var tvNetBalance: TextView
    private lateinit var etBudgetInput: EditText
    private lateinit var btnSaveBudget: Button

    private lateinit var dbHelper: TransactionDbHelper
    private var normalRemainingColor: Int = Color.BLACK

    private val notificationPermissionRequestCode = 101

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        dbHelper = TransactionDbHelper.getInstance(this)

        initViews()
        setupListeners()
        checkNotificationPermission()
    }

    override fun onResume() {
        super.onResume()
        updateDashboardData()
    }

    private fun checkNotificationPermission() {
        // 在 Android 13 (API level 33)+ 主動向使用者動態請求 POST_NOTIFICATIONS 權限
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    notificationPermissionRequestCode
                )
            }
        }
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
        tvNetBalance = findViewById(R.id.tvNetBalance)
        etBudgetInput = findViewById(R.id.etBudgetInput)
        btnSaveBudget = findViewById(R.id.btnSaveBudget)

        // 記住 XML 裡原本的顏色，正常狀態時還原用
        normalRemainingColor = tvRemainingBudget.currentTextColor

        val monthFormat = SimpleDateFormat("yyyy年MM月", Locale.getDefault())
        tvCurrentDate.text = monthFormat.format(Date())
    }

    private fun updateDashboardData() {
        val sharedPref = getSharedPreferences("BudgetPrefs", MODE_PRIVATE)
        val monthlyBudget = sharedPref.getInt("monthly_budget", 15000)

        val currentYearMonth = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())
        val totalExpense = dbHelper.getTotalExpenseForMonth(currentYearMonth)
        val totalIncome = dbHelper.getTotalIncomeForMonth(currentYearMonth)

        // 剩餘 = 預算 - 支出（收入不參與預算計算）
        val remainingBudget = monthlyBudget - totalExpense

        // 淨結餘 = 收入 - 支出（現金流，與預算分開顯示）
        val netBalance = totalIncome - totalExpense

        tvTotalBudget.text = "$${String.format(Locale.getDefault(), "%,d", monthlyBudget)}"
        tvTotalIncome.text = "+$${String.format(Locale.getDefault(), "%,.0f", totalIncome)}"
        tvTotalExpense.text = "-$${String.format(Locale.getDefault(), "%,.0f", totalExpense)}"

        if (netBalance >= 0) {
            tvNetBalance.text = "+$${String.format(Locale.getDefault(), "%,.0f", netBalance)}"
            tvNetBalance.setTextColor(Color.parseColor("#0D9488"))
        } else {
            tvNetBalance.text = "-$${String.format(Locale.getDefault(), "%,.0f", -netBalance)}"
            tvNetBalance.setTextColor(Color.parseColor("#DC2626"))
        }

        // 啟動 Background Service 檢查預算使用狀況（若已達 80% 以上則觸發通知）
        if (monthlyBudget > 0) {
            val serviceIntent = Intent(this, BudgetMonitorService::class.java).apply {
                putExtra(BudgetMonitorService.EXTRA_SPENT, totalExpense)
                putExtra(BudgetMonitorService.EXTRA_BUDGET, monthlyBudget.toDouble())
            }
            startService(serviceIntent)
        }

        // 狀況一：尚未設定預算（避免除以 0）
        if (monthlyBudget <= 0) {
            tvRemainingBudget.text = "請先設定本月預算"
            tvRemainingBudget.setTextColor(Color.GRAY)
            tvProgressDetails.text = "預算已使用：--"
            tvProgressPercentage.text = ""
            animateProgressBar(0)
            return
        }

        val usedPercentage = (totalExpense / monthlyBudget * 100).toInt()
        val isOverBudget = totalExpense > monthlyBudget

        if (isOverBudget) {
            // 狀況二：超支
            tvRemainingBudget.text =
                "已超支：$${String.format(Locale.getDefault(), "%,.0f", -remainingBudget)}"
            tvRemainingBudget.setTextColor(Color.RED)
            tvProgressPercentage.text = "已超支"
        } else {
            // 狀況三：正常
            tvRemainingBudget.text =
                "剩餘可用：$${String.format(Locale.getDefault(), "%,.0f", remainingBudget)}"
            tvRemainingBudget.setTextColor(normalRemainingColor)
            tvProgressPercentage.text = "剩餘 ${100 - usedPercentage}%"
        }

        tvProgressDetails.text = "預算已使用：$usedPercentage%"

        // 進度條最多 100%
        animateProgressBar(usedPercentage.coerceIn(0, 100))
    }

    private fun animateProgressBar(targetProgress: Int) {
        val animator = ObjectAnimator.ofInt(pbBudgetProgress, "progress", 0, targetProgress)
        animator.duration = 800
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
                    val sharedPref = getSharedPreferences("BudgetPrefs", MODE_PRIVATE)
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

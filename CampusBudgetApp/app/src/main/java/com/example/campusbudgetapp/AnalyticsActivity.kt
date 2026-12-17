package com.example.campusbudgetapp

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.net.ConnectivityManager
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.campusbudgetapp.db.TransactionDbHelper
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.concurrent.thread

class AnalyticsActivity : AppCompatActivity() {

    private lateinit var networkReceiver: NetworkReceiver
    private var enterTimeMillis: Long = 0L
    private lateinit var tvUsdRate: TextView
    private lateinit var tvJpyRate: TextView
    private lateinit var dbHelper: TransactionDbHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_analytics)

        dbHelper = TransactionDbHelper.getInstance(this)

        // 使用真實的本月預算與本月總支出（不再寫死 9800 / 12000）
        val sharedPref = getSharedPreferences("BudgetPrefs", Context.MODE_PRIVATE)
        val monthlyBudget = sharedPref.getInt("monthly_budget", 15000).toDouble()
        val currentYearMonth = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())
        val totalExpense = dbHelper.getTotalExpenseForMonth(currentYearMonth)

        val serviceIntent = Intent(this, BudgetMonitorService::class.java).apply {
            putExtra(BudgetMonitorService.EXTRA_SPENT, totalExpense)
            putExtra(BudgetMonitorService.EXTRA_BUDGET, monthlyBudget)
        }
        startService(serviceIntent)

        networkReceiver = NetworkReceiver {
            fetchExchangeRates()
        }

        findViewById<Button>(R.id.btnBack).setOnClickListener {
            finish()
        }

        tvUsdRate = findViewById(R.id.tvUsdRate)
        tvJpyRate = findViewById(R.id.tvJpyRate)
        val btnRefreshRate = findViewById<Button>(R.id.btnRefreshRate)

        fetchExchangeRates()

        btnRefreshRate.setOnClickListener {
            tvUsdRate.text = "USD/TWD：更新中..."
            tvJpyRate.text = "JPY/TWD：更新中..."
            fetchExchangeRates()
        }

        setupPieChart(currentYearMonth)
    }

    private fun fetchExchangeRates() {
        thread {
            try {
                val url = URL("https://open.er-api.com/v6/latest/TWD")
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 5000
                connection.readTimeout = 5000

                val response = connection.inputStream.bufferedReader().use { it.readText() }
                val jsonObject = JSONObject(response)
                val rates = jsonObject.getJSONObject("rates")

                val usdToTwd = 1.0 / rates.getDouble("USD")
                val jpyToTwd = 1.0 / rates.getDouble("JPY")

                val usdText = String.format(Locale.getDefault(), "USD/TWD：%.2f", usdToTwd)
                val jpyText = String.format(Locale.getDefault(), "JPY/TWD：%.3f", jpyToTwd)

                runOnUiThread {
                    tvUsdRate.text = usdText
                    tvJpyRate.text = jpyText
                }
            } catch (e: Exception) {
                e.printStackTrace()
                runOnUiThread {
                    tvUsdRate.text = "USD/TWD：無法連線"
                    tvJpyRate.text = "JPY/TWD：請檢查網路狀態"
                }
            }
        }
    }

    private fun setupPieChart(currentYearMonth: String) {
        val pieChartView = findViewById<PieChartView>(R.id.pieChartView)
        val tvCategorySummary = findViewById<TextView>(R.id.tvCategorySummary)

        // 從資料庫抓取所有支出，並篩選出「本月」的紀錄
        val allExpenses = dbHelper.getAllTransactions(typeFilter = TransactionDbHelper.TYPE_EXPENSE)
        val monthlyExpenses = allExpenses.filter { it.date.startsWith(currentYearMonth) }

        if (monthlyExpenses.isEmpty()) {
            pieChartView.setData(emptyList())
            tvCategorySummary.text = "本月尚無支出紀錄"
            return
        }

        // 依分類加總金額，並由高到低排序
        val categoryTotals = monthlyExpenses
            .groupBy { it.category }
            .mapValues { entry -> entry.value.sumOf { it.amount } }
            .entries
            .sortedByDescending { it.value }

        // 固定每個分類的專屬顏色（不會再因為排名改變而換色）
        
            val categoryColors = mapOf(
                "餐飲" to Color.parseColor("#FF7043"), // 亮橘
        "交通" to Color.parseColor("#42A5F5"), // 天藍
        "娛樂" to Color.parseColor("#AB47BC"), // 紫
        "購物" to Color.parseColor("#66BB6A"), // 翠綠
        "學習" to Color.parseColor("#FFCA28"), // 亮黃（跟橘色也拉開一點）
        "居住" to Color.parseColor("#3F51B5"), // 靛藍（原本的棕色換成沉穩靛藍）
        "醫療" to Color.parseColor("#EC407A"), // 桃紅
        "其他" to Color.parseColor("#9E9E9E")  // 正灰（中立色，最適合當「其他」）
        )


        val defaultColor = Color.parseColor("#94A3B8") // 灰（備用色）

        val slices = categoryTotals.map { entry ->
            PieChartView.Slice(
                label = entry.key,
                amount = entry.value.toFloat(),
                color = categoryColors[entry.key] ?: defaultColor
            )
        }

        pieChartView.setData(slices)

        val total = slices.sumOf { it.amount.toDouble() }
        val summaryBuilder = android.text.SpannableStringBuilder()

        slices.forEachIndexed { index, slice ->
            val percent = if (total > 0) (slice.amount / total * 100) else 0.0
            val dotStart = summaryBuilder.length
            summaryBuilder.append("● ")
            summaryBuilder.setSpan(
                android.text.style.ForegroundColorSpan(slice.color),
                dotStart,
                dotStart + 1,
                android.text.Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            val lineText = String.format(
                Locale.getDefault(),
                "%s：$%,.0f (%.1f%%)",
                slice.label,
                slice.amount,
                percent
            )
            summaryBuilder.append(lineText)
            if (index < slices.lastIndex) {
                summaryBuilder.append("\n")
            }
        }

        tvCategorySummary.text = summaryBuilder
    }

    override fun onResume() {
        super.onResume()
        enterTimeMillis = System.currentTimeMillis()
        val filter = IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION)
        registerReceiver(networkReceiver, filter)
    }

    override fun onPause() {
        super.onPause()
        unregisterReceiver(networkReceiver)
        val staySeconds = (System.currentTimeMillis() - enterTimeMillis) / 1000
        android.util.Log.d("UserTracking", "AnalyticsActivity 頁面停留時間：${staySeconds} 秒")
    }
}

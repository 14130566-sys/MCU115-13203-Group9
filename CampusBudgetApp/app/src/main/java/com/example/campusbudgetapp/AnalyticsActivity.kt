package com.example.campusbudgetapp

import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.concurrent.thread

class AnalyticsActivity : AppCompatActivity() {

    private lateinit var networkReceiver: NetworkReceiver
    private var enterTimeMillis: Long = 0L
    private lateinit var tvUsdRate: TextView
    private lateinit var tvJpyRate: TextView

    override fun onCreate(savedInstanceState: Bundle?) {


        val serviceIntent = android.content.Intent(this, BudgetMonitorService::class.java).apply {
            putExtra(BudgetMonitorService.EXTRA_SPENT, 9800.0)
            putExtra(BudgetMonitorService.EXTRA_BUDGET, 12000.0)
        }
        startService(serviceIntent)

        networkReceiver = NetworkReceiver {
            fetchExchangeRates()
        }

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_analytics)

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

        setupPieChart()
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

    private fun setupPieChart() {
        val pieChartView = findViewById<PieChartView>(R.id.pieChartView)
        val tvCategorySummary = findViewById<TextView>(R.id.tvCategorySummary)

        val sampleData = listOf(
            PieChartView.Slice("餐飲", 4500f, Color.parseColor("#FF7043")),
            PieChartView.Slice("交通", 1500f, Color.parseColor("#42A5F5")),
            PieChartView.Slice("娛樂", 2000f, Color.parseColor("#AB47BC")),
            PieChartView.Slice("購物", 1800f, Color.parseColor("#66BB6A"))
        )

        pieChartView.setData(sampleData)

        val total = sampleData.sumOf { it.amount.toDouble() }
        tvCategorySummary.text = sampleData.joinToString("\n") { slice ->
            val percent = if (total > 0) (slice.amount / total * 100) else 0.0
            String.format(
                Locale.getDefault(),
                "● %s：$%.0f (%.1f%%)",
                slice.label,
                slice.amount,
                percent
            )
        }
    }
        override fun onResume() {
            super.onResume()
            enterTimeMillis = System.currentTimeMillis()
            val filter = android.content.IntentFilter(android.net.ConnectivityManager.CONNECTIVITY_ACTION)
            registerReceiver(networkReceiver, filter)
        }

        override fun onPause() {
            super.onPause()
            unregisterReceiver(networkReceiver)
            val staySeconds = (System.currentTimeMillis() - enterTimeMillis) / 1000
            android.util.Log.d("UserTracking", "AnalyticsActivity 頁面停留時間：${staySeconds} 秒")
        }
    }

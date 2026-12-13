package com.example.campusbudgetapp

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val tvBudgetSummary = findViewById<TextView>(R.id.tvBudgetSummary)
        val etBudgetInput = findViewById<EditText>(R.id.etBudgetInput)
        val btnSaveBudget = findViewById<Button>(R.id.btnSaveBudget)

        val sharedPref = getSharedPreferences("BudgetPrefs", Context.MODE_PRIVATE)
        val currentBudget = sharedPref.getInt("monthly_budget", 15000)
        tvBudgetSummary.text = "本月預算：$$currentBudget\n剩餘可用：$$currentBudget"

        // 設定本月預算按鈕
        btnSaveBudget.setOnClickListener {
            val inputStr = etBudgetInput.text.toString().trim()
            if (inputStr.isEmpty()) {
                Toast.makeText(this, "請輸入預算金額", Toast.LENGTH_SHORT).show()
            } else {
                val newBudget = inputStr.toInt()
                sharedPref.edit().putInt("monthly_budget", newBudget).apply()
                tvBudgetSummary.text = "本月預算：$$newBudget\n剩餘可用：$$newBudget"
                etBudgetInput.text.clear()
                Toast.makeText(this, "本月預算已更新為 $$newBudget", Toast.LENGTH_SHORT).show()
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

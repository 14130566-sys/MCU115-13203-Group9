package com.example.campusbudgetapp

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val btnBack = findViewById<Button>(R.id.btnBack)
        val tvCurrentUser = findViewById<TextView>(R.id.tvCurrentUser)
        val etFeedback = findViewById<EditText>(R.id.etFeedback)
        val btnSubmitFeedback = findViewById<Button>(R.id.btnSubmitFeedback)
        val btnLogout = findViewById<Button>(R.id.btnLogout)

        // 返回上一頁
        btnBack.setOnClickListener {
            finish()
        }

        val sharedPref = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val currentUser = sharedPref.getString("current_user", "訪客")
        tvCurrentUser.text = "目前登入帳號：$currentUser"

        btnSubmitFeedback.setOnClickListener {
            val feedbackText = etFeedback.text.toString().trim()
            if (feedbackText.isEmpty()) {
                Toast.makeText(this, "請先輸入回饋內容再送出喔！", Toast.LENGTH_SHORT).show()
            } else {
                sharedPref.edit().putString("last_feedback", feedbackText).apply()
                etFeedback.text.clear()
                Toast.makeText(this, "感謝您的回饋！我們已收到您的建議。", Toast.LENGTH_LONG).show()
            }
        }

        btnLogout.setOnClickListener {
            sharedPref.edit().remove("current_user").apply()
            Toast.makeText(this, "已成功登出", Toast.LENGTH_SHORT).show()

            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }
}

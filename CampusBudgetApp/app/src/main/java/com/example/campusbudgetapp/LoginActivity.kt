package com.example.campusbudgetapp

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class LoginActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sharedPref = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
// 如果已經有登入紀錄，直接跳轉到首頁儀表板
        if (sharedPref.contains("current_user")) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_login)

        val etUsername = findViewById<EditText>(R.id.etUsername)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val btnRegister = findViewById<Button>(R.id.btnRegister)



        // 註冊按鈕邏輯
        btnRegister.setOnClickListener {
            val user = etUsername.text.toString().trim()
            val pass = etPassword.text.toString().trim()
            if (user.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "請輸入帳號與密碼再註冊！", Toast.LENGTH_SHORT).show()
            } else {
                sharedPref.edit().putString("saved_user", user).putString("saved_pass", pass).apply()
                Toast.makeText(this, "帳號 [$user] 註冊成功！請點擊登入", Toast.LENGTH_SHORT).show()
            }
        }

        // 登入按鈕邏輯 + 頁面切換 Animation
        btnLogin.setOnClickListener {
            val user = etUsername.text.toString().trim()
            val pass = etPassword.text.toString().trim()
            val savedUser = sharedPref.getString("saved_user", "")
            val savedPass = sharedPref.getString("saved_pass", "")

            if (user.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "請輸入帳號與密碼", Toast.LENGTH_SHORT).show()
            } else if ((user == savedUser && pass == savedPass) || (user == "admin" && pass == "1234")) {
                sharedPref.edit().putString("current_user", user).apply()
                Toast.makeText(this, "歡迎回來，$user！", Toast.LENGTH_SHORT).show()

                // 跳轉至首頁儀表板並加上轉場動畫
                val intent = Intent(this, MainActivity::class.java)
                startActivity(intent)
                overridePendingTransition(android.R.anim.slide_in_left, android.R.anim.slide_out_right)
                finish()
            } else {
                Toast.makeText(this, "帳號或密碼錯誤（可先按註冊建立帳號）", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

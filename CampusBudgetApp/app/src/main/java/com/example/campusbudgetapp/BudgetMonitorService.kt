package com.example.campusbudgetapp

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat

class BudgetMonitorService : Service() {

    companion object {
        const val CHANNEL_ID = "budget_alert_channel"
        const val NOTIFICATION_ID = 1001
        const val EXTRA_SPENT = "extra_spent"
        const val EXTRA_BUDGET = "extra_budget"
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // 接收目前花費與每月預算（若沒傳入，預設先用 9800 / 12000 = 81.7% 方便測試）
        val spent = intent?.getDoubleExtra(EXTRA_SPENT, 9800.0) ?: 9800.0
        val budget = intent?.getDoubleExtra(EXTRA_BUDGET, 12000.0) ?: 12000.0

        if (budget > 0 && spent >= budget * 0.8) {
            val percent = (spent / budget * 100).toInt()
            sendBudgetAlert(percent, spent.toInt(), budget.toInt())
        }

        // 執行完通知檢查後自動結束，節省資源
        stopSelf(startId)
        return START_NOT_STICKY
    }

    private fun sendBudgetAlert(percent: Int, spent: Int, budget: Int) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Android 8.0 以上需要建立通知頻道
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "預算超支提醒",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "當本月支出超過預算 80% 時發送提醒"
            }
            manager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("預算提醒：已達 $percent%！")
            .setContentText("本月已支出 $$spent / 預算 $$budget，請留意開銷。")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        manager.notify(NOTIFICATION_ID, notification)
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
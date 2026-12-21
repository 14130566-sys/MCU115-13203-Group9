package com.example.campusbudgetapp

import android.Manifest
import android.R
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat

class BudgetMonitorService : Service() {

    companion object {
        const val CHANNEL_ID = "budget_alert_channel"
        const val NOTIFICATION_ID = 1001
        const val EXTRA_SPENT = "extra_spent"
        const val EXTRA_BUDGET = "extra_budget"
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null || !intent.hasExtra(EXTRA_SPENT) || !intent.hasExtra(EXTRA_BUDGET)) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        val spent = intent.getDoubleExtra(EXTRA_SPENT, 0.0)
        val budget = intent.getDoubleExtra(EXTRA_BUDGET, 0.0)

        if (budget > 0 && spent >= budget * 0.8) {
            val percent = (spent / budget * 100).toInt()
            sendBudgetAlert(percent, spent.toInt(), budget.toInt())
        }

        stopSelf(startId)
        return START_NOT_STICKY
    }

    private fun sendBudgetAlert(percent: Int, spent: Int, budget: Int) {
        // Android 13 (API level 33)+ 必須有 POST_NOTIFICATIONS 執行時權限
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
        }

        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        // 建立 NotificationChannel (Android 8.0 / API 26+)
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

        val title = if (percent >= 100) "預算提醒：已超支！" else "預算提醒：已達 $percent%！"

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText("本月已支出 $$spent / 預算 $$budget，請留意開銷。")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        manager.notify(NOTIFICATION_ID, notification)
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

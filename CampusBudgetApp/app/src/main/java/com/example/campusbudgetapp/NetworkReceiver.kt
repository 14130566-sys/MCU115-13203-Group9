package com.example.campusbudgetapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.widget.Toast

class NetworkReceiver(
    private val onNetworkRestored: (() -> Unit)? = null
) : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (isNetworkAvailable(context)) {
            Toast.makeText(context, "網路已連線，正在同步最新匯率...", Toast.LENGTH_SHORT).show()
            onNetworkRestored?.invoke()
        } else {
            Toast.makeText(context, "目前無網路連線，匯率可能不是最新", Toast.LENGTH_SHORT).show()
        }
    }

    private fun isNetworkAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
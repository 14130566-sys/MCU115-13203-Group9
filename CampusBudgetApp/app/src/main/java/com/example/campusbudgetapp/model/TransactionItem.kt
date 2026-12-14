package com.example.campusbudgetapp.model

data class TransactionItem(
    val id: Long = 0,
    val type: String, // "EXPENSE" 或 "INCOME"
    val title: String,
    val amount: Double,
    val category: String,
    val currency: String,
    val date: String,
    val timestamp: Long = System.currentTimeMillis()
)

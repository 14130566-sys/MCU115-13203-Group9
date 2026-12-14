package com.example.campusbudgetapp.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.campusbudgetapp.R
import com.example.campusbudgetapp.db.TransactionDbHelper
import com.example.campusbudgetapp.model.TransactionItem
import java.util.Locale

class TransactionAdapter(
    private var list: List<TransactionItem>,
    private val onDeleteClick: (TransactionItem) -> Unit
) : RecyclerView.Adapter<TransactionAdapter.ViewHolder>() {

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTag: TextView = itemView.findViewById(R.id.tvTag)
        val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        val tvSubInfo: TextView = itemView.findViewById(R.id.tvSubInfo)
        val tvAmount: TextView = itemView.findViewById(R.id.tvAmount)
        val btnDelete: View = itemView.findViewById(R.id.btnDelete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_transaction, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = list[position]
        val context = holder.itemView.context

        holder.tvTitle.text = item.title
        holder.tvSubInfo.text = "${item.date} • ${item.category} • ${item.currency}"

        if (item.type == TransactionDbHelper.TYPE_EXPENSE) {
            holder.tvTag.text = "支出"
            holder.tvTag.setBackgroundResource(R.drawable.bg_expense_chip)
            holder.tvTag.setTextColor(Color.parseColor("#DC2626"))

            val formattedAmount = String.format(Locale.getDefault(), "-$%.0f", item.amount)
            holder.tvAmount.text = formattedAmount
            holder.tvAmount.setTextColor(Color.parseColor("#DC2626"))
        } else {
            holder.tvTag.text = "收入"
            holder.tvTag.setBackgroundResource(R.drawable.bg_income_chip)
            holder.tvTag.setTextColor(Color.parseColor("#16A34A"))

            val formattedAmount = String.format(Locale.getDefault(), "+$%.0f", item.amount)
            holder.tvAmount.text = formattedAmount
            holder.tvAmount.setTextColor(Color.parseColor("#16A34A"))
        }

        holder.btnDelete.setOnClickListener {
            onDeleteClick(item)
        }
    }

    override fun getItemCount(): Int = list.size

    fun updateData(newList: List<TransactionItem>) {
        list = newList
        notifyDataSetChanged()
    }
}

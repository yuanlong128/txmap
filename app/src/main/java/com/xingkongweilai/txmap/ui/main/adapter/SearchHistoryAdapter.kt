package com.xingkongweilai.txmap.ui.main.adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.xingkongweilai.txmap.R

class SearchHistoryAdapter(
    private val context: Context,
    private val historyList: List<SearchHistoryItem>,
    private val onItemClick: (SearchHistoryItem) -> Unit,
    private val onGoThereClick: (SearchHistoryItem) -> Unit
) : RecyclerView.Adapter<SearchHistoryAdapter.ViewHolder>() {

    data class SearchHistoryItem(
        val id: String,
        val name: String,
        val address: String
    )

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(context).inflate(R.layout.item_searchhistory, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = historyList[position]
        holder.tvLocal.text = item.name
        holder.tvLocalDetails.text = item.address

        holder.itemView.setOnClickListener {
            onItemClick(item)
        }

        holder.imgDaohan.setOnClickListener {
            onGoThereClick(item)
        }
    }

    override fun getItemCount(): Int {
        return historyList.size
    }

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvLocal: TextView = itemView.findViewById(R.id.tv_local)
        val tvLocalDetails: TextView = itemView.findViewById(R.id.tv_localdetails)
        val imgDaohan: ImageView = itemView.findViewById(R.id.img_daohan)
    }
}

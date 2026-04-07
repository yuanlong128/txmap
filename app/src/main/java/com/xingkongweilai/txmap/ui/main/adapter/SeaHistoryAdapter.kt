package com.xingkongweilai.txmap.ui.main.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.xingkongweilai.txmap.R

class SeaHistoryAdapter(private val dataList: List<String>,
                        private val onItemClick: (String, Int) -> Unit) :
    RecyclerView.Adapter<SeaHistoryAdapter.FlowViewHolder>() {

    // ViewHolder：承载Item布局
    inner class FlowViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvItem: TextView = itemView.findViewById(R.id.tvItem)
    }

    // 创建ViewHolder（加载Item布局）
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FlowViewHolder {
        val itemView = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_history_text, parent, false)
        return FlowViewHolder(itemView)
    }

    // 绑定数据到ViewHolder
    override fun onBindViewHolder(holder: FlowViewHolder, position: Int) {
        val itemData = dataList[position]
        holder.tvItem.text = dataList[position]

        // 核心：为Item视图设置点击事件
        holder.itemView.setOnClickListener {
            // 触发回调，传递当前Item的数据和位置
            onItemClick(itemData, position)
        }
    }

    // 数据数量
    override fun getItemCount(): Int = dataList.size
}
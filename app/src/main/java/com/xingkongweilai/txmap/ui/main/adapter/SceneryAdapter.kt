package com.xingkongweilai.txmap.ui.main.adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.xingkongweilai.txmap.R
import com.xingkongweilai.txmap.ui.main.fragment.SceneryItem
import com.xingkongweilai.txmap.view.RatingStarView
import com.bumptech.glide.Glide

class SceneryAdapter(
    private val context: Context,
    private val list: List<SceneryItem>,
    private val onClick: (Int) -> Unit
) : RecyclerView.Adapter<SceneryAdapter.VH>() {

    inner class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imageHead: ImageView = itemView.findViewById(R.id.image_head)
        val textName: TextView = itemView.findViewById(R.id.text_name)
        val ratingBar: RatingStarView = itemView.findViewById(R.id.ratingView)
        val tvJing: TextView = itemView.findViewById(R.id.tv_jing)
        val textDesc: TextView = itemView.findViewById(R.id.text_desc)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(context).inflate(R.layout.item_scenery, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = list[position]
        Glide.with(context).load(item.imageRes).into(holder.imageHead)
        holder.textName.text = item.name
        holder.textDesc.text = item.desc
        holder.ratingBar.rating = item.rating
        holder.ratingBar.isIndicator = true
        holder.tvJing.text = "景点推荐"
        holder.itemView.setOnClickListener { onClick(position) }
    }

    override fun getItemCount() = list.size
}
package com.xingkongweilai.txmap.ui.main.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.xingkongweilai.txmap.R
import com.amap.api.services.core.PoiItem
import java.util.ArrayList

class SearchResultAdapter(
    private val mListener: OnItemClickListener
) : RecyclerView.Adapter<SearchResultAdapter.ViewHolder>() {

    private var mPoiList: MutableList<PoiItem> = ArrayList()

    interface OnItemClickListener {
        fun onItemClick(poiItem: PoiItem)
    }

    fun setData(list: List<PoiItem>) {
        mPoiList = list.toMutableList()
        notifyDataSetChanged()
    }

    fun getData(): List<PoiItem> {
        return mPoiList
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_search_result, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val poiItem = mPoiList[position]
        holder.tvTitle.text = poiItem.title
        holder.tvAddress.text = poiItem.snippet

//        val mapPlace = MapPlace.fromPoiItem(poiItem)
//        val startPoint: LocationSnapshot? = MainApplication.mCurrentLocation

//        if (startPoint != null && poiItem.latLonPoint != null) {
//            holder.tvDistance.text = FormatUtils.formatLineDistance(startPoint, mapPlace)
//        } else {
//            holder.tvDistance.text = ""
//        }

        holder.itemView.setOnClickListener {
            mListener.onItemClick(poiItem)
        }
    }

    override fun getItemCount(): Int {
        return mPoiList.size
    }

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTitle: TextView = itemView.findViewById(R.id.tv_title)
        val tvAddress: TextView = itemView.findViewById(R.id.tv_address)
//        val tvDistance: TextView = itemView.findViewById(R.id.tv_distance)
    }
}
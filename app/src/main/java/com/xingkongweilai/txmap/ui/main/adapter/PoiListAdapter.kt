package com.xingkongweilai.txmap.ui.main.adapter

import android.content.Context
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.xingkongweilai.txmap.R
import com.amap.api.maps.AMapUtils
import com.amap.api.maps.model.LatLng
import com.amap.api.services.core.PoiItemV2
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.bumptech.glide.request.RequestOptions

class PoiListAdapter(
    private val context: Context,
    private var items: MutableList<PoiItemV2>,
    private var currentLocation: LatLng?, // 允许初始为 null
    private val listener: OnItemClickListener,
    private val type:Int
) : RecyclerView.Adapter<PoiListAdapter.PoiViewHolder>() {

    // 日志统一Tag
    private val TAG = "PoiListAdapter"

    // 点击接口：Item点击 + 电话点击
    interface OnItemClickListener {
        fun onItemClick(position: Int, poi: PoiItemV2)
        fun onPhoneClick(phoneNumber: String)
    }

    // POI数据提取工具（适配反编译的Business类，移除标签逻辑）
    private object PoiDataExtractor {
        // 1. 获取评分（从Business.getmRating()提取，String转Float）
        fun getScore(poi: PoiItemV2): Float? {
            return try {
                val business = poi.business ?: return null
                val scoreStr = business.getmRating()?.trim()
                // 过滤无效评分（空、"0"、"暂无"等）
                if (scoreStr.isNullOrBlank() || scoreStr == "0" || scoreStr.lowercase() == "暂无") {
                    null
                } else {
                    scoreStr.toFloatOrNull() // 转Float（避免非数字字符串崩溃）
                }
            } catch (e: Exception) {
                null
            }
        }

        // 2. 获取营业时间（优先今日，再本周）
        fun getOpenTime(poi: PoiItemV2): String? {
            return try {
                val business = poi.business ?: return null
                var openTime = business.getOpentimeToday()?.trim()
                if (openTime.isNullOrBlank()) {
                    openTime = business.getOpentimeWeek()?.trim()
                }
                openTime
            } catch (e: Exception) {
                null
            }
        }

        // 3. 获取电话（优先官方接口，再从snippet提取）
        fun getPhoneNumber(poi: PoiItemV2): String {
            return try {
                val business = poi.business
                val officialTel = business?.getTel()?.trim() ?: ""
                if (officialTel.isNotBlank()) {
                    return officialTel
                }
                // 备用：从snippet提取电话
                extractPhoneFromSnippet(poi.snippet ?: "")
            } catch (e: Exception) {
                extractPhoneFromSnippet(poi.snippet ?: "")
            }
        }

        // 辅助：从snippet正则提取电话
        private fun extractPhoneFromSnippet(snippet: String): String {
            if (snippet.isBlank()) return ""
            // 匹配手机号（13-19开头11位）+ 固话（0xx-xxxxxxx/0xx xxxxxxx）
            val phoneRegex = Regex("(1[3-9]\\d{9})|(0\\d{2,3}[-\\s]?\\d{7,8})")
            return phoneRegex.find(snippet)?.value ?: ""
        }

        fun getTwoWordTag(poi: PoiItemV2): String {
            // 1. 提取POI的公开分类/描述文本（无Business类依赖，避免爆红）
            val poiText = buildString {
                append(poi.typeDes ?: "") // 高德官方分类描述（核心！优先使用）
                append(" ")
                append(poi.typeCode ?: "") // 高德POI类型编码（备用）
                append(" ")
                append(poi.snippet ?: "") // 地址描述（兜底）
                append(" ")
                append(poi.title ?: "") // POI名称（补充匹配）
            }.lowercase() // 转小写，忽略大小写匹配

            // 2. 原业务分类匹配逻辑不变（确保标签和筛选分类一致）
            return when {
                // 匹配“家政保洁”→标签“家政”
                poiText.contains("家政") || poiText.contains("保洁") || poiText.contains("保姆") || poiText.contains("月嫂") -> "家政"
                // 匹配“洗衣洗鞋”→标签“洗衣”
                poiText.contains("洗衣") || poiText.contains("洗鞋") || poiText.contains("干洗") || poiText.contains("洗护") -> "洗衣"
                // 匹配“家电维修”→标签“家电”
                poiText.contains("家电") || poiText.contains("电器") || poiText.contains("维修") && (poiText.contains("电视") || poiText.contains("冰箱") || poiText.contains("空调")) -> "家电"
                // 匹配“房屋维修”→标签“房屋”
                poiText.contains("房屋") || poiText.contains("装修") || poiText.contains("维修") && (poiText.contains("水电") || poiText.contains("墙面") || poiText.contains("门窗")) -> "房屋"
                // 匹配“搬家”→标签“搬家”
                poiText.contains("搬家") || poiText.contains("货运") || poiText.contains("搬运") -> "搬家"
                // 匹配“美食”→标签“美食”
                poiText.contains("餐饮") || poiText.contains("美食") || poiText.contains("餐厅") || poiText.contains("小吃") || poiText.contains("火锅") || poiText.contains("烧烤") -> "美食"
                // 兜底：无匹配分类时显示“推荐”
                else -> "推荐"
            }
        }
    }

    // ViewHolder（绑定Item布局控件）
    inner class PoiViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView), View.OnClickListener {
        private val imageHead: ImageView = itemView.findViewById(R.id.image_head) // 封面图
        private val textJl: TextView = itemView.findViewById(R.id.text_jl) // 距离
        private val textName: TextView = itemView.findViewById(R.id.text_name) // 名称
        private val textPf: TextView = itemView.findViewById(R.id.text_pf) // 评分
        private val textPf2: TextView = itemView.findViewById(R.id.text_pf2) // 评分
        private val textPf3: TextView = itemView.findViewById(R.id.text_pf3) // 评论数（还原原用途）
        private val textTime: TextView = itemView.findViewById(R.id.text_time) // 营业时间
        private val tvPhone: TextView = itemView.findViewById(R.id.tv_phone) // 电话按钮
        private val itemMain: View = itemView.findViewById(R.id.item_main) // Item点击区域

        init {
            // 绑定点击事件
            itemMain.setOnClickListener(this)
            tvPhone.setOnClickListener { onPhoneClick() }
        }

        // 绑定POI数据到控件
        fun bind(poi: PoiItemV2) {
            try {
                // 1. 封面图（保持不变）
                if (poi.photos.isNotEmpty()) {
                    val photoUrl = poi.photos[0].url
                    Glide.with(context)
                        .load(photoUrl)
                        .centerCrop()
                        .apply(
                            RequestOptions()
                                .transform(RoundedCorners(30)) // 30dp圆角
                                .diskCacheStrategy(DiskCacheStrategy.ALL) // 缓存优化
                                .placeholder(R.mipmap.cxcgl_img31) // 加载中默认图
                                .error(R.mipmap.cxcgl_img31) // 加载失败默认图
                        )
                        .into(imageHead)
                } else {
                    Glide.with(context)
                        .load(R.mipmap.cxcgl_img31)
                        .centerCrop()
                        .transform(RoundedCorners(30))
                        .into(imageHead)
                }

                // 2. 名称（保持不变）
                textName.text = poi.title ?: "未知名称"

                // 3. 地址（保持不变）
                val city = poi.cityName ?: ""
                val adName = poi.adName ?: ""
                val snippet = poi.snippet ?: ""
                val address = "$city$adName$snippet".trim()
                // 4. 距离（关键修改2：处理 currentLocation 为 null 的情况，同时检查poi.latLonPoint是否为null）
                if (poi.latLonPoint != null) {
                    Log.d(TAG, "POI坐标：${poi.latLonPoint.latitude}, ${poi.latLonPoint.longitude}")
                    val poiLatLng = LatLng(poi.latLonPoint.latitude, poi.latLonPoint.longitude)
                    textJl.text = calPointDistance(poiLatLng)
                } else {
                    Log.d(TAG, "POI坐标为空")
                    textJl.text = "未知距离"
                }

                // 5. 评分（核心修复：无评分时隐藏textPf2）
                val score = PoiDataExtractor.getScore(poi)
                if (score != null) {
                    textPf.text = score.toString() // 显示具体评分（如"4.8"）
                    textPf2.visibility = View.VISIBLE // 有评分时显示textPf2
                } else {
                    textPf.text = "暂无评分" // 无评分时显示提示文本
                    textPf2.visibility = View.GONE // 隐藏多余的评分控件
                }

                // 6. 评论数（保持不变）
                textPf3.text = "暂无评论"

                // 7. 营业时间（保持不变）
                val openTime = PoiDataExtractor.getOpenTime(poi)
                textTime.text = if (openTime.isNullOrBlank()) "营业时间：未知" else "营业时间：$openTime"

                // 8. 电话（保持不变）
                val phoneNumber = PoiDataExtractor.getPhoneNumber(poi)
                tvPhone.tag = phoneNumber
                // tvPhone.visibility = if (phoneNumber.isBlank()) View.GONE else View.VISIBLE

            } catch (e: Exception) {
                Log.e(TAG, "绑定POI数据失败：${poi.title}", e)
                // 异常时默认隐藏textPf2
                textName.text = "未知名称"
                textJl.text = "未知"
                textPf.text = "暂无评分"
                textPf2.visibility = View.GONE // 异常时也隐藏
                textPf3.text = "暂无评论"
                textTime.text = "营业时间：未知"
                tvPhone.visibility = View.GONE
            }
        }

        // Item整体点击（使用bindingAdapterPosition确保位置正确）
        override fun onClick(v: View?) {
            val position = bindingAdapterPosition
            if (position != RecyclerView.NO_POSITION) {
                listener.onItemClick(position, items[position])
            }
        }

        // 电话点击（触发拨号回调）
        private fun onPhoneClick() {
            val phoneNumber = tvPhone.tag.toString()
            if (phoneNumber.isEmpty()){
                Toast.makeText(context, "暂无有效电话", Toast.LENGTH_SHORT).show()
            }else {
                listener.onPhoneClick(phoneNumber)
            }
            Log.e("opop======",phoneNumber)

        }
    }

    // ---------------------- 适配器基础方法 ----------------------
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PoiViewHolder {
        // 加载Item布局（确保布局文件R.layout.item_poi存在）
        val itemView = LayoutInflater.from(context)
            .inflate(R.layout.item_poi, parent, false)
        return PoiViewHolder(itemView)
    }

    override fun onBindViewHolder(holder: PoiViewHolder, position: Int) {
        // 绑定对应位置的POI数据
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    // ---------------------- 工具方法 ----------------------
    // 计算当前定位与POI的直线距离（关键修改3：处理 currentLocation 为 null）
    private fun calPointDistance(poiLatLng: LatLng): String {
        return try {
            currentLocation ?: return "未知距离"

            Log.d(TAG, "计算距离：currentLocation=$currentLocation, poiLatLng=$poiLatLng")
            val distance = AMapUtils.calculateLineDistance(currentLocation, poiLatLng)
            Log.d(TAG, "计算结果：distance=$distance")

            if (distance > 1000) {
                // 大于1000米 → 显示 km，保留1位小数
                String.format("%.1fkm", distance / 1000.0)
            } else {
                // 小于等于1000米 → 显示 m
                "${distance.toInt()}m"
            }
        } catch (e: Exception) {
            Log.e(TAG, "计算距离失败", e)
            "未知距离"
        }
    }

    // 局部刷新：添加新数据（下拉加载更多）
    fun addData(newItems: List<PoiItemV2>) {
        if (newItems.isEmpty()) {
            Log.w(TAG, "添加的POI数据为空")
            return
        }
        val startPosition = items.size
        items.addAll(newItems)
        notifyItemRangeInserted(startPosition, newItems.size) // 局部刷新，性能更优
    }

    // 全量刷新：替换所有数据（下拉刷新）
    fun refreshData(newItems: List<PoiItemV2>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    // 清空数据
    fun clearData() {
        items.clear()
        notifyDataSetChanged()
    }

    // 新增：更新当前定位（修复Fragment调用报错）
    fun setCurrentLocation(newLocation: LatLng?) { // 参数也改为可空
        this.currentLocation = newLocation
        notifyDataSetChanged() // 刷新列表，重新计算距离
    }

}
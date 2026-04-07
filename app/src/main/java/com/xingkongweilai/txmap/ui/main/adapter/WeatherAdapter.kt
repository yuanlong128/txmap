package com.xingkongweilai.txmap.ui.main.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.xingkongweilai.txmap.R
import com.xingkongweilai.txmap.ui.main.vm.WeatherForecast
import kotlin.collections.indices
import kotlin.ranges.until
import kotlin.text.toInt


class WeatherAdapter(private val weatherList: List<WeatherForecast>) :
    RecyclerView.Adapter<WeatherAdapter.WeatherViewHolder>() {

    private var selectedPosition = 0
    private var listener: OnItemSelectedListener? = null

    // 选中项变化监听接口
    interface OnItemSelectedListener {
        fun onItemSelected(forecast: WeatherForecast, position: Int)
    }

    // 设置监听器方法
    fun setOnItemSelectedListener(listener: OnItemSelectedListener) {
        this.listener = listener
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WeatherViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_weather, parent, false)
        return WeatherViewHolder(view)
    }

    // 数字星期转中文（1=周一，7=周日）
    private fun getWeekChinese(weekNum: String): String {
        val weeks = arrayOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")
        return try {
            val key = weekNum.toInt() - 1
            if (key in weeks.indices) weeks[key] else "未知"
        } catch (e: NumberFormatException) {
            "未知"
        }
    }

    override fun onBindViewHolder(holder: WeatherViewHolder, position: Int) {
        val forecast = weatherList[position]

        // 1. 绑定星期（如：周二）
        holder.weekText.text = getWeekChinese(forecast.week)

        // 2. 绑定天气图标（保持原有逻辑，优化空值判断）
        val weatherType = forecast.weather?.trim() ?: ""
        holder.weatherIcon.setImageResource(
            when (weatherType) {
                "晴" -> R.mipmap.ic_weat_qt
                "多云" -> R.mipmap.ic_weat_douy
                "阴" -> R.mipmap.ic_weat_yt
                "雨", "小雨" -> R.mipmap.ic_weat_xy
                "中雨" -> R.mipmap.ic_weat_zy
                "大雨" -> R.mipmap.ic_weat_day
                "雪", "小雪" -> R.mipmap.ic_weat_xx
                "中雪" -> R.mipmap.ic_weat_zx
                "雾" -> R.mipmap.ic_weat_w
                "雷阵雨" -> R.mipmap.ic_weat_lzy
                // 所有未匹配的情况返回默认图标（原逻辑默认返回晴的图标，此处保持一致）
                else -> R.mipmap.ic_weat_qt
            }
        )

        // 3. 核心修复：拼接最低温/最高温（适配单控件布局）
        // 格式：最低温°/最高温°（如：9°/18°），与布局示例一致
        val minTemp = forecast.tempMin ?: "0" // 最低温（夜间温度）
        val maxTemp = forecast.tempMax ?: "0"  // 最高温（日间温度）
        holder.tempText.text = "$minTemp°/$maxTemp°"

        // 4. 选中状态背景（适配白色文字，用半透明深色背景，避免文字看不见）
        updateItemBackground(holder.itemMain, position)

        // 点击事件
        holder.itemView.setOnClickListener {
            setSelectedPosition(position, true)
        }
    }

    // 更新选中项背景（适配白色文字：选中时深色半透明，未选中透明）
    private fun updateItemBackground(itemMain: LinearLayout, position: Int) {
        if (selectedPosition == position) {
            // 选中背景：半透明黑色（可根据需求调整颜色）
            // itemMain.setBackgroundResource(R.drawable.bg_weather_selected)
        } else {
            // 未选中：透明背景
            itemMain.setBackgroundResource(R.color.transparent)
        }
    }

    // 外部设置选中位置的方法
    fun setSelectedPosition(position: Int, fromUserClick: Boolean = false) {
        if (position in 0 until itemCount && position != selectedPosition) {
            val previousSelected = selectedPosition
            selectedPosition = position
            // 通知前一个和当前选中项更新背景
            notifyItemChanged(previousSelected)
            notifyItemChanged(selectedPosition)
            // 用户点击时回调
            if (fromUserClick) {
                listener?.onItemSelected(weatherList[position], position)
            }
        }
    }

    override fun getItemCount(): Int = weatherList.size

    // 适配布局的控件引用（仅3个控件：星期、图标、温度）
    inner class WeatherViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val itemMain: LinearLayout = itemView.findViewById(R.id.item_main) // 根布局（控制背景）
        val weekText: TextView = itemView.findViewById(R.id.tv_weather_week) // 星期
        val weatherIcon: ImageView = itemView.findViewById(R.id.image_1) // 天气图标
        val tempText: TextView = itemView.findViewById(R.id.tv_feature_temperature_start) // 温度（最低/最高）
    }
}
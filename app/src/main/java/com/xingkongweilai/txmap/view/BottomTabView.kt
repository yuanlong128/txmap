package com.xingkongweilai.txmap.view

import android.content.Context
import android.graphics.Color
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.toColorInt

class BottomTabView : LinearLayout {

    /**
     * 当前选中的下标
     */
    private var selectedIndex: Int = 0

    /**
     * 未选中 / 选中 状态下的图标列表
     */
    private var normalIcons: List<Int> = emptyList()
    private var selectedIcons: List<Int> = emptyList()

    /**
     * 选中/未选中文字颜色，可在外部修改
     */
    var selectedTextColor: Int = "#000000".toColorInt()
    var normalTextColor: Int = Color.GRAY
    val imageWith = 24
    val textSize=10f
    /**
     * tab 点击回调
     */
    var onTabSelected: ((index: Int) -> Unit)? = null

    constructor(context: Context) : super(context) {
        initView()
    }

    constructor(context: Context, attrs: AttributeSet) : super(context, attrs) {
        initView()
    }

    private fun initView() {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
    }

    /**
     * 外部调用，设置底部 tab 数据
     * @param normalIcons 未选中状态图标资源 id 列表
     * @param selectedIcons 选中状态图标资源 id 列表
     * @param titles 标题文案列表
     * @param defaultIndex 默认选中的下标
     */
    fun setTabs(normalIcons: List<Int>, selectedIcons: List<Int>, titles: List<String>, defaultIndex: Int = 0) {
        if (normalIcons.size != titles.size || selectedIcons.size != titles.size) {
            throw kotlin.IllegalArgumentException("normalIcons, selectedIcons and titles size must be equal")
        }

        this.normalIcons = normalIcons
        this.selectedIcons = selectedIcons

        removeAllViews()
        selectedIndex = defaultIndex.coerceIn(0, titles.lastIndex)

        for (i in titles.indices) {
            addView(createTabView(i, titles[i]))
        }

        updateTabState()
    }

    private data class TabHolder(val iconView: ImageView, val textView: TextView)



    private fun createTabView(index: Int, title: String): View {
        val container = LinearLayout(context)

        container.orientation = VERTICAL
        container.gravity = Gravity.CENTER
        container.layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)

        val imageView = ImageView(context)
        // 默认先展示未选中图标
        if (normalIcons.isNotEmpty() && index < normalIcons.size) {
            imageView.setImageResource(normalIcons[index])
        }

        val imageParams = LayoutParams(dp2px(imageWith.toFloat()), dp2px(imageWith.toFloat()))
        imageView.scaleType = ImageView.ScaleType.FIT_XY
        imageView.layoutParams = imageParams

        val textView = TextView(context)
        textView.text = title
        textView.setTextSize(textSize)
        textView.setTextColor(normalTextColor)
        val textParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
        textParams.topMargin = dp2px(2f)
        textView.layoutParams = textParams

        container.addView(imageView)
        container.addView(textView)

        container.setOnClickListener {
            if (selectedIndex != index) {
                selectedIndex = index
                updateTabState()
                onTabSelected?.invoke(index)
            }
        }

        // 为了后续方便更新状态，把 icon 和 TextView 放到 tag 里
        container.tag = TabHolder(imageView, textView)

        return container
    }

    /**
     * 切换选中状态时，更新所有 Tab 的文字颜色
     */
    private fun updateTabState() {
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            val holder = child.tag as? TabHolder ?: continue
            holder.textView.setTextColor(if (i == selectedIndex) selectedTextColor else normalTextColor)
            // 更新图标
            if (normalIcons.isNotEmpty() && selectedIcons.isNotEmpty()
                && i < normalIcons.size && i < selectedIcons.size
            ) {
                holder.iconView.setImageResource(if (i == selectedIndex) selectedIcons[i] else normalIcons[i])
            }
        }
    }

    private fun dp2px(dp: Float): Int {
        val density = resources.displayMetrics.density
        return (dp * density + 0.5f).toInt()
    }
}
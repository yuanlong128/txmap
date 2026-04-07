package com.xingkongweilai.txmap.com

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.coordinatorlayout.widget.CoordinatorLayout
import com.xingkongweilai.txmap.R
import com.xingkongweilai.txmap.utils.DisplayUtil
import com.google.android.material.snackbar.Snackbar

class PermissionSnackbar(
    private val context: Context,
    private val rootView: View
) {
    private var snackbar: Snackbar? = null
    private var overlayView: View? = null // 半透明背景遮罩

    @SuppressLint("RestrictedApi")
    fun show(
        title: String = "权限使用说明",
        message: String = "申请权限",
        topMarginDp: Float = 100f
    ) {
        // 1. 先移除旧的遮罩和Snackbar，避免重复显示
        dismiss()

        // 2. 创建并添加半透明遮罩
        val overlayAlpha: Float = 0.6f
        overlayView = View(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.BLACK)
            alpha = overlayAlpha
            // 遮罩点击事件：点击遮罩不关闭（若需要关闭，可在这里调用dismiss()）
            setOnClickListener { /* 空实现，避免点击穿透 */ }
        }
        
        // 找到合适的容器添加遮罩
        val containerView = findSuitableContainer(rootView)
        containerView?.addView(overlayView)

        // 3. 创建Snackbar（LENGTH_INDEFINITE：无限显示，直到手动dismiss）
        snackbar = Snackbar.make(rootView, "", Snackbar.LENGTH_INDEFINITE)
        val snackbarView = snackbar?.view ?: return
        val snackbarLayout = snackbarView as Snackbar.SnackbarLayout // Snackbar的根布局（垂直LinearLayout）

        // 4. 清除Snackbar默认样式（背景、内边距等）
        snackbarView.background = null // 移除默认背景
        snackbarLayout.removeAllViews() // 移除默认的TextView
        snackbarLayout.setPadding(0, 0, 0, 0) // 清除默认内边距，避免顶部留白

        // 5. 加载自定义布局并添加到SnackbarLayout
        val inflater = LayoutInflater.from(context)
        val customView = inflater.inflate(R.layout.common_snacker_top, null)
        val titleView = customView.findViewById<TextView>(R.id.tv_snack_title)
        val messageView = customView.findViewById<TextView>(R.id.tv_snack_message)
        titleView.text = title
        messageView.text = message
        // 将自定义布局添加到SnackbarLayout（居中显示）
        snackbarLayout.addView(
            customView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        // 6. 核心修复：处理父容器布局参数，强制置顶
        val topMarginPx = DisplayUtil.dpToPx(context, topMarginDp)
        // 获取Snackbar的父容器布局参数（关键！控制Snackbar在屏幕中的位置）
        val parentLayoutParams = snackbarView.layoutParams

        when (parentLayoutParams) {
            // 情况1：父容器是 CoordinatorLayout（最常见场景，如AppCompatActivity默认根布局）
            is CoordinatorLayout.LayoutParams -> {
                parentLayoutParams.gravity = Gravity.TOP // 强制顶部对齐
                parentLayoutParams.topMargin = topMarginPx // 顶部边距
                parentLayoutParams.width = CoordinatorLayout.LayoutParams.MATCH_PARENT // 宽度占满
            }
            // 情况2：父容器是 FrameLayout（如部分自定义根布局）
            is FrameLayout.LayoutParams -> {
                parentLayoutParams.gravity = Gravity.TOP
                parentLayoutParams.topMargin = topMarginPx
                parentLayoutParams.width = FrameLayout.LayoutParams.MATCH_PARENT
            }
            // 情况3：父容器是 LinearLayout（较少见）
            is LinearLayout.LayoutParams -> {
                parentLayoutParams.gravity = Gravity.TOP
                parentLayoutParams.topMargin = topMarginPx
                parentLayoutParams.width = LinearLayout.LayoutParams.MATCH_PARENT
            }
            // 情况4：其他支持边距的容器（兜底）
            is ViewGroup.MarginLayoutParams -> {
                parentLayoutParams.topMargin = topMarginPx
                parentLayoutParams.width = ViewGroup.LayoutParams.MATCH_PARENT
                // 若容器不支持gravity，通过padding置顶（兜底方案）
                snackbarView.setPadding(0, topMarginPx, 0, 0)
            }
        }

        // 应用修改后的布局参数到SnackbarView
        snackbarView.layoutParams = parentLayoutParams
        // 确保Snackbar背景透明（避免默认阴影）
        snackbar?.setBackgroundTint(Color.TRANSPARENT)

        // 7. 显示Snackbar
        snackbar?.show()
    }

    private fun findSuitableContainer(view: View): ViewGroup? {
        var current: View? = view
        while (current != null) {
            if (current is FrameLayout || current is CoordinatorLayout || current is LinearLayout) {
                return current as ViewGroup
            }
            val parent = current.parent
            if (parent is View) {
                current = parent
            } else {
                break
            }
        }
        // 如果没有找到，尝试使用Activity的decorView
        (context as? Activity)?.window?.decorView?.let {
            return it.findViewById(android.R.id.content) as? ViewGroup
        }
        return null
    }

    fun dismiss() {
        // 关闭Snackbar
        snackbar?.dismiss()
        // 移除遮罩（避免内存泄漏）
        overlayView?.let {
            (it.parent as? ViewGroup)?.removeView(it) // 更安全的移除方式（通过parent判断）
            overlayView = null
        }
        // 置空Snackbar，避免重复引用
        snackbar = null
    }
}
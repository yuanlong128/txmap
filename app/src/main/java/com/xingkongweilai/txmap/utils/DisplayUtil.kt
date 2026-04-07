package com.xingkongweilai.txmap.utils

import android.app.Activity
import android.content.Context
import android.content.res.Resources
import android.graphics.Color
import android.os.Build
import android.view.View
import android.view.WindowManager
import androidx.annotation.ColorInt
import androidx.core.graphics.ColorUtils
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import kotlin.math.roundToInt


class DisplayUtil {


    companion object {

        /**
         *  显示状态栏
         *  @param isVisible 是否显示
         */
        fun setStatusBarVisible(activity: Activity, isVisible: Boolean) {
            val window = activity.window
            WindowCompat.setDecorFitsSystemWindows(window, isVisible)
            WindowInsetsControllerCompat(window, window.decorView).let { controller ->
                if (isVisible) {
                    controller.show(WindowInsetsCompat.Type.statusBars())
                } else {
                    controller.hide(WindowInsetsCompat.Type.statusBars())
                }
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        }

        //设置状态栏
        fun setStatusBarVisible(activity: FragmentActivity, isVisible: Boolean) {
            val window = activity.window
            WindowCompat.setDecorFitsSystemWindows(window, isVisible)
            WindowInsetsControllerCompat(window, window.decorView).let { controller ->
                if (isVisible) {
                    controller.show(WindowInsetsCompat.Type.statusBars())
                } else {
                    controller.hide(WindowInsetsCompat.Type.statusBars())
                }
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        }

        //设置导航栏
        fun setNavigationBarVisible(activity: Activity, isVisible: Boolean) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val window = activity.window
                WindowCompat.setDecorFitsSystemWindows(window, isVisible)
                WindowInsetsControllerCompat(window, window.decorView).let { controller ->
                    if (isVisible) {
                        controller.show(WindowInsetsCompat.Type.navigationBars())
                    } else {
                        controller.hide(WindowInsetsCompat.Type.navigationBars())
                    }
                }
            }
        }

        /**
         *  设置状态栏字体颜色
         *  此api只能控制字体颜色为 黑/白
         *  @param color 这里的颜色是指背景颜色
         */
        fun setStatusBarTextColor(activity: Activity, @ColorInt color: Int) {
            // 计算颜色亮度
            val luminanceValue = ColorUtils.calculateLuminance(color)
            WindowInsetsControllerCompat(
                activity.window,
                activity.window.decorView
            ).let { controller ->
                if (color == Color.TRANSPARENT) {
                    // 如果是透明颜色就默认设置成黑色
                    controller.isAppearanceLightStatusBars = true
                } else {
                    // 通过亮度来决定字体颜色是黑还是白
                    controller.isAppearanceLightStatusBars = luminanceValue >= 0.5
                }
            }
        }

        // 设置状态栏颜色
        fun setStatusBarColor(activity: Activity, color: Int) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                activity.window.statusBarColor = color
            }
        }

        /**
         * 设置全屏
         */
        fun setFullscreen(activity: Activity,isShowStatusBar: Boolean, isShowNavigationBar: Boolean) {
            val window = activity.window

            var uiOptions = (View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
            if (!isShowStatusBar) {
                uiOptions = uiOptions or View.SYSTEM_UI_FLAG_FULLSCREEN
            }
            if (!isShowNavigationBar) {
                uiOptions = uiOptions or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            }
            window.getDecorView().setSystemUiVisibility(uiOptions)

            //隐藏标题栏
            // getSupportActionBar().hide();
            setNavigationStatusColor(activity,Color.TRANSPARENT)
        }

        /**
         * 设置导航栏颜色
         */
        fun setNavigationStatusColor(activity: Activity, color: Int) {
            val window = activity.window

            //VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP
            if (Build.VERSION.SDK_INT >= 21) {
                window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
                window.setNavigationBarColor(color)
                window.setStatusBarColor(color)
            }
        }

        private fun setAndroidNativeLightStatusBar(activity: Activity, dark: Boolean) {
            val decor = activity.window.decorView
            if (dark) {
                decor.systemUiVisibility =
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            } else {
                decor.systemUiVisibility =
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            }
        }

        /**
         * 将 dp 转换为 px
         * @param context 上下文，用于获取屏幕密度
         * @param dpValue dp 值
         * @return 对应的 px 值
         */
        fun dpToPx(context: Context, dpValue: Float): Int {
            val density = context.resources.displayMetrics.density
            return (dpValue * density).roundToInt()
        }

        /**
         * 将 px 转换为 dp
         * @param context 上下文，用于获取屏幕密度
         * @param pxValue px 值
         * @return 对应的 dp 值
         */
        fun pxToDp(context: Context, pxValue: Float): Int {
            val density = context.resources.displayMetrics.density
            return (pxValue / density).roundToInt()
        }

        /**
         * 使用系统资源直接转换 dp 到 px（无需上下文）
         * @param dpValue dp 值
         * @return 对应的 px 值
         */
        fun dpToPxSystem(dpValue: Float): Int {
            val density = Resources.getSystem().displayMetrics.density
            return (dpValue * density).roundToInt()
        }

        /**
         * 使用系统资源直接转换 px 到 dp（无需上下文）
         * @param pxValue px 值
         * @return 对应的 dp 值
         */
        fun pxToDpSystem(pxValue: Float): Int {
            val density = Resources.getSystem().displayMetrics.density
            return (pxValue / density).roundToInt()
        }

    }
}
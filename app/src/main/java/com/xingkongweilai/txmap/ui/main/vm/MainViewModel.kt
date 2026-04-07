package com.xingkongweilai.txmap.ui.main.vm

import HomeFragment
import androidx.fragment.app.Fragment
import com.xingkongweilai.txmap.R
import com.xingkongweilai.txmap.ui.main.fragment.FoodFragment
import com.xingkongweilai.txmap.ui.main.fragment.MineFragment
import com.xingkongweilai.txmap.ui.main.fragment.NearlyListTwoFragment


class MainViewModel {
    // tab图片未选中
    val unSelectTabImage = mutableListOf<Int>(
        R.mipmap.ic_tab_unselect_1,
        R.mipmap.ic_tab_unselect_2,
        R.mipmap.ic_tab_unselect_3,
        R.mipmap.ic_tab_unselect_4
    )

    // tab图片选中
    val selectTabImage = mutableListOf<Int>(
        R.mipmap.ic_tab_select_1,
        R.mipmap.ic_tab_select_2,
        R.mipmap.ic_tab_select_3,
        R.mipmap.ic_tab_select_4
    )
    val tabTextList = mutableListOf<String>("导航", "美食", "景点", "我的")
    var tabTextColor = mutableListOf<Int>(R.color.color_4e97e7)
    var fragments: List<Fragment> = listOf(
        HomeFragment(),
        FoodFragment(),
        NearlyListTwoFragment(),
        MineFragment()
    )
}
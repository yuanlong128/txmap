package com.xingkongweilai.txmap.ui.main.adapter

import HomeFragment
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.xingkongweilai.txmap.ui.main.fragment.FoodFragment
import com.xingkongweilai.txmap.ui.main.fragment.MineFragment
import com.xingkongweilai.txmap.ui.main.fragment.NearlyListFragment


class MainFragmentStateAdapter(fragmentActivity: FragmentActivity): FragmentStateAdapter(fragmentActivity) {

    override fun getItemCount(): Int {
        return 4
    }

    override fun createFragment(position: Int): Fragment {
        return when (position) {
            0 -> HomeFragment()
            1 -> FoodFragment()
            2 -> NearlyListFragment() // 第三个 Fragment - 景点
            3 -> MineFragment()
            else -> HomeFragment() // 默认返回
        }
    }

}
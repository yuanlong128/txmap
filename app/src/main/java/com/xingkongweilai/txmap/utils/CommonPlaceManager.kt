package com.xingkongweilai.txmap.utils

import android.content.Context
import com.amap.api.maps.model.LatLng

object CommonPlaceManager {
    private const val KEY_HOME = "common_home"
    private const val KEY_COMPANY = "common_company"
    private const val KEY_COMMON = "common_common"

    private const val KEY_HOME_LAT = "common_home_lat"
    private const val KEY_HOME_LNG = "common_home_lng"
    private const val KEY_COMPANY_LAT = "company_lat"
    private const val KEY_COMPANY_LNG = "company_lng"
    private const val KEY_COMMON_LAT = "common_lat"
    private const val KEY_COMMON_LNG = "common_lng"

    // ====================== 保存【名称 + 坐标】 ======================
    fun saveHome(context: Context, name: String, lat: Double, lng: Double) {
        PreferenceHelper.put(context, KEY_HOME, name)
        PreferenceHelper.put(context, KEY_HOME_LAT, lat.toString())
        PreferenceHelper.put(context, KEY_HOME_LNG, lng.toString())
    }

    fun saveCompany(context: Context, name: String, lat: Double, lng: Double) {
        PreferenceHelper.put(context, KEY_COMPANY, name)
        PreferenceHelper.put(context, KEY_COMPANY_LAT, lat.toString())
        PreferenceHelper.put(context, KEY_COMPANY_LNG, lng.toString())
    }

    fun saveCommon(context: Context, name: String, lat: Double, lng: Double) {
        PreferenceHelper.put(context, KEY_COMMON, name)
        PreferenceHelper.put(context, KEY_COMMON_LAT, lat.toString())
        PreferenceHelper.put(context, KEY_COMMON_LNG, lng.toString())
    }

    // ====================== 获取名称 ======================
    fun getHome(context: Context): String? = PreferenceHelper.get(context, KEY_HOME, null)
    fun getCompany(context: Context): String? = PreferenceHelper.get(context, KEY_COMPANY, null)
    fun getCommon(context: Context): String? = PreferenceHelper.get(context, KEY_COMMON, null)

    // ====================== 获取坐标 LatLng ======================
    fun getHomeLatLng(context: Context): LatLng? {
        val lat = PreferenceHelper.get(context, KEY_HOME_LAT, "0.0")?.toDoubleOrNull() ?: 0.0
        val lng = PreferenceHelper.get(context, KEY_HOME_LNG, "0.0")?.toDoubleOrNull() ?: 0.0
        return if (lat != 0.0 && lng != 0.0) LatLng(lat, lng) else null
    }

    fun getCompanyLatLng(context: Context): LatLng? {
        val lat = PreferenceHelper.get(context, KEY_COMPANY_LAT, "0.0")?.toDoubleOrNull() ?: 0.0
        val lng = PreferenceHelper.get(context, KEY_COMPANY_LNG, "0.0")?.toDoubleOrNull() ?: 0.0
        return if (lat != 0.0 && lng != 0.0) LatLng(lat, lng) else null
    }

    fun getCommonLatLng(context: Context): LatLng? {
        val lat = PreferenceHelper.get(context, KEY_COMMON_LAT, "0.0")?.toDoubleOrNull() ?: 0.0
        val lng = PreferenceHelper.get(context, KEY_COMMON_LNG, "0.0")?.toDoubleOrNull() ?: 0.0
        return if (lat != 0.0 && lng != 0.0) LatLng(lat, lng) else null
    }

    // ====================== 获取已保存列表 ======================
    fun getAllSavedPlaces(context: Context): List<String> {
        val list = mutableListOf<String>()
        getHome(context)?.let { list.add("家：$it") }
        getCompany(context)?.let { list.add("公司：$it") }
        getCommon(context)?.let { list.add("常用：$it") }
        return list
    }

    // ====================== 清空所有（修复报错） ======================
    fun clearAll(context: Context) {
        PreferenceHelper.remove(context, KEY_HOME)
        PreferenceHelper.remove(context, KEY_COMPANY)
        PreferenceHelper.remove(context, KEY_COMMON)

        PreferenceHelper.remove(context, KEY_HOME_LAT)
        PreferenceHelper.remove(context, KEY_HOME_LNG)
        PreferenceHelper.remove(context, KEY_COMPANY_LAT)
        PreferenceHelper.remove(context, KEY_COMPANY_LNG)
        PreferenceHelper.remove(context, KEY_COMMON_LAT)
        PreferenceHelper.remove(context, KEY_COMMON_LNG)
    }

    // ====================== 单个删除 ======================
    fun clearHome(context: Context) {
        PreferenceHelper.remove(context, KEY_HOME)
        PreferenceHelper.remove(context, KEY_HOME_LAT)
        PreferenceHelper.remove(context, KEY_HOME_LNG)
    }

    fun clearCompany(context: Context) {
        PreferenceHelper.remove(context, KEY_COMPANY)
        PreferenceHelper.remove(context, KEY_COMPANY_LAT)
        PreferenceHelper.remove(context, KEY_COMPANY_LNG)
    }

    fun clearCommon(context: Context) {
        PreferenceHelper.remove(context, KEY_COMMON)
        PreferenceHelper.remove(context, KEY_COMMON_LAT)
        PreferenceHelper.remove(context, KEY_COMMON_LNG)
    }
}
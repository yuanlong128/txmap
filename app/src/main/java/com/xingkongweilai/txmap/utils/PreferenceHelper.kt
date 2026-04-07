package com.xingkongweilai.txmap.utils

import android.content.Context
import android.content.SharedPreferences

object PreferenceHelper {

    private const val PREF_NAME = "common_places_pref"

    private fun getPref(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    fun put(context: Context, key: String, value: String?) {
        getPref(context).edit().putString(key, value).apply()
    }

    fun get(context: Context, key: String, defaultValue: String?): String? {
        return getPref(context).getString(key, defaultValue)
    }

    fun remove(context: Context, key: String) {
        getPref(context).edit().remove(key).apply()
    }

    fun clear(context: Context) {
        getPref(context).edit().clear().apply()
    }
}
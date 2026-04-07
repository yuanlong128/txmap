package com.xingkongweilai.txmap.utils

import android.content.Context
import android.os.Parcelable
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.tencent.mmkv.MMKV

/**
 * MMKV 工具类，封装常用方法
 */
object MmkvUtils {
    private val mmkv: MMKV by lazy { MMKV.defaultMMKV() } // 默认实例
    private val gson: Gson by lazy { Gson() } // Gson 实例

    fun init(context: Context) {
        MMKV.initialize(context)
    }

    // 存储基本数据类型
    fun putString(key: String, value: String) {
        mmkv.encode(key, value)
    }

    fun getString(key: String, defaultValue: String = ""): String {
        return mmkv.decodeString(key, defaultValue) ?: defaultValue
    }

    fun putInt(key: String, value: Int) {
        mmkv.encode(key, value)
    }

    fun getInt(key: String, defaultValue: Int = 0): Int {
        return mmkv.decodeInt(key, defaultValue)
    }

    fun putBoolean(key: String, value: Boolean) {
        mmkv.encode(key, value)
    }

    fun getBoolean(key: String, defaultValue: Boolean = false): Boolean {
        return mmkv.decodeBool(key, defaultValue)
    }

    fun putLong(key: String, value: Long) {
        mmkv.encode(key, value)
    }

    fun getLong(key: String, defaultValue: Long = 0L): Long {
        return mmkv.decodeLong(key, defaultValue)
    }

    fun putFloat(key: String, value: Float) {
        mmkv.encode(key, value)
    }

    fun getFloat(key: String, defaultValue: Float = 0f): Float {
        return mmkv.decodeFloat(key, defaultValue)
    }

    // 存储和获取对象（使用 kotlinx.serialization）
    fun <T> putObject(key: String, obj: T?) {
        if (obj == null) {
            mmkv.remove(key)
            return
        }
        val json = gson.toJson(obj)
        mmkv.encode(key, json)
    }

    fun <T> getObject(key: String, clazz: Class<T>): T? {
        val json = mmkv.decodeString(key) ?: return null
        return gson.fromJson(json, clazz)
    }

    /**
     * 存储列表对象
     * @param key 键
     * @param list 要存储的列表
     */
    fun <T> putList(key: String, list: List<T>?) {
        if (list == null) {
            mmkv.remove(key)
            return
        }
        val json = gson.toJson(list)
        mmkv.encode(key, json)
    }

    fun decodeLong (key: String, defaultValue: Long = 0L): Long {
        return mmkv.decodeLong(key, defaultValue)
    }

    fun encode(key: String, value: Any?) {
        when (value) {
            null -> remove(key) // 存储 null 时删除该键
            is String -> mmkv.encode(key, value)
            is Int -> mmkv.encode(key, value)
            is Long -> mmkv.encode(key, value)
            is Boolean -> mmkv.encode(key, value)
            is Float -> mmkv.encode(key, value)
            is Double -> mmkv.encode(key, value)
            is ByteArray -> mmkv.encode(key, value)
            is Parcelable -> mmkv.encode(key, value)
            is Set<*> -> {
                if (value.all { it is String }) {
                    @Suppress("UNCHECKED_CAST")
                    mmkv.encode(key, value as Set<String>)
                } else {
                    throw IllegalArgumentException("Set must contain only String elements")
                }
            }
            is List<*> -> {
                // 将 List 转换为 JSON 字符串存储
                val json = gson.toJson(value)
                mmkv.encode(key, json)
            }
            is Map<*, *> -> {
                // 将 Map 转换为 JSON 字符串存储
                val json = gson.toJson(value)
                mmkv.encode(key, json)
            }
            is Enum<*> -> mmkv.encode(key, value.name)
            else -> {
                try {
                    // 对于其他类型，尝试使用 JSON 序列化
                    val json = gson.toJson(value)
                    mmkv.encode(key, json)
                } catch (e: Exception) {
                    throw IllegalArgumentException("Unsupported type: ${value::class.java.name}")
                }
            }
        }
    }

    /**
     * 获取列表对象
     * @param key 键
     * @param clazz 列表元素的类
     * @return 列表实例或空列表
     */
    fun <T> getList(key: String, clazz: Class<T>): List<T> {
        val json = mmkv.decodeString(key) ?: return emptyList()
        val listType = TypeToken.getParameterized(List::class.java, clazz).type
        return gson.fromJson(json, listType)
    }

    // 删除指定 key
    fun remove(key: String) {
        mmkv.removeValueForKey(key)
    }

    // 清空所有数据
    fun clearAll() {
        mmkv.clearAll()
    }

    // 检查是否包含某个 key
    fun containsKey(key: String): Boolean {
        return mmkv.containsKey(key)
    }

    // 获取所有键
    fun getAllKeys(): Array<String> {
        return mmkv.allKeys() ?: emptyArray()
    }
}
package com.xingkongweilai.txmap.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SearchHistoryUtils {

    private static final String PREF_NAME = "search_history";
    private static final String KEY_HISTORY = "history_list";
    private static final int MAX_HISTORY_COUNT = 10;

    public static void saveSearchHistory(Context context, String keyword) {
        if (TextUtils.isEmpty(keyword)) return;

        SharedPreferences sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String history = sp.getString(KEY_HISTORY, "");
        List<String> list = new ArrayList<>(Arrays.asList(history.split(",")));

        // 移除重复并添加到最前面
        list.remove(keyword);
        list.add(0, keyword);

        // 限制数量
        if (list.size() > MAX_HISTORY_COUNT) {
            list = list.subList(0, MAX_HISTORY_COUNT);
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (!TextUtils.isEmpty(list.get(i))) {
                sb.append(list.get(i)).append(",");
            }
        }
        sp.edit().putString(KEY_HISTORY, sb.toString()).apply();
    }

    public static List<String> getSearchHistory(Context context) {
        SharedPreferences sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String history = sp.getString(KEY_HISTORY, "");
        if (TextUtils.isEmpty(history)) return new ArrayList<>();
        
        List<String> list = new ArrayList<>(Arrays.asList(history.split(",")));
        List<String> result = new ArrayList<>();
        for (String s : list) {
            if (!TextUtils.isEmpty(s)) result.add(s);
        }
        return result;
    }

    public static void deleteHistoryItem(Context context, int position) {
        List<String> list = getSearchHistory(context);
        if (position < list.size()) {
            list.remove(position);
            saveList(context, list);
        }
    }

    public static void clearHistory(Context context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().clear().apply();
    }

    private static void saveList(Context context, List<String> list) {
        StringBuilder sb = new StringBuilder();
        for (String s : list) {
            sb.append(s).append(",");
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit().putString(KEY_HISTORY, sb.toString()).apply();
    }
}

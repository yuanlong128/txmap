package com.xingkongweilai.txmap.utils;

import android.content.Context;

import com.amap.api.services.core.AMapException;
import com.amap.api.services.core.LatLonPoint;
import com.amap.api.services.core.PoiItem;
import com.amap.api.services.poisearch.PoiResult;
import com.amap.api.services.poisearch.PoiSearch;

import java.util.List;

public class AMapSearchUtils {

    private static final int DEFAULT_PAGE_SIZE = 20;

    public interface OnPoiSearchListener {
        void onPoiSearched(List<PoiItem> poiItems, int currentPage);
        void onPoiSearchFailed(int errorCode);
    }

    public static void searchPoi(Context context, String keyword, String city, int pageNum, final OnPoiSearchListener listener) {
        PoiSearch.Query query = buildQuery(keyword, city, pageNum, null);
        executeSearch(context, query, null, listener);
    }

    public static void searchNearbyPoi(Context context,
                                       String keyword,
                                       LatLonPoint centerPoint,
                                       String city,
                                       int pageNum,
                                       int radius,
                                       final OnPoiSearchListener listener) {
        if (centerPoint == null) {
            if (listener != null) {
                listener.onPoiSearchFailed(-1);
            }
            return;
        }
        PoiSearch.Query query = buildQuery(keyword, city, pageNum, centerPoint);
        PoiSearch.SearchBound searchBound = new PoiSearch.SearchBound(centerPoint, Math.max(radius, 1), true);
        executeSearch(context, query, searchBound, listener);
    }

    private static PoiSearch.Query buildQuery(String keyword, String city, int pageNum, LatLonPoint centerPoint) {
        PoiSearch.Query query = new PoiSearch.Query(keyword, "", city);
        query.setPageSize(DEFAULT_PAGE_SIZE);
        query.setPageNum(pageNum);
        if (centerPoint != null) {
            query.setLocation(centerPoint);
            query.setDistanceSort(true);
        }
        return query;
    }

    private static void executeSearch(Context context,
                                      PoiSearch.Query query,
                                      PoiSearch.SearchBound searchBound,
                                      final OnPoiSearchListener listener) {
        if (context == null || query == null || listener == null) {
            return;
        }
        final int currentPage = query.getPageNum();
        try {
            PoiSearch poiSearch = new PoiSearch(context, query);
            if (searchBound != null) {
                poiSearch.setBound(searchBound);
            }
            poiSearch.setOnPoiSearchListener(new PoiSearch.OnPoiSearchListener() {
                @Override
                public void onPoiSearched(PoiResult poiResult, int code) {
                    if (code == 1000) {
                        if (poiResult != null && poiResult.getPois() != null) {
                            listener.onPoiSearched(poiResult.getPois(), currentPage);
                        } else {
                            listener.onPoiSearchFailed(-1);
                        }
                    } else {
                        listener.onPoiSearchFailed(code);
                    }
                }

                @Override
                public void onPoiItemSearched(PoiItem poiItem, int code) {
                }
            });
            poiSearch.searchPOIAsyn();
        } catch (AMapException e) {
            e.printStackTrace();
            listener.onPoiSearchFailed(e.getErrorCode());
        }
    }
}

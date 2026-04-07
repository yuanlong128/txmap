package com.xingkongweilai.txmap.view;

import androidx.annotation.Nullable;

import com.amap.api.maps.model.LatLng;
import com.amap.api.maps.model.Poi;
import com.amap.api.services.core.LatLonPoint;
import com.amap.api.services.core.PoiItem;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.Serializable;

public class MapPlace implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String poiId;
    private final String title;
    private final String address;
    private final String city;
    private final double latitude;
    private final double longitude;
    private final int distance;

    public MapPlace(String poiId, String title, String address, String city, double latitude, double longitude, int distance) {
        this.poiId = poiId == null ? "" : poiId;
        this.title = title == null ? "" : title;
        this.address = address == null ? "" : address;
        this.city = city == null ? "" : city;
        this.latitude = latitude;
        this.longitude = longitude;
        this.distance = Math.max(distance, 0);
    }

    // ===================== 【新增：适配 Activity 的简化构造方法】 =====================
    // 给你的 RoutePlanActivity 交换起点终点时使用
    public MapPlace(LatLng latLng, String title) {
        this("", title, "", "", latLng.latitude, latLng.longitude, 0);
    }

    @Nullable
    public static MapPlace fromPoiItem(PoiItem poiItem) {
        if (poiItem == null || poiItem.getLatLonPoint() == null) {
            return null;
        }
        LatLonPoint point = poiItem.getLatLonPoint();
        return new MapPlace(
                poiItem.getPoiId(),
                poiItem.getTitle(),
                buildAddress(poiItem),
                poiItem.getCityName(),
                point.getLatitude(),
                point.getLongitude(),
                poiItem.getDistance()
        );
    }

    public static MapPlace fromJson(JSONObject jsonObject) throws JSONException {
        return new MapPlace(
                jsonObject.optString("poiId"),
                jsonObject.optString("title"),
                jsonObject.optString("address"),
                jsonObject.optString("city"),
                jsonObject.optDouble("latitude"),
                jsonObject.optDouble("longitude"),
                jsonObject.optInt("distance")
        );
    }

    private static String buildAddress(PoiItem poiItem) {
        String snippet = poiItem.getSnippet();
        if (snippet != null && !snippet.trim().isEmpty()) {
            return snippet.trim();
        }
        StringBuilder builder = new StringBuilder();
        append(builder, poiItem.getProvinceName());
        append(builder, poiItem.getCityName());
        append(builder, poiItem.getAdName());
        return builder.toString().trim();
    }

    private static void append(StringBuilder builder, String value) {
        if (value == null || value.trim().isEmpty()) {
            return;
        }
        String text = value.trim();
        if (builder.length() == 0) {
            builder.append(text);
            return;
        }
        if (builder.indexOf(text) < 0) {
            builder.append(text);
        }
    }

    public JSONObject toJson() throws JSONException {
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("poiId", poiId);
        jsonObject.put("title", title);
        jsonObject.put("address", address);
        jsonObject.put("city", city);
        jsonObject.put("latitude", latitude);
        jsonObject.put("longitude", longitude);
        jsonObject.put("distance", distance);
        return jsonObject;
    }

    public boolean samePlace(MapPlace other) {
        if (other == null) {
            return false;
        }
        if (!poiId.isEmpty() && !other.poiId.isEmpty()) {
            return poiId.equals(other.poiId);
        }
        return title.equals(other.title)
                && Math.abs(latitude - other.latitude) < 0.000001d
                && Math.abs(longitude - other.longitude) < 0.000001d;
    }

    // ===================== 【Getter 方法】 =====================
    public String getPoiId() { return poiId; }
    public String getTitle() { return title; }
    public String getAddress() { return address; }
    public String getCity() { return city; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public int getDistance() { return distance; }

    // ===================== 【地图工具方法】 =====================
    public LatLng toLatLng() {
        return new LatLng(latitude, longitude);
    }

    public LatLonPoint toLatLonPoint() {
        return new LatLonPoint(latitude, longitude);
    }

    public Poi toPoi() {
        return new Poi(title, toLatLng(), poiId);
    }
}
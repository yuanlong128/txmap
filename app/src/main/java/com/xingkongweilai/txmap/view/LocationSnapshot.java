package com.xingkongweilai.txmap.view;

import com.amap.api.location.AMapLocation;
import com.amap.api.maps.model.LatLng;
import com.amap.api.services.core.LatLonPoint;

import java.io.Serializable;

public class LocationSnapshot implements Serializable {

    private static final long serialVersionUID = 1L;

    private final double latitude;
    private final double longitude;
    private final String city;
    private final String address;

    // 原有构造方法
    public LocationSnapshot(double latitude, double longitude, String city, String address) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.city = city == null ? "" : city;
        this.address = address == null ? "" : address;
    }

    // ✅【新增】适配你 Activity 的简化构造方法（解决报错：No value passed for parameter 'city'）
    public LocationSnapshot(double latitude, double longitude, String address) {
        this(latitude, longitude, "", address);
    }

    // 静态方法：从定位结果生成
    public static LocationSnapshot fromLocation(AMapLocation location) {
        if (location == null) {
            return null;
        }
        return new LocationSnapshot(
                location.getLatitude(),
                location.getLongitude(),
                location.getCity(),
                location.getAddress()
        );
    }

    // 坐标是否有效
    public boolean isValid() {
        return latitude != 0d || longitude != 0d;
    }

    // Getter
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public String getCity() { return city; }
    public String getAddress() { return address; }

    // 转地图坐标 LatLng
    public LatLng toLatLng() {
        return new LatLng(latitude, longitude);
    }

    // 转路线规划坐标 LatLonPoint
    public LatLonPoint toLatLonPoint() {
        return new LatLonPoint(latitude, longitude);
    }
}
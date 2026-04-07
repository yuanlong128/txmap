package com.xingkongweilai.txmap.utils;

import android.location.Location;

import java.util.Locale;

import com.xingkongweilai.txmap.view.LocationSnapshot;
import com.xingkongweilai.txmap.view.MapPlace;


public final class FormatUtils {

    private FormatUtils() {
    }

    public static String formatDistance(float distanceInMeters) {
        if (distanceInMeters <= 0f) {
            return "";
        }
        if (distanceInMeters >= 1000f) {
            return String.format(Locale.getDefault(), "%.1f公里", distanceInMeters / 1000f);
        }
        return String.format(Locale.getDefault(), "%d米", Math.round(distanceInMeters));
    }

    public static String formatDuration(long durationInSeconds) {
        if (durationInSeconds <= 0L) {
            return "";
        }
        long totalMinutes = Math.max(1L, Math.round(durationInSeconds / 60f));
        long hours = totalMinutes / 60L;
        long minutes = totalMinutes % 60L;
        if (hours > 0L) {
            if (minutes == 0L) {
                return String.format(Locale.getDefault(), "%d小时", hours);
            }
            return String.format(Locale.getDefault(), "%d小时%d分钟", hours, minutes);
        }
        return String.format(Locale.getDefault(), "%d分钟", totalMinutes);
    }

    public static String formatLineDistance(LocationSnapshot currentLocation, MapPlace place) {
        if (currentLocation == null || !currentLocation.isValid() || place == null) {
            return "";
        }
        float[] results = new float[1];
        Location.distanceBetween(
                currentLocation.getLatitude(),
                currentLocation.getLongitude(),
                place.getLatitude(),
                place.getLongitude(),
                results
        );
        return formatDistance(results[0]);
    }
}

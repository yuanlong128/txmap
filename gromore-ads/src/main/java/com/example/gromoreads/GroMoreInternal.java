package com.example.gromoreads;

import android.content.Context;

final class GroMoreInternal {

    private GroMoreInternal() {
    }

    static boolean isConfigured(String value) {
        return value != null
                && !value.trim().isEmpty()
                && !value.startsWith("YOUR_");
    }

    static String sanitizeMessage(String message, String fallback) {
        if (message == null || message.trim().isEmpty()) {
            return fallback;
        }
        return message;
    }

    static int dpToPx(Context context, int dp) {
        return Math.round(dp * context.getResources().getDisplayMetrics().density);
    }

    static int pxToDp(Context context, int px) {
        return Math.round(px / context.getResources().getDisplayMetrics().density);
    }

    static int screenWidthPx(Context context) {
        return context.getResources().getDisplayMetrics().widthPixels;
    }

    static int screenHeightPx(Context context) {
        return context.getResources().getDisplayMetrics().heightPixels;
    }

    static void ensureSdkReady() {
        if (!GroMoreSdk.isReady()) {
            throw new IllegalStateException("GroMore SDK is not ready yet.");
        }
    }

    static String resolveSlotId(String overrideSlotId, String configuredSlotId, String slotName) {
        if (isConfigured(overrideSlotId)) {
            return overrideSlotId;
        }
        if (isConfigured(configuredSlotId)) {
            return configuredSlotId;
        }
        throw new IllegalStateException(slotName + " slot id is not configured.");
    }
}

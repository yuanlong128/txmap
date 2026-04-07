package com.example.gromoreads;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import com.bytedance.sdk.openadsdk.AdSlot;
import com.bytedance.sdk.openadsdk.CSJAdError;
import com.bytedance.sdk.openadsdk.CSJSplashAd;
import com.bytedance.sdk.openadsdk.TTAdConfig;
import com.bytedance.sdk.openadsdk.TTAdConstant;
import com.bytedance.sdk.openadsdk.TTAdDislike;
import com.bytedance.sdk.openadsdk.TTAdNative;
import com.bytedance.sdk.openadsdk.TTAdSdk;
import com.bytedance.sdk.openadsdk.TTDrawFeedAd;
import com.bytedance.sdk.openadsdk.TTFeedAd;
import com.bytedance.sdk.openadsdk.TTFullScreenVideoAd;
import com.bytedance.sdk.openadsdk.TTNativeExpressAd;
import com.bytedance.sdk.openadsdk.TTRewardVideoAd;
import com.bytedance.sdk.openadsdk.mediation.ad.MediationAdSlot;
import com.bytedance.sdk.openadsdk.mediation.ad.MediationExpressRenderListener;

import java.util.ArrayList;
import java.util.List;

public final class GroMoreSdk {

    private static final int ADS_DISABLED_CODE = -2;
    private static final String ADS_DISABLED_MESSAGE = "Ads are disabled by config.";
    private static Context applicationContext;
    private static GroMoreSdkConfig config;
    private static boolean initialized;
    private static boolean startInProgress;
    private static final List<GroMoreInitListener> pendingStartListeners = new ArrayList<>();

    private GroMoreSdk() {
    }

    public interface AdHandle {
        void destroy();

        boolean isDestroyed();
    }

    public interface SplashHandle extends AdHandle {
        boolean show(ViewGroup container);
    }

    private interface ReadyAction {
        void onReady();

        void onError(int code, String message);
    }

    private interface DestroyAction {
        void destroy();
    }

    private static class ManagedAdHandle implements AdHandle {

        private final DestroyAction destroyAction;
        private boolean destroyed;

        ManagedAdHandle(DestroyAction destroyAction) {
            this.destroyAction = destroyAction;
        }

        @Override
        public void destroy() {
            if (destroyed) {
                return;
            }
            destroyed = true;
            if (destroyAction != null) {
                destroyAction.destroy();
            }
        }

        @Override
        public boolean isDestroyed() {
            return destroyed;
        }
    }

    private static final class ManagedSplashHandle implements SplashHandle {

        private final SplashAd splashAd = new SplashAd();
        private final String slotId;
        private GroMoreSplashListener splashListener = new GroMoreSplashListener();
        private boolean destroyed;

        ManagedSplashHandle(String slotId) {
            this.slotId = slotId;
        }

        void setListener(GroMoreSplashListener listener) {
            splashListener = listener != null ? listener : new GroMoreSplashListener();
        }

        void preload(Activity activity) {
            if (destroyed) {
                return;
            }
            splashAd.load(activity, slotId, splashListener);
        }

        void loadAndShow(Activity activity, ViewGroup container) {
            if (destroyed) {
                return;
            }
            splashAd.loadAndShow(activity, container, slotId, splashListener);
        }

        void dispatchGateError(int code, String message) {
            if (destroyed) {
                return;
            }
            splashListener.onError(code, message);
            dispatchSplashStatus(splashListener, newEvent(GroMoreAdType.SPLASH, GroMoreAdStatus.ERROR, slotId)
                    .setCode(code)
                    .setMessage(message)
                    .build());
        }

        @Override
        public boolean show(ViewGroup container) {
            if (destroyed) {
                return false;
            }
            return splashAd.show(container);
        }

        @Override
        public void destroy() {
            if (destroyed) {
                return;
            }
            destroyed = true;
            splashAd.destroy();
        }

        @Override
        public boolean isDestroyed() {
            return destroyed;
        }
    }
    public static void preInitialize(Context context, GroMoreSdkConfig sdkConfig) {
        synchronized (GroMoreSdk.class) {
            validateConfig(context, sdkConfig);
            if (initialized) {
                return;
            }
            applicationContext = context.getApplicationContext();
            config = sdkConfig;
            if (sdkConfig.isAdsEnabled()) {
                TTAdSdk.init(applicationContext, buildAdConfig(sdkConfig));
            }
            initialized = true;
        }
    }

    public static void initialize(Context context, GroMoreSdkConfig sdkConfig) {
        initialize(context, sdkConfig, null);
    }

    public static void initialize(
            Context context,
            GroMoreSdkConfig sdkConfig,
            GroMoreInitListener initListener
    ) {
        preInitialize(context, sdkConfig);
        start(initListener);
    }

    public static void start() {
        start(null);
    }

    public static void start(GroMoreInitListener initListener) {
        boolean shouldStart = false;
        synchronized (GroMoreSdk.class) {
            ensureInitialized();
            if (!config.isAdsEnabled()) {
                if (initListener != null) {
                    initListener.onSuccess();
                }
                return;
            }
            if (TTAdSdk.isSdkReady()) {
                if (initListener != null) {
                    initListener.onSuccess();
                }
                return;
            }
            if (initListener != null) {
                pendingStartListeners.add(initListener);
            }
            if (!startInProgress) {
                startInProgress = true;
                shouldStart = true;
            }
        }

        if (!shouldStart) {
            return;
        }

        TTAdSdk.start(new TTAdSdk.Callback() {
            @Override
            public void success() {
                notifyStartSuccess();
            }

            @Override
            public void fail(int code, String message) {
                notifyStartFailure(
                        code,
                        GroMoreInternal.sanitizeMessage(message, "GroMore SDK start failed.")
                );
            }
        });
    }

    private static void validateConfig(Context context, GroMoreSdkConfig sdkConfig) {
        if (context == null) {
            throw new IllegalArgumentException("context == null");
        }
        if (sdkConfig == null) {
            throw new IllegalArgumentException("sdkConfig == null");
        }
        if (!sdkConfig.isAdsEnabled()) {
            return;
        }
        if (!GroMoreInternal.isConfigured(sdkConfig.getAppId())) {
            throw new IllegalArgumentException("GroMore app id is not configured.");
        }
        if (sdkConfig.getAppName() == null || sdkConfig.getAppName().trim().isEmpty()) {
            throw new IllegalArgumentException("GroMore app name is empty.");
        }
    }

    private static void notifyStartSuccess() {
        List<GroMoreInitListener> listeners;
        synchronized (GroMoreSdk.class) {
            startInProgress = false;
            listeners = new ArrayList<>(pendingStartListeners);
            pendingStartListeners.clear();
        }
        for (GroMoreInitListener listener : listeners) {
            listener.onSuccess();
        }
    }

    private static void notifyStartFailure(int code, String message) {
        List<GroMoreInitListener> listeners;
        synchronized (GroMoreSdk.class) {
            startInProgress = false;
            listeners = new ArrayList<>(pendingStartListeners);
            pendingStartListeners.clear();
        }
        for (GroMoreInitListener listener : listeners) {
            listener.onFailure(code, message);
        }
    }

    private static TTAdConfig buildAdConfig(GroMoreSdkConfig sdkConfig) {
        return new TTAdConfig.Builder()
                .appId(sdkConfig.getAppId())
                .appName(sdkConfig.getAppName())
                .debug(sdkConfig.isDebug())
                .useMediation(sdkConfig.isUseMediation())
                .build();
    }

    public static boolean isInitialized() {
        return initialized;
    }

    public static boolean isStartInProgress() {
        synchronized (GroMoreSdk.class) {
            return startInProgress;
        }
    }

    public static boolean isReady() {
        if (!initialized || config == null) {
            return false;
        }
        return !config.isAdsEnabled() || TTAdSdk.isSdkReady();
    }

    public static boolean isAdsEnabled() {
        ensureInitialized();
        return config.isAdsEnabled();
    }

    public static GroMoreSdkConfig getConfig() {
        ensureInitialized();
        return config;
    }

    public static GroMoreSlotConfig getSlotConfig() {
        return getConfig().getSlotConfig();
    }

    static TTAdNative createAdNative(Context context) {
        ensureInitialized();
        ensureAdsEnabled();
        return TTAdSdk.getAdManager().createAdNative(context);
    }

    private static void ensureInitialized() {
        if (!initialized || config == null || applicationContext == null) {
            throw new IllegalStateException("GroMore SDK is not initialized.");
        }
    }

    private static void ensureAdsEnabled() {
        ensureInitialized();
        if (!config.isAdsEnabled()) {
            throw new IllegalStateException(ADS_DISABLED_MESSAGE);
        }
    }

    private static GroMoreRevenueImpact defaultRevenueImpact(GroMoreAdStatus status) {
        switch (status) {
            case SHOWN:
            case CLICKED:
            case VIDEO_COMPLETED:
            case REWARD_VERIFY:
                return GroMoreRevenueImpact.POSITIVE_SIGNAL;
            case REWARD_ARRIVED:
                return GroMoreRevenueImpact.CONFIRMED_REWARD;
            case SKIPPED:
            case ERROR:
                return GroMoreRevenueImpact.NEGATIVE_SIGNAL;
            case LOAD_START:
            case LOAD_SUCCESS:
            case CACHE_SUCCESS:
            case RENDER_SUCCESS:
            case CLOSED:
            default:
                return GroMoreRevenueImpact.NEUTRAL;
        }
    }

    private static GroMoreAdEvent.Builder newEvent(GroMoreAdType adType, GroMoreAdStatus status, String slotId) {
        return new GroMoreAdEvent.Builder(adType, status)
                .setSlotId(slotId)
                .setRevenueImpact(defaultRevenueImpact(status));
    }

    private static void dispatchSplashStatus(GroMoreSplashListener listener, GroMoreAdEvent event) {
        reportEvent(event);
        if (listener != null) {
            listener.onStatusChanged(event);
        }
    }

    private static void dispatchRewardStatus(GroMoreRewardListener listener, GroMoreAdEvent event) {
        reportEvent(event);
        if (listener != null) {
            listener.onStatusChanged(event);
        }
    }

    private static void dispatchFullScreenStatus(GroMoreFullScreenListener listener, GroMoreAdEvent event) {
        reportEvent(event);
        if (listener != null) {
            listener.onStatusChanged(event);
        }
    }

    private static void dispatchBannerStatus(GroMoreBannerListener listener, GroMoreAdEvent event) {
        reportEvent(event);
        if (listener != null) {
            listener.onStatusChanged(event);
        }
    }

    private static void dispatchFeedStatus(GroMoreFeedListener listener, GroMoreAdEvent event) {
        reportEvent(event);
        if (listener != null) {
            listener.onStatusChanged(event);
        }
    }

    private static void dispatchDrawStatus(GroMoreDrawListener listener, GroMoreAdEvent event) {
        reportEvent(event);
        if (listener != null) {
            listener.onStatusChanged(event);
        }
    }

    private static void reportEvent(GroMoreAdEvent event) {
        if (event == null || config == null) {
            return;
        }
        GroMoreAdReporter adReporter = config.getAdReporter();
        if (adReporter == null) {
            return;
        }
        try {
            adReporter.onReport(event);
        } catch (Throwable ignored) {
        }
    }

    private static int resolveGateErrorCode(String message) {
        if (ADS_DISABLED_MESSAGE.equals(message)) {
            return ADS_DISABLED_CODE;
        }
        return -1;
    }

    private static void runWhenSdkReady(final ReadyAction action) {
        if (action == null) {
            return;
        }
        try {
            ensureInitialized();
            ensureAdsEnabled();
        } catch (IllegalStateException error) {
            action.onError(
                    resolveGateErrorCode(error.getMessage()),
                    GroMoreInternal.sanitizeMessage(error.getMessage(), "GroMore SDK is not initialized.")
            );
            return;
        }
        if (TTAdSdk.isSdkReady()) {
            action.onReady();
            return;
        }
        start(new GroMoreInitListener() {
            @Override
            public void onSuccess() {
                action.onReady();
            }

            @Override
            public void onFailure(int code, String message) {
                action.onError(code, GroMoreInternal.sanitizeMessage(message, "GroMore SDK start failed."));
            }
        });
    }

    public static SplashHandle preloadSplashAd(Activity activity) {
        return preloadSplashAd(activity, null, null);
    }

    public static SplashHandle preloadSplashAd(Activity activity, GroMoreSplashListener listener) {
        return preloadSplashAd(activity, null, listener);
    }

    public static SplashHandle preloadSplashAd(final Activity activity, final String slotId, GroMoreSplashListener listener) {
        if (activity == null) {
            throw new IllegalArgumentException("activity == null");
        }
        final ManagedSplashHandle handle = new ManagedSplashHandle(slotId);
        final GroMoreSplashListener targetListener = listener != null ? listener : new GroMoreSplashListener();
        handle.setListener(new GroMoreSplashListener() {
            @Override
            public void onLoaded() {
                if (handle.isDestroyed()) {
                    return;
                }
                targetListener.onLoaded();
            }

            @Override
            public void onRendered() {
                if (handle.isDestroyed()) {
                    return;
                }
                targetListener.onRendered();
            }

            @Override
            public void onShown() {
                if (handle.isDestroyed()) {
                    return;
                }
                targetListener.onShown();
            }

            @Override
            public void onClicked() {
                if (handle.isDestroyed()) {
                    return;
                }
                targetListener.onClicked();
            }

            @Override
            public void onClosed(int closeType) {
                if (handle.isDestroyed()) {
                    return;
                }
                targetListener.onClosed(closeType);
                handle.destroy();
            }

            @Override
            public void onError(int code, String message) {
                if (handle.isDestroyed()) {
                    return;
                }
                targetListener.onError(code, message);
                handle.destroy();
            }

            @Override
            public void onStatusChanged(GroMoreAdEvent event) {
                if (handle.isDestroyed()) {
                    return;
                }
                targetListener.onStatusChanged(event);
            }
        });
        runWhenSdkReady(new ReadyAction() {
            @Override
            public void onReady() {
                if (handle.isDestroyed()) {
                    return;
                }
                handle.preload(activity);
            }

            @Override
            public void onError(int code, String message) {
                if (handle.isDestroyed()) {
                    return;
                }
                handle.dispatchGateError(code, message);
                handle.destroy();
            }
        });
        return handle;
    }

    public static AdHandle showSplashAd(Activity activity, ViewGroup container) {
        return showSplashAd(activity, container, null, null);
    }

    public static AdHandle showSplashAd(Activity activity, ViewGroup container, GroMoreSplashListener listener) {
        return showSplashAd(activity, container, null, listener);
    }

    public static AdHandle showSplashAd(final Activity activity, final ViewGroup container, final String slotId, GroMoreSplashListener listener) {
        if (activity == null) {
            throw new IllegalArgumentException("activity == null");
        }
        if (container == null) {
            throw new IllegalArgumentException("container == null");
        }
        final ManagedSplashHandle handle = new ManagedSplashHandle(slotId);
        final GroMoreSplashListener targetListener = listener != null ? listener : new GroMoreSplashListener();
        handle.setListener(new GroMoreSplashListener() {
            @Override
            public void onLoaded() {
                if (handle.isDestroyed()) {
                    return;
                }
                targetListener.onLoaded();
            }

            @Override
            public void onRendered() {
                if (handle.isDestroyed()) {
                    return;
                }
                targetListener.onRendered();
            }

            @Override
            public void onShown() {
                if (handle.isDestroyed()) {
                    return;
                }
                targetListener.onShown();
            }

            @Override
            public void onClicked() {
                if (handle.isDestroyed()) {
                    return;
                }
                targetListener.onClicked();
            }

            @Override
            public void onClosed(int closeType) {
                if (handle.isDestroyed()) {
                    return;
                }
                targetListener.onClosed(closeType);
                handle.destroy();
            }

            @Override
            public void onError(int code, String message) {
                if (handle.isDestroyed()) {
                    return;
                }
                targetListener.onError(code, message);
                handle.destroy();
            }

            @Override
            public void onStatusChanged(GroMoreAdEvent event) {
                if (handle.isDestroyed()) {
                    return;
                }
                targetListener.onStatusChanged(event);
            }
        });
        runWhenSdkReady(new ReadyAction() {
            @Override
            public void onReady() {
                if (handle.isDestroyed()) {
                    return;
                }
                handle.loadAndShow(activity, container);
            }

            @Override
            public void onError(int code, String message) {
                if (handle.isDestroyed()) {
                    return;
                }
                handle.dispatchGateError(code, message);
                handle.destroy();
            }
        });
        return handle;
    }

    public static AdHandle showRewardedAd(Activity activity) {
        return showRewardedAd(activity, null, null);
    }

    public static AdHandle showRewardedAd(Activity activity, GroMoreRewardListener listener) {
        return showRewardedAd(activity, null, listener);
    }

    public static AdHandle showRewardedAd(final Activity activity, final String slotId, GroMoreRewardListener listener) {
        if (activity == null) {
            throw new IllegalArgumentException("activity == null");
        }
        final RewardedAd rewardedAd = new RewardedAd();
        final GroMoreRewardListener targetListener = listener != null ? listener : new GroMoreRewardListener();
        final ManagedAdHandle handle = new ManagedAdHandle(new DestroyAction() {
            @Override
            public void destroy() {
                rewardedAd.destroy();
            }
        });
        runWhenSdkReady(new ReadyAction() {
            @Override
            public void onReady() {
                if (handle.isDestroyed()) {
                    return;
                }
                rewardedAd.load(activity, slotId, new GroMoreRewardListener() {
                    @Override
                    public void onLoaded() {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onLoaded();
                    }

                    @Override
                    public void onCached() {
                        if (handle.isDestroyed()) {
                            handle.destroy();
                            return;
                        }
                        targetListener.onCached();
                        if (!rewardedAd.show(activity)) {
                            handle.destroy();
                        }
                    }

                    @Override
                    public void onShown() {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onShown();
                    }

                    @Override
                    public void onClicked() {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onClicked();
                    }

                    @Override
                    public void onClosed() {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onClosed();
                        handle.destroy();
                    }

                    @Override
                    public void onVideoComplete() {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onVideoComplete();
                    }

                    @Override
                    public void onVideoError() {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onVideoError();
                        handle.destroy();
                    }

                    @Override
                    public void onRewardVerify(boolean rewardVerify, int amount, String rewardName, int errorCode, String errorMessage) {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onRewardVerify(rewardVerify, amount, rewardName, errorCode, errorMessage);
                    }

                    @Override
                    public void onRewardArrived(boolean rewardValid, int rewardType, Bundle extraInfo) {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onRewardArrived(rewardValid, rewardType, extraInfo);
                    }

                    @Override
                    public void onSkippedVideo() {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onSkippedVideo();
                        handle.destroy();
                    }

                    @Override
                    public void onError(int code, String message) {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onError(code, message);
                        handle.destroy();
                    }

                    @Override
                    public void onStatusChanged(GroMoreAdEvent event) {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onStatusChanged(event);
                    }
                });
            }

            @Override
            public void onError(int code, String message) {
                if (handle.isDestroyed()) {
                    return;
                }
                targetListener.onError(code, message);
                dispatchRewardStatus(targetListener, newEvent(GroMoreAdType.REWARDED, GroMoreAdStatus.ERROR, slotId)
                        .setCode(code)
                        .setMessage(message)
                        .build());
                handle.destroy();
            }
        });
        return handle;
    }

    public static AdHandle showFullScreenAd(Activity activity) {
        return showFullScreenAd(activity, null, null);
    }

    public static AdHandle showFullScreenAd(Activity activity, GroMoreFullScreenListener listener) {
        return showFullScreenAd(activity, null, listener);
    }

    public static AdHandle showFullScreenAd(final Activity activity, final String slotId, GroMoreFullScreenListener listener) {
        if (activity == null) {
            throw new IllegalArgumentException("activity == null");
        }
        final FullScreenAd fullScreenAd = new FullScreenAd();
        final GroMoreFullScreenListener targetListener = listener != null ? listener : new GroMoreFullScreenListener();
        final ManagedAdHandle handle = new ManagedAdHandle(new DestroyAction() {
            @Override
            public void destroy() {
                fullScreenAd.destroy();
            }
        });
        runWhenSdkReady(new ReadyAction() {
            @Override
            public void onReady() {
                if (handle.isDestroyed()) {
                    return;
                }
                fullScreenAd.load(activity, slotId, new GroMoreFullScreenListener() {
                    @Override
                    public void onLoaded() {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onLoaded();
                    }

                    @Override
                    public void onCached() {
                        if (handle.isDestroyed()) {
                            handle.destroy();
                            return;
                        }
                        targetListener.onCached();
                        if (!fullScreenAd.show(activity)) {
                            handle.destroy();
                        }
                    }

                    @Override
                    public void onShown() {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onShown();
                    }

                    @Override
                    public void onClicked() {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onClicked();
                    }

                    @Override
                    public void onClosed() {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onClosed();
                        handle.destroy();
                    }

                    @Override
                    public void onVideoComplete() {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onVideoComplete();
                    }

                    @Override
                    public void onSkippedVideo() {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onSkippedVideo();
                        handle.destroy();
                    }

                    @Override
                    public void onError(int code, String message) {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onError(code, message);
                        handle.destroy();
                    }

                    @Override
                    public void onStatusChanged(GroMoreAdEvent event) {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onStatusChanged(event);
                    }
                });
            }

            @Override
            public void onError(int code, String message) {
                if (handle.isDestroyed()) {
                    return;
                }
                targetListener.onError(code, message);
                dispatchFullScreenStatus(targetListener, newEvent(GroMoreAdType.FULL_SCREEN, GroMoreAdStatus.ERROR, slotId)
                        .setCode(code)
                        .setMessage(message)
                        .build());
                handle.destroy();
            }
        });
        return handle;
    }

    public static AdHandle showBannerAd(Activity activity, ViewGroup container) {
        return showBannerAd(activity, container, null, null);
    }

    public static AdHandle showBannerAd(Activity activity, ViewGroup container, GroMoreBannerListener listener) {
        return showBannerAd(activity, container, null, listener);
    }

    public static AdHandle showBannerAd(final Activity activity, final ViewGroup container, final BannerRequest request, GroMoreBannerListener listener) {
        if (activity == null) {
            throw new IllegalArgumentException("activity == null");
        }
        if (container == null) {
            throw new IllegalArgumentException("container == null");
        }
        final BannerAd bannerAd = new BannerAd();
        final GroMoreBannerListener targetListener = listener != null ? listener : new GroMoreBannerListener();
        final ManagedAdHandle handle = new ManagedAdHandle(new DestroyAction() {
            @Override
            public void destroy() {
                bannerAd.destroy();
            }
        });
        final String requestSlotId = request != null ? request.getSlotId() : null;
        runWhenSdkReady(new ReadyAction() {
            @Override
            public void onReady() {
                if (handle.isDestroyed()) {
                    return;
                }
                bannerAd.load(activity, request, new GroMoreBannerListener() {
                    @Override
                    public void onLoaded() {
                        if (handle.isDestroyed()) {
                            handle.destroy();
                            return;
                        }
                        targetListener.onLoaded();
                        if (!bannerAd.show(activity, container)) {
                            handle.destroy();
                        }
                    }

                    @Override
                    public void onRendered(float width, float height) {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onRendered(width, height);
                    }

                    @Override
                    public void onShown() {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onShown();
                    }

                    @Override
                    public void onClicked() {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onClicked();
                    }

                    @Override
                    public void onClosed(String reason) {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onClosed(reason);
                        handle.destroy();
                    }

                    @Override
                    public void onError(int code, String message) {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onError(code, message);
                        handle.destroy();
                    }

                    @Override
                    public void onStatusChanged(GroMoreAdEvent event) {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onStatusChanged(event);
                    }
                });
            }

            @Override
            public void onError(int code, String message) {
                if (handle.isDestroyed()) {
                    return;
                }
                targetListener.onError(code, message);
                dispatchBannerStatus(targetListener, newEvent(GroMoreAdType.BANNER, GroMoreAdStatus.ERROR, requestSlotId)
                        .setCode(code)
                        .setMessage(message)
                        .build());
                handle.destroy();
            }
        });
        return handle;
    }

    public static AdHandle showFeedAd(Activity activity, ViewGroup container) {
        return showFeedAd(activity, container, null, null);
    }

    public static AdHandle showFeedAd(Activity activity, ViewGroup container, GroMoreFeedListener listener) {
        return showFeedAd(activity, container, null, listener);
    }

    public static AdHandle showFeedAd(final Activity activity, final ViewGroup container, final FeedRequest request, GroMoreFeedListener listener) {
        if (activity == null) {
            throw new IllegalArgumentException("activity == null");
        }
        if (container == null) {
            throw new IllegalArgumentException("container == null");
        }
        final FeedAd feedAd = new FeedAd();
        final GroMoreFeedListener targetListener = listener != null ? listener : new GroMoreFeedListener();
        final ManagedAdHandle handle = new ManagedAdHandle(new DestroyAction() {
            @Override
            public void destroy() {
                feedAd.destroy();
            }
        });
        final String requestSlotId = request != null ? request.getSlotId() : null;
        runWhenSdkReady(new ReadyAction() {
            @Override
            public void onReady() {
                if (handle.isDestroyed()) {
                    return;
                }
                feedAd.load(activity, request, new GroMoreFeedListener() {
                    @Override
                    public void onLoaded() {
                        if (handle.isDestroyed()) {
                            handle.destroy();
                            return;
                        }
                        targetListener.onLoaded();
                        if (!feedAd.show(activity, container)) {
                            handle.destroy();
                        }
                    }

                    @Override
                    public void onRendered(float width, float height, boolean isExpress) {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onRendered(width, height, isExpress);
                    }

                    @Override
                    public void onShown() {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onShown();
                    }

                    @Override
                    public void onClicked() {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onClicked();
                    }

                    @Override
                    public void onClosed(String reason) {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onClosed(reason);
                        handle.destroy();
                    }

                    @Override
                    public void onError(int code, String message) {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onError(code, message);
                        handle.destroy();
                    }

                    @Override
                    public void onStatusChanged(GroMoreAdEvent event) {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onStatusChanged(event);
                    }
                });
            }

            @Override
            public void onError(int code, String message) {
                if (handle.isDestroyed()) {
                    return;
                }
                targetListener.onError(code, message);
                dispatchFeedStatus(targetListener, newEvent(GroMoreAdType.FEED, GroMoreAdStatus.ERROR, requestSlotId)
                        .setCode(code)
                        .setMessage(message)
                        .build());
                handle.destroy();
            }
        });
        return handle;
    }

    public static AdHandle showDrawAd(Activity activity, ViewGroup container) {
        return showDrawAd(activity, container, null, null);
    }

    public static AdHandle showDrawAd(Activity activity, ViewGroup container, GroMoreDrawListener listener) {
        return showDrawAd(activity, container, null, listener);
    }

    public static AdHandle showDrawAd(final Activity activity, final ViewGroup container, final DrawRequest request, GroMoreDrawListener listener) {
        if (activity == null) {
            throw new IllegalArgumentException("activity == null");
        }
        if (container == null) {
            throw new IllegalArgumentException("container == null");
        }
        final DrawAd drawAd = new DrawAd();
        final GroMoreDrawListener targetListener = listener != null ? listener : new GroMoreDrawListener();
        final ManagedAdHandle handle = new ManagedAdHandle(new DestroyAction() {
            @Override
            public void destroy() {
                drawAd.destroy();
            }
        });
        final String requestSlotId = request != null ? request.getSlotId() : null;
        runWhenSdkReady(new ReadyAction() {
            @Override
            public void onReady() {
                if (handle.isDestroyed()) {
                    return;
                }
                drawAd.load(activity, request, new GroMoreDrawListener() {
                    @Override
                    public void onLoaded() {
                        if (handle.isDestroyed()) {
                            handle.destroy();
                            return;
                        }
                        targetListener.onLoaded();
                        if (!drawAd.show(activity, container)) {
                            handle.destroy();
                        }
                    }

                    @Override
                    public void onRendered(float width, float height) {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onRendered(width, height);
                    }

                    @Override
                    public void onShown() {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onShown();
                    }

                    @Override
                    public void onClicked() {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onClicked();
                    }

                    @Override
                    public void onClosed(String reason) {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onClosed(reason);
                        handle.destroy();
                    }

                    @Override
                    public void onError(int code, String message) {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onError(code, message);
                        handle.destroy();
                    }

                    @Override
                    public void onStatusChanged(GroMoreAdEvent event) {
                        if (handle.isDestroyed()) {
                            return;
                        }
                        targetListener.onStatusChanged(event);
                    }
                });
            }

            @Override
            public void onError(int code, String message) {
                if (handle.isDestroyed()) {
                    return;
                }
                targetListener.onError(code, message);
                dispatchDrawStatus(targetListener, newEvent(GroMoreAdType.DRAW, GroMoreAdStatus.ERROR, requestSlotId)
                        .setCode(code)
                        .setMessage(message)
                        .build());
                handle.destroy();
            }
        });
        return handle;
    }

    public static final class BannerRequest {
        private final String slotId;
        private final int widthDp;
        private final int heightDp;

        private BannerRequest(Builder builder) {
            this.slotId = builder.slotId;
            this.widthDp = builder.widthDp;
            this.heightDp = builder.heightDp;
        }

        String getSlotId() {
            return slotId;
        }

        int getWidthDp() {
            return widthDp;
        }

        int getHeightDp() {
            return heightDp;
        }

        public static final class Builder {

            private String slotId;
            private int widthDp = 320;
            private int heightDp = 150;

            public Builder setSlotId(String slotId) {
                this.slotId = slotId;
                return this;
            }

            public Builder setWidthDp(int widthDp) {
                if (widthDp > 0) {
                    this.widthDp = widthDp;
                }
                return this;
            }

            public Builder setHeightDp(int heightDp) {
                if (heightDp > 0) {
                    this.heightDp = heightDp;
                }
                return this;
            }

            public BannerRequest build() {
                return new BannerRequest(this);
            }
        }
    }

    public static final class FeedRequest {

        private final String slotId;
        private final int widthDp;
        private final int heightDp;
        private final int adCount;
        private final boolean muted;

        private FeedRequest(Builder builder) {
            this.slotId = builder.slotId;
            this.widthDp = builder.widthDp;
            this.heightDp = builder.heightDp;
            this.adCount = builder.adCount;
            this.muted = builder.muted;
        }

        String getSlotId() {
            return slotId;
        }

        int getWidthDp() {
            return widthDp;
        }

        int getHeightDp() {
            return heightDp;
        }

        int getAdCount() {
            return adCount;
        }

        boolean isMuted() {
            return muted;
        }

        public static final class Builder {

            private String slotId;
            private int widthDp;
            private int heightDp = 320;
            private int adCount = 1;
            private boolean muted = true;

            public Builder setSlotId(String slotId) {
                this.slotId = slotId;
                return this;
            }

            public Builder setWidthDp(int widthDp) {
                if (widthDp >= 0) {
                    this.widthDp = widthDp;
                }
                return this;
            }

            public Builder setHeightDp(int heightDp) {
                if (heightDp > 0) {
                    this.heightDp = heightDp;
                }
                return this;
            }

            public Builder setAdCount(int adCount) {
                if (adCount > 0) {
                    this.adCount = adCount;
                }
                return this;
            }

            public Builder setMuted(boolean muted) {
                this.muted = muted;
                return this;
            }

            public FeedRequest build() {
                return new FeedRequest(this);
            }
        }
    }

    public static final class DrawRequest {

        private final String slotId;
        private final int widthDp;
        private final int heightDp;
        private final int adCount;
        private final boolean muted;

        private DrawRequest(Builder builder) {
            this.slotId = builder.slotId;
            this.widthDp = builder.widthDp;
            this.heightDp = builder.heightDp;
            this.adCount = builder.adCount;
            this.muted = builder.muted;
        }

        String getSlotId() {
            return slotId;
        }

        int getWidthDp() {
            return widthDp;
        }

        int getHeightDp() {
            return heightDp;
        }

        int getAdCount() {
            return adCount;
        }

        boolean isMuted() {
            return muted;
        }

        public static final class Builder {

            private String slotId;
            private int widthDp;
            private int heightDp;
            private int adCount = 1;
            private boolean muted = true;

            public Builder setSlotId(String slotId) {
                this.slotId = slotId;
                return this;
            }

            public Builder setWidthDp(int widthDp) {
                if (widthDp >= 0) {
                    this.widthDp = widthDp;
                }
                return this;
            }

            public Builder setHeightDp(int heightDp) {
                if (heightDp >= 0) {
                    this.heightDp = heightDp;
                }
                return this;
            }

            public Builder setAdCount(int adCount) {
                if (adCount > 0) {
                    this.adCount = adCount;
                }
                return this;
            }

            public Builder setMuted(boolean muted) {
                this.muted = muted;
                return this;
            }

            public DrawRequest build() {
                return new DrawRequest(this);
            }
        }
    }

    public static final class SplashAd {

        private static final int MAX_READY_RETRY_COUNT = 10;
        private static final int READY_RETRY_DELAY_MS = 300;

        private CSJSplashAd splashAd;
        private View splashView;
        private ViewGroup autoShowContainer;
        private GroMoreSplashListener splashListener = new GroMoreSplashListener();
        private String activeSlotId;

        public void load(Activity activity) {
            load(activity, null, null);
        }

        public void load(Activity activity, GroMoreSplashListener listener) {
            load(activity, null, listener);
        }

        public void load(Activity activity, String slotId, GroMoreSplashListener listener) {
            if (activity == null) {
                throw new IllegalArgumentException("activity == null");
            }
            this.splashListener = listener != null ? listener : new GroMoreSplashListener();
            autoShowContainer = null;
            destroy();
            waitForReadyAndLoad(activity, slotId, 0);
        }

        public void loadAndShow(Activity activity, ViewGroup container) {
            loadAndShow(activity, container, null, null);
        }

        public void loadAndShow(Activity activity, ViewGroup container, GroMoreSplashListener listener) {
            loadAndShow(activity, container, null, listener);
        }

        public void loadAndShow(
                Activity activity,
                ViewGroup container,
                String slotId,
                GroMoreSplashListener listener
        ) {
            if (container == null) {
                throw new IllegalArgumentException("container == null");
            }
            autoShowContainer = container;
            load(activity, slotId, listener);
        }

        private void waitForReadyAndLoad(Activity activity, String slotId, int attempt) {
            try {
                GroMoreSdk.getConfig();
            } catch (IllegalStateException error) {
                splashListener.onError(-1, error.getMessage());
                dispatchSplashStatus(splashListener, newEvent(GroMoreAdType.SPLASH, GroMoreAdStatus.ERROR, slotId)
                        .setCode(-1)
                        .setMessage(error.getMessage())
                        .build());
                return;
            }

            try {
                GroMoreSdk.ensureAdsEnabled();
            } catch (IllegalStateException error) {
                splashListener.onError(ADS_DISABLED_CODE, error.getMessage());
                dispatchSplashStatus(splashListener, newEvent(GroMoreAdType.SPLASH, GroMoreAdStatus.ERROR, slotId)
                        .setCode(ADS_DISABLED_CODE)
                        .setMessage(error.getMessage())
                        .build());
                return;
            }

            if (!GroMoreSdk.isReady()) {
                if (attempt >= MAX_READY_RETRY_COUNT) {
                    splashListener.onError(-1, "GroMore SDK is not ready yet.");
                    dispatchSplashStatus(splashListener, newEvent(GroMoreAdType.SPLASH, GroMoreAdStatus.ERROR, slotId)
                            .setCode(-1)
                            .setMessage("GroMore SDK is not ready yet.")
                            .build());
                    return;
                }
                activity.getWindow().getDecorView()
                        .postDelayed(() -> waitForReadyAndLoad(activity, slotId, attempt + 1), READY_RETRY_DELAY_MS);
                return;
            }

            final String resolvedSlotId;
            try {
                resolvedSlotId = GroMoreInternal.resolveSlotId(slotId, GroMoreSdk.getSlotConfig().getSplashCodeId(), "Splash");
            } catch (IllegalStateException error) {
                splashListener.onError(-1, error.getMessage());
                dispatchSplashStatus(splashListener, newEvent(GroMoreAdType.SPLASH, GroMoreAdStatus.ERROR, slotId)
                        .setCode(-1)
                        .setMessage(error.getMessage())
                        .build());
                return;
            }

            int widthPx = GroMoreInternal.screenWidthPx(activity);
            int heightPx = GroMoreInternal.screenHeightPx(activity);
            int widthDp = GroMoreInternal.pxToDp(activity, widthPx);
            int heightDp = GroMoreInternal.pxToDp(activity, heightPx);

            AdSlot adSlot = new AdSlot.Builder()
                    .setCodeId(resolvedSlotId)
                    .setImageAcceptedSize(widthPx, heightPx)
                    .setMediationAdSlot(new MediationAdSlot.Builder()
                            .setMuted(true)
                            .setExtraObject("show_adn_load_error_detail", true)
                            .build())
                    .build();

            dispatchSplashStatus(splashListener, newEvent(GroMoreAdType.SPLASH, GroMoreAdStatus.LOAD_START, resolvedSlotId).build());
            TTAdNative adNative = GroMoreSdk.createAdNative(activity);
            adNative.loadSplashAd(adSlot, new TTAdNative.CSJSplashAdListener() {
                @Override
                public void onSplashRenderSuccess(CSJSplashAd ad) {
                    splashAd = ad;
                    activeSlotId = resolvedSlotId;
                    prepareSplashAd(ad, resolvedSlotId);
                    if (autoShowContainer != null) {
                        ViewGroup container = autoShowContainer;
                        autoShowContainer = null;
                        show(container);
                    }
                }

                @Override
                public void onSplashLoadSuccess(CSJSplashAd ad) {
                    splashListener.onLoaded();
                    dispatchSplashStatus(splashListener, newEvent(GroMoreAdType.SPLASH, GroMoreAdStatus.LOAD_SUCCESS, resolvedSlotId).build());
                }

                @Override
                public void onSplashLoadFail(CSJAdError error) {
                    String safeMessage = GroMoreInternal.sanitizeMessage(error.getMsg(), "Splash load failed.");
                    splashListener.onError(error.getCode(), safeMessage);
                    dispatchSplashStatus(splashListener, newEvent(GroMoreAdType.SPLASH, GroMoreAdStatus.ERROR, resolvedSlotId)
                            .setCode(error.getCode())
                            .setMessage(safeMessage)
                            .build());
                }

                @Override
                public void onSplashRenderFail(CSJSplashAd ad, CSJAdError error) {
                    String safeMessage = GroMoreInternal.sanitizeMessage(error.getMsg(), "Splash render failed.");
                    splashListener.onError(error.getCode(), safeMessage);
                    dispatchSplashStatus(splashListener, newEvent(GroMoreAdType.SPLASH, GroMoreAdStatus.ERROR, resolvedSlotId)
                            .setCode(error.getCode())
                            .setMessage(safeMessage)
                            .build());
                }
            }, GroMoreSdk.getConfig().getSplashTimeoutMillis());
        }

        private void prepareSplashAd(CSJSplashAd ad, String slotId) {
            ad.setSplashAdListener(new CSJSplashAd.SplashAdListener() {
                @Override
                public void onSplashAdShow(CSJSplashAd splash) {
                    splashListener.onShown();
                    dispatchSplashStatus(splashListener, newEvent(GroMoreAdType.SPLASH, GroMoreAdStatus.SHOWN, slotId).build());
                }

                @Override
                public void onSplashAdClick(CSJSplashAd splash) {
                    splashListener.onClicked();
                    dispatchSplashStatus(splashListener, newEvent(GroMoreAdType.SPLASH, GroMoreAdStatus.CLICKED, slotId).build());
                }

                @Override
                public void onSplashAdClose(CSJSplashAd splash, int closeType) {
                    splashListener.onClosed(closeType);
                    dispatchSplashStatus(splashListener, newEvent(GroMoreAdType.SPLASH, GroMoreAdStatus.CLOSED, slotId)
                            .setCode(closeType)
                            .build());
                }
            });

            splashView = ad.getSplashView();
            if (splashView == null) {
                splashListener.onError(-1, "Splash view is null.");
                dispatchSplashStatus(splashListener, newEvent(GroMoreAdType.SPLASH, GroMoreAdStatus.ERROR, slotId)
                        .setCode(-1)
                        .setMessage("Splash view is null.")
                        .build());
                return;
            }

            splashListener.onRendered();
            dispatchSplashStatus(splashListener, newEvent(GroMoreAdType.SPLASH, GroMoreAdStatus.RENDER_SUCCESS, slotId).build());
        }

        public boolean show(ViewGroup container) {
            if (container == null) {
                throw new IllegalArgumentException("container == null");
            }
            if (splashAd == null || splashView == null) {
                splashListener.onError(-1, "Splash ad is not ready.");
                dispatchSplashStatus(splashListener, newEvent(GroMoreAdType.SPLASH, GroMoreAdStatus.ERROR, activeSlotId)
                        .setCode(-1)
                        .setMessage("Splash ad is not ready.")
                        .build());
                return false;
            }

            if (splashView.getParent() instanceof ViewGroup) {
                ((ViewGroup) splashView.getParent()).removeView(splashView);
            }
            container.removeAllViews();
            container.addView(splashView);
            return true;
        }

        public void destroy() {
            if (splashView != null && splashView.getParent() instanceof ViewGroup) {
                ((ViewGroup) splashView.getParent()).removeView(splashView);
            }
            if (splashAd != null && splashAd.getMediationManager() != null) {
                splashAd.getMediationManager().destroy();
            }
            splashAd = null;
            splashView = null;
            autoShowContainer = null;
            activeSlotId = null;
        }
    }
    public static final class RewardedAd {

        private TTRewardVideoAd rewardVideoAd;
        private GroMoreRewardListener rewardListener = new GroMoreRewardListener();
        private String activeSlotId;

        public void load(Activity activity) {
            load(activity, null, null);
        }

        public void load(Activity activity, GroMoreRewardListener listener) {
            load(activity, null, listener);
        }

        public void load(Activity activity, String slotId, GroMoreRewardListener listener) {
            if (activity == null) {
                throw new IllegalArgumentException("activity == null");
            }
            rewardListener = listener != null ? listener : new GroMoreRewardListener();
            destroy();

            final String resolvedSlotId;
            try {
                GroMoreSdk.ensureAdsEnabled();
                GroMoreInternal.ensureSdkReady();
                resolvedSlotId = GroMoreInternal.resolveSlotId(slotId, GroMoreSdk.getSlotConfig().getRewardCodeId(), "Reward");
            } catch (IllegalStateException error) {
                rewardListener.onError(-1, error.getMessage());
                dispatchRewardStatus(rewardListener, newEvent(GroMoreAdType.REWARDED, GroMoreAdStatus.ERROR, slotId)
                        .setCode(-1)
                        .setMessage(error.getMessage())
                        .build());
                return;
            }
            activeSlotId = resolvedSlotId;

            AdSlot adSlot = new AdSlot.Builder()
                    .setCodeId(resolvedSlotId)
                    .setOrientation(TTAdConstant.ORIENTATION_VERTICAL)
                    .setMediationAdSlot(new MediationAdSlot.Builder()
                            .setRewardName("Coins")
                            .setRewardAmount(100)
                            .build())
                    .build();

            dispatchRewardStatus(rewardListener, newEvent(GroMoreAdType.REWARDED, GroMoreAdStatus.LOAD_START, resolvedSlotId).build());
            GroMoreSdk.createAdNative(activity).loadRewardVideoAd(adSlot, new TTAdNative.RewardVideoAdListener() {
                @Override
                public void onError(int code, String message) {
                    String safeMessage = GroMoreInternal.sanitizeMessage(message, "Reward load failed.");
                    rewardListener.onError(code, safeMessage);
                    dispatchRewardStatus(rewardListener, newEvent(GroMoreAdType.REWARDED, GroMoreAdStatus.ERROR, resolvedSlotId)
                            .setCode(code)
                            .setMessage(safeMessage)
                            .build());
                }

                @Override
                public void onRewardVideoAdLoad(TTRewardVideoAd ad) {
                    rewardVideoAd = ad;
                    rewardListener.onLoaded();
                    dispatchRewardStatus(rewardListener, newEvent(GroMoreAdType.REWARDED, GroMoreAdStatus.LOAD_SUCCESS, resolvedSlotId).build());
                }

                @Override
                public void onRewardVideoCached() {
                    rewardListener.onCached();
                    dispatchRewardStatus(rewardListener, newEvent(GroMoreAdType.REWARDED, GroMoreAdStatus.CACHE_SUCCESS, resolvedSlotId).build());
                }

                @Override
                public void onRewardVideoCached(TTRewardVideoAd ad) {
                    rewardVideoAd = ad;
                    rewardListener.onCached();
                    dispatchRewardStatus(rewardListener, newEvent(GroMoreAdType.REWARDED, GroMoreAdStatus.CACHE_SUCCESS, resolvedSlotId).build());
                }
            });
        }

        public boolean show(Activity activity) {
            if (activity == null) {
                throw new IllegalArgumentException("activity == null");
            }
            if (rewardVideoAd == null) {
                rewardListener.onError(-1, "Reward ad is not ready.");
                dispatchRewardStatus(rewardListener, newEvent(GroMoreAdType.REWARDED, GroMoreAdStatus.ERROR, activeSlotId)
                        .setCode(-1)
                        .setMessage("Reward ad is not ready.")
                        .build());
                return false;
            }

            rewardVideoAd.setRewardAdInteractionListener(new TTRewardVideoAd.RewardAdInteractionListener() {
                @Override
                public void onAdShow() {
                    rewardListener.onShown();
                    dispatchRewardStatus(rewardListener, newEvent(GroMoreAdType.REWARDED, GroMoreAdStatus.SHOWN, activeSlotId).build());
                }

                @Override
                public void onAdVideoBarClick() {
                    rewardListener.onClicked();
                    dispatchRewardStatus(rewardListener, newEvent(GroMoreAdType.REWARDED, GroMoreAdStatus.CLICKED, activeSlotId).build());
                }

                @Override
                public void onAdClose() {
                    rewardListener.onClosed();
                    dispatchRewardStatus(rewardListener, newEvent(GroMoreAdType.REWARDED, GroMoreAdStatus.CLOSED, activeSlotId).build());
                }

                @Override
                public void onVideoComplete() {
                    rewardListener.onVideoComplete();
                    dispatchRewardStatus(rewardListener, newEvent(GroMoreAdType.REWARDED, GroMoreAdStatus.VIDEO_COMPLETED, activeSlotId).build());
                }

                @Override
                public void onVideoError() {
                    rewardListener.onVideoError();
                    dispatchRewardStatus(rewardListener, newEvent(GroMoreAdType.REWARDED, GroMoreAdStatus.ERROR, activeSlotId)
                            .setCode(-1)
                            .setMessage("Reward video playback error.")
                            .build());
                }

                @Override
                public void onRewardVerify(boolean rewardVerify, int amount, String rewardName, int errorCode, String errorMessage) {
                    rewardListener.onRewardVerify(rewardVerify, amount, rewardName, errorCode, errorMessage);
                    dispatchRewardStatus(rewardListener, newEvent(GroMoreAdType.REWARDED, GroMoreAdStatus.REWARD_VERIFY, activeSlotId)
                            .setRewardValid(rewardVerify)
                            .setRewardAmount(amount)
                            .setRewardName(rewardName)
                            .setCode(errorCode)
                            .setMessage(errorMessage)
                            .setRevenueImpact(rewardVerify ? GroMoreRevenueImpact.POSITIVE_SIGNAL : GroMoreRevenueImpact.NEGATIVE_SIGNAL)
                            .build());
                }

                @Override
                public void onRewardArrived(boolean rewardValid, int rewardType, Bundle extraInfo) {
                    rewardListener.onRewardArrived(rewardValid, rewardType, extraInfo);
                    dispatchRewardStatus(rewardListener, newEvent(GroMoreAdType.REWARDED, GroMoreAdStatus.REWARD_ARRIVED, activeSlotId)
                            .setRewardValid(rewardValid)
                            .setRewardType(rewardType)
                            .setExtraInfo(extraInfo)
                            .setRevenueImpact(rewardValid ? GroMoreRevenueImpact.CONFIRMED_REWARD : GroMoreRevenueImpact.NEGATIVE_SIGNAL)
                            .build());
                }

                @Override
                public void onSkippedVideo() {
                    rewardListener.onSkippedVideo();
                    dispatchRewardStatus(rewardListener, newEvent(GroMoreAdType.REWARDED, GroMoreAdStatus.SKIPPED, activeSlotId)
                            .setMessage("Reward video skipped by user.")
                            .build());
                }
            });
            rewardVideoAd.showRewardVideoAd(activity);
            return true;
        }

        public void destroy() {
            if (rewardVideoAd != null && rewardVideoAd.getMediationManager() != null) {
                rewardVideoAd.getMediationManager().destroy();
            }
            rewardVideoAd = null;
            activeSlotId = null;
        }
    }

    public static final class FullScreenAd {

        private TTFullScreenVideoAd fullScreenVideoAd;
        private GroMoreFullScreenListener fullScreenListener = new GroMoreFullScreenListener();
        private String activeSlotId;

        public void load(Activity activity) {
            load(activity, null, null);
        }

        public void load(Activity activity, GroMoreFullScreenListener listener) {
            load(activity, null, listener);
        }

        public void load(Activity activity, String slotId, GroMoreFullScreenListener listener) {
            if (activity == null) {
                throw new IllegalArgumentException("activity == null");
            }
            fullScreenListener = listener != null ? listener : new GroMoreFullScreenListener();
            destroy();

            final String resolvedSlotId;
            try {
                GroMoreSdk.ensureAdsEnabled();
                GroMoreInternal.ensureSdkReady();
                resolvedSlotId = GroMoreInternal.resolveSlotId(slotId, GroMoreSdk.getSlotConfig().getFullScreenCodeId(), "Full screen");
            } catch (IllegalStateException error) {
                fullScreenListener.onError(-1, error.getMessage());
                dispatchFullScreenStatus(fullScreenListener, newEvent(GroMoreAdType.FULL_SCREEN, GroMoreAdStatus.ERROR, slotId)
                        .setCode(-1)
                        .setMessage(error.getMessage())
                        .build());
                return;
            }
            activeSlotId = resolvedSlotId;

            AdSlot adSlot = new AdSlot.Builder()
                    .setCodeId(resolvedSlotId)
                    .setOrientation(TTAdConstant.ORIENTATION_VERTICAL)
                    .setMediationAdSlot(new MediationAdSlot.Builder().setMuted(true).build())
                    .build();

            dispatchFullScreenStatus(fullScreenListener, newEvent(GroMoreAdType.FULL_SCREEN, GroMoreAdStatus.LOAD_START, resolvedSlotId).build());
            GroMoreSdk.createAdNative(activity).loadFullScreenVideoAd(adSlot, new TTAdNative.FullScreenVideoAdListener() {
                @Override
                public void onError(int code, String message) {
                    String safeMessage = GroMoreInternal.sanitizeMessage(message, "Full screen load failed.");
                    fullScreenListener.onError(code, safeMessage);
                    dispatchFullScreenStatus(fullScreenListener, newEvent(GroMoreAdType.FULL_SCREEN, GroMoreAdStatus.ERROR, resolvedSlotId)
                            .setCode(code)
                            .setMessage(safeMessage)
                            .build());
                }

                @Override
                public void onFullScreenVideoAdLoad(TTFullScreenVideoAd ad) {
                    fullScreenVideoAd = ad;
                    fullScreenListener.onLoaded();
                    dispatchFullScreenStatus(fullScreenListener, newEvent(GroMoreAdType.FULL_SCREEN, GroMoreAdStatus.LOAD_SUCCESS, resolvedSlotId).build());
                }

                @Override
                public void onFullScreenVideoCached() {
                    fullScreenListener.onCached();
                    dispatchFullScreenStatus(fullScreenListener, newEvent(GroMoreAdType.FULL_SCREEN, GroMoreAdStatus.CACHE_SUCCESS, resolvedSlotId).build());
                }

                @Override
                public void onFullScreenVideoCached(TTFullScreenVideoAd ad) {
                    fullScreenVideoAd = ad;
                    fullScreenListener.onCached();
                    dispatchFullScreenStatus(fullScreenListener, newEvent(GroMoreAdType.FULL_SCREEN, GroMoreAdStatus.CACHE_SUCCESS, resolvedSlotId).build());
                }
            });
        }

        public boolean show(Activity activity) {
            if (activity == null) {
                throw new IllegalArgumentException("activity == null");
            }
            if (fullScreenVideoAd == null) {
                fullScreenListener.onError(-1, "Full screen ad is not ready.");
                dispatchFullScreenStatus(fullScreenListener, newEvent(GroMoreAdType.FULL_SCREEN, GroMoreAdStatus.ERROR, activeSlotId)
                        .setCode(-1)
                        .setMessage("Full screen ad is not ready.")
                        .build());
                return false;
            }

            fullScreenVideoAd.setFullScreenVideoAdInteractionListener(new TTFullScreenVideoAd.FullScreenVideoAdInteractionListener() {
                @Override
                public void onAdShow() {
                    fullScreenListener.onShown();
                    dispatchFullScreenStatus(fullScreenListener, newEvent(GroMoreAdType.FULL_SCREEN, GroMoreAdStatus.SHOWN, activeSlotId).build());
                }

                @Override
                public void onAdVideoBarClick() {
                    fullScreenListener.onClicked();
                    dispatchFullScreenStatus(fullScreenListener, newEvent(GroMoreAdType.FULL_SCREEN, GroMoreAdStatus.CLICKED, activeSlotId).build());
                }

                @Override
                public void onAdClose() {
                    fullScreenListener.onClosed();
                    dispatchFullScreenStatus(fullScreenListener, newEvent(GroMoreAdType.FULL_SCREEN, GroMoreAdStatus.CLOSED, activeSlotId).build());
                }

                @Override
                public void onVideoComplete() {
                    fullScreenListener.onVideoComplete();
                    dispatchFullScreenStatus(fullScreenListener, newEvent(GroMoreAdType.FULL_SCREEN, GroMoreAdStatus.VIDEO_COMPLETED, activeSlotId).build());
                }

                @Override
                public void onSkippedVideo() {
                    fullScreenListener.onSkippedVideo();
                    dispatchFullScreenStatus(fullScreenListener, newEvent(GroMoreAdType.FULL_SCREEN, GroMoreAdStatus.SKIPPED, activeSlotId)
                            .setMessage("Full screen video skipped by user.")
                            .build());
                }
            });
            fullScreenVideoAd.showFullScreenVideoAd(activity);
            return true;
        }

        public void destroy() {
            if (fullScreenVideoAd != null && fullScreenVideoAd.getMediationManager() != null) {
                fullScreenVideoAd.getMediationManager().destroy();
            }
            fullScreenVideoAd = null;
            activeSlotId = null;
        }
    }

    public static final class BannerAd {

        private TTNativeExpressAd bannerAd;
        private GroMoreBannerListener bannerListener = new GroMoreBannerListener();
        private String activeSlotId;

        public void load(Activity activity) {
            load(activity, null, null);
        }

        public void load(Activity activity, GroMoreBannerListener listener) {
            load(activity, null, listener);
        }

        public void load(Activity activity, BannerRequest request, GroMoreBannerListener listener) {
            if (activity == null) {
                throw new IllegalArgumentException("activity == null");
            }
            bannerListener = listener != null ? listener : new GroMoreBannerListener();
            destroy();

            BannerRequest resolvedRequest = request != null ? request : new BannerRequest.Builder().build();

            final String resolvedSlotId;
            try {
                GroMoreSdk.ensureAdsEnabled();
                GroMoreInternal.ensureSdkReady();
                resolvedSlotId = GroMoreInternal.resolveSlotId(resolvedRequest.getSlotId(), GroMoreSdk.getSlotConfig().getBannerCodeId(), "Banner");
            } catch (IllegalStateException error) {
                bannerListener.onError(-1, error.getMessage());
                dispatchBannerStatus(bannerListener, newEvent(GroMoreAdType.BANNER, GroMoreAdStatus.ERROR, resolvedRequest.getSlotId())
                        .setCode(-1)
                        .setMessage(error.getMessage())
                        .build());
                return;
            }
            activeSlotId = resolvedSlotId;

            AdSlot adSlot = new AdSlot.Builder()
                    .setCodeId(resolvedSlotId)
                    .setImageAcceptedSize(
                            GroMoreInternal.dpToPx(activity, resolvedRequest.getWidthDp()),
                            GroMoreInternal.dpToPx(activity, resolvedRequest.getHeightDp()))
                    .setMediationAdSlot(new MediationAdSlot.Builder().build())
                    .build();

            dispatchBannerStatus(bannerListener, newEvent(GroMoreAdType.BANNER, GroMoreAdStatus.LOAD_START, resolvedSlotId).build());
            GroMoreSdk.createAdNative(activity).loadBannerExpressAd(adSlot, new TTAdNative.NativeExpressAdListener() {
                @Override
                public void onError(int code, String message) {
                    String safeMessage = GroMoreInternal.sanitizeMessage(message, "Banner load failed.");
                    bannerListener.onError(code, safeMessage);
                    dispatchBannerStatus(bannerListener, newEvent(GroMoreAdType.BANNER, GroMoreAdStatus.ERROR, resolvedSlotId)
                            .setCode(code)
                            .setMessage(safeMessage)
                            .build());
                }

                @Override
                public void onNativeExpressAdLoad(List<TTNativeExpressAd> ads) {
                    if (ads == null || ads.isEmpty()) {
                        bannerListener.onError(-1, "Banner load returned no ad.");
                        dispatchBannerStatus(bannerListener, newEvent(GroMoreAdType.BANNER, GroMoreAdStatus.ERROR, resolvedSlotId)
                                .setCode(-1)
                                .setMessage("Banner load returned no ad.")
                                .build());
                        return;
                    }
                    bannerAd = ads.get(0);
                    bannerListener.onLoaded();
                    dispatchBannerStatus(bannerListener, newEvent(GroMoreAdType.BANNER, GroMoreAdStatus.LOAD_SUCCESS, resolvedSlotId).build());
                }
            });
        }

        public boolean show(Activity activity, ViewGroup container) {
            if (activity == null) {
                throw new IllegalArgumentException("activity == null");
            }
            if (container == null) {
                throw new IllegalArgumentException("container == null");
            }
            if (bannerAd == null) {
                bannerListener.onError(-1, "Banner ad is not ready.");
                dispatchBannerStatus(bannerListener, newEvent(GroMoreAdType.BANNER, GroMoreAdStatus.ERROR, activeSlotId)
                        .setCode(-1)
                        .setMessage("Banner ad is not ready.")
                        .build());
                return false;
            }

            bannerAd.setExpressInteractionListener(new TTNativeExpressAd.ExpressAdInteractionListener() {
                @Override
                public void onAdClicked(View view, int type) {
                    bannerListener.onClicked();
                    dispatchBannerStatus(bannerListener, newEvent(GroMoreAdType.BANNER, GroMoreAdStatus.CLICKED, activeSlotId).build());
                }

                @Override
                public void onAdShow(View view, int type) {
                    bannerListener.onShown();
                    dispatchBannerStatus(bannerListener, newEvent(GroMoreAdType.BANNER, GroMoreAdStatus.SHOWN, activeSlotId).build());
                }

                @Override
                public void onRenderFail(View view, String message, int code) {
                    String safeMessage = GroMoreInternal.sanitizeMessage(message, "Banner render failed.");
                    bannerListener.onError(code, safeMessage);
                    dispatchBannerStatus(bannerListener, newEvent(GroMoreAdType.BANNER, GroMoreAdStatus.ERROR, activeSlotId)
                            .setCode(code)
                            .setMessage(safeMessage)
                            .build());
                }

                @Override
                public void onRenderSuccess(View view, float width, float height) {
                    bannerListener.onRendered(width, height);
                    dispatchBannerStatus(bannerListener, newEvent(GroMoreAdType.BANNER, GroMoreAdStatus.RENDER_SUCCESS, activeSlotId)
                            .setMessage("width=" + width + ", height=" + height)
                            .build());
                }
            });
            bannerAd.setDislikeCallback(activity, new TTAdDislike.DislikeInteractionCallback() {
                @Override
                public void onShow() {
                }

                @Override
                public void onSelected(int position, String value, boolean enforce) {
                    container.removeAllViews();
                    bannerListener.onClosed(value);
                    dispatchBannerStatus(bannerListener, newEvent(GroMoreAdType.BANNER, GroMoreAdStatus.CLOSED, activeSlotId)
                            .setCode(position)
                            .setMessage(value)
                            .build());
                }

                @Override
                public void onCancel() {
                }
            });

            View bannerView = bannerAd.getExpressAdView();
            if (bannerView == null) {
                bannerListener.onError(-1, "Banner view is null.");
                dispatchBannerStatus(bannerListener, newEvent(GroMoreAdType.BANNER, GroMoreAdStatus.ERROR, activeSlotId)
                        .setCode(-1)
                        .setMessage("Banner view is null.")
                        .build());
                return false;
            }
            container.removeAllViews();
            container.addView(bannerView);
            return true;
        }

        public void destroy() {
            if (bannerAd != null) {
                bannerAd.destroy();
            }
            bannerAd = null;
            activeSlotId = null;
        }
    }

    public static final class FeedAd {

        private TTFeedAd feedAd;
        private GroMoreFeedListener feedListener = new GroMoreFeedListener();
        private String activeSlotId;

        public void load(Activity activity) {
            load(activity, null, null);
        }

        public void load(Activity activity, GroMoreFeedListener listener) {
            load(activity, null, listener);
        }

        public void load(Activity activity, FeedRequest request, GroMoreFeedListener listener) {
            if (activity == null) {
                throw new IllegalArgumentException("activity == null");
            }
            feedListener = listener != null ? listener : new GroMoreFeedListener();
            destroy();

            FeedRequest resolvedRequest = request != null ? request : new FeedRequest.Builder().build();

            final String resolvedSlotId;
            try {
                GroMoreSdk.ensureAdsEnabled();
                GroMoreInternal.ensureSdkReady();
                resolvedSlotId = GroMoreInternal.resolveSlotId(resolvedRequest.getSlotId(), GroMoreSdk.getSlotConfig().getFeedCodeId(), "Feed");
            } catch (IllegalStateException error) {
                feedListener.onError(-1, error.getMessage());
                dispatchFeedStatus(feedListener, newEvent(GroMoreAdType.FEED, GroMoreAdStatus.ERROR, resolvedRequest.getSlotId())
                        .setCode(-1)
                        .setMessage(error.getMessage())
                        .build());
                return;
            }
            activeSlotId = resolvedSlotId;

            int widthPx;
            if (resolvedRequest.getWidthDp() > 0) {
                widthPx = GroMoreInternal.dpToPx(activity, resolvedRequest.getWidthDp());
            } else {
                widthPx = GroMoreInternal.screenWidthPx(activity) - GroMoreInternal.dpToPx(activity, 40);
            }
            int heightPx = GroMoreInternal.dpToPx(activity, resolvedRequest.getHeightDp());
            int widthDp = GroMoreInternal.pxToDp(activity, widthPx);

            AdSlot adSlot = new AdSlot.Builder()
                    .setCodeId(resolvedSlotId)
                    .setImageAcceptedSize(widthPx, heightPx)
                    .setAdCount(resolvedRequest.getAdCount())
                    .setMediationAdSlot(new MediationAdSlot.Builder().setMuted(resolvedRequest.isMuted()).build())
                    .build();

            dispatchFeedStatus(feedListener, newEvent(GroMoreAdType.FEED, GroMoreAdStatus.LOAD_START, resolvedSlotId).build());
            GroMoreSdk.createAdNative(activity).loadFeedAd(adSlot, new TTAdNative.FeedAdListener() {
                @Override
                public void onError(int code, String message) {
                    String safeMessage = GroMoreInternal.sanitizeMessage(message, "Feed load failed.");
                    feedListener.onError(code, safeMessage);
                    dispatchFeedStatus(feedListener, newEvent(GroMoreAdType.FEED, GroMoreAdStatus.ERROR, resolvedSlotId)
                            .setCode(code)
                            .setMessage(safeMessage)
                            .build());
                }

                @Override
                public void onFeedAdLoad(List<TTFeedAd> ads) {
                    if (ads == null || ads.isEmpty()) {
                        feedListener.onError(-1, "Feed load returned no ad.");
                        dispatchFeedStatus(feedListener, newEvent(GroMoreAdType.FEED, GroMoreAdStatus.ERROR, resolvedSlotId)
                                .setCode(-1)
                                .setMessage("Feed load returned no ad.")
                                .build());
                        return;
                    }
                    feedAd = ads.get(0);
                    feedListener.onLoaded();
                    dispatchFeedStatus(feedListener, newEvent(GroMoreAdType.FEED, GroMoreAdStatus.LOAD_SUCCESS, resolvedSlotId).build());
                }
            });
        }

        public boolean show(Activity activity, ViewGroup container) {
            if (activity == null) {
                throw new IllegalArgumentException("activity == null");
            }
            if (container == null) {
                throw new IllegalArgumentException("container == null");
            }
            if (feedAd == null) {
                feedListener.onError(-1, "Feed ad is not ready.");
                dispatchFeedStatus(feedListener, newEvent(GroMoreAdType.FEED, GroMoreAdStatus.ERROR, activeSlotId)
                        .setCode(-1)
                        .setMessage("Feed ad is not ready.")
                        .build());
                return false;
            }

            feedAd.setDislikeCallback(activity, new TTAdDislike.DislikeInteractionCallback() {
                @Override
                public void onShow() {
                }

                @Override
                public void onSelected(int position, String value, boolean enforce) {
                    container.removeAllViews();
                    feedListener.onClosed(value);
                    dispatchFeedStatus(feedListener, newEvent(GroMoreAdType.FEED, GroMoreAdStatus.CLOSED, activeSlotId)
                            .setCode(position)
                            .setMessage(value)
                            .build());
                }

                @Override
                public void onCancel() {
                }
            });

            feedAd.setExpressRenderListener(new MediationExpressRenderListener() {
                @Override
                public void onRenderFail(View view, String message, int code) {
                    String safeMessage = GroMoreInternal.sanitizeMessage(message, "Feed render failed.");
                    feedListener.onError(code, safeMessage);
                    dispatchFeedStatus(feedListener, newEvent(GroMoreAdType.FEED, GroMoreAdStatus.ERROR, activeSlotId)
                            .setCode(code)
                            .setMessage(safeMessage)
                            .build());
                }

                @Override
                public void onAdClick() {
                    feedListener.onClicked();
                    dispatchFeedStatus(feedListener, newEvent(GroMoreAdType.FEED, GroMoreAdStatus.CLICKED, activeSlotId).build());
                }

                @Override
                public void onAdShow() {
                    feedListener.onShown();
                    dispatchFeedStatus(feedListener, newEvent(GroMoreAdType.FEED, GroMoreAdStatus.SHOWN, activeSlotId).build());
                }

                @Override
                public void onRenderSuccess(View view, float width, float height, boolean isExpress) {
                    View adView = view != null ? view : feedAd.getAdView();
                    if (adView == null) {
                        feedListener.onError(-1, "Feed view is null.");
                        dispatchFeedStatus(feedListener, newEvent(GroMoreAdType.FEED, GroMoreAdStatus.ERROR, activeSlotId)
                                .setCode(-1)
                                .setMessage("Feed view is null.")
                                .build());
                        return;
                    }
                    container.removeAllViews();
                    if (container instanceof FrameLayout) {
                        FrameLayout.LayoutParams layoutParams;
                        ViewGroup.LayoutParams sourceLayoutParams = adView.getLayoutParams();
                        if (sourceLayoutParams instanceof FrameLayout.LayoutParams) {
                            layoutParams = new FrameLayout.LayoutParams((FrameLayout.LayoutParams) sourceLayoutParams);
                        } else if (sourceLayoutParams != null) {
                            layoutParams = new FrameLayout.LayoutParams(sourceLayoutParams.width, sourceLayoutParams.height);
                        } else {
                            layoutParams = new FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.WRAP_CONTENT,
                                    ViewGroup.LayoutParams.WRAP_CONTENT
                            );
                        }
                        layoutParams.gravity = Gravity.CENTER;
                        container.addView(adView, layoutParams);
                    } else {
                        container.addView(adView);
                    }
                    feedListener.onRendered(width, height, isExpress);
                    dispatchFeedStatus(feedListener, newEvent(GroMoreAdType.FEED, GroMoreAdStatus.RENDER_SUCCESS, activeSlotId)
                            .setMessage("width=" + width + ", height=" + height + ", express=" + isExpress)
                            .build());
                }
            });
            feedAd.render();
            return true;
        }

        public void destroy() {
            if (feedAd != null) {
                feedAd.destroy();
            }
            feedAd = null;
            activeSlotId = null;
        }
    }

    public static final class DrawAd {

        private TTDrawFeedAd drawAd;
        private GroMoreDrawListener drawListener = new GroMoreDrawListener();
        private String activeSlotId;

        public void load(Activity activity) {
            load(activity, null, null);
        }

        public void load(Activity activity, GroMoreDrawListener listener) {
            load(activity, null, listener);
        }

        public void load(Activity activity, DrawRequest request, GroMoreDrawListener listener) {
            if (activity == null) {
                throw new IllegalArgumentException("activity == null");
            }
            drawListener = listener != null ? listener : new GroMoreDrawListener();
            destroy();

            DrawRequest resolvedRequest = request != null ? request : new DrawRequest.Builder().build();

            final String resolvedSlotId;
            try {
                GroMoreSdk.ensureAdsEnabled();
                GroMoreInternal.ensureSdkReady();
                resolvedSlotId = GroMoreInternal.resolveSlotId(
                        resolvedRequest.getSlotId(),
                        GroMoreSdk.getSlotConfig().getDrawCodeId(),
                        "Draw"
                );
            } catch (IllegalStateException error) {
                drawListener.onError(-1, error.getMessage());
                dispatchDrawStatus(drawListener, newEvent(GroMoreAdType.DRAW, GroMoreAdStatus.ERROR, resolvedRequest.getSlotId())
                        .setCode(-1)
                        .setMessage(error.getMessage())
                        .build());
                return;
            }
            activeSlotId = resolvedSlotId;

            int widthPx;
            if (resolvedRequest.getWidthDp() > 0) {
                widthPx = GroMoreInternal.dpToPx(activity, resolvedRequest.getWidthDp());
            } else {
                int screenWidthPx = GroMoreInternal.screenWidthPx(activity);
                int maxCardWidthPx = screenWidthPx - GroMoreInternal.dpToPx(activity, 48);
                widthPx = Math.min(screenWidthPx, Math.max(maxCardWidthPx, GroMoreInternal.dpToPx(activity, 280)));
            }

            int heightPx;
            if (resolvedRequest.getHeightDp() > 0) {
                heightPx = GroMoreInternal.dpToPx(activity, resolvedRequest.getHeightDp());
            } else {
                int screenHeightPx = GroMoreInternal.screenHeightPx(activity);
                int preferredHeightPx = GroMoreInternal.dpToPx(activity, 400);
                int maxCardHeightPx = screenHeightPx - GroMoreInternal.dpToPx(activity, 220);
                if (maxCardHeightPx <= 0) {
                    maxCardHeightPx = Math.min(screenHeightPx, preferredHeightPx);
                }
                heightPx = Math.min(preferredHeightPx, maxCardHeightPx);
            }

            int widthDp = GroMoreInternal.pxToDp(activity, widthPx);
            int heightDp = GroMoreInternal.pxToDp(activity, heightPx);

            AdSlot adSlot = new AdSlot.Builder()
                    .setCodeId(resolvedSlotId)
                    .setExpressViewAcceptedSize(widthPx, 0)
                    .setAdCount(resolvedRequest.getAdCount())
                    .setMediationAdSlot(new MediationAdSlot.Builder().setMuted(resolvedRequest.isMuted()).build())
                    .build();

            dispatchDrawStatus(drawListener, newEvent(GroMoreAdType.DRAW, GroMoreAdStatus.LOAD_START, resolvedSlotId).build());
            GroMoreSdk.createAdNative(activity).loadDrawFeedAd(adSlot, new TTAdNative.DrawFeedAdListener() {
                @Override
                public void onError(int code, String message) {
                    String safeMessage = GroMoreInternal.sanitizeMessage(message, "Draw load failed.");
                    drawListener.onError(code, safeMessage);
                    dispatchDrawStatus(drawListener, newEvent(GroMoreAdType.DRAW, GroMoreAdStatus.ERROR, resolvedSlotId)
                            .setCode(code)
                            .setMessage(safeMessage)
                            .build());
                }

                @Override
                public void onDrawFeedAdLoad(List<TTDrawFeedAd> ads) {
                    if (ads == null || ads.isEmpty()) {
                        drawListener.onError(-1, "Draw load returned no ad.");
                        dispatchDrawStatus(drawListener, newEvent(GroMoreAdType.DRAW, GroMoreAdStatus.ERROR, resolvedSlotId)
                                .setCode(-1)
                                .setMessage("Draw load returned no ad.")
                                .build());
                        return;
                    }
                    drawAd = ads.get(0);
                    drawListener.onLoaded();
                    dispatchDrawStatus(drawListener, newEvent(GroMoreAdType.DRAW, GroMoreAdStatus.LOAD_SUCCESS, resolvedSlotId).build());
                }
            });
        }

        public boolean show(Activity activity, ViewGroup container) {
            if (activity == null) {
                throw new IllegalArgumentException("activity == null");
            }
            if (container == null) {
                throw new IllegalArgumentException("container == null");
            }
            if (drawAd == null) {
                drawListener.onError(-1, "Draw ad is not ready.");
                dispatchDrawStatus(drawListener, newEvent(GroMoreAdType.DRAW, GroMoreAdStatus.ERROR, activeSlotId)
                        .setCode(-1)
                        .setMessage("Draw ad is not ready.")
                        .build());
                return false;
            }

            drawAd.setDislikeCallback(activity, new TTAdDislike.DislikeInteractionCallback() {
                @Override
                public void onShow() {
                }

                @Override
                public void onSelected(int position, String value, boolean enforce) {
                    container.removeAllViews();
                    drawListener.onClosed(value);
                    dispatchDrawStatus(drawListener, newEvent(GroMoreAdType.DRAW, GroMoreAdStatus.CLOSED, activeSlotId)
                            .setCode(position)
                            .setMessage(value)
                            .build());
                }

                @Override
                public void onCancel() {
                }
            });

            drawAd.setExpressRenderListener(new MediationExpressRenderListener() {
                @Override
                public void onRenderFail(View view, String message, int code) {
                    String safeMessage = GroMoreInternal.sanitizeMessage(message, "Draw render failed.");
                    drawListener.onError(code, safeMessage);
                    dispatchDrawStatus(drawListener, newEvent(GroMoreAdType.DRAW, GroMoreAdStatus.ERROR, activeSlotId)
                            .setCode(code)
                            .setMessage(safeMessage)
                            .build());
                }

                @Override
                public void onAdClick() {
                    drawListener.onClicked();
                    dispatchDrawStatus(drawListener, newEvent(GroMoreAdType.DRAW, GroMoreAdStatus.CLICKED, activeSlotId).build());
                }

                @Override
                public void onAdShow() {
                    drawListener.onShown();
                    dispatchDrawStatus(drawListener, newEvent(GroMoreAdType.DRAW, GroMoreAdStatus.SHOWN, activeSlotId).build());
                }

                @Override
                public void onRenderSuccess(View view, float width, float height, boolean isExpress) {
                    View adView = view != null ? view : drawAd.getAdView();
                    if (adView == null) {
                        drawListener.onError(-1, "Draw view is null.");
                        dispatchDrawStatus(drawListener, newEvent(GroMoreAdType.DRAW, GroMoreAdStatus.ERROR, activeSlotId)
                                .setCode(-1)
                                .setMessage("Draw view is null.")
                                .build());
                        return;
                    }
//                    if (adView.getParent() instanceof ViewGroup) {
//                        ((ViewGroup) adView.getParent()).removeView(adView);
//                    }
                    container.removeAllViews();
                    if (container instanceof FrameLayout) {
                        FrameLayout.LayoutParams layoutParams;
                        ViewGroup.LayoutParams sourceLayoutParams = adView.getLayoutParams();
                        if (sourceLayoutParams instanceof FrameLayout.LayoutParams) {
                            layoutParams = new FrameLayout.LayoutParams((FrameLayout.LayoutParams) sourceLayoutParams);
                        } else if (sourceLayoutParams != null) {
                            layoutParams = new FrameLayout.LayoutParams(sourceLayoutParams.width, sourceLayoutParams.height);
                        } else {
                            layoutParams = new FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.WRAP_CONTENT,
                                    ViewGroup.LayoutParams.WRAP_CONTENT
                            );
                        }
                        layoutParams.gravity = Gravity.CENTER;
                        container.addView(adView, layoutParams);
                    } else {
                        container.addView(adView);
                    }
                    drawListener.onRendered(width, height);
                    dispatchDrawStatus(drawListener, newEvent(GroMoreAdType.DRAW, GroMoreAdStatus.RENDER_SUCCESS, activeSlotId)
                            .setMessage("width=" + width + ", height=" + height + ", express=" + isExpress)
                            .build());
                }
            });
            drawAd.render();
            return true;
        }

        public void destroy() {
            if (drawAd != null) {
                drawAd.destroy();
            }
            drawAd = null;
            activeSlotId = null;
        }
    }

}


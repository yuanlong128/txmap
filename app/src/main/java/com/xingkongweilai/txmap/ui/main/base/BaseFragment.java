package com.xingkongweilai.txmap.ui.main.base;

import android.util.Log;

import androidx.fragment.app.Fragment;


import com.xingkongweilai.ads.gromore.GroMoreAdEvent;
import com.xingkongweilai.ads.gromore.GroMoreFullScreenListener;
import com.xingkongweilai.ads.gromore.GroMoreSdk;

import org.json.JSONException;
import org.json.JSONObject;

public class BaseFragment extends Fragment {

    private static final String TAG = "BaseFragment";
    private static final String AD_SCENE_FULL_SCREEN = "base_fragment_full_screen";

    private GroMoreSdk.AdHandle fullScreenAdHandle;
    private boolean hasRequestedFullScreenAdThisVisibleSession;

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (hidden) {
            endVisibleSession();
        } else if (isResumed()) {
            startVisibleSessionIfNeeded();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!isHidden()) {
            startVisibleSessionIfNeeded();
        }
    }

    @Override
    public void onStop() {
        if (shouldClearOnStop()) {
            clearFullScreenAdState();
        }
        super.onStop();
    }

    @Override
    public void onDestroyView() {
        endVisibleSession();
        super.onDestroyView();
    }

    protected boolean shouldShowFullScreenAd() {
        return true;
    }

    protected String getFullScreenAdScene() {
        return AD_SCENE_FULL_SCREEN;
    }

    private void startVisibleSessionIfNeeded() {
        if (!shouldShowFullScreenAd()) {
            hasRequestedFullScreenAdThisVisibleSession = false;
            clearFullScreenAdState();
            return;
        }
        if (hasRequestedFullScreenAdThisVisibleSession) {
            return;
        }
        hasRequestedFullScreenAdThisVisibleSession = true;
        requestFullAd();
    }

    private void endVisibleSession() {
        hasRequestedFullScreenAdThisVisibleSession = false;
        clearFullScreenAdState();
    }

    private void requestFullAd() {
        if (!shouldShowFullScreenAd() || !canRequestFullAd()) {
            clearFullScreenAdState();
            return;
        }

        destroyFullScreenAdOnly();
        fullScreenAdHandle = GroMoreSdk.showFullScreenAd(requireActivity(), new GroMoreFullScreenListener() {
            @Override
            public void onShown() {
                Log.d(TAG, "Full screen ad shown");
            }

            @Override
            public void onClosed() {
                clearFullScreenAdState();
            }

            @Override
            public void onSkippedVideo() {
                clearFullScreenAdState();
            }

            @Override
            public void onError(int code, String message) {
                Log.d(TAG, "Full screen ad error: " + message);
                clearFullScreenAdState();
            }

            @Override
            public void onStatusChanged(GroMoreAdEvent event) {
                Log.d(TAG, "Full screen ad status: " + event.getStatus());
                reportAdEventExample(getFullScreenAdScene(), event);
            }
        });
    }

    private void reportAdEventExample(String adScene, GroMoreAdEvent event) {
        if (event == null) {
            return;
        }

        try {
            JSONObject payload = new JSONObject();
            payload.put("scene", adScene);
            payload.put("adType", event.getAdType().name());
            payload.put("status", event.getStatus().name());
            payload.put("slotId", event.getSlotId());
            payload.put("code", event.getCode());
            payload.put("message", event.getMessage());
            payload.put("revenueImpact", event.getRevenueImpact().name());
            payload.put("rewardValid", event.isRewardValid());
            payload.put("rewardAmount", event.getRewardAmount());
            payload.put("rewardName", event.getRewardName());
            payload.put("rewardType", event.getRewardType());
            payload.put("eventTimeMillis", event.getEventTimeMillis());

            Log.d(TAG, "report payload = " + payload);

            // TODO: 把这里替换成你的后端接口，例如：
            // AdReportApi.report(payload.toString());
            // 或者 repository.reportAdEvent(payload);
        } catch (JSONException error) {
            Log.e(TAG, "build ad report payload failed", error);
        }
    }

    private boolean canRequestFullAd() {
        return isAdded()
                && getActivity() != null
                && getView() != null
                && isResumed()
                && !isHidden();
    }

    private boolean shouldClearOnStop() {
        return isRemoving()
                || isHidden()
                || requireActivity().isFinishing()
                || requireActivity().isDestroyed();
    }

    @Override
    public void onPause() {
        super.onPause();
        destroyFullScreenAdOnly();
    }

    private void clearFullScreenAdState() {
        destroyFullScreenAdOnly();
    }

    private void destroyFullScreenAdOnly() {
        if (fullScreenAdHandle != null) {
            fullScreenAdHandle.destroy();
            fullScreenAdHandle = null;
        }
    }
}
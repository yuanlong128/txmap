package com.example.gromoreads;

import android.os.Bundle;

public class GroMoreRewardListener {

    public void onLoaded() {
    }

    public void onCached() {
    }

    public void onShown() {
    }

    public void onClicked() {
    }

    public void onClosed() {
    }

    public void onVideoComplete() {
    }

    public void onVideoError() {
    }

    public void onRewardVerify(
            boolean rewardVerify,
            int amount,
            String rewardName,
            int errorCode,
            String errorMessage
    ) {
    }

    public void onRewardArrived(boolean rewardValid, int rewardType, Bundle extraInfo) {
    }

    public void onSkippedVideo() {
    }

    public void onError(int code, String message) {
    }

    public void onStatusChanged(GroMoreAdEvent event) {
    }
}

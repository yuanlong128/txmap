package com.example.gromoreads;

import android.util.Log;

public class GroMoreFullScreenListener {

    public void onLoaded() {
        Log.d("GroMore", "onLoaded");
    }

    public void onCached() {
        Log.d("GroMore", "onCached");
    }

    public void onShown() {
        Log.d("GroMore", "onShown");
    }

    public void onClicked() {
        Log.d("GroMore", "onClicked");
    }

    public void onClosed() {
        Log.d("GroMore", "onClosed");
    }

    public void onVideoComplete() {
        Log.d("GroMore", "onVideoComplete");
    }

    public void onSkippedVideo() {
        Log.d("GroMore", "onSkippedVideo");
    }

    public void onError(int code, String message) {
        Log.d("GroMore", "onError: code=" + code + ", message=" + message);
    }

    public void onStatusChanged(GroMoreAdEvent event) {
        Log.d("GroMore", "onStatusChanged: event=" + event);
    }
}

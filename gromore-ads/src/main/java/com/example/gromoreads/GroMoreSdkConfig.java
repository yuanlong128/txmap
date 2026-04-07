package com.example.gromoreads;

public final class GroMoreSdkConfig {

    private final String appId;
    private final String appName;
    private final boolean adsEnabled;
    private final boolean debug;
    private final boolean useMediation;
    private final int splashTimeoutMillis;
    private final GroMoreSlotConfig slotConfig;
    private final GroMoreAdReporter adReporter;

    private GroMoreSdkConfig(Builder builder) {
        this.appId = builder.appId;
        this.appName = builder.appName;
        this.adsEnabled = builder.adsEnabled;
        this.debug = builder.debug;
        this.useMediation = builder.useMediation;
        this.splashTimeoutMillis = builder.splashTimeoutMillis;
        this.slotConfig = builder.slotConfig;
        this.adReporter = builder.adReporter;
    }

    public String getAppId() {
        return appId;
    }

    public String getAppName() {
        return appName;
    }

    public boolean isAdsEnabled() {
        return adsEnabled;
    }

    public boolean isDebug() {
        return debug;
    }

    public boolean isUseMediation() {
        return useMediation;
    }

    public int getSplashTimeoutMillis() {
        return splashTimeoutMillis;
    }

    public GroMoreSlotConfig getSlotConfig() {
        return slotConfig;
    }

    public GroMoreAdReporter getAdReporter() {
        return adReporter;
    }

    public static final class Builder {

        private final String appId;
        private final String appName;
        private boolean adsEnabled = true;
        private boolean debug;
        private boolean useMediation = true;
        private int splashTimeoutMillis = 5000;
        private GroMoreSlotConfig slotConfig = new GroMoreSlotConfig.Builder().build();
        private GroMoreAdReporter adReporter;

        public Builder(String appId, String appName) {
            this.appId = appId;
            this.appName = appName;
        }

        public Builder setAdsEnabled(boolean adsEnabled) {
            this.adsEnabled = adsEnabled;
            return this;
        }

        public Builder setDebug(boolean debug) {
            this.debug = debug;
            return this;
        }

        public Builder setUseMediation(boolean useMediation) {
            this.useMediation = useMediation;
            return this;
        }

        public Builder setSplashTimeoutMillis(int splashTimeoutMillis) {
            if (splashTimeoutMillis > 0) {
                this.splashTimeoutMillis = splashTimeoutMillis;
            }
            return this;
        }

        public Builder setSlotConfig(GroMoreSlotConfig slotConfig) {
            if (slotConfig != null) {
                this.slotConfig = slotConfig;
            }
            return this;
        }

        public Builder setAdReporter(GroMoreAdReporter adReporter) {
            this.adReporter = adReporter;
            return this;
        }

        public GroMoreSdkConfig build() {
            return new GroMoreSdkConfig(this);
        }
    }
}
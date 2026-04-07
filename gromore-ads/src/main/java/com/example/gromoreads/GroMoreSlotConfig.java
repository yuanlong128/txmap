package com.example.gromoreads;

public final class GroMoreSlotConfig {

    private final String splashCodeId;
    private final String rewardCodeId;
    private final String feedCodeId;
    private final String drawCodeId;
    private final String fullScreenCodeId;
    private final String bannerCodeId;

    private GroMoreSlotConfig(Builder builder) {
        this.splashCodeId = builder.splashCodeId;
        this.rewardCodeId = builder.rewardCodeId;
        this.feedCodeId = builder.feedCodeId;
        this.drawCodeId = builder.drawCodeId;
        this.fullScreenCodeId = builder.fullScreenCodeId;
        this.bannerCodeId = builder.bannerCodeId;
    }

    public String getSplashCodeId() {
        return splashCodeId;
    }

    public String getRewardCodeId() {
        return rewardCodeId;
    }

    public String getFeedCodeId() {
        return feedCodeId;
    }

    public String getDrawCodeId() {
        return drawCodeId;
    }

    public String getFullScreenCodeId() {
        return fullScreenCodeId;
    }

    public String getBannerCodeId() {
        return bannerCodeId;
    }

    public static final class Builder {

        private String splashCodeId;
        private String rewardCodeId;
        private String feedCodeId;
        private String drawCodeId;
        private String fullScreenCodeId;
        private String bannerCodeId;

        public Builder setSplashCodeId(String splashCodeId) {
            this.splashCodeId = splashCodeId;
            return this;
        }

        public Builder setRewardCodeId(String rewardCodeId) {
            this.rewardCodeId = rewardCodeId;
            return this;
        }

        public Builder setFeedCodeId(String feedCodeId) {
            this.feedCodeId = feedCodeId;
            return this;
        }

        public Builder setDrawCodeId(String drawCodeId) {
            this.drawCodeId = drawCodeId;
            return this;
        }

        public Builder setFullScreenCodeId(String fullScreenCodeId) {
            this.fullScreenCodeId = fullScreenCodeId;
            return this;
        }

        public Builder setBannerCodeId(String bannerCodeId) {
            this.bannerCodeId = bannerCodeId;
            return this;
        }

        public GroMoreSlotConfig build() {
            return new GroMoreSlotConfig(this);
        }
    }
}
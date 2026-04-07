package com.example.gromoreads;

import android.os.Bundle;

public final class GroMoreAdEvent {

    private final GroMoreAdType adType;
    private final GroMoreAdStatus status;
    private final GroMoreRevenueImpact revenueImpact;
    private final String slotId;
    private final int code;
    private final String message;
    private final boolean rewardValid;
    private final int rewardAmount;
    private final String rewardName;
    private final int rewardType;
    private final Bundle extraInfo;
    private final long eventTimeMillis;

    private GroMoreAdEvent(Builder builder) {
        this.adType = builder.adType;
        this.status = builder.status;
        this.revenueImpact = builder.revenueImpact;
        this.slotId = builder.slotId;
        this.code = builder.code;
        this.message = builder.message;
        this.rewardValid = builder.rewardValid;
        this.rewardAmount = builder.rewardAmount;
        this.rewardName = builder.rewardName;
        this.rewardType = builder.rewardType;
        this.extraInfo = builder.extraInfo;
        this.eventTimeMillis = builder.eventTimeMillis;
    }

    public GroMoreAdType getAdType() {
        return adType;
    }

    public GroMoreAdStatus getStatus() {
        return status;
    }

    public GroMoreRevenueImpact getRevenueImpact() {
        return revenueImpact;
    }

    public String getSlotId() {
        return slotId;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public boolean isRewardValid() {
        return rewardValid;
    }

    public int getRewardAmount() {
        return rewardAmount;
    }

    public String getRewardName() {
        return rewardName;
    }

    public int getRewardType() {
        return rewardType;
    }

    public Bundle getExtraInfo() {
        return extraInfo;
    }

    public long getEventTimeMillis() {
        return eventTimeMillis;
    }

    public boolean isPositiveRevenueSignal() {
        return revenueImpact == GroMoreRevenueImpact.POSITIVE_SIGNAL
                || revenueImpact == GroMoreRevenueImpact.CONFIRMED_REWARD;
    }

    public boolean isNegativeRevenueSignal() {
        return revenueImpact == GroMoreRevenueImpact.NEGATIVE_SIGNAL;
    }

    public static final class Builder {

        private final GroMoreAdType adType;
        private final GroMoreAdStatus status;
        private GroMoreRevenueImpact revenueImpact = GroMoreRevenueImpact.UNKNOWN;
        private String slotId;
        private int code;
        private String message;
        private boolean rewardValid;
        private int rewardAmount;
        private String rewardName;
        private int rewardType;
        private Bundle extraInfo;
        private long eventTimeMillis = System.currentTimeMillis();

        public Builder(GroMoreAdType adType, GroMoreAdStatus status) {
            this.adType = adType;
            this.status = status;
        }

        public Builder setRevenueImpact(GroMoreRevenueImpact revenueImpact) {
            if (revenueImpact != null) {
                this.revenueImpact = revenueImpact;
            }
            return this;
        }

        public Builder setSlotId(String slotId) {
            this.slotId = slotId;
            return this;
        }

        public Builder setCode(int code) {
            this.code = code;
            return this;
        }

        public Builder setMessage(String message) {
            this.message = message;
            return this;
        }

        public Builder setRewardValid(boolean rewardValid) {
            this.rewardValid = rewardValid;
            return this;
        }

        public Builder setRewardAmount(int rewardAmount) {
            this.rewardAmount = rewardAmount;
            return this;
        }

        public Builder setRewardName(String rewardName) {
            this.rewardName = rewardName;
            return this;
        }

        public Builder setRewardType(int rewardType) {
            this.rewardType = rewardType;
            return this;
        }

        public Builder setExtraInfo(Bundle extraInfo) {
            this.extraInfo = extraInfo;
            return this;
        }

        public Builder setEventTimeMillis(long eventTimeMillis) {
            this.eventTimeMillis = eventTimeMillis;
            return this;
        }

        public GroMoreAdEvent build() {
            return new GroMoreAdEvent(this);
        }
    }
}

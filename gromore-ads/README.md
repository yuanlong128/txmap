# gromore-ads

这是一个对 GroMore Android SDK 的轻量封装模块，目标是把广告初始化、加载、展示、事件监听和后续上报能力统一收口到 SDK 中，业务层尽量只保留场景调用。

## 环境要求

- `minSdk 24`
- 当前聚合依赖：`com.pangle_beta.cn:mediation-sdk:7.4.1.4`

## 集成方式

当前工程直接以模块方式接入：

```kotlin
implementation(project(":gromore-ads"))
```

## 初始化建议

推荐采用“两段式初始化”：

1. 在 `Application` 中调用 `GroMoreSdk.preInitialize(...)`
2. 用户同意隐私协议后，由 SDK 在广告场景内部自动完成 `start`
3. 业务层不再手动写 `isReady / start / load / show`

### Application 示例

```java
private static final boolean ADS_ENABLED = true;

GroMoreSlotConfig slotConfig = new GroMoreSlotConfig.Builder()
        .setSplashCodeId("YOUR_SPLASH_CODE_ID")
        .setRewardCodeId("YOUR_REWARD_CODE_ID")
        .setFeedCodeId("YOUR_FEED_CODE_ID")
        .setDrawCodeId("YOUR_DRAW_CODE_ID")
        .setFullScreenCodeId("YOUR_FULL_SCREEN_CODE_ID")
        .setBannerCodeId("YOUR_BANNER_CODE_ID")
        .build();

GroMoreSdkConfig sdkConfig = new GroMoreSdkConfig.Builder("YOUR_APP_ID", "你的应用名称")
        .setAdsEnabled(ADS_ENABLED)
        .setDebug(BuildConfig.DEBUG)
        .setSlotConfig(slotConfig)
        .setAdReporter(new GroMoreAdReporter() {
            @Override
            public void onReport(GroMoreAdEvent event) {
                // 这里统一做埋点、日志或后端上报
            }
        })
        .build();

GroMoreSdk.preInitialize(this, sdkConfig);
```

### 全局广告开关

当 `setAdsEnabled(false)` 时：

- SDK 不会初始化广告能力
- 所有广告请求都会统一短路
- 业务层不需要再分别关闭各个广告位

## 场景级调用

下面这些入口都会在 SDK 内部自动处理：

- `start`
- `isReady`
- `load`
- `show`
- 生命周期状态分发
- 全局事件上报

### 1. 开屏广告

普通页面如果不需要自己控制预加载时机，可以直接一行展示：

```java
GroMoreSdk.showSplashAd(this, splashContainer, new GroMoreSplashListener() {
    @Override
    public void onClosed(int closeType) {
        // 广告关闭后继续业务流程
    }

    @Override
    public void onError(int code, String message) {
        // 失败时走兜底
    }
});
```

如果像启动页一样，需要“先预加载，再配合业务进度条决定何时展示”，可以使用预加载句柄：

```java
GroMoreSdk.SplashHandle splashHandle = GroMoreSdk.preloadSplashAd(this, new GroMoreSplashListener() {
    @Override
    public void onRendered() {
        // 这里可以通知业务：广告已准备好
    }
});

// 业务准备好后再展示
splashHandle.show(splashContainer);
```

### 2. 插全屏广告

```java
GroMoreSdk.AdHandle handle = GroMoreSdk.showFullScreenAd(this, new GroMoreFullScreenListener() {
    @Override
    public void onClosed() {
        // 广告关闭
    }

    @Override
    public void onError(int code, String message) {
        // 广告失败
    }
});
```

### 3. 激励视频广告

```java
GroMoreSdk.showRewardedAd(this, new GroMoreRewardListener() {
    @Override
    public void onRewardArrived(boolean rewardValid, int rewardType, Bundle extraInfo) {
        // 奖励到账
    }
});
```

### 4. Banner 广告

```java
GroMoreSdk.showBannerAd(this, bannerContainer, new GroMoreBannerListener() {
    @Override
    public void onRendered(float width, float height) {
        // Banner 已渲染
    }
});
```

### 5. 信息流广告

```java
GroMoreSdk.FeedRequest request = new GroMoreSdk.FeedRequest.Builder()
        .setWidthDp(320)
        .setHeightDp(180)
        .build();

GroMoreSdk.showFeedAd(this, feedContainer, request, new GroMoreFeedListener() {
    @Override
    public void onRendered(float width, float height, boolean isExpress) {
        // 信息流已渲染
    }
});
```

### 6. Draw 信息流广告

```java
GroMoreSdk.DrawRequest request = new GroMoreSdk.DrawRequest.Builder()
        .setWidthDp(320)
        .setHeightDp(400)
        .build();

GroMoreSdk.showDrawAd(this, drawContainer, request, new GroMoreDrawListener() {
    @Override
    public void onRendered(float width, float height) {
        // Draw 已渲染
    }
});
```

## 事件与上报

SDK 内部会继续分发完整广告生命周期事件，统一事件入口为：

```java
onStatusChanged(GroMoreAdEvent event)
```

核心状态包括：

- `LOAD_START`
- `LOAD_SUCCESS`
- `CACHE_SUCCESS`
- `RENDER_SUCCESS`
- `SHOWN`
- `CLICKED`
- `SKIPPED`
- `VIDEO_COMPLETED`
- `REWARD_VERIFY`
- `REWARD_ARRIVED`
- `CLOSED`
- `ERROR`

如果你需要统一上报后端，建议直接使用 `GroMoreSdkConfig.Builder.setAdReporter(...)`，这样后续新增广告位或新增状态时，不需要再去业务页面里补埋点。

## 兼容说明

旧的 `SplashAd / RewardedAd / FullScreenAd / BannerAd / FeedAd / DrawAd` 对象式调用仍然保留，可以继续用；但推荐优先切到上面的场景级入口，让业务层只保留一处调用。
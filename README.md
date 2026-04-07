# gromore-ads

`gromore-ads` 是一个 Android Library，用来对 GroMore SDK 做统一封装，向业务宿主工程暴露更简单的初始化、广告加载、广告展示和事件回调能力。

如果你的目标是把这个库交给其他 Android 项目复用，推荐优先使用“发布到 Maven 仓库”的方式接入；如果只是临时联调，也可以直接拷贝 `aar` 文件。

## 项目能力

- 统一管理 GroMore 初始化和启动流程
- 对开屏、激励视频、插屏/Banner/信息流/Draw 等广告能力做场景封装
- 降低多个业务项目重复接入广告 SDK 的成本

## 环境要求

- JDK 17
- Java 11 编译兼容
- `minSdk 24`
- `compileSdk 36`

当前库的核心信息如下：

- Namespace：`com.xingkongweilai.ads.gromore`
- Maven 坐标：`com.xingkongweilai.ads:gromore-ads:0.1.0`

## 本地构建

在项目根目录执行：

```powershell
.\gradlew.bat assembleDebug
```

如果要生成可分发给其他项目使用的 Release AAR，执行：

```powershell
.\gradlew.bat clean assembleRelease
```

生成后的产物路径：

- `build/outputs/aar/gromore-ads-debug.aar`
- `build/outputs/aar/gromore-ads-release.aar`

## 如何打包 AAR 给其他项目接入

这里有两种常用方式。

### 方式一：直接生成裸 AAR 文件

执行：

```powershell
.\gradlew.bat clean assembleRelease
```

拿到的文件就是：

```text
build/outputs/aar/gromore-ads-release.aar
```

这种方式适合：

- 临时给另一个项目快速联调
- 手工拷贝到宿主项目的 `libs` 目录

需要注意：

- `aar` 文件本身不会把三方依赖一起打进去
- 如果宿主工程直接引用这个 `aar`，还需要手动补齐 GroMore、百度、OkHttp 等依赖
- 所以如果你希望“给别人一个包就能直接依赖”，更推荐下面的 Maven 发布方式

### 方式二：发布到本地 Maven 仓库后再接入，推荐

执行：

```powershell
.\gradlew.bat publishReleasePublicationToProjectRepoRepository
```

发布完成后，仓库目录在：

```text
build/repo
```

其中 Release AAR 的实际路径类似：

```text
build/repo/com/xingkongweilai/ads/gromore-ads/0.1.0/gromore-ads-0.1.0.aar
```

这一方式的优势是：

- 会同时生成 `.pom` 和 `.module` 元数据
- 其他项目通过 Gradle 依赖时，可以自动解析当前库声明的三方依赖
- 比直接塞一个裸 `aar` 更适合长期复用

如果你希望发布到当前电脑的 Maven 本地仓库，也可以执行：

```powershell
.\gradlew.bat publishToMavenLocal
```

## 在其他项目中接入

### 方案 A：依赖本地 Maven 仓库，推荐

先在宿主工程的 `settings.gradle.kts` 中增加仓库：

```kotlin
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven(url = "https://artifact.bytedance.com/repository/pangle")
        mavenCentral()
        maven(url = uri("D:/projects/gromore-ads/build/repo"))
    }
}
```

然后在宿主模块的 `build.gradle.kts` 中添加依赖：

```kotlin
dependencies {
    implementation("com.xingkongweilai.ads:gromore-ads:0.1.0")
}
```

如果你使用的是 `publishToMavenLocal`，则把仓库改成：

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        maven(url = "https://artifact.bytedance.com/repository/pangle")
        mavenCentral()
        mavenLocal()
    }
}
```

### 方案 B：直接拷贝 AAR 到宿主工程

1. 执行 `.\gradlew.bat clean assembleRelease`
2. 把 `build/outputs/aar/gromore-ads-release.aar` 复制到宿主工程模块的 `libs` 目录，例如 `app/libs/`
3. 在宿主模块的 `build.gradle.kts` 中添加依赖

示例：

```kotlin
dependencies {
    implementation(files("libs/gromore-ads-release.aar"))

    // 直接引用裸 AAR 时，必须把当前库依赖的三方 SDK 一并补上
    implementation("com.pangle_beta.cn:mediation-sdk:7.4.1.4")
    implementation("com.baidu:mobads:9.42.2")
    implementation("com.pangle_beta.cn:mediation-baidu-adapter:9.423.3")
    implementation("com.squareup.okhttp3:okhttp:3.12.1")
}
```

同时，宿主工程仍然需要能解析这些三方依赖，所以 `settings.gradle.kts` 里至少要保留：

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        maven(url = "https://artifact.bytedance.com/repository/pangle")
        mavenCentral()
    }
}
```

适用场景：

- 只想快速验证库是否能跑通
- 暂时不想维护本地 Maven 仓库

缺点：

- 三方依赖需要手动维护
- 版本升级时容易漏改
- 不适合长期分发

### 方案 C：以源码模块形式接入

如果两个项目都在本地开发，也可以直接把本仓库作为模块引入。

宿主工程 `settings.gradle.kts`：

```kotlin
include(":gromore-ads")
project(":gromore-ads").projectDir = file("../gromore-ads")
```

宿主模块 `build.gradle.kts`：

```kotlin
dependencies {
    implementation(project(":gromore-ads"))
}
```

这种方式适合联调，不适合作为最终分发方案。

## 宿主工程接入前提

无论你选择哪种接入方式，宿主工程都建议满足以下条件：

- `minSdk >= 24`
- 建议 `compileSdk >= 36`
- 能访问 `google()`、`mavenCentral()` 和穿山甲仓库

宿主工程仓库配置示例：

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        maven(url = "https://artifact.bytedance.com/repository/pangle")
        mavenCentral()
    }
}
```

## 使用文档

### 1. 初始化 SDK

推荐在宿主工程的 `Application` 中尽早初始化。

- `GroMoreSdk.preInitialize(...)`：只调用 `TTAdSdk.init(...)`，适合放在用户同意隐私政策之前
- `GroMoreSdk.start(...)`：调用 `TTAdSdk.start(...)`，应放在用户同意隐私政策之后
- `GroMoreSdk.initialize(...)`：等价于 `preInitialize(...) + start(...)`，只适合已经拿到隐私同意之后使用

如果你的 App 需要“先展示隐私协议，用户同意后再正式启动广告 SDK”，推荐按下面的方式接入。

#### 方式一：隐私同意前预初始化，同意后再 start，推荐

`Application` 中先做预初始化：

```java
public final class DemoApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        GroMoreSlotConfig slotConfig = new GroMoreSlotConfig.Builder()
                .setSplashCodeId("YOUR_SPLASH_CODE_ID")
                .setRewardCodeId("YOUR_REWARD_CODE_ID")
                .setFeedCodeId("YOUR_FEED_CODE_ID")
                .setDrawCodeId("YOUR_DRAW_CODE_ID")
                .setFullScreenCodeId("YOUR_FULL_SCREEN_CODE_ID")
                .setBannerCodeId("YOUR_BANNER_CODE_ID")
                .build();

        GroMoreSdkConfig sdkConfig = new GroMoreSdkConfig.Builder("YOUR_APP_ID", "YOUR_APP_NAME")
                .setAdsEnabled(true)
                .setDebug(BuildConfig.DEBUG)
                .setSlotConfig(slotConfig)
                .build();

        GroMoreSdk.preInitialize(this, sdkConfig);
    }
}
```

在用户点击“同意隐私政策”后，再调用：

```java
GroMoreSdk.start(new GroMoreInitListener() {
    @Override
    public void onSuccess() {
        Log.d("GroMore", "SDK 启动成功");
    }

    @Override
    public void onFailure(int code, String message) {
        Log.e("GroMore", "SDK 启动失败: " + code + ", " + message);
    }
});
```

#### 方式二：已经拿到隐私同意时，直接 initialize

如果你能确保调用时用户已经同意隐私政策，也可以直接一次完成初始化和启动：

```java
GroMoreSdk.initialize(this, sdkConfig, new GroMoreInitListener() {
    @Override
    public void onSuccess() {
        Log.d("GroMore", "SDK 初始化成功");
    }

    @Override
    public void onFailure(int code, String message) {
        Log.e("GroMore", "SDK 初始化失败: " + code + ", " + message);
    }
});
```

### 2. 简单使用流程

最常见的接入顺序如下：

1. 在 `Application` 里调用 `GroMoreSdk.preInitialize(...)`
2. 用户同意隐私政策后调用 `GroMoreSdk.start(...)`
3. 在具体页面里调用 `GroMoreSdk.showXxxAd(...)`
4. 通过监听器接收加载、展示、点击、关闭、失败等事件
5. 页面销毁时按需调用返回的 `AdHandle.destroy()`

说明：

- 如果 SDK 还没完全 ready，`showXxxAd(...)` 内部会等待 SDK 就绪后再加载广告
- 由于 `showXxxAd(...)` 内部会在必要时触发 `start()`，所以在用户同意隐私政策之前不要调用广告请求或展示相关接口
- 对于 Banner、Feed、Draw 这类会长期挂在页面上的广告，建议在 `onDestroy()` 中主动销毁句柄
- 激励视频、全屏视频这类广告在关闭后通常会自行结束，但你也可以保留句柄做兜底销毁

### 3. 激励视频广告示例

下面是一个最简单的激励视频接入示例：

```java
public final class RewardActivity extends AppCompatActivity {

    private GroMoreSdk.AdHandle rewardHandle;

    private void showRewardAd() {
        rewardHandle = GroMoreSdk.showRewardedAd(this, new GroMoreRewardListener() {
            @Override
            public void onLoaded() {
                Log.d("GroMore", "激励视频加载成功");
            }

            @Override
            public void onShown() {
                Log.d("GroMore", "激励视频已展示");
            }

            @Override
            public void onRewardVerify(
                    boolean rewardVerify,
                    int amount,
                    String rewardName,
                    int errorCode,
                    String errorMessage
            ) {
                if (rewardVerify) {
                    Log.d("GroMore", "服务端奖励校验成功");
                } else {
                    Log.e("GroMore", "奖励校验失败: " + errorCode + ", " + errorMessage);
                }
            }

            @Override
            public void onRewardArrived(boolean rewardValid, int rewardType, Bundle extraInfo) {
                Log.d("GroMore", "奖励到账: " + rewardValid);
            }

            @Override
            public void onClosed() {
                Log.d("GroMore", "激励视频关闭");
            }

            @Override
            public void onError(int code, String message) {
                Log.e("GroMore", "激励视频失败: " + code + ", " + message);
            }
        });
    }

    @Override
    protected void onDestroy() {
        if (rewardHandle != null) {
            rewardHandle.destroy();
            rewardHandle = null;
        }
        super.onDestroy();
    }
}
```

如果你想临时覆盖代码位，也可以调用：

```java
GroMoreSdk.showRewardedAd(this, "YOUR_REWARD_CODE_ID", new GroMoreRewardListener() {
});
```

### 4. Banner 广告示例

Banner 需要传入一个容器 `ViewGroup` 用来承载广告 View。

```java
public final class BannerActivity extends AppCompatActivity {

    private FrameLayout bannerContainer;
    private GroMoreSdk.AdHandle bannerHandle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_banner);

        bannerContainer = findViewById(R.id.banner_container);

        bannerHandle = GroMoreSdk.showBannerAd(
                this,
                bannerContainer,
                new GroMoreSdk.BannerRequest.Builder()
                        .setSlotId("YOUR_BANNER_CODE_ID")
                        .setWidthDp(320)
                        .setHeightDp(150)
                        .build(),
                new GroMoreBannerListener() {
                    @Override
                    public void onLoaded() {
                        Log.d("GroMore", "Banner 加载成功");
                    }

                    @Override
                    public void onRendered(float width, float height) {
                        Log.d("GroMore", "Banner 渲染成功: " + width + " x " + height);
                    }

                    @Override
                    public void onShown() {
                        Log.d("GroMore", "Banner 已展示");
                    }

                    @Override
                    public void onClosed(String reason) {
                        Log.d("GroMore", "Banner 已关闭: " + reason);
                    }

                    @Override
                    public void onError(int code, String message) {
                        Log.e("GroMore", "Banner 加载失败: " + code + ", " + message);
                    }
                }
        );
    }

    @Override
    protected void onDestroy() {
        if (bannerHandle != null) {
            bannerHandle.destroy();
            bannerHandle = null;
        }
        super.onDestroy();
    }
}
```

对应布局示例：

```xml
<FrameLayout
    android:id="@+id/banner_container"
    android:layout_width="match_parent"
    android:layout_height="wrap_content" />
```

### 5. 常用接口速览

- `GroMoreSdk.showSplashAd(...)`：开屏广告
- `GroMoreSdk.showRewardedAd(...)`：激励视频
- `GroMoreSdk.showFullScreenAd(...)`：全屏视频
- `GroMoreSdk.showBannerAd(...)`：Banner
- `GroMoreSdk.showFeedAd(...)`：信息流
- `GroMoreSdk.showDrawAd(...)`：Draw 信息流

如果不传自定义代码位，默认会优先使用初始化时 `GroMoreSlotConfig` 中配置的代码位。

## 测试命令

执行单元测试：

```powershell
.\gradlew.bat testDebugUnitTest
```

## 常见问题

### 1. 宿主工程找不到穿山甲相关依赖

通常是因为没有配置下面这个仓库：

```kotlin
maven(url = "https://artifact.bytedance.com/repository/pangle")
```

### 2. 宿主工程 Manifest 合并时报 `allowBackup` 冲突

如果宿主工程同时接了百度广告，可能会出现 `allowBackup` 冲突，可以在宿主 App 的 `AndroidManifest.xml` 中显式处理：

```xml
<application
    android:allowBackup="true"
    tools:replace="android:allowBackup" />
```

### 3. 为什么我已经拷贝了 AAR，编译时还是缺类

因为裸 `aar` 只包含当前库自己的代码和资源，不会自动把它依赖的外部 SDK 一起塞进去。  
如果想让宿主工程自动解析依赖，请优先使用“发布到 Maven 仓库”的接入方式。

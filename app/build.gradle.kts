import org.gradle.kotlin.dsl.implementation

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.xingkongweilai.txmap"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.xingkongweilai.txmap"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            storeFile = file("baixi01.jks")
            storePassword = "123456"
            keyPassword = "123456"
            keyAlias = "app"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )

            signingConfig = signingConfigs.getByName("release")
        }

        debug {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        viewBinding = true
        dataBinding = true
    }
}

dependencies {
    implementation(libs.material)
    implementation("com.amap.api:navi-3dmap:latest.integration")
    implementation("com.amap.api:search:9.7.0")
    implementation("com.github.getActivity:XXPermissions:28.0")
    implementation(libs.androidx.activity)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.constraintlayout)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    //沉浸式状态栏
    implementation("com.geyifeng.immersionbar:immersionbar:3.2.2")
    implementation("com.tencent:mmkv:1.3.12")
    implementation("com.google.code.gson:gson:2.12.1")
    implementation("com.tencent.bugly:crashreport:latest.release")
    implementation("com.github.getActivity:TitleBar:10.5")
    implementation("io.github.lucksiege:pictureselector:v3.11.2")
    implementation("com.blankj:utilcodex:1.31.1")
    // Glide 图片加载引擎
    implementation("com.github.bumptech.glide:glide:4.16.0")
    implementation("com.google.android.flexbox:flexbox:3.0.0")


    implementation(files("libs/gromore-ads-release.aar"))
    implementation("com.umeng.umsdk:common:+")
    implementation("com.umeng.umsdk:asms:+")
    implementation("com.squareup.okhttp3:okhttp:3.12.1")
    implementation("com.pangle_beta.cn:mediation-sdk:7.4.1.4")
    implementation("com.baidu:mobads:9.42.2")
    implementation("com.pangle_beta.cn:mediation-baidu-adapter:9.423.3")


    implementation(project(":gromore-ads"))

}
plugins {
    id("com.android.library")
}

android {
    namespace = "com.example.gromoreads"
    compileSdk = 36

    defaultConfig {
        minSdk = 24
    }

    buildTypes {
        release {
        }
        debug {
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation("com.pangle_beta.cn:mediation-sdk:7.4.1.4")
    implementation("com.baidu:mobads:9.42.2")
    implementation("com.pangle_beta.cn:mediation-baidu-adapter:9.423.3")
}
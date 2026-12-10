plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    signingConfigs {
        create("rogSign") {
            storeFile = file("rog_hub.jks")
            storePassword = "roghub2026"
            keyAlias = "roghub"
            keyPassword = "roghub2026"
        }
    }
    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("rogSign")
        }
    }
    namespace = "com.local.profilelens"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.local.profilelens"
        minSdk = 26
        targetSdk = 34
        versionCode = 20
        versionName = "4.9.8-ROG"
    }
    buildTypes { release { isMinifyEnabled = false } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation("org.jetbrains.kotlin:kotlin-stdlib:1.9.24")
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
    implementation("com.unity3d.ads:unity-ads:4.12.5")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    implementation("com.google.android.gms:play-services-ads-identifier:18.1.0")
}

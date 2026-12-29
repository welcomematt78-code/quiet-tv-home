import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "app.quiettvhome"
    compileSdk = 35
    defaultConfig {
        applicationId = "app.quiettvhome"
        minSdk = 31
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
        // Optional TMDB read token: "tmdb.token=..." in local.properties, or the TMDB_TOKEN environment variable.
        // Neither set = no show artwork; everything else still works. The token ends up inside the APK.
        val local = Properties().apply {
            rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
        }
        val tmdbKey = (local.getProperty("tmdb.token") ?: System.getenv("TMDB_TOKEN")).orEmpty().trim()
            .replace("\\", "").replace("\"", "")
        buildConfigField("String", "TMDB_TOKEN", "\"$tmdbKey\"")
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            // Signed with your own debug key: fine for your own TV, not for a store.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.tv:tv-material:1.0.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    testImplementation("junit:junit:4.13.2")
}

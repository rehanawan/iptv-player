plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Build with JDK 21 regardless of which Java runs Gradle (also sets Kotlin's jvmTarget to 21).
kotlin {
    jvmToolchain(21)
}

android {
    namespace = "com.rehan.iptvtv"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.rehan.iptvtv"
        minSdk = 23
        targetSdk = 35
        // CI passes these for tagged releases (-PappVersionName=1.2 -PappVersionCode=<run number>);
        // local builds fall back to 1.0 / 1.
        versionCode = providers.gradleProperty("appVersionCode").map { it.toInt() }.getOrElse(1)
        versionName = providers.gradleProperty("appVersionName").getOrElse("1.0")
    }

    buildTypes {
        release {
            // R8: removes unused code and optimizes Compose, which makes a big difference on TV chips.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Signed with the debug key so the release APK can be sideloaded straight away.
            // Create your own keystore before distributing it to anyone else.
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    buildFeatures {
        compose = true
    }
    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.tv:tv-material:1.0.0")

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    val media3 = "1.5.1"
    implementation("androidx.media3:media3-exoplayer:$media3")
    implementation("androidx.media3:media3-exoplayer-hls:$media3")
    implementation("androidx.media3:media3-ui:$media3")

    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("io.coil-kt:coil-compose:2.7.0")
    // Applies the baseline profiles shipped with Compose/Media3 at install time (faster first launch & scrolling).
    implementation("androidx.profileinstaller:profileinstaller:1.3.1")
}

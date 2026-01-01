plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    id("kotlin-kapt")
}

android {
    namespace = "com.example.financemanager"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.financemanager"
        minSdk = 30
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "OCR_APP_ID", "\"121650104\"")
        buildConfigField("String", "OCR_API_KEY", "\"O43n0e2FCU2mwyTU4QucolgS\"")
        buildConfigField("String", "OCR_SECRET_KEY", "\"VMTa7sU8HtPFF9ynDPCw1Jj8RJ3xiNoy\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
        apiVersion = "2.0"
        languageVersion = "2.0"
        freeCompilerArgs += "-Xskip-prerelease-check"
    }
    buildFeatures {
        buildConfig = true
        viewBinding = true
        dataBinding = true
    }
    namespace = "com.example.financemanager"
}
kapt {
    correctErrorTypes = true
    javacOptions {
        option("-Xmaxerrs", 500)
    }
}



configurations.all {
    exclude(group = "com.google.guava", module = "listenablefuture")
    resolutionStrategy.force("com.google.guava:guava:30.1.1-android")
    resolutionStrategy.force("org.jetbrains.kotlin:kotlin-stdlib-jdk8:2.0.21")
}

dependencies {
    // 基础AndroidX（统一用libs引用）
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)

    // Lifecycle（统一用libs引用）
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.livedata.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    // Room（统一用libs引用）
    implementation(libs.androidx.room.runtime)
    kapt(libs.androidx.room.compiler)
    implementation(libs.androidx.room.ktx)
    implementation("androidx.annotation:annotation:1.7.0")
    // 网络请求
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    // 图表库
    implementation("com.github.PhilJay:MPAndroidChart:v3.1.0")

    // Excel导出
    implementation("org.apache.poi:poi:4.1.2")
    implementation("org.apache.poi:poi-ooxml:4.1.2")

    // 百度OCR
    implementation("com.baidu.aip:java-sdk:4.16.11")

    // 测试依赖
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
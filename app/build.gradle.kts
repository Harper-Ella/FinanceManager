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
    }
    buildFeatures {
        buildConfig = true
        viewBinding = true
        dataBinding = true
    }
}

dependencies {
    // 基础AndroidX依赖
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)

    // ViewModel + Lifecycle依赖
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.7.0")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")

    // Room数据库
    implementation("androidx.room:room-runtime:2.6.1")
    kapt("androidx.room:room-compiler:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")

    // 网络请求
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    // 图表库（MPAndroidChart）
    implementation("com.github.PhilJay:MPAndroidChart:v3.1.0")

    // Excel导出
    implementation("org.apache.poi:poi:4.1.2")
    implementation("org.apache.poi:poi-ooxml:4.1.2")

    // 百度OCR
    implementation("com.baidu.aip:java-sdk:4.16.11")

    // 权限处理
    implementation("com.github.permissionsdispatcher:permissionsdispatcher:4.1.0")
    kapt("com.github.permissionsdispatcher:permissionsdispatcher-processor:4.1.0")
    implementation("com.github.permissionsdispatcher:permissionsdispatcher-ktx:4.1.0")

    // 日期选择器
    implementation("com.contrarywind:Android-PickerView:4.1.9")

    // 测试依赖
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)

 
}
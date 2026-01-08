plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.kapt")
}

android {
    namespace = "com.example.financemanager"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.financemanager"
        minSdk = 30
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("boolean", "LOG_DEBUG", "true")
        buildConfigField("String", "ALIYUN_ACCESS_KEY_ID", "\"TMP.3KmMuYhLc4b8fPeBbeFzPibdCrS88pnhjCa979BdfXm5f7Pspkte3aYGUmFoxXqGSrS5WLMNZmmaXoBHDrtAxLkWRkosKo\"")
        buildConfigField("String", "ALIYUN_ACCESS_KEY_SECRET", "\"l5geXeziEjCqeObltAaSMBnGfr2lxH\"")
        multiDexEnabled = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // Release版建议移除硬编码，改为从安全存储读取
            buildConfigField("boolean", "LOG_DEBUG", "false")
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
        viewBinding = true
        dataBinding = true
        buildConfig = true
    }

    configurations.all {
        resolutionStrategy {
            force("com.google.guava:guava:32.1.3-android")
            force("org.jetbrains.kotlin:kotlin-stdlib:1.9.20")
            force("androidx.core:core-ktx:1.12.0")
            force("org.apache.commons:commons-collections4:4.4")
            force("org.apache.commons:commons-compress:1.24.0")
            force("com.squareup.okhttp3:okhttp:4.12.0")


        }
    }
}

dependencies {
    // AndroidX基础
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.11.0")
    implementation("androidx.annotation:annotation:1.7.0")
    // MultiDex依赖
    implementation("androidx.multidex:multidex:2.0.1")

    // Lifecycle
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.7.0")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.7.0")
    implementation("androidx.lifecycle:lifecycle-common-java8:2.7.0")

    // 图片处理
    implementation("com.alibaba:fastjson:2.0.48")

    // Room
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    kapt("androidx.room:room-compiler:2.6.1")

    // 网络库
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    // 第三方图表库
    implementation("com.github.PhilJay:MPAndroidChart:v3.1.0-alpha")

    // Excel导出
    implementation("org.apache.poi:poi-ooxml:5.2.5")
    implementation("org.apache.commons:commons-collections4:4.4")
    implementation("org.apache.commons:commons-compress:1.24.0")
    implementation("com.fasterxml.jackson.core:jackson-databind:2.15.2")

    // 测试依赖
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")

    // 工具类
    implementation("com.google.guava:guava:32.1.3-android")
}
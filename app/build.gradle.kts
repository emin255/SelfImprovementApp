import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.selfimprovementapp"
    compileSdk {
        version = release(36)
    }
    defaultConfig {
        android.buildFeatures.buildConfig = true
        applicationId = "com.example.selfimprovementapp"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // API KEY BURAYA
        val props = Properties()
        file("../local.properties").inputStream().use { props.load(it) }
        buildConfigField("String", "USDA_API_KEY", "\"${props["USDA_API_KEY"]}\"")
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
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
    // İnternet istekleri için
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    // Gelen veriyi (JSON) Java nesnesine çevirmek için
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
}
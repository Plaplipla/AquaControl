plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    // Se eliminó alias(libs.plugins.kotlin.android) porque AGP 9+ ya incluye Kotlin
}

val apiBaseUrl = providers.gradleProperty("aquacontrolApiBaseUrl")
    .orElse("http://10.0.2.2:8096/")  // Puerto anterior: 8080
    .get()
val medicionesApiBaseUrl = providers.gradleProperty("aquacontrolMedicionesApiBaseUrl")
    .orElse("http://10.0.2.2:8096/")  // Puerto anterior: 8080
    .get()
val climaApiBaseUrl = providers.gradleProperty("aquacontrolClimaApiBaseUrl")
    .orElse("https://api.open-meteo.com/")
    .get()

android {
    namespace = "com.example.medicioncloro"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.medicioncloro"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        buildConfigField("String", "AQUACONTROL_API_BASE_URL", "\"$apiBaseUrl\"")
        buildConfigField("String", "AQUACONTROL_MEDICIONES_API_BASE_URL", "\"$medicionesApiBaseUrl\"")
        buildConfigField("String", "AQUACONTROL_CLIMA_API_BASE_URL", "\"$climaApiBaseUrl\"")
    }

    buildTypes {
        debug {
            manifestPlaceholders["allowCleartextTraffic"] = "true"
        }
        release {
            isMinifyEnabled = false
            manifestPlaceholders["allowCleartextTraffic"] = "false"
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    // Se eliminó kotlinOptions de aquí
}

// Nueva forma de configurar el JVM Target para el Kotlin integrado de AGP 9+
kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.foundation)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.animation)

    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)

    // Room (SQLite)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // DataStore
    implementation(libs.androidx.datastore.preferences)

    // Coil
    implementation(libs.coil.compose)

    // Window Size
    implementation(libs.androidx.material3.windowsize)

    // Testing
    testImplementation(libs.junit)
    testImplementation(libs.okhttp.mockwebserver)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
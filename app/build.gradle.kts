plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.mohan.sashq"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.mohan.sashq"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
	versionName = "1.2"
    }

    // RELEASE SIGNING
    signingConfigs {
        create("release") {
            storeFile = file(
                providers.gradleProperty("SASHQ_STORE_FILE").get()
            )

            storePassword =
                providers.gradleProperty("SASHQ_STORE_PASSWORD").get()

            keyAlias =
                providers.gradleProperty("SASHQ_KEY_ALIAS").get()

            keyPassword =
                providers.gradleProperty("SASHQ_KEY_PASSWORD").get()
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    // Android
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
	// Lifecycle ViewModel
implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    // Networking
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("androidx.compose.material:material-icons-extended")
    // HTML parsing
    implementation("org.jsoup:jsoup:1.18.3")

    // Persistent storage
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // Compose
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")

    // Background scheduling
    implementation("androidx.work:work-runtime-ktx:2.10.1")

    // Debug tools
    debugImplementation("androidx.compose.ui:ui-tooling")
}
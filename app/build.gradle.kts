plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.nexacall.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.nexacall.app"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Supabase config stored in BuildConfig
        buildConfigField("String", "SUPABASE_URL", "\"https://mwdvqdrztevzeffmniii.supabase.co\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Im13ZHZxZHJ6dGV2emVmZm1uaWlpIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NzgzMjQyNjMsImV4cCI6MjA5MzkwMDI2M30.wWA-0F0JTnMn0PVXqyB7PKYWdBNlv-l4GuPHbDuccJE\"")

        // TURN server config (Issue #5 fix — required for NAT traversal)
        // Replace with your own credentials from Metered.ca, Twilio, or Xirsys
        // Free tier: https://www.metered.ca/stun-turn (provides TURN with 500GB/month free)
        buildConfigField("String", "TURN_URL", "\"turn:a.relay.metered.ca:443\"")
        buildConfigField("String", "TURN_USERNAME", "\"b0d5e25ee4ddd8090f4f4505\"")
        buildConfigField("String", "TURN_PASSWORD", "\"dJVoTFv3I/XSLONG\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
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
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    // Core Android
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.animation)

    // Navigation
    implementation(libs.androidx.navigation.compose)

    // Supabase
    implementation(platform(libs.supabase.bom))
    implementation(libs.supabase.postgrest)
    implementation(libs.supabase.auth)
    implementation(libs.supabase.realtime)
    implementation(libs.supabase.storage)
    implementation(libs.ktor.client.okhttp)

    // WebRTC
    implementation(libs.webrtc.android)

    // Image loading
    implementation(libs.coil.compose)
    implementation(libs.coil.network.ktor)

    // Serialization
    implementation(libs.kotlinx.serialization.json)

    // DataStore
    implementation(libs.androidx.datastore.preferences)

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
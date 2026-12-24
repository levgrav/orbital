plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "com.levieby.orbital"
    compileSdk = 37
    defaultConfig {
        applicationId = "com.levieby.orbital"
        minSdk = 26
        targetSdk = 36
        versionCode = 14
        versionName = "0.8.1"
    }
    buildTypes {
        release {
            isDebuggable = false
            // In-place upgrades require the original local certificate. CI never distributes APKs.
            if (providers.gradleProperty("orbitalLocalSigning").orNull == "true") {
                signingConfig = signingConfigs.getByName("debug")
            }
        }
    }
    androidResources { noCompress += "eph" }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.core:core-ktx:1.18.0")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.10.0")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    testImplementation("org.json:json:20250517")
    testImplementation("junit:junit:4.13.2")
}

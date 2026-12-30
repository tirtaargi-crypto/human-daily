plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}
// Releases are numbered from the version name: 1.2.3 becomes 10203.
val appVersion = "0.6.0"
val appVersionCode = appVersion.split('.').fold(0) { total, part -> total * 100 + part.toInt() }

// Only the release workflow has the signing key. It never lives in the repository.
val keystorePath: String = System.getenv("HULY_KEYSTORE").orEmpty()

android {
    namespace = "com.huly.app"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.huly.app"
        minSdk = 26
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersion
    }
    signingConfigs {
        if (keystorePath.isNotEmpty()) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("HULY_KEYSTORE_PASSWORD")
                keyAlias = "huly"
                keyPassword = System.getenv("HULY_KEYSTORE_PASSWORD")
            }
        }
    }
    buildTypes {
        release {
            // Shrinking stays off until a shrunk build has been tested on a phone.
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
        }
    }
    lint { checkReleaseBuilds = false }
    buildFeatures { compose = true; buildConfig = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_21; targetCompatibility = JavaVersion.VERSION_21 }
}
kotlin { jvmToolchain(21) }
dependencies {
    implementation(project(":data"))
    implementation(project(":designsystem"))
    implementation(project(":navigation"))
    implementation(project(":feature:home"))
    implementation(project(":feature:modules"))
    implementation(project(":feature:insights"))
    implementation(project(":feature:profile"))
    implementation(project(":feature:islamic"))
    implementation(project(":feature:finance"))
    implementation(project(":feature:health"))
    implementation(project(":feature:productivity"))
    implementation(project(":feature:learning"))
    implementation(project(":feature:growth"))
    implementation(libs.androidx.core)
    implementation(libs.androidx.splash)
    implementation(libs.androidx.activity)
    implementation(libs.lifecycle.compose)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.hilt)
    implementation(libs.hilt.navigation)
    ksp(libs.hilt.compiler)
}

import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// Read the TMDB API key from local.properties
val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")

if (localPropertiesFile.exists()) {
    localPropertiesFile.inputStream().use {
        localProperties.load(it)
    }
}

val tmdbApiKey = localProperties.getProperty("TMDB_API_KEY", "").trim()

android {
    namespace = "com.example.moviewatchlist"

    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.moviewatchlist"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Allow Java to access the TMDB API key
        buildConfigField("String", "TMDB_API_KEY", "\"$tmdbApiKey\"")
    }

    // Enable BuildConfig generation
    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)

    // Glide library for loading movie posters
    implementation("com.github.bumptech.glide:glide:5.0.10")

    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
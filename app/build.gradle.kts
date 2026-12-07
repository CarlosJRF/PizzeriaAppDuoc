plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.example.pizzeriaapp"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.pizzeriaapp"
        minSdk = 26 // java.time y java.util.Base64 requieren API 26+
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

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
    buildFeatures {
        compose = true
    }
}

dependencies {
    // Módulo de UI: pantallas, ViewModels y (a través de él) los módulos :datos y :utilidades
    implementation(project(":ui"))
    // setContent { } para mostrar Compose en la Activity
    implementation(libs.androidx.activity.compose)
}

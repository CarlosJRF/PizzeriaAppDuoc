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

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
    // setContent { } para mostrar Compose en cada Activity
    implementation(libs.androidx.activity.compose)
    // NotificationCompat, ServiceCompat y ContextCompat (Service, notificaciones y Broadcast Receiver)
    implementation(libs.androidx.core.ktx)
    // Compose y Material 3 para las acciones de la barra y el botón flotante de PedidosActivity
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.kotlin.test.junit)

    // Pruebas de integración de Activities, intents, Service y Content Provider (emulador o dispositivo)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.junit)
    // Espresso 3.7+: la versión que trae Compose (3.5) no funciona en Android 15+ (InputManager.getInstance)
    androidTestImplementation(libs.androidx.espresso.core)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

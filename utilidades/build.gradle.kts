import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Módulo de utilidades: Kotlin puro (sin Android), reutilizable por los módulos de datos y de UI.
plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}

dependencies {
    // Argon2id para el hash de contraseñas (API ligera de Bouncy Castle, sin registrar un Provider)
    implementation(libs.bouncycastle.bcprov)
    testImplementation(libs.kotlin.test.junit)
}

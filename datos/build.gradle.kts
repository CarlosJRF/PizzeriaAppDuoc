import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Módulo de datos (Modelo de MVVM): entidades, fuentes de datos locales, servicios de negocio y repositorios.
// Kotlin puro (sin Android).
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
    // api: quien usa :datos también ve Formato, Validaciones y ErrorNegocio
    api(project(":utilidades"))
    // Coroutines: operaciones asincrónicas de los repositorios y StateFlow de los datos observables
    api(libs.kotlinx.coroutines.core)
    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}

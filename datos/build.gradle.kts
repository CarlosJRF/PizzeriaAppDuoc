import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Módulo de datos: modelos (Cliente, Producto, Pedido), repositorios y servicios. Kotlin puro (sin Android).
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
    // Coroutines: operaciones asincrónicas (registrar clientes, realizar pedidos) y StateFlow del resumen
    api(libs.kotlinx.coroutines.core)
    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}

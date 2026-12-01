pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "PizzeriaApp"

// Estructura modular:
//  :app         -> aplicación Android (MainActivity, punto de entrada)
//  :ui          -> pantallas con Jetpack Compose, tema y ViewModel
//  :datos       -> Cliente, Producto, Pedido, repositorios y servicios (costos, validaciones, listas)
//  :utilidades  -> funciones generales: validaciones, errores de negocio, formato y seguridad
include(":app")
include(":ui")
include(":datos")
include(":utilidades")

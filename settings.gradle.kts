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
//  :app         -> aplicación Android: Activities, Service, Content Provider, Broadcast Receiver e intents
//  :ui          -> MVVM: Vista (pantallas Jetpack Compose, Material 3) y ViewModels
//  :datos       -> MVVM: Modelo (entidades, fuentes de datos locales, servicios de negocio y repositorios)
//  :utilidades  -> funciones generales: validaciones, errores de negocio, formato y seguridad
include(":app")
include(":ui")
include(":datos")
include(":utilidades")

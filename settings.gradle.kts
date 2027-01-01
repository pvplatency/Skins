pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/") { name = "Fabric" }
        maven("https://maven.kikugie.dev/releases") { name = "KikuGie Releases" }
        maven("https://maven.kikugie.dev/snapshots") { name = "KikuGie Snapshots" }
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.10.2"
}

stonecutter {
    create(rootProject) {
        versions("26.1", "26.1.1", "26.1.2", "26.2", "26.3", "26.4", "26.4.1")
        vcsVersion = "26.4.1"
    }
}

rootProject.name = "Skins"

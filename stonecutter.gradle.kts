plugins {
    id("dev.kikugie.stonecutter")
    id("net.fabricmc.fabric-loom") version "1.20-SNAPSHOT" apply false
}

stonecutter active "26.4.1"

tasks.register("chiseledBuild") {
    group = "project"
    dependsOn(subprojects.map { "${it.path}:build" })
}

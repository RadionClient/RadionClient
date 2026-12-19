pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.fabricmc.net/")
        // legacy-looming (1.8.9 / Legacy Fabric) is only published here
        maven("https://maven.legacyfabric.net/")
        maven("https://maven.kikugie.dev/releases") { name = "KikuGie Releases" }
        maven("https://maven.kikugie.dev/snapshots") { name = "KikuGie Snapshots" }
    }
}

plugins {
    // Check the latest version on https://stonecutter.kikugie.dev/blog/changes/0.10
    id("dev.kikugie.stonecutter") version "0.10"

    // Applies the correct loom variant based on the Minecraft version
    // (fabric-loom for 26.1+, fabric-loom-remap for older/obfuscated versions)
    // https://codeberg.org/KikuGie/loom-back-compat
    id("dev.kikugie.loom-back-compat") version "0.4.3"

    // Resolves missing Java toolchains automatically (e.g. JDK 8 for 1.8.9)
    // https://github.com/gradle/foojay-toolchains
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

stonecutter {
    create(rootProject) {
        // Supported Minecraft versions. Order matters only for listing.
        versions("1.8.9", "1.21.11", "26.3")
        vcsVersion = "26.3"
    }
}

rootProject.name = "radion-client"

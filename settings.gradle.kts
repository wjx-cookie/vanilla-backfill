// P1 wires the pinned Stonecutter/Modstitch toolchain and enables chiseledBuild.
// The node list here is the single source of truth; every CI matrix is derived
// from it, never hand-copied.
pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        maven("https://maven.kikugie.dev/releases")
        maven("https://maven.fabricmc.net/")
        maven("https://maven.neoforged.net/releases")
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.10.1"
}

rootProject.name = "vanilla-backfill"

stonecutter {
    create(rootProject) {
        versions("1.21.1-fabric").buildscript("build.fabric.gradle.kts")
        versions("1.21.1-neoforge").buildscript("build.neoforge.gradle.kts")
    }
}

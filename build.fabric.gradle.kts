plugins {
    id("java-library")
    id("fabric-loom") version "1.10.5"
}

val mc = project.property("mc_version") as String
val fabricLoader = project.property("fabric_loader_version") as String
val fabricApi = project.property("fabric_api_version") as String

group = providers.gradleProperty("mod_group").get()
version = providers.gradleProperty("mod_version").get()
base.archivesName = "vanilla-backfill-fabric"

java {
    toolchain.languageVersion = JavaLanguageVersion.of(21)
    withSourcesJar()
}

repositories {
    maven("https://maven.fabricmc.net/") {
        name = "Fabric"
    }
    mavenCentral()
}

loom {
    // Mixin config is shared by both loaders; no loader conditional here.
    mixin.useLegacyMixinAp = false
}

dependencies {
    minecraft("com.mojang:minecraft:$mc")
    mappings(loom.officialMojangMappings())
    modImplementation("net.fabricmc:fabric-loader:$fabricLoader")
    modImplementation("net.fabricmc.fabric-api:fabric-api:$fabricApi")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = 21
}

tasks.processResources {
    inputs.property("version", version)
    filesMatching("fabric.mod.json") {
        expand("version" to version)
    }
}

plugins {
    id("fabric-loom") version "1.10.5"
}

val mc: String = project.property("mc_version") as String
base.archivesName.set("vanilla-backfill-fabric")
version = providers.gradleProperty("mod_version").get()

repositories { maven("https://maven.fabricmc.net/") }

// Single-source common code, compiled into this jar. No shadow plugin,
// no multiloader runtime API, no source copying between loaders.
sourceSets.main {
    java.srcDir(project(":common").file("src/main/java"))
    resources.srcDir(project(":common").file("src/main/resources"))
}

dependencies {
    minecraft("com.mojang:minecraft:$mc")
    mappings(loom.officialMojangMappings())
    modImplementation("net.fabricmc:fabric-loader:${project.property("fabric_loader_version")}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${project.property("fabric_api_version")}")
}

tasks.processResources {
    inputs.property("version", version)
    filesMatching("fabric.mod.json") { expand("version" to version) }
}

plugins {
    id("net.neoforged.moddev") version "2.0.151"
}

val mc: String = project.property("mc_version") as String
base.archivesName.set("vanilla-backfill-neoforge")
version = providers.gradleProperty("mod_version").get()

// Single-source common code, compiled into this jar.
sourceSets.main {
    java.srcDir(project(":common").file("src/main/java"))
}

neoForge {
    version = project.property("neoforge_version") as String
}

tasks.processResources {
    inputs.property("version", version)
    filesMatching("META-INF/neoforge.mods.toml") { expand("version" to version) }
}

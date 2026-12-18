plugins {
    id("java-library")
    id("net.neoforged.moddev") version "2.0.151"
}

val neo = project.property("neoforge_version") as String

group = providers.gradleProperty("mod_group").get()
version = providers.gradleProperty("mod_version").get()
base.archivesName = "vanilla-backfill-neoforge"

java {
    toolchain.languageVersion = JavaLanguageVersion.of(21)
    withSourcesJar()
}

repositories {
    mavenCentral()
}

neoForge {
    version = neo
    mods {
        create(providers.gradleProperty("mod_id").get()) {
            sourceSet(sourceSets.main.get())
        }
    }
    runs {
        create("client") { client() }
        create("server") { server() }
    }
}

sourceSets.main {
    java.exclude("**/BackfillFabric.java")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = 21
}

tasks.processResources {
    inputs.property("version", version)
    filesMatching("META-INF/neoforge.mods.toml") {
        expand("version" to version)
    }
}

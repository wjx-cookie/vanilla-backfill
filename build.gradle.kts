// Root build for the 1.21.1 dual-loader mod.
// The source axis (26.4 rolling) lives in devtools/ and is never a compile branch.
plugins {
    id("java")
    id("dev.kikugie.stonecutter")
}

group = providers.gradleProperty("mod_group").get()
version = "${providers.gradleProperty("target_version").get()}-26.4.0"

java {
    toolchain.languageVersion.set(
        JavaLanguageVersion.of(providers.gradleProperty("java_version").get().toInt())
    )
    withSourcesJar()
}

repositories {
    mavenCentral()
    maven("https://maven.fabricmc.net")
    maven("https://maven.neoforged.net/releases")
    maven("https://maven.kikugie.dev/releases")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(providers.gradleProperty("java_version").get().toInt())
}

tasks.named<Jar>("jar") {
    from("LICENSE", "NOTICE")
    manifest {
        attributes["Implementation-Title"] to "vanilla-backfill"
        attributes["Implementation-Vendor"] to "wjx-cookie"
    }
}

// Root project: shared Java settings only. No Minecraft or loader plugin is
// applied at the root; each platform subproject owns its own build plugin.
subprojects {
    apply(plugin = "java-library")
    repositories {
        mavenCentral()
        maven("https://repo.spongepowered.org/maven")
    }
    // Mixin annotations are compile-time only. Fabric Loom and NeoForge
    // ModDev supply their own runtime copy; the vanilla-mode common
    // sourceset needs one to compile the shared mixin classes.
    dependencies { "compileOnly"("org.spongepowered:mixin:0.8.7") }
    extensions.configure<JavaPluginExtension> {
        toolchain.languageVersion.set(JavaLanguageVersion.of(21))
    }
    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release.set(21)
    }
}

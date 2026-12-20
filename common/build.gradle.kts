plugins {
    id("net.neoforged.moddev") version "2.0.151"
}

base.archivesName.set("vanilla-backfill-common")

// Vanilla-mode: the common project compiles against unmodified Minecraft 1.21.1
// via a NeoForm version. It sees net.minecraft.* but no loader API, which is
// the standard MultiLoader-Template common sourceset contract.
neoForge {
    neoFormVersion = project.property("neoform_version") as String
    // Applied by the NeoForm "applyDevTransforms" step so the vanilla jar
    // widens the same members the loader dev jars already widen.
    accessTransformers.from("src/main/resources/META-INF/accesstransformer.cfg")
}

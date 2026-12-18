// Loader axis only. The source axis (26.4 rolling) is data in content-defs/
// and never becomes a compile branch.
plugins {
    id("dev.kikugie.stonecutter")
}

stonecutter active "1.21.1-fabric" /* [SC] DO NOT EDIT */

stonecutter constants {
    "fabric" to any { it.endsWith("-fabric") }
    "neoforge" to any { it.endsWith("-neoforge") }
}

stonecutter registerChiseled tasks.register("chiseledBuild", stonecutter.chiseled) {
    group = "project"
    ofTask("build")
}

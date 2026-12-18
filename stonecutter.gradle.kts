// Loader axis only. Gradle task fan-out is native in Stonecutter 0.8+;
// `./gradlew build` covers every node, so no chiseled wrapper is needed. The source axis (26.4 rolling) is data in content-defs/
// and never becomes a compile branch.
plugins {
    id("dev.kikugie.stonecutter")
}

stonecutter active "1.21.1-fabric" /* [SC] DO NOT EDIT */

stonecutter parameters {
    val loader = current.project.substringAfterLast('-')
    constants {
        match(loader, "fabric", "neoforge")
    }
}

// Loader axis only. The source axis (26.4 rolling) is data in content-defs/
// and never becomes a compile branch.
plugins {
    id("dev.kikugie.stonecutter")
}

stonecutter constants {
    "fabric" to any { it.endsWith("-fabric") }
    "neoforge" to any { it.endsWith("-neoforge") }
}

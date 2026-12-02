import za.co.neroland.gradle.nerolandNode

// A MinecraftForge node (:forge:<mc>). Everything shared - ForgeGradle, JarJar, the legacy renamer, common/ source,
// Maven publishing, Neroland Core, Sentry, JEI/EMI, mods.toml tokens, runs, ecjCheck - is za.co.neroland.forge; this
// file holds what NeroDecor does differently.
plugins {
    id("za.co.neroland.forge")
}

val node = nerolandNode
val mc = node.mc

// Recipe viewers: the compat plugins compile only where the viewer is on the classpath.
if (node.prop("jei_version_$mc") == null) {
    sourceSets.main.get().java.exclude("za/co/neroland/nerodecor/compat/jei/**")
}
if (node.prop("emi_file_neoforge_$mc") == null) {
    sourceSets.main.get().java.exclude("za/co/neroland/nerodecor/compat/emi/**")
}

// NeroLink bridge for dev runs only (never compiled against or published; skipped in CI and with -PnoNeroLink).
if (!node.obfuscated && System.getenv("CI").isNullOrEmpty() && !project.hasProperty("noNeroLink")) {
    node.prop("nerolink_version")?.let { dependencies { runtimeOnly("za.co.neroland.nerolink:nerolink-forge-$mc:$it") } }
}

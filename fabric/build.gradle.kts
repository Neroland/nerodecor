import net.fabricmc.loom.api.fabricapi.FabricApiExtension
import za.co.neroland.gradle.nerolandNode

// A Fabric node (:fabric:<mc>). Everything shared - Loom (loom-remap on obfuscated lines), common/ source, Maven
// publishing, Neroland Core, Sentry, JEI/EMI, fabric.mod.json tokens, the access widener, runs, ecjCheck - is
// za.co.neroland.fabric; this file holds what NeroDecor does differently.
plugins {
    id("za.co.neroland.fabric")
}

val node = nerolandNode
val mc = node.mc

// Recipe viewers: the compat plugins compile, and fabric.mod.json names their entrypoints, only where the viewer
// is on the classpath.
val jei = node.prop("jei_version_$mc") != null
val emi = node.prop("emi_file_fabric_$mc") != null
if (!jei) {
    sourceSets.main.get().java.exclude("za/co/neroland/nerodecor/compat/jei/**")
}
if (!emi) {
    sourceSets.main.get().java.exclude("za/co/neroland/nerodecor/compat/emi/**")
}
node.tokens["viewer_entrypoints"] =
        (if (jei) ",\n    \"jei_mod_plugin\": [\"za.co.neroland.nerodecor.compat.jei.NeroDecorJeiPlugin\"]" else "") +
        (if (emi) ",\n    \"emi\": [\"za.co.neroland.nerodecor.compat.emi.NeroDecorEmiPlugin\"]" else "")

// NeroLink bridge for dev runs only (never compiled against or published; skipped in CI and with -PnoNeroLink).
// NeroLink has no 1.21.x builds, so those cells skip it.
if (!node.obfuscated && System.getenv("CI").isNullOrEmpty() && !project.hasProperty("noNeroLink")) {
    node.prop("nerolink_version")?.let { dependencies { runtimeOnly("za.co.neroland.nerolink:nerolink-fabric-$mc:$it") } }
}

// Client game test harness (Fabric API fabric-client-gametest-api-v1) - the 26.3 Fabric cell only.
// A separate `gametest` source set (fabric/src/gametest, its own fabric.mod.json) that Loom runs as a second mod in
// the `runClientGameTest` task. It is never part of sourceSets.main, so nothing here reaches the shipped jar.
// Server game tests are off so `check`/`build` never launch a game (NeoForge owns the server GameTests).
// Run: gradlew :fabric:26.3:runClientGameTest (screenshots land in
// fabric/versions/26.3/build/run/clientGameTest/screenshots).
if (mc == "26.3") {
    (project.extensions.getByName("fabricApi") as FabricApiExtension).configureTests {
        createSourceSet.set(true)
        modId.set("nerodecor_showcase")
        enableGameTests.set(false)
        enableClientGameTests.set(true)
    }
}

import za.co.neroland.gradle.nerolandNode

// A NeoForge node (:neoforge:<mc>). Everything shared - ModDevGradle, common/ source, Maven publishing, Neroland
// Core, Sentry JarJar, JEI/EMI, unit tests, neoforge.mods.toml tokens, runs, ecjCheck - is za.co.neroland.neoforge;
// this file holds what NeroDecor does differently.
//
// 26.2 note: until NeoForge 26.2 is on the public Maven, self-build the 26.2.x branch
// (`./gradlew :neoforge:publishToMavenLocal`) and set neo_version_26.2 to the version it prints.
plugins {
    id("za.co.neroland.neoforge")
}

val node = nerolandNode
val mc = node.mc
val nerolandcoreVersion = rootProject.property("nerolandcore_version").toString()

// Recipe viewers: the compat plugins compile only where the viewer is on the classpath.
if (node.prop("jei_version_$mc") == null) {
    sourceSets.main.get().java.exclude("za/co/neroland/nerodecor/compat/jei/**")
}
if (node.prop("emi_file_neoforge_$mc") == null) {
    sourceSets.main.get().java.exclude("za/co/neroland/nerodecor/compat/emi/**")
}

// NeroLink bridge for dev runs only (never compiled against or published; skipped in CI and with -PnoNeroLink).
// NeroLink has no 1.21.x builds, so those cells skip it.
if (!node.obfuscated && System.getenv("CI").isNullOrEmpty() && !project.hasProperty("noNeroLink")) {
    node.prop("nerolink_version")?.let { dependencies { runtimeOnly("za.co.neroland.nerolink:nerolink-neoforge-$mc:$it") } }
}

// Server GameTest harness - the 26.3 NeoForge cell only. A separate `gametest` source set (neoforge/src/gametest,
// its own neoforge.mods.toml, mod id nerodecor_gametest) loaded only by the gameTestServer run, so nothing in it
// reaches the shipped jar. Run: gradlew :neoforge:26.3:runGameTestServer (exits non-zero on a failed test).
if (mc == "26.3") {
    val gametest = sourceSets.maybeCreate("gametest").apply {
        compileClasspath += sourceSets.main.get().output
        runtimeClasspath += sourceSets.main.get().output
    }
    dependencies {
        // The link GameTests talk to Core's NeroLink registry directly (Core is already on the run classpath).
        "gametestCompileOnly"("za.co.neroland.nerolandcore:nerolandcore-neoforge-$mc:$nerolandcoreVersion")
    }
    neoForge {
        addModdingDependenciesTo(gametest)
        runs {
            register("gameTestServer") {
                type.set("gameTestServer")
                gameDirectory.set(file("runs/gametest"))
                systemProperty("neoforge.enabledGameTestNamespaces", "nerodecor_gametest")
            }
        }
        mods {
            register("nerodecor_gametest") {
                sourceSet(gametest)
            }
        }
    }
    // The GameTest mod loads only in the gameTestServer run; client/server dev runs load NeroDecor alone.
    neoForge.runs.configureEach {
        val run = this
        run.loadedMods.set(if (run.name == "gameTestServer")
            listOf(neoForge.mods.getByName("nerodecor"), neoForge.mods.getByName("nerodecor_gametest"))
        else
            listOf(neoForge.mods.getByName("nerodecor")))
    }
}

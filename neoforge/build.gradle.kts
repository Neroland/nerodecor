import dev.kikugie.stonecutter.build.StonecutterBuildExtension
import java.nio.charset.Charset

// neoforge: full NeoForge userdev via ModDevGradle. Shares the common module's
// source directly (single copy -> no drift).
//
// 26.2 note: until NeoForge 26.2 is on the public Maven, self-build the 26.2.x
// branch (`./gradlew :neoforge:publishToMavenLocal`) and set neo_version_26.2 to
// the version it prints — mavenLocal() below resolves it.

plugins {
    id("net.neoforged.moddev")
    id("maven-publish")
}

val stonecutter = extensions.getByType<StonecutterBuildExtension>()
fun rootProp(name: String): String = rootProject.property(name).toString()
fun prop(name: String): String? = findProperty(name)?.toString()?.takeIf { it.isNotEmpty() }

// MC version comes from the Stonecutter node (e.g. :neoforge:26.1.2), not a global property.
val mc: String = stonecutter.current.version
val neoVersion = prop("neo_version_$mc")
val jeiVersion = prop("jei_version_$mc")
val emiFile = prop("emi_file_neoforge_$mc")
// NeroLink bridge for dev runs only (never compiled against or published; skipped in CI and with -PnoNeroLink).
// NeroLink has no 1.21.x builds, so those cells skip it.
val nerolinkVersion = if (mc.startsWith("1.") || !System.getenv("CI").isNullOrEmpty() || project.hasProperty("noNeroLink")) null else prop("nerolink_version")
val nerolandcoreVersion = rootProp("nerolandcore_version")
// Minecraft range: 1.21.x cells are bounded to their API line (gradle.properties); 26.x keep [mc,).
val mcCeiling = prop("mc_ceiling_$mc")
val mcFloor = prop("mc_floor_$mc") ?: mc

// This node's projectDir is <loader>/versions/<v>; the authoritative loader source +
// templates live in the BRANCH root (neoforge/). Resolve branch-root paths via the parent.
val branchDir = project.parent!!.projectDir

// Distinct, descriptive jar name per cell (the node project is named after the MC version, so the
// default jar would be "<mc>-<version>.jar" and COLLIDE with the fabric cell of the same version).
base { archivesName = "nerodecor-neoforge-$mc" }

// Publish this cell's jar as a Maven artifact so other Nero mods can declare NeroDecor a dependency:
// `za.co.neroland.nerodecor:nerodecor-neoforge-<mc>:<version>`. Mirrors Neroland Core's publishing setup.
// `./gradlew publishToMavenLocal` installs all nine cells locally for dev. Dependency-free POM on purpose.
publishing {
    publications {
        register<MavenPublication>("mod") {
            groupId = rootProp("mod_group_id")
            artifactId = "nerodecor-neoforge-$mc"
            version = rootProp("mod_version")
            artifact(tasks.named("jar"))
        }
    }
    // Remote target so a fresh CI runner / clone (empty ~/.m2) can resolve NeroDecor — GitHub Packages
    // Maven for the NeroDecor repo. `publishToMavenLocal` still works for local dev; `publish` (or
    // publishModPublicationToGitHubPackagesRepository) pushes here. Auth: gradle props gpr.user/gpr.key,
    // else env GITHUB_ACTOR/GITHUB_TOKEN (both present in GitHub Actions). Lazy orNull means a
    // build that doesn't touch this repo (e.g. a contributor with no token) won't fail at configuration.
    // Privacy (POPIA/GDPR): publishes only build artifacts + version strings, no personal data.
    repositories {
        maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/Neroland/nerodecor")
            credentials {
                username = providers.gradleProperty("gpr.user").orElse(providers.environmentVariable("GITHUB_ACTOR")).orNull
                password = providers.gradleProperty("gpr.key").orElse(providers.environmentVariable("GITHUB_TOKEN")).orNull
            }
        }
    }
}

repositories {
    mavenLocal() // resolves a self-built NeoForge 26.2 until the official jar drops
}

// Pull in the shared common source + resources.
sourceSets.main.get().java.srcDir(rootProject.extra["commonJava"]!!)
sourceSets.main.get().resources.srcDir(rootProject.extra["commonResources"]!!)

dependencies {
    // Neroland Core — the ONLY hard dependency. Resolved from mavenLocal() locally or the
    // NerolandCoreGitHubPackages repo in CI (nerolandcore-neoforge-<mc>). Core loads BEFORE NeroDecor
    // (see neoforge.mods.toml dependency, ordering = AFTER).
    implementation("za.co.neroland.nerolandcore:nerolandcore-neoforge-$mc:$nerolandcoreVersion")

    // NeroLink bridge in the dev client/server, so the companion app can pair with a dev world and read
    // NeroDecor's link module. runtimeOnly: NeroDecor never references NeroLink classes.
    if (nerolinkVersion != null) {
        runtimeOnly("za.co.neroland.nerolink:nerolink-neoforge-$mc:$nerolinkVersion")
    }

    // Sentry SDK embedded via NeoForge JarJar so players need no extra download (JarJar dedupes if
    // another mod also ships Sentry). Adds it to the compile classpath AND the mod jar.
    "jarJar"(implementation("io.sentry:sentry:8.64.0")!!)

    // JEI (optional recipe-viewer compat; the compat/jei plugin loads only when JEI is present). The API
    // is compile-time; the full NeoForge artifact is runtime-only (dev/test) so it is never published as a
    // hard dependency. Per-MC-version via jei_version_<mc> (BlameJared maven, inherited from the root).
    if (jeiVersion != null) {
        compileOnly("mezz.jei:jei-$mc-common-api:$jeiVersion")
        compileOnly("mezz.jei:jei-$mc-neoforge-api:$jeiVersion")
        runtimeOnly("mezz.jei:jei-$mc-neoforge:$jeiVersion")
    }

    // EMI (optional recipe-viewer compat). EMI ships one jar per loader with its API inside, so compile
    // against the whole jar; it is never published as a dependency. The dev client loads it only with
    // -PwithEmi, so default runs keep the plain JEI setup.
    if (emiFile != null) {
        compileOnly("curse.maven:emi-unofficial-port-unstable-1544558:$emiFile")
        if (project.hasProperty("withEmi")) {
            runtimeOnly("curse.maven:emi-unofficial-port-unstable-1544558:$emiFile")
        }
    }
}

// The recipe-viewer plugins (common compat/jei, compat/emi) compile only where that viewer's API is on the
// classpath for this Minecraft line (the 26.x pins above); elsewhere they are left out of the jar.
if (jeiVersion == null) {
    sourceSets.main.get().java.exclude("za/co/neroland/nerodecor/compat/jei/**")
}
if (emiFile == null) {
    sourceSets.main.get().java.exclude("za/co/neroland/nerodecor/compat/emi/**")
}

// Plain-JVM unit tests (JUnit 5, no game bootstrap). The shared tests live in common/src/test/java but,
// since `common` is not a Gradle project, each NeoForge node wires the source dir itself (stonecutter.gradle.kts
// preprocesses it like main). Only the NeoForge nodes run them; `build`/`check` runs them automatically.
sourceSets.test.get().java.srcDir("${rootProject.projectDir}/common/src/test/java")

dependencies {
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.named<Test>("test") {
    useJUnitPlatform()
}

// Server GameTest harness - the 26.3 NeoForge cell only. A separate `gametest` source set (neoforge/src/gametest,
// its own neoforge.mods.toml, mod id nerodecor_gametest) loaded only by the gameTestServer run, so nothing in it
// reaches the shipped jar. Run: gradlew :neoforge:26.3:runGameTestServer (exits non-zero on a failed test).
val gameTests = mc == "26.3"
if (gameTests) {
    sourceSets.maybeCreate("gametest").apply {
        compileClasspath += sourceSets.main.get().output
        runtimeClasspath += sourceSets.main.get().output
    }
    dependencies {
        // The link GameTests talk to Core's NeroLink registry directly (Core is already on the run classpath).
        "gametestCompileOnly"("za.co.neroland.nerolandcore:nerolandcore-neoforge-$mc:$nerolandcoreVersion")
    }
}

// Expand neoforge.mods.toml from src/main/templates into a generated resources dir
// (same pattern as the repo-root build). The template is NOT under src/main/resources,
// so the IDE never copies a RAW (token-laden) mods.toml into bin/main;
// neoForge.ideSyncTask runs this on IDE sync so bin/main gets the EXPANDED manifest
// and Run & Debug works — values stay dynamic (from gradle.properties).
val generateModMetadata = tasks.register<ProcessResources>("generateModMetadata") {
    // NeoForge 26.2 deprecated the `logoFile` property in favour of `bannerFile` (wide banner) and
    // `iconFile` (square icon); 26.2+ shows a dev-only warning screen for any mod still using it, while
    // 26.1.2's FML only understands `logoFile`. Our logo is a square 256x256 PNG, so emit `iconFile` on
    // 26.2+ and keep `logoFile` on 26.1.2 — one template, correct metadata on every cell, no warning.
    val mcParts = mc.split('.').filter { it.isNotEmpty() }.map { it.toInt() }
    val squareIconKey = mcParts[0] > 26 || (mcParts[0] == 26 && (mcParts.size < 2 || mcParts[1] >= 2))
    val modLogoEntry = (if (squareIconKey) "iconFile" else "logoFile") + " = \"nerodecor_logo.png\""

    val props = mapOf(
        "mod_mixin_entry" to (if (stonecutter.eval(mc, "<1.20.4")) "" else "[[mixins]]\nconfig = \"nerodecor-common.mixins.json\""),
        "mod_id" to rootProp("mod_id"),
        "mod_version" to rootProp("mod_version"),
        "mod_name" to rootProp("mod_name"),
        "mod_authors" to rootProp("mod_authors"),
        "mod_license" to rootProp("mod_license"),
        "mod_logo_entry" to modLogoEntry,
        "minecraft_version_range" to (if (mcCeiling != null) "[$mcFloor,$mcCeiling)" else "[$mc,)"),
        // Floor the required Core range at the compiled version (never a broad [1.0,2.0)) so the loader
        // refuses to run against a Core too old to have the APIs NeroDecor references.
        "nerolandcore_version_range" to "[$nerolandcoreVersion,2.0)",
    )
    inputs.properties(props)
    expand(props)
    from("$branchDir/src/main/templates")
    if (stonecutter.eval(mc, "<1.20.5")) {
        filesMatching("META-INF/neoforge.mods.toml") {
            name = "mods.toml"
            filter { line: String ->
                line.replace("type = \"required\"", "mandatory = true")
                        .replace("type = \"optional\"", "mandatory = false")
            }
        }
    }
    into(layout.buildDirectory.dir("generated/sources/modMetadata"))
}
sourceSets.main.get().resources.srcDir(generateModMetadata)

if (stonecutter.eval(mc, "<1.20.4")) {
    tasks.named<Jar>("jar") {
        manifest.attributes(mapOf("MixinConfigs" to "nerodecor-common.mixins.json"))
    }
}

// These early NeoForge POMs predate the ModDevGradle variants. The original userdev jar supplies the
// game patches and the original POM supplies dependencies for the compile and test classpaths.
if (mc in listOf("1.20.2", "1.20.3", "1.20.5")) {
    val legacyNeoVersion = neoVersion!!
    dependencies.components.withModule("net.neoforged:neoforge") {
        val details = this
        if (details.id.version == legacyNeoVersion) {
            details.withVariant("sources") {
                withDependencies { clear() }
            }
            details.addVariant("legacyModDevBundle") {
                withCapabilities { addCapability("net.neoforged", "neoforge-moddev-bundle", legacyNeoVersion) }
                withFiles { addFile("neoforge-$legacyNeoVersion-userdev.jar") }
            }
            listOf("compile", "runtime").forEach { pomVariant ->
                details.addVariant("legacyModDev-$pomVariant", pomVariant) {
                    withCapabilities {
                        removeCapability("net.neoforged", "neoforge")
                        addCapability("net.neoforged", "neoforge-dependencies", legacyNeoVersion)
                    }
                    withFiles { removeAllFiles() }
                }
            }
        }
    }
}

neoForge {
    // setVersion (NOT `version =`, which would set the Gradle project's version in Kotlin).
    setVersion(neoVersion)
    ideSyncTask(generateModMetadata)

    // Give the unit-test source set the same (de-obfuscated) Minecraft + NeoForge classpath as main.
    addModdingDependenciesTo(sourceSets.test.get())
    if (gameTests) {
        addModdingDependenciesTo(sourceSets.getByName("gametest"))
    }

    val at = rootProject.file("common/src/main/resources/META-INF/accesstransformer.cfg")
    if (at.exists()) {
        accessTransformers.from(at.absolutePath)
    }

    runs {
        register("client") {
            client()
            gameDirectory.set(file("runs/client"))
        }
        register("server") {
            server()
            gameDirectory.set(file("runs/server"))
        }
        if (gameTests) {
            register("gameTestServer") {
                type.set("gameTestServer")
                gameDirectory.set(file("runs/gametest"))
                systemProperty("neoforge.enabledGameTestNamespaces", "nerodecor_gametest")
            }
        }

        // Stop ModDevGradle from (re)generating absolute, machine-specific
        // "neoforge - Client/Server" entries into multiloader/.vscode/launch.json
        // on every Gradle/IDE sync. The committed relative configs
        // (${workspaceFolder} + preLaunchTask) are the source of truth.
        // Mirrors the root build's runs.configureEach { disableIdeRun() }.
        configureEach {
            disableIdeRun()
            // ModDevGradle run tasks IGNORE Gradle's `--debug-jvm` (unlike Fabric Loom), so VS Code
            // can't attach. Opt-in JDWP agent instead: the 'ML: Debug NeoForge ...' tasks pass
            // `-PnerodecorDebug`, which makes the game JVM suspend listening on :5005 so the matching
            // 'Debug: NeoForge ...' attach config can connect. No effect on normal runs/builds.
            if (project.hasProperty("nerodecorDebug")) {
                jvmArguments.add("-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=*:5005")
            }
        }
    }

    mods {
        register(rootProp("mod_id")) {
            sourceSet(sourceSets.main.get())
        }
        if (gameTests) {
            register("nerodecor_gametest") {
                sourceSet(sourceSets.getByName("gametest"))
            }
        }
    }
}

// The GameTest mod loads only in the gameTestServer run; client/server dev runs load NeroDecor alone.
if (gameTests) {
    neoForge.runs.configureEach {
        val run = this
        run.loadedMods.set(if (run.name == "gameTestServer")
            listOf(neoForge.mods.getByName("nerodecor"), neoForge.mods.getByName("nerodecor_gametest"))
        else
            listOf(neoForge.mods.getByName("nerodecor")))
    }
}

// ecjCheck: run the Eclipse compiler (the SAME analyzer VS Code's Java extension uses) over the shared
// common + neoforge main sources, with the repo-root tools/ecj.prefs mirroring the IDE's diagnostic
// settings. Surfaces Problems-panel diagnostics (null analysis, unused members, unnecessary
// suppressions, ...) from the command line / gradle MCP. Warnings are reported in the log; the task only
// FAILS on real errors. The NeoForge module is analysed because its compile classpath resolves the full
// vanilla + NeoForge API (common alone is raw vanilla and won't resolve loader-facing references), and
// its main sourceSet already includes the common sources (srcDir above). Mirrors the repo-root ecjCheck.
val ecj = configurations.create("ecj")
dependencies {
    ecj("org.eclipse.jdt:ecj:+")
}
tasks.register<JavaExec>("ecjCheck") {
    group = "verification"
    description = "Run the Eclipse (IDE) analyzer over common + neoforge main sources and report its diagnostics."
    notCompatibleWithConfigurationCache("assembles the analysis classpath at execution time")
    dependsOn(tasks.named("compileJava"))
    classpath = ecj
    mainClass = "org.eclipse.jdt.internal.compiler.batch.Main"
    val exec = this
    doFirst {
        val main = sourceSets.main.get()
        val analysisCp = (main.compileClasspath.files + main.output.files)
                .filter { it.exists() }
                .joinToString(File.pathSeparator)
        // Pass the source FILES (not dirs) so the sourceSet excludes apply — e.g. the JEI/EMI plugins on
        // cells without those APIs — via an ecj @argfile to stay under the Windows command-line limit.
        val ecjSrcList = layout.buildDirectory.file("tmp/ecjCheck/sources.txt").get().asFile
        ecjSrcList.parentFile.mkdirs()
        ecjSrcList.writeText(main.java.files.joinToString("\n") { "\"" + it.absolutePath.replace('\\', '/') + "\"" }, Charset.defaultCharset())
        val srcDirs = listOf("@" + ecjSrcList.absolutePath)
        exec.args = listOf(
                "--release", "${project.extra["javaRelease"]}",
                "-proc:none",
                "-d", "none",
                "-properties", rootProject.file("tools/ecj.prefs").absolutePath,
                // No '-warn:' override — tools/ecj.prefs is the single source of truth for severities.
                // A CLI -warn:+token forces a category ON regardless of the prefs `ignore`, so the
                // framework-interop nullness categories would re-appear. nullanalysis=enabled in the
                // prefs already turns annotation-based analysis on for the genuine categories.
                "-annotationpath", "CLASSPATH",
                "-classpath", analysisCp,
        ) + srcDirs
    }
}

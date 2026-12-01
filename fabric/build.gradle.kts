import dev.kikugie.stonecutter.build.StonecutterBuildExtension
import net.fabricmc.loom.api.LoomGradleExtensionAPI
import net.fabricmc.loom.api.fabricapi.FabricApiExtension
import java.nio.charset.Charset

// fabric: Fabric Loom. De-obfuscated 26.x: NO `mappings` line. Shares the common
// module's source directly (single copy -> no drift).

plugins {
    // Two Loom flavours from the same plugin jar: `fabric-loom` for de-obfuscated 26.x (no mappings, no
    // remap) and `fabric-loom-remap` for obfuscated 1.21.x (Mojang mappings + remapJar to intermediary).
    // Neither is applied here; the node picks one below from its Minecraft version.
    id("net.fabricmc.fabric-loom") apply false
    id("net.fabricmc.fabric-loom-remap") apply false
    id("eclipse")   // for eclipse.synchronizationTasks (VS Code / Buildship import hook)
    id("maven-publish")
}

val stonecutter = extensions.getByType<StonecutterBuildExtension>()
fun rootProp(name: String): String = rootProject.property(name).toString()
fun prop(name: String): String? = findProperty(name)?.toString()?.takeIf { it.isNotEmpty() }

// MC version comes from the Stonecutter node (e.g. :fabric:26.1.2), not a global property.
val mc: String = stonecutter.current.version
// Minecraft before 26.1 ships obfuscated, so those cells need mappings and a remapped jar.
val obfuscated = mc.startsWith("1.")
apply(plugin = if (obfuscated) "net.fabricmc.fabric-loom-remap" else "net.fabricmc.fabric-loom")
// Loom is applied above (not in the plugins block), so it has no generated accessors: reach it by type.
val loom = extensions.getByType<LoomGradleExtensionAPI>()
// Minecraft range: 1.21.x cells are bounded to their API line (gradle.properties); 26.x keep >=mc.
val mcCeiling = prop("mc_ceiling_$mc")
val mcFloor = prop("mc_floor_$mc") ?: mc
val minecraftRequirement = if (mcCeiling != null) ">=$mcFloor <$mcCeiling" else ">=$mc"
val fabricApi = prop("fabric_api_version_$mc")
val jeiVersion = prop("jei_version_$mc")
val emiFile = prop("emi_file_fabric_$mc")
// NeroLink bridge for dev runs only (never compiled against or published; skipped in CI and with -PnoNeroLink).
// NeroLink has no 1.21.x builds, so those cells skip it.
val nerolinkVersion = if (obfuscated || !System.getenv("CI").isNullOrEmpty() || project.hasProperty("noNeroLink")) null else prop("nerolink_version")
val nerolandcoreVersion = prop("nerolandcore_version")

// This node's projectDir is <loader>/versions/<v>; the authoritative loader source +
// resources live in the BRANCH root (fabric/). Resolve branch-root paths via the parent.
val branchDir = project.parent!!.projectDir

// Distinct, descriptive jar name per cell (the node project is named after the MC version, so the
// default jar would be "<mc>-<version>.jar" and COLLIDE with the neoforge cell of the same version).
base { archivesName = "nerodecor-fabric-$mc" }

// Publish this cell's jar as a Maven artifact so other Nero mods can declare NeroDecor a dependency:
// `za.co.neroland.nerodecor:nerodecor-fabric-<mc>:<version>`. Mirrors Neroland Core's publishing setup.
// `./gradlew publishToMavenLocal` installs all nine cells locally for dev. Dependency-free POM on purpose.
publishing {
    publications {
        register<MavenPublication>("mod") {
            groupId = rootProp("mod_group_id")
            artifactId = "nerodecor-fabric-$mc"
            version = rootProp("mod_version")
            // 1.21.x consumers remap NeroDecor with modImplementation, so they need the intermediary jar.
            artifact(tasks.named(if (obfuscated) "remapJar" else "jar"))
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

// Pull in the shared common source + resources.
sourceSets.main.get().java.srcDir(rootProject.extra["commonJava"]!!)
sourceSets.main.get().resources.srcDir(rootProject.extra["commonResources"]!!)

dependencies {
    "minecraft"("com.mojang:minecraft:$mc")
    if (obfuscated) {
        // Obfuscated 1.21.x: Mojang's official names, remapped to intermediary on jar. Mod dependencies
        // (loader, Fabric API, Core) go through modImplementation so Loom remaps them.
        "mappings"(loom.officialMojangMappings())
        "modImplementation"("net.fabricmc:fabric-loader:${rootProp("fabric_loader_version")}")
        if (fabricApi != null) {
            "modImplementation"("net.fabricmc.fabric-api:fabric-api:$fabricApi")
        }
        "modImplementation"("za.co.neroland.nerolandcore:nerolandcore-fabric-$mc:$nerolandcoreVersion")
    } else {
        // NOTE: no `mappings` — de-obfuscated 26.x needs none (Fabric Loom 1.17+).
        implementation("net.fabricmc:fabric-loader:${rootProp("fabric_loader_version")}")
        if (fabricApi != null) {
            implementation("net.fabricmc.fabric-api:fabric-api:$fabricApi")
        }

        // Neroland Core — the ONLY hard dependency. Plain `implementation` (NOT `modImplementation`), matching
        // how fabric-api is declared here: this de-obf 26.x Loom setup omits `mappings`, so there is no
        // intermediary→named remap and Loom's `modImplementation` configuration isn't available. Core's classes
        // land on the compile + dev-runtime classpath and Fabric Loader discovers it as a mod via its bundled
        // fabric.mod.json. Resolved from mavenLocal() locally or GitHub Packages in CI. Core loads BEFORE
        // NeroDecor (see fabric.mod.json depends).
        implementation("za.co.neroland.nerolandcore:nerolandcore-fabric-$mc:$nerolandcoreVersion")
    }

    // NeroLink bridge in the dev client/server, so the companion app can pair with a dev world and read
    // NeroDecor's link module. runtimeOnly: NeroDecor never references NeroLink classes.
    if (nerolinkVersion != null) {
        runtimeOnly("za.co.neroland.nerolink:nerolink-fabric-$mc:$nerolinkVersion")
    }

    // Sentry SDK (telemetry/NeroDecorTelemetry): compile against it + embed it as a jar-in-jar so the
    // shipped Fabric jar carries it. Counterpart to the NeoForge JarJar bundling.
    implementation("io.sentry:sentry:8.64.0")
    "include"("io.sentry:sentry:8.64.0")

    // JEI (optional recipe-viewer compat). The shared compat/jei plugin lives in `common` and uses ONLY
    // the loader-agnostic JEI common API; on Fabric it compiles against the common + fabric APIs and loads
    // against the Fabric JEI mod at dev runtime. JEI is a soft dependency (compile-time API only; the mod
    // is runtime-only). Same per-MC version as NeoForge (jei_version_<mc>, BlameJared maven from the root).
    if (jeiVersion != null) {
        compileOnly("mezz.jei:jei-$mc-common-api:$jeiVersion")
        compileOnly("mezz.jei:jei-$mc-fabric-api:$jeiVersion")
        runtimeOnly("mezz.jei:jei-$mc-fabric:$jeiVersion")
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

// Expand fabric.mod.json from src/main/templates into a generated resources dir.
// The template is NOT under src/main/resources, so the IDE never copies a RAW
// (token-laden) fabric.mod.json into bin/main. eclipse.synchronizationTasks runs
// this on VS Code/Buildship import, so bin/main gets the EXPANDED manifest and
// Run & Debug works — while values stay dynamic (sourced from gradle.properties).
val generateModMetadata = tasks.register<ProcessResources>("generateModMetadata") {
    val props = mapOf(
        "java_version" to project.extra["javaRelease"],
        "mod_id" to rootProp("mod_id"),
        "mod_version" to rootProp("mod_version"),
        "mod_name" to rootProp("mod_name"),
        "mod_authors" to rootProp("mod_authors"),
        "mod_license" to rootProp("mod_license"),
        "fabric_loader_version" to rootProp("fabric_loader_version"),
        "minecraft_version" to mc,
        "minecraft_requirement" to minecraftRequirement,
        // Floor the required Core version at what we compile against so the loader refuses to run
        // NeroDecor against a Core too old to have the APIs it references, instead of crashing later.
        "nerolandcore_version" to nerolandcoreVersion,
        // Recipe-viewer entrypoints, only on the lines whose jar carries the plugin class (see the excludes).
        "viewer_entrypoints" to (if (jeiVersion != null) ",\n    \"jei_mod_plugin\": [\"za.co.neroland.nerodecor.compat.jei.NeroDecorJeiPlugin\"]" else "")
                + (if (emiFile != null) ",\n    \"emi\": [\"za.co.neroland.nerodecor.compat.emi.NeroDecorEmiPlugin\"]" else ""),
    )
    inputs.properties(props)
    expand(props)
    from("$branchDir/src/main/templates")
    into(layout.buildDirectory.dir("generated/sources/modMetadata"))
}
sourceSets.main.get().resources.srcDir(generateModMetadata)
eclipse.synchronizationTasks(generateModMetadata)

// The access widener's namespace differs by era: 26.x is `official` (de-obfuscated), 1.21.x is `named`
// (Mojang mappings, remapped in remapJar). The 1.21.x file is swapped into the jar under the same name.
val awFile = if (obfuscated) file("$branchDir/src/main/accesswidener/legacy.accesswidener")
        else file("$branchDir/src/main/resources/nerodecor.accesswidener")
if (obfuscated) {
    tasks.named<ProcessResources>("processResources") {
        exclude("nerodecor.accesswidener")
        from(awFile) { rename { "nerodecor.accesswidener" } }
    }
}

loom.apply {
    accessWidenerPath.set(awFile)

    runs {
        maybeCreate("client").apply {
            client()
            // Do NOT let Loom write Eclipse *.launch files — they embed absolute machine
            // paths. The committed .vscode/launch.json (relative ${workspaceFolder}) is the
            // single source of truth for run/debug.
            ideConfigGenerated(false)
            runDir("runs/client")
        }
        maybeCreate("server").apply {
            server()
            ideConfigGenerated(false)
            runDir("runs/server")
        }
    }
}

// Loom creates each run's `runDir` lazily on first launch, but VS Code opens the
// debug terminal in that cwd BEFORE the program starts — so a never-yet-run config
// fails with "Starting directory (cwd) ... does not exist". Pre-create the dirs so
// the cwd always exists. Wired into (a) the Fabric preLaunchTask `configureLaunch`
// (runs before each launch) and (b) eclipse.synchronizationTasks (fresh IDE import).
val createFabricRunDirs = tasks.register("createFabricRunDirs") {
    description = "Pre-create Loom run directories so the IDE debug-terminal cwd exists before first launch."
    doLast {
        file("runs/client").mkdirs()
        file("runs/server").mkdirs()
    }
}
eclipse.synchronizationTasks(createFabricRunDirs)
tasks.matching { it.name == "configureLaunch" }.configureEach { dependsOn(createFabricRunDirs) }

// Client game test harness (Fabric API fabric-client-gametest-api-v1) - the 26.3 Fabric cell only.
// A separate `gametest` source set (fabric/src/gametest, its own fabric.mod.json) that Loom runs as a second mod in
// the `runClientGameTest` task. It is never part of sourceSets.main, so nothing here reaches the shipped jar.
// Server game tests are off so `check`/`build` never launch a game (NeoForge owns the server GameTests).
// Run: gradlew :fabric:26.3:runClientGameTest (screenshots land in
// fabric/versions/26.3/build/run/clientGameTest/screenshots).
if (mc == "26.3") {
    // `fabricApi` alone would resolve to the Fabric API version string defined at the top of this script.
    (project.extensions.getByName("fabricApi") as FabricApiExtension).configureTests {
        createSourceSet.set(true)
        modId.set("nerodecor_showcase")
        enableGameTests.set(false)
        enableClientGameTests.set(true)
    }
    // Stonecutter maps the branch's fabric/src/gametest onto this source set itself (like src/main), so no srcDir here.
}

// ecjCheck: run the Eclipse compiler over common + fabric main sources, with the same prefs as VS Code.
val ecj = configurations.create("ecj")
dependencies {
    ecj("org.eclipse.jdt:ecj:+")
}
tasks.register<JavaExec>("ecjCheck") {
    group = "verification"
    description = "Run the Eclipse (IDE) analyzer over common + fabric main sources and report its diagnostics."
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

import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import za.co.neroland.gradle.jsonMap
import za.co.neroland.gradle.relPath
import za.co.neroland.gradle.writePrettyJson

// Stonecutter controller: the root project's build script (Stonecutter repoints rootProject.buildFileName here).
// The shared node configuration (Java release per line, repositories, common/ processing and renames, resource
// overlays, legacy datapack and recipe rewrites, Eclipse projects, syncModels/genAssets) is
// za.co.neroland.controller; this file holds what NeroDecor does differently.
plugins {
    id("za.co.neroland.controller")
}

// The version checked out in the IDE / used by a plain `build`. Switch with the generated
// `stonecutterSwitchTo<v>` tasks (or the IDE button). A string LITERAL: Stonecutter rewrites it in place on switch.
stonecutter active "26.4.1"

neroland {
    dependsOnCore = true
    // NeroLink: a dev-client runtime dependency only (never compiled against, bundled or required).
    sibling("nerolink")
    // NeoForge mods.toml uses `mandatory` below 1.20.5.
    legacyDependencyBelow = "1.20.5"
    forgeJarJarMetadataSplit = false
    fabricLegacyAccessWidener = { "legacy.accesswidener" }
    legacyItemModels = false
    legacyLootMatchTool = false
    legacyRecipes {
        unlocks = false
        // Below 1.20.5: a stonecutting result is an item id plus a top-level count, and a painted result (a
        // nerodecor:color component) is a nerodecor:painted_shapeless recipe wrapping the plain one.
        transform { json, _ ->
            val r = json["result"]
            if (r is Map<*, *> && r["item"] != null) {
                val result = jsonMap(r)
                if (json["type"] == "minecraft:stonecutting") {
                    val count = result["count"]
                    json["count"] = if (count == null || count == 0) 1 else count
                    json["result"] = result["item"]
                } else {
                    val colour = (result["components"] as Map<*, *>?)?.get("nerodecor:color")
                    if (colour != null) {
                        result.remove("components")
                        val recipe = LinkedHashMap(json)
                        json.clear()
                        json["type"] = "nerodecor:painted_shapeless"
                        json["recipe"] = recipe
                        json["colour"] = colour
                    }
                }
            }
        }
    }
    genAssetsScripts = listOf("tools/gen_resources.py", "tools/gen_textures.py", "tools/gen_luminous.py",
            "tools/gen_sounds.py", "tools/gen_collections.py")

    // Mechanical renames for older lines, applied after Neroland Core's baseline.
    // 26.1 moved the level render states into renderer.state.level.
    rename("26.1", """net\.minecraft\.client\.renderer\.state\.level\.""", "net.minecraft.client.renderer.state.")
    rename("26.1", """net/minecraft/client/renderer/state/level/""", "net/minecraft/client/renderer/state/")
    rename("1.21", """\bSoundType\.TUFF_BRICKS\b""", "SoundType.TUFF")
    rename("1.21", """\bSoundType\.COPPER_BULB\b""", "SoundType.COPPER")
    rename("1.20.3", """\breturn super\.playerWillDestroy\(""", "super.playerWillDestroy(")
    rename("1.20.3", """\bBlockState playerWillDestroy\(""", "void playerWillDestroy(")
    rename("1.20.5", """\bprotected InteractionResult useWithoutItem\(BlockState state, Level level, BlockPos pos, Player player,\s*BlockHitResult hit\)""", "public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit)")
    rename("1.20.5", """Item\.TooltipContext context""", "@org.jetbrains.annotations.Nullable net.minecraft.world.level.Level context")
    rename("1.20.5", """void saveAdditional\(((?:net\.minecraft\.nbt\.)?CompoundTag \w+), (?:net\.minecraft\.core\.)?HolderLookup\.Provider registries\)""", "void saveAdditional(\$1)")
    rename("1.20.5", """protected void loadAdditional\(((?:net\.minecraft\.nbt\.)?CompoundTag \w+), (?:net\.minecraft\.core\.)?HolderLookup\.Provider registries\)""", "public void load(\$1)")
    rename("1.20.5", """super\.saveAdditional\((\w+), registries\)""", "super.saveAdditional(\$1)")
    rename("1.20.5", """super\.loadAdditional\((\w+), registries\)""", "super.load(\$1)")
    rename("1.20.5", """CompoundTag getUpdateTag\(HolderLookup\.Provider registries\)""", "CompoundTag getUpdateTag()")
    rename("1.20.5", """super\.getUpdateTag\(registries\)""", "super.getUpdateTag()")
    rename("1.20.5", """Value(Input|Output)\.of\((tag|nbt), registries\)""", "Value\$1.of(\$2, null)")
    rename("1.20.5", """\bprotected ([\w.]+ (?:getRenderShape|getShape|useShapeForLightOcclusion|canBeReplaced|getCollisionShape|getVisualShape|getShadeBrightness|propagatesSkylightDown|rotate|mirror|neighborChanged|isSignalSource|getSignal|getDirectSignal|onRemove|updateShape|attack|onProjectileHit|tick|randomTick|entityInside|skipRendering)\()""", "public \$1")
    rename("1.20.5", """\bprotected List<ItemStack> getDrops\(""", "public List<ItemStack> getDrops(")
    rename("1.20.5", """\bprotected (boolean canSurvive|boolean hasAnalogOutputSignal|int getAnalogOutputSignal)\(""", "public \$1(")
    rename("1.20.5", """(Type<(\w+)> TYPE =\s*new Type<>\(\s*(?:id|Identifier\.fromNamespaceAndPath|new ResourceLocation)\([^;]+?\))\);""", "\$1, \$2.class);")
    rename("1.20.5", """\bgetUpdateTag\((?:net\.minecraft\.core\.)?HolderLookup\.Provider registries\)""", "getUpdateTag()")
    rename("1.20.5", """saveCustomOnly\(registries\)""", "saveWithoutMetadata()")
    rename("1.20.3", """ofFullCopy\(""", "copy(")
    rename("1.20.5", """\bParticleTypes\.WHITE_SMOKE\b""", "ParticleTypes.SMOKE")
    rename("1.20.2", """mouseScrolled\(double (\w+), double (\w+), double (\w+), double (\w+)\)""", "mouseScrolled(double \$1, double \$2, double \$4)")
    rename("1.20.2", """super\.mouseScrolled\((\w+), (\w+), \w+, (\w+)\)""", "super.mouseScrolled(\$1, \$2, \$3)")
    rename("1.20.5", """\.getOrThrow\(\)""", ".result().orElseThrow()")
    rename("1.21.2", """\.setId\(key\)""", "")
}

// Below 1.20.5 the Chroma Hub and the painted blocks keep their state in NBT rather than data components, so their
// loot tables copy and set NBT instead.
subprojects {
    afterEvaluate {
        val node = this
        val sc = node.extensions.findByName("stonecutter") as dev.kikugie.stonecutter.build.StonecutterBuildExtension?
        if (sc == null || !sc.eval(sc.current.version, "<1.20.5")) {
            return@afterEvaluate
        }
        val base = File(rootProject.projectDir, "common/src/main/resources").canonicalFile
        val outDir = node.file("build/generated/legacy-loot")
        val legacyLoot = node.tasks.register("legacyLoot") {
            group = "stonecutter"
            description = "Rewrites the component-based loot tables to their pre-1.20.5 NBT form."
            inputs.dir(base)
            outputs.dir(outDir)
            doLast {
                node.delete(outDir)
                val paintLootPath = Regex("""data/nerodecor/loot_table/blocks/(chroma_cube|neon_[a-z_]+)\.json""")
                base.walkTopDown().filter { it.isFile }.forEach { f ->
                    val rel = relPath(base, f)
                    val hubLoot = rel == "data/nerodecor/loot_table/blocks/chroma_hub.json"
                    if (!hubLoot && !paintLootPath.matches(rel)) {
                        return@forEach
                    }
                    val json = jsonMap(JsonSlurper().parse(f))
                    if (hubLoot) {
                        val entry = jsonMap((jsonMap((json["pools"] as List<*>)[0])["entries"] as List<*>)[0])
                        entry["functions"] = listOf(linkedMapOf("function" to "minecraft:copy_nbt", "source" to "block_entity",
                                "ops" to listOf(linkedMapOf("source" to "network", "target" to "\"nerodecor:chroma_network\"", "op" to "replace"))))
                    } else {
                        (json["pools"] as List<*>).forEach { pool ->
                            (jsonMap(pool)["entries"] as List<*>).forEach { entry ->
                                (jsonMap(entry)["functions"] as List<*>?)?.forEach { fn ->
                                    val function = jsonMap(fn)
                                    val colour = (function["components"] as Map<*, *>?)?.get("nerodecor:color")
                                    if (function["function"] == "minecraft:set_components" && colour != null) {
                                        function.remove("components")
                                        function["function"] = "minecraft:set_nbt"
                                        function["tag"] = JsonOutput.toJson(mapOf("nerodecor:color" to colour))
                                    }
                                }
                            }
                        }
                    }
                    writePrettyJson(File(outDir, rel), json)
                }
            }
        }
        node.the<SourceSetContainer>()["main"].resources.srcDir(node.files(outDir).builtBy(legacyLoot))
        node.tasks.named<ProcessResources>("processResources") {
            duplicatesStrategy = DuplicatesStrategy.INCLUDE
        }
    }
}

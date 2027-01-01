package za.co.neroland.nerodecor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import za.co.neroland.nerodecor.config.NeroDecorConfig;
import za.co.neroland.nerodecor.link.NeroDecorLinkModule;
import za.co.neroland.nerodecor.registry.DecorRegistries;

/**
 * Loader-agnostic entry point for NeroDecor. Each loader entry point
 * (Fabric / Forge / NeoForge) calls {@link #init()} once during mod
 * construction. Loader-specific behaviour is reached through a platform seam;
 * client-only wiring lives in {@link za.co.neroland.nerodecor.client.NeroDecorClient}.
 */
public final class NeroDecorCommon {

    public static final String MOD_ID = "nerodecor";
    public static final Logger LOGGER = LoggerFactory.getLogger("NeroDecor");

    private NeroDecorCommon() {
    }

    /** Called once per loader during mod construction. */
    public static void init() {
        LOGGER.info("[NeroDecor] common init");

        // Register NeroDecor's config schema with Core (render kill-switches + later keys).
        NeroDecorConfig.init();

        // Register the decor blocks, block items, data components, and creative-tab contents.
        DecorRegistries.init();

        // Chroma hub networks: register the per-player erasure hook with Core (POPIA/GDPR).
        za.co.neroland.nerodecor.chroma.server.ChromaNetworks.init();
        za.co.neroland.nerodecor.chroma.net.ChromaSceneSlotsBridge.register(); // Stage 4 scene slots -> hub editor

        // Room Planner: which properties of our blocks are looks a plan keeps.
        za.co.neroland.nerodecor.planner.PlannerContent.init();

        // Nero Mods Demo: the exhibit in Core's demo world. Core's demo worlds exist on Minecraft 26.3 and newer.
        //? if >=26.3
        za.co.neroland.nerodecor.demo.NeroDecorDemoModule.register();

        // LAST: publish the palette + block catalogue to companion clients through Core's link
        // registry, after the blocks that catalogue describes have been declared. Read-only, and
        // wrapped internally so a link failure can never take the mod down.
        NeroDecorLinkModule.init();
    }
}

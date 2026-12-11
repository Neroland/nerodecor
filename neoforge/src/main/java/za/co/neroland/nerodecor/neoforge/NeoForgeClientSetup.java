package za.co.neroland.nerodecor.neoforge;

import java.util.List;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
//? if <26.4 {
/*import net.neoforged.neoforge.client.event.EntityRenderersEvent;
*///?}
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
//? if >=1.20.5 {
import net.neoforged.neoforge.client.event.ClientTickEvent;
//?}
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;

import za.co.neroland.nerodecor.client.DecorColorItemTint;
import za.co.neroland.nerodecor.client.ClientRenderRegistry;
import za.co.neroland.nerodecor.client.ChromaTintBridge;
import za.co.neroland.nerodecor.chroma.client.ChromaClientSync;
import za.co.neroland.nerodecor.client.capture.CaptureCommand;

/**
 * NeoForge client-only wiring (block + item paint tint, collection renderers). Loaded only behind
 * {@code Dist.CLIENT}. Render layers come from the model JSON {@code render_type} (1.21.x) or the texture alpha (26.x),
 * so {@link ClientRenderRegistry#blockLayers()} needs no registration here.
 */
public final class NeoForgeClientSetup {

    private NeoForgeClientSetup() {
    }

    public static void init(IEventBus modEventBus) {
        //? if >=26.1 {
        modEventBus.addListener((RegisterColorHandlersEvent.BlockTintSources event) -> {
            event.register(List.of(ChromaTintBridge.PAINTED), ChromaTintBridge.paintedBlocks());
            event.register(List.of(ChromaTintBridge.PLAIN), ChromaTintBridge.plainBlocks());
        });
        //?} else {
        /*modEventBus.addListener((RegisterColorHandlersEvent.Block event) -> {
            event.register(ChromaTintBridge.PAINTED, ChromaTintBridge.paintedBlocks());
            event.register(ChromaTintBridge.PLAIN, ChromaTintBridge.plainBlocks());
        });
        *///?}
        // Item paint tint: 1.21.4+ registers the nerodecor:decor_color tint source type that the paintable
        // blocks' item definitions name; 1.21.1 (no item definitions) registers a per-item ItemColor.
        //? if >=26.4 {
        // 26.4: tint source types and the renderers are client registries, filled through RegisterEvent.
        modEventBus.addListener(NeoForgeClientSetup::onRegisterClient);
        //?} else if >=1.21.4 {
        /*modEventBus.addListener((RegisterColorHandlersEvent.ItemTintSources event) ->
                event.register(DecorColorItemTint.ID, DecorColorItemTint.MAP_CODEC));
        *///?} else {
        /*modEventBus.addListener((RegisterColorHandlersEvent.Item event) ->
                event.register(DecorColorItemTint.INSTANCE, DecorColorItemTint.legacyItems()));
        *///?}
        //? if <26.4 {
        /*modEventBus.addListener(NeoForgeClientSetup::onRegisterRenderers);
        *///?}
        // Chroma: release budgeted section re-meshes after hub colour changes.
        //? if >=1.20.5 {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> ChromaClientSync.tick());
        //?} else {
        /*NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.TickEvent.ClientTickEvent event) -> {
            if (event.phase == net.neoforged.neoforge.event.TickEvent.Phase.END) {
                ChromaClientSync.tick();
            }
        });
        *///?}
        // /nerodecor capture (client-side screenshots of the showroom and block grid).
        NeoForge.EVENT_BUS.addListener((RegisterClientCommandsEvent event) ->
                event.getDispatcher().register(CaptureCommand.<CommandSourceStack>node()));
    }

    //? if >=26.4 {
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void onRegisterClient(net.neoforged.neoforge.registries.RegisterEvent event) {
        event.register(net.minecraft.client.core.registries.ClientRegistries.ITEM_TINT_SOURCE_TYPE,
                helper -> helper.register(DecorColorItemTint.ID, DecorColorItemTint.MAP_CODEC));
        event.register(net.minecraft.client.core.registries.ClientRegistries.BLOCK_ENTITY_RENDERER, helper -> {
            for (ClientRenderRegistry.BlockEntityRendererEntry e : ClientRenderRegistry.blockEntityRenderers()) {
                helper.register(net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(
                        (BlockEntityType) e.type().get()), e.provider());
            }
        });
        event.register(net.minecraft.client.core.registries.ClientRegistries.ENTITY_RENDERER, helper -> {
            for (ClientRenderRegistry.EntityRendererEntry e : ClientRenderRegistry.entityRenderers()) {
                helper.register(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(
                        (EntityType) e.type().get()), (EntityRendererProvider) e.provider());
            }
        });
    }
    //?} else {
    /*@SuppressWarnings({"unchecked", "rawtypes"})
    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        for (ClientRenderRegistry.BlockEntityRendererEntry e : ClientRenderRegistry.blockEntityRenderers()) {
            event.registerBlockEntityRenderer((BlockEntityType) e.type().get(), e.provider());
        }
        for (ClientRenderRegistry.EntityRendererEntry e : ClientRenderRegistry.entityRenderers()) {
            event.registerEntityRenderer((EntityType) e.type().get(), (EntityRendererProvider) e.provider());
        }
    }
    *///?}
}

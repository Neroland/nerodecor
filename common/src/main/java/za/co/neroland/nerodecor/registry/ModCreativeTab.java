package za.co.neroland.nerodecor.registry;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerodecor.NeroDecorCommon;
import za.co.neroland.nerodecor.registry.RegistrationProvider.RegistryEntry;

/**
 * NeroDecor's own creative tab, registered cross-loader via {@link RegistrationProvider} over the
 * vanilla {@code CREATIVE_MODE_TAB} registry. Every Nero mod owns its tab; nothing is added to Core's
 * "Neroland" tab, which lists Core's own items only. Contents are the decor block items in
 * registration order (mirrors {@link DecorBlocks#ALL}), resolved lazily when the tab is built.
 */
public final class ModCreativeTab {

    public static final RegistrationProvider<CreativeModeTab> TABS =
            RegistrationProvider.get(Registries.CREATIVE_MODE_TAB, NeroDecorCommon.MOD_ID);

    // NOTE: vanilla CreativeModeTab.builder takes (Row, column); the no-arg overload and
    // withTabsBefore/After are NeoForge-only extensions, so they are avoided here (common = raw vanilla).
    public static final RegistryEntry<CreativeModeTab> NERODECOR = TABS.register("nerodecor",
            key -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                    .title(Component.translatable("itemGroup.nerodecor"))
                    .icon(() -> {
                        ItemLike icon = ModItems.BLOCK_ITEMS.isEmpty() ? null : resolve(ModItems.BLOCK_ITEMS.get(0));
                        return icon != null ? new ItemStack(icon) : ItemStack.EMPTY;
                    })
                    .displayItems((params, output) -> {
                        ModItems.BLOCK_ITEMS.forEach(item -> accept(output, item));
                        accept(output, ChromaContent.HUB_ITEM);
                        accept(output, ChromaContent.LINKER);
                        accept(output, ChromaContent.PAINT_GUN);
                        accept(output, ChromaContent.SCENE_CHIP_ITEM);
                        accept(output, za.co.neroland.nerodecor.planner.PlannerContent.ROOM_PLANNER);
                    })
                    .build());

    private ModCreativeTab() {
    }

    /** Logs the "unbound entry skipped" warning once per session, not once per item. */
    private static final AtomicBoolean UNBOUND_LOGGED = new AtomicBoolean();

    /**
     * Resolves a tab entry, or returns {@code null} when its registry object is not bound. On Forge a client that
     * joins a server without NeroDecor has every NeroDecor id removed by registry sync, so
     * {@code RegistryObject.get()} throws when the tab is built. Skip the entry instead of crashing the creative
     * inventory.
     */
    private static @Nullable ItemLike resolve(Supplier<? extends ItemLike> entry) {
        try {
            return entry.get();
        } catch (RuntimeException e) {
            if (UNBOUND_LOGGED.compareAndSet(false, true)) {
                NeroDecorCommon.LOGGER.warn("[NeroDecor] Skipping creative-tab entries that are not registered in"
                        + " this session (is the server running without NeroDecor?)");
            }
            return null;
        }
    }

    private static void accept(CreativeModeTab.Output output, Supplier<? extends ItemLike> entry) {
        ItemLike item = resolve(entry);
        if (item != null) {
            output.accept(item);
        }
    }

    /** Force class-load so the static tab registration runs. Call after {@link ModItems#init()}. */
    public static void init() {
    }
}

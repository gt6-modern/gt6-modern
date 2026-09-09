// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.gt6modern.core.Gt6ModernCore;

/**
 * Creative inventory tab exposing every registered GT6 Modern item.
 *
 * <p>All catalog groups share one "main" tab (~2,800 items). This is intentionally a
 * single aggregating tab for now; splitting by machine family or content category is a
 * follow-up polish once per-variant naming (T127H) lands.
 */
public final class Gt6CreativeTabs {
    // BlockColored source maxMeta16. Deliberately excludes unrelated state schemas.
    private static final Set<String> COLOR_PALETTES = Set.of("asphalt", "cfoam", "cfoam_fresh",
        "concrete", "concrete_reinforced", "glass", "glass_glow");
    private static final Set<String> FOUR_VARIANT_PALETTES = Set.of(
        "beam_1", "beam_1_fireproof", "beam_2", "beam_2_fireproof",
        "beam_3", "beam_3_fireproof", "bale_crop", "bale_grass"
    );
    private static final Set<String> SIXTEEN_VARIANT_PALETTES = Set.of(
        "planks", "planks_fireproof", "planks_slab", "planks_fireproof_slab"
    );
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Gt6ModernCore.MOD_ID);

    private Gt6CreativeTabs() {
    }

    public static void register(IEventBus modEventBus) {
        CREATIVE_TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.gt6modern"))
            .icon(() -> new ItemStack(Gt6Blocks.BRONZE_STEAM_ENGINE.get()))
            .displayItems((parameters, output) -> {
                Set<Item> added = new LinkedHashSet<>();
                addAll(Gt6Items.catalogMachineBlockItems(), added, output);
                addAll(Gt6Items.catalogFormItems(), added, output);
                addAll(Gt6Items.catalogStandaloneItems(), added, output);
                addAll(Gt6Items.catalogBlockItems(), added, output);
                addAll(Gt6Items.catalogTransportItems(), added, output);
                addAll(Gt6Items.materialFormItems(), added, output);
                addAll(Gt6Items.oreBlockItems(), added, output);
                addAll(Gt6Items.coloredClayPitBlockItems(), added, output);
                addAll(Gt6Items.fluidBuckets(), added, output);
                accept(Gt6Items.KINETIC_CRUSHER, added, output);
                accept(Gt6Items.BRONZE_STEAM_ENGINE, added, output);
                accept(Gt6Items.BRONZE_FLUID_PIPE, added, output);
                accept(Gt6Items.BRASS_ITEM_PIPE, added, output);
                accept(Gt6Items.REDSTONE_EMITTER_COVER, added, output);
                accept(Gt6Items.ITEM_FILTER_COVER, added, output);
                accept(Gt6Items.FLUID_FILTER_COVER, added, output);
                accept(Gt6Items.COVER_CONTROLLER, added, output);
                accept(Gt6Items.SHUTTER_COVER, added, output);
            })
            .build());
        CREATIVE_TABS.register(modEventBus);
    }

    private static void addAll(
        Map<net.minecraft.resources.ResourceLocation, Supplier<? extends Item>> items,
        Set<Item> added,
        CreativeModeTab.Output output
    ) {
        items.values().forEach(item -> accept(item, added, output));
    }

    private static void accept(
        Supplier<? extends Item> item,
        Set<Item> added,
        CreativeModeTab.Output output
    ) {
        Item resolved = item.get();
        if (added.add(resolved)) {
            var id = BuiltInRegistries.ITEM.getKey(resolved);
            String path = id.getPath();
            if (id.getNamespace().equals(Gt6ModernCore.MOD_ID) && COLOR_PALETTES.contains(path)) {
                for (int color = 0; color < 16; color++) {
                    ItemStack stack = new ItemStack(resolved);
                    stack.set(DataComponents.BLOCK_STATE, new BlockItemStateProperties(Map.of("color", Integer.toString(color))));
                    output.accept(stack);
                }
            } else if (id.getNamespace().equals(Gt6ModernCore.MOD_ID)
                    && (FOUR_VARIANT_PALETTES.contains(path) || SIXTEEN_VARIANT_PALETTES.contains(path))) {
                int variants = FOUR_VARIANT_PALETTES.contains(path) ? 4 : 16;
                for (int variant = 0; variant < variants; variant++) {
                    ItemStack stack = new ItemStack(resolved);
                    stack.set(DataComponents.BLOCK_STATE,
                        new BlockItemStateProperties(Map.of("variant", Integer.toString(variant))));
                    output.accept(stack);
                }
            } else {
                output.accept(new ItemStack(resolved));
            }
        }
    }
}

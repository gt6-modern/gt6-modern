// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
                addAll(Gt6Items.LONG_DISTANCE_FLUID_SEGMENT_ITEMS, added, output);
                addAll(Gt6Items.materialFormItems(), added, output);
                addAll(Gt6Items.oreBlockItems(), added, output);
                addAll(Gt6Items.coloredClayPitBlockItems(), added, output);
                addAll(Gt6Items.fluidBuckets(), added, output);
                // P12-G08 S2: bumblebees, one drone/princess stack per species
                // (queen/dead hidden per the legacy per-variant flags).
                for (org.gt6modern.core.bee.BumbleSpecies species
                    : org.gt6modern.core.bee.BumbleSpeciesCatalog.all()) {
                    for (Supplier<? extends Item> supplier
                        : java.util.List.of(Gt6BumbleItems.DRONE, Gt6BumbleItems.PRINCESS)) {
                        ItemStack stack = new ItemStack(supplier.get());
                        stack.set(Gt6DataComponents.BUMBLE_SPECIES.get(), species.id());
                        output.accept(stack);
                    }
                }
                // P12-G08 S4: bumble content blocks and comb products.
                accept(Gt6BumbleItems.HIVE, added, output);
                accept(Gt6BumbleItems.BUMBLIARY, added, output);
                accept(Gt6BumbleItems.BUMBLIARY_ADVANCED, added, output);
                for (java.util.function.Supplier<? extends Item> analyzer
                    : Gt6BumbleItems.BUMBLELYZERS) {
                    accept(analyzer, added, output);
                }
                for (java.util.function.Supplier<? extends Item> comb
                    : Gt6BumbleCombs.ITEMS) {
                    accept(comb, added, output);
                }
                accept(Gt6Items.KINETIC_CRUSHER, added, output);
                accept(Gt6Items.BRONZE_STEAM_ENGINE, added, output);
                accept(Gt6Items.BRONZE_FLUID_PIPE, added, output);
                accept(Gt6Items.BRASS_ITEM_PIPE, added, output);
                accept(Gt6Items.REDSTONE_EMITTER_COVER, added, output);

                accept(Gt6Items.PROSPECTOR, added, output);

                accept(Gt6Items.SELECTOR_TAG, added, output);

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
            output.accept(new ItemStack(resolved));
        }
    }
}

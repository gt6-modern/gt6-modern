// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.neoforge.machine.CrusherBlock;
import org.gt6modern.neoforge.machine.BronzeSteamEngineBlock;

/** Starter world blocks selected for the ore-to-metal vertical slice. */
public final class Gt6Blocks {
    private static final Map<ResourceLocation, Supplier<Block>> ORE_BLOCKS =
        registerOreBlocks();
    public static final ResourceLocation KINETIC_CRUSHER_ID =
        ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "kinetic_crusher");
    public static final Supplier<CrusherBlock> KINETIC_CRUSHER =
        Gt6Registries.BLOCKS.register(
            KINETIC_CRUSHER_ID.getPath(),
            () -> new CrusherBlock(
                BlockBehaviour.Properties.of()
                    .strength(7.0F, 7.0F)
                    .sound(SoundType.METAL)
            )
        );
    public static final ResourceLocation BRONZE_STEAM_ENGINE_ID =
        ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "bronze_steam_engine");
    public static final Supplier<BronzeSteamEngineBlock> BRONZE_STEAM_ENGINE =
        Gt6Registries.BLOCKS.register(
            BRONZE_STEAM_ENGINE_ID.getPath(),
            () -> new BronzeSteamEngineBlock(
                BlockBehaviour.Properties.of()
                    .strength(7.0F, 7.0F)
                    .sound(SoundType.METAL)
            )
        );

    private Gt6Blocks() {
    }

    static void bootstrap(IEventBus modEventBus) {
        modEventBus.addListener(Gt6Blocks::onCommonSetup);
    }

    public static Map<ResourceLocation, Supplier<Block>> oreBlocks() {
        return ORE_BLOCKS;
    }

    public static java.util.List<ResourceLocation> selfDroppingBlockIds() {
        java.util.List<ResourceLocation> ids = new java.util.ArrayList<>(ORE_BLOCKS.keySet());
        ids.add(KINETIC_CRUSHER_ID);
        ids.add(BRONZE_STEAM_ENGINE_ID);
        ids.sort(ResourceLocation::compareTo);
        return java.util.List.copyOf(ids);
    }

    private static Map<ResourceLocation, Supplier<Block>> registerOreBlocks() {
        Map<ResourceLocation, Supplier<Block>> blocks = new LinkedHashMap<>();
        StarterRegistrationPlan.materialFormItems().stream()
            .filter(registration -> registration.variant().form().equals(StarterMaterialForms.ORE))
            .forEach(registration -> {
                Supplier<Block> block = Gt6Registries.BLOCKS.registerSimpleBlock(
                    registration.itemId().getPath(),
                    BlockBehaviour.Properties.of()
                        .strength(3.0F, 3.0F)
                        .sound(SoundType.STONE)
                );
                Supplier<Block> duplicate = blocks.putIfAbsent(registration.itemId(), block);
                if (duplicate != null) {
                    throw new IllegalStateException(
                        "Duplicate starter ore Block registration: " + registration.itemId()
                    );
                }
            });
        return Collections.unmodifiableMap(blocks);
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(Gt6Blocks::validateRuntimeRegistry);
    }

    private static void validateRuntimeRegistry() {
        if (ORE_BLOCKS.size() != 3) {
            throw new IllegalStateException(
                "Expected three starter ore Blocks, found " + ORE_BLOCKS.size()
            );
        }
        for (Map.Entry<ResourceLocation, Supplier<Block>> entry : ORE_BLOCKS.entrySet()) {
            Block block = entry.getValue().get();
            ResourceLocation actualId = BuiltInRegistries.BLOCK.getKey(block);
            if (!entry.getKey().equals(actualId)) {
                throw new IllegalStateException(
                    "Starter Block registry mismatch; expected " + entry.getKey()
                        + " but found " + actualId
                );
            }
            if (block.asItem() != Gt6Items.materialFormItems().get(entry.getKey()).get()) {
                throw new IllegalStateException(
                    "Starter ore Block does not resolve to its matching BlockItem: "
                        + entry.getKey()
                );
            }
        }
        if (!KINETIC_CRUSHER_ID.equals(BuiltInRegistries.BLOCK.getKey(KINETIC_CRUSHER.get()))) {
            throw new IllegalStateException("Kinetic Crusher Block registry mismatch");
        }
        if (KINETIC_CRUSHER.get().asItem() != Gt6Items.KINETIC_CRUSHER.get()) {
            throw new IllegalStateException("Kinetic Crusher BlockItem registry mismatch");
        }
        if (!BRONZE_STEAM_ENGINE_ID.equals(
            BuiltInRegistries.BLOCK.getKey(BRONZE_STEAM_ENGINE.get())
        )) {
            throw new IllegalStateException("Bronze Steam Engine Block registry mismatch");
        }
        if (BRONZE_STEAM_ENGINE.get().asItem() != Gt6Items.BRONZE_STEAM_ENGINE.get()) {
            throw new IllegalStateException("Bronze Steam Engine BlockItem registry mismatch");
        }
    }
}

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
import org.gt6modern.neoforge.machine.CrusherBlock;
import org.gt6modern.neoforge.machine.BronzeSteamEngineBlock;
import org.gt6modern.neoforge.transport.BronzeFluidPipeBlock;
import org.gt6modern.neoforge.transport.BrassItemPipeBlock;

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
    public static final ResourceLocation BRONZE_FLUID_PIPE_ID =
        ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "bronze_fluid_pipe");
    public static final Supplier<BronzeFluidPipeBlock> BRONZE_FLUID_PIPE =
        Gt6Registries.BLOCKS.register(
            BRONZE_FLUID_PIPE_ID.getPath(),
            () -> new BronzeFluidPipeBlock(
                BlockBehaviour.Properties.of()
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()
            )
        );
    public static final ResourceLocation BRASS_ITEM_PIPE_ID =
        ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "brass_item_pipe");
    public static final Supplier<BrassItemPipeBlock> BRASS_ITEM_PIPE =
        Gt6Registries.BLOCKS.register(
            BRASS_ITEM_PIPE_ID.getPath(),
            () -> new BrassItemPipeBlock(
                BlockBehaviour.Properties.of()
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()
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
        ids.add(BRONZE_FLUID_PIPE_ID);
        ids.add(BRASS_ITEM_PIPE_ID);
        ids.sort(ResourceLocation::compareTo);
        return java.util.List.copyOf(ids);
    }

    private static Map<ResourceLocation, Supplier<Block>> registerOreBlocks() {
        Map<ResourceLocation, Supplier<Block>> blocks = new LinkedHashMap<>();
        for (StarterOreBlockFamilies.Family family : StarterOreBlockFamilies.entries()) {
            registerOreBlock(blocks, family.stoneId());
            registerOreBlock(blocks, family.deepslateId());
        }
        return Collections.unmodifiableMap(blocks);
    }

    private static void registerOreBlock(
        Map<ResourceLocation, Supplier<Block>> blocks,
        ResourceLocation id
    ) {
        Supplier<Block> block = Gt6Registries.BLOCKS.registerSimpleBlock(
            id.getPath(),
            BlockBehaviour.Properties.of()
                .strength(3.0F, 3.0F)
                .sound(SoundType.STONE)
        );
        Supplier<Block> duplicate = blocks.putIfAbsent(id, block);
        if (duplicate != null) {
            throw new IllegalStateException("Duplicate starter ore Block registration: " + id);
        }
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(Gt6Blocks::validateRuntimeRegistry);
    }

    private static void validateRuntimeRegistry() {
        if (ORE_BLOCKS.size() != 8) {
            throw new IllegalStateException(
                "Expected eight host-aware starter ore Blocks, found " + ORE_BLOCKS.size()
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
            if (block.asItem() != Gt6Items.oreBlockItems().get(entry.getKey()).get()) {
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
        if (!BRONZE_FLUID_PIPE_ID.equals(
            BuiltInRegistries.BLOCK.getKey(BRONZE_FLUID_PIPE.get())
        )) {
            throw new IllegalStateException("Bronze Fluid Pipe Block registry mismatch");
        }
        if (BRONZE_FLUID_PIPE.get().asItem() != Gt6Items.BRONZE_FLUID_PIPE.get()) {
            throw new IllegalStateException("Bronze Fluid Pipe BlockItem registry mismatch");
        }
        if (!BRASS_ITEM_PIPE_ID.equals(
            BuiltInRegistries.BLOCK.getKey(BRASS_ITEM_PIPE.get())
        )) {
            throw new IllegalStateException("Brass Item Pipe Block registry mismatch");
        }
        if (BRASS_ITEM_PIPE.get().asItem() != Gt6Items.BRASS_ITEM_PIPE.get()) {
            throw new IllegalStateException("Brass Item Pipe BlockItem registry mismatch");
        }
    }
}

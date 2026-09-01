// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.gt6modern.core.worldgen.BedrockIndicatorFlower;
import org.gt6modern.core.worldgen.BedrockIndicatorFlowers;
import org.gt6modern.neoforge.block.BedrockIndicatorFlowerBlock;

/** Dedicated registration surface for the 17 active bedrock indicator flowers. */
public final class BedrockIndicatorFlowerBlocks {
    private static final Map<ResourceLocation, Supplier<Block>> BLOCKS = registerBlocks();

    private BedrockIndicatorFlowerBlocks() {
    }

    /** Forces registration before the shared DeferredRegister is attached. */
    static void bootstrap(IEventBus modEventBus) {
        modEventBus.addListener(BedrockIndicatorFlowerBlocks::onCommonSetup);
    }

    public static Map<ResourceLocation, Supplier<Block>> blocks() {
        return BLOCKS;
    }

    public static Block block(BedrockIndicatorFlower definition) {
        Supplier<Block> block = BLOCKS.get(ResourceLocation.fromNamespaceAndPath(
            definition.blockId().namespace(), definition.blockId().path()
        ));
        if (block == null) {
            throw new IllegalArgumentException(
                "Unregistered bedrock indicator flower: " + definition.blockId()
            );
        }
        return block.get();
    }

    static void validateRegistrations() {
        if (BLOCKS.size() != 17) {
            throw new IllegalStateException(
                "Expected 17 bedrock indicator flower Blocks, found " + BLOCKS.size()
            );
        }
        BLOCKS.forEach((id, supplier) -> {
            Block block = supplier.get();
            if (!id.equals(BuiltInRegistries.BLOCK.getKey(block))) {
                throw new IllegalStateException(
                    "Bedrock indicator flower registry mismatch: " + id
                );
            }
            if (block.asItem() != Items.AIR) {
                throw new IllegalStateException(
                    "Generated bedrock indicator flower must not have a BlockItem: " + id
                );
            }
        });
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        validateRegistrations();
    }

    private static Map<ResourceLocation, Supplier<Block>> registerBlocks() {
        Map<ResourceLocation, Supplier<Block>> blocks = new LinkedHashMap<>();
        for (BedrockIndicatorFlower definition : BedrockIndicatorFlowers.definitions()) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                definition.blockId().namespace(), definition.blockId().path()
            );
            Supplier<Block> block = Gt6Registries.BLOCKS.register(
                id.getPath(),
                () -> new BedrockIndicatorFlowerBlock(
                    definition,
                    BlockBehaviour.Properties.of()
                        .instabreak()
                        .sound(SoundType.GRASS)
                        .noCollission()
                        .noOcclusion()
                        .noLootTable()
                )
            );
            if (blocks.putIfAbsent(id, block) != null) {
                throw new IllegalStateException(
                    "Duplicate bedrock indicator flower Block: " + id
                );
            }
        }
        return Collections.unmodifiableMap(blocks);
    }
}

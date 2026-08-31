// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.worldgen.BedrockIndicatorFlower;

/** One stable modern block identity for a used FlowersA/B metadata value. */
public final class BedrockIndicatorFlowerBlock extends BushBlock {
    private final BedrockIndicatorFlower definition;
    private final MapCodec<BedrockIndicatorFlowerBlock> codec;

    public BedrockIndicatorFlowerBlock(
        BedrockIndicatorFlower definition,
        BlockBehaviour.Properties properties
    ) {
        super(properties);
        this.definition = definition;
        this.codec = MapCodec.unit(this);
    }

    public BedrockIndicatorFlower definition() {
        return definition;
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return codec;
    }

    @Override
    protected boolean mayPlaceOn(
        BlockState state,
        BlockGetter level,
        BlockPos position
    ) {
        return isSupportedGround(definition, state);
    }

    /**
     * Legacy FlowersA uses the yellow-flower survival rule but the bedrock
     * generator explicitly rejects the Blocks.dirt family; the surviving
     * clean-install contacts are Grass and Mycelium. FlowersB uses cactus
     * survival and therefore accepts the two vanilla sand states only.
     */
    public static boolean isSupportedGround(
        BedrockIndicatorFlower flower,
        BlockState state
    ) {
        return switch (flower.groundKind()) {
            case PLAINS -> state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.MYCELIUM);
            case DESERT -> state.is(Blocks.SAND) || state.is(Blocks.RED_SAND);
        };
    }
}

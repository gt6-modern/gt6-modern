// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * T127G task 10 (D097): the Glowtus aquatic flower block
 * ({@code BlocksGT.Glowtus}, legacy 16 metas; WorldgenGlowtus.java L58
 * places {@code meta = rnd(16)}).
 *
 * <p>The 16 visual variants survive as the {@code variant} blockstate
 * property so the worldgen RNG draw stays observable in the blockstate.
 * D109 maps every legacy colour to its exact imported cross-model texture;
 * light emission is supplied by the registered block properties.</p>
 */
public class GlowtusBlock extends Block {
    /** The legacy meta range 0-15. */
    public static final IntegerProperty VARIANT =
        IntegerProperty.create("variant", 0, 15);

    public GlowtusBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(VARIANT, 0));
    }

    @Override
    protected void createBlockStateDefinition(
        StateDefinition.Builder<Block, BlockState> builder
    ) {
        builder.add(VARIANT);
    }
}

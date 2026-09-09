// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Native four-way connection carrier; material and lattice are presentation only. */
public final class CatalogBarsBlock extends IronBarsBlock {
    public static final MapCodec<CatalogBarsBlock> CODEC = simpleCodec(CatalogBarsBlock::new);

    public CatalogBarsBlock(BlockBehaviour.Properties properties) { super(properties); }

    @Override
    public MapCodec<? extends IronBarsBlock> codec() { return CODEC; }
}

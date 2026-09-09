// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class LongDistanceFluidPipelineSegmentBlock extends Block {
    private final String materialKey;
    private final long maximumTemperatureK;
    public LongDistanceFluidPipelineSegmentBlock(Properties properties, String materialKey, long maximumTemperatureK) {
        super(properties);
        this.materialKey = materialKey;
        this.maximumTemperatureK = maximumTemperatureK;
    }
    public String materialKey() { return materialKey; }
    public long maximumTemperatureK() { return maximumTemperatureK; }
    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        super.onPlace(state, level, pos, oldState, moved);
        LongDistanceFluidPipelines.changed(level, pos);
    }
    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moved) {
        if (!state.is(replacement.getBlock())) LongDistanceFluidPipelines.removed(level, pos);
        super.onRemove(state, level, pos, replacement, moved);
    }
}

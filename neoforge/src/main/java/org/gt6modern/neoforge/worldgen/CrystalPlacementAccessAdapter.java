// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;

/** Real level adapter shared by Feature placement and ServerLevel GameTests. */
public final class CrystalPlacementAccessAdapter implements CrystalPlacementAccess {
    private final LevelAccessor level;
    private final WorldGenLevel worldgen;
    public CrystalPlacementAccessAdapter(WorldGenLevel level) { this.level = level; this.worldgen = level; }
    public CrystalPlacementAccessAdapter(LevelAccessor level) { this.level = level; this.worldgen = null; }
    @Override public boolean isAir(int x, int y, int z) { return level.getBlockState(new BlockPos(x, y, z)).isAir(); }
    @Override public boolean isRockContact(int x, int y, int z) { return Gt6NetherCrystalsFeature.isRockContact(level.getBlockState(new BlockPos(x, y, z))); }
    @Override public boolean canWrite(int x, int y, int z) { return worldgen == null || worldgen.ensureCanWrite(new BlockPos(x, y, z)); }
    @Override public boolean setCrystal(int x, int y, int z, int variant) {
        Block block = Gt6NetherCrystalsFeature.crystal(variant);
        return block != null && level.setBlock(new BlockPos(x, y, z), block.defaultBlockState(), Block.UPDATE_CLIENTS);
    }
    @Override public boolean isCrystal(int x, int y, int z) { return Gt6NetherCrystalsFeature.isCrystal(level.getBlockState(new BlockPos(x, y, z)).getBlock()); }
}

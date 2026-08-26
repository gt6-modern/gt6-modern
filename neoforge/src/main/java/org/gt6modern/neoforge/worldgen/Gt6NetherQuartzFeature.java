// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.NetherQuartz;

/**
 * T127G-W-I3a (D101): NeoForge adapter for the legacy
 * {@code WorldgenNetherQuartz} pass ("nether.netherquartz",
 * Loader_Worldgen.java L600, WorldgenNetherQuartz.java L47-L56).
 *
 * <p>Legacy semantics carried over: for every column, two band Y values
 * {@code 40 + noise.get(x, 0|64, z, 200)} (0..199 spread, so y40..y239);
 * if the block at the band Y is netherrack, it becomes the Nether Quartz
 * surface ore ({@code BlocksGT.RockOres} meta 8). The modern target is the
 * {@code netherrack_nether_quartz_ore} carrier (the W-I2 D100 normal
 * netherrack-hosted lane for the NetherQuartz material). Band Y values
 * beyond the level height simply find no netherrack (the legacy
 * out-of-height getBlock returned air and the write was skipped).</p>
 *
 * <p>Intentional difference (D101): the legacy cellular noise texture is
 * not byte-reproduced; the two band Ys are replayed as the deterministic
 * per-column draws of {@link NetherQuartz#bandYs} from the world seed.</p>
 */
public final class Gt6NetherQuartzFeature extends Feature<NoneFeatureConfiguration> {
    /** The W-I2 netherrack-hosted netherquartz ore carrier id (material
     * path nether_quartz, D100 — NOT the legacy symbol spelling). */
    static final NamespacedId QUARTZ_ORE =
        NamespacedId.parse("gt6modern:netherrack_nether_quartz_ore");

    public Gt6NetherQuartzFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        if (level.getLevel().dimension() != Level.NETHER) {
            return false;
        }
        ChunkPos chunk = new ChunkPos(context.origin());
        long worldSeed = level.getSeed();
        var quartzSupplier = org.gt6modern.neoforge.registration.Gt6Blocks
            .oreBlocks().get(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    QUARTZ_ORE.namespace(), QUARTZ_ORE.path()
                )
            );
        Block quartzOre = quartzSupplier == null ? null : quartzSupplier.get();
        if (quartzOre == null) {
            return false;
        }
        BlockState quartzState = quartzOre.defaultBlockState();
        boolean placed = false;
        BlockPos.MutableBlockPos target = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 16; i++) {
            for (int j = 0; j < 16; j++) {
                int x = chunk.getMinBlockX() + i;
                int z = chunk.getMinBlockZ() + j;
                // Legacy L39-L44: both bands, band order preserved.
                for (int y : NetherQuartz.bandYs(worldSeed, chunk.x, x, z)) {
                    target.set(x, y, z);
                    if (y < level.getMinBuildHeight()
                        || y > level.getMaxBuildHeight() - 1
                        || !level.getBlockState(target).is(Blocks.NETHERRACK)) {
                        continue;
                    }
                    if (level.ensureCanWrite(target)) {
                        level.setBlock(target, quartzState, Block.UPDATE_CLIENTS);
                        placed = true;
                    }
                }
            }
        }
        return placed;
    }
}

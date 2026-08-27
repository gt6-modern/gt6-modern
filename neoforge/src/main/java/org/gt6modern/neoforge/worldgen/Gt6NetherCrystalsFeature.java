// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.gt6modern.core.worldgen.NetherCrystalCatalog;
import org.gt6modern.core.worldgen.NetherCrystalGrowth;
import org.gt6modern.core.worldgen.StoneLayerNoise;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.core.registry.NamespacedId;

/** Exact base-Nether port of legacy {@code WorldgenNetherCrystals} L48-L70. */
public final class Gt6NetherCrystalsFeature extends Feature<NoneFeatureConfiguration> {
    static final int WATERLINE = 31;
    public Gt6NetherCrystalsFeature() { super(NoneFeatureConfiguration.CODEC); }
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        if (level.getLevel().dimension() != Level.NETHER) return false;
        ChunkPos chunk = new ChunkPos(context.origin());
        Random random = new Random(Gt6NetherRacksFeature.chunkSeed(level.getSeed(),
            WorldgenLocationAdapter.adapt(Level.NETHER.location()),
            NamespacedId.parse("gt6modern:nether_crystals"), chunk.x, chunk.z));
        return placeChunk(level, chunk.getMinBlockX(), chunk.getMinBlockZ(),
            level.getMinBuildHeight(), level.getMinBuildHeight() + level.getLevel().dimensionType().logicalHeight(),
            level.getSeed(), random);
    }
    static boolean placeChunk(WorldGenLevel level, int minX, int minZ, int minY, int logicalCeilingExclusive, long seed, Random random) {
        // Legacy first draw: true skips before x/z and every growth draw.
        if (random.nextBoolean()) return false;
        int x = minX + random.nextInt(16);
        int z = minZ + random.nextInt(16);
        int contactY = WATERLINE;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        do { contactY++; pos.set(x, contactY, z); }
        while (contactY < logicalCeilingExclusive && level.getBlockState(pos).isAir());
        if (contactY >= logicalCeilingExclusive || !isRockContact(level.getBlockState(pos))) return false;
        int seedY = contactY - 1;
        if (seedY - 10 < WATERLINE) return false;
        int meta = new StoneLayerNoise(seed, -1).index(x / 2, 360, z / 2, NetherCrystalCatalog.MATERIAL_IDS.size());
        Block crystal = crystal(meta);
        if (crystal == null || !level.ensureCanWrite(new BlockPos(x, seedY, z))) return false;
        BlockState state = crystal.defaultBlockState();
        if (!level.setBlock(new BlockPos(x, seedY, z), state, Block.UPDATE_CLIENTS)) return false;
        NetherCrystalGrowth.grow(x, seedY, z, random::nextInt, new NetherCrystalGrowth.Access() {
            @Override public boolean isAir(int tx, int ty, int tz) {
                return ty >= minY && ty < logicalCeilingExclusive && level.getBlockState(new BlockPos(tx, ty, tz)).isAir();
            }
            @Override public int crystalNeighbors(int tx, int ty, int tz) {
                int count = 0;
                for (Direction direction : Direction.values()) if (isCrystal(level.getBlockState(new BlockPos(tx, ty, tz).relative(direction)).getBlock())) count++;
                return count;
            }
            @Override public void placeCrystal(int tx, int ty, int tz) {
                BlockPos target = new BlockPos(tx, ty, tz);
                if (level.ensureCanWrite(target)) level.setBlock(target, state, Block.UPDATE_CLIENTS);
            }
        });
        return true;
    }
    static boolean isRockContact(BlockState state) {
        // Modern explicit rock allowlist: never accepts Nether Brick.
        return state.is(Blocks.NETHERRACK) || state.is(Blocks.BASALT) || state.is(Blocks.POLISHED_BASALT)
            || state.is(Blocks.BLACKSTONE) || state.is(Blocks.GILDED_BLACKSTONE) || state.is(Blocks.BEDROCK)
            || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.NETHER_QUARTZ_ORE) || state.is(Blocks.NETHER_GOLD_ORE)
            || state.is(Blocks.ANCIENT_DEBRIS);
    }
    private static Block crystal(int meta) {
        String material = NetherCrystalCatalog.materialAt(meta);
        var supplier = Gt6Blocks.netherCrystalBlocks().get(ResourceLocation.fromNamespaceAndPath("gt6modern", "nether_crystal_" + material));
        return supplier == null ? null : supplier.get();
    }
    static boolean isCrystal(Block block) {
        return Gt6Blocks.netherCrystalBlocks().values().stream().anyMatch(supplier -> supplier.get() == block);
    }
}

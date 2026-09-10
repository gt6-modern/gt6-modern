// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;


import org.gt6modern.core.Gt6ModernCore;
import java.util.Random;
import net.minecraft.core.BlockPos;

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
        return CrystalPlacementPlanner.place(new CrystalPlacementAccessAdapter(level), minX, minZ, minY, logicalCeilingExclusive, seed, random);
    }
    static boolean isRockContact(BlockState state) {
        // Modern explicit rock allowlist: never accepts Nether Brick.
        return state.is(Blocks.NETHERRACK) || state.is(Blocks.BASALT) || state.is(Blocks.POLISHED_BASALT)
            || state.is(Blocks.BLACKSTONE) || state.is(Blocks.GILDED_BLACKSTONE) || state.is(Blocks.BEDROCK)
            || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.NETHER_QUARTZ_ORE) || state.is(Blocks.NETHER_GOLD_ORE)
            || state.is(Blocks.ANCIENT_DEBRIS);
    }
    static Block crystal(int meta) {
        String material = NetherCrystalCatalog.materialAt(meta);
        var supplier = Gt6Blocks.netherCrystalBlocks().get(ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "nether_crystal_" + material));
        return supplier == null ? null : supplier.get();
    }
    static boolean isCrystal(Block block) {
        return Gt6Blocks.netherCrystalBlocks().values().stream().anyMatch(supplier -> supplier.get() == block);
    }
}
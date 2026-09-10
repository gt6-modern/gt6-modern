// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;


import org.gt6modern.core.Gt6ModernCore;
import java.util.List;
import java.util.Random;

import java.util.function.BiPredicate;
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

import org.gt6modern.core.worldgen.DeepOceanPylonPlanner;
import org.gt6modern.core.worldgen.StoneLayerNoise;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * T127G task 10 (D097): NeoForge adapter for the legacy
 * {@code WorldgenDeepOcean} pass ("ocean.prismacorals",
 * Loader_Worldgen.java L580, WorldgenDeepOcean.java L46-L101).
 *
 * <p>Legacy semantics carried over: the chunk-local anchor
 * {@code (3+rnd(9), 30+rnd(9), 3+rnd(9))} must sit in water; the cellular
 * noise at {@code NoiseGenerator(minX+8, 32, minZ+8, 16)} (the
 * bit-identical {@link StoneLayerNoise} port) selects the variant; the
 * dark pylons (12/13) embed Garnierite at the rolled upper cells, while
 * light pylons (14/15) embed Pyrolusite at their corresponding rolled upper
 * cells. The anchor Y stays the legacy
 * absolute 30-38 band (deep-ocean water column above the floor).</p>
 */
public final class Gt6DeepOceanPylonFeature extends Feature<NoneFeatureConfiguration> {
    public Gt6DeepOceanPylonFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        if (level.getLevel().dimension() != Level.OVERWORLD) {
            return false;
        }
        ChunkPos chunk = new ChunkPos(context.origin());
        Random random = new Random(context.random().nextLong());
        int anchorX = 3 + random.nextInt(9);
        int anchorY = 30 + random.nextInt(9);
        int anchorZ = 3 + random.nextInt(9);
        BlockPos anchor = new BlockPos(
            chunk.getMinBlockX() + anchorX, anchorY, chunk.getMinBlockZ() + anchorZ
        );
        if (!level.getBlockState(anchor).getFluidState().is(net.minecraft.tags.FluidTags.WATER)) {
            // Legacy WD.anywater gate (L50).
            return false;
        }
        // NoiseGenerator(world).get(minX+8, 32, minZ+8, 16).
        StoneLayerNoise noise = new StoneLayerNoise(level.getSeed(), 0);
        int variant = noise.index(chunk.getMinBlockX() + 8, 32, chunk.getMinBlockZ() + 8, 16);
        var placements = DeepOceanPylonPlanner.plan(variant, random);
        if (placements.isEmpty()) {
            return false;
        }
        BlockPos.MutableBlockPos target = new BlockPos.MutableBlockPos();
        return applyVariant(variant, placements, (placement, state) -> {
            target.set(
                anchor.getX() + placement.dx(),
                anchor.getY() + placement.dy(),
                anchor.getZ() + placement.dz()
            );
            if (!level.ensureCanWrite(target)) {
                return false;
            }
            return level.setBlock(target, state, Block.UPDATE_CLIENTS);
        });
    }

    /**
     * Production-used variant orchestration: binds both pylon colours to their
     * real registered body and ore states before replaying the mirrored writes.
     */
    static boolean applyVariant(
        int variant,
        List<DeepOceanPylonPlanner.Placement> placements,
        BiPredicate<DeepOceanPylonPlanner.Placement, BlockState> writer
    ) {
        boolean dark;
        if (variant == 12 || variant == 13) {
            dark = true;
        } else if (variant == 14 || variant == 15) {
            dark = false;
        } else {
            return false;
        }
        Block prismarine = Gt6Blocks.decorBlock(
            NamespacedId.parse(
                dark ? "gt6modern:prismarine_dark" : "gt6modern:prismarine_light"
            )
        );
        if (prismarine == null) {
            return false;
        }
        BlockState prismarineState = prismarine.defaultBlockState();
        BlockState oreState = resolveOreTarget(dark);
        return applyMirroredBodies(placements, (placement, oreWrite) -> {
            BlockState state = oreWrite ? oreState : prismarineState;
            return state != null && writer.test(placement, state);
        });
    }

    /**
     * Replays each upper/lower mirrored body in legacy write order: both
     * prismarine writes first, followed by the optional ore write at the upper
     * coordinate. This order is observable for the l=0 ring, where the two
     * mirrored coordinates are identical; writing ore before the lower body
     * would immediately overwrite it with prismarine.
     */
    static boolean applyMirroredBodies(
        List<DeepOceanPylonPlanner.Placement> placements,
        BiPredicate<DeepOceanPylonPlanner.Placement, Boolean> writer
    ) {
        if ((placements.size() & 1) != 0) {
            throw new IllegalArgumentException("Pylon placements must be mirrored pairs");
        }
        boolean placed = false;
        for (int index = 0; index < placements.size(); index += 2) {
            var upper = placements.get(index);
            var lower = placements.get(index + 1);
            placed |= writer.test(upper, false);
            placed |= writer.test(lower, false);
            if (upper.oreRoll()) {
                writer.test(upper, true);
            }
        }
        return placed;
    }

    /** Resolves the legacy normal-ore target for the selected pylon colour. */
    static BlockState resolveOreTarget(boolean dark) {
        String path = dark ? "garnierite_ore" : "pyrolusite_ore";
        java.util.function.Supplier<Block> supplier = Gt6Blocks.oreBlocks().get(
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, path)
        );
        return supplier == null ? null : supplier.get().defaultBlockState();
    }
}
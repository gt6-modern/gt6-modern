// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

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
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.DeepOceanPylonPlanner;
import org.gt6modern.core.worldgen.StoneLayerNoise;

/**
 * T127G task 10 (D097): NeoForge adapter for the legacy
 * {@code WorldgenDeepOcean} pass ("ocean.prismacorals",
 * Loader_Worldgen.java L579, WorldgenDeepOcean.java L46-L97).
 *
 * <p>Legacy semantics carried over: the chunk-local anchor
 * {@code (3+rnd(9), 30+rnd(9), 3+rnd(9))} must sit in water; the cellular
 * noise at {@code NoiseGenerator(minX+8, 32, minZ+8, 16)} (the
 * bit-identical {@link StoneLayerNoise} port) selects the variant; the
 * dark pylons (12/13) embed Garnierite at the rolled upper cells, the
 * light pylons (14/15) place their body without the MnO2 embedding
 * (material-readiness slicing, D097). The anchor Y stays the legacy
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
        boolean dark = variant == 12 || variant == 13;
        Block prismarine = org.gt6modern.neoforge.registration.Gt6Blocks.decorBlock(
            NamespacedId.parse(dark ? "gt6modern:prismarine_dark" : "gt6modern:prismarine_light")
        );
        if (prismarine == null) {
            return false;
        }
        BlockState prismarineState = prismarine.defaultBlockState();
        BlockState oreState = dark ? garnieriteOre(level) : null;
        boolean placed = false;
        BlockPos.MutableBlockPos target = new BlockPos.MutableBlockPos();
        for (var placement : placements) {
            target.set(
                anchor.getX() + placement.dx(),
                anchor.getY() + placement.dy(),
                anchor.getZ() + placement.dz()
            );
            if (!level.ensureCanWrite(target)) {
                continue;
            }
            // Legacy WD.set on the chunk overwrites whatever is there.
            level.setBlock(target, prismarineState, Block.UPDATE_CLIENTS);
            placed = true;
            if (placement.oreRoll() && oreState != null) {
                level.setBlock(target, oreState, Block.UPDATE_CLIENTS);
            }
        }
        return placed;
    }

    /**
     * The Garnierite normal-ore block of the host under the pylon cell
     * (legacy {@code ores_normal[14].placeBlock(... MT.OREMATS.Garnierite
     * ...)} resolves host-aware in the modern block family; stone-host is
     * the deep-ocean default).
     */
    private static BlockState garnieriteOre(WorldGenLevel level) {
        Block block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "garnierite_ore")
        );
        return block == null ? null : block.defaultBlockState();
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.worldgen.OverworldStoneLayers;
import org.gt6modern.core.worldgen.StoneLayerNoise;
import org.gt6modern.core.worldgen.StoneLayerOreSettings;
import org.gt6modern.neoforge.worldgen.Gt6StoneLayerFeature;
import org.gt6modern.neoforge.worldgen.StoneLayerConfiguration;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class StoneLayerOreFeatureGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void actualFeaturePlacesBoneInItsCurrentLimestoneLayerHost(GameTestHelper helper) {
        BlockPos target = boneInterior(helper);
        place(helper, target, StoneLayerConfiguration.DEFAULT);
        expectBlock(helper, target, "gt6modern:stone_layer_limestone__bone_ore");
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void actualFeatureRespectsTheDolomiteBoneSiteSwitch(GameTestHelper helper) {
        BlockPos target = boneInterior(helper);
        place(helper, target, StoneLayerConfiguration.DEFAULT);
        String control = blockId(helper, target);
        if (!control.endsWith("bone_ore")) {
            throw new GameTestAssertException("Default-on positive control did not place Bone: " + control);
        }
        place(helper, target, new StoneLayerConfiguration(
            new StoneLayerOreSettings(true, Set.of("stonelayers.dolomite.bone"))));
        expectBlock(helper, target, "gt6modern:limestone");
        helper.succeed();
    }

    private static void place(GameTestHelper helper, BlockPos target, StoneLayerConfiguration config) {
        helper.getLevel().setBlock(target, Blocks.STONE.defaultBlockState(), 3);
        new Gt6StoneLayerFeature().place(new FeaturePlaceContext<>(Optional.empty(), helper.getLevel(),
            helper.getLevel().getChunkSource().getGenerator(), new LegacyRandomSource(0) {
                @Override public int nextInt(int bound) { return 0; }
            }, target, config));
    }

    private static BlockPos boneInterior(GameTestHelper helper) {
        var layers = OverworldStoneLayers.layers();
        var noise = new StoneLayerNoise(helper.getLevel().getSeed(), 0);
        BlockPos base = helper.absolutePos(new BlockPos(3, 1, 3));
        for (int dx = -2048; dx <= 2048; dx += 16) {
            for (int dz = -2048; dz <= 2048; dz += 16) {
                for (int y = -34; y <= -4; y += 2) {
                    int x = base.getX() + dx;
                    int z = base.getZ() + dz;
                    int index = noise.index(x, y, z, layers.size());
                    if (!layers.get(index).layerId().equals("limestone_sedimentary_5")) continue;
                    boolean interior = true;
                    for (int offset = -3; offset <= 3; offset++) {
                        if (noise.index(x, y + offset, z, layers.size()) != index) interior = false;
                    }
                    if (interior) return new BlockPos(x, y, z);
                }
            }
        }
        throw new GameTestAssertException("No natural L299 Bone interior in its source height band");
    }

    private static String blockId(GameTestHelper helper, BlockPos target) {
        return BuiltInRegistries.BLOCK.getKey(helper.getLevel().getBlockState(target).getBlock()).toString();
    }

    private static void expectBlock(GameTestHelper helper, BlockPos target, String expected) {
        String actual = blockId(helper, target);
        if (!actual.equals(expected)) {
            throw new GameTestAssertException("Expected " + expected + " at " + target + ", got " + actual);
        }
    }
}

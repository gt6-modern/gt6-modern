// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.worldgen.StoneLayerOreSettings;
import org.gt6modern.neoforge.worldgen.Gt6StoneLayerFeature;
import org.gt6modern.neoforge.worldgen.StoneLayerConfiguration;

/** Exercises the actual feature against a dedicated ServerLevel. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class StoneLayerWorldgenGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void vanillaReplacementFeaturesRemainRemovedFromRuntimeBiomes(GameTestHelper helper) {
        Set<String> removed = Set.of("ore_iron_upper", "ore_iron_middle", "ore_iron_small",
            "ore_gold_extra", "ore_gold", "ore_gold_lower", "ore_copper", "ore_copper_large",
            "ore_coal_upper", "ore_coal_lower", "ore_diamond", "ore_diamond_buried",
            "ore_diamond_large", "ore_diamond_medium", "ore_lapis", "ore_lapis_buried",
            "ore_redstone", "ore_redstone_lower");
        var biomes = helper.getLevel().registryAccess()
            .registryOrThrow(net.minecraft.core.registries.Registries.BIOME);
        var overworld = biomes.holders()
            .filter(holder -> holder.is(net.minecraft.tags.BiomeTags.IS_OVERWORLD)).toList();
        if (overworld.isEmpty()) throw new GameTestAssertException("No runtime Overworld biome tags");
        for (var biome : overworld) {
            for (var step : biome.value().getGenerationSettings().features()) {
                for (var feature : step) {
                    var id = feature.unwrapKey().map(key -> key.location()).orElse(null);
                    if (id != null && id.getNamespace().equals("minecraft")
                        && removed.contains(id.getPath())) {
                        throw new GameTestAssertException("Removed vanilla feature leaked into "
                            + biome.key().location() + ": " + id);
                    }
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void disabledLayerPassLeavesTheRealWorldUntouched(GameTestHelper helper) {
        BlockPos base = helper.absolutePos(new BlockPos(3, 1, 3));
        var layers = org.gt6modern.core.worldgen.OverworldStoneLayers.layers();
        var noise = new org.gt6modern.core.worldgen.StoneLayerNoise(helper.getLevel().getSeed(), 0);
        BlockPos target = null;
        for (int y = 24; y < helper.getLevel().getMaxBuildHeight(); y++) {
            if (layers.get(noise.index(base.getX(), y, base.getZ(), layers.size()))
                .stoneBlock().namespace().equals("gt6modern")) {
                target = new BlockPos(base.getX(), y, base.getZ());
                break;
            }
        }
        if (target == null) throw new GameTestAssertException("No GT-host layer in fixture column");
        helper.getLevel().setBlock(target, Blocks.STONE.defaultBlockState(), 3);
        var configuration = new StoneLayerConfiguration(new StoneLayerOreSettings(false, Set.of()));
        boolean changed = new Gt6StoneLayerFeature().place(new FeaturePlaceContext<>(
            Optional.empty(), helper.getLevel(),
            helper.getLevel().getChunkSource().getGenerator(), RandomSource.create(42),
            target, configuration));
        if (changed || !helper.getLevel().getBlockState(target).is(Blocks.STONE)) {
            throw new GameTestAssertException("Disabled layer feature modified the real server world");
        }
        helper.succeed();
    }
}

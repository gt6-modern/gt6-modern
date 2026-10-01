// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.worldgen.CustomWorldgenRuntime;
import org.gt6modern.neoforge.worldgen.Gt6SmallOreCatalogs;
import org.gt6modern.neoforge.worldgen.Gt6SmallOreFeature;
import org.gt6modern.neoforge.worldgen.Gt6SmallOreFeatureConfiguration;

/** Isolated complete-chunk fixture for runtime reload to actual block placement. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class CustomOreRuntimeGameTests {
    private static final String CONFIG = "schemaVersion\t1\n"
        + "small\tgt6modern:custom_fixture\ttrue\t200\t201\t1\tgt6modern:copper"
        + "\tminecraft:overworld\t-\t-\t-\t-\t-\n";

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void reloadControlsRealSmallOreFeatureAndRejectionRetainsWorkingGeneration(GameTestHelper helper) {
        var runtime = CustomWorldgenRuntime.instance();
        try {
            runtime.reload(CONFIG);
            assertGenerated(helper, 1);
            try {
                runtime.reload(CONFIG.replace("gt6modern:copper", "gt6modern:alumina"));
                throw new GameTestAssertException("Unsupported small-ore carrier reload was accepted");
            } catch (IllegalArgumentException expected) {
                // Previous valid snapshot must still drive the real feature.
            }
            assertGenerated(helper, 1);
            runtime.reload("schemaVersion\t1\n");
            assertGenerated(helper, 0);
        } finally {
            runtime.reload("schemaVersion\t1\n");
        }
        helper.succeed();
    }

    private static void assertGenerated(GameTestHelper helper, int expectedCount) {
        var level = helper.getLevel();
        var chunk = new ChunkPos(helper.absolutePos(BlockPos.ZERO));
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                level.setBlock(new BlockPos(x, 200, z), Blocks.STONE.defaultBlockState(), 2);
            }
        }
        new Gt6SmallOreFeature().place(new FeaturePlaceContext<>(Optional.empty(), level,
            level.getChunkSource().getGenerator(), RandomSource.create(991L),
            new BlockPos(chunk.getMinBlockX(), 200, chunk.getMinBlockZ()),
            new Gt6SmallOreFeatureConfiguration(Gt6SmallOreCatalogs.overworldSmallOresId())));
        var copper = Gt6Blocks.oreBlocks().get(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "small_copper_ore")).get();
        int count = 0;
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                if (level.getBlockState(new BlockPos(x, 200, z)).is(copper)) count++;
            }
        }
        if (count != expectedCount) throw new GameTestAssertException(
            "Reloaded real feature expected " + expectedCount + " copper blocks at Y=200, got " + count);
    }
}

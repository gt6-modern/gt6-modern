// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.worldgen.OverworldTrees;
import org.gt6modern.core.worldgen.TreeGrowthCycle;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.junit.jupiter.api.Test;

class Gt6SaplingBlockTest {
    @Test
    void everyCatalogTreeHasOneRegisteredStageZeroSaplingAndRegisteredOutputs() {
        assertEquals(9, OverworldTrees.SPECIES.size());
        for (OverworldTrees.Species species : OverworldTrees.SPECIES) {
            ResourceLocation saplingId = ResourceLocation.fromNamespaceAndPath(
                species.saplingBlock().namespace(), species.saplingBlock().path()
            );
            Gt6SaplingBlock sapling = assertInstanceOf(
                Gt6SaplingBlock.class,
                Gt6Blocks.decorBlocks().get(saplingId).get()
            );
            assertEquals(species, sapling.species());
            assertEquals(
                TreeGrowthCycle.NEW_STAGE,
                sapling.defaultBlockState().getValue(Gt6SaplingBlock.STAGE)
            );
            assertTrue(sapling.defaultBlockState().isRandomlyTicking());
            assertEquals(saplingId, BuiltInRegistries.BLOCK.getKey(sapling));
            assertSame(sapling.asItem(), Gt6Items.decorBlockItems().get(saplingId).get());
            assertEquals(
                species.logBlock().toString(),
                BuiltInRegistries.BLOCK.getKey(Gt6Blocks.decorBlock(species.logBlock())).toString()
            );
            assertEquals(
                species.leavesBlock().toString(),
                BuiltInRegistries.BLOCK.getKey(Gt6Blocks.decorBlock(species.leavesBlock())).toString()
            );
        }
    }

    @Test
    void authoritativeGrowthEntryPointsRequireServerLevel() throws Exception {
        Gt6SaplingBlock.class.getMethod(
            "advanceTree", ServerLevel.class, net.minecraft.core.BlockPos.class,
            BlockState.class, RandomSource.class
        );
        Gt6SaplingBlock.class.getMethod(
            "performBonemeal", ServerLevel.class, RandomSource.class,
            net.minecraft.core.BlockPos.class, BlockState.class
        );
        Gt6SaplingBlock.class.getDeclaredMethod(
            "randomTick", BlockState.class, ServerLevel.class,
            net.minecraft.core.BlockPos.class, RandomSource.class
        );
    }

    @Test
    void randomTickChecksLoadedAreaBeforeBrightnessAndRandom() throws Exception {
        String source = Files.readString(Path.of(
            System.getProperty("gt6modern.repoRoot"),
            "neoforge/src/main/java/org/gt6modern/neoforge/block/Gt6SaplingBlock.java"
        ));
        int loadedArea = source.indexOf("if (!level.isAreaLoaded(pos, 1))");
        int brightness = source.indexOf("level.getMaxLocalRawBrightness(pos.above())");
        int randomRoll = source.indexOf(
            "random.nextInt(TreeGrowthCycle.RANDOM_TICK_DIVISOR)"
        );
        assertTrue(loadedArea >= 0, "missing loaded-area guard");
        assertTrue(loadedArea < brightness, "loaded-area guard must precede brightness");
        assertTrue(brightness < randomRoll, "brightness gate must precede random consumption");
    }

    @Test
    void generatedSaplingResourcesLockBothStagesSelfDropAndNames() throws Exception {
        for (OverworldTrees.Species species : OverworldTrees.SPECIES) {
            String path = species.saplingBlock().path();
            String blockstate = resource("assets/gt6modern/blockstates/" + path + ".json");
            assertTrue(blockstate.contains("stage=0"), path);
            assertTrue(blockstate.contains("stage=1"), path);
            assertTrue(blockstate.contains("gt6modern:block/" + path), path);
            String loot = resource("data/gt6modern/loot_table/blocks/" + path + ".json");
            assertTrue(loot.contains("\"name\": \"gt6modern:" + path + "\""), path);
            String english = resource("assets/gt6modern/lang/en_us.json");
            String chinese = resource("assets/gt6modern/lang/zh_cn.json");
            assertTrue(english.contains("\"block.gt6modern." + path + "\""), path);
            assertTrue(chinese.contains("\"block.gt6modern." + path + "\""), path);
        }
    }

    private String resource(String path) throws Exception {
        try (InputStream input = getClass().getClassLoader().getResourceAsStream(path)) {
            if (input == null) {
                throw new AssertionError("Missing generated resource: " + path);
            }
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}

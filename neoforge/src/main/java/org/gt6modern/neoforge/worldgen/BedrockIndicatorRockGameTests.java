// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.worldgen.BedrockOreDefinition;
import org.gt6modern.neoforge.block.StoneLayerIndicatorRockBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.slf4j.Logger;

/**
 * Gap 6 runtime acceptance: the bedrock deposit's 1-in-4 indicator rock really
 * reaches the world through the shared material-payload marker.
 *
 * <p>The legacy scan window is {@code (min(height-2, seaLevel-2), min(height-1,
 * 2*(seaLevel-2)+16)]} = {@code (61, 138]} on a 320-high gametest level, so the
 * fixtures place their support row at y=138: the very first scan sample of every
 * column is then the controlled contact row.</p>
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class BedrockIndicatorRockGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    /** Gametests write no report file; this marker is the positive execution evidence. */
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int SUPPORT_Y = 138;
    private static final int ROCK_Y = SUPPORT_Y + 1;
    private static final BedrockOreDefinition.IndicatorFlower FLOWER =
        new BedrockOreDefinition.IndicatorFlower(
            BedrockOreDefinition.IndicatorFlower.Palette.FLOWERS_A, 7
        );
    private static final MaterialId VEIN_MATERIAL = MaterialId.gt6Modern("malachite");

    @GameTest(template = TEMPLATE)
    public void dirtGroundSkipsTheFlowerRollAndCarriesThePayloadRock(GameTestHelper helper) {
        var chunk = chunkOf(helper);
        fillSupportRow(helper, chunk, Blocks.DIRT);
        List<Placed> rocks = new ArrayList<>();
        int placed = BedrockIndicatorFlowerPlacement.place(
            helper.getLevel(), chunk, Level.OVERWORLD, FLOWER,
            Optional.of(VEIN_MATERIAL), new Random(11L)
        );

        collect(helper.getLevel(), chunk, rocks);
        // The planner clips the 4/8/16 rings to the owning chunk, so a full
        // chunk-wide dirt row yields one rock per writable sample (17 with this
        // fixed seed); every successful placement must have written its marker.
        require(placed == rocks.size() && rocks.size() >= 15,
            "legacy dirt ground must place a rock for every sampled column: placed=" + placed
                + " written=" + rocks.size());
        for (Placed rock : rocks) {
            require(rock.material().equals(VEIN_MATERIAL),
                "rock payload " + rock.material() + " is not the deposit material");
            require(helper.getLevel().getBlockState(rock.pos().below()).is(Blocks.DIRT),
                "rock was not placed on the legacy ground row: " + rock.pos());
        }
        LOGGER.info("BEDROCK-ROCK-GAMETEST-OK dirtGround rocks={} placed={} material={}",
            rocks.size(), placed, VEIN_MATERIAL);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void stoneGroundUsesTheLegacyOneInFourRockArbitration(GameTestHelper helper) {
        var chunk = chunkOf(helper);
        fillSupportRow(helper, chunk, Blocks.STONE);
        long seed = seedWhoseFirstArbitrationWinsTheRock();
        List<Placed> rocks = new ArrayList<>();
        int placed = BedrockIndicatorFlowerPlacement.place(
            helper.getLevel(), chunk, Level.OVERWORLD, FLOWER,
            Optional.of(VEIN_MATERIAL), new Random(seed)
        );

        collect(helper.getLevel(), chunk, rocks);
        require(!rocks.isEmpty(),
            "seed " + seed + " must win at least one 1-in-4 rock slot, placed=" + placed);
        for (Placed rock : rocks) {
            require(rock.material().equals(VEIN_MATERIAL),
                "rock payload " + rock.material() + " is not the deposit material");
            require(helper.getLevel().getBlockState(rock.pos().below()).is(Blocks.STONE),
                "rock was not placed on the legacy ground row: " + rock.pos());
        }
        LOGGER.info("BEDROCK-ROCK-GAMETEST-OK stoneGround rocks={} placed={} seed={}",
            rocks.size(), placed, seed);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void liquidAndIneligibleGroundContactsPlaceNoRock(GameTestHelper helper) {
        var chunk = chunkOf(helper);
        fillSupportRow(helper, chunk, Blocks.WATER);
        List<Placed> rocks = new ArrayList<>();
        int placed = BedrockIndicatorFlowerPlacement.place(
            helper.getLevel(), chunk, Level.OVERWORLD, FLOWER,
            Optional.of(VEIN_MATERIAL), new Random(11L)
        );
        collect(helper.getLevel(), chunk, rocks);
        require(placed == 0 && rocks.isEmpty(),
            "a liquid contact must place nothing: placed=" + placed + " rocks=" + rocks.size());

        // Opaque but not a legacy grass/ground/sand/rock contact: the rock
        // branch must stay silent while the arbitration roll still runs.
        fillSupportRow(helper, chunk, Blocks.IRON_BLOCK);
        rocks.clear();
        BedrockIndicatorFlowerPlacement.place(
            helper.getLevel(), chunk, Level.OVERWORLD, FLOWER,
            Optional.of(VEIN_MATERIAL), new Random(seedWhoseFirstArbitrationWinsTheRock())
        );
        collect(helper.getLevel(), chunk, rocks);
        require(rocks.isEmpty(),
            "ineligible ground must not carry the payload rock: " + rocks.size());
        LOGGER.info("BEDROCK-ROCK-GAMETEST-OK untouchedContacts");
        helper.succeed();
    }

    private static ChunkPos chunkOf(GameTestHelper helper) {
        return new ChunkPos(helper.absolutePos(BlockPos.ZERO));
    }

    private static void fillSupportRow(GameTestHelper helper, ChunkPos chunk, net.minecraft.world.level.block.Block block) {
        BlockState state = block.defaultBlockState();
        ServerLevel level = helper.getLevel();
        for (int localX = 0; localX < 16; localX++) {
            for (int localZ = 0; localZ < 16; localZ++) {
                level.setBlock(
                    new BlockPos(chunk.getMinBlockX() + localX, SUPPORT_Y,
                        chunk.getMinBlockZ() + localZ),
                    state, net.minecraft.world.level.block.Block.UPDATE_CLIENTS
                );
            }
        }
    }

    /**
     * Mirrors the planner's first attempt draws ({@code nextInt(8)} for x,
     * {@code nextInt(8)} for z, then the {@code nextInt(4)} rock arbitration)
     * and picks the first seed whose arbitration wins the rock.
     */
    private static long seedWhoseFirstArbitrationWinsTheRock() {
        for (long seed = 0; seed < 10_000L; seed++) {
            Random random = new Random(seed);
            random.nextInt(8);
            random.nextInt(8);
            if (random.nextInt(4) == 0) {
                return seed;
            }
        }
        throw new GameTestAssertException("no seed wins the first rock arbitration");
    }

    private static void collect(ServerLevel level, ChunkPos chunk, List<Placed> into) {
        for (int localX = 0; localX < 16; localX++) {
            for (int localZ = 0; localZ < 16; localZ++) {
                BlockPos pos = new BlockPos(chunk.getMinBlockX() + localX, ROCK_Y,
                    chunk.getMinBlockZ() + localZ);
                if (!level.getBlockState(pos).is(Gt6Blocks.STONE_LAYER_INDICATOR_ROCK.get())) {
                    continue;
                }
                if (level.getBlockEntity(pos) instanceof StoneLayerIndicatorRockBlockEntity rock
                    && rock.material().isPresent()) {
                    into.add(new Placed(pos, rock.material().orElseThrow()));
                }
            }
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private record Placed(BlockPos pos, MaterialId material) {
    }
}

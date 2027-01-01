// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.bee.BumbleMeta;
import org.gt6modern.core.worldgen.WorldgenHives;
import org.gt6modern.neoforge.block.BumbleHiveBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6BumbleCombs;
import org.gt6modern.neoforge.registration.Gt6BumbleItems;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/**
 * B06 real-ServerLevel worldgen placement checks: enclosed cave pockets are stocked
 * with the cave species, open or liquid pockets are rejected, and End pockets are
 * searched from y=16 and stocked with the End species. Uses the shared {@code b06}
 * GameTest namespace/template.
 */
@GameTestHolder("b06")
@PrefixGameTestTemplate(false)
public final class B06BumbleHiveWorldgenGameTests {
    private static final String TEMPLATE = "bumblelyzer_state_arena";
    private static final BlockPos SITE = new BlockPos(3, 1, 3);

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void placePocketStocksCaveHiveInsideEnclosedStonePocket(GameTestHelper helper) {
        BlockPos site = helper.absolutePos(SITE);
        buildPocket(helper, site, Blocks.STONE.defaultBlockState(), Blocks.STONE.defaultBlockState(),
            Direction.UP);
        boolean placed = BumbleHiveFeature.placePocket(helper.getLevel(), new Random(1234L),
            site.getX(), site.getZ(), site.getY(), site.getY() + 1, Blocks.STONE,
            WorldgenHives.CAVE);
        helper.assertTrue(placed, "an enclosed stone pocket must host a cave hive");
        helper.assertTrue(helper.getLevel().getBlockState(site).is(Gt6Blocks.BUMBLE_HIVE.get()),
            "cave hive block was not placed");
        BumbleHiveBlockEntity hive = hiveAt(helper, site);
        assertSpecies(helper, hive, WorldgenHives.CAVE.speciesId());
        helper.assertTrue(hive.inventory().getStackInSlot(2).is(
            Gt6BumbleCombs.item(WorldgenHives.CAVE.comb())),
            "stocked comb did not match the cave species");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void placePocketRejectsOpenOrLiquidPocket(GameTestHelper helper) {
        BlockPos site = helper.absolutePos(SITE);
        // Host plus four solid neighbors (N/S/E/W), air above and below: open pocket, not enclosed.
        helper.getLevel().setBlockAndUpdate(site, Blocks.STONE.defaultBlockState());
        for (Direction direction : new Direction[] {
            Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
            helper.getLevel().setBlockAndUpdate(site.relative(direction), Blocks.STONE.defaultBlockState());
        }
        helper.getLevel().setBlockAndUpdate(site.above(), Blocks.AIR.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(site.below(), Blocks.AIR.defaultBlockState());
        boolean openPlaced = BumbleHiveFeature.placePocket(helper.getLevel(), new Random(1L),
            site.getX(), site.getZ(), site.getY(), site.getY() + 1, Blocks.STONE,
            WorldgenHives.CAVE);
        helper.assertTrue(!openPlaced, "an open stone pocket must not host a hive");
        helper.assertTrue(helper.getLevel().getBlockState(site).is(Blocks.STONE),
            "rejected open-pocket placement changed the host block");

        // Now make the pocket fully enclosed (5 opaque neighbors) except for water:
        // only the liquid check can reject this one.
        helper.getLevel().setBlockAndUpdate(site.above(), Blocks.STONE.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(site.below(), Blocks.WATER.defaultBlockState());
        boolean liquidPlaced = BumbleHiveFeature.placePocket(helper.getLevel(), new Random(2L),
            site.getX(), site.getZ(), site.getY(), site.getY() + 1, Blocks.STONE,
            WorldgenHives.CAVE);
        helper.assertTrue(!liquidPlaced, "a stone pocket touching water must not host a hive");
        helper.assertTrue(helper.getLevel().getBlockState(site).is(Blocks.STONE),
            "rejected liquid-pocket placement changed the host block");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void placeCavePassStocksCaveHiveInOverworldStonePocket(GameTestHelper helper) {
        BlockPos base = helper.absolutePos(SITE);
        BlockPos site = new BlockPos(base.getX(), 8, base.getZ());
        buildPocket(helper, site, Blocks.STONE.defaultBlockState(), Blocks.STONE.defaultBlockState(),
            Direction.DOWN);
        boolean placed = BumbleHiveFeature.placeCavePass(helper.getLevel(), new Random(9L),
            site.getX(), site.getZ());
        helper.assertTrue(placed,
            "an enclosed Overworld stone pocket at y=8 must host a cave hive");
        helper.assertTrue(helper.getLevel().getBlockState(site).is(Gt6Blocks.BUMBLE_HIVE.get()),
            "Overworld cave hive block was not placed");
        BumbleHiveBlockEntity hive = hiveAt(helper, site);
        assertSpecies(helper, hive, WorldgenHives.CAVE.speciesId());
        helper.assertTrue(hive.inventory().getStackInSlot(2).is(
            Gt6BumbleCombs.item(WorldgenHives.CAVE.comb())),
            "Overworld cave hive comb did not match the cave species");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void placeEndStocksEndHiveAtFirstEndStonePocket(GameTestHelper helper) {
        BlockPos base = helper.absolutePos(SITE);
        BlockPos site = new BlockPos(base.getX(), 16, base.getZ());
        buildPocket(helper, site, Blocks.END_STONE.defaultBlockState(),
            Blocks.END_STONE.defaultBlockState(), Direction.DOWN);
        boolean placed = BumbleHiveFeature.placeEnd(helper.getLevel(), new Random(7L),
            site.getX(), site.getZ());
        helper.assertTrue(placed, "an enclosed End stone pocket at y=16 must host an End hive");
        helper.assertTrue(helper.getLevel().getBlockState(site).is(Gt6Blocks.BUMBLE_HIVE.get()),
            "End hive block was not placed");
        BumbleHiveBlockEntity hive = hiveAt(helper, site);
        assertSpecies(helper, hive, WorldgenHives.END.speciesId());
        helper.assertTrue(hive.inventory().getStackInSlot(2).is(
            Gt6BumbleCombs.item(WorldgenHives.END.comb())),
            "stocked comb did not match the End species");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void environmentGenesUseLegacyPrecipitationHeightSkyWindow(GameTestHelper helper) {
        BlockPos site = helper.absolutePos(SITE);
        for (int dy = -3; dy <= 12; dy++) {
            helper.getLevel().setBlockAndUpdate(site.above(dy), Blocks.AIR.defaultBlockState());
        }
        // Top solid at y+4 => first free block above is y+5, inside the legacy y+5 window.
        helper.getLevel().setBlockAndUpdate(site.above(4), Blocks.STONE.defaultBlockState());
        int openHeight = helper.getLevel().getHeight(
            Heightmap.Types.MOTION_BLOCKING, site.getX(), site.getZ());
        helper.assertTrue(openHeight == site.getY() + 5,
            "open-sky height setup expected y+5, got " + openHeight);
        var open = BumbleHiveFeature.environmentGenes(helper.getLevel(), site, new Random(42L));
        helper.assertTrue(open.outsideActive() && !open.insideActive(),
            "height y+5 must generate open-sky (outside-active) genes");
        // Top solid at y+5 => first free block above is y+6, beyond the legacy window.
        helper.getLevel().setBlockAndUpdate(site.above(4), Blocks.AIR.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(site.above(5), Blocks.STONE.defaultBlockState());
        int coveredHeight = helper.getLevel().getHeight(
            Heightmap.Types.MOTION_BLOCKING, site.getX(), site.getZ());
        helper.assertTrue(coveredHeight == site.getY() + 6,
            "covered height setup expected y+6, got " + coveredHeight);
        var covered = BumbleHiveFeature.environmentGenes(helper.getLevel(), site, new Random(42L));
        helper.assertTrue(covered.insideActive() && !covered.outsideActive(),
            "height y+6 must generate sheltered (inside-active) genes");
        helper.succeed();
    }

    private static void buildPocket(GameTestHelper helper, BlockPos site, BlockState host,
        BlockState fill, Direction openSide) {
        helper.getLevel().setBlockAndUpdate(site, host);
        for (Direction direction : Direction.values()) {
            BlockPos neighbor = site.relative(direction);
            helper.getLevel().setBlockAndUpdate(neighbor,
                direction == openSide ? Blocks.AIR.defaultBlockState() : fill);
        }
    }

    private static BumbleHiveBlockEntity hiveAt(GameTestHelper helper, BlockPos site) {
        if (!(helper.getLevel().getBlockEntity(site) instanceof BumbleHiveBlockEntity hive)) {
            throw new GameTestAssertException("stocked Bumble Hive BlockEntity missing");
        }
        return hive;
    }

    private static void assertSpecies(GameTestHelper helper, BumbleHiveBlockEntity hive,
        int expectedSpecies) {
        ItemStack princess = hive.inventory().getStackInSlot(0);
        ItemStack drone = hive.inventory().getStackInSlot(1);
        helper.assertTrue(princess.is(Gt6BumbleItems.PRINCESS.get())
            && princess.get(Gt6DataComponents.BUMBLE_SPECIES.get()) != null
            && princess.get(Gt6DataComponents.BUMBLE_SPECIES.get()) == expectedSpecies,
            "stocked princess missing or wrong species");
        helper.assertTrue(princess.getCount() == 1,
            "stocked princess count must be one, got " + princess.getCount());
        helper.assertTrue(princess.getItem() instanceof org.gt6modern.neoforge.item.bumble.BumbleBeeItem bee
            && bee.caste() == BumbleMeta.PRINCESS,
            "stocked slot 0 is not a princess");
        helper.assertTrue(drone.is(Gt6BumbleItems.DRONE.get())
            && drone.get(Gt6DataComponents.BUMBLE_SPECIES.get()) != null
            && drone.get(Gt6DataComponents.BUMBLE_SPECIES.get()) == expectedSpecies,
            "stocked drone missing or wrong species");
        helper.assertTrue(drone.getCount() >= 1,
            "stocked drone stack must have at least one bee");
        helper.assertTrue(hive.inventory().getStackInSlot(2).getCount() >= 1,
            "stocked comb stack must have at least one comb");
    }
}

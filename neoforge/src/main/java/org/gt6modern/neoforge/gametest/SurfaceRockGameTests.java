// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.block.SurfaceRockDrops;
import org.gt6modern.neoforge.block.SurfaceRockVariant;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Runtime acceptance coverage for surface-rock collection and neighbour drops. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class SurfaceRockGameTests {
    /** Existing tracked 7x7x7 air template; these tests build their fixtures at runtime. */
    private static final String EMPTY_TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final double DROP_SEARCH_RADIUS = 1.5;

    @GameTest(template = EMPTY_TEMPLATE)
    public void emptyHandCollectsExactlyOnePayload(GameTestHelper helper) {
        BlockPos supportPos = new BlockPos(3, 1, 3);
        BlockPos rockPos = supportPos.above();
        var rock = Gt6Blocks.SURFACE_ROCK.get();
        ItemStack expected = SurfaceRockDrops.single(SurfaceRockVariant.STONE_ROCK);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        helper.setBlock(supportPos, Blocks.STONE);
        helper.setBlock(
            rockPos,
            rock.stateForVariant(SurfaceRockVariant.STONE_ROCK)
        );
        if (!player.getMainHandItem().isEmpty()) {
            throw new GameTestAssertException("Mock player must start with an empty hand");
        }

        helper.useBlock(rockPos, player);

        helper.assertBlockNotPresent(rock, rockPos);
        assertOnlyInventoryStack(player, expected);
        assertNoItemEntities(helper, rockPos);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public void removingSupportDropsExactlyOnce(GameTestHelper helper) {
        BlockPos supportPos = new BlockPos(3, 1, 3);
        BlockPos rockPos = supportPos.above();
        var rock = Gt6Blocks.SURFACE_ROCK.get();

        helper.setBlock(supportPos, Blocks.STONE);
        helper.setBlock(rockPos, rock.stateForVariant(SurfaceRockVariant.FLINT));

        helper.startSequence()
            .thenExecute(() -> helper.setBlock(supportPos, Blocks.AIR))
            .thenExecute(() -> {
                helper.assertBlockNotPresent(rock, rockPos);
                assertSingleFlintEntity(helper, rockPos);
            })
            .thenIdle(2)
            .thenExecute(() -> {
                helper.assertBlockNotPresent(rock, rockPos);
                assertSingleFlintEntity(helper, rockPos);
            })
            .thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public void horizontalAndUpperLiquidEachDropExactlyOnce(GameTestHelper helper) {
        BlockPos horizontalSupport = new BlockPos(1, 1, 2);
        BlockPos horizontalRock = horizontalSupport.above();
        BlockPos horizontalWater = horizontalRock.east();
        BlockPos upperSupport = new BlockPos(5, 1, 2);
        BlockPos upperRock = upperSupport.above();
        BlockPos upperWater = upperRock.above();
        var rock = Gt6Blocks.SURFACE_ROCK.get();

        helper.setBlock(horizontalSupport, Blocks.STONE);
        helper.setBlock(upperSupport, Blocks.STONE);
        helper.setBlock(
            horizontalRock,
            rock.stateForVariant(SurfaceRockVariant.FLINT)
        );
        helper.setBlock(upperRock, rock.stateForVariant(SurfaceRockVariant.FLINT));

        helper.startSequence()
            .thenExecute(() -> {
                helper.setBlock(horizontalWater, Blocks.WATER);
                helper.setBlock(upperWater, Blocks.WATER);
            })
            .thenExecute(() -> {
                helper.assertBlockNotPresent(rock, horizontalRock);
                helper.assertBlockNotPresent(rock, upperRock);
                assertSingleFlintEntity(helper, horizontalRock);
                assertSingleFlintEntity(helper, upperRock);
            })
            .thenIdle(2)
            .thenExecute(() -> {
                helper.assertBlockNotPresent(rock, horizontalRock);
                helper.assertBlockNotPresent(rock, upperRock);
                assertSingleFlintEntity(helper, horizontalRock);
                assertSingleFlintEntity(helper, upperRock);
            })
            .thenSucceed();
    }

    private static void assertOnlyInventoryStack(Player player, ItemStack expected) {
        int matchingCount = 0;
        int totalCount = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            totalCount += stack.getCount();
            if (ItemStack.isSameItemSameComponents(stack, expected)) {
                matchingCount += stack.getCount();
            }
        }
        if (matchingCount != 1 || totalCount != 1) {
            throw new GameTestAssertException(
                "Expected exactly one matching payload in inventory; matching="
                    + matchingCount + ", total=" + totalCount
            );
        }
    }

    private static void assertNoItemEntities(GameTestHelper helper, BlockPos pos) {
        List<ItemEntity> entities = helper.getEntities(
            EntityType.ITEM,
            pos,
            DROP_SEARCH_RADIUS
        );
        if (!entities.isEmpty()) {
            throw new GameTestAssertException(
                "Expected collected rock to create no item entities, found "
                    + entities.size()
            );
        }
    }

    private static void assertSingleFlintEntity(GameTestHelper helper, BlockPos pos) {
        List<ItemEntity> entities = helper.getEntities(
            EntityType.ITEM,
            pos,
            DROP_SEARCH_RADIUS
        );
        if (entities.size() != 1) {
            throw new GameTestAssertException(
                "Expected exactly one surface-rock drop entity near " + pos
                    + ", found " + entities.size()
            );
        }
        ItemStack stack = entities.get(0).getItem();
        if (!stack.is(Items.FLINT) || stack.getCount() != 1) {
            throw new GameTestAssertException(
                "Expected one Flint payload near " + pos + ", found " + stack
            );
        }
    }
}

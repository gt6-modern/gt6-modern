// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.block.BumbleHiveBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6BumbleCombs;
import org.gt6modern.neoforge.registration.Gt6BumbleItems;

/**
 * B06 real-ServerLevel regression for the Bumble Hive storage contract: player harvest
 * drops every stored stack exactly once, non-player removal destroys the contents, and
 * the hive exposes no automated item capability. Uses the shared {@code b06} GameTest
 * namespace/template; full runs must pass {@code gt6modern,b06}.
 */
@GameTestHolder("b06")
@PrefixGameTestTemplate(false)
public final class B06BumbleHiveGameTests {
    private static final String TEMPLATE = "bumblelyzer_state_arena";
    private static final BlockPos LOCAL_POS = new BlockPos(3, 1, 3);

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void playerHarvestDropsHiveContentsExactlyOnce(GameTestHelper helper) {
        BumbleHiveBlockEntity hive = placeHive(helper);
        Item combA = Gt6BumbleCombs.ITEMS.get(0).get();
        Item combB = Gt6BumbleCombs.ITEMS.get(1).get();
        Item bee = Gt6BumbleItems.DRONE.get();
        hive.inventory().setStackInSlot(0, new ItemStack(combA, 3));
        hive.inventory().setStackInSlot(4, new ItemStack(combB, 2));
        hive.inventory().setStackInSlot(8, new ItemStack(bee, 1));

        BlockPos absolute = helper.absolutePos(LOCAL_POS);
        ServerPlayer player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(player.gameMode.destroyBlock(absolute),
            "a survival player must be able to harvest the hive");
        helper.assertTrue(helper.getLevel().getBlockState(absolute).isAir(),
            "the hive block remained after a player harvest");
        for (int slot : new int[] {0, 4, 8}) {
            helper.assertTrue(hive.inventory().getStackInSlot(slot).isEmpty(),
                "harvest left contents in slot " + slot);
        }

        int combACount = 0;
        int combBCount = 0;
        int beeCount = 0;
        for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class,
            new AABB(absolute).inflate(3))) {
            ItemStack stack = entity.getItem();
            if (stack.is(combA)) combACount += stack.getCount();
            if (stack.is(combB)) combBCount += stack.getCount();
            if (stack.is(bee)) beeCount += stack.getCount();
        }
        helper.assertTrue(combACount == 3 && combBCount == 2 && beeCount == 1,
            "player harvest dropped wrong counts: combA=" + combACount + ", combB="
                + combBCount + ", bee=" + beeCount);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void nonPlayerRemovalDestroysHiveContents(GameTestHelper helper) {
        BumbleHiveBlockEntity hive = placeHive(helper);
        Item comb = Gt6BumbleCombs.ITEMS.get(0).get();
        hive.inventory().setStackInSlot(0, new ItemStack(comb, 4));
        BlockPos absolute = helper.absolutePos(LOCAL_POS);

        helper.assertTrue(helper.getLevel().setBlock(absolute, Blocks.AIR.defaultBlockState(),
            Block.UPDATE_ALL), "non-player removal did not replace the hive");
        helper.assertTrue(helper.getLevel().getBlockState(absolute).isAir(),
            "hive block remained after non-player removal");
        int drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
            new AABB(absolute).inflate(3)).stream()
            .filter(entity -> entity.getItem().is(comb))
            .mapToInt(entity -> entity.getItem().getCount()).sum();
        helper.assertTrue(drops == 0,
            "non-player removal must not drop the stored hive contents, got " + drops);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void hiveExposesNoAutomatedItemCapability(GameTestHelper helper) {
        placeHive(helper);
        BlockPos absolute = helper.absolutePos(LOCAL_POS);
        for (Direction side : Direction.values()) {
            helper.assertTrue(
                helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, absolute, side) == null,
                "hive exposed an automated item handler on " + side);
        }
        helper.assertTrue(
            helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, absolute, null) == null,
            "hive exposed an unsided automated item handler");
        helper.succeed();
    }

    private static BumbleHiveBlockEntity placeHive(GameTestHelper helper) {
        helper.setBlock(LOCAL_POS, Gt6Blocks.BUMBLE_HIVE.get());
        if (!(helper.getBlockEntity(LOCAL_POS) instanceof BumbleHiveBlockEntity hive)) {
            throw new GameTestAssertException("Bumble Hive BlockEntity missing");
        }
        return hive;
    }
}

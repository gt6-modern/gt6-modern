// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.block.BushBlock;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Runtime mutation and no-duplication coverage for berry-bush picking. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class BushGameTests {
    private static final String EMPTY_TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = EMPTY_TEMPLATE)
    public void immatureHeldHandIsANonMutatingNoOp(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 2, 3);
        BushBlock bush = Gt6Blocks.bushBlock();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        helper.setBlock(pos, bush.defaultBlockState().setValue(BushBlock.AGE, 2));

        helper.useBlock(pos, player);

        helper.assertBlockProperty(pos, BushBlock.AGE, 2);
        assertStringCount(player, 0);
        assertNoStringEntities(helper, pos);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public void matureHeldHandGivesStringOnceAndResetsAge(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 2, 3);
        BushBlock bush = Gt6Blocks.bushBlock();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        helper.setBlock(pos, bush.matureState());

        helper.useBlock(pos, player);
        int firstCount = stringCount(player);
        if (firstCount < 1 || firstCount > 2) {
            throw new GameTestAssertException(
                "Expected one or two String berries, found " + firstCount
            );
        }
        helper.assertBlockProperty(pos, BushBlock.AGE, 0);
        assertNoStringEntities(helper, pos);

        helper.useBlock(pos, player);
        assertStringCount(player, firstCount);
        helper.assertBlockProperty(pos, BushBlock.AGE, 0);
        assertNoStringEntities(helper, pos);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public void matureEmptyHandUsesTheSameHarvestGate(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 2, 3);
        BushBlock bush = Gt6Blocks.bushBlock();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        if (!player.getMainHandItem().isEmpty()) {
            throw new GameTestAssertException("Mock player must start empty-handed");
        }
        helper.setBlock(pos, bush.matureState());

        helper.useBlock(pos, player);

        int count = stringCount(player);
        if (count < 1 || count > 2) {
            throw new GameTestAssertException(
                "Expected one or two empty-hand String berries, found " + count
            );
        }
        helper.assertBlockProperty(pos, BushBlock.AGE, 0);
        assertNoStringEntities(helper, pos);
        helper.succeed();
    }

    private static int stringCount(Player player) {
        int count = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(Items.STRING)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static void assertStringCount(Player player, int expected) {
        int actual = stringCount(player);
        if (actual != expected) {
            throw new GameTestAssertException(
                "Expected " + expected + " String berries, found " + actual
            );
        }
    }

    private static void assertNoStringEntities(GameTestHelper helper, BlockPos pos) {
        List<ItemEntity> entities = helper.getEntities(EntityType.ITEM, pos, 1.5);
        for (ItemEntity entity : entities) {
            if (entity.getItem().is(Items.STRING)) {
                throw new GameTestAssertException(
                    "Expected no duplicate String drop entity near " + pos
                );
            }
        }
    }
}

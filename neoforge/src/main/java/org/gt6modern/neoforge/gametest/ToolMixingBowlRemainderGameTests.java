// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolMixingBowlRemainderGameTests {
    private static final BlockPos RELATIVE = new BlockPos(3, 1, 3);
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 50)
    public void partialInventoryAcceptanceDropsOnlyTheExactMixingOutputRemainder(GameTestHelper helper) {
        helper.setBlock(RELATIVE, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/tool_machine/32706")));
        BlockPos pos = helper.absolutePos(RELATIVE);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper); player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + 2, pos.getY(), pos.getZ());
        for (ItemStack input : new ItemStack[] {
            MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "dust", 3),
            MaterialFormStacks.create(MaterialId.gt6Modern("tin"), "dust", 1) }) {
            player.setItemInHand(InteractionHand.MAIN_HAND, input); use(helper, player, pos, Direction.UP);
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); use(helper, player, pos, Direction.UP);
        ItemStack compound = new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:standalone_multi_item_random_tools_0")));
        for (int slot = 0; slot < player.getInventory().items.size(); slot++)
            player.getInventory().items.set(slot, new ItemStack(Items.STONE, 64));
        player.getInventory().items.set(0, compound.copyWithCount(compound.getMaxStackSize() - 1));
        player.getInventory().selected = 8; player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        use(helper, player, pos, Direction.EAST);
        long dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).stream()
            .filter(entity -> ItemStack.isSameItemSameComponents(entity.getItem(), compound))
            .mapToLong(entity -> entity.getItem().getCount()).sum();
        require(player.getInventory().items.get(0).getCount() == compound.getMaxStackSize() && dropped == 35,
            "partial mixing collection lost or duplicated its exact output remainder");
        helper.succeed();
    }
    private static void use(GameTestHelper helper, net.minecraft.server.level.ServerPlayer player, BlockPos pos, Direction side) {
        Vec3 hit = Vec3.atCenterOf(pos).add(side.getStepX() * .5, side == Direction.UP ? .5 : 0, side.getStepZ() * .5);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(hit, side, pos, false));
    }
    private static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
}

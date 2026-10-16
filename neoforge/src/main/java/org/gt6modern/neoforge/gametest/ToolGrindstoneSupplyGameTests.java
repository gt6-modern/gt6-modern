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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.ToolGrindstoneBlockEntity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolGrindstoneSupplyGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void ordinarySandIsAcceptedAsSourceAbrasive(GameTestHelper helper) { supply(helper, Items.SAND, false); }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void redSandIsAcceptedAsSourceAbrasive(GameTestHelper helper) { supply(helper, Items.RED_SAND, false); }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void soulSandIsAcceptedAsSourceAbrasive(GameTestHelper helper) { supply(helper, Items.SOUL_SAND, false); }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void actualGrindstoneReloadRetainsItsLoadedAbrasive(GameTestHelper helper) { supply(helper, Items.SANDSTONE, true); }
    private static void supply(GameTestHelper helper, Item item, boolean reload) {
        BlockPos relative = new BlockPos(3, 1, 3);
        helper.setBlock(relative, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/tool_machine/32703")));
        helper.setBlock(relative.above(), Blocks.AIR);
        BlockPos pos = helper.absolutePos(relative);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + 2, pos.getY() + 1, pos.getZ() + .5);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 2));
        var hit = new BlockHitResult(new Vec3(pos.getX() + .9, pos.getY() + 1, pos.getZ() + .9), Direction.UP, pos, false);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        if (player.getMainHandItem().getCount() != 1 || !helper.getLevel().getBlockState(pos.above()).isAir()) {
            throw new GameTestAssertException("actual grindstone rejected source abrasive supply");
        }
        if (reload) {
            var original = helper.getLevel().getBlockEntity(pos);
            var saved = original.saveWithoutMetadata(helper.getLevel().registryAccess());
            helper.getLevel().removeBlockEntity(pos);
            var restored = new ToolGrindstoneBlockEntity(pos, original.getBlockState());
            restored.loadWithComponents(saved, helper.getLevel().registryAccess());
            helper.getLevel().setBlockEntity(restored);
        }
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        if (player.getMainHandItem().getCount() != 1) {
            throw new GameTestAssertException("loaded abrasive was lost and charged again after actual reload");
        }
        helper.succeed();
    }
}

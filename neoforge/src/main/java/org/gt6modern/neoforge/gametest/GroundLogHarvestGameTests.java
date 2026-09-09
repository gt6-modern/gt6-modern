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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class GroundLogHarvestGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void frozenGroundLogStrippingConsumesLogAndGivesOneIceDust(GameTestHelper helper) {
        var pos = helper.absolutePos(new BlockPos(2, 2, 2));
        var log = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:log_frozen"));
        helper.getLevel().setBlock(pos, log.defaultBlockState(), 3);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var axe = new ItemStack(Items.IRON_AXE);
        player.setItemInHand(InteractionHand.MAIN_HAND, axe);
        helper.getLevel().getBlockState(pos).useItemOn(axe, helper.getLevel(), player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
        if (!helper.getLevel().isEmptyBlock(pos)) throw new GameTestAssertException("ground log stripping did not consume source log");
        var expected = MaterialFormStacks.create(MaterialId.parse("gt6modern:ice"), "dust", 1);
        int count = player.getInventory().items.stream().filter(stack -> ItemStack.isSameItemSameComponents(stack, expected))
            .mapToInt(ItemStack::getCount).sum();
        if (count != 1 || axe.getDamageValue() != 1) throw new GameTestAssertException("frozen log must yield one Ice dust and charge tool once");
        helper.succeed();
    }
}

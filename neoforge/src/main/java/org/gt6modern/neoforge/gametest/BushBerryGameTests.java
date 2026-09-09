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
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.block.BushBlock;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class BushBerryGameTests {
    private static final String EMPTY_TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    /** Catches the constant-String output that ignores a player's chosen GT berry. */
    @GameTest(template = EMPTY_TEMPLATE)
    public void plantedBlueberryIdentityControlsHarvestAndPersistsAcrossMaturity(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 2, 3);
        var bush = Gt6Blocks.bushBlock();
        helper.setBlock(pos.below(), Blocks.DIRT);
        var berry = BuiltInRegistries.ITEM.get(ResourceLocation.parse(
            "gt6modern:standalone_multi_item_food_110"));
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var bushItem = new ItemStack(bush.asItem());
        player.setItemInHand(InteractionHand.MAIN_HAND, bushItem);
        var soil = helper.absolutePos(pos.below());
        bushItem.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(soil), Direction.UP, soil, false)));
        helper.assertBlockPresent(bush, pos);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(berry));
        helper.useBlock(pos, player);
        // Fixture controls elapsed growth only; output identity is assigned through real use.
        helper.setBlock(pos, helper.getBlockState(pos).setValue(BushBlock.AGE, 3));
        helper.useBlock(pos, player);
        int count = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(berry)) count += stack.getCount();
        }
        // Legacy setting a berry does not consume it; harvest adds exactly one or two.
        if (count < 2 || count > 3) {
            throw new GameTestAssertException("chosen Blueberry was ignored by bush harvest: count=" + count);
        }
        helper.assertBlockProperty(pos, BushBlock.AGE, 0);
        helper.getLevel().destroyBlock(helper.absolutePos(pos), true);
        var drops = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
            new net.minecraft.world.phys.AABB(helper.absolutePos(pos)).inflate(1));
        var dropped = drops.stream().filter(entity -> entity.getItem().is(bush.asItem()))
            .map(entity -> entity.getItem().copy()).findFirst().orElseThrow();
        drops.forEach(net.minecraft.world.entity.item.ItemEntity::discard);
        var decoded = ItemStack.parse(helper.getLevel().registryAccess(),
            dropped.save(helper.getLevel().registryAccess())).orElseThrow();
        var data = decoded.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
            net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
        if (data.getInt("gt6modern_bush_schema") != 1
                || !data.getString("gt6modern_bush_berry").equals("blueberry")) {
            throw new GameTestAssertException("actual bush drop/save lost explicit schema1 berry identity: " + data);
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, decoded);
        decoded.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(soil), Direction.UP, soil, false)));
        helper.assertBlockProperty(pos, BushBlock.BERRY, org.gt6modern.neoforge.block.BushBerry.BLUEBERRY);
        helper.getLevel().destroyBlock(helper.absolutePos(pos), false);
        var legacy = new ItemStack(bush.asItem());
        var oldData = new net.minecraft.nbt.CompoundTag();
        oldData.putString("gt6modern_bush_berry", "blueberry");
        legacy.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
            net.minecraft.world.item.component.CustomData.of(oldData));
        player.setItemInHand(InteractionHand.MAIN_HAND, legacy);
        legacy.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(soil), Direction.UP, soil, false)));
        helper.assertBlockProperty(pos, BushBlock.BERRY, org.gt6modern.neoforge.block.BushBerry.BLUEBERRY);
        helper.getLevel().destroyBlock(helper.absolutePos(pos), false);
        oldData.putInt("gt6modern_bush_schema", 99);
        var unsupported = new ItemStack(bush.asItem());
        unsupported.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
            net.minecraft.world.item.component.CustomData.of(oldData));
        player.setItemInHand(InteractionHand.MAIN_HAND, unsupported);
        unsupported.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(soil), Direction.UP, soil, false)));
        if (helper.getBlockState(pos).is(bush) || player.getMainHandItem().getCount() != 1) {
            throw new GameTestAssertException("unsupported bush schema placed or consumed item");
        }
        helper.succeed();
    }
}

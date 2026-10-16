// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/**
 * Source anvil regressions: one physical slot plus an explicit {@code EmptySlot} ingredient,
 * and breaking only after the final accepted action. Legacy MultiTileEntityAnvil.java99-129
 * passes {@code slotHas(0)?slot(0):ST.emptySlot()} and removes itself once durability hits zero.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolAnvilSourceReviewGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos ANVIL = new BlockPos(3, 1, 3);

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void hammerRunsSinglePhysicalSlotRecipeWithExplicitSourceEmptySlot(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = placeAnvil(helper);
        var player = survivalPlayer(helper, pos);
        insert(player, helper, pos, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot_double", 1), 0.25);
        require(player.getMainHandItem().isEmpty(), "single source input slot did not accept the ingot_double");
        var hammer = hammer();
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        player.gameMode.useItemOn(player, level, hammer, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos).add(0, .5, 0), Direction.UP, pos, false));
        require(count(helper, player, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "plate", 1)) == 1,
            "single-slot hammer must run the source ingot_double -> plate recipe whose second input is an explicit EmptySlot");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void automaticHammerRunsSinglePhysicalSlotRecipeWithExplicitSourceEmptySlot(GameTestHelper helper) {
        var pos = placeAnvil(helper);
        var player = survivalPlayer(helper, pos);
        insert(player, helper, pos, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot_double", 1), 0.25);
        require(player.getMainHandItem().isEmpty(), "automatic fixture did not accept the single source input");
        var anvil = (ToolAnvilBlockEntity) helper.getLevel().getBlockEntity(pos);
        long spent = anvil.hammerAutomatically(1_000_000L);
        require(spent > 0,
            "automatic hammer must accept one physical input slot that its source recipe completes from the empty-slot side");
        require(count(helper, player, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "plate", 1)) == 1,
            "automatic single-slot hammer did not run the source ingot_double -> plate recipe");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void finalHammerActionCompletesThenWornAnvilBreaksIntoSourceScrapsWithoutLoss(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = placeAnvil(helper);
        var player = survivalPlayer(helper, pos);
        var ingotDouble = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot_double", 2);
        insert(player, helper, pos, ingotDouble, 0.25);
        require(player.getMainHandItem().isEmpty(), "worn-anvil fixture did not accept both source ingot_doubles");
        // Persist one durability unit exactly as a reloaded valid save would, without reflection.
        var live = (ToolAnvilBlockEntity) level.getBlockEntity(pos);
        var saved = live.saveWithoutMetadata(level.registryAccess());
        saved.getCompound("gt6modern_tool_anvil").putLong("durability", 1L);
        var restored = new ToolAnvilBlockEntity(pos, level.getBlockState(pos));
        restored.loadWithComponents(saved, level.registryAccess());
        level.removeBlockEntity(pos);
        level.setBlockEntity(restored);
        var hammer = hammer();
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        player.gameMode.useItemOn(player, level, hammer, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos).add(0, .5, 0), Direction.UP, pos, false));
        require(count(helper, player, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "plate", 1)) == 1,
            "the final accepted action must complete instead of being preflight-blocked by remaining durability");
        require(count(helper, player, ingotDouble) == 1,
            "breaking the worn anvil must still drop its remaining inventory without loss or duplication");
        long scraps = count(helper, player, MaterialFormStacks.create(MaterialId.gt6Modern("bronze"), "scrap_gt", 1));
        require(scraps >= 48 && scraps <= 63,
            "worn bronze anvil must break into its source 48..63 scraps, found " + scraps);
        require(level.getBlockState(pos).isAir(),
            "worn anvil must remove itself once durability is exhausted, found " + level.getBlockState(pos));
        helper.succeed();
    }

    private static BlockPos placeAnvil(GameTestHelper helper) {
        helper.setBlock(ANVIL, BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/32028")));
        return helper.absolutePos(ANVIL);
    }

    private static ServerPlayer survivalPlayer(GameTestHelper helper, BlockPos pos) {
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + 2, pos.getY(), pos.getZ());
        return player;
    }

    private static void insert(ServerPlayer player, GameTestHelper helper, BlockPos pos, ItemStack stack, double x) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack.copy());
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(new Vec3(pos.getX() + x, pos.getY() + 1, pos.getZ() + .5), Direction.UP, pos, false));
    }

    private static ItemStack hammer() {
        var stack = new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:standalone_tool_hardhammer")));
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("steel"),
            MaterialId.gt6Modern("spruce"), 100000, 5000, 0, 0, 0, "default"));
        return stack;
    }

    private static long count(GameTestHelper helper, Player player, ItemStack sample) {
        long total = 0;
        for (var stack : player.getInventory().items) {
            if (ItemStack.isSameItemSameComponents(stack, sample)) total += stack.getCount();
        }
        for (var entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(helper.absolutePos(ANVIL)).inflate(4))) {
            if (ItemStack.isSameItemSameComponents(entity.getItem(), sample)) total += entity.getItem().getCount();
        }
        return total;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}

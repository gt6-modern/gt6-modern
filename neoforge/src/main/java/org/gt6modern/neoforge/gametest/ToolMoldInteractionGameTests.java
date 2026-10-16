// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.MoltenMaterialState;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.ToolMoldBlockEntity;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolMoldInteractionGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void wrenchRotatesOccupiedShapeWithoutChangingMaterialOrChargingChisel(GameTestHelper helper) {
        var mold = place(helper, 1055);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        use(helper, mold, player, tool("chisel"), Direction.UP, .2, .2);
        require(mold.fillMold(bronze(1, 9), 1360, Direction.UP, false) == 72072000L, "one-nugget prerequisite failed");
        var content = mold.thermalSnapshot();
        var wrench = tool("wrench");
        use(helper, mold, player, wrench, Direction.NORTH, .5, .5);
        require(mold.shapeMask() == 16 && mold.thermalSnapshot().equals(content)
                && ToolItemStateAdapter.read(wrench).orElseThrow().damage() == 100,
            "occupied mold rotation lost material, failed corner0-to4 mapping, or did not consume source work");
        var chisel = tool("chisel");
        use(helper, mold, player, chisel, Direction.UP, .8, .8);
        require(mold.shapeMask() == 16 && ToolItemStateAdapter.read(chisel).orElseThrow().damage() == 0,
            "occupied chisel changed shape or consumed durability");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void heldNuggetStackTakesOnlyFreeSpaceAndLeavesTheRemainderInMold(GameTestHelper helper) {
        var mold = place(helper, 1055);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        use(helper, mold, player, tool("chisel"), Direction.UP, .2, .2);
        // Opposite corners are an unrecognized two-cell mask; adjacent cells are a real bolt recipe.
        use(helper, mold, player, tool("chisel"), Direction.UP, .8, .8);
        require(mold.fillMold(bronze(2, 9), 1360, Direction.UP, false) == 144144000L, "two-nugget prerequisite failed");
        tick(helper, mold);
        var held = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:form_nugget")), 63);
        held.set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:bronze");
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        require(mold.pickUpItem(player, InteractionHand.MAIN_HAND, false) && held.getCount() == 64
            && mold.thermalSnapshot().output().orElseThrow().amount().units() == 72072000L,
            "pickup did not preserve the one-nugget residual when selected stack had only one free space");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void basinPincersOnlyWorkOnTopAndAvoidHotPickupDamage(GameTestHelper helper) {
        var mold = place(helper, 1755);
        require(mold.fillMold(bronze(9, 1), 1360, Direction.UP, false) == 5837832000L, "basin fill prerequisite failed");
        tick(helper, mold);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        var pincers = tool("pincers");
        float health = player.getHealth();
        use(helper, mold, player, pincers, Direction.NORTH, .5, .5);
        require(mold.thermalSnapshot().output().isPresent() && ToolItemStateAdapter.read(pincers).orElseThrow().damage() == 0,
            "basin side pincers extracted output or consumed work");
        use(helper, mold, player, pincers, Direction.UP, .5, .5);
        require(mold.thermalSnapshot().output().isEmpty() && player.getHealth() == health
            && ToolItemStateAdapter.read(pincers).orElseThrow().damage() == 20,
            "top basin pincers did not pick into inventory with source2000 work and no thermal damage");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void actualBareHandHotCastPickupDealsCappedFiveDamage(GameTestHelper helper) {
        var mold = place(helper, 1755);
        require(mold.fillMold(bronze(9, 1), 1360, Direction.UP, false) == 5837832000L, "basin fill prerequisite failed");
        tick(helper, mold);
        // makeMockServerPlayerInLevel overrides isCreative() to true even after setGameMode.
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        float health = player.getHealth();
        mold.getBlockState().useWithoutItem(helper.getLevel(), player,
            new BlockHitResult(Vec3.atCenterOf(mold.getBlockPos()), Direction.UP, mold.getBlockPos(), false));
        require(!player.getMainHandItem().isEmpty() && player.getHealth() == health - 5,
            "bare-hand hot pickup failed source five-point thermal damage cap");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void boilingCastReplacesActualVesselWithLevelOneFlowingLava(GameTestHelper helper) {
        var mold = place(helper, 1755);
        require(mold.fillMold(bronze(9, 1), 10000, Direction.UP, false) == 5837832000L, "overheated fill prerequisite failed");
        tick(helper, mold);
        var state = helper.getLevel().getBlockState(mold.getBlockPos());
        require(state.is(Blocks.LAVA) && state.getValue(LiquidBlock.LEVEL) == 1
            && helper.getLevel().getBlockEntity(mold.getBlockPos()) == null,
            "meltdown event did not replace real vessel with source level1 flowing lava");
        helper.succeed();
    }
    private static ToolMoldBlockEntity place(GameTestHelper helper, int id) {
        var pos = new BlockPos(3, 1, 3);
        helper.setBlock(pos, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/tool_machine/" + id)).get().defaultBlockState());
        return (ToolMoldBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
    }
    private static MoltenMaterialState bronze(int numerator, int denominator) {
        return new MoltenMaterialState(MaterialId.gt6Modern("bronze"), MaterialAmount.ofWholeFraction(numerator, denominator));
    }
    private static ItemStack tool(String name) {
        var stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_" + name)));
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("steel"),
            100000, 0, 0, 0, 0, "default"));
        return stack;
    }
    private static void use(GameTestHelper helper, ToolMoldBlockEntity mold, ServerPlayer player, ItemStack held,
            Direction side, double x, double z) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        var hit = new BlockHitResult(Vec3.atLowerCornerOf(mold.getBlockPos()).add(x, .1875, z), side, mold.getBlockPos(), false);
        player.gameMode.useItemOn(player, helper.getLevel(), held, InteractionHand.MAIN_HAND, hit);
    }
    private static void tick(GameTestHelper helper, ToolMoldBlockEntity mold) {
        ToolMoldBlockEntity.serverTick(helper.getLevel(), mold.getBlockPos(), mold.getBlockState(), mold);
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}

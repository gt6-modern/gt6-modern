// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.ToolJuicerBlockEntity;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolJuicerGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void registeredJuicerHasTheSourceHollowShapeAndAllSideDrainOnlyPorts(GameTestHelper helper) {
        var juicer = place(helper);
        var pos = juicer.getBlockPos();
        var state = juicer.getBlockState();
        var shape = state.getShape(helper.getLevel(), pos).bounds();
        require(shape.minX == .125 && shape.maxX == .875 && shape.maxY == .25,
            "Juicer did not retain its 2..14 by 0..4 source selection geometry");
        var collision = state.getCollisionShape(helper.getLevel(), pos);
        require(!collision.isEmpty() && collision.toAabbs().stream().noneMatch(box ->
            box.minX < .5 && box.maxX > .5 && box.minZ < .5 && box.maxZ > .5 && box.maxY > .0625),
            "Juicer center is obstructed above the source floor");
        for (Direction side : Direction.values()) {
            var handler = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, pos, side);
            require(handler != null && handler.getTanks() == 1 && handler.getTankCapacity(0) == 1_000_000,
                "Juicer missing output tank on " + side);
            require(handler.fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE) == 0,
                "Juicer accepted an external fill on " + side);
        }
        require(helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, pos, null) != null,
            "Juicer lost the unsided output port");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void savedJuiceTankRoundTripsThenFillsOneRealBucketWithoutLosingRemainder(GameTestHelper helper) {
        var juicer = place(helper);
        seedWater(helper, juicer, 1500);
        var saved = juicer.saveWithoutMetadata(helper.getLevel().registryAccess());
        var restored = new ToolJuicerBlockEntity(juicer.getBlockPos(), juicer.getBlockState());
        restored.loadWithComponents(saved, helper.getLevel().registryAccess());
        require(restored.snapshot().equals(juicer.snapshot()), "Juicer tank did not survive real NBT roundtrip");
        var before = juicer.snapshot();
        require(juicer.fluidHandler().drain(1000, FluidAction.SIMULATE).getAmount() == 1000
            && juicer.snapshot().equals(before), "simulated output drain mutated Juicer");
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET, 2));
        use(helper, juicer, player, .8, .8, Direction.UP);
        require(juicer.fluidHandler().getFluidInTank(0).getAmount() == 500,
            "real bucket interaction failed to remove exactly one bucket");
        require(player.getMainHandItem().is(Items.BUCKET) && player.getMainHandItem().getCount() == 1,
            "Juicer did not consume exactly one empty container");
        require(player.getInventory().items.stream().filter(stack -> stack.is(Items.WATER_BUCKET))
            .mapToInt(ItemStack::getCount).sum() == 1, "Juicer did not deliver exactly one filled bucket");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void realPlungerUsesActualSourceWorkAndEmptyTankDoesNotDamageTool(GameTestHelper helper) {
        var juicer = place(helper);
        seedWater(helper, juicer, 1500);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        var tool = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_plunger")));
        ToolItemStateAdapter.write(tool, new ToolItemState(1, MaterialId.gt6Modern("steel"),
            MaterialId.gt6Modern("steel"), 100_000, 0, 0, 0, 0, "default"));
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        use(helper, juicer, player, .8, .8, Direction.UP);
        require(juicer.fluidHandler().getFluidInTank(0).getAmount() == 500
            && ToolItemStateAdapter.read(player.getMainHandItem()).orElseThrow().damage() == 10,
            "plunger did not charge 1000 source work for the first bucket");
        use(helper, juicer, player, .8, .8, Direction.UP);
        require(juicer.fluidHandler().getFluidInTank(0).isEmpty()
            && ToolItemStateAdapter.read(player.getMainHandItem()).orElseThrow().damage() == 15,
            "plunger did not charge only 500 source work for the remaining half bucket");
        use(helper, juicer, player, .8, .8, Direction.UP);
        require(ToolItemStateAdapter.read(player.getMainHandItem()).orElseThrow().damage() == 15,
            "empty Juicer damaged the plunger");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void recipeCornerAndSpectatorCannotDrainButOrdinarySideInteractionCan(GameTestHelper helper) {
        var juicer = place(helper);
        seedWater(helper, juicer, 1000);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SPECTATOR);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        use(helper, juicer, player, .8, .8, Direction.UP);
        require(juicer.fluidHandler().getFluidInTank(0).getAmount() == 1000, "spectator drained the Juicer");
        player.setGameMode(GameType.SURVIVAL);
        use(helper, juicer, player, .25, .25, Direction.UP);
        require(juicer.fluidHandler().getFluidInTank(0).getAmount() == 1000 && player.getMainHandItem().is(Items.BUCKET),
            "source top recipe corner consumed a container or fluid");
        use(helper, juicer, player, .8, .8, Direction.NORTH);
        require(juicer.fluidHandler().getFluidInTank(0).isEmpty(), "ordinary side activation failed to fill a container");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void oversizedSavedTankCannotPartiallyReplaceValidJuicerState(GameTestHelper helper) {
        var juicer = place(helper);
        seedWater(helper, juicer, 250);
        var before = juicer.snapshot();
        boolean rejected = false;
        try { seedWater(helper, juicer, 1_000_001); }
        catch (IllegalArgumentException invalid) { rejected = true; }
        require(rejected && juicer.snapshot().equals(before), "invalid saved tank silently replaced valid Juicer contents");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void fakePlayerCannotBypassTheHandOnlyGateWithAFluidContainer(GameTestHelper helper) {
        var juicer = place(helper);
        seedWater(helper, juicer, 1000);
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.get(helper.getLevel(),
            new com.mojang.authlib.GameProfile(java.util.UUID.fromString(
                "2560fdf3-852a-4572-9f19-58d2bf76335d"), "JuicerContainerTest"));
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        use(helper, juicer, player, .8, .8, Direction.NORTH);
        require(player.getMainHandItem().is(Items.BUCKET)
            && juicer.fluidHandler().getFluidInTank(0).getAmount() == 1000,
            "fake player bypassed the source hand-only gate through FluidUtil");
        helper.succeed();
    }

    private static ToolJuicerBlockEntity place(GameTestHelper helper) {
        var relative = new BlockPos(3, 1, 3);
        helper.setBlock(relative, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/tool_machine/32722")));
        var entity = helper.getLevel().getBlockEntity(helper.absolutePos(relative));
        require(entity instanceof ToolJuicerBlockEntity, "registered Juicer still uses a generic machine shell");
        return (ToolJuicerBlockEntity) entity;
    }
    private static void seedWater(GameTestHelper helper, ToolJuicerBlockEntity juicer, long amount) {
        var saved = juicer.saveWithoutMetadata(helper.getLevel().registryAccess());
        var data = new CompoundTag();
        data.putInt("version", 1);
        var tank = new CompoundTag();
        tank.putString("fluid_id", "minecraft:water");
        tank.putLong("amount_mb", amount);
        var tanks = new ListTag();
        tanks.add(tank);
        data.put("tanks", tanks);
        saved.put("gt6modern_juicer", data);
        juicer.loadWithComponents(saved, helper.getLevel().registryAccess());
    }
    private static void use(GameTestHelper helper, ToolJuicerBlockEntity juicer,
            net.minecraft.server.level.ServerPlayer player, double x, double z, Direction side) {
        var pos = juicer.getBlockPos();
        player.setPos(pos.getX() + 2, pos.getY() + 1, pos.getZ() + .5);
        var hit = new BlockHitResult(Vec3.atLowerCornerOf(pos).add(x, .25, z), side, pos, false);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}

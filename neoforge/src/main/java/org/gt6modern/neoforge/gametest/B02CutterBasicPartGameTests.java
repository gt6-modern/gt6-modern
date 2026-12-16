// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.item.MaterialFormStacks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02CutterBasicPartGameTests {
    private static final String ALLOY = "redstone_alloy";
    private static final int CUT_TICKS = 256;
    private static final int PRESS_TICKS = 16;

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 500)
    public void cutRedstoneAlloyAndPressBasicPart(GameTestHelper helper) {
        var level = helper.getLevel();
        var cutter = place(helper, new BlockPos(1, 1, 2), 20061);
        var press = place(helper, new BlockPos(4, 1, 2), 20231);
        var chip = form(ALLOY, "plate_gem_tiny", 8);
        var residue = form(ALLOY, "dust_tiny", 1);
        var redstone = form("redstone", "dust_tiny", 1);
        var expected = new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:standalone_multi_item_technological_30101")));
        var sequence = helper.startSequence();
        var cutterOut = cutter.itemHandler(Direction.DOWN);
        var pressOut = press.itemHandler(Direction.DOWN);
        long[] rotation = {0};
        long[] push = {0};
        long[] cutStart = {0};
        long[] pressStart = {0};
        sequence.thenWaitUntil(() -> require(cutter.observedServerTicks() > 0 && press.observedServerTicks() > 0,
            "waiting for machine bindings"))
            .thenExecute(() -> {
                add(cutter.itemHandler(Direction.UP), 0, form(ALLOY, "plate_gem", 1));
                var water = level.getCapability(Capabilities.FluidHandler.BLOCK, cutter.getBlockPos(), Direction.UP);
                require(water != null && water.fill(new FluidStack(Fluids.WATER, 256), FluidAction.EXECUTE) == 256,
                    "cutter did not take exactly 256 mB of vanilla water");
                cutStart[0] = level.getGameTime();
            }).thenWaitUntil(() -> {
                if (rotation[0] < CUT_TICKS) {
                    rotation[0] += power(helper, cutter, cutter.facing().getOpposite(),
                        StarterEnergyTypes.KINETIC_ROTATION, 32);
                }
                require(count(cutterOut, chip) == 8 && count(cutterOut, residue) == 1,
                    "waiting for eight cut chips and one alloy residue; RU packets " + rotation[0]);
            }).thenExecute(() -> {
                require(level.getGameTime() - cutStart[0] >= CUT_TICKS && rotation[0] == CUT_TICKS
                    && cutter.basicProcessing().energyBuffer().storedUnits() == 0, "cutter energy or time mismatch");
                requireEmpty(cutter.basicProcessing().inventory().inputView(), "cutter retained the plate");
                var tank = cutter.basicProcessing().fluids().inputView();
                for (int i = 0; i < tank.getTanks(); i++) {
                    require(tank.getFluidInTank(i).isEmpty(), "cutter retained water");
                }

                var cutChips = take(cutterOut, chip);
                var cutResidue = take(cutterOut, residue);
                require(ItemStack.matches(cutChips, chip) && ItemStack.matches(cutResidue, residue)
                    && !ItemStack.isSameItemSameComponents(cutResidue, redstone), "wrong physical cutter outputs");
                requireEmpty(cutterOut, "unexpected extra cutter output");

                var pressIn = press.basicProcessing().inventory().inputView();
                var sample = cutChips.split(1);
                require(cutChips.getCount() == 7, "wrong remaining chip count");
                add(pressIn, 0, form("copper", "wire_fine", 1));
                add(pressIn, 1, redstone);
                add(pressIn, 2, sample);
                pressStart[0] = level.getGameTime();
            }).thenWaitUntil(() -> {
                if (push[0] < PRESS_TICKS) {
                    push[0] += power(helper, press, Direction.UP, StarterEnergyTypes.KINETIC_PUSH, 16);
                }
                require(count(pressOut, expected) == 1, "waiting for one actual basic part; KU packets " + push[0]);
            }).thenExecute(() -> {
                require(level.getGameTime() - pressStart[0] >= PRESS_TICKS && push[0] == PRESS_TICKS
                    && press.basicProcessing().energyBuffer().storedUnits() == 0, "press energy or time mismatch");
                requireEmpty(press.basicProcessing().inventory().inputView(), "press retained a paid input");
                require(ItemStack.matches(take(pressOut, expected), expected), "wrong physical press output");
                requireEmpty(pressOut, "unexpected extra press output");
            }).thenIdle(20).thenExecute(() -> {
                requireEmpty(cutterOut, "cutter repeated the output");
                requireEmpty(pressOut, "press repeated the output");
            }).thenSucceed();
    }

    private static MachineBlockEntity place(GameTestHelper helper, BlockPos local, int id) {
        var pos = helper.absolutePos(local);
        var block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/basic_processing/" + id));
        helper.getLevel().setBlockAndUpdate(pos, block.defaultBlockState());
        var entity = helper.getLevel().getBlockEntity(pos);
        require(entity instanceof MachineBlockEntity, "missing machine " + id);
        return (MachineBlockEntity) entity;
    }

    private static ItemStack form(String material, String form, int amount) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, amount);
    }

    private static long power(GameTestHelper helper, MachineBlockEntity machine, Direction face,
            EnergyTypeId type, int size) {
        var capability = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            machine.getBlockPos(), face);
        require(capability != null && capability.energyType().equals(type), "wrong power channel: " + face);
        var response = capability.receive(new EnergyPacket(type, size, 1), false);
        require(!response.overcharged(), "source-sized packet overcharged machine");
        return response.acceptedPackets();
    }

    private static void add(IItemHandler handler, int slot, ItemStack item) {
        require(!item.isEmpty() && handler.insertItem(slot, item, false).isEmpty(), "input slot rejected: " + slot);
    }

    private static int count(IItemHandler handler, ItemStack expected) {
        int count = 0;
        for (int i = 0; i < handler.getSlots(); i++) {
            var item = handler.getStackInSlot(i);
            if (ItemStack.isSameItemSameComponents(item, expected)) count += item.getCount();
        }
        return count;
    }

    private static ItemStack take(IItemHandler handler, ItemStack expected) {
        for (int i = 0; i < handler.getSlots(); i++) {
            if (ItemStack.isSameItemSameComponents(handler.getStackInSlot(i), expected)) {
                return handler.extractItem(i, expected.getCount(), false);
            }
        }
        return ItemStack.EMPTY;
    }

    private static void requireEmpty(IItemHandler handler, String message) {
        for (int i = 0; i < handler.getSlots(); i++) require(handler.getStackInSlot(i).isEmpty(), message);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.machine.BasicProcessingMenu;
import org.gt6modern.neoforge.machine.MachineBlockEntity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02NanofabComponentSupplyGameTests {
    private static final int OUTPUT = 12;

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 240)
    public void canThreeDistinctNanofabGasEmitters(GameTestHelper helper) {
        var level = helper.getLevel();
        String[] gasNames = {"argon", "krypton", "xenon"};
        List<Runnable> packets = new ArrayList<>();
        List<Lane> lanes = new ArrayList<>();
        List<Fluid> gases = new ArrayList<>();
        List<IFluidHandler> supplies = new ArrayList<>();
        for (int i = 0; i < gasNames.length; i++) {
            var lane = placeAndOpen(helper, new BlockPos(2 + 3 * i, 1, 3), 20161);
            lanes.add(lane);
            var rear = level.getBlockState(lane.pos()).getValue(HorizontalDirectionalBlock.FACING).getOpposite();
            var input = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, lane.pos(), rear);
            require(input != null && input.energyType().equals(StarterEnergyTypes.ELECTRICITY), "missing proper Canner power");
            packets.add(() -> {
                var received = input.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 16, 1), false);
                require(received.acceptedPackets() == 1 && !received.overcharged(), "Canner refused a normal EU packet");
            });
            var gas = BuiltInRegistries.FLUID.get(ResourceLocation.fromNamespaceAndPath("gt6modern", gasNames[i]));
            gases.add(gas);
            var supply = level.getCapability(Capabilities.FluidHandler.BLOCK, lane.pos(), Direction.UP);
            require(supply != null, "missing source tank input");
            supplies.add(supply);
        }

        helper.startSequence().thenIdle(2).thenExecute(() -> {
            for (int i = 0; i < lanes.size(); i++) {
                var lane = lanes.get(i);
                var gas = gases.get(i);
                load(lane, 0, component(11000));
                require(supplies.get(i).fill(new FluidStack(gas, 999), IFluidHandler.FluidAction.EXECUTE) == 999,
                    "insufficient-volume fixture admission failed");
                packets.get(i).run();
            }
        }).thenIdle(4).thenExecute(() -> {
            for (int i = 0; i < lanes.size(); i++) {
                var lane = lanes.get(i);
                lane.menu().broadcastChanges();
                require(ItemStack.matches(component(11000), lane.menu().getSlot(0).getItem())
                    && lane.menu().getSlot(OUTPUT).getItem().isEmpty()
                    && lane.menu().displayedFluid(0).getFluid() == gases.get(i)
                    && lane.menu().displayedFluid(0).getAmount() == 999, "underfilled tank spent input");
                require(supplies.get(i).fill(new FluidStack(gases.get(i), 2), IFluidHandler.FluidAction.EXECUTE) == 2,
                    "could not complete gas supply");
            }
        }).thenExecuteFor(127, () -> packets.forEach(Runnable::run)).thenWaitUntil(() -> {
            for (int i = 0; i < lanes.size(); i++)
                require(ItemStack.matches(component(11003 + i), lanes.get(i).menu().getSlot(OUTPUT).getItem()),
                    "wrong or still-pending filled emitter for " + gasNames[i]);
        }).thenExecute(() -> {
            for (int i = 0; i < lanes.size(); i++) {
                var lane = lanes.get(i);
                lane.menu().broadcastChanges();
                require(lane.menu().getSlot(0).getItem().isEmpty()
                    && lane.menu().displayedFluid(0).getFluid() == gases.get(i)
                    && lane.menu().displayedFluid(0).getAmount() == 1
                    && lane.host().basicProcessing().energyBuffer().storedUnits() == 0,
                    "Canner did not debit exactly the required item, gas and energy");
                collectExactlyOnce(lane, component(11003 + i));
            }
        }).thenSucceed();
    }

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 100)
    public void pressSapphireProcessorFromExactlyTwoParts(GameTestHelper helper) {
        var lane = placeAndOpen(helper, new BlockPos(3, 1, 3), 20231);
        var energy = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, lane.pos(), Direction.UP);
        require(energy != null && energy.energyType().equals(StarterEnergyTypes.KINETIC_PUSH), "missing top Press power");
        Runnable offer = () -> {
            var received = energy.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, 16, 1), false);
            require(received.acceptedPackets() == 1 && !received.overcharged(), "Press refused normal KU");
        };
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            load(lane, 1, component(30404));
            offer.run();
        }).thenIdle(4).thenExecute(() -> {
            require(ItemStack.matches(component(30404), lane.menu().getSlot(1).getItem())
                && lane.menu().getSlot(OUTPUT).getItem().isEmpty(), "missing socket spent sapphire circuit");
            load(lane, 0, component(30500));
        }).thenExecuteFor(15, offer).thenWaitUntil(() -> require(
            ItemStack.matches(component(30504), lane.menu().getSlot(OUTPUT).getItem()), "waiting for paid sapphire processor"
        )).thenExecute(() -> {
            require(lane.menu().getSlot(0).getItem().isEmpty() && lane.menu().getSlot(1).getItem().isEmpty()
                && lane.host().basicProcessing().energyBuffer().storedUnits() == 0, "Press failed item or energy conservation");
            collectExactlyOnce(lane, component(30504));
        }).thenSucceed();
    }

    private static Lane placeAndOpen(GameTestHelper helper, BlockPos rel, int machine) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(rel);
        var id = ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/basic_processing/" + machine);
        level.setBlockAndUpdate(pos, BuiltInRegistries.BLOCK.get(id).defaultBlockState());
        require(level.getBlockEntity(pos) instanceof MachineBlockEntity, "machine fixture not present " + id);
        var host = (MachineBlockEntity) level.getBlockEntity(pos);
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getCenter().add(0, 0, 2));
        player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(pos.getCenter().add(0, .5, 0), Direction.UP, pos, false));
        require(player.containerMenu instanceof BasicProcessingMenu, "actual menu did not open " + id);
        return new Lane(pos, host, player, (BasicProcessingMenu) player.containerMenu);
    }

    private static void load(Lane lane, int slot, ItemStack input) {
        require(!input.isEmpty(), "registered component fixture missing");
        lane.menu().setCarried(input.copy());
        lane.menu().clicked(slot, 0, ClickType.PICKUP, lane.player());
        require(lane.menu().getCarried().isEmpty() && ItemStack.matches(input, lane.menu().getSlot(slot).getItem()),
            "player menu refused input at slot " + slot);
    }

    private static void collectExactlyOnce(Lane lane, ItemStack expected) {
        require(!lane.menu().quickMoveStack(lane.player(), OUTPUT).isEmpty()
            && lane.menu().getSlot(OUTPUT).getItem().isEmpty()
            && lane.menu().quickMoveStack(lane.player(), OUTPUT).isEmpty()
            && lane.player().getInventory().countItem(expected.getItem()) == 1, "missing, incorrect, or duplicated output");
        lane.player().closeContainer();
    }

    private static ItemStack component(int meta) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(
            "gt6modern", "standalone_multi_item_technological_" + meta)));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private record Lane(BlockPos pos, MachineBlockEntity host, ServerPlayer player, BasicProcessingMenu menu) {}
}

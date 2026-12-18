// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02GoodCircuitGameTests {
    private static final String TIN = "molten_tin";
    private static final int SOLDER_MB = 72;

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 550)
    public void pressAndSolderGoodCircuit(GameTestHelper helper) {
        var parts = List.of(form(helper, "copper", "wire_fine", 1),
            form(helper, "red_alloy", "wire_fine", 1),
            form(helper, "redstone_alloy", "plate_gem_tiny", 1));
        var tin = List.of(new FluidVolume(FluidId.gt6Modern(TIN), SOLDER_MB));
        require(hasOutput(helper, StarterRecipeMaps.PRESS, parts, List.of(), 30102, 16),
            "published Good part recipe missing");
        require(!hasOutput(helper, StarterRecipeMaps.PRESS, parts.subList(0, 2), List.of(), 30102, 16),
            "published recipe must require the chip");
        require(!hasOutput(helper, StarterRecipeMaps.PRESS, List.of(tech(30002, 1), tech(30102, 3)),
            List.of(), 30202, 16), "three parts must not make a Good board");
        require(hasOutput(helper, StarterRecipeMaps.BATH, List.of(tech(30202, 1)), tin, 30302, 0),
            "published Good board tin bath missing");
        require(!hasOutput(helper, StarterRecipeMaps.BATH, List.of(tech(30202, 1)),
            List.of(new FluidVolume(FluidId.gt6Modern(TIN), SOLDER_MB - 1)), 30302, 0),
            "71 mB must not make a Good circuit");

        var press = place(helper, new BlockPos(1, 1, 2), 20231);
        var bath = place(helper, new BlockPos(4, 1, 2), 22002);
        helper.startSequence().thenWaitUntil(() -> require(press.observedServerTicks() > 0
                && bath.observedServerTicks() > 0, "waiting for real machine ticks"))
            .thenExecute(() -> pressParts(helper, press, parts, ItemStack.EMPTY,
                paid -> runMachine(helper, press, List.of(tech(30002, 1), paid), tech(30202, 1), false,
                    Direction.UP, StarterEnergyTypes.KINETIC_PUSH, 64,
                    board -> runMachine(helper, bath, List.of(board), tech(30302, 1), true,
                        Direction.UP, StarterEnergyTypes.KINETIC_PUSH, 0, circuit -> helper.succeed()))));
    }

    private static void pressParts(GameTestHelper helper, MachineBlockEntity press, List<ItemStack> inputs,
            ItemStack paid, Consumer<ItemStack> next) {
        runMachine(helper, press, inputs, tech(30102, 1), false, Direction.UP,
            StarterEnergyTypes.KINETIC_PUSH, 16, result -> {
                var parts = paid.isEmpty() ? result : paid.copyWithCount(paid.getCount() + result.getCount());
                if (parts.getCount() == 4) next.accept(parts);
                else pressParts(helper, press, inputs, parts, next);
            });
    }

    private static ItemStack form(GameTestHelper helper, String material, String form, int count) {
        var result = CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(material), form, count).orElseThrow();
        return new ItemStackRecipeAdapter().toMinecraftOutput(result, helper.getLevel().registryAccess());
    }

    private static boolean hasOutput(GameTestHelper helper, RecipeMapId map, List<ItemStack> inputs,
            List<FluidVolume> fluids, int output, int rate) {
        var registries = helper.getLevel().registryAccess();
        var adapter = new ItemStackRecipeAdapter();
        var semantic = inputs.stream().map(stack -> adapter.toRecipeInput(stack, registries).orElseThrow()).toList();
        return UniversalProcessingRecipeManager.instance().index(registries)
            .findMachineDriven(map, 0, semantic, fluids, rate)
            .filter(match -> match.recipe().itemOutputs().size() == 1
                && ItemStack.matches(adapter.toMinecraftOutput(match.recipe().itemOutputs().getFirst(),
                    registries), tech(output, 1))).isPresent();
    }

    private static MachineBlockEntity place(GameTestHelper helper, BlockPos local, int id) {
        var block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/basic_processing/" + id));
        require(block != Blocks.AIR, "missing machine fixture " + id);
        var pos = helper.absolutePos(local);
        helper.getLevel().setBlockAndUpdate(pos, block.defaultBlockState());
        var host = helper.getLevel().getBlockEntity(pos);
        require(host instanceof MachineBlockEntity, "missing machine entity " + id);
        return (MachineBlockEntity) host;
    }

    private static void runMachine(GameTestHelper helper, MachineBlockEntity host, List<ItemStack> inputs,
            ItemStack expected, boolean soldering, Direction powerFace, EnergyTypeId power, int packetCount,
            Consumer<ItemStack> next) {
        var runtime = host.basicProcessing();
        var input = runtime.inventory().inputView();
        var output = runtime.inventory().outputView();
        for (int slot = 0; slot < inputs.size(); slot++) {
            require(input.insertItem(slot, inputs.get(slot).copy(), false).isEmpty(), "paid input rejected: " + slot);
        }
        var tank = runtime.fluids().inputView();
        if (soldering) {
            var tin = BuiltInRegistries.FLUID.get(ResourceLocation.parse("gt6modern:" + TIN));
            require(tank.fill(new FluidStack(tin, SOLDER_MB + 1), IFluidHandler.FluidAction.EXECUTE) == SOLDER_MB + 1,
                "molten tin fixture was not admitted");
        }
        var ku = packetCount == 0 ? null : helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            host.getBlockPos(), powerFace);
        require(packetCount == 0 || ku != null && ku.energyType().equals(power),
            "machine did not expose source power on " + powerFace);
        var paidPackets = new long[1];
        helper.startSequence().thenWaitUntil(() -> {
            if (!output.getStackInSlot(0).isEmpty()) return;
            if (ku != null && paidPackets[0] < packetCount) {
                var response = ku.receive(new EnergyPacket(ku.energyType(), 16, 1), false);
                require(!response.overcharged(), "source packet overcharged press");
                paidPackets[0] += response.acceptedPackets();
            }
            require(false, "waiting for " + expected + " at progress " + runtime.state().progressTicks()
                + " with " + paidPackets[0] + " paid packets");
        }).thenExecute(() -> {
            require(ItemStack.matches(output.getStackInSlot(0), expected), "wrong output for " + expected);
            for (int slot = 0; slot < inputs.size(); slot++) {
                require(input.getStackInSlot(slot).isEmpty(), "input was not spent: " + slot);
            }
            require(paidPackets[0] == packetCount && runtime.energyBuffer().storedUnits() == 0,
                "unexpected power accounting");
            if (soldering) {
                int remaining = 0;
                for (int slot = 0; slot < tank.getTanks(); slot++) remaining += tank.getFluidInTank(slot).getAmount();
                require(remaining == 1, "expected exactly 72 mB of tin to be spent");
            }
            var taken = output.extractItem(0, 64, false);
            require(ItemStack.matches(taken, expected)
                && output.extractItem(0, 64, false).isEmpty(), "wrong paid extraction or duplicated output");
            next.accept(taken);
        });
    }

    private static ItemStack tech(int meta, int count) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(
            "gt6modern:standalone_multi_item_technological_" + meta)), count);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}

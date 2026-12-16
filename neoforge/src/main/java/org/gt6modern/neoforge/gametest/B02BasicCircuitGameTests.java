// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.ArrayList;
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
public final class B02BasicCircuitGameTests {
    private static final String TIN = "molten_tin";
    private static final int SOLDER_MB = 72;

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 550)
    public void pressAndSolderBasicCircuit(GameTestHelper helper) {
        var missing = new ArrayList<String>();
        if (!hasOutput(helper, StarterRecipeMaps.PRESS, List.of(tech(30000, 1), tech(30001, 1)),
                List.of(), 30002, 16)) missing.add("copper circuit plate");
        if (!hasOutput(helper, StarterRecipeMaps.PRESS, List.of(tech(30002, 1), tech(30101, 4)),
                List.of(), 30201, 16)) missing.add("basic board");
        for (String solder : List.of("molten_lead", TIN, "molten_soldering_alloy")) {
            if (!hasOutput(helper, StarterRecipeMaps.BATH, List.of(tech(30201, 1)),
                    List.of(new FluidVolume(FluidId.gt6Modern(solder), SOLDER_MB)),
                    30301, 0)) missing.add("basic circuit with " + solder);
        }
        require(missing.isEmpty(), "missing recipes in loaded machine index: " + missing);

        var press = place(helper, new BlockPos(1, 1, 2), 20231);
        var bath = place(helper, new BlockPos(4, 1, 2), 22002);
        helper.startSequence().thenWaitUntil(() -> require(press.observedServerTicks() > 0
            && bath.observedServerTicks() > 0, "machine hosts have not ticked")).thenExecute(() ->
                run(helper, press, List.of(tech(30000, 1), tech(30001, 1)), 30002, false, plate ->
                    run(helper, press, List.of(plate, tech(30101, 4)), 30201, false, board ->
                        run(helper, bath, List.of(board), 30301, true, circuit -> {
                            require(ItemStack.matches(circuit, tech(30301, 1)), "wrong circuit from bath");
                            helper.succeed();
                        }))));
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

    private static void run(GameTestHelper helper, MachineBlockEntity host, List<ItemStack> inputs,
            int expected, boolean soldering, Consumer<ItemStack> next) {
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
        var ku = soldering ? null : helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            host.getBlockPos(), Direction.UP);
        require(soldering || ku != null && ku.energyType().equals(StarterEnergyTypes.KINETIC_PUSH),
            "press top did not expose source KU");
        new Runnable() {
            private long paidPackets;

            @Override public void run() {
                var actual = output.getStackInSlot(0);
                if (!actual.isEmpty()) {
                    require(ItemStack.matches(actual, tech(expected, 1)), "wrong output for " + expected);
                    for (int slot = 0; slot < inputs.size(); slot++) {
                        require(input.getStackInSlot(slot).isEmpty(), "input was not spent: " + slot);
                    }
                    require(paidPackets == (soldering ? 0 : 64) && runtime.energyBuffer().storedUnits() == 0,
                        "unexpected power accounting");
                    if (soldering) {
                        int remaining = 0;
                        for (int slot = 0; slot < tank.getTanks(); slot++) remaining += tank.getFluidInTank(slot).getAmount();
                        require(remaining == 1, "expected exactly 72 mB of tin to be spent");
                    }
                    var taken = output.extractItem(0, 64, false);
                    require(ItemStack.matches(taken, tech(expected, 1))
                        && output.extractItem(0, 64, false).isEmpty(), "wrong paid extraction or duplicated output");
                    next.accept(taken);
                    return;
                }
                if (ku != null && paidPackets < 64) {
                    var response = ku.receive(new EnergyPacket(ku.energyType(), 16, 1), false);
                    require(!response.overcharged(), "source packet overcharged press");
                    paidPackets += response.acceptedPackets();
                }
                helper.runAfterDelay(1, this);
            }
        }.run();
    }

    private static ItemStack tech(int meta, int count) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(
            "gt6modern:standalone_multi_item_technological_" + meta)), count);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}

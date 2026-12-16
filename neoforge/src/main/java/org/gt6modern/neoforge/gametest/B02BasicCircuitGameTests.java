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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.BlockHitResult;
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
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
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

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 700)
    public void makeBasicCircuitInputs(GameTestHelper helper) {
        var level = helper.getLevel();
        var fine = form(helper, "copper", "wire_fine", 1);
        var dust = form(helper, "redstone", "dust_tiny", 1);
        var chip = form(helper, "redstone_alloy", "plate_gem_tiny", 1);
        var missing = new ArrayList<String>();
        if (level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream().noneMatch(
                h -> h.value().getResultItem(level.registryAccess()).is(tech(30001, 1).getItem()))) {
            missing.add("copper wiring");
        }
        if (!hasOutput(helper, StarterRecipeMaps.PRESS, List.of(fine, dust, chip), List.of(), 30101, 16)) {
            missing.add("basic circuit part");
        }
        require(missing.isEmpty(), "missing recipes in loaded workbench/press: " + missing);

        var mill = place(helper, new BlockPos(1, 1, 2), 20151);
        var press = place(helper, new BlockPos(4, 1, 2), 20231);
        var bath = place(helper, new BlockPos(4, 1, 4), 22002);
        var back = level.getBlockState(mill.getBlockPos()).getValue(HorizontalDirectionalBlock.FACING).getOpposite();
        var rotation = StarterEnergyTypes.KINETIC_ROTATION;
        helper.startSequence().thenWaitUntil(() -> require(mill.observedServerTicks() > 0
            && press.observedServerTicks() > 0 && bath.observedServerTicks() > 0, "waiting for real machine ticks"))
            .thenExecute(() -> runMachine(helper, mill, List.of(form(helper, "copper", "stick_long", 1)),
                fine.copyWithCount(8), false, back, rotation, 16, wiringWire -> {
                    var wiring = makeWiring(helper, wiringWire);
                    runMachine(helper, mill, List.of(form(helper, "copper", "stick", 1)), fine.copyWithCount(4),
                        false, back, rotation, 8, partWire -> makeParts(helper, press, partWire, dust, chip,
                            0, ItemStack.EMPTY, parts -> run(helper, press, List.of(tech(30000, 1), wiring),
                                30002, false, plate -> run(helper, press, List.of(plate, parts), 30201, false,
                                    board -> run(helper, bath, List.of(board), 30301, true, circuit -> {
                                        require(ItemStack.matches(circuit, tech(30301, 1)), "wrong finished circuit");
                                        helper.succeed();
                                    })))));
                }));
    }

    private static void makeParts(GameTestHelper helper, MachineBlockEntity press, ItemStack wire,
            ItemStack dust, ItemStack chip, int finished, ItemStack parts, Consumer<ItemStack> next) {
        require(wire.getCount() == 4 - finished, "wire was lost or duplicated");
        if (finished == 4) {
            next.accept(parts);
            return;
        }
        var one = wire.split(1);
        runMachine(helper, press, List.of(one, dust, chip), tech(30101, 1), false,
            Direction.UP, StarterEnergyTypes.KINETIC_PUSH, 16, newPart -> {
                require(ItemStack.matches(newPart, tech(30101, 1)), "wrong paid part");
                nextPart(helper, press, wire, dust, chip, finished, parts, newPart, next);
            });
    }

    private static void nextPart(GameTestHelper helper, MachineBlockEntity press, ItemStack wire,
            ItemStack dust, ItemStack chip, int finished, ItemStack parts, ItemStack newPart,
            Consumer<ItemStack> next) {
        if (parts.isEmpty()) parts = newPart;
        else parts.grow(newPart.getCount());
        makeParts(helper, press, wire, dust, chip, finished + 1, parts, next);
    }

    private static ItemStack makeWiring(GameTestHelper helper, ItemStack wires) {
        var level = helper.getLevel();
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var table = helper.absolutePos(new BlockPos(2, 1, 1));
        level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(table.getCenter().add(0, 0, 1));
        player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(table.getCenter(), Direction.UP, table, false));
        require(player.containerMenu instanceof CraftingMenu, "crafting table did not open");
        var menu = (CraftingMenu) player.containerMenu;
        var cutter = level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b02/iron_wirecutter"))
            .orElseThrow().value().getResultItem(level.registryAccess()).copy();
        long wear = ToolItemStateAdapter.read(cutter).orElseThrow().damage();
        for (int slot = 1; slot <= 9; slot++) {
            menu.getSlot(slot).set(slot == 5 ? cutter : wires.split(1));
        }
        require(wires.isEmpty(), "eight actual fine wires were not transferred");
        require(ItemStack.matches(menu.getSlot(0).getItem(), tech(30001, 1)), "bad wiring workbench preview");
        menu.clicked(0, 0, ClickType.PICKUP, player);
        var taken = menu.getCarried();
        require(ItemStack.matches(taken, tech(30001, 1)), "wrong paid wiring output");
        for (int slot = 1; slot <= 9; slot++) {
            if (slot != 5) require(menu.getSlot(slot).getItem().isEmpty(), "fine wire not spent");
        }
        require(ToolItemStateAdapter.read(menu.getSlot(5).getItem()).orElseThrow().damage() > wear,
            "wire cutter did not pay wear");
        menu.setCarried(ItemStack.EMPTY);
        player.closeContainer();
        return taken;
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

    private static void run(GameTestHelper helper, MachineBlockEntity host, List<ItemStack> inputs,
            int expected, boolean soldering, Consumer<ItemStack> next) {
        runMachine(helper, host, inputs, tech(expected, 1), soldering, Direction.UP,
            StarterEnergyTypes.KINETIC_PUSH, soldering ? 0 : 64, next);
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

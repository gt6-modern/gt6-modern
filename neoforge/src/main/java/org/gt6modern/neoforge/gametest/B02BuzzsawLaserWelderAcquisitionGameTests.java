// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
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
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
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
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.machine.MachineBlockEntity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02BuzzsawLaserWelderAcquisitionGameTests {
    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 650)
    public void b02CraftPlaceAndCutWithBronzeBuzzsaw(GameTestHelper helper) {
        var workbench = workbench(helper);
        var wrench = tool(helper, "iron_wrench");
        var gear = workbench.take(grid(0, form("bronze", "plate"), 4, tool(helper, "iron_hardhammer")),
            form("bronze", "gear_gt_small"), Set.of(4));
        var otherGear = workbench.take(grid(0, form("bronze", "plate"), 4, tool(helper, "iron_hardhammer")),
            form("bronze", "gear_gt_small"), Set.of(4));
        var casing = craftCasing(workbench, wrench.copy(), "bronze", "plate_double", "casing_machine_double");
        var steel = form("steel", "plate");
        var blade = workbench.take(grid(0, wrench.copy(), 1, steel.copy(), 2, tool(helper, "iron_hardhammer"),
            3, steel.copy(), 5, steel.copy(), 6, tool(helper, "iron_file"), 7, steel.copy(),
            8, tool(helper, "iron_wirecutter")), form("steel", "tool_head_buzz_saw"), Set.of(0, 2, 6, 8));
        var machine = item("machine/basic_processing/20061");
        var dust = form("diamond", "dust");
        var parts = grid(0, dust, 1, blade, 2, gear, 3, wrench, 4, casing, 5, otherGear);
        workbench.reject(parts, 4, form("bronze", "casing_machine"), machine);
        var cutter = place(helper, workbench.player(), workbench.take(parts, machine, Set.of(3)));
        var level = helper.getLevel();
        var chip = MaterialFormStacks.create(MaterialId.gt6Modern("redstone_alloy"), "plate_gem_tiny", 8);
        var residue = form("redstone_alloy", "dust_tiny");
        long[] packets = {0};
        helper.startSequence().thenWaitUntil(() -> require(cutter.observedServerTicks() > 0, "waiting for cutter binding"))
            .thenExecute(() -> {
                insert(cutter, 0, form("redstone_alloy", "plate_gem"));
                var water = level.getCapability(Capabilities.FluidHandler.BLOCK, cutter.getBlockPos(), Direction.UP);
                require(water != null && water.fill(new FluidStack(Fluids.WATER, 256), FluidAction.EXECUTE) == 256,
                    "crafted cutter rejected its 256 mB input");
            }).thenWaitUntil(() -> {
                if (packets[0] < 256) {
                    packets[0] += power(helper, cutter, cutter.facing().getOpposite(), StarterEnergyTypes.KINETIC_ROTATION, 32);
                }
                var output = cutter.itemHandler(Direction.DOWN);
                require(count(output, chip) == 8 && count(output, residue) == 1, "waiting for the paid cut");
            }).thenExecute(() -> {
                require(packets[0] == 256, "cutter completed without the source-sized payment");
                requireEmpty(cutter.basicProcessing().inventory().inputView(), "cutting did not spend its plate");
                var tank = cutter.basicProcessing().fluids().inputView();
                for (int i = 0; i < tank.getTanks(); i++) {
                    require(tank.getFluidInTank(i).isEmpty(), "cutter did not spend all 256 mB of water");
                }
                takeProduct(cutter.itemHandler(Direction.DOWN), chip);
                takeProduct(cutter.itemHandler(Direction.DOWN), residue);
            }).thenIdle(10).thenExecute(() ->
                requireEmpty(cutter.itemHandler(Direction.DOWN), "cutter produced a duplicate")).thenSucceed();
    }

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 4500)
    public void b02CraftPlaceAndWeldWithLvLaserWelder(GameTestHelper helper) {
        var workbench = workbench(helper);
        var hammer = tool(helper, "iron_hardhammer");
        var gearGrid = grid(0, form("steel", "plate"), 4, hammer);
        var steelGear = form("steel", "gear_gt_small");
        var first = workbench.take(gearGrid, steelGear, Set.of(4));
        var second = workbench.take(gearGrid, steelGear, Set.of(4));
        require(ItemStack.isSameItemSameComponents(first, second), "created gears differ in material");
        first.grow(second.getCount());
        var level = helper.getLevel();
        // Legacy Handlers:722 coats the existing steel prefix; coated stock cannot use the hand gear rule.
        // The already-obtainable Bath and 32 mB molten zinc are fixtures. Its output, not a pre-supplied
        // galvanized gear, is what enters the actual Welder workbench.
        var bathPos = helper.absolutePos(new BlockPos(1, 1, 3));
        var bathBlock = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/basic_processing/22002"));
        level.setBlockAndUpdate(bathPos, bathBlock.defaultBlockState());
        require(level.getBlockEntity(bathPos) instanceof MachineBlockEntity, "Bath fixture is not a real machine");
        var bath = (MachineBlockEntity) level.getBlockEntity(bathPos);
        var plated = form("steel_galvanized", "gear_gt_small");
        plated.setCount(2);
        var welder = new MachineBlockEntity[1];
        var finish = form("bronze", "casing_machine");
        helper.startSequence().thenWaitUntil(() -> require(bath.observedServerTicks() > 0, "waiting for Bath binding"))
            .thenExecute(() -> {
                var zinc = BuiltInRegistries.FLUID.get(ResourceLocation.parse("gt6modern:molten_zinc"));
                var port = level.getCapability(Capabilities.FluidHandler.BLOCK, bathPos, Direction.UP);
                require(port != null && port.fill(new FluidStack(zinc, 32), FluidAction.EXECUTE) == 32,
                    "Bath refused 2 × 16 mB molten zinc");
                insert(bath, 0, first);
            }).thenWaitUntil(() -> require(count(bath.basicProcessing().inventory().outputView(), plated) == 2,
                "waiting for two zinc-coated steel gears"))
            .thenExecute(() -> {
                var runtime = bath.basicProcessing();
                var out = runtime.inventory().outputView();
                var gears = out.extractItem(0, 2, false);
                require(ItemStack.matches(plated, gears), "Bath output was not two galvanized gears");
                requireEmpty(out, "Bath produced an extra item");
                requireEmpty(runtime.inventory().inputView(), "Bath retained uncoated gears");
                var tank = runtime.fluids().inputView();
                for (int t = 0; t < tank.getTanks(); t++) {
                    require(tank.getFluidInTank(t).isEmpty(), "Bath did not debit both zinc charges");
                }
                welder[0] = craftWelder(helper, workbench, gears.split(1), gears);
            }).thenWaitUntil(() -> require(welder[0].observedServerTicks() > 0, "waiting for Welder binding"))
            .thenExecute(() -> {
                // Bronze plate/long rod and LU at the already-supported top inlet are operating fixtures.
                insert(welder[0], 0, MaterialFormStacks.create(MaterialId.gt6Modern("bronze"), "plate", 6));
                insert(welder[0], 1, MaterialFormStacks.create(MaterialId.gt6Modern("bronze"), "stick_long", 2));
            }).thenWaitUntil(() -> {
                power(helper, welder[0], Direction.UP, StarterEnergyTypes.LIGHT, 16);
                require(count(welder[0].itemHandler(Direction.DOWN), finish) == 1, "waiting for the paid weld");
            }).thenExecute(() -> {
                requireEmpty(welder[0].basicProcessing().inventory().inputView(), "Welder retained paid plate and rod");
                takeProduct(welder[0].itemHandler(Direction.DOWN), finish);
            }).thenIdle(10).thenExecute(() ->
                requireEmpty(welder[0].itemHandler(Direction.DOWN), "Welder produced a duplicate")).thenSucceed();
    }

    private static MachineBlockEntity craftWelder(GameTestHelper helper, Workbench workbench,
            ItemStack gear, ItemStack otherGear) {
        String metal = "steel_galvanized";
        var screw = form(metal, "screw");
        var casing = craftCasing(workbench, tool(helper, "iron_wrench"), metal, "plate", "casing_machine");
        var lens = workbench.take(grid(0, form("yellow_sapphire", "plate_gem"), 4, tool(helper, "iron_file")),
            form("yellow_sapphire", "lens"), Set.of(4));
        var circuit = item("standalone_multi_item_technological_30301");
        var machine = item("machine/basic_processing/20331");
        var parts = grid(0, screw, 1, lens, 2, screw.copy(), 3, gear, 4, new ItemStack(Items.YELLOW_TERRACOTTA),
            5, otherGear, 6, circuit, 7, casing, 8, circuit.copy());
        workbench.reject(parts, 1, form("sapphire", "lens"), machine);
        workbench.reject(parts, 6, ItemStack.EMPTY, machine);
        return place(helper, workbench.player(), workbench.take(parts, machine, Set.of()));
    }

    private static ItemStack craftCasing(Workbench workbench, ItemStack wrench, String metal, String plate, String casing) {
        var panel = form(metal, plate);
        var rod = form(metal, "stick_long");
        return workbench.take(grid(0, rod, 1, panel, 2, panel.copy(), 3, panel.copy(), 4, wrench, 5, panel.copy(),
            6, panel.copy(), 7, panel.copy(), 8, rod.copy()), form(metal, casing), Set.of(4));
    }

    private static Workbench workbench(GameTestHelper helper) {
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        var table = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.getLevel().setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(table.getCenter().add(1, 0, 0));
        player.gameMode.useItemOn(player, player.serverLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(table.getCenter().add(0, .5, 0), Direction.UP, table, false));
        require(player.containerMenu instanceof CraftingMenu, "survival workbench did not open");
        return new Workbench(player, (CraftingMenu) player.containerMenu);
    }

    private record Workbench(ServerPlayer player, CraftingMenu menu) {
        void reject(List<ItemStack> parts, int slot, ItemStack wrong, ItemStack forbidden) {
            var bad = new ArrayList<>(parts);
            bad.set(slot, wrong);
            fill(bad);
            require(!menu.getSlot(0).getItem().is(forbidden.getItem()), "accepted wrong machine part in slot " + slot);
        }

        ItemStack take(List<ItemStack> parts, ItemStack expected, Set<Integer> tools) {
            fill(parts);
            require(ItemStack.matches(expected, menu.getSlot(0).getItem()), "no source preview for " + expected);
            menu.clicked(0, 0, ClickType.PICKUP, player);
            var paid = menu.getCarried();
            require(ItemStack.matches(expected, paid), "paid take did not return " + expected);
            menu.setCarried(ItemStack.EMPTY);
            for (int i = 0; i < parts.size(); i++) {
                var remaining = menu.getSlot(i + 1).getItem();
                if (tools.contains(i)) {
                    require(remaining.is(parts.get(i).getItem()) && damage(remaining) > damage(parts.get(i)),
                        "tool did not pay wear at " + i);
                } else require(remaining.isEmpty(), "retained a paid ingredient at " + i);
            }
            require(menu.getSlot(0).getItem().isEmpty(), "workbench offered an unpaid second output");
            return paid;
        }

        private void fill(List<ItemStack> parts) {
            for (int i = 0; i < parts.size(); i++) menu.getSlot(i + 1).set(parts.get(i).copy());
        }
    }

    private static List<ItemStack> grid(Object... slotsAndStacks) {
        var slots = new ArrayList<ItemStack>(Collections.nCopies(9, ItemStack.EMPTY));
        for (int i = 0; i < slotsAndStacks.length; i += 2) {
            slots.set((int) slotsAndStacks[i], (ItemStack) slotsAndStacks[i + 1]);
        }
        return slots;
    }

    private static MachineBlockEntity place(GameTestHelper helper, ServerPlayer player, ItemStack stack) {
        player.closeContainer();
        var pos = helper.absolutePos(new BlockPos(3, 1, 3));
        var level = helper.getLevel();
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        player.setPos(pos.getCenter().add(2, 0, 0));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var hit = new BlockHitResult(pos.below().getCenter().add(0, .5, 0), Direction.UP, pos.below(), false);
        require(stack.getItem() instanceof BlockItem block
            && block.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, hit)).consumesAction()
            && player.getMainHandItem().isEmpty(), "survival placement did not spend the crafted machine");
        var host = level.getBlockEntity(pos);
        require(host instanceof MachineBlockEntity, "crafted item did not place the machine host");
        return (MachineBlockEntity) host;
    }

    private static void insert(MachineBlockEntity host, int slot, ItemStack stack) {
        require(host.basicProcessing().inventory().inputView().insertItem(slot, stack, false).isEmpty(),
            "machine rejected source input " + slot);
    }

    private static long power(GameTestHelper helper, MachineBlockEntity host, Direction side, EnergyTypeId type, int size) {
        var input = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, host.getBlockPos(), side);
        require(input != null && input.energyType().equals(type), "missing source power at " + side);
        var received = input.receive(new EnergyPacket(type, size, 1), false);
        require(!received.overcharged(), "source packet overcharged machine");
        return received.acceptedPackets();
    }

    private static int count(IItemHandler inventory, ItemStack expected) {
        int count = 0;
        for (int i = 0; i < inventory.getSlots(); i++) {
            var stack = inventory.getStackInSlot(i);
            if (ItemStack.isSameItemSameComponents(expected, stack)) count += stack.getCount();
        }
        return count;
    }

    private static void takeProduct(IItemHandler inventory, ItemStack expected) {
        for (int i = 0; i < inventory.getSlots(); i++) {
            if (ItemStack.isSameItemSameComponents(expected, inventory.getStackInSlot(i))) {
                require(ItemStack.matches(expected, inventory.extractItem(i, expected.getCount(), false)),
                    "wrong paid output");
                return;
            }
        }
        throw new GameTestAssertException("missing paid output " + expected);
    }

    private static void requireEmpty(IItemHandler inventory, String message) {
        for (int i = 0; i < inventory.getSlots(); i++) require(inventory.getStackInSlot(i).isEmpty(), message);
    }

    private static ItemStack form(String material, String path) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material), path, 1);
    }

    private static ItemStack item(String path) {
        var stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:" + path)));
        require(!stack.isEmpty(), "source item missing: " + path);
        return stack;
    }

    private static ItemStack tool(GameTestHelper helper, String path) {
        var level = helper.getLevel();
        return level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b02/" + path))
            .orElseThrow().value().getResultItem(level.registryAccess()).copy();
    }

    private static long damage(ItemStack tool) {
        return ToolItemStateAdapter.read(tool).orElseThrow().damage();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}

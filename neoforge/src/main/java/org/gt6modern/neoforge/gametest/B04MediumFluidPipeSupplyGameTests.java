// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * B04: real Welder (basic_processing/20333) supplies the four medium fluid pipes used to
 * craft one long distance pipeline segment through the real CraftingMenu.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04MediumFluidPipeSupplyGameTests {

    private static final String TEMPLATE =
            "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final ResourceLocation WELDER_ID =
            ResourceLocation.parse("gt6modern:machine/basic_processing/20333");

    private record PipeCase(String name, String pipeId, String segmentId, int durationTicks) {}

    private static MaterialId mat(String path) {
        return MaterialId.gt6Modern(path);
    }

    private static ItemStack item(String id) {
        Item it = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        if (it == null || it == net.minecraft.world.item.Items.AIR) {
            throw new IllegalStateException("missing item " + id);
        }
        return new ItemStack(it);
    }

    private static ItemStack wrench() {
        ItemStack wrench = item("gt6modern:standalone_tool_wrench");
        ToolItemStateAdapter.write(wrench, new ToolItemState(
                1, mat("steel"), mat("spruce"),
                100_000, 5_000, 0, 0, 0, "default"));
        wrench.set(DataComponents.CUSTOM_NAME, Component.literal("pipeline wrench"));
        return wrench;
    }

    private static void setGridSlot(CraftingMenu menu, int gridIndex, ItemStack stack) {
        menu.getSlot(gridIndex + 1).set(stack);
    }

    private static PipeCase stainless() {
        return new PipeCase("stainless_steel",
                "gt6modern:transport/fluid_pipe/26162",
                "gt6modern:long_distance_fluid_pipeline/stainless_steel",
                576);
    }

    private static PipeCase tungsten() {
        return new PipeCase("tungsten",
                "gt6modern:transport/fluid_pipe/26202",
                "gt6modern:long_distance_fluid_pipeline/tungsten",
                768);
    }

    private static PipeCase adamantium() {
        return new PipeCase("adamantium",
                "gt6modern:transport/fluid_pipe/26302",
                "gt6modern:long_distance_fluid_pipeline/adamantium",
                1152);
    }

    private static PipeCase draconium() {
        return new PipeCase("draconium",
                "gt6modern:transport/fluid_pipe/26382",
                "gt6modern:long_distance_fluid_pipeline/draconium",
                960);
    }

    private static EnergyPacket lightPacket(int count) {
        return new EnergyPacket(EnergyTypeId.gt6Modern("light"), 512, count);
    }

    private static EnergyPacket electricityPacket(int count) {
        return new EnergyPacket(EnergyTypeId.gt6Modern("electricity"), 512, count);
    }

    /**
     * Shared native driver for one exact pipe case.
     */
    private void runWelderToSegment(GameTestHelper helper, PipeCase pipeCase) {
        ServerLevel level = helper.getLevel();
        BlockPos machinePos = new BlockPos(2, 1, 2);
        BlockPos tablePos = new BlockPos(3, 1, 3);

        if (!BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(pipeCase.pipeId()))) {
            throw new GameTestAssertException("source medium pipe item is not registered: "
                    + pipeCase.pipeId());
        }
        if (!BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(pipeCase.segmentId()))) {
            throw new GameTestAssertException("source segment item is not registered: "
                    + pipeCase.segmentId());
        }

        helper.setBlock(machinePos, Gt6Blocks.machineBlocks().get(WELDER_ID).get()
                .defaultBlockState());

        // 4 cycles need 4 * duration * 16 LU total; the exact source unit totals are all
        // divisible by 512, so the exact packet count is accepted in one charge.
        int totalLu = 4 * pipeCase.durationTicks() * 16;
        int packets = totalLu / 512;
        int waitTicks = 4 * pipeCase.durationTicks() + 10;

        helper.startSequence().thenIdle(1).thenExecute(() -> {
            MachineBlockEntity machine = (MachineBlockEntity) helper.getBlockEntity(machinePos);
            var inputs = machine.itemHandler(net.minecraft.core.Direction.UP);
            for (int i = 0; i < 12; i++) {
                if (!inputs.insertItem(0,
                        MaterialFormStacks.create(mat(pipeCase.name()), "plate_curved", 1), false)
                        .isEmpty()) {
                    throw new GameTestAssertException("Welder did not admit curved plate " + i
                            + " in " + pipeCase.name());
                }
            }

            // Wrong energy type must accept nothing in this packet shape.
            var noElec = machine.nativeEnergyHandler(net.minecraft.core.Direction.UP)
                    .receive(electricityPacket(packets), false);
            if (noElec.acceptedPackets() != 0) {
                throw new GameTestAssertException("Welder accepted electricity for light recipe in "
                        + pipeCase.name());
            }

            var received = machine.nativeEnergyHandler(net.minecraft.core.Direction.UP)
                    .receive(lightPacket(packets), false);
            if (received.acceptedPackets() != packets) {
                throw new GameTestAssertException("Welder accepted " + received.acceptedPackets()
                        + "/" + packets + " light packets in " + pipeCase.name());
            }
            // Selector 0 while energy is charged: inputs must stay untouched for a couple of ticks.
            machine.basicProcessing().setRecipeSelector(0);
        }).thenIdle(2).thenExecute(() -> {
            MachineBlockEntity machine = (MachineBlockEntity) helper.getBlockEntity(machinePos);
            var inputs = machine.itemHandler(net.minecraft.core.Direction.UP);
            int held = 0;
            for (int slot = 0; slot < inputs.getSlots(); slot++) {
                held += inputs.getStackInSlot(slot).getCount();
            }
            if (held != 12) {
                throw new GameTestAssertException("selector 0 consumed inputs (" + held
                        + ") in " + pipeCase.name());
            }
            machine.basicProcessing().setRecipeSelector(3);
        }).thenIdle(waitTicks).thenExecute(() -> {
            MachineBlockEntity machine = (MachineBlockEntity) helper.getBlockEntity(machinePos);
            var inputs = machine.itemHandler(net.minecraft.core.Direction.UP);
            int remaining = 0;
            for (int slot = 0; slot < inputs.getSlots(); slot++) {
                remaining += inputs.getStackInSlot(slot).getCount();
            }
            if (remaining != 0) {
                throw new GameTestAssertException("Welder did not consume all curved plates in "
                        + pipeCase.name() + " (remaining " + remaining + ")");
            }

            Item expectedPipe = BuiltInRegistries.ITEM.get(ResourceLocation.parse(pipeCase.pipeId()));
            var outputs = machine.itemHandler(net.minecraft.core.Direction.DOWN);
            int produced = 0;
            for (int slot = 0; slot < outputs.getSlots(); slot++) {
                ItemStack stack = outputs.getStackInSlot(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                if (stack.getItem() != expectedPipe) {
                    throw new GameTestAssertException("Welder produced unexpected item "
                            + BuiltInRegistries.ITEM.getKey(stack.getItem()) + " in "
                            + pipeCase.name());
                }
                produced += stack.getCount();
            }
            if (produced != 4) {
                throw new GameTestAssertException("Welder produced " + produced + " pipes, expected "
                        + "4 in " + pipeCase.name());
            }
        }).thenIdle(5).thenExecute(() -> {
            MachineBlockEntity machine = (MachineBlockEntity) helper.getBlockEntity(machinePos);
            Item expectedPipe = BuiltInRegistries.ITEM.get(ResourceLocation.parse(pipeCase.pipeId()));
            var outputs = machine.itemHandler(net.minecraft.core.Direction.DOWN);
            int produced = 0;
            for (int slot = 0; slot < outputs.getSlots(); slot++) {
                ItemStack stack = outputs.getStackInSlot(slot);
                if (!stack.isEmpty() && stack.getItem() == expectedPipe) {
                    produced += stack.getCount();
                }
            }
            if (produced != 4) {
                throw new GameTestAssertException("Welder repeat output for " + pipeCase.name()
                        + " (produced " + produced + ")");
            }

            // Extract the four real produced pipes and consume them directly in the menu.
            ItemStack[] extracted = new ItemStack[4];
            for (int i = 0; i < 4; i++) {
                extracted[i] = ItemStack.EMPTY;
            }
            int index = 0;
            for (int slot = 0; slot < outputs.getSlots() && index < 4; slot++) {
                ItemStack stack = outputs.getStackInSlot(slot);
                if (stack.isEmpty() || stack.getItem() != expectedPipe) {
                    continue;
                }
                while (index < 4) {
                    ItemStack taken = outputs.extractItem(slot, 1, false);
                    if (taken.isEmpty()) break;
                    extracted[index++] = taken;
                }
            }
            if (index != 4) {
                throw new GameTestAssertException("could not extract 4 real pipes for "
                        + pipeCase.name());
            }

            // Real crafting: table + survival player + CraftingMenu clicked.
            level.setBlockAndUpdate(helper.absolutePos(tablePos), Blocks.CRAFTING_TABLE.defaultBlockState());
            BlockPos tableAbs = helper.absolutePos(tablePos);
            ServerPlayer player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
            player.setGameMode(GameType.SURVIVAL);
            player.setPos(Vec3.atCenterOf(tableAbs).add(0, 0.5, 0));
            CraftingMenu menu = new CraftingMenu(0, player.getInventory(),
                    ContainerLevelAccess.create(level, tableAbs));
            player.containerMenu = menu;

            try {
                setGridSlot(menu, 0, MaterialFormStacks.create(mat("plastic"), "plate", 1));
                setGridSlot(menu, 1, extracted[0]);
                setGridSlot(menu, 2, MaterialFormStacks.create(mat("plastic"), "plate", 1));
                setGridSlot(menu, 3, extracted[1]);
                setGridSlot(menu, 4, wrench());
                setGridSlot(menu, 5, extracted[2]);
                setGridSlot(menu, 6, MaterialFormStacks.create(mat("plastic"), "plate", 1));
                setGridSlot(menu, 7, extracted[3]);
                setGridSlot(menu, 8, MaterialFormStacks.create(mat("plastic"), "plate", 1));

                menu.clicked(0, 0, ClickType.PICKUP, player);
                ItemStack result = menu.getCarried();
                ItemStack expected = item(pipeCase.segmentId());
                expected.setCount(1);
                if (result.isEmpty() || result.getCount() != 1
                        || !ItemStack.isSameItemSameComponents(result, expected)) {
                    throw new GameTestAssertException("unexpected segment result in "
                            + pipeCase.name());
                }

                for (int gridIndex = 0; gridIndex < 9; gridIndex++) {
                    if (gridIndex == 4) {
                        continue;
                    }
                    if (!menu.getSlot(gridIndex + 1).getItem().isEmpty()) {
                        throw new GameTestAssertException("grid slot " + gridIndex
                                + " not consumed in " + pipeCase.name());
                    }
                }

                ItemStack center = menu.getSlot(5).getItem();
                if (center.isEmpty()) {
                    throw new GameTestAssertException("wrench missing after craft in "
                            + pipeCase.name());
                }
                Component name = center.get(DataComponents.CUSTOM_NAME);
                if (name == null || !name.getString().equals("pipeline wrench")) {
                    throw new GameTestAssertException("wrench name not preserved in "
                            + pipeCase.name());
                }
                long damage = GameTestAssertions.present(ToolItemStateAdapter.read(center), "B04MediumFluidPipeSupplyGameTests.java:296: ToolItemStateAdapter.read(center)").damage();
                if (damage != 5800) {
                    throw new GameTestAssertException("wrench damage " + damage
                            + " expected 5800 in " + pipeCase.name());
                }
            } finally {
                player.closeContainer();
                player.containerMenu = player.inventoryMenu;
                level.getServer().getPlayerList().remove(player);
                player.discard();
            }

        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 5000, batch = "b04_medium_fluid_pipe_supply")
    public void welderSuppliesStainlessSteelMediumPipesForSegment(GameTestHelper helper) {
        runWelderToSegment(helper, stainless());
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 5000, batch = "b04_medium_fluid_pipe_supply")
    public void welderSuppliesTungstenMediumPipesForSegment(GameTestHelper helper) {
        runWelderToSegment(helper, tungsten());
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 5000, batch = "b04_medium_fluid_pipe_supply")
    public void welderSuppliesAdamantiumMediumPipesForSegment(GameTestHelper helper) {
        runWelderToSegment(helper, adamantium());
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 5000, batch = "b04_medium_fluid_pipe_supply")
    public void welderSuppliesDraconiumMediumPipesForSegment(GameTestHelper helper) {
        runWelderToSegment(helper, draconium());
    }
}

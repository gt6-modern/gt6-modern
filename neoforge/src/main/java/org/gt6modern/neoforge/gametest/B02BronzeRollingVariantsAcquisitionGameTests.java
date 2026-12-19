// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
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
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.BasicProcessingMenu;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02BronzeRollingVariantsAcquisitionGameTests {
    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 120)
    public void craftPlaceAndBendBronzePlate(GameTestHelper helper) {
        var grid = List.of(tool(helper, "iron_wrench"), bronze("gear_gt_small"), ItemStack.EMPTY,
            bronze("gear_gt"), bronze("casing_machine_double"), bronze("gear_gt"),
            ItemStack.EMPTY, bronze("gear_gt_small"), tool(helper, "iron_hardhammer"));
        craftPlaceAndRoll(helper, 20121, grid, Set.of(1, 9), Set.of(3, 7), 2, bronze("gear_gt"),
            material("bronze", "plate_curved", 1));
    }

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 120)
    public void craftPlaceAndFormBronzeRails(GameTestHelper helper) {
        var gear = bronze("gear_gt");
        var grid = List.of(tool(helper, "iron_wrench"), gear, ItemStack.EMPTY,
            gear, bronze("casing_machine_double"), gear, ItemStack.EMPTY, gear, tool(helper, "iron_hardhammer"));
        craftPlaceAndRoll(helper, 20131, grid, Set.of(1, 9), Set.of(3, 7), 2, bronze("gear_gt_small"),
            material("bronze", "rail_gt", 4));
    }

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 120)
    public void craftPlaceAndMillBronzeFoil(GameTestHelper helper) {
        var small = bronze("gear_gt_small");
        var grid = List.of(small, small, small, tool(helper, "iron_wrench"), bronze("gear_gt"),
            tool(helper, "iron_hardhammer"), small, bronze("casing_machine_quadruple"), small);
        craftPlaceAndRoll(helper, 20141, grid, Set.of(4, 6), Set.of(), 8, bronze("casing_machine_double"),
            material("bronze", "foil", 4));
    }

    private static void craftPlaceAndRoll(GameTestHelper helper, int machine, List<ItemStack> grid,
            Set<Integer> toolSlots, Set<Integer> emptySlots, int negativeSlot, ItemStack replacement, ItemStack output) {
        var input = bronze("plate");
        var energy = StarterEnergyTypes.KINETIC_ROTATION;
        int ticks = 16;
        var level = helper.getLevel();
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        var table = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(table.getCenter().add(1, 0, 0));
        use(player, table);
        require(player.containerMenu instanceof CraftingMenu, "actual survival workbench did not open");
        var crafting = (CraftingMenu) player.containerMenu;
        require(!replacement.isEmpty() && !input.isEmpty() && !output.isEmpty(), "missing bound fixture");
        for (int i = 0; i < grid.size(); i++) {
            require(grid.get(i).isEmpty() == emptySlots.contains(i + 1), "wrong source layout at slot " + (i + 1));
            crafting.getSlot(i + 1).set(grid.get(i).copy());
        }
        crafting.getSlot(negativeSlot).set(replacement.copy());
        var invalid = IntStream.rangeClosed(1, grid.size()).mapToObj(i -> crafting.getSlot(i).getItem().copy()).toList();
        require(crafting.getSlot(0).getItem().isEmpty(), "wrong material previewed a machine");
        crafting.clicked(0, 0, ClickType.PICKUP, player);
        require(crafting.getCarried().isEmpty(), "wrong material paid out");
        for (int i = 1; i <= grid.size(); i++)
            require(ItemStack.matches(invalid.get(i - 1), crafting.getSlot(i).getItem()), "invalid take debited slot " + i);
        crafting.getSlot(negativeSlot).set(grid.get(negativeSlot - 1).copy());
        var machineItem = new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:machine/basic_processing/" + machine)));
        require(!machineItem.isEmpty() && ItemStack.matches(machineItem, crafting.getSlot(0).getItem()),
            "expected source assembly output for " + machine);
        crafting.clicked(0, 0, ClickType.PICKUP, player);
        var paid = crafting.getCarried();
        require(ItemStack.matches(machineItem, paid), "source payment did not yield the machine");
        for (int i = 1; i <= grid.size(); i++) {
            var rem = crafting.getSlot(i).getItem();
            if (toolSlots.contains(i)) require(wear(rem) > wear(grid.get(i - 1)), "tool did not pay wear");
            else require(rem.isEmpty(), "unexpected remainder at slot " + i);
        }
        crafting.setCarried(ItemStack.EMPTY);
        crafting.clicked(0, 0, ClickType.PICKUP, player);
        require(crafting.getCarried().isEmpty(), "spent grid produced a second machine");
        player.closeContainer();

        var rel = new BlockPos(3, 1, 3);
        var pos = helper.absolutePos(rel);
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        player.setPos(pos.getCenter().add(2, 0, 0));
        player.setItemInHand(InteractionHand.MAIN_HAND, paid);
        var hit = new BlockHitResult(pos.below().getCenter().add(0, .5, 0), Direction.UP, pos.below(), false);
        require(paid.getItem() instanceof BlockItem block
            && block.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, paid, hit)).consumesAction()
            && player.getMainHandItem().isEmpty(), "placement did not spend the exact acquired machine");

        helper.startSequence().thenIdle(2).thenExecute(() -> {
            use(player, pos);
            require(player.containerMenu instanceof BasicProcessingMenu, "actual machine menu did not open");
            var menu = (BasicProcessingMenu) player.containerMenu;
            var host = MachineBlockEntities.machine(helper, rel);
            menu.setCarried(input.copy());
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().isEmpty() && ItemStack.matches(input, menu.getSlot(0).getItem()),
                "machine did not admit the real source recipe input");
            var side = host.facing().getOpposite();
            var port = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side);
            require(port != null && port.energyType().equals(energy)
                && level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side.getOpposite()) == null,
                "wrong machine energy side or type");
            int[] accepted = {0};
            helper.startSequence().thenWaitUntil(() -> {
                if (accepted[0] == ticks) return;
                var received = port.receive(new EnergyPacket(energy, 16, 1), false);
                require(!received.overcharged() && received.acceptedPackets() == 1, "source packet rejected");
                accepted[0]++;
                require(accepted[0] == ticks, "waiting to supply every paid processing tick");
            }).thenWaitUntil(() -> require(ItemStack.matches(output, menu.getSlot(12).getItem()),
                "awaiting exact source output " + output)).thenExecute(() -> {
                    require(menu.getSlot(0).getItem().isEmpty() && host.basicProcessing().energyBuffer().storedUnits() == 0,
                        "machine did not conserve input and energy");
                    menu.clicked(12, 0, ClickType.PICKUP, player);
                    require(ItemStack.matches(output, menu.getCarried()) && menu.getSlot(12).getItem().isEmpty(),
                        "expected exactly the paid machine output");
                    require(player.getInventory().add(menu.getCarried().copy()), "fixture inventory could not hold output");
                    menu.setCarried(ItemStack.EMPTY);
                    menu.clicked(12, 0, ClickType.PICKUP, player);
                    require(menu.getCarried().isEmpty(), "spent input yielded another payout");
                    player.closeContainer();
                }).thenSucceed();
        });
    }

    private static ItemStack bronze(String form) {
        return material("bronze", form, 1);
    }

    private static ItemStack material(String material, String form, int count) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, count);
    }

    private static ItemStack tool(GameTestHelper helper, String name) {
        var level = helper.getLevel();
        return level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b02/" + name))
            .orElseThrow().value().getResultItem(level.registryAccess()).copy();
    }

    private static long wear(ItemStack item) {
        return ToolItemStateAdapter.read(item).orElseThrow().damage();
    }

    private static void use(ServerPlayer player, BlockPos pos) {
        player.gameMode.useItemOn(player, player.serverLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(pos.getCenter().add(0, .5, 0), Direction.UP, pos, false));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}

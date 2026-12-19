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
import net.minecraft.world.item.Item;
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
public final class B02BronzeShredderAcquisitionGameTests {
    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 150)
    public void craftPlaceAndGrindRefinedCopper(GameTestHelper helper) {
        var gear = bronze("gear_gt");
        var grid = List.of(gear, material("diamond", "plate_gem", 1), gear,
            tool(helper, "iron_hardhammer"), bronze("casing_machine_double"), tool(helper, "iron_wrench"));
        var toolSlots = Set.of(4, 6);
        int negativeSlot = 2;
        int machine = 20011;
        var replacement = material("diamond", "plate_gem_tiny", 1);
        var input = new ItemStack(item("copper_crushed_centrifuged_tiny"));
        var tiny = item("copper_tiny_dust");
        var fractional = item("copper_dust_div72");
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
        require(!replacement.isEmpty() && !input.isEmpty(), "missing bound fixture");
        for (int i = 0; i < grid.size(); i++) {
            require(!grid.get(i).isEmpty(), "missing fixture at slot " + (i + 1));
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
            else require(rem.isEmpty(), "unpaid assembly input at " + i);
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
            var facing = host.facing();
            var port = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, facing.getClockWise());
            var otherSide = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, facing.getCounterClockWise());
            require(port != null && port.energyType().equals(energy)
                && otherSide != null && otherSide.energyType().equals(energy)
                && level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, facing) == null,
                "wrong Shredder power ports or energy");
            int[] accepted = {0};
            helper.startSequence().thenWaitUntil(() -> {
                if (accepted[0] == ticks) return;
                var received = port.receive(new EnergyPacket(energy, 16, 1), false);
                require(!received.overcharged() && received.acceptedPackets() == 1, "source packet rejected");
                accepted[0]++;
                require(accepted[0] == ticks, "waiting to supply every paid processing tick");
            }).thenWaitUntil(() -> require(outputCount(menu, tiny) == 1 && outputCount(menu, fractional) == 3,
                "awaiting one tiny copper dust and three 1/72 copper dust")).thenExecute(() -> {
                    require(menu.getSlot(0).getItem().isEmpty() && host.basicProcessing().energyBuffer().storedUnits() == 0,
                        "machine did not conserve input and energy");
                    int beforeTiny = player.getInventory().countItem(tiny);
                    int beforeFractional = player.getInventory().countItem(fractional);
                    for (int slot = 12; slot < 24; slot++) {
                        if (!menu.getSlot(slot).getItem().isEmpty()) {
                            require(!menu.quickMoveStack(player, slot).isEmpty(), "physical output pickup failed");
                        }
                    }
                    for (int slot = 12; slot < 24; slot++) {
                        require(menu.quickMoveStack(player, slot).isEmpty(), "spent input yielded another payout");
                    }
                    require(player.getInventory().countItem(tiny) - beforeTiny == 1
                        && player.getInventory().countItem(fractional) - beforeFractional == 3,
                        "wrong paid dust totals");
                    player.closeContainer();
                }).thenSucceed();
        });
    }

    private static int outputCount(BasicProcessingMenu menu, Item item) {
        return IntStream.range(12, 24).map(slot -> {
            var stack = menu.getSlot(slot).getItem();
            return stack.is(item) ? stack.getCount() : 0;
        }).sum();
    }

    private static Item item(String path) {
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:" + path));
        require(item != net.minecraft.world.item.Items.AIR, "missing registered " + path);
        return item;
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

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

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
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.BasicProcessingMenu;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02LvLaserEngraverAcquisitionGameTests {
    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 200)
    public void craftPlaceAndRunLvLaserEngraver(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        var table = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(table.getCenter().add(1, 0, 0));
        use(player, table);
        require(player.containerMenu instanceof CraftingMenu, "workbench did not open");
        var crafting = (CraftingMenu) player.containerMenu;
        var screwdriver = tool(helper, "iron_screwdriver");
        long wear = damage(screwdriver);
        var circuit = item("standalone_multi_item_technological_30301");
        crafting.getSlot(1).set(galvanized(helper, "screw"));
        crafting.getSlot(3).set(galvanized(helper, "screw"));
        crafting.getSlot(4).set(galvanized(helper, "gear_gt_small"));
        crafting.getSlot(5).set(new ItemStack(Blocks.TERRACOTTA));
        crafting.getSlot(6).set(galvanized(helper, "gear_gt_small"));
        crafting.getSlot(7).set(circuit.copy());
        crafting.getSlot(8).set(galvanized(helper, "casing_machine"));
        crafting.getSlot(9).set(circuit.copy());
        require(crafting.getSlot(0).getItem().isEmpty(), "missing screwdriver must not craft");
        crafting.getSlot(2).set(screwdriver);
        crafting.getSlot(5).set(new ItemStack(Blocks.CLAY));
        require(crafting.getSlot(0).getItem().isEmpty(), "unfired clay must not substitute");
        crafting.getSlot(5).set(new ItemStack(Blocks.TERRACOTTA));
        var machine = item("machine/basic_processing/20321");
        require(!machine.isEmpty() && ItemStack.matches(machine, crafting.getSlot(0).getItem()),
            "source pattern did not preview one LV Laser Engraver");
        crafting.clicked(0, 0, ClickType.PICKUP, player);
        var paid = crafting.getCarried();
        require(ItemStack.matches(machine, paid), "paid take did not return the source machine");
        crafting.setCarried(ItemStack.EMPTY);
        for (int slot : new int[]{1, 3, 4, 5, 6, 7, 8, 9}) {
            require(crafting.getSlot(slot).getItem().isEmpty(), "unpaid engraver input in slot " + slot);
        }
        require(damage(crafting.getSlot(2).getItem()) > wear, "screwdriver must pay wear");
        crafting.clicked(0, 0, ClickType.PICKUP, player);
        require(crafting.getCarried().isEmpty(), "paid craft must not produce a second machine");
        player.closeContainer();
        var pos = helper.absolutePos(new BlockPos(3, 1, 3));
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        player.setPos(pos.getCenter().add(2, 0, 0));
        player.setItemInHand(InteractionHand.MAIN_HAND, paid);
        var hit = new BlockHitResult(pos.below().getCenter().add(0, .5, 0), Direction.UP, pos.below(), false);
        require(paid.getItem() instanceof BlockItem block
            && block.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, paid, hit)).consumesAction()
            && player.getMainHandItem().isEmpty(), "placement must spend the crafted machine");

        helper.startSequence().thenIdle(2).thenExecute(() -> {
            use(player, pos);
            require(player.containerMenu instanceof BasicProcessingMenu, "laser engraver menu did not open");
            var menu = (BasicProcessingMenu) player.containerMenu;
            var foil = MaterialFormStacks.create(MaterialId.gt6Modern("platinum"), "foil", 4);
            var lens = MaterialFormStacks.create(MaterialId.gt6Modern("ruby"), "lens", 1);
            load(menu, player, 0, foil);
            load(menu, player, 1, lens);
            var energy = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, Direction.UP);
            require(energy != null && energy.energyType().equals(StarterEnergyTypes.LIGHT),
                "source top face must expose LU");
            require(level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, Direction.DOWN) == null,
                "bottom is not a source energy input");
            var output = item("standalone_multi_item_technological_30005");
            // Allow one tick for the host to start before the 64 paid recipe ticks.
            helper.startSequence().thenExecuteFor(65, () -> {
                var received = energy.receive(new EnergyPacket(energy.energyType(), 16, 1), false);
                require(!received.overcharged() && received.acceptedPackets() == 1, "source LU packet rejected");
            }).thenWaitUntil(() -> require(ItemStack.matches(output, menu.getSlot(12).getItem()),
                "awaiting one platinum-foil engraving output")).thenExecute(() -> {
                    require(menu.getSlot(0).getItem().isEmpty(), "must consume all four platinum foil");
                    require(ItemStack.matches(lens, menu.getSlot(1).getItem()), "ruby lens must be retained");
                    require(!menu.quickMoveStack(player, 12).isEmpty()
                        && menu.quickMoveStack(player, 12).isEmpty()
                        && player.getInventory().countItem(output.getItem()) == 1,
                        "extracting the output must give exactly one engraved part");
                    player.closeContainer();
                    level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                }).thenSucceed();
        });
    }

    private static void use(ServerPlayer player, BlockPos pos) {
        player.gameMode.useItemOn(player, player.serverLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(pos.getCenter().add(0, .5, 0), Direction.UP, pos, false));
    }

    private static void load(BasicProcessingMenu menu, ServerPlayer player, int slot, ItemStack stack) {
        menu.setCarried(stack.copy());
        menu.clicked(slot, 0, ClickType.PICKUP, player);
        require(menu.getCarried().isEmpty() && ItemStack.matches(stack, menu.getSlot(slot).getItem()),
            "engraver rejected input slot " + slot);
    }

    private static ItemStack galvanized(GameTestHelper helper, String form) {
        var stack = CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("steel_galvanized"), form, 1).orElseThrow();
        return new ItemStackRecipeAdapter().toMinecraftOutput(stack, helper.getLevel().registryAccess());
    }

    private static ItemStack item(String path) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("gt6modern", path)));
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

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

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
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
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
public final class B02BronzeWiremillAcquisitionGameTests {
    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 200)
    public void craftPlaceAndRunBronzeWiremill(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        var table = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(table.getCenter().add(1, 0, 0));
        use(player, table);
        require(player.containerMenu instanceof CraftingMenu, "workbench did not open");
        var crafting = (CraftingMenu) player.containerMenu;
        var wrench = tool(helper, "iron_wrench");
        var hammer = tool(helper, "iron_hardhammer");
        long wrenchDamage = damage(wrench), hammerDamage = damage(hammer);
        var small = bronze(helper, "gear_gt_small");
        var grid = List.of(small, bronze(helper, "gear_gt"), small.copy(), wrench,
            bronze(helper, "casing_machine"), hammer);
        for (int i = 0; i < grid.size(); i++) crafting.getSlot(i + 1).set(grid.get(i));
        var machine = item("machine/basic_processing/20151");
        require(!machine.isEmpty() && ItemStack.matches(machine, crafting.getSlot(0).getItem()),
            "source pattern did not preview one Bronze Wiremill");
        crafting.clicked(0, 0, ClickType.PICKUP, player);
        var paid = crafting.getCarried();
        require(ItemStack.matches(machine, paid), "paid take did not return the source machine");
        crafting.setCarried(ItemStack.EMPTY);
        for (int slot : new int[]{1, 2, 3, 5}) {
            require(crafting.getSlot(slot).getItem().isEmpty(), "unpaid bronze input in slot " + slot);
        }
        require(damage(crafting.getSlot(4).getItem()) > wrenchDamage, "wrench must pay wear");
        require(damage(crafting.getSlot(6).getItem()) > hammerDamage, "hammer must pay wear");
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
            require(player.containerMenu instanceof BasicProcessingMenu, "wiremill menu did not open");
            var menu = (BasicProcessingMenu) player.containerMenu;
            var ingot = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 1);
            menu.setCarried(ingot.copy());
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().isEmpty() && ItemStack.matches(ingot, menu.getSlot(0).getItem()),
                "wiremill rejected the GT6 copper ingot");
            // Legacy SBIT_B is the back face, not the bottom (SBIT_D).
            var back = level.getBlockState(pos).getValue(HorizontalDirectionalBlock.FACING).getOpposite();
            var energy = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, back);
            require(energy != null && energy.energyType().equals(StarterEnergyTypes.KINETIC_ROTATION),
                "source back face must expose RU");
            require(level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, Direction.DOWN) == null,
                "bottom is not a source energy input");
            var output = item("transport/electric_wire/28350");
            require(!output.isEmpty(), "source copper wire is not registered");
            output.setCount(2);
            // Allow one tick for the host to start work before the 16 paid recipe ticks.
            helper.startSequence().thenExecuteFor(17, () -> {
                var received = energy.receive(new EnergyPacket(energy.energyType(), 16, 1), false);
                require(!received.overcharged() && received.acceptedPackets() == 1, "source RU packet rejected");
            }).thenWaitUntil(() -> require(ItemStack.matches(output, menu.getSlot(12).getItem()),
                "awaiting two source copper wires")).thenExecute(() -> {
                    require(menu.getSlot(0).getItem().isEmpty(), "wiremill did not consume one copper ingot");
                    require(!menu.quickMoveStack(player, 12).isEmpty()
                        && menu.quickMoveStack(player, 12).isEmpty()
                        && player.getInventory().countItem(output.getItem()) == 2,
                        "extracting the output must give exactly two copper wires");
                    player.closeContainer();
                    level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                }).thenSucceed();
        });
    }

    private static void use(ServerPlayer player, BlockPos pos) {
        player.gameMode.useItemOn(player, player.serverLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(pos.getCenter().add(0, .5, 0), Direction.UP, pos, false));
    }

    private static ItemStack bronze(GameTestHelper helper, String form) {
        var stack = CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("bronze"), form, 1).orElseThrow();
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
